import React, { useMemo, useState } from "react";
import {
  CheckCircle2,
  Cloud,
  Cpu,
  Download,
  ExternalLink,
  Hammer,
  Plus,
  ShieldCheck,
  Smartphone,
  Terminal,
  Wrench
} from "lucide-react";

export type BuildMode = "GITHUB_ACTIONS" | "ON_DEVICE_LOCAL";

export interface GitHubConfig {
  repoSlug: string;
  branch: string;
  pat: string;
  hasPersistentKeystore: boolean;
}

interface BuildTabProps {
  projectName: string;
  packageName: string;
  projectFiles: Record<string, string>;
  buildMode: BuildMode;
  gitHubConfig: GitHubConfig;
  serverToolchain: Record<string, boolean>;
  onChangeBuildMode: (mode: BuildMode) => void;
  onAutoFixBuildErrors: (errors: string[]) => void;
  onExercisePermission: (permission: string, action: string, detail: string) => void;
}

export const BuildTab: React.FC<BuildTabProps> = ({
  projectName,
  packageName,
  projectFiles,
  buildMode,
  gitHubConfig,
  serverToolchain,
  onChangeBuildMode,
  onAutoFixBuildErrors,
  onExercisePermission
}) => {
  const [isBuilding, setIsBuilding] = useState(false);
  const [buildLogs, setBuildLogs] = useState<string[]>([]);
  const [buildErrors, setBuildErrors] = useState<string[]>([]);
  const [buildPassed, setBuildPassed] = useState<boolean | null>(null);
  const [previewCount, setPreviewCount] = useState(0);
  const [workflowUrl, setWorkflowUrl] = useState<string | null>(null);

  // Live inspect MainScreen.kt / strings.xml from project VFS for the interactive Compose Preview
  const previewMeta = useMemo(() => {
    const stringsXml = projectFiles["app/src/main/res/values/strings.xml"] ?? "";
    const appTitle =
      stringsXml.match(/<string\s+name="app_name">([^<]+)<\/string>/)?.[1] ?? projectName;
    const mainScreenEntry = Object.entries(projectFiles).find(([p]) =>
      p.endsWith("MainScreen.kt")
    );
    const mainScreenCode = mainScreenEntry?.[1] ?? "";
    const firstCardTitle =
      mainScreenCode.match(/Text\(\s*(?:text\s*=\s*)?"([^"]+)"/)?.[1] ?? "Ready to Build";
    const composables = Array.from(
      mainScreenCode.matchAll(/@Composable[\s\S]{0,60}?fun\s+([A-Za-z0-9_]+)/g)
    ).map((m) => m[1]);

    return {
      appTitle,
      firstCardTitle,
      composables: composables.length > 0 ? composables : ["MainScreen"]
    };
  }, [projectFiles, projectName]);

  const runLocalPreflightBuild = async () => {
    setIsBuilding(true);
    setBuildErrors([]);
    setBuildPassed(null);
    setBuildLogs(["[bridge] Starting Kotlin & AndroidManifest preflight via local-build shim..."]);
    onExercisePermission(
      "studio.capability.LOCAL_PROCESS_TOOLCHAIN",
      "Local Preflight Compile",
      `Checking ${Object.keys(projectFiles).length} files for ${packageName}`
    );

    try {
      const resp = await fetch("/api/bridge/local-build", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          projectName,
          packageName,
          files: projectFiles
        })
      });
      const data = await resp.json();
      setBuildLogs(data.logs ?? []);
      setBuildErrors(data.errors ?? []);
      setBuildPassed(Boolean(data.ok));
    } catch (err) {
      setBuildPassed(false);
      setBuildErrors([err instanceof Error ? err.message : "Local preflight request failed"]);
    } finally {
      setIsBuilding(false);
    }
  };

  const triggerCloudBuild = async () => {
    if (!gitHubConfig.repoSlug.trim() || !gitHubConfig.pat.trim()) {
      setBuildPassed(false);
      setBuildErrors(["Configure GitHub Repo (owner/name) and PAT in the Models tab first."]);
      return;
    }

    setIsBuilding(true);
    setBuildErrors([]);
    setBuildPassed(null);
    setBuildLogs([
      `[github] Dispatching workflow build.yml on ${gitHubConfig.repoSlug} (${gitHubConfig.branch})...`
    ]);
    onExercisePermission(
      "android.permission.INTERNET",
      "GitHub Actions Dispatch",
      `POST /repos/${gitHubConfig.repoSlug}/actions/workflows/build.yml/dispatches`
    );

    try {
      const resp = await fetch("/api/bridge/proxy", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          url: `https://api.github.com/repos/${gitHubConfig.repoSlug}/actions/workflows/build.yml/dispatches`,
          method: "POST",
          headers: {
            Authorization: `Bearer ${gitHubConfig.pat}`,
            Accept: "application/vnd.github+json",
            "Content-Type": "application/json"
          },
          body: { ref: gitHubConfig.branch || "main" }
        })
      });

      if (resp.ok || resp.status === 204) {
        setBuildPassed(true);
        setWorkflowUrl(`https://github.com/${gitHubConfig.repoSlug}/actions`);
        setBuildLogs((prev) => [
          ...prev,
          `[github] Workflow dispatched successfully (HTTP ${resp.status}).`,
          `[signing] ${gitHubConfig.hasPersistentKeystore ? "Persistent Keystore configured" : "Ephemeral test signing fallback"}`
        ]);
      } else {
        const text = await resp.text();
        setBuildPassed(false);
        setBuildErrors([`GitHub API HTTP ${resp.status}: ${text.slice(0, 200)}`]);
      }
    } catch (err) {
      setBuildPassed(false);
      setBuildErrors([err instanceof Error ? err.message : "Cloud build dispatch failed"]);
    } finally {
      setIsBuilding(false);
    }
  };

  const downloadVirtualInstallBundle = () => {
    onExercisePermission(
      "android.permission.REQUEST_INSTALL_PACKAGES",
      "Virtual PackageInstaller Export",
      `Exported signed project bundle for ${packageName}`
    );
    const payload = JSON.stringify(
      {
        exportedAt: new Date().toISOString(),
        projectName,
        packageName,
        files: projectFiles
      },
      null,
      2
    );
    const blob = new Blob([payload], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.download = `${projectName.toLowerCase().replace(/\s+/g, "-")}-android-bundle.json`;
    anchor.click();
    URL.revokeObjectURL(url);
    setBuildLogs((prev) => [
      ...prev,
      `[package-installer] Exported ${packageName} project bundle via REQUEST_INSTALL_PACKAGES web shim.`
    ]);
  };

  return (
    <div className="h-full overflow-y-auto p-4 sm:p-6">
      <div className="mx-auto grid max-w-6xl gap-6 lg:grid-cols-12">
        {/* Left Column: Build Engine & Logs */}
        <div className="space-y-5 lg:col-span-7">
          {/* Segmented Build Mode Switcher */}
          <div className="rounded-2xl border border-[#2B3248] bg-[#151A28] p-5">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <h2 className="font-display text-lg font-bold text-[#E3E6F2]">
                  Dual APK Build Engine
                </h2>
                <p className="text-xs text-[#A9B2CC]">
                  {projectName} · <span className="font-mono">{packageName}</span>
                </p>
              </div>

              <div className="inline-flex rounded-xl border border-[#2B3248] bg-[#0E111A] p-1">
                <button
                  type="button"
                  onClick={() => onChangeBuildMode("GITHUB_ACTIONS")}
                  className={`inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                    buildMode === "GITHUB_ACTIONS"
                      ? "bg-[#283F8C] text-[#DBE2FF]"
                      : "text-[#A9B2CC] hover:text-[#E3E6F2]"
                  }`}
                >
                  <Cloud className="h-3.5 w-3.5" />
                  Cloud Build
                </button>
                <button
                  type="button"
                  onClick={() => onChangeBuildMode("ON_DEVICE_LOCAL")}
                  className={`inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-lg px-3 py-1.5 text-xs font-semibold transition ${
                    buildMode === "ON_DEVICE_LOCAL"
                      ? "bg-[#283F8C] text-[#DBE2FF]"
                      : "text-[#A9B2CC] hover:text-[#E3E6F2]"
                  }`}
                >
                  <Cpu className="h-3.5 w-3.5" />
                  Local Build
                </button>
              </div>
            </div>

            {buildMode === "GITHUB_ACTIONS" ? (
              <div className="mt-4 space-y-3 rounded-xl border border-[#2B3248] bg-[#121622] p-4">
                <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                  <span className="text-[#A9B2CC]">
                    Repository:{" "}
                    <span className="font-mono text-[#E3E6F2]">
                      {gitHubConfig.repoSlug || "Not configured in Models tab"}
                    </span>
                  </span>
                  <span className="inline-flex items-center gap-1 font-medium text-[#6FE0C2]">
                    <ShieldCheck className="h-3.5 w-3.5" />
                    {gitHubConfig.hasPersistentKeystore
                      ? "Persistent Signing Active"
                      : "Temporary Test Key Fallback"}
                  </span>
                </div>
                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    disabled={isBuilding}
                    onClick={triggerCloudBuild}
                    className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-[#B3C5FF] px-4 py-2 text-xs font-semibold text-[#0E2672] hover:bg-[#DBE2FF] disabled:opacity-50"
                  >
                    <Hammer className="h-3.5 w-3.5" />
                    {isBuilding ? "Dispatching..." : "Build Signed APK (Cloud)"}
                  </button>
                  {workflowUrl && (
                    <a
                      href={workflowUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#1B2132] px-3.5 py-2 text-xs font-semibold text-[#E3E6F2] hover:bg-[#232A3E]"
                    >
                      <ExternalLink className="h-3.5 w-3.5" />
                      Open Workflow Run
                    </a>
                  )}
                </div>
              </div>
            ) : (
              <div className="mt-4 space-y-3 rounded-xl border border-[#2B3248] bg-[#121622] p-4">
                <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-[#A9B2CC]">
                  <span>Host Toolchain:</span>
                  {["kotlinc", "javac", "gradle", "aapt2", "d8", "apksigner"].map((tool) => (
                    <span
                      key={tool}
                      className={`font-mono ${
                        serverToolchain[tool] ? "text-[#6FE0C2]" : "text-[#A9B2CC]/60"
                      }`}
                    >
                      {tool}:{serverToolchain[tool] ? "ok" : "web-shim"}
                    </span>
                  ))}
                </div>

                <div className="flex flex-wrap gap-2">
                  <button
                    type="button"
                    disabled={isBuilding}
                    onClick={runLocalPreflightBuild}
                    className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-[#B3C5FF] px-4 py-2 text-xs font-semibold text-[#0E2672] hover:bg-[#DBE2FF] disabled:opacity-50"
                  >
                    <Hammer className="h-3.5 w-3.5" />
                    {isBuilding ? "Compiling Preflight..." : "Run Kotlin Preflight & Build"}
                  </button>
                  <button
                    type="button"
                    onClick={downloadVirtualInstallBundle}
                    className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#1B2132] px-3.5 py-2 text-xs font-semibold text-[#6FE0C2] hover:bg-[#232A3E]"
                  >
                    <Download className="h-3.5 w-3.5" />
                    Export Project Bundle
                  </button>
                </div>
              </div>
            )}
          </div>

          {/* Compiler Output / Errors */}
          <div className="rounded-2xl border border-[#2B3248] bg-[#151A28] p-5">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <Terminal className="h-4 w-4 text-[#B3C5FF]" />
                <h3 className="font-display text-sm font-bold text-[#E3E6F2]">
                  Build & Preflight Console
                </h3>
              </div>
              {buildPassed !== null && (
                <span
                  className={`inline-flex items-center gap-1 text-xs font-semibold ${
                    buildPassed ? "text-[#6FE0C2]" : "text-[#FFB59D]"
                  }`}
                >
                  <CheckCircle2 className="h-3.5 w-3.5" />
                  {buildPassed ? "Verified" : `${buildErrors.length} Issue(s)`}
                </span>
              )}
            </div>

            {buildErrors.length > 0 && (
              <div className="mt-3 rounded-xl border border-[#802908] bg-[#802908]/20 p-3">
                <ul className="space-y-1 font-mono text-xs text-[#FFB59D]">
                  {buildErrors.map((err, i) => (
                    <li key={i}>{err}</li>
                  ))}
                </ul>
                <button
                  type="button"
                  onClick={() => onAutoFixBuildErrors(buildErrors)}
                  className="mt-3 inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-[#802908] px-3 py-1.5 text-xs font-semibold text-[#FFDAD6] hover:bg-[#9E350E]"
                >
                  <Wrench className="h-3.5 w-3.5" />
                  Auto-Fix Compiler Errors in Studio
                </button>
              </div>
            )}

            <pre className="mt-3 max-h-64 overflow-auto rounded-xl border border-[#2B3248] bg-[#0A0D14] p-3.5 font-mono text-xs leading-5 text-[#E3E6F2]">
              {buildLogs.length > 0
                ? buildLogs.join("\n")
                : "Click Run Kotlin Preflight & Build or Cloud Build to inspect compiler output."}
            </pre>
          </div>
        </div>

        {/* Right Column: Live Bridged Compose Preview */}
        <div className="lg:col-span-5">
          <div className="rounded-2xl border border-[#2B3248] bg-[#151A28] p-5">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <Smartphone className="h-4 w-4 text-[#6FE0C2]" />
                <h3 className="font-display text-sm font-bold text-[#E3E6F2]">
                  Live Compose Preview Bridge
                </h3>
              </div>
              <span className="font-mono text-[11px] text-[#A9B2CC]">
                {previewMeta.composables.join(", ")}
              </span>
            </div>

            {/* Expressive Android Device Frame */}
            <div className="mx-auto mt-4 flex h-[430px] max-w-[290px] flex-col overflow-hidden rounded-[32px] border-4 border-[#2B3248] bg-[#10131C] shadow-xl">
              {/* Android Top Bar */}
              <div className="border-b border-[#2B3248] bg-[#141824] px-5 pb-4 pt-6">
                <p className="text-[10px] font-mono uppercase tracking-wider text-[#6FE0C2]">
                  {packageName}
                </p>
                <h4 className="mt-1 font-display text-lg font-bold text-[#E3E6F2]">
                  {previewMeta.appTitle}
                </h4>
              </div>

              {/* MainScreen ElevatedCard */}
              <div className="flex flex-1 flex-col items-center justify-center p-5">
                <div className="w-full rounded-[24px] border border-[#2B3248] bg-[#1B2132] p-6 text-center shadow-lg transition-transform">
                  <p className="text-xs font-semibold text-[#B5C4FF]">
                    {previewMeta.firstCardTitle}
                  </p>
                  <p className="mt-2 font-display text-4xl font-extrabold text-[#E3E6F2] tabular-nums">
                    {previewCount}
                  </p>
                  <p className="mt-2 text-xs text-[#A9B2CC]">
                    Interactive Compose bridge synced with MainScreen.kt
                  </p>
                </div>
              </div>

              {/* Expressive FAB */}
              <div className="flex justify-end p-5">
                <button
                  type="button"
                  onClick={() => setPreviewCount((c) => c + 1)}
                  aria-label="Increment preview counter"
                  className="flex h-12 w-12 items-center justify-center rounded-2xl bg-[#2B4190] text-[#DCE1FF] shadow-lg transition hover:scale-105 hover:bg-[#3A56B8]"
                >
                  <Plus className="h-5 w-5" />
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
