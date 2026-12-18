import React, { useMemo, useState } from "react";
import {
  Check,
  Code2,
  Diff,
  Edit3,
  FilePlus2,
  FolderGit2,
  History,
  RotateCcw,
  Save,
  Search,
  Trash2
} from "lucide-react";
import type { KotlinModuleReport } from "../bridge/kotlinScanner.ts";
import type {
  ArchivedHistoryCommit,
  VfsCommitSnapshot,
  VfsFileEntry
} from "../runtime/vfs.ts";

interface FilesTabProps {
  files: VfsFileEntry[];
  selectedFilePath: string | null;
  selectedFileContent: string;
  selectedFileDiff: string | null;
  commits: VfsCommitSnapshot[];
  historyCommits: ArchivedHistoryCommit[];
  repoKotlinModules: KotlinModuleReport[];
  activePackageName: string;
  onSelectFile: (path: string) => void;
  onSaveFile: (path: string, content: string) => void;
  onCreateFile: (path: string) => void;
  onDeleteFile: (path: string) => void;
  onRestoreCommit: (commitId: string) => void;
}

export const FilesTab: React.FC<FilesTabProps> = ({
  files,
  selectedFilePath,
  selectedFileContent,
  selectedFileDiff,
  commits,
  historyCommits,
  repoKotlinModules,
  activePackageName,
  onSelectFile,
  onSaveFile,
  onCreateFile,
  onDeleteFile,
  onRestoreCommit
}) => {
  const [explorerMode, setExplorerMode] = useState<"workspace" | "repo">("workspace");
  const [searchQuery, setSearchQuery] = useState("");
  const [isEditing, setIsEditing] = useState(false);
  const [draftContent, setDraftContent] = useState(selectedFileContent);
  const [showCommitsModal, setShowCommitsModal] = useState(false);
  const [showNewFileModal, setShowNewFileModal] = useState(false);
  const [showDiffModal, setShowDiffModal] = useState(false);
  const [newFilePath, setNewFilePath] = useState(
    `app/src/main/java/${activePackageName.replace(/\./g, "/")}/ui/NewScreen.kt`
  );
  const [repoFileView, setRepoFileView] = useState<{ path: string; content: string } | null>(null);

  React.useEffect(() => {
    setDraftContent(selectedFileContent);
    setIsEditing(false);
  }, [selectedFilePath, selectedFileContent]);

  const filteredFiles = useMemo(() => {
    if (!searchQuery.trim()) return files;
    const q = searchQuery.toLowerCase();
    return files.filter((f) => f.path.toLowerCase().includes(q));
  }, [files, searchQuery]);

  const filteredRepoModules = useMemo(() => {
    if (!searchQuery.trim()) return repoKotlinModules;
    const q = searchQuery.toLowerCase();
    return repoKotlinModules.filter((m) => m.relativePath.toLowerCase().includes(q));
  }, [repoKotlinModules, searchQuery]);

  const openRepoSource = async (relPath: string) => {
    const resp = await fetch(`/api/bridge/source?path=${encodeURIComponent(relPath)}`);
    const data = await resp.json();
    if (resp.ok && data.content) {
      setRepoFileView({ path: relPath, content: data.content });
    }
  };

  const extBadgeColor = (ext: string) => {
    if (ext === "kt") return "text-[#93C5FD] bg-[#283F8C]/40";
    if (ext === "xml") return "text-[#67E8F9] bg-[#0EA5E9]/15";
    if (ext === "kts") return "text-[#6FE0C2] bg-[#005140]/40";
    return "text-[#A9B2CC] bg-[#232A3E]";
  };

  const lines = useMemo(
    () => (isEditing ? draftContent : selectedFileContent).replace(/\r\n/g, "\n").split("\n"),
    [isEditing, draftContent, selectedFileContent]
  );

  return (
    <div className="flex h-full flex-col lg:flex-row">
      {/* Left Sidebar: File Explorer */}
      <div className="flex w-full flex-col border-b border-[#2B3248] bg-[#121622] lg:w-88 lg:border-b-0 lg:border-r">
        <div className="space-y-3 border-b border-[#2B3248] p-4">
          <div className="flex items-center justify-between gap-2">
            <div className="inline-flex rounded-xl border border-[#2B3248] bg-[#151A28] p-0.5">
              <button
                type="button"
                onClick={() => {
                  setExplorerMode("workspace");
                  setRepoFileView(null);
                }}
                className={`whitespace-nowrap shrink-0 rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                  explorerMode === "workspace"
                    ? "bg-[#283F8C] text-[#DBE2FF]"
                    : "text-[#A9B2CC] hover:text-[#E3E6F2]"
                }`}
              >
                Workspace ({files.length})
              </button>
              <button
                type="button"
                onClick={() => setExplorerMode("repo")}
                className={`whitespace-nowrap shrink-0 rounded-lg px-2.5 py-1 text-xs font-semibold transition ${
                  explorerMode === "repo"
                    ? "bg-[#283F8C] text-[#DBE2FF]"
                    : "text-[#A9B2CC] hover:text-[#E3E6F2]"
                }`}
              >
                Repo Kotlin ({repoKotlinModules.length})
              </button>
            </div>

            {explorerMode === "workspace" && (
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => setShowCommitsModal(true)}
                  aria-label="Open commits history"
                  className="rounded-xl border border-[#2B3248] bg-[#1B2132] p-1.5 text-[#A9B2CC] hover:text-[#E3E6F2]"
                >
                  <History className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setNewFilePath(
                      `app/src/main/java/${activePackageName.replace(/\./g, "/")}/ui/NewScreen.kt`
                    );
                    setShowNewFileModal(true);
                  }}
                  aria-label="Create new file"
                  className="inline-flex items-center gap-1 whitespace-nowrap shrink-0 rounded-xl bg-[#283F8C] px-2.5 py-1.5 text-xs font-semibold text-[#DBE2FF] hover:bg-[#3450AD]"
                >
                  <FilePlus2 className="h-3.5 w-3.5" />
                  File
                </button>
              </div>
            )}
          </div>

          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-[#A9B2CC]" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder={
                explorerMode === "workspace" ? "Filter project files..." : "Filter repo .kt files..."
              }
              aria-label="Search files"
              className="w-full rounded-xl border border-[#2B3248] bg-[#1B2132] py-2 pl-9 pr-3 text-xs text-[#E3E6F2] placeholder-[#A9B2CC]/70 focus:border-[#B3C5FF] focus:outline-none"
            />
          </div>
        </div>

        <div className="max-h-64 flex-1 space-y-1.5 overflow-y-auto p-3 lg:max-h-none">
          {explorerMode === "workspace"
            ? filteredFiles.map((entry) => {
                const fileName = entry.path.split("/").pop() ?? entry.path;
                const parentDir = entry.path.includes("/")
                  ? entry.path.slice(0, entry.path.lastIndexOf("/"))
                  : "";
                const isOpen = entry.path === selectedFilePath;
                return (
                  <div
                    key={entry.path}
                    className={`group flex items-center justify-between gap-2 rounded-xl border px-3 py-2 transition ${
                      isOpen
                        ? "border-[#B3C5FF]/50 bg-[#283F8C]/35"
                        : "border-[#2B3248] bg-[#151A28] hover:bg-[#1B2132]"
                    }`}
                  >
                    <button
                      type="button"
                      onClick={() => onSelectFile(entry.path)}
                      className="flex min-w-0 flex-1 items-center gap-2.5 text-left"
                    >
                      <span
                        className={`shrink-0 rounded-lg px-2 py-1 font-mono text-[10px] font-bold uppercase ${extBadgeColor(
                          entry.extension
                        )}`}
                      >
                        {entry.extension.slice(0, 3)}
                      </span>
                      <div className="min-w-0 flex-1">
                        <p className="truncate text-xs font-semibold text-[#E3E6F2]">{fileName}</p>
                        <p className="truncate text-[11px] text-[#A9B2CC] tabular-nums">
                          {parentDir ? `${parentDir} · ` : ""}
                          {entry.lineCount}L{entry.isModified ? " · modified" : ""}
                        </p>
                      </div>
                    </button>
                    {!entry.path.endsWith("MainActivity.kt") &&
                      !entry.path.endsWith("AndroidManifest.xml") && (
                        <button
                          type="button"
                          onClick={() => onDeleteFile(entry.path)}
                          aria-label={`Delete ${fileName}`}
                          className="rounded-lg p-1 text-[#A9B2CC] opacity-60 transition hover:bg-[#232A3E] hover:text-[#FFB59D] group-hover:opacity-100"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      )}
                  </div>
                );
              })
            : filteredRepoModules.map((mod) => (
                <button
                  key={mod.relativePath}
                  type="button"
                  onClick={() => openRepoSource(mod.relativePath)}
                  className={`flex w-full items-center gap-2.5 rounded-xl border px-3 py-2 text-left transition ${
                    repoFileView?.path === mod.relativePath
                      ? "border-[#6FE0C2]/50 bg-[#005140]/30"
                      : "border-[#2B3248] bg-[#151A28] hover:bg-[#1B2132]"
                  }`}
                >
                  <FolderGit2 className="h-4 w-4 shrink-0 text-[#6FE0C2]" />
                  <div className="min-w-0 flex-1">
                    <p className="truncate font-mono text-xs font-semibold text-[#E3E6F2]">
                      {mod.fileName}
                    </p>
                    <p className="truncate text-[11px] text-[#A9B2CC] tabular-nums">
                      {mod.moduleRole} · {mod.lineCount}L · {mod.composables.length} @Composable
                    </p>
                  </div>
                </button>
              ))}
        </div>
      </div>

      {/* Right Pane: Code Viewer & Editor */}
      <div className="flex min-w-0 flex-1 flex-col bg-[#0A0D14]">
        {explorerMode === "repo" ? (
          repoFileView ? (
            <>
              <div className="flex items-center justify-between gap-3 border-b border-[#2B3248] bg-[#151A28] px-5 py-3">
                <div className="min-w-0">
                  <p className="truncate font-mono text-xs font-semibold text-[#6FE0C2]">
                    Read-Only Bridged Repo Source · {repoFileView.path}
                  </p>
                  <p className="text-[11px] text-[#A9B2CC]">
                    Live auto-synced directly from disk. Bridge edits do not alter original Kotlin files.
                  </p>
                </div>
              </div>
              <pre className="flex-1 overflow-auto p-4 font-mono text-xs leading-5 text-[#E3E6F2]">
                {repoFileView.content}
              </pre>
            </>
          ) : (
            <div className="flex flex-1 flex-col items-center justify-center p-8 text-center">
              <Code2 className="h-8 w-8 text-[#6FE0C2]" />
              <h3 className="mt-3 font-display text-base font-bold text-[#E3E6F2]">
                Live Bridged Kotlin Sources
              </h3>
              <p className="mt-1 max-w-md text-xs text-[#A9B2CC]">
                Select any Kotlin module on the left to inspect the exact repository source being
                translated by the TypeScript bridge.
              </p>
            </div>
          )
        ) : selectedFilePath ? (
          <>
            <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#2B3248] bg-[#151A28] px-5 py-3">
              <div className="min-w-0">
                <p className="truncate font-mono text-sm font-semibold text-[#E3E6F2]">
                  {selectedFilePath}
                </p>
                <p className="text-[11px] text-[#A9B2CC] tabular-nums">{lines.length} lines</p>
              </div>
              <div className="flex items-center gap-2">
                {selectedFileDiff && (
                  <button
                    type="button"
                    onClick={() => setShowDiffModal(true)}
                    className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-1.5 text-xs font-semibold text-[#E3E6F2] hover:bg-[#232A3E]"
                  >
                    <Diff className="h-3.5 w-3.5" />
                    Diff
                  </button>
                )}
                {isEditing ? (
                  <button
                    type="button"
                    onClick={() => {
                      onSaveFile(selectedFilePath, draftContent);
                      setIsEditing(false);
                    }}
                    className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-[#6FE0C2] px-3.5 py-1.5 text-xs font-semibold text-[#00382C] hover:bg-[#8DFCDD]"
                  >
                    <Save className="h-3.5 w-3.5" />
                    Save
                  </button>
                ) : (
                  <button
                    type="button"
                    onClick={() => setIsEditing(true)}
                    className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#1B2132] px-3.5 py-1.5 text-xs font-semibold text-[#E3E6F2] hover:bg-[#232A3E]"
                  >
                    <Edit3 className="h-3.5 w-3.5" />
                    Edit
                  </button>
                )}
              </div>
            </div>

            {isEditing ? (
              <textarea
                value={draftContent}
                onChange={(e) => setDraftContent(e.target.value)}
                aria-label="Code editor"
                spellCheck={false}
                className="flex-1 resize-none bg-[#0A0D14] p-4 font-mono text-xs leading-6 text-[#E3E6F2] focus:outline-none"
              />
            ) : (
              <div className="flex-1 overflow-auto py-3">
                {lines.map((lineText, idx) => (
                  <div
                    key={idx}
                    className="flex px-4 font-mono text-xs leading-5 hover:bg-[#151A28]/60"
                  >
                    <span className="w-10 shrink-0 select-none pr-3 text-right text-[#A9B2CC]/50 tabular-nums">
                      {idx + 1}
                    </span>
                    <span className="whitespace-pre text-[#E3E6F2]">{lineText}</span>
                  </div>
                ))}
              </div>
            )}
          </>
        ) : (
          <div className="flex flex-1 items-center justify-center text-sm text-[#A9B2CC]">
            Select a file to view or edit.
          </div>
        )}
      </div>

      {/* Commits Modal */}
      {showCommitsModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Commits and snapshots"
        >
          <div className="flex max-h-[80vh] w-full max-w-xl flex-col overflow-hidden rounded-3xl border border-[#2B3248] bg-[#121622]">
            <div className="flex items-center justify-between border-b border-[#2B3248] px-6 py-4">
              <h3 className="font-display text-base font-bold text-[#E3E6F2]">
                /commits ({commits.length} Snapshots · {historyCommits.length} Archived)
              </h3>
              <button
                type="button"
                onClick={() => setShowCommitsModal(false)}
                className="rounded-lg px-2.5 py-1 text-xs font-semibold text-[#A9B2CC] hover:text-[#E3E6F2]"
              >
                Close
              </button>
            </div>
            <div className="flex-1 space-y-2.5 overflow-y-auto p-5">
              {commits
                .slice()
                .reverse()
                .map((snap) => (
                  <div
                    key={snap.commitId}
                    className="flex items-center justify-between gap-3 rounded-2xl border border-[#2B3248] bg-[#151A28] p-4"
                  >
                    <div className="min-w-0 flex-1">
                      <p className="font-mono text-xs font-semibold text-[#B3C5FF]">
                        {snap.commitId} · {new Date(snap.timestampMs).toLocaleTimeString()}
                      </p>
                      <p className="mt-1 truncate text-sm text-[#E3E6F2]">{snap.message}</p>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        onRestoreCommit(snap.commitId);
                        setShowCommitsModal(false);
                      }}
                      className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-[#283F8C] px-3 py-1.5 text-xs font-semibold text-[#DBE2FF] hover:bg-[#3450AD]"
                    >
                      <RotateCcw className="h-3.5 w-3.5" />
                      Restore
                    </button>
                  </div>
                ))}
            </div>
          </div>
        </div>
      )}

      {/* New File Modal */}
      {showNewFileModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4"
          role="dialog"
          aria-modal="true"
          aria-label="New file"
        >
          <div className="w-full max-w-md rounded-3xl border border-[#2B3248] bg-[#121622] p-6">
            <h3 className="font-display text-base font-bold text-[#E3E6F2]">Create Workspace File</h3>
            <input
              type="text"
              value={newFilePath}
              onChange={(e) => setNewFilePath(e.target.value)}
              aria-label="Relative file path"
              className="mt-4 w-full rounded-xl border border-[#2B3248] bg-[#1B2132] px-3.5 py-2.5 font-mono text-xs text-[#E3E6F2] focus:border-[#B3C5FF] focus:outline-none"
            />
            <div className="mt-5 flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowNewFileModal(false)}
                className="rounded-xl px-4 py-2 text-xs font-semibold text-[#A9B2CC] hover:text-[#E3E6F2]"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  onCreateFile(newFilePath);
                  setShowNewFileModal(false);
                  setIsEditing(true);
                }}
                className="inline-flex items-center gap-1.5 rounded-xl bg-[#283F8C] px-4 py-2 text-xs font-semibold text-[#DBE2FF] hover:bg-[#3450AD]"
              >
                <Check className="h-3.5 w-3.5" />
                Create
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Diff Modal */}
      {showDiffModal && selectedFileDiff && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Diff preview"
        >
          <div className="flex max-h-[78vh] w-full max-w-2xl flex-col overflow-hidden rounded-3xl border border-[#2B3248] bg-[#121622]">
            <div className="flex items-center justify-between border-b border-[#2B3248] px-6 py-4">
              <h3 className="font-display text-base font-bold text-[#E3E6F2]">Diff Preview</h3>
              <button
                type="button"
                onClick={() => setShowDiffModal(false)}
                className="text-xs font-semibold text-[#A9B2CC] hover:text-[#E3E6F2]"
              >
                Close
              </button>
            </div>
            <pre className="flex-1 overflow-auto bg-[#0A0D14] p-4 font-mono text-xs leading-5">
              {selectedFileDiff.split("\n").map((line, i) => (
                <div
                  key={i}
                  className={
                    line.startsWith("+")
                      ? "text-[#6FE0C2]"
                      : line.startsWith("-")
                        ? "text-[#FFB59D]"
                        : "text-[#E3E6F2]"
                  }
                >
                  {line}
                </div>
              ))}
            </pre>
          </div>
        </div>
      )}
    </div>
  );
};
