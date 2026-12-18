package com.frostysys.studio.kmp

data class SurgicalPatchResult(
    val success: Boolean,
    val updatedContent: String,
    val strategyUsed: String,
    val errorMessage: String? = null,
    val matchedOriginal: String? = null,
    val appliedReplacement: String? = null,
    val linesAdded: Int = 0,
    val linesRemoved: Int = 0
)

object KmpSurgicalPatchEngine {
    fun applyPatch(fileContent: String, searchBlock: String, replaceBlock: String): SurgicalPatchResult {
        val normContent = fileContent.replace("\r\n", "\n")
        val normSearch = searchBlock.replace("\r\n", "\n")
        val normReplace = replaceBlock.replace("\r\n", "\n")

        if (normSearch.isEmpty()) {
            return SurgicalPatchResult(false, fileContent, "none", "Empty <search> block.")
        }

        // Tier 1: Exact substring match
        val exactIdx = normContent.indexOf(normSearch)
        if (exactIdx >= 0) {
            val secondIdx = normContent.indexOf(normSearch, exactIdx + 1)
            if (secondIdx >= 0) {
                return SurgicalPatchResult(
                    success = false,
                    updatedContent = fileContent,
                    strategyUsed = "ambiguous",
                    errorMessage = "Multiple matches found for <search> block; include more surrounding context."
                )
            }
            val updated = normContent.substring(0, exactIdx) + normReplace + normContent.substring(exactIdx + normSearch.length)
            return SurgicalPatchResult(
                success = true,
                updatedContent = updated,
                strategyUsed = "exact",
                matchedOriginal = normSearch,
                appliedReplacement = normReplace,
                linesAdded = normReplace.lines().size,
                linesRemoved = normSearch.lines().size
            )
        }

        // Tier 2: Line-trimmed whitespace-flexible match + indentation alignment
        val contentLines = normContent.split("\n")
        val searchLines = normSearch.split("\n").let { lines ->
            var start = 0
            var end = lines.size
            while (start < end && lines[start].isBlank()) start++
            while (end > start && lines[end - 1].isBlank()) end--
            lines.subList(start, end)
        }
        if (searchLines.isEmpty()) {
            return SurgicalPatchResult(false, fileContent, "none", "<search> block has only whitespace.")
        }

        val trimmedSearch = searchLines.map { it.trim() }
        val matchIndices = mutableListOf<Int>()
        for (i in 0..(contentLines.size - trimmedSearch.size)) {
            var matched = true
            for (j in trimmedSearch.indices) {
                if (contentLines[i + j].trim() != trimmedSearch[j]) {
                    matched = false
                    break
                }
            }
            if (matched) matchIndices.add(i)
        }

        if (matchIndices.isEmpty()) {
            return SurgicalPatchResult(
                success = false,
                updatedContent = fileContent,
                strategyUsed = "none",
                errorMessage = "Search block not found in file."
            )
        }
        if (matchIndices.size > 1) {
            return SurgicalPatchResult(
                success = false,
                updatedContent = fileContent,
                strategyUsed = "ambiguous",
                errorMessage = "Multiple whitespace-trimmed matches found; include more context lines."
            )
        }

        val startLine = matchIndices.first()
        val matchedSlice = contentLines.subList(startLine, startLine + trimmedSearch.size).joinToString("\n")
        val alignedReplace = alignIndentation(matchedSlice, searchLines, normReplace)

        val resultLines = mutableListOf<String>()
        resultLines.addAll(contentLines.subList(0, startLine))
        resultLines.addAll(alignedReplace.split("\n"))
        resultLines.addAll(contentLines.subList(startLine + trimmedSearch.size, contentLines.size))

        return SurgicalPatchResult(
            success = true,
            updatedContent = resultLines.joinToString("\n"),
            strategyUsed = "line_trimmed",
            matchedOriginal = matchedSlice,
            appliedReplacement = alignedReplace,
            linesAdded = alignedReplace.lines().size,
            linesRemoved = trimmedSearch.size
        )
    }

    fun revertAppliedPatch(currentContent: String, appliedReplacement: String, matchedOriginal: String): SurgicalPatchResult {
        val normContent = currentContent.replace("\r\n", "\n")
        val normRep = appliedReplacement.replace("\r\n", "\n")
        val idx = normContent.indexOf(normRep)
        if (idx < 0) {
            return SurgicalPatchResult(
                success = false,
                updatedContent = currentContent,
                strategyUsed = "revert_failed",
                errorMessage = "Applied replacement text no longer matches file content."
            )
        }
        val updated = normContent.substring(0, idx) + matchedOriginal + normContent.substring(idx + normRep.length)
        return SurgicalPatchResult(
            success = true,
            updatedContent = updated,
            strategyUsed = "reverted",
            matchedOriginal = normRep,
            appliedReplacement = matchedOriginal,
            linesAdded = matchedOriginal.lines().size,
            linesRemoved = normRep.lines().size
        )
    }

    private fun alignIndentation(matchedSlice: String, searchLines: List<String>, replaceText: String): String {
        val matchedIndent = matchedSlice.lines().firstOrNull { it.isNotBlank() }?.takeWhile { it == ' ' || it == '\t' } ?: ""
        val searchIndent = searchLines.firstOrNull { it.isNotBlank() }?.takeWhile { it == ' ' || it == '\t' } ?: ""
        if (matchedIndent == searchIndent) return replaceText
        return replaceText.lines().joinToString("\n") { line ->
            when {
                line.isBlank() -> line
                searchIndent.isNotEmpty() && line.startsWith(searchIndent) ->
                    matchedIndent + line.removePrefix(searchIndent)
                searchIndent.isEmpty() -> matchedIndent + line
                else -> line
            }
        }
    }
}
