package com.frostysys.studio.agent

import com.frostysys.studio.ai.ModelSmartnessTier
import java.util.Locale

sealed interface XmlToolCommand {
    data class Plan(val text: String) : XmlToolCommand
    data class FileRead(val path: String, val startLine: Int = 1, val endLine: Int = 500) : XmlToolCommand
    data class FileWrite(val path: String, val content: String) : XmlToolCommand
    data class FilePatch(val path: String, val search: String, val replace: String) : XmlToolCommand
    data class FileMove(val from: String, val to: String) : XmlToolCommand
    data class FileDelete(val path: String) : XmlToolCommand
    data class HistoryRead(val commitId: String) : XmlToolCommand
    data class SpawnAgent(
        val id: String,
        val tier: ModelSmartnessTier,
        val targetFile: String,
        val taskPrompt: String
    ) : XmlToolCommand
    data class UserMessage(val text: String) : XmlToolCommand
}

data class ParsedXmlTurn(
    val plan: String?,
    val commands: List<XmlToolCommand>,
    val userMessages: List<String>,
    val rawText: String
) {
    val hasExecutableTools: Boolean
        get() = commands.any {
            it !is XmlToolCommand.Plan && it !is XmlToolCommand.UserMessage
        }
}

/**
 * Strict yet resilient XML-like tag parser for the PatchForge protocol.
 * Safely handles raw unescaped Kotlin code (including `<T>`, `a < b && c > d`) inside
 * `<file_write>`, `<search>`, `<replace>`, and `<spawn_agent>`.
 */
object XmlProtocolParser {

    private val UNCLOSED_TAGS = listOf("file_write", "file_patch", "spawn_agent", "search", "replace")

