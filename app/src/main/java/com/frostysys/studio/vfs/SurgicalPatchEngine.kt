package com.frostysys.studio.vfs

/**
 * 2-Tier Surgical Patch Engine:
 * - Tier 1: Exact LF-normalized substring match.
 * - Tier 2: Line-trimmed subsequence match with target indentation preservation.
 * Stores matchedOriginal and appliedReplacement for 1-tap surgical revert, plus diff line stats.
 */
object SurgicalPatchEngine {

    enum class MatchMode {
        EXACT,
        WHITESPACE_NORMALIZED,
        NOT_FOUND
    }

    data class PatchOutcome(
        val success: Boolean,
        val matchMode: MatchMode,
        val updatedContent: String,
        val diffPreview: String,
        val matchedOriginal: String = "",
        val appliedReplacement: String = "",
        val linesAdded: Int = 0,
        val linesRemoved: Int = 0,
        val errorMessage: String? = null
    )

    fun applyPatch(
        originalContent: String,
        searchBlock: String,
        replaceBlock: String
    ): PatchOutcome {
        val normOrig = originalContent.replace("\r\n", "\n")
        val normSearch = searchBlock.replace("\r\n", "\n").trim('\n')
        val normReplace = replaceBlock.replace("\r\n", "\n").trim('\n')

        if (normSearch.isBlank()) {
            return PatchOutcome(
                success = false,
                matchMode = MatchMode.NOT_FOUND,
                updatedContent = originalContent,
                diffPreview = "",
                errorMessage = "Empty <search> block"
            )
        }

        // Tier 1: Exact substring match
        val exactIndex = normOrig.indexOf(normSearch)
        if (exactIndex >= 0) {
            val updated = buildString(normOrig.length + normReplace.length) {
                append(normOrig, 0, exactIndex)
                append(normReplace)
                append(normOrig, exactIndex + normSearch.length, normOrig.length)
            }
            val (added, removed) = computeLineStats(normSearch, normReplace)
            return PatchOutcome(
                success = true,
                matchMode = MatchMode.EXACT,
                updatedContent = updated,
                diffPreview = generateUnifiedDiff(normSearch, normReplace),
                matchedOriginal = normSearch,
                appliedReplacement = normReplace,
                linesAdded = added,
                linesRemoved = removed
            )
        }

        // Tier 2: Line-trimmed subsequence match with indentation alignment
        val origLines = normOrig.split("\n")
        val searchLines = normSearch.split("\n")
        val replaceLines = normReplace.split("\n")
        val normalizedSearch = searchLines.map { normalizeWs(it) }

        if (searchLines.size <= origLines.size) {
            for (startIdx in 0..(origLines.size - searchLines.size)) {
                var allMatched = true
                for (offset in searchLines.indices) {
                    if (normalizeWs(origLines[startIdx + offset]) != normalizedSearch[offset]) {
                        allMatched = false
                        break
                    }
                }
                if (allMatched) {
                    val matchedSlice = origLines.subList(startIdx, startIdx + searchLines.size)
                    val alignedReplace = alignIndentation(matchedSlice, searchLines, replaceLines)
                    val alignedReplacementText = alignedReplace.joinToString("\n")
                    val matchedOriginalSnippet = matchedSlice.joinToString("\n")

                    val merged = buildList {
                        addAll(origLines.subList(0, startIdx))
                        addAll(alignedReplace)
                        addAll(origLines.subList(startIdx + searchLines.size, origLines.size))
                    }
                    val updated = merged.joinToString("\n")
                    val (added, removed) = computeLineStats(matchedOriginalSnippet, alignedReplacementText)
                    return PatchOutcome(
                        success = true,
                        matchMode = MatchMode.WHITESPACE_NORMALIZED,
                        updatedContent = updated,
                        diffPreview = generateUnifiedDiff(matchedOriginalSnippet, alignedReplacementText),
                        matchedOriginal = matchedOriginalSnippet,
                        appliedReplacement = alignedReplacementText,
                        linesAdded = added,
                        linesRemoved = removed
                    )
                }
            }
        }

        return PatchOutcome(
            success = false,
            matchMode = MatchMode.NOT_FOUND,
            updatedContent = originalContent,
            diffPreview = "",
            errorMessage = "NOT_FOUND: Search snippet did not match target file. Call <file_read> to inspect exact lines."
        )
    }

    fun revertAppliedPatch(
        currentContent: String,
        appliedReplacement: String,
        matchedOriginal: String
    ): PatchOutcome {
        return applyPatch(
            originalContent = currentContent,
            searchBlock = appliedReplacement,
            replaceBlock = matchedOriginal
        )
    }

    fun alignIndentation(
        matchedOriginalLines: List<String>,
        searchLines: List<String>,
        replaceLines: List<String>
    ): List<String> {
        val targetIndent = leadingWhitespace(
            matchedOriginalLines.firstOrNull { it.isNotBlank() }.orEmpty()
        )
        val searchIndent = leadingWhitespace(
            searchLines.firstOrNull { it.isNotBlank() }.orEmpty()
        )
        return replaceLines.map { line ->
            if (line.isBlank()) {
                ""
            } else {
                val stripped = if (searchIndent.isNotEmpty() && line.startsWith(searchIndent)) {
                    line.removePrefix(searchIndent)
                } else {
                    line
                }
                targetIndent + stripped
            }
        }
    }

    fun generateUnifiedDiff(before: String, after: String): String {
        val oldLines = before.replace("\r\n", "\n").lines()
        val newLines = after.replace("\r\n", "\n").lines()
        return buildString {
            oldLines.forEach { appendLine("- $it") }
            newLines.forEach { appendLine("+ $it") }
        }.trimEnd()
    }

    private fun computeLineStats(before: String, after: String): Pair<Int, Int> {
        val oldLines = if (before.isEmpty()) emptyList() else before.split("\n")
        val newLines = if (after.isEmpty()) emptyList() else after.split("\n")
        val oldSet = oldLines.groupingBy { it }.eachCount().toMutableMap()
        var unchanged = 0
        for (line in newLines) {
            val count = oldSet[line] ?: 0
            if (count > 0) {
                unchanged++
                oldSet[line] = count - 1
            }
        }
        val added = (newLines.size - unchanged).coerceAtLeast(0)
        val removed = (oldLines.size - unchanged).coerceAtLeast(0)
        return added to removed
    }

    private fun normalizeWs(line: String): String =
        line.trim().replace(Regex("\\s+"), " ")

    private fun leadingWhitespace(line: String): String =
        line.takeWhile { it == ' ' || it == '\t' }
}
