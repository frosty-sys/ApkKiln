import type { BridgedProviderSpec } from "../bridge/kotlinScanner.ts";
import { isOutputTruncated, parseXmlTurn, stitchContinuation } from "./xmlProtocol.ts";
import type { ModelSmartnessTier } from "./xmlProtocol.ts";
import { revertAppliedPatch } from "./surgicalPatch.ts";
import type { VirtualFileSystem } from "./vfs.ts";

export interface ProviderConfig {
  id: string;
  enumName: string;
  displayName: string;
  isFreeZeroKey: boolean;
  enabled: boolean;
  baseUrl: string;
  apiKey: string;
  selectedModel: string;
  availableModels: string[];
  tierOverride: ModelSmartnessTier | null;
}

export interface TierRoutingConfig {
  singleModelMode: boolean;
  singleModelProviderId: string;
  architectProviderId: string;
  builderProviderId: string;
  workerProviderId: string;
}

export type ToolActionType =
  | "PLAN"
  | "FILE_READ"
  | "FILE_WRITE"
  | "FILE_PATCH"
  | "FILE_MOVE"
  | "FILE_COPY"
  | "FILE_DELETE"
  | "HISTORY_READ"
  | "WEB_OPEN"
  | "SPAWN_AGENT";

export interface AgentActionPill {
  id: string;
  type: ToolActionType;
  title: string;
  targetPath?: string;
  detail: string;
  success: boolean;
  tier: ModelSmartnessTier;
  linesAdded: number;
  linesRemoved: number;
  matchedOriginal?: string;
  appliedReplacement?: string;
  reverted?: boolean;
}

export interface StudioChatItem {
  id: string;
  isUser: boolean;
  message: string;
  actions: AgentActionPill[];
  modelBadge: string;
  tier?: ModelSmartnessTier;
  commitId?: string;
  timestampMs: number;
}

export interface AgentLiveActivity {
  isRunning: boolean;
  currentMicroTask: string;
  activeStep: number;
  maxSteps: number;
  activeTier: ModelSmartnessTier;
  activeModelName: string;
  tokensPerSecond: number;
  activeSubAgentsCount: number;
}

export interface ChatTurnMessage {
  role: "system" | "user" | "assistant";
  content: string;
}

export interface FailedTurnContext {
  originalUserPrompt: string;
  failedModelId: string;
  agentSteps: ChatTurnMessage[];
  partialAssistantOutput: string;
  completedOuterSteps: number;
  errorReason: string;
}

const PROVIDERS_STORAGE_KEY = "apkkiln_providers_v1";
const ROUTING_STORAGE_KEY = "apkkiln_tier_routing_v1";
const NO_REASONING_KEY = "apkkiln_no_reasoning_v1";

export function classifyModelSmartness(modelId: string): ModelSmartnessTier {
  const lower = modelId.toLowerCase();
  if (
    ["opus", "pro", "405b", "235b", "120b", "r1", "o3", "o4", "reason", "architect"].some((t) =>
      lower.includes(t)
    )
  ) {
    return "ARCHITECT";
  }
  if (
    ["mini", "nano", "lite", "haiku", "flash-lite", "7b", "8b", "3b", "1b", "worker"].some((t) =>
      lower.includes(t)
    )
  ) {
    return "WORKER";
  }
  return "BUILDER";
}

export function buildInitialProviderConfigs(
  bridgedProviders: BridgedProviderSpec[]
): ProviderConfig[] {
  let savedMap: Record<string, Partial<ProviderConfig>> = {};
  if (typeof window !== "undefined" && window.localStorage) {
    try {
      const raw = window.localStorage.getItem(PROVIDERS_STORAGE_KEY);
      if (raw) savedMap = JSON.parse(raw);
    } catch {
      savedMap = {};
    }
  }

  return bridgedProviders.map((bp) => {
    const prev = savedMap[bp.id];
    return {
      id: bp.id,
      enumName: bp.enumName,
      displayName: bp.displayName,
      isFreeZeroKey: bp.isFreeZeroKey,
      enabled: prev?.enabled ?? bp.isFreeZeroKey,
      baseUrl: prev?.baseUrl ?? bp.defaultBaseUrl,
      apiKey: prev?.apiKey ?? "",
      selectedModel: prev?.selectedModel ?? bp.defaultModel,
      availableModels:
        prev?.availableModels && prev.availableModels.length > 0
          ? prev.availableModels
          : [bp.defaultModel],
      tierOverride: prev?.tierOverride ?? null
    };
  });
}

