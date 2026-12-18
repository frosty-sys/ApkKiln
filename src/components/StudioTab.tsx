import React, { useMemo, useRef, useState } from "react";
import {
  ChevronDown,
  ChevronRight,
  FolderOpen,
  RotateCcw,
  Send,
  Sparkles,
  Square,
  Undo2
} from "lucide-react";
import type {
  AgentActionPill,
  AgentLiveActivity,
  FailedTurnContext,
  ProviderConfig,
  StudioChatItem
} from "../runtime/aiProviders.ts";

interface StudioTabProps {
  chatItems: StudioChatItem[];
  liveActivity: AgentLiveActivity;
  liveActionPills: AgentActionPill[];
  failedTurnContext: FailedTurnContext | null;
  noReasoning: boolean;
  starterSuggestions: string[];
  commitsCount: number;
  filesCount: number;
  selectedFilePath: string | null;
  providers: ProviderConfig[];
  onToggleNoReasoning: () => void;
  onUndoLastTurn: () => void;
  onOpenFilesTab: (path?: string) => void;
  onSendPrompt: (prompt: string) => void;
  onStopAgent: () => void;
  onContinueFailedTurn: () => void;
  onRetryFailedTurn: (providerId: string) => void;
  onRevertPatchPill: (pill: AgentActionPill) => void;
}