    fun parse(rawOutput: String): ParsedXmlTurn {
        val text = rawOutput.replace("\r\n", "\n")
        val commands = mutableListOf<XmlToolCommand>()
        val messages = mutableListOf<String>()
        var planText: String? = null

        // 1. <plan>...</plan>
        Regex("(?s)<plan\\b[^>]*>(.*?)</plan>").findAll(text).forEach { m ->
            val p = m.groupValues[1].trim()
            if (p.isNotBlank()) {
                planText = p
                commands.add(XmlToolCommand.Plan(p))
            }
        }

        // 2. <file_read path="..." start="..." end="..." />
        Regex("<file_read\\b([^>]*)/?>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val path = attrs["path"].orEmpty().trim()
            if (path.isNotBlank()) {
                val start = attrs["start"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                val end = attrs["end"]?.toIntOrNull()?.coerceAtLeast(start) ?: (start + 499)
                commands.add(XmlToolCommand.FileRead(path, start, end))
            }
        }

        // 3. <history_read commit="commit-1" />
        Regex("<history_read\\b([^>]*)/?>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val commit = attrs["commit"].orEmpty().trim()
            if (commit.isNotBlank()) {
                commands.add(XmlToolCommand.HistoryRead(commit))
            }
        }

        // 4. <file_move from="..." to="..." />
        Regex("<file_move\\b([^>]*)/?>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val from = attrs["from"].orEmpty().trim()
            val to = attrs["to"].orEmpty().trim()
            if (from.isNotBlank() && to.isNotBlank()) {
                commands.add(XmlToolCommand.FileMove(from, to))
            }
        }

        // 5. <file_delete path="..." />
        Regex("<file_delete\\b([^>]*)/?>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val path = attrs["path"].orEmpty().trim()
            if (path.isNotBlank()) {
                commands.add(XmlToolCommand.FileDelete(path))
            }
        }

        // 6. <file_write path="...">raw code</file_write>
        Regex("(?s)<file_write\\b([^>]*)>(.*?)</file_write>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val path = attrs["path"].orEmpty().trim()
            val body = stripOptionalMarkdownFence(m.groupValues[2].trim('\n'))
            if (path.isNotBlank()) {
                commands.add(XmlToolCommand.FileWrite(path, body + "\n"))
            }
        }

        // 7. <file_patch path="..."><search>...</search><replace>...</replace></file_patch>
        Regex("(?s)<file_patch\\b([^>]*)>(.*?)</file_patch>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val path = attrs["path"].orEmpty().trim()
            val inner = m.groupValues[2]
            val searchMatch = Regex("(?s)<search>(.*?)</search>").find(inner)
            val replaceMatch = Regex("(?s)<replace>(.*?)</replace>").find(inner)
            if (path.isNotBlank() && searchMatch != null && replaceMatch != null) {
                commands.add(
                    XmlToolCommand.FilePatch(
                        path = path,
                        search = stripOptionalMarkdownFence(searchMatch.groupValues[1]),
                        replace = stripOptionalMarkdownFence(replaceMatch.groupValues[1])
                    )
                )
            }
        }

        // 8. <spawn_agent id="w1" tier="WORKER" target_file="...">prompt</spawn_agent>
        Regex("(?s)<spawn_agent\\b([^>]*)>(.*?)</spawn_agent>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val id = attrs["id"].orEmpty().trim().ifBlank { "w${commands.size + 1}" }
            val tierStr = attrs["tier"].orEmpty().trim().uppercase(Locale.US)
            val tier = when (tierStr) {
                "ARCHITECT" -> ModelSmartnessTier.ARCHITECT
                "BUILDER" -> ModelSmartnessTier.BUILDER
                else -> ModelSmartnessTier.WORKER
            }
            val targetFile = attrs["target_file"].orEmpty().trim()
            val prompt = m.groupValues[2].trim()
            if (targetFile.isNotBlank() && prompt.isNotBlank()) {
                commands.add(XmlToolCommand.SpawnAgent(id, tier, targetFile, prompt))
            }
        }

        // 9. <message>...</message>
        Regex("(?s)<message\\b[^>]*>(.*?)</message>").findAll(text).forEach { m ->
            val msg = m.groupValues[1].trim()
            if (msg.isNotBlank()) {
                messages.add(msg)
                commands.add(XmlToolCommand.UserMessage(msg))
            }
        }

        // Fallback plain message if model replied without XML tags at all
        if (messages.isEmpty() && commands.isEmpty() && text.isNotBlank()) {
            val cleaned = text.trim()
            messages.add(cleaned)
        }

        return ParsedXmlTurn(
            plan = planText,
            commands = commands,
            userMessages = messages,
            rawText = text
        )
    }

    /**
     * Detects mid-stream cutoff via finish_reason == "length", unclosed structural XML tags,
     * or odd triple-backtick fences.
     */
    fun isOutputTruncated(rawOutput: String, finishReason: String): Boolean {
        if (finishReason.equals("length", ignoreCase = true) ||
            finishReason.equals("max_tokens", ignoreCase = true)
        ) {
            return true
        }
        val text = rawOutput.replace("\r\n", "\n")
        for (tag in UNCLOSED_TAGS) {
            val openCount = Regex("<$tag\\b[^>]*>").findAll(text).count()
            val closeCount = Regex("</$tag>").findAll(text).count()
            if (openCount > closeCount) return true
        }
        val fenceCount = Regex("```").findAll(text).count()
        if (fenceCount % 2 != 0) return true
        return false
    }

    /**
     * Stitches a continuation chunk onto accumulated partial output using either:
     * 1. Unclosed-tag restart detection (if model restated the opening tag), or
     * 2. Longest suffix/prefix overlap deduplication.
     */
    fun stitchContinuation(accumulated: String, nextChunk: String): String {
        if (accumulated.isBlank()) return nextChunk
        if (nextChunk.isBlank()) return accumulated

        val trimmedNext = nextChunk.trimStart('\n')

        // Check if model restarted an unclosed tag
        for (tag in listOf("file_write", "file_patch", "spawn_agent")) {
            val openRegex = Regex("<$tag\\b[^>]*>")
            val opens = openRegex.findAll(accumulated).toList()
            val closes = Regex("</$tag>").findAll(accumulated).count()
            if (opens.size > closes) {
                val lastOpen = opens.last()
                if (trimmedNext.startsWith(lastOpen.value)) {
                    return accumulated.substring(0, lastOpen.range.first) + trimmedNext
                }
            }
        }

        // Suffix/prefix overlap deduplication (up to 240 chars)
        val maxOverlap = minOf(240, accumulated.length, nextChunk.length)
        for (len in maxOverlap downTo 12) {
            if (accumulated.endsWith(nextChunk.substring(0, len))) {
                return accumulated + nextChunk.substring(len)
            }
        }

        return accumulated + nextChunk
    }

    private fun parseAttributes(attrString: String): Map<String, String> {
        val map = linkedMapOf<String, String>()
        Regex("""(\w+)\s*=\s*"([^"]*)"""").findAll(attrString).forEach { m ->
            map[m.groupValues[1].lowercase(Locale.US)] = m.groupValues[2]
        }
        Regex("""(\w+)\s*=\s*'([^']*)'""").findAll(attrString).forEach { m ->
            val key = m.groupValues[1].lowercase(Locale.US)
            if (key !in map) map[key] = m.groupValues[2]
        }
        return map
    }

    private fun stripOptionalMarkdownFence(raw: String): String {
        val trimmed = raw.trim('\n')
        val lines = trimmed.split("\n")
        if (lines.size >= 2 && lines.first().trimStart().startsWith("```") && lines.last().trim() == "```") {
            return lines.subList(1, lines.lastIndex).joinToString("\n")
        }
        return trimmed
    }
}