export function saveProviderConfigs(configs: ProviderConfig[]): void {
  if (typeof window === "undefined" || !window.localStorage) return;
  const map: Record<string, Partial<ProviderConfig>> = {};
  for (const c of configs) {
    map[c.id] = {
      enabled: c.enabled,
      baseUrl: c.baseUrl,
      apiKey: c.apiKey,
      selectedModel: c.selectedModel,
      availableModels: c.availableModels,
      tierOverride: c.tierOverride
    };
  }
  try {
    window.localStorage.setItem(PROVIDERS_STORAGE_KEY, JSON.stringify(map));
  } catch {
    // Ignore storage limit errors
  }
}

export function loadTierRouting(): TierRoutingConfig {
  if (typeof window !== "undefined" && window.localStorage) {
    try {
      const raw = window.localStorage.getItem(ROUTING_STORAGE_KEY);
      if (raw) return JSON.parse(raw);
    } catch {
      // ignore
    }
  }
  return {
    singleModelMode: false,
    singleModelProviderId: "kilo",
    architectProviderId: "kilo",
    builderProviderId: "ovh",
    workerProviderId: "pollinations"
  };
}

export function saveTierRouting(cfg: TierRoutingConfig): void {
  if (typeof window === "undefined" || !window.localStorage) return;
  try {
    window.localStorage.setItem(ROUTING_STORAGE_KEY, JSON.stringify(cfg));
  } catch {
    // ignore
  }
}

export function loadNoReasoning(): boolean {
  if (typeof window === "undefined" || !window.localStorage) return false;
  return window.localStorage.getItem(NO_REASONING_KEY) === "true";
}

export function saveNoReasoning(val: boolean): void {
  if (typeof window === "undefined" || !window.localStorage) return;
  window.localStorage.setItem(NO_REASONING_KEY, String(val));
}

function stripThinkBlocks(raw: string): string {
  let cleaned = raw.replace(/<think>[\s\S]*?<\/think>/gi, "");
  const unclosed = cleaned.toLowerCase().indexOf("<think>");
  if (unclosed >= 0) cleaned = cleaned.slice(0, unclosed);
  return cleaned.trim();
}

export interface AiCompletionMeta {
  text: string;
  providerId: string;
  providerName: string;
  modelId: string;
  finishReason: string;
  tokensPerSecond: number;
}