export const StudioTab: React.FC<StudioTabProps> = ({
  chatItems,
  liveActivity,
  liveActionPills,
  failedTurnContext,
  noReasoning,
  starterSuggestions,
  commitsCount,
  filesCount,
  selectedFilePath,
  providers,
  onToggleNoReasoning,
  onUndoLastTurn,
  onOpenFilesTab,
  onSendPrompt,
  onStopAgent,
  onContinueFailedTurn,
  onRetryFailedTurn,
  onRevertPatchPill
}) => {
  const [composerText, setComposerText] = useState("");
  const [showPartial, setShowPartial] = useState(false);
  const [retryProviderId, setRetryProviderId] = useState(
    providers.find((p) => p.enabled)?.id ?? "kilo"
  );
  const [expandedActionGroups, setExpandedActionGroups] = useState<Record<string, boolean>>({});
  const chatEndRef = useRef<HTMLDivElement>(null);

  const suggestions = useMemo(() => {
    if (starterSuggestions.length > 0) return starterSuggestions;
    return [
      "Add a Material 3 Expressive Settings screen with theme switcher",
      "Create a biometric-ready Vault screen using EncryptedSharedPreferences",
      "Build an offline Notes list screen with search and floating action button"
    ];
  }, [starterSuggestions]);

  const handleSubmit = (e?: React.FormEvent) => {
    e?.preventDefault();
    const trimmed = composerText.trim();
    if (!trimmed || liveActivity.isRunning) return;
    setComposerText("");
    onSendPrompt(trimmed);
    setTimeout(() => chatEndRef.current?.scrollIntoView({ behavior: "smooth" }), 80);
  };

  const toggleGroup = (id: string) => {
    setExpandedActionGroups((prev) => ({ ...prev, [id]: !prev[id] }));
  };

  return (
    <div className="flex h-full flex-col">
      {/* Studio Toolbar */}
      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#2B3248] bg-[#121622] px-4 py-2.5 sm:px-6">
        <div className="flex flex-wrap items-center gap-2 text-xs text-[#A9B2CC]">
          <span className="tabular-nums">{filesCount} workspace files</span>
          <span>·</span>
          <span className="tabular-nums">{commitsCount} snapshots</span>
          {selectedFilePath && (
            <>
              <span>·</span>
              <button
                type="button"
                onClick={() => onOpenFilesTab(selectedFilePath)}
                className="font-mono text-[#B3C5FF] hover:underline"
              >
                {selectedFilePath.split("/").pop()}
              </button>
            </>
          )}
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={onToggleNoReasoning}
            aria-pressed={noReasoning}
            className={`whitespace-nowrap shrink-0 rounded-xl border px-3 py-1.5 text-xs font-semibold transition ${
              noReasoning
                ? "border-[#6FE0C2]/50 bg-[#005140] text-[#8DFCDD]"
                : "border-[#2B3248] bg-[#1B2132] text-[#A9B2CC] hover:text-[#E3E6F2]"
            }`}
          >
            {noReasoning ? "No Reasoning: On" : "No Reasoning: Off"}
          </button>

          <button
            type="button"
            onClick={onUndoLastTurn}
            disabled={commitsCount < 2 || liveActivity.isRunning}
            className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#1B2132] px-3 py-1.5 text-xs font-semibold text-[#E3E6F2] transition hover:bg-[#232A3E] disabled:opacity-40"
          >
            <Undo2 className="h-3.5 w-3.5" />
            Undo Turn
          </button>
        </div>
      </div>

      {/* Live Agent Activity Strip */}
      {liveActivity.isRunning && (
        <div className="flex items-center justify-between gap-3 border-b border-[#2B3248] bg-[#151A28] px-4 py-2.5 sm:px-6">
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2 text-xs font-semibold text-[#B3C5FF]">
              <Sparkles className="h-3.5 w-3.5 shrink-0 animate-spin" />
              <span className="truncate">{liveActivity.currentMicroTask}</span>
              <span className="shrink-0 font-mono text-[#A9B2CC] tabular-nums">
                Step {liveActivity.activeStep}/{liveActivity.maxSteps}
              </span>
              {liveActivity.tokensPerSecond > 0 && (
                <span className="shrink-0 font-mono text-[#6FE0C2] tabular-nums">
                  {liveActivity.tokensPerSecond} tok/s
                </span>
              )}
            </div>
            {liveActionPills.length > 0 && (
              <p className="mt-1 truncate font-mono text-[11px] text-[#A9B2CC]">
                Last op: {liveActionPills[liveActionPills.length - 1].title}
              </p>
            )}
          </div>
          <button
            type="button"
            onClick={onStopAgent}
            className="inline-flex items-center gap-1.5 whitespace-nowrap shrink-0 rounded-xl bg-[#93000A] px-3 py-1.5 text-xs font-semibold text-[#FFDAD6] hover:bg-[#B3141D]"
          >
            <Square className="h-3 w-3 fill-current" />
            Stop
          </button>
        </div>
      )}

      {/* Chat & Tool Output Stream */}
      <div className="flex-1 space-y-4 overflow-y-auto px-4 py-5 sm:px-6">
        {chatItems.map((item) => (
          <div
            key={item.id}
            className={`flex flex-col ${item.isUser ? "items-end" : "items-start"}`}
          >
            <div
              className={`max-w-3xl rounded-2xl border px-4 py-3 text-sm leading-relaxed ${
                item.isUser
                  ? "border-[#283F8C] bg-[#283F8C]/40 text-[#E3E6F2]"
                  : "border-[#2B3248] bg-[#151A28] text-[#E3E6F2]"
              }`}
            >
              {!item.isUser && (item.modelBadge || item.commitId) && (
                <div className="mb-1.5 flex flex-wrap items-center gap-2 text-[11px] text-[#A9B2CC]">
                  {item.modelBadge && <span className="font-mono text-[#B3C5FF]">{item.modelBadge}</span>}
                  {item.commitId && (
                    <>
                      <span>·</span>
                      <span className="font-mono text-[#6FE0C2]">{item.commitId}</span>
                    </>
                  )}
                </div>
              )}

              <div className="whitespace-pre-wrap">{item.message}</div>

              {item.actions.length > 0 && (
                <div className="mt-3 border-t border-[#2B3248] pt-2.5">
                  <button
                    type="button"
                    onClick={() => toggleGroup(item.id)}
                    className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#B3C5FF] hover:underline"
                  >
                    {expandedActionGroups[item.id] ? (
                      <ChevronDown className="h-3.5 w-3.5" />
                    ) : (
                      <ChevronRight className="h-3.5 w-3.5" />
                    )}
                    {item.actions.length} file & tool operations
                  </button>

                  {expandedActionGroups[item.id] && (
                    <div className="mt-2 space-y-1.5">
                      {item.actions.map((pill) => (
                        <div
                          key={pill.id}
                          className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-[#2B3248] bg-[#0E111A] px-3 py-2 text-xs"
                        >
                          <div className="min-w-0 flex-1">
                            <span className="font-mono font-semibold text-[#E3E6F2]">
                              {pill.title}
                            </span>
                            <span className="ml-2 text-[#A9B2CC]">{pill.detail}</span>
                            {(pill.linesAdded > 0 || pill.linesRemoved > 0) && (
                              <span className="ml-2 font-mono tabular-nums">
                                <span className="text-[#6FE0C2]">+{pill.linesAdded}</span>{" "}
                                <span className="text-[#FFB59D]">-{pill.linesRemoved}</span>
                              </span>
                            )}
                          </div>
                          <div className="flex items-center gap-1.5">
                            {pill.targetPath && (
                              <button
                                type="button"
                                onClick={() => onOpenFilesTab(pill.targetPath)}
                                className="inline-flex items-center gap-1 whitespace-nowrap shrink-0 rounded-lg border border-[#2B3248] bg-[#1B2132] px-2 py-1 text-[11px] font-medium text-[#E3E6F2] hover:bg-[#232A3E]"
                              >
                                <FolderOpen className="h-3 w-3" />
                                Open
                              </button>
                            )}
                            {pill.type === "FILE_PATCH" &&
                              pill.success &&
                              pill.matchedOriginal &&
                              !pill.reverted && (
                                <button
                                  type="button"
                                  onClick={() => onRevertPatchPill(pill)}
                                  className="inline-flex items-center gap-1 whitespace-nowrap shrink-0 rounded-lg border border-[#2B3248] bg-[#1B2132] px-2 py-1 text-[11px] font-medium text-[#FFB59D] hover:bg-[#232A3E]"
                                >
                                  <RotateCcw className="h-3 w-3" />
                                  Revert
                                </button>
                              )}
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              )}
            </div>
          </div>
        ))}

        {/* Starter Suggestions on initial empty chat */}
        {chatItems.length <= 1 && (
          <div className="mx-auto max-w-3xl rounded-2xl border border-[#2B3248] bg-[#151A28] p-4">
            <p className="text-xs font-semibold uppercase tracking-wider text-[#A9B2CC]">
              Quick Start Prompts (Synced from StudioTab.kt)
            </p>
            <div className="mt-3 flex flex-col gap-2">
              {suggestions.map((suggestion) => (
                <button
                  key={suggestion}
                  type="button"
                  onClick={() => setComposerText(suggestion)}
                  className="rounded-xl border border-[#2B3248] bg-[#1B2132] px-3.5 py-2.5 text-left text-xs font-medium text-[#E3E6F2] transition hover:border-[#B3C5FF]/50 hover:bg-[#232A3E]"
                >
                  {suggestion}
                </button>
              ))}
            </div>
          </div>
        )}

        {/* Cross-Model Failed Turn Recovery Card */}
        {failedTurnContext && (
          <div className="mx-auto max-w-3xl rounded-2xl border border-[#802908] bg-[#1B2132] p-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h4 className="font-display text-sm font-bold text-[#FFB59D]">
                  Turn Paused · Cross-Model Recovery Available
                </h4>
                <p className="mt-0.5 text-xs text-[#A9B2CC]">{failedTurnContext.errorReason}</p>
              </div>
              <button
                type="button"
                onClick={() => setShowPartial((p) => !p)}
                className="whitespace-nowrap shrink-0 rounded-lg border border-[#2B3248] bg-[#151A28] px-2.5 py-1 text-xs font-medium text-[#E3E6F2]"
              >
                {showPartial ? "Hide Partial" : "Inspect Partial"}
              </button>
            </div>

            {showPartial && failedTurnContext.partialAssistantOutput && (
              <pre className="mt-3 max-h-40 overflow-auto rounded-xl border border-[#2B3248] bg-[#0A0D14] p-3 font-mono text-xs text-[#E3E6F2]">
                {failedTurnContext.partialAssistantOutput}
              </pre>
            )}

            <div className="mt-3 flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={onContinueFailedTurn}
                className="whitespace-nowrap shrink-0 rounded-xl bg-[#283F8C] px-3.5 py-2 text-xs font-semibold text-[#DBE2FF] hover:bg-[#3450AD]"
              >
                Continue Same Model
              </button>
              <select
                value={retryProviderId}
                onChange={(e) => setRetryProviderId(e.target.value)}
                aria-label="Recovery AI Provider"
                className="rounded-xl border border-[#2B3248] bg-[#151A28] px-3 py-2 text-xs text-[#E3E6F2]"
              >
                {providers.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.displayName} ({p.selectedModel.split("/").pop()})
                  </option>
                ))}
              </select>
              <button
                type="button"
                onClick={() => onRetryFailedTurn(retryProviderId)}
                className="whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#151A28] px-3.5 py-2 text-xs font-semibold text-[#6FE0C2] hover:bg-[#232A3E]"
              >
                Retry with Selected
              </button>
            </div>
          </div>
        )}

        <div ref={chatEndRef} />
      </div>

      {/* Composer */}
      <form
        onSubmit={handleSubmit}
        className="border-t border-[#2B3248] bg-[#121622] px-4 py-3 sm:px-6"
      >
        <div className="mx-auto flex max-w-4xl items-end gap-2">
          <textarea
            value={composerText}
            onChange={(e) => setComposerText(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter" && !e.shiftKey) {
                e.preventDefault();
                handleSubmit();
              }
            }}
            rows={2}
            placeholder="Describe a Kotlin Compose screen, or type /commits..."
            aria-label="Studio prompt input"
            className="min-h-[44px] flex-1 resize-none rounded-2xl border border-[#2B3248] bg-[#1B2132] px-4 py-2.5 text-sm text-[#E3E6F2] placeholder-[#A9B2CC]/70 focus:border-[#B3C5FF] focus:outline-none"
          />
          <button
            type="submit"
            disabled={!composerText.trim() || liveActivity.isRunning}
            className="inline-flex h-11 items-center gap-1.5 whitespace-nowrap shrink-0 rounded-2xl bg-[#B3C5FF] px-4 text-sm font-semibold text-[#0E2672] transition hover:bg-[#DBE2FF] disabled:opacity-40"
          >
            <Send className="h-4 w-4" />
            Send
          </button>
        </div>
      </form>
    </div>
  );
};
