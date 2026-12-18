export type ModelSmartnessTier = "ARCHITECT" | "BUILDER" | "WORKER";

export type XmlToolCommand =
  | { type: "thought"; text: string }
  | { type: "plan"; text: string }
  | { type: "file_read"; path: string; startLine: number; endLine: number }
  | { type: "file_write"; path: string; content: string }
  | { type: "file_patch"; path: string; search: string; replace: string }
  | { type: "file_move"; from: string; to: string }
  | { type: "file_copy"; from: string; to: string }
  | { type: "file_delete"; path: string }
  | { type: "history_read"; commitId: string }
  | { type: "web_open"; url: string; startLine: number; endLine: number }
  | { type: "spawn_agent"; id: string; tier: ModelSmartnessTier; targetFile: string; taskPrompt: string }
  | { type: "user_message"; text: string };

export interface ParsedXmlTurn {
  thought: string | null;
  plan: string | null;
  commands: XmlToolCommand[];
  userMessages: string[];
  rawText: string;
  hasExecutableTools: boolean;
}

const STRUCTURAL_TAGS = ["file_write", "file_patch", "spawn_agent", "message", "search", "replace"];
const COMPLETED_MASK_TAGS = ["thought", "plan", "file_write", "file_patch", "spawn_agent", "message"];

function parseAttributes(attrString: string): Record<string, string> {
  const map: Record<string, string> = {};
  for (const m of attrString.matchAll(/(\w+)\s*=\s*"([^"]*)"/g)) {
    map[m[1].toLowerCase()] = m[2];
  }
  for (const m of attrString.matchAll(/(\w+)\s*=\s*'([^']*)'/g)) {
    const key = m[1].toLowerCase();
    if (!(key in map)) map[key] = m[2];
  }
  return map;
}

function stripOptionalMarkdownFence(raw: string): string {
  const trimmed = raw.replace(/^\n+|\n+$/g, "");
  const lines = trimmed.split("\n");
  if (
    lines.length >= 2 &&
    lines[0].trimStart().startsWith("```") &&
    lines[lines.length - 1].trim() === "```"
  ) {
    return lines.slice(1, lines.length - 1).join("\n");
  }
  return trimmed;
}

export function parseXmlTurn(rawOutput: string): ParsedXmlTurn {
  const text = rawOutput.replace(/\r\n/g, "\n");
  const commands: XmlToolCommand[] = [];
  const userMessages: string[] = [];
  let planText: string | null = null;
  let thoughtText: string | null = null;

  for (const m of text.matchAll(/<thought\b[^>]*>([\s\S]*?)<\/thought>/g)) {
    const t = m[1].trim();
    if (t) {
      thoughtText = t;
      commands.push({ type: "thought", text: t });
    }
  }

  for (const m of text.matchAll(/<plan\b[^>]*>([\s\S]*?)<\/plan>/g)) {
    const p = m[1].trim();
    if (p) {
      planText = p;
      commands.push({ type: "plan", text: p });
    }
  }

  for (const m of text.matchAll(/<file_read\b([^>]*)\/?>/g)) {
    const attrs = parseAttributes(m[1]);
    const filePath = (attrs.path ?? "").trim();
    if (filePath) {
      const startLine = Math.max(1, Number.parseInt(attrs.start ?? "1", 10) || 1);
      const endLine = Math.max(startLine, Number.parseInt(attrs.end ?? "", 10) || startLine + 499);
      commands.push({ type: "file_read", path: filePath, startLine, endLine });
    }
  }

  for (const m of text.matchAll(/<history_read\b([^>]*)\/?>/g)) {
    const attrs = parseAttributes(m[1]);
    const commitId = (attrs.commit ?? "").trim();
    if (commitId) commands.push({ type: "history_read", commitId });
  }

  for (const m of text.matchAll(/<web_open\b([^>]*)\/?>/g)) {
    const attrs = parseAttributes(m[1]);
    const url = (attrs.url ?? "").trim();
    if (url) {
      const startLine = Math.max(1, Number.parseInt(attrs.start ?? "1", 10) || 1);
      const endLine = Math.max(startLine, Number.parseInt(attrs.end ?? "", 10) || startLine + 299);
      commands.push({ type: "web_open", url, startLine, endLine });
    }
  }

  for (const m of text.matchAll(/<file_move\b([^>]*)\/?>/g)) {
    const attrs = parseAttributes(m[1]);
    const from = (attrs.from ?? "").trim();
    const to = (attrs.to ?? "").trim();
    if (from && to) commands.push({ type: "file_move", from, to });
  }

  for (const m of text.matchAll(/<file_copy\b([^>]*)\/?>/g)) {
    const attrs = parseAttributes(m[1]);
    const from = (attrs.from ?? "").trim();
    const to = (attrs.to ?? "").trim();
    if (from && to) commands.push({ type: "file_copy", from, to });
  }

  for (const m of text.matchAll(/<file_delete\b([^>]*)\/?>/g)) {
    const attrs = parseAttributes(m[1]);
    const filePath = (attrs.path ?? "").trim();
    if (filePath) commands.push({ type: "file_delete", path: filePath });
  }

  for (const m of text.matchAll(/<file_write\b([^>]*)>([\s\S]*?)<\/file_write>/g)) {
    const attrs = parseAttributes(m[1]);
    const filePath = (attrs.path ?? "").trim();
    const body = stripOptionalMarkdownFence(m[2].replace(/^\n+|\n+$/g, ""));
    if (filePath) commands.push({ type: "file_write", path: filePath, content: body + "\n" });
  }

  for (const m of text.matchAll(/<file_patch\b([^>]*)>([\s\S]*?)<\/file_patch>/g)) {
    const attrs = parseAttributes(m[1]);
    const filePath = (attrs.path ?? "").trim();
    const inner = m[2];
    const searchMatch = inner.match(/<search>([\s\S]*?)<\/search>/);
    const replaceMatch = inner.match(/<replace>([\s\S]*?)<\/replace>/);
    if (filePath && searchMatch && replaceMatch) {
      commands.push({
        type: "file_patch",
        path: filePath,
        search: stripOptionalMarkdownFence(searchMatch[1]),
        replace: stripOptionalMarkdownFence(replaceMatch[1])
      });
    }
  }

  for (const m of text.matchAll(/<spawn_agent\b([^>]*)>([\s\S]*?)<\/spawn_agent>/g)) {
    const attrs = parseAttributes(m[1]);
    const id = (attrs.id ?? "").trim() || `w${commands.length + 1}`;
    const tierUpper = (attrs.tier ?? "").trim().toUpperCase();
    const tier: ModelSmartnessTier =
      tierUpper === "ARCHITECT" || tierUpper === "BUILDER" ? tierUpper : "WORKER";
    const targetFile = (attrs.target_file ?? "").trim();
    const taskPrompt = m[2].trim();
    if (targetFile && taskPrompt) {
      commands.push({ type: "spawn_agent", id, tier, targetFile, taskPrompt });
    }
  }

  for (const m of text.matchAll(/<message\b[^>]*>([\s\S]*?)<\/message>/g)) {
    const msg = m[1].trim();
    if (msg) {
      userMessages.push(msg);
      commands.push({ type: "user_message", text: msg });
    }
  }

  if (userMessages.length === 0 && commands.length === 0 && text.trim()) {
    userMessages.push(text.trim());
  }

  const hasExecutableTools = commands.some(
    (c) => c.type !== "plan" && c.type !== "thought" && c.type !== "user_message"
  );

  return {
    thought: thoughtText,
    plan: planText,
    commands,
    userMessages,
    rawText: text,
    hasExecutableTools
  };
}

