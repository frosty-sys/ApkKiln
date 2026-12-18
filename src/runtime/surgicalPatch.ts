export type PatchMatchMode = "EXACT" | "WHITESPACE_NORMALIZED" | "NOT_FOUND";

export interface PatchOutcome {
  success: boolean;
  matchMode: PatchMatchMode;
  updatedContent: string;
  diffPreview: string;
  matchedOriginal: string;
  appliedReplacement: string;
  linesAdded: number;
  linesRemoved: number;
  errorMessage?: string;
}

function normalizeWs(line: string): string {
  return line.trim().replace(/\s+/g, " ");
}

function leadingWhitespace(line: string): string {
  const m = line.match(/^[ \t]*/);
  return m ? m[0] : "";
}

function computeLineStats(before: string, after: string): { added: number; removed: number } {
  const oldLines = before === "" ? [] : before.split("\n");
  const newLines = after === "" ? [] : after.split("\n");
  const oldCounts = new Map<string, number>();
  for (const line of oldLines) {
    oldCounts.set(line, (oldCounts.get(line) ?? 0) + 1);
  }
  let unchanged = 0;
  for (const line of newLines) {
    const count = oldCounts.get(line) ?? 0;
    if (count > 0) {
      unchanged++;
      oldCounts.set(line, count - 1);
    }
  }
  return {
    added: Math.max(0, newLines.length - unchanged),
    removed: Math.max(0, oldLines.length - unchanged)
  };
}

export function generateUnifiedDiff(before: string, after: string): string {
  const oldLines = before.replace(/\r\n/g, "\n").split("\n");
  const newLines = after.replace(/\r\n/g, "\n").split("\n");
  return [...oldLines.map((l) => `- ${l}`), ...newLines.map((l) => `+ ${l}`)].join("\n");
}

export function alignIndentation(
  matchedOriginalLines: string[],
  searchLines: string[],
  replaceLines: string[]
): string[] {
  const targetIndent = leadingWhitespace(matchedOriginalLines.find((l) => l.trim().length > 0) ?? "");
  const searchIndent = leadingWhitespace(searchLines.find((l) => l.trim().length > 0) ?? "");

  return replaceLines.map((line) => {
    if (line.trim().length === 0) return "";
    const stripped =
      searchIndent.length > 0 && line.startsWith(searchIndent)
        ? line.slice(searchIndent.length)
        : line;
    return targetIndent + stripped;
  });
}

function trimEdgeNewlines(text: string): string {
  return text.replace(/^\n+|\n+$/g, "");
}

export function applySurgicalPatch(
  originalContent: string,
  searchBlock: string,
  replaceBlock: string
): PatchOutcome {
  const normOrig = originalContent.replace(/\r\n/g, "\n");
  const normSearch = trimEdgeNewlines(searchBlock.replace(/\r\n/g, "\n"));
  const normReplace = trimEdgeNewlines(replaceBlock.replace(/\r\n/g, "\n"));

  if (normSearch.trim().length === 0) {
    return {
      success: false,
      matchMode: "NOT_FOUND",
      updatedContent: originalContent,
      diffPreview: "",
      matchedOriginal: "",
      appliedReplacement: "",
      linesAdded: 0,
      linesRemoved: 0,
      errorMessage: "Empty <search> block"
    };
  }

  // Tier 1: Exact LF-normalized substring match
  const exactIndex = normOrig.indexOf(normSearch);
  if (exactIndex >= 0) {
    const updated =
      normOrig.slice(0, exactIndex) +
      normReplace +
      normOrig.slice(exactIndex + normSearch.length);
    const { added, removed } = computeLineStats(normSearch, normReplace);
    return {
      success: true,
      matchMode: "EXACT",
      updatedContent: updated,
      diffPreview: generateUnifiedDiff(normSearch, normReplace),
      matchedOriginal: normSearch,
      appliedReplacement: normReplace,
      linesAdded: added,
      linesRemoved: removed
    };
  }

  // Tier 2: Line-trimmed subsequence match with target indentation preservation
  const origLines = normOrig.split("\n");
  const searchLines = normSearch.split("\n");
  const replaceLines = normReplace.split("\n");
  const normalizedSearch = searchLines.map(normalizeWs);

  if (searchLines.length <= origLines.length) {
    for (let startIdx = 0; startIdx <= origLines.length - searchLines.length; startIdx++) {
      let allMatched = true;
      for (let offset = 0; offset < searchLines.length; offset++) {
        if (normalizeWs(origLines[startIdx + offset]) !== normalizedSearch[offset]) {
          allMatched = false;
          break;
        }
      }
      if (allMatched) {
        const matchedSlice = origLines.slice(startIdx, startIdx + searchLines.length);
        const alignedReplace = alignIndentation(matchedSlice, searchLines, replaceLines);
        const alignedReplacementText = alignedReplace.join("\n");
        const matchedOriginalSnippet = matchedSlice.join("\n");

        const merged = [
          ...origLines.slice(0, startIdx),
          ...alignedReplace,
          ...origLines.slice(startIdx + searchLines.length)
        ];
        const updated = merged.join("\n");
        const { added, removed } = computeLineStats(matchedOriginalSnippet, alignedReplacementText);

        return {
          success: true,
          matchMode: "WHITESPACE_NORMALIZED",
          updatedContent: updated,
          diffPreview: generateUnifiedDiff(matchedOriginalSnippet, alignedReplacementText),
          matchedOriginal: matchedOriginalSnippet,
          appliedReplacement: alignedReplacementText,
          linesAdded: added,
          linesRemoved: removed
        };
      }
    }
  }

  return {
    success: false,
    matchMode: "NOT_FOUND",
    updatedContent: originalContent,
    diffPreview: "",
    matchedOriginal: "",
    appliedReplacement: "",
    linesAdded: 0,
    linesRemoved: 0,
    errorMessage:
      "NOT_FOUND: Search snippet did not match target file. Call <file_read> to inspect exact lines."
  };
}

export function revertAppliedPatch(
  currentContent: string,
  appliedReplacement: string,
  matchedOriginal: string
): PatchOutcome {
  return applySurgicalPatch(currentContent, appliedReplacement, matchedOriginal);
}
