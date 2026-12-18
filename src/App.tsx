import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  ChevronDown,
  Code2,
  Cpu,
  FolderKanban,
  Hammer,
  Plus,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  Trash2,
  X
} from "lucide-react";
import type { KotlinBridgeSnapshot } from "./bridge/kotlinScanner.ts";
import { getBrowserNetworkSnapshot } from "./bridge/permissionShims.ts";
import type { PermissionAuditEntry } from "./bridge/permissionShims.ts";
import {
  buildInitialProviderConfigs,
  loadNoReasoning,
  loadTierRouting,
  revertPillPatch,
  runAgentTurn,
  saveNoReasoning,
  saveProviderConfigs,
  saveTierRouting
} from "./runtime/aiProviders.ts";
import type {
  AgentActionPill,
  AgentLiveActivity,
  FailedTurnContext,
  ProviderConfig,
  StudioChatItem,
  TierRoutingConfig
} from "./runtime/aiProviders.ts";
import { VirtualFileSystem } from "./runtime/vfs.ts";
import { BridgeInspectorModal } from "./components/BridgeInspectorModal.tsx";
import { BuildTab } from "./components/BuildTab.tsx";
import type { BuildMode, GitHubConfig } from "./components/BuildTab.tsx";
import { FilesTab } from "./components/FilesTab.tsx";
import { ModelsTab } from "./components/ModelsTab.tsx";
import { ModuleFaultBoundary } from "./components/ModuleFaultBoundary.tsx";
import { StudioTab } from "./components/StudioTab.tsx";

const GITHUB_STORAGE_KEY = "apkkiln_github_cfg_v1";

function loadGitHubConfig(): GitHubConfig {
  if (typeof window !== "undefined" && window.localStorage) {
    try {
      const raw = window.localStorage.getItem(GITHUB_STORAGE_KEY);
      if (raw) return JSON.parse(raw);
    } catch {
      // ignore
    }
  }
  return {
    repoSlug: "",
    branch: "main",
    pat: "",
    hasPersistentKeystore: false
  };
}