export function maskCompletedRegionsWithSpaces(text: string): string {
  const chars = text.split("");
  for (const tag of COMPLETED_MASK_TAGS) {
    const regex = new RegExp(`<${tag}\\b[^>]*>[\\s\\S]*?<\\/${tag}>`, "g");
    for (const m of text.matchAll(regex)) {
      const start = m.index ?? 0;
      for (let i = start; i < start + m[0].length; i++) chars[i] = " ";
    }
  }
  const afterBlocks = chars.join("");
  for (const m of afterBlocks.matchAll(/`[^`\n]+`/g)) {
    const start = m.index ?? 0;
    for (let i = start; i < start + m[0].length; i++) chars[i] = " ";
  }
  return chars.join("");
}

export function isOutputTruncated(rawOutput: string, finishReason = "stop"): boolean {
  const fr = finishReason.toLowerCase();
  if (fr === "length" || fr === "max_tokens") return true;

  const text = rawOutput.replace(/\r\n/g, "\n");
  const masked = maskCompletedRegionsWithSpaces(text);

  for (const tag of STRUCTURAL_TAGS) {
    if (new RegExp(`<${tag}\\b[^>]*>`).test(masked)) {
      return true;
    }
  }
  const fenceMatches = masked.match(/```/g);
  if (fenceMatches && fenceMatches.length % 2 !== 0) return true;
  return false;
}

export function stitchContinuation(accumulated: string, nextChunk: string): string {
  if (!accumulated.trim()) return nextChunk;
  if (!nextChunk.trim()) return accumulated;

  const trimmedNext = nextChunk.replace(/^\n+/, "");
  const masked = maskCompletedRegionsWithSpaces(accumulated);

  for (const tag of ["file_write", "file_patch", "spawn_agent", "message"]) {
    const matches = Array.from(masked.matchAll(new RegExp(`<${tag}\\b[^>]*>`, "g")));
    const lastOpen = matches[matches.length - 1];
    if (lastOpen && lastOpen.index !== undefined) {
      const originalOpeningTag = accumulated.slice(
        lastOpen.index,
        lastOpen.index + lastOpen[0].length
      );
      if (trimmedNext.startsWith(originalOpeningTag)) {
        return accumulated.slice(0, lastOpen.index) + trimmedNext;
      }
    }
  }

  const maxOverlap = Math.min(800, accumulated.length, nextChunk.length);
  for (let len = maxOverlap; len >= 6; len--) {
    if (accumulated.endsWith(nextChunk.slice(0, len))) {
      return accumulated + nextChunk.slice(len);
    }
  }

  return accumulated + nextChunk;
}