async function callSingleProvider(
  provider: ProviderConfig,
  messages: ChatTurnMessage[],
  noReasoning: boolean,
  hasServerGeminiKey: boolean,
  signal?: AbortSignal
): Promise<AiCompletionMeta> {
  const startedAt = Date.now();
  const directive =
    "DIRECTIVE: Do not output chain-of-thought, internal monologue, or <think> blocks. Respond directly with the required XML tags.";

  const preparedMessages = noReasoning
    ? messages.map((m, idx) =>
        idx === 0 && m.role === "system" ? { ...m, content: `${m.content}\n\n${directive}` } : m
      )
    : messages;

  const isLocal = provider.id === "ollama" || provider.id === "localhost";

  // Native Google Gemini API
  if (provider.id === "gemini") {
    if (!provider.apiKey && !hasServerGeminiKey) {
      throw new Error("Google Gemini requires a BYOK API key or server GEMINI_API_KEY");
    }
    const cleanModel = provider.selectedModel.replace(/^models\//, "") || "gemini-2.5-flash";
    const keyQuery = provider.apiKey ? `?key=${encodeURIComponent(provider.apiKey)}` : "";
    const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${cleanModel}:generateContent${keyQuery}`;

    const systemText = preparedMessages
      .filter((m) => m.role === "system")
      .map((m) => m.content)
      .join("\n\n");

    const contents = preparedMessages
      .filter((m) => m.role !== "system")
      .map((m) => ({
        role: m.role === "assistant" ? "model" : "user",
        parts: [{ text: m.content }]
      }));

    const resp = await fetch("/api/bridge/proxy", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      signal,
      body: JSON.stringify({
        url: endpoint,
        method: "POST",
        useServerGeminiKey: !provider.apiKey && hasServerGeminiKey,
        headers: { "Content-Type": "application/json" },
        body: {
          ...(systemText ? { systemInstruction: { parts: [{ text: systemText }] } } : {}),
          contents,
          generationConfig: {
            temperature: 0.25,
            maxOutputTokens: 4096
          }
        }
      })
    });

    const data = await resp.json();
    if (!resp.ok) {
      throw new Error(data?.error?.message || `Gemini HTTP ${resp.status}`);
    }
    const parts = data?.candidates?.[0]?.content?.parts ?? [];
    const rawText = parts.map((p: { text?: string }) => p.text ?? "").join("");
    const text = noReasoning ? stripThinkBlocks(rawText) : rawText;
    const finishRaw = String(data?.candidates?.[0]?.finishReason ?? "STOP");
    const elapsedSec = Math.max(0.2, (Date.now() - startedAt) / 1000);
    return {
      text,
      providerId: provider.id,
      providerName: provider.displayName,
      modelId: cleanModel,
      finishReason: finishRaw.toUpperCase() === "MAX_TOKENS" ? "length" : "stop",
      tokensPerSecond: Math.round((text.length / 4 / elapsedSec) * 10) / 10
    };
  }

  // OpenAI-Compatible Endpoint (Free Zero-Key + BYOK + Local Ollama)
  const cleanBase = provider.baseUrl.replace(/\/+$/, "");
  const endpoint = cleanBase.endsWith("/chat/completions")
    ? cleanBase
    : `${cleanBase}/chat/completions`;

  const headers: Record<string, string> = {
    "Content-Type": "application/json",
    Accept: "application/json"
  };
  if (provider.apiKey.trim()) {
    headers.Authorization = `Bearer ${provider.apiKey.trim()}`;
  }

  const resp = await fetch("/api/bridge/proxy", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    signal,
    body: JSON.stringify({
      url: endpoint,
      method: "POST",
      allowLocalEndpoint: isLocal,
      headers,
      body: {
        model: provider.selectedModel,
        messages: preparedMessages,
        temperature: 0.25,
        max_tokens: 3600
      }
    })
  });

  const rawText = await resp.text();
  if (rawText.trimStart().toLowerCase().startsWith("<!doctype") || rawText.trimStart().toLowerCase().startsWith("<html")) {
    throw new Error(`${provider.displayName} returned an HTML error page`);
  }
  if (!resp.ok) {
    throw new Error(`${provider.displayName} HTTP ${resp.status}: ${rawText.slice(0, 180)}`);
  }

  const parsed = JSON.parse(rawText);
  const choice = parsed?.choices?.[0];
  let contentText = "";
  const rawContent = choice?.message?.content;
  if (typeof rawContent === "string") {
    contentText = rawContent;
  } else if (Array.isArray(rawContent)) {
    contentText = rawContent.map((p: { text?: string }) => p.text ?? "").join("");
  }
  if (!contentText && typeof parsed?.response === "string") {
    contentText = parsed.response;
  }

  const finalText = noReasoning ? stripThinkBlocks(contentText) : contentText;
  if (!finalText.trim()) {
    throw new Error(`${provider.displayName} returned an empty response`);
  }

  const elapsedSec = Math.max(0.2, (Date.now() - startedAt) / 1000);
  return {
    text: finalText,
    providerId: provider.id,
    providerName: provider.displayName,
    modelId: provider.selectedModel,
    finishReason: String(choice?.finish_reason ?? "stop"),
    tokensPerSecond: Math.round((finalText.length / 4 / elapsedSec) * 10) / 10
  };
}

export async function routeCompletionWithFallback(
  providers: ProviderConfig[],
  routing: TierRoutingConfig,
  tier: ModelSmartnessTier,
  noReasoning: boolean,
  hasServerGeminiKey: boolean,
  messages: ChatTurnMessage[],
  overrideProviderId?: string,
  signal?: AbortSignal
): Promise<AiCompletionMeta> {
  const preferredId =
    overrideProviderId ??
    (routing.singleModelMode
      ? routing.singleModelProviderId
      : tier === "ARCHITECT"
        ? routing.architectProviderId
        : tier === "BUILDER"
          ? routing.builderProviderId
          : routing.workerProviderId);

  const candidates = [
    ...providers.filter((p) => p.id === preferredId),
    ...providers.filter((p) => p.id !== preferredId && p.enabled && (p.isFreeZeroKey || p.apiKey || (p.id === "gemini" && hasServerGeminiKey)))
  ];

  let lastError = "No enabled AI provider available";
  for (const candidate of candidates) {
    try {
      return await callSingleProvider(candidate, messages, noReasoning, hasServerGeminiKey, signal);
    } catch (err) {
      if (signal?.aborted) throw err;
      lastError = err instanceof Error ? err.message : String(err);
    }
  }
  throw new Error(lastError);
}

export async function fetchProviderModels(provider: ProviderConfig): Promise<string[]> {
  const cleanBase = provider.baseUrl.replace(/\/+$/, "");
  const url = `${cleanBase}/models`;
  const headers: Record<string, string> = { Accept: "application/json" };
  if (provider.apiKey.trim()) {
    headers.Authorization = `Bearer ${provider.apiKey.trim()}`;
  }
  const resp = await fetch("/api/bridge/proxy", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      url,
      method: "GET",
      allowLocalEndpoint: provider.id === "ollama" || provider.id === "localhost",
      headers
    })
  });
  if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
  const data = await resp.json();
  const list = Array.isArray(data?.data) ? data.data : Array.isArray(data?.models) ? data.models : [];
  const ids = list
    .map((m: { id?: string; name?: string }) => m.id ?? m.name ?? "")
    .filter((s: string) => s.length > 0);
  if (ids.length === 0) throw new Error("No models returned");
  return ids.slice(0, 60);
}

const SYSTEM_PROMPT = `You are an expert Native Android Architect (Kotlin + Jetpack Compose + Material 3 Expressive) inside ApkKiln Studio.
The project is pre-initialized with a working Android Gradle + Jetpack Compose + Material 3 starter template.
OUTPUT PROTOCOL (STRICT XML TAGS):
Write raw unescaped code inside <file_write>, <search>, and <replace>.
1. <file_read path="..." start="1" end="500" />
2. <file_write path="...">raw Kotlin code</file_write>
3. <file_patch path="..."><search>exact lines</search><replace>new lines</replace></file_patch>
4. <web_open url="https://..." start="1" end="300" />
5. <message>Brief summary of what was inspected, built, or patched.</message>`;

export async function runAgentTurn(params: {
  vfs: VirtualFileSystem;
  providers: ProviderConfig[];
  routing: TierRoutingConfig;
  noReasoning: boolean;
  hasServerGeminiKey: boolean;
  userPrompt: string;
  openFilePath: string | null;
  resumeContext?: FailedTurnContext | null;
  overrideProviderId?: string;
  signal: AbortSignal;
  onActivity: (activity: AgentLiveActivity) => void;
  onPill: (pill: AgentActionPill) => void;
}): Promise<{
  finalMessage: string;
  pills: AgentActionPill[];
  modelBadge: string;
  tier: ModelSmartnessTier;
  commitId: string | null;
  failedContext: FailedTurnContext | null;
}> {
  const { vfs, providers, routing, noReasoning, hasServerGeminiKey, userPrompt, openFilePath, resumeContext, overrideProviderId, signal, onActivity, onPill } = params;

  const originalPrompt = resumeContext?.originalUserPrompt ?? userPrompt;
  const conversation: ChatTurnMessage[] = resumeContext?.agentSteps?.length
    ? [...resumeContext.agentSteps]
    : [
        { role: "system", content: SYSTEM_PROMPT },
        {
          role: "user",
          content: `CURRENT WORKSPACE FILE TREE:\n${vfs.buildFileTreeSummary(openFilePath)}\n\nUSER REQUEST:\n${originalPrompt}`
        }
      ];

  const pills: AgentActionPill[] = [];
  const changedPaths = new Set<string>();
  let currentStep = resumeContext?.completedOuterSteps ?? 0;
  let partialCarryover = resumeContext?.partialAssistantOutput ?? "";
  let lastModelBadge = resumeContext?.failedModelId ?? "";
  let lastTier: ModelSmartnessTier = "ARCHITECT";
  let lastMessage = "";

  try {
    while (currentStep < 8) {
      if (signal.aborted) throw new Error("Stopped by user");
      currentStep += 1;
      const stepTier: ModelSmartnessTier = currentStep === 1 ? "ARCHITECT" : "BUILDER";
      lastTier = stepTier;

      onActivity({
        isRunning: true,
        currentMicroTask: currentStep === 1 ? "Planning micro-steps..." : `Executing step ${currentStep}...`,
        activeStep: currentStep,
        maxSteps: 8,
        activeTier: stepTier,
        activeModelName: lastModelBadge,
        tokensPerSecond: 0,
        activeSubAgentsCount: 0
      });

      let accumulated = partialCarryover;
      partialCarryover = "";
      let stillTruncated = false;
      let lastMeta: AiCompletionMeta | null = null;

      for (let chunk = 0; chunk < 4; chunk++) {
        const msgs =
          chunk === 0 && !accumulated
            ? conversation
            : [
                ...conversation,
                { role: "assistant" as const, content: accumulated },
                { role: "user" as const, content: "Continue seamlessly from where your last tag was cut off." }
              ];

        const meta = await routeCompletionWithFallback(
          providers,
          routing,
          stepTier,
          noReasoning,
          hasServerGeminiKey,
          msgs,
          overrideProviderId,
          signal
        );
        lastMeta = meta;
        accumulated = accumulated ? stitchContinuation(accumulated, meta.text) : meta.text;
        lastModelBadge = `${meta.providerName} · ${meta.modelId.split("/").pop()}`;
        onActivity({
          isRunning: true,
          currentMicroTask: `Parsed step ${currentStep} (${lastModelBadge})`,
          activeStep: currentStep,
          maxSteps: 8,
          activeTier: stepTier,
          activeModelName: lastModelBadge,
          tokensPerSecond: meta.tokensPerSecond,
          activeSubAgentsCount: 0
        });

        stillTruncated = isOutputTruncated(accumulated, meta.finishReason);
        if (!stillTruncated) break;
      }

      if (stillTruncated) {
        onActivity({
          isRunning: false,
          currentMicroTask: "",
          activeStep: currentStep,
          maxSteps: 8,
          activeTier: stepTier,
          activeModelName: lastModelBadge,
          tokensPerSecond: 0,
          activeSubAgentsCount: 0
        });
        return {
          finalMessage: "Output reached continuation limit. Tap Continue or retry with another model.",
          pills,
          modelBadge: lastModelBadge,
          tier: lastTier,
          commitId: null,
          failedContext: {
            originalUserPrompt: originalPrompt,
            failedModelId: lastModelBadge,
            agentSteps: conversation,
            partialAssistantOutput: accumulated,
            completedOuterSteps: Math.max(0, currentStep - 1),
            errorReason: "Continuation chunk limit reached"
          }
        };
      }

      conversation.push({ role: "assistant", content: accumulated });
      const parsed = parseXmlTurn(accumulated);
      if (parsed.userMessages.length > 0) {
        lastMessage = parsed.userMessages[parsed.userMessages.length - 1];
      }

      if (!parsed.hasExecutableTools) {
        break;
      }

      const toolOutputs: string[] = [];
      for (const cmd of parsed.commands) {
        if (cmd.type === "file_read") {
          const content = vfs.readFileWindow(cmd.path, cmd.startLine, cmd.endLine);
          const ok = content !== null;
          const pill: AgentActionPill = {
            id: `pill-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
            type: "FILE_READ",
            title: `Read ${cmd.path.split("/").pop()}`,
            targetPath: cmd.path,
            detail: ok ? `Lines ${cmd.startLine}-${cmd.endLine}` : "File not found",
            success: ok,
            tier: stepTier,
            linesAdded: 0,
            linesRemoved: 0
          };
          pills.push(pill);
          onPill(pill);
          toolOutputs.push(ok ? `<file_content path="${cmd.path}">\n${content}\n</file_content>` : `ERROR: ${cmd.path} not found`);
        } else if (cmd.type === "file_write") {
          const prev = vfs.readFile(cmd.path);
          const ok = vfs.writeFile(cmd.path, cmd.content);
          if (ok) changedPaths.add(cmd.path);
          const newLines = cmd.content.split("\n").length;
          const prevLines = prev ? prev.split("\n").length : 0;
          const pill: AgentActionPill = {
            id: `pill-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
            type: "FILE_WRITE",
            title: `${prev ? "Wrote" : "Created"} ${cmd.path.split("/").pop()}`,
            targetPath: cmd.path,
            detail: `${newLines} lines`,
            success: ok,
            tier: stepTier,
            linesAdded: Math.max(0, newLines - prevLines),
            linesRemoved: Math.max(0, prevLines - newLines)
          };
          pills.push(pill);
          onPill(pill);
          toolOutputs.push(ok ? `WROTE ${cmd.path}` : `ERROR writing ${cmd.path}`);
        } else if (cmd.type === "file_patch") {
          const outcome = vfs.patchFile(cmd.path, cmd.search, cmd.replace);
          if (outcome.success) changedPaths.add(cmd.path);
          const pill: AgentActionPill = {
            id: `pill-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
            type: "FILE_PATCH",
            title: `Patched ${cmd.path.split("/").pop()}`,
            targetPath: cmd.path,
            detail: outcome.success ? outcome.matchMode : (outcome.errorMessage ?? "Patch failed"),
            success: outcome.success,
            tier: stepTier,
            linesAdded: outcome.linesAdded,
            linesRemoved: outcome.linesRemoved,
            matchedOriginal: outcome.matchedOriginal,
            appliedReplacement: outcome.appliedReplacement
          };
          pills.push(pill);
          onPill(pill);
          toolOutputs.push(outcome.success ? `PATCHED ${cmd.path} (${outcome.matchMode})` : `PATCH_ERROR ${cmd.path}: ${outcome.errorMessage}`);
        } else if (cmd.type === "web_open") {
          const webResp = await fetch("/api/bridge/web-open", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ url: cmd.url, startLine: cmd.startLine, endLine: cmd.endLine })
          });
          const webData = await webResp.json();
          const pill: AgentActionPill = {
            id: `pill-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
            type: "WEB_OPEN",
            title: `Web ${new URL(cmd.url).hostname}`,
            detail: webData.ok ? `Lines ${cmd.startLine}-${cmd.endLine}` : (webData.error ?? "Blocked"),
            success: Boolean(webData.ok),
            tier: stepTier,
            linesAdded: 0,
            linesRemoved: 0
          };
          pills.push(pill);
          onPill(pill);
          toolOutputs.push(webData.ok ? webData.text : `WEB_ERROR: ${webData.error}`);
        } else if (cmd.type === "file_delete") {
          const ok = vfs.deleteFile(cmd.path);
          if (ok) changedPaths.add(cmd.path);
          const pill: AgentActionPill = {
            id: `pill-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
            type: "FILE_DELETE",
            title: `Deleted ${cmd.path.split("/").pop()}`,
            targetPath: cmd.path,
            detail: ok ? "Removed" : "Not found",
            success: ok,
            tier: stepTier,
            linesAdded: 0,
            linesRemoved: 0
          };
          pills.push(pill);
          onPill(pill);
          toolOutputs.push(ok ? `DELETED ${cmd.path}` : `NOT_FOUND ${cmd.path}`);
        }
      }

      conversation.push({
        role: "user",
        content: `TOOL RESULTS:\n${toolOutputs.join("\n\n")}\n\nContinue with the next micro-step or conclude with <message>.`
      });
    }

    let commitId: string | null = null;
    if (changedPaths.size > 0) {
      const snap = vfs.createCommitSnapshot(
        originalPrompt.slice(0, 72),
        Array.from(changedPaths)
      );
      commitId = snap.commitId;
    }

    onActivity({
      isRunning: false,
      currentMicroTask: "",
      activeStep: currentStep,
      maxSteps: 8,
      activeTier: lastTier,
      activeModelName: lastModelBadge,
      tokensPerSecond: 0,
      activeSubAgentsCount: 0
    });

    return {
      finalMessage: lastMessage || "Completed task.",
      pills,
      modelBadge: lastModelBadge,
      tier: lastTier,
      commitId,
      failedContext: null
    };
  } catch (err) {
    const errMsg = err instanceof Error ? err.message : String(err);
    onActivity({
      isRunning: false,
      currentMicroTask: "",
      activeStep: currentStep,
      maxSteps: 8,
      activeTier: lastTier,
      activeModelName: lastModelBadge,
      tokensPerSecond: 0,
      activeSubAgentsCount: 0
    });

    return {
      finalMessage: `Turn paused: ${errMsg}`,
      pills,
      modelBadge: lastModelBadge,
      tier: lastTier,
      commitId: null,
      failedContext: {
        originalUserPrompt: originalPrompt,
        failedModelId: lastModelBadge,
        agentSteps: conversation,
        partialAssistantOutput: partialCarryover,
        completedOuterSteps: Math.max(0, currentStep - 1),
        errorReason: errMsg
      }
    };
  }
}

export function revertPillPatch(vfs: VirtualFileSystem, pill: AgentActionPill): boolean {
  if (!pill.targetPath || !pill.appliedReplacement || !pill.matchedOriginal) return false;
  const current = vfs.readFile(pill.targetPath);
  if (current === null) return false;
  const outcome = revertAppliedPatch(current, pill.appliedReplacement, pill.matchedOriginal);
  if (outcome.success) {
    vfs.writeFile(pill.targetPath, outcome.updatedContent);
    vfs.createCommitSnapshot(`Reverted patch in ${pill.targetPath.split("/").pop()}`, [pill.targetPath]);
    return true;
  }
  return false;
}
