package com.frostysys.studio.vfs

/**
 * 2-Tier Surgical Patch Engine:
 * - Tier 1: Exact substring match.
 * - Tier 2: Whitespace-normalized line match with target indentation preservation.
 * Also produces compact unified diff previews for the Files editor.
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
            return PatchOutcome(
                success = true,
                matchMode = MatchMode.EXACT,
                updatedContent = updated,
                diffPreview = generateUnifiedDiff(normSearch, normReplace)
            )
        }

        // Tier 2: Whitespace-normalized line sequence match with indentation alignment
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
                    val targetIndent = leadingWhitespace(
                        origLines.subList(startIdx, startIdx + searchLines.size)
                            .firstOrNull { it.isNotBlank() }.orEmpty()
                    )
                    val searchIndent = leadingWhitespace(
                        searchLines.firstOrNull { it.isNotBlank() }.orEmpty()
                    )
                    val alignedReplace = replaceLines.map { line ->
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

                    val merged = buildList {
                        addAll(origLines.subList(0, startIdx))
                        addAll(alignedReplace)
                        addAll(origLines.subList(startIdx + searchLines.size, origLines.size))
                    }
                    val updated = merged.joinToString("\n")
                    val matchedOriginalSnippet = origLines
                        .subList(startIdx, startIdx + searchLines.size)
                        .joinToString("\n")
                    return PatchOutcome(
                        success = true,
                        matchMode = MatchMode.WHITESPACE_NORMALIZED,
                        updatedContent = updated,
                        diffPreview = generateUnifiedDiff(matchedOriginalSnippet, alignedReplace.joinToString("\n"))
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

    fun generateUnifiedDiff(before: String, after: String): String {
        val oldLines = before.replace("\r\n", "\n").lines()
        val newLines = after.replace("\r\n", "\n").lines()
        return buildString {
            oldLines.forEach { appendLine("- $it") }
            newLines.forEach { appendLine("+ $it") }
        }.trimEnd()
    }

    private fun normalizeWs(line: String): String =
        line.trim().replace(Regex("\\s+"), " ")

    private fun leadingWhitespace(line: String): String =
        line.takeWhile { it == ' ' || it == '\t' }
}