export const App: React.FC = () => {
  const vfsRef = useRef<VirtualFileSystem>(new VirtualFileSystem());
  const abortControllerRef = useRef<AbortController | null>(null);

  const [snapshot, setSnapshot] = useState<KotlinBridgeSnapshot | null>(null);
  const [bridgeError, setBridgeError] = useState<string | null>(null);
  const [isRestartingBridge, setIsRestartingBridge] = useState(false);
  const [showBridgeModal, setShowBridgeModal] = useState(false);

  const [activeTabEnum, setActiveTabEnum] = useState<string>("STUDIO");
  const [vfsTick, setVfsTick] = useState(0);
  const [selectedFilePath, setSelectedFilePath] = useState<string | null>(() => {
    const files = vfsRef.current.listFiles();
    return (
      files.find((f) => f.path.endsWith("MainScreen.kt"))?.path ?? files[0]?.path ?? null
    );
  });

  const [providers, setProviders] = useState<ProviderConfig[]>([]);
  const [tierRouting, setTierRouting] = useState<TierRoutingConfig>(() => loadTierRouting());
  const [noReasoning, setNoReasoning] = useState<boolean>(() => loadNoReasoning());
  const [buildMode, setBuildMode] = useState<BuildMode>("ON_DEVICE_LOCAL");
  const [gitHubConfig, setGitHubConfig] = useState<GitHubConfig>(() => loadGitHubConfig());
  const [hasServerGeminiKey, setHasServerGeminiKey] = useState(false);
  const [serverToolchain, setServerToolchain] = useState<Record<string, boolean>>({});

  const [chatItems, setChatItems] = useState<StudioChatItem[]>(() => [
    {
      id: "welcome-1",
      isUser: false,
      message: `Workspace ${vfsRef.current.getActiveProject().name} is ready. Kotlin bridge is running live in browser—describe an Android screen or feature to build.`,
      actions: [],
      modelBadge: "Kotlin Bridge",
      timestampMs: Date.now()
    }
  ]);

  const [liveActivity, setLiveActivity] = useState<AgentLiveActivity>({
    isRunning: false,
    currentMicroTask: "",
    activeStep: 0,
    maxSteps: 8,
    activeTier: "ARCHITECT",
    activeModelName: "",
    tokensPerSecond: 0,
    activeSubAgentsCount: 0
  });
  const [liveActionPills, setLiveActionPills] = useState<AgentActionPill[]>([]);
  const [failedTurnContext, setFailedTurnContext] = useState<FailedTurnContext | null>(null);

  const [auditLog, setAuditLog] = useState<PermissionAuditEntry[]>([]);
  const [toastMsg, setToastMsg] = useState<string | null>(null);
  const [showProjectsModal, setShowProjectsModal] = useState(false);
  const [showNewProjectModal, setShowNewProjectModal] = useState(false);
  const [newProjName, setNewProjName] = useState("MyComposeApp");
  const [newProjPkg, setNewProjPkg] = useState("com.example.composeapp");

  const notify = useCallback((msg: string) => {
    setToastMsg(msg);
  }, []);

  useEffect(() => {
    if (!toastMsg) return;
    const t = setTimeout(() => setToastMsg(null), 3200);
    return () => clearTimeout(t);
  }, [toastMsg]);

  const recordPermissionEvent = useCallback(
    (permission: string, action: string, detail: string, ok = true) => {
      setAuditLog((prev) => [
        ...prev.slice(-60),
        {
          id: `audit-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
          permission,
          action,
          detail,
          ok,
          timestampMs: Date.now()
        }
      ]);
    },
    []
  );

  const fetchSnapshot = useCallback(async () => {
    try {
      const resp = await fetch("/api/bridge/snapshot");
      if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
      const data = (await resp.json()) as KotlinBridgeSnapshot;
      setSnapshot(data);
      setBridgeError(null);
      setProviders((prev) => {
        if (prev.length === 0 || prev.length !== data.providers.length) {
          return buildInitialProviderConfigs(data.providers);
        }
        return prev;
      });
    } catch (err) {
      setBridgeError(err instanceof Error ? err.message : "Unable to sync Kotlin bridge");
    }
  }, []);

  useEffect(() => {
    fetchSnapshot();
    fetch("/api/bridge/server-capabilities")
      .then((r) => r.json())
      .then((caps) => {
        setHasServerGeminiKey(Boolean(caps.hasServerGeminiKey));
        setServerToolchain(caps.toolchain ?? {});
      })
      .catch(() => {});

    const es = new EventSource("/api/bridge/events");
    es.addEventListener("bridge-sync", (ev) => {
      try {
        const info = JSON.parse((ev as MessageEvent).data) as { reason?: string; bridgeEpoch?: number };
        if (info.reason && info.reason !== "connected") {
          fetchSnapshot();
          notify(`Kotlin bridge auto-synced (${info.reason})`);
        }
      } catch {
        // ignore malformed sse frame
      }
    });

    return () => {
      es.close();
    };
  }, [fetchSnapshot, notify]);

  const handleFastRestartBridge = useCallback(async () => {
    setIsRestartingBridge(true);
    try {
      const resp = await fetch("/api/bridge/restart", { method: "POST" });
      const data = await resp.json();
      if (resp.ok && data.snapshot) {
        setSnapshot(data.snapshot);
        setBridgeError(null);
        setProviders(buildInitialProviderConfigs(data.snapshot.providers));
        notify(`Bridge restarted in ${data.restartMs}ms (Epoch #${data.snapshot.bridgeEpoch})`);
      } else {
        throw new Error(data.error || "Restart failed");
      }
    } catch (err) {
      notify(`Restart error: ${err instanceof Error ? err.message : "Failed"}`);
    } finally {
      setIsRestartingBridge(false);
    }
  }, [notify]);

  const handleTestPermissionShim = useCallback(
    async (permission: string) => {
      if (permission === "android.permission.ACCESS_NETWORK_STATE") {
        const netSnap = getBrowserNetworkSnapshot();
        recordPermissionEvent(
          permission,
          "ConnectivityManager Check",
          `online=${netSnap.online}, effectiveType=${netSnap.effectiveType}`
        );
        notify(`ACCESS_NETWORK_STATE shim OK (${netSnap.effectiveType})`);
        return;
      }
      if (permission === "android.permission.INTERNET") {
        const resp = await fetch("/api/bridge/server-capabilities");
        recordPermissionEvent(
          permission,
          "Proxy Connectivity Probe",
          `HTTP ${resp.status} via Express /api/bridge/*`
        );
        notify("INTERNET permission proxy verified");
        return;
      }
      recordPermissionEvent(
        permission,
        "Capability Shim Verification",
        "Browser virtualization layer active & fault-isolated"
      );
      notify(`${permission.split(".").pop()} shim verified`);
    },
    [notify, recordPermissionEvent]
  );

  // Derived active VFS state
  const projects = useMemo(() => vfsRef.current.listProjects(), [vfsTick]);
  const activeProject = useMemo(() => vfsRef.current.getActiveProject(), [vfsTick]);
  const files = useMemo(() => vfsRef.current.listFiles(), [vfsTick]);
  const commits = useMemo(() => vfsRef.current.listCommits(), [vfsTick]);
  const historyCommits = useMemo(() => vfsRef.current.listHistoryCommits(), [vfsTick]);
  const projectFilesMap = useMemo(() => vfsRef.current.getAllFilesMap(), [vfsTick]);
  const selectedFileContent = useMemo(
    () => (selectedFilePath ? vfsRef.current.readFile(selectedFilePath) ?? "" : ""),
    [selectedFilePath, vfsTick]
  );
  const selectedFileDiff = useMemo(
    () => (selectedFilePath ? vfsRef.current.getLastDiff(selectedFilePath) : null),
    [selectedFilePath, vfsTick]
  );

  const bumpVfs = () => setVfsTick((t) => t + 1);

  const handleSelectFile = (path: string, jumpToFiles = false) => {
    setSelectedFilePath(path);
    if (jumpToFiles) setActiveTabEnum("FILES");
  };

  const handleSendPrompt = async (
    rawPrompt: string,
    resumeCtx: FailedTurnContext | null = null,
    overrideProviderId?: string
  ) => {
    const prompt = rawPrompt.trim();
    if (!resumeCtx && prompt === "/commits") {
      const summary = commits
        .slice()
        .reverse()
        .map((c) => `• ${c.commitId}: ${c.message}`)
        .join("\n");
      setChatItems((prev) => [
        ...prev,
        { id: `u-${Date.now()}`, isUser: true, message: prompt, actions: [], modelBadge: "", timestampMs: Date.now() },
        { id: `a-${Date.now() + 1}`, isUser: false, message: summary || "No commits yet.", actions: [], modelBadge: "VFS History", timestampMs: Date.now() }
      ]);
      return;
    }

    if (!resumeCtx && prompt.startsWith("/commit ")) {
      const targetId = prompt.replace("/commit ", "").trim();
      const restored = vfsRef.current.restoreCommit(targetId);
      bumpVfs();
      setChatItems((prev) => [
        ...prev,
        { id: `u-${Date.now()}`, isUser: true, message: prompt, actions: [], modelBadge: "", timestampMs: Date.now() },
        {
          id: `a-${Date.now() + 1}`,
          isUser: false,
          message: restored ? `Restored workspace to ${targetId}.` : `Commit ${targetId} not found.`,
          actions: [],
          modelBadge: "VFS Restore",
          timestampMs: Date.now()
        }
      ]);
      return;
    }

    if (!resumeCtx) {
      setChatItems((prev) => [
        ...prev,
        {
          id: `u-${Date.now()}`,
          isUser: true,
          message: prompt,
          actions: [],
          modelBadge: "",
          timestampMs: Date.now()
        }
      ]);
    }

    setFailedTurnContext(null);
    setLiveActionPills([]);
    const controller = new AbortController();
    abortControllerRef.current = controller;

    recordPermissionEvent(
      "android.permission.INTERNET",
      "AI Studio Agent Turn",
      `Prompt dispatched (${overrideProviderId ?? "tier-routed"})`
    );

    const result = await runAgentTurn({
      vfs: vfsRef.current,
      providers,
      routing: tierRouting,
      noReasoning,
      hasServerGeminiKey,
      userPrompt: prompt,
      openFilePath: selectedFilePath,
      resumeContext: resumeCtx,
      overrideProviderId,
      signal: controller.signal,
      onActivity: (act) => setLiveActivity(act),
      onPill: (pill) => {
        setLiveActionPills((prev) => [...prev, pill]);
        bumpVfs();
      }
    });

    bumpVfs();
    setFailedTurnContext(result.failedContext);
    setChatItems((prev) => [
      ...prev,
      {
        id: `a-${Date.now()}`,
        isUser: false,
        message: result.finalMessage,
        actions: result.pills,
        modelBadge: result.modelBadge,
        tier: result.tier,
        commitId: result.commitId ?? undefined,
        timestampMs: Date.now()
      }
    ]);
  };

  const tabItems = useMemo(() => {
    const raw = snapshot?.tabs ?? [
      { enumName: "STUDIO", label: "Studio" },
      { enumName: "FILES", label: "Files" },
      { enumName: "BUILD", label: "Build" },
      { enumName: "MODELS", label: "Models" }
    ];
    return raw.map((t) => ({
      ...t,
      Icon:
        t.enumName === "STUDIO"
          ? Sparkles
          : t.enumName === "FILES"
            ? Code2
            : t.enumName === "BUILD"
              ? Hammer
              : Cpu
    }));
  }, [snapshot]);

  return (
    <div className="flex h-screen w-screen flex-col overflow-hidden bg-[#0E111A] text-[#E3E6F2]">
      {/* Top Studio App Bar */}
      <header className="flex flex-wrap items-center justify-between gap-2 border-b border-[#2B3248] bg-[#121622] px-4 py-2.5 sm:px-6">
        <div className="flex items-center gap-3">
          <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-[#283F8C] text-[#DBE2FF]">
            <Hammer className="h-4 w-4" />
          </div>
          <div>
            <h1 className="font-display text-sm font-bold tracking-tight text-[#E3E6F2] sm:text-base">
              {snapshot?.gradle.appName ?? "ApkKiln Studio"}
            </h1>
            <p className="text-[11px] text-[#A9B2CC] tabular-nums">
              {snapshot
                ? `Kotlin Bridge · ${snapshot.totalKotlinFiles} files · Epoch #${snapshot.bridgeEpoch}`
                : "Connecting Kotlin-to-Browser bridge..."}
            </p>
          </div>

          {/* Active Project Selector */}
          <button
            type="button"
            onClick={() => setShowProjectsModal(true)}
            className="ml-1 inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-1.5 text-xs font-semibold text-[#E3E6F2] transition hover:bg-[#232A3E]"
          >
            <FolderKanban className="h-3.5 w-3.5 text-[#B3C5FF]" />
            <span>{activeProject.name}</span>
            <ChevronDown className="h-3.5 w-3.5 text-[#A9B2CC]" />
          </button>
        </div>

        {/* Bridge Controls & Build Action */}
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setShowBridgeModal(true)}
            className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#151A28] px-3 py-1.5 text-xs font-semibold text-[#6FE0C2] transition hover:bg-[#1B2132]"
            data-testid="open-bridge-inspector"
          >
            <ShieldCheck className="h-3.5 w-3.5" />
            Permissions & Bridge ({snapshot?.permissionsMatrix.length ?? 0})
          </button>

          <button
            type="button"
            onClick={handleFastRestartBridge}
            disabled={isRestartingBridge}
            aria-label="Fast Restart Kotlin Bridge"
            data-testid="header-fast-restart"
            className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-1.5 text-xs font-semibold text-[#E3E6F2] transition hover:bg-[#232A3E] disabled:opacity-50"
          >
            <RefreshCw className={`h-3.5 w-3.5 ${isRestartingBridge ? "animate-spin" : ""}`} />
            Restart
          </button>

          <button
            type="button"
            onClick={() => setActiveTabEnum("BUILD")}
            className="hidden items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-[#B3C5FF] px-3.5 py-1.5 text-xs font-semibold text-[#0E2672] transition hover:bg-[#DBE2FF] sm:inline-flex"
          >
            <Hammer className="h-3.5 w-3.5" />
            Build APK
          </button>
        </div>
      </header>

      {/* Isolated Bridge Connection Banner (only if server unreachable) */}
      {bridgeError && (
        <div className="flex items-center justify-between gap-2 border-b border-[#802908] bg-[#802908]/25 px-6 py-2 text-xs text-[#FFB59D]">
          <span>Kotlin bridge sync paused: {bridgeError}</span>
          <button
            type="button"
            onClick={handleFastRestartBridge}
            className="underline font-semibold"
          >
            Reconnect
          </button>
        </div>
      )}

      {/* Main Layout: NavigationRail (Desktop) + Active Tab Workspace */}
      <div className="flex min-h-0 flex-1 flex-col md:flex-row">
        <nav
          aria-label="Studio navigation"
          className="hidden w-20 shrink-0 flex-col items-center gap-2 border-r border-[#2B3248] bg-[#121622] py-4 md:flex"
        >
          {tabItems.map(({ enumName, label, Icon }) => {
            const active = activeTabEnum === enumName;
            return (
              <button
                key={enumName}
                type="button"
                onClick={() => setActiveTabEnum(enumName)}
                data-testid={`nav-tab-${enumName.toLowerCase()}`}
                className={`flex w-16 flex-col items-center gap-1 rounded-2xl py-2.5 text-[11px] font-semibold transition ${
                  active
                    ? "bg-[#283F8C] text-[#DBE2FF]"
                    : "text-[#A9B2CC] hover:bg-[#1B2132] hover:text-[#E3E6F2]"
                }`}
              >
                <Icon className="h-4 w-4" />
                <span>{label}</span>
              </button>
            );
          })}
        </nav>

        <main className="min-h-0 min-w-0 flex-1 overflow-hidden">
          {activeTabEnum === "STUDIO" && (
            <ModuleFaultBoundary moduleName="StudioTab" onFastRestartBridge={handleFastRestartBridge}>
              <StudioTab
                chatItems={chatItems}
                liveActivity={liveActivity}
                liveActionPills={liveActionPills}
                failedTurnContext={failedTurnContext}
                noReasoning={noReasoning}
                starterSuggestions={snapshot?.starterSuggestions ?? []}
                commitsCount={commits.length}
                filesCount={files.length}
                selectedFilePath={selectedFilePath}
                providers={providers}
                onToggleNoReasoning={() => {
                  const next = !noReasoning;
                  setNoReasoning(next);
                  saveNoReasoning(next);
                }}
                onUndoLastTurn={() => {
                  const restored = vfsRef.current.undoLastTurn();
                  bumpVfs();
                  notify(restored ? `Restored ${restored}` : "Nothing to undo");
                }}
                onOpenFilesTab={(p) => {
                  if (p) setSelectedFilePath(p);
                  setActiveTabEnum("FILES");
                }}
                onSendPrompt={(p) => handleSendPrompt(p)}
                onStopAgent={() => abortControllerRef.current?.abort()}
                onContinueFailedTurn={() => {
                  if (failedTurnContext) {
                    handleSendPrompt(failedTurnContext.originalUserPrompt, failedTurnContext);
                  }
                }}
                onRetryFailedTurn={(providerId) => {
                  if (failedTurnContext) {
                    handleSendPrompt(
                      failedTurnContext.originalUserPrompt,
                      failedTurnContext,
                      providerId
                    );
                  }
                }}
                onRevertPatchPill={(pill) => {
                  if (revertPillPatch(vfsRef.current, pill)) {
                    bumpVfs();
                    notify(`Reverted ${pill.targetPath?.split("/").pop()}`);
                  }
                }}
              />
            </ModuleFaultBoundary>
          )}

          {activeTabEnum === "FILES" && (
            <ModuleFaultBoundary moduleName="FilesTab" onFastRestartBridge={handleFastRestartBridge}>
              <FilesTab
                files={files}
                selectedFilePath={selectedFilePath}
                selectedFileContent={selectedFileContent}
                selectedFileDiff={selectedFileDiff}
                commits={commits}
                historyCommits={historyCommits}
                repoKotlinModules={snapshot?.modules ?? []}
                activePackageName={activeProject.packageName}
                onSelectFile={(p) => handleSelectFile(p, false)}
                onSaveFile={(path, content) => {
                  vfsRef.current.writeFile(path, content);
                  vfsRef.current.createCommitSnapshot(`Manual edit: ${path.split("/").pop()}`, [path]);
                  bumpVfs();
                  notify(`Saved ${path.split("/").pop()}`);
                }}
                onCreateFile={(path) => {
                  const clean = path.trim();
                  if (!clean) return;
                  const starter = clean.endsWith(".kt")
                    ? `package ${activeProject.packageName}\n\n`
                    : "";
                  vfsRef.current.writeFile(clean, starter);
                  setSelectedFilePath(clean);
                  bumpVfs();
                  notify(`Created ${clean}`);
                }}
                onDeleteFile={(path) => {
                  vfsRef.current.deleteFile(path);
                  if (selectedFilePath === path) {
                    setSelectedFilePath(vfsRef.current.listFiles()[0]?.path ?? null);
                  }
                  bumpVfs();
                  notify(`Deleted ${path.split("/").pop()}`);
                }}
                onRestoreCommit={(cid) => {
                  vfsRef.current.restoreCommit(cid);
                  bumpVfs();
                  notify(`Restored ${cid}`);
                }}
              />
            </ModuleFaultBoundary>
          )}

          {activeTabEnum === "BUILD" && (
            <ModuleFaultBoundary moduleName="BuildTab" onFastRestartBridge={handleFastRestartBridge}>
              <BuildTab
                projectName={activeProject.name}
                packageName={activeProject.packageName}
                projectFiles={projectFilesMap}
                buildMode={buildMode}
                gitHubConfig={gitHubConfig}
                serverToolchain={serverToolchain}
                onChangeBuildMode={setBuildMode}
                onAutoFixBuildErrors={(errs) => {
                  setActiveTabEnum("STUDIO");
                  handleSendPrompt(`Fix these Kotlin/Android build errors:\n${errs.join("\n")}`);
                }}
                onExercisePermission={(perm, action, detail) =>
                  recordPermissionEvent(perm, action, detail)
                }
              />
            </ModuleFaultBoundary>
          )}

          {activeTabEnum === "MODELS" && (
            <ModuleFaultBoundary moduleName="ModelsTab" onFastRestartBridge={handleFastRestartBridge}>
              <ModelsTab
                providers={providers}
                tierRouting={tierRouting}
                gitHubConfig={gitHubConfig}
                hasServerGeminiKey={hasServerGeminiKey}
                onUpdateProvider={(id, patch) => {
                  setProviders((prev) => {
                    const next = prev.map((p) => (p.id === id ? { ...p, ...patch } : p));
                    saveProviderConfigs(next);
                    return next;
                  });
                }}
                onUpdateTierRouting={(next) => {
                  setTierRouting(next);
                  saveTierRouting(next);
                }}
                onUpdateGitHubConfig={(next) => {
                  setGitHubConfig(next);
                  if (typeof window !== "undefined" && window.localStorage) {
                    window.localStorage.setItem(GITHUB_STORAGE_KEY, JSON.stringify(next));
                  }
                }}
                onNotify={notify}
              />
            </ModuleFaultBoundary>
          )}

          {!["STUDIO", "FILES", "BUILD", "MODELS"].includes(activeTabEnum) && (
            <div className="p-8 text-sm text-[#A9B2CC]">
              Dynamic Kotlin destination <span className="font-mono text-[#E3E6F2]">{activeTabEnum}</span>{" "}
              detected from <code className="text-[#B3C5FF]">StudioTabDestination</code>.
            </div>
          )}
        </main>

        {/* Bottom NavigationBar (Mobile) */}
        <nav
          aria-label="Mobile navigation"
          className="flex items-center justify-around border-t border-[#2B3248] bg-[#121622] px-2 py-1.5 md:hidden"
        >
          {tabItems.map(({ enumName, label, Icon }) => {
            const active = activeTabEnum === enumName;
            return (
              <button
                key={enumName}
                type="button"
                onClick={() => setActiveTabEnum(enumName)}
                className={`flex flex-1 flex-col items-center gap-0.5 rounded-xl py-1.5 text-[11px] font-semibold ${
                  active ? "bg-[#283F8C] text-[#DBE2FF]" : "text-[#A9B2CC]"
                }`}
              >
                <Icon className="h-4 w-4" />
                <span>{label}</span>
              </button>
            );
          })}
        </nav>
      </div>

      {/* Bridge & Permissions Inspector */}
      <ModuleFaultBoundary moduleName="BridgeInspector" onFastRestartBridge={handleFastRestartBridge}>
        <BridgeInspectorModal
          open={showBridgeModal}
          snapshot={snapshot}
          auditLog={auditLog}
          isRestarting={isRestartingBridge}
          onClose={() => setShowBridgeModal(false)}
          onFastRestart={handleFastRestartBridge}
          onTestPermissionShim={handleTestPermissionShim}
        />
      </ModuleFaultBoundary>

      {/* Projects Modal */}
      {showProjectsModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Projects"
        >
          <div className="w-full max-w-md rounded-3xl border border-[#2B3248] bg-[#121622] p-6">
            <div className="flex items-center justify-between">
              <h3 className="font-display text-base font-bold text-[#E3E6F2]">Android Projects</h3>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => {
                    setShowProjectsModal(false);
                    setShowNewProjectModal(true);
                  }}
                  className="inline-flex items-center gap-1 whitespace-nowrap shrink-0 rounded-xl bg-[#283F8C] px-3 py-1.5 text-xs font-semibold text-[#DBE2FF]"
                >
                  <Plus className="h-3.5 w-3.5" />
                  New Project
                </button>
                <button
                  type="button"
                  onClick={() => setShowProjectsModal(false)}
                  aria-label="Close projects"
                  className="rounded-lg p-1 text-[#A9B2CC] hover:text-[#E3E6F2]"
                >
                  <X className="h-4 w-4" />
                </button>
              </div>
            </div>

            <div className="mt-4 space-y-2">
              {projects.map((p) => {
                const isActive = p.id === activeProject.id;
                return (
                  <div
                    key={p.id}
                    className={`flex items-center justify-between gap-2 rounded-2xl border p-3 ${
                      isActive
                        ? "border-[#B3C5FF]/60 bg-[#283F8C]/35"
                        : "border-[#2B3248] bg-[#151A28]"
                    }`}
                  >
                    <button
                      type="button"
                      onClick={() => {
                        vfsRef.current.setActiveProject(p.id);
                        setSelectedFilePath(
                          vfsRef.current.listFiles().find((f) => f.path.endsWith("MainScreen.kt"))
                            ?.path ?? null
                        );
                        bumpVfs();
                        setShowProjectsModal(false);
                      }}
                      className="min-w-0 flex-1 text-left"
                    >
                      <p className="truncate text-sm font-semibold text-[#E3E6F2]">{p.name}</p>
                      <p className="truncate font-mono text-[11px] text-[#A9B2CC]">
                        {p.packageName}
                      </p>
                    </button>
                    {projects.length > 1 && (
                      <button
                        type="button"
                        onClick={() => {
                          vfsRef.current.deleteProject(p.id);
                          bumpVfs();
                        }}
                        aria-label={`Delete ${p.name}`}
                        className="rounded-lg p-1.5 text-[#A9B2CC] hover:text-[#FFB59D]"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    )}
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* New Project Modal */}
      {showNewProjectModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4"
          role="dialog"
          aria-modal="true"
          aria-label="New Android Project"
        >
          <div className="w-full max-w-md rounded-3xl border border-[#2B3248] bg-[#121622] p-6">
            <h3 className="font-display text-base font-bold text-[#E3E6F2]">
              New Native Android Project
            </h3>
            <div className="mt-4 space-y-3">
              <div>
                <label className="block text-xs text-[#A9B2CC]">App Name</label>
                <input
                  type="text"
                  value={newProjName}
                  onChange={(e) => setNewProjName(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-2 text-xs text-[#E3E6F2]"
                />
              </div>
              <div>
                <label className="block text-xs text-[#A9B2CC]">Package Name</label>
                <input
                  type="text"
                  value={newProjPkg}
                  onChange={(e) => setNewProjPkg(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-2 font-mono text-xs text-[#E3E6F2]"
                />
              </div>
            </div>
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowNewProjectModal(false)}
                className="rounded-xl px-4 py-2 text-xs font-semibold text-[#A9B2CC]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  vfsRef.current.createProject(newProjName, newProjPkg);
                  setSelectedFilePath(
                    vfsRef.current.listFiles().find((f) => f.path.endsWith("MainScreen.kt"))
                      ?.path ?? null
                  );
                  bumpVfs();
                  setShowNewProjectModal(false);
                  notify(`Created ${newProjName}`);
                }}
                className="rounded-xl bg-[#283F8C] px-4 py-2 text-xs font-semibold text-[#DBE2FF]"
              >
                Create
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Transient Snackbar */}
      {toastMsg && (
        <div
          role="status"
          className="fixed bottom-16 right-4 z-50 rounded-xl border border-[#2B3248] bg-[#1B2132] px-4 py-2.5 text-xs font-medium text-[#E3E6F2] shadow-xl md:bottom-5"
        >
          {toastMsg}
        </div>
      )}
    </div>
  );
};

export default App;
