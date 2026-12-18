import React, { useMemo, useState } from "react";
import {
  AlertTriangle,
  CheckCircle2,
  Code2,
  Cpu,
  RefreshCw,
  ShieldCheck,
  X
} from "lucide-react";
import type { KotlinBridgeSnapshot, KotlinModuleReport } from "../bridge/kotlinScanner.ts";
import type { PermissionAuditEntry } from "../bridge/permissionShims.ts";

interface BridgeInspectorModalProps {
  open: boolean;
  snapshot: KotlinBridgeSnapshot | null;
  auditLog: PermissionAuditEntry[];
  isRestarting: boolean;
  onClose: () => void;
  onFastRestart: () => void;
  onTestPermissionShim: (permission: string) => void;
}

export const BridgeInspectorModal: React.FC<BridgeInspectorModalProps> = ({
  open,
  snapshot,
  auditLog,
  isRestarting,
  onClose,
  onFastRestart,
  onTestPermissionShim
}) => {
  const [section, setSection] = useState<"permissions" | "modules" | "audit">("permissions");
  const [selectedSource, setSelectedSource] = useState<{ path: string; content: string } | null>(null);
  const [loadingSource, setLoadingSource] = useState(false);

  const groupedModules = useMemo(() => {
    if (!snapshot) return [];
    return snapshot.modules;
  }, [snapshot]);

  if (!open || !snapshot) return null;

  const inspectKotlinSource = async (mod: KotlinModuleReport) => {
    setLoadingSource(true);
    try {
      const resp = await fetch(`/api/bridge/source?path=${encodeURIComponent(mod.relativePath)}`);
      const data = await resp.json();
      if (resp.ok && data.content) {
        setSelectedSource({ path: mod.relativePath, content: data.content });
      }
    } finally {
      setLoadingSource(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-xs"
      role="dialog"
      aria-modal="true"
      aria-label="Kotlin-to-TypeScript Bridge Inspector"
    >
      <div className="flex max-h-[88vh] w-full max-w-4xl flex-col overflow-hidden rounded-3xl border border-[#2B3248] bg-[#121622] shadow-2xl">
        {/* Header */}
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#2B3248] px-6 py-4">
          <div className="min-w-0">
            <h2 className="font-display text-lg font-bold text-[#E3E6F2]">
              Kotlin-to-Browser Bridge & Permission Shims
            </h2>
            <p className="mt-0.5 text-xs text-[#A9B2CC] tabular-nums">
              Epoch #{snapshot.bridgeEpoch} · {snapshot.totalKotlinFiles} Kotlin modules synced ·{" "}
              {snapshot.permissionsMatrix.length} permissions virtualized · {snapshot.scanDurationMs}ms scan
            </p>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onFastRestart}
              disabled={isRestarting}
              className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-[#283F8C] px-3.5 py-2 text-xs font-semibold text-[#DBE2FF] transition hover:bg-[#3450AD] disabled:opacity-50"
              data-testid="modal-fast-restart-btn"
            >
              <RefreshCw className={`h-3.5 w-3.5 ${isRestarting ? "animate-spin" : ""}`} />
              {isRestarting ? "Restarting..." : "Fast Restart Bridge"}
            </button>
            <button
              type="button"
              onClick={onClose}
              aria-label="Close bridge inspector"
              className="rounded-xl border border-[#2B3248] bg-[#1B2132] p-2 text-[#A9B2CC] transition hover:bg-[#232A3E] hover:text-[#E3E6F2]"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* Section Tabs */}
        <div className="flex items-center gap-2 border-b border-[#2B3248] bg-[#151A28] px-6 py-2.5">
          <button
            type="button"
            onClick={() => {
              setSelectedSource(null);
              setSection("permissions");
            }}
            className={`inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl px-3.5 py-1.5 text-xs font-semibold transition ${
              section === "permissions"
                ? "bg-[#283F8C] text-[#DBE2FF]"
                : "text-[#A9B2CC] hover:bg-[#1B2132] hover:text-[#E3E6F2]"
            }`}
          >
            <ShieldCheck className="h-3.5 w-3.5" />
            Permission Shims ({snapshot.permissionsMatrix.length})
          </button>
          <button
            type="button"
            onClick={() => setSection("modules")}
            className={`inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl px-3.5 py-1.5 text-xs font-semibold transition ${
              section === "modules"
                ? "bg-[#283F8C] text-[#DBE2FF]"
                : "text-[#A9B2CC] hover:bg-[#1B2132] hover:text-[#E3E6F2]"
            }`}
          >
            <Cpu className="h-3.5 w-3.5" />
            Kotlin Modules ({snapshot.totalKotlinFiles})
          </button>
          <button
            type="button"
            onClick={() => {
              setSelectedSource(null);
              setSection("audit");
            }}
            className={`inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl px-3.5 py-1.5 text-xs font-semibold transition ${
              section === "audit"
                ? "bg-[#283F8C] text-[#DBE2FF]"
                : "text-[#A9B2CC] hover:bg-[#1B2132] hover:text-[#E3E6F2]"
            }`}
          >
            <Code2 className="h-3.5 w-3.5" />
            Runtime Events ({auditLog.length})
          </button>
        </div>

        {/* Body */}
        <div className="flex-1 overflow-y-auto p-6">
          {selectedSource ? (
            <div>
              <div className="mb-3 flex items-center justify-between gap-2">
                <p className="font-mono text-xs text-[#B3C5FF]">{selectedSource.path}</p>
                <button
                  type="button"
                  onClick={() => setSelectedSource(null)}
                  className="whitespace-nowrap shrink-0 rounded-lg border border-[#2B3248] bg-[#1B2132] px-3 py-1 text-xs font-medium text-[#E3E6F2] hover:bg-[#232A3E]"
                >
                  Back to Modules
                </button>
              </div>
              <pre className="max-h-[55vh] overflow-auto rounded-2xl border border-[#2B3248] bg-[#0A0D14] p-4 font-mono text-xs leading-5 text-[#E3E6F2]">
                {selectedSource.content}
              </pre>
            </div>
          ) : section === "permissions" ? (
            <div className="space-y-3">
              <div className="rounded-2xl border border-[#2B3248] bg-[#151A28] p-4 text-xs text-[#A9B2CC]">
                Automatically reads <code className="text-[#E3E6F2]">app/src/main/AndroidManifest.xml</code> and{" "}
                <code className="text-[#E3E6F2]">app/src/main/java/**/*.kt</code>. Any Android permission or
                platform API added in Kotlin is translated to browser-safe shims without changing Kotlin code.
              </div>
              {snapshot.permissionsMatrix.map((shim) => (
                <div
                  key={shim.androidPermission}
                  className="flex flex-col gap-3 rounded-2xl border border-[#2B3248] bg-[#151A28] p-4 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-mono text-sm font-semibold text-[#E3E6F2]">
                        {shim.shortName}
                      </span>
                      <span className="text-xs text-[#6FE0C2]">
                        {shim.status} · {shim.webBridgeMode}
                      </span>
                    </div>
                    <p className="mt-1 text-xs text-[#A9B2CC]">{shim.description}</p>
                    <p className="mt-1.5 font-mono text-[11px] text-[#B3C5FF]">
                      Target: {shim.webApiTarget}
                    </p>
                    {shim.detectedInFiles.length > 0 && (
                      <p className="mt-1 truncate text-[11px] text-[#A9B2CC]">
                        Bridged from:{" "}
                        {shim.detectedInFiles.map((f) => f.split("/").pop()).join(", ")}
                      </p>
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={() => onTestPermissionShim(shim.androidPermission)}
                    className="whitespace-nowrap shrink-0 self-start rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-1.5 text-xs font-semibold text-[#E3E6F2] transition hover:bg-[#232A3E] sm:self-center"
                  >
                    Verify Shim
                  </button>
                </div>
              ))}
            </div>
          ) : section === "modules" ? (
            <div className="space-y-2.5">
              {loadingSource && (
                <p className="text-xs text-[#B3C5FF]">Loading read-only Kotlin file...</p>
              )}
              {groupedModules.map((mod) => (
                <div
                  key={mod.relativePath}
                  className="flex flex-col gap-2 rounded-2xl border border-[#2B3248] bg-[#151A28] p-4 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-2">
                      {mod.status === "ok" ? (
                        <CheckCircle2 className="h-4 w-4 shrink-0 text-[#6FE0C2]" />
                      ) : (
                        <AlertTriangle className="h-4 w-4 shrink-0 text-[#FFB59D]" />
                      )}
                      <span className="truncate font-mono text-sm font-semibold text-[#E3E6F2]">
                        {mod.fileName}
                      </span>
                      <span className="text-xs text-[#A9B2CC] tabular-nums">
                        {mod.moduleRole} · {mod.lineCount}L
                      </span>
                    </div>
                    <p className="mt-1 truncate font-mono text-[11px] text-[#A9B2CC]">
                      {mod.relativePath}
                    </p>
                    {mod.composables.length > 0 && (
                      <p className="mt-1 text-xs text-[#B3C5FF]">
                        @Composable: {mod.composables.map((c) => c.name).join(", ")}
                      </p>
                    )}
                    {mod.warnings.length > 0 && (
                      <p className="mt-1 text-xs text-[#FFB59D]">{mod.warnings.join(" · ")}</p>
                    )}
                  </div>
                  <button
                    type="button"
                    onClick={() => inspectKotlinSource(mod)}
                    className="whitespace-nowrap shrink-0 self-start rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-1.5 text-xs font-semibold text-[#E3E6F2] transition hover:bg-[#232A3E] sm:self-center"
                  >
                    View Kotlin
                  </button>
                </div>
              ))}
            </div>
          ) : (
            <div className="space-y-2">
              {auditLog.length === 0 ? (
                <p className="py-8 text-center text-sm text-[#A9B2CC]">
                  No permission shim calls recorded in this session yet.
                </p>
              ) : (
                auditLog
                  .slice()
                  .reverse()
                  .map((entry) => (
                    <div
                      key={entry.id}
                      className="flex items-center justify-between gap-3 rounded-xl border border-[#2B3248] bg-[#151A28] px-4 py-2.5 text-xs"
                    >
                      <div className="min-w-0">
                        <span className="font-mono font-semibold text-[#E3E6F2]">
                          {entry.permission.split(".").pop()}
                        </span>{" "}
                        <span className="text-[#A9B2CC]">— {entry.action}</span>
                        <p className="truncate text-[11px] text-[#A9B2CC]">{entry.detail}</p>
                      </div>
                      <span className="shrink-0 font-mono text-[11px] text-[#6FE0C2] tabular-nums">
                        {new Date(entry.timestampMs).toLocaleTimeString()}
                      </span>
                    </div>
                  ))
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
