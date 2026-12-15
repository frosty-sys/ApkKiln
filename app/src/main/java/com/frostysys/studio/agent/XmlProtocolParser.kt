package com.frostysys.studio.agent

import com.frostysys.studio.ai.ModelSmartnessTier
import java.util.Locale

sealed interface XmlToolCommand {
    data class Thought(val text: String) : XmlToolCommand
    data class Plan(val text: String) : XmlToolCommand
    data class FileRead(val path: String, val startLine: Int = 1, val endLine: Int = 500) : XmlToolCommand
    data class FileWrite(val path: String, val content: String) : XmlToolCommand
    data class FilePatch(val path: String, val search: String, val replace: String) : XmlToolCommand
    data class FileMove(val from: String, val to: String) : XmlToolCommand
    data class FileCopy(val from: String, val to: String) : XmlToolCommand
    data class FileDelete(val path: String) : XmlToolCommand
    data class HistoryRead(val commitId: String) : XmlToolCommand
    data class WebOpen(val url: String, val startLine: Int = 1, val endLine: Int = 300) : XmlToolCommand
    data class SpawnAgent(
        val id: String,
        val tier: ModelSmartnessTier,
        val targetFile: String,
        val taskPrompt: String
    ) : XmlToolCommand
    data class UserMessage(val text: String) : XmlToolCommand
}

data class ParsedXmlTurn(
    val thought: String?,
    val plan: String?,
    val commands: List<XmlToolCommand>,
    val userMessages: List<String>,
    val rawText: String
) {
    val hasExecutableTools: Boolean
        get() = commands.any {
            it !is XmlToolCommand.Plan &&
                it !is XmlToolCommand.Thought &&
                it !is XmlToolCommand.UserMessage
        }
}

/**
 * Tag-boundary XML-like plain-text protocol parser (does NOT use strict XmlPullParser).
 * Treats bodies inside `<file_write>`, `<search>`, `<replace>`, and `<spawn_agent>` as raw literal text
 * so Kotlin generics (`List<String>`) and comparisons (`a < b && c > d`) never need escaping.
 */
object XmlProtocolParser {

    private val STRUCTURAL_TAGS = listOf("file_write", "file_patch", "spawn_agent", "message", "search", "replace")
    private val COMPLETED_MASK_TAGS = listOf("thought", "plan", "file_write", "file_patch", "spawn_agent", "message")

    fun parse(rawOutput: String): ParsedXmlTurn {
        val text = rawOutput.replace("\r\n", "\n")
        val commands = mutableListOf<XmlToolCommand>()
        val messages = mutableListOf<String>()
        var planText: String? = null
        var thoughtText: String? = null

        // 0. <thought>...</thought> (hidden from chat bubble)
        Regex("(?s)<thought\\b[^>]*>(.*?)</thought>").findAll(text).forEach { m ->
            val t = m.groupValues[1].trim()
            if (t.isNotBlank()) {
                thoughtText = t
                commands.add(XmlToolCommand.Thought(t))
            }
        }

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

        // 3. <history_read commit="commit-1" /> (or commit="list")
        Regex("<history_read\\b([^>]*)/?>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val commit = attrs["commit"].orEmpty().trim()
            if (commit.isNotBlank()) {
                commands.add(XmlToolCommand.HistoryRead(commit))
            }
        }

        // 4. <web_open url="https://..." start="1" end="300" />
        Regex("<web_open\\b([^>]*)/?>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val url = attrs["url"].orEmpty().trim()
            if (url.isNotBlank()) {
                val start = attrs["start"]?.toIntOrNull()?.coerceAtLeast(1) ?: 1
                val end = attrs["end"]?.toIntOrNull()?.coerceAtLeast(start) ?: (start + 299)
                commands.add(XmlToolCommand.WebOpen(url, start, end))
            }
        }

        // 5. <file_move from="..." to="..." />
        Regex("<file_move\\b([^>]*)/?>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val from = attrs["from"].orEmpty().trim()
            val to = attrs["to"].orEmpty().trim()
            if (from.isNotBlank() && to.isNotBlank()) {
                commands.add(XmlToolCommand.FileMove(from, to))
            }
        }

        // 6. <file_copy from="..." to="..." />
        Regex("<file_copy\\b([^>]*)/?>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val from = attrs["from"].orEmpty().trim()
            val to = attrs["to"].orEmpty().trim()
            if (from.isNotBlank() && to.isNotBlank()) {
                commands.add(XmlToolCommand.FileCopy(from, to))
            }
        }

        // 7. <file_delete path="..." />
        Regex("<file_delete\\b([^>]*)/?>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val path = attrs["path"].orEmpty().trim()
            if (path.isNotBlank()) {
                commands.add(XmlToolCommand.FileDelete(path))
            }
        }

        // 8. <file_write path="...">raw code</file_write>
        Regex("(?s)<file_write\\b([^>]*)>(.*?)</file_write>").findAll(text).forEach { m ->
            val attrs = parseAttributes(m.groupValues[1])
            val path = attrs["path"].orEmpty().trim()
            val body = stripOptionalMarkdownFence(m.groupValues[2].trim('\n'))
            if (path.isNotBlank()) {
                commands.add(XmlToolCommand.FileWrite(path, body + "\n"))
            }
        }

        // 9. <file_patch path="..."><search>...</search><replace>...</replace></file_patch>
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

        // 10. <spawn_agent id="w1" tier="WORKER" target_file="...">prompt</spawn_agent>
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

        // 11. <message>...</message>
        Regex("(?s)<message\\b[^>]*>(.*?)</message>").findAll(text).forEach { m ->
            val msg = m.groupValues[1].trim()
            if (msg.isNotBlank()) {
                messages.add(msg)
                commands.add(XmlToolCommand.UserMessage(msg))
            }
        }

        // Fallback plain message if model replied without any XML tags
        if (messages.isEmpty() && commands.isEmpty() && text.isNotBlank()) {
            messages.add(text.trim())
        }

        return ParsedXmlTurn(
            thought = thoughtText,
            plan = planText,
            commands = commands,
            userMessages = messages,
            rawText = text
        )
    }

    /**
     * Masks completed XML blocks and inline backtick prose with spaces (preserving 1:1 character offsets),
     * then checks for unclosed structural tags, odd triple-backtick fences, or `finish_reason == "length"`.
     */
    fun isOutputTruncated(rawOutput: String, finishReason: String): Boolean {
        if (finishReason.equals("length", ignoreCase = true) ||
            finishReason.equals("max_tokens", ignoreCase = true)
        ) {
            return true
        }
        val text = rawOutput.replace("\r\n", "\n")
        val masked = maskCompletedRegionsWithSpaces(text)

        for (tag in STRUCTURAL_TAGS) {
            if (Regex("<$tag\\b[^>]*>").containsMatchIn(masked)) {
                return true
            }
        }
        val fenceCount = Regex("```").findAll(masked).count()
        if (fenceCount % 2 != 0) return true
        return false
    }

    /**
     * Masks completed XML blocks and inline single-backtick code spans with spaces while keeping 1:1 offsets.
     */
    internal fun maskCompletedRegionsWithSpaces(text: String): String {
        val chars = text.toCharArray()
        for (tag in COMPLETED_MASK_TAGS) {
            Regex("(?s)<$tag\\b[^>]*>.*?</$tag>").findAll(text).forEach { match ->
                for (i in match.range) chars[i] = ' '
            }
        }
        val afterBlocks = String(chars)
        // Mask inline backtick prose like `<file_write>` so mentions in prose aren't flagged as unclosed tags
        Regex("`[^`\\n]+`").findAll(afterBlocks).forEach { match ->
            for (i in match.range) chars[i] = ' '
        }
        return String(chars)
    }

    /**
     * Stitches continuation chunks via 3 strategies:
     * 1. Unclosed-tag restart (if nextChunk restarts the unclosed opening tag)
     * 2. Suffix/prefix overlap deduplication (min(prev, next, 800) down to 6 chars)
     * 3. Direct lossless concatenation
     */
    fun stitchContinuation(accumulated: String, nextChunk: String): String {
        if (accumulated.isBlank()) return nextChunk
        if (nextChunk.isBlank()) return accumulated

        val trimmedNext = nextChunk.trimStart('\n')
        val masked = maskCompletedRegionsWithSpaces(accumulated)

        // Strategy 1: Unclosed-tag restart detection
        for (tag in listOf("file_write", "file_patch", "spawn_agent", "message")) {
            val openMatch = Regex("<$tag\\b[^>]*>").findAll(masked).lastOrNull()
            if (openMatch != null) {
                val originalOpeningTag = accumulated.substring(openMatch.range)
                if (trimmedNext.startsWith(originalOpeningTag)) {
                    return accumulated.substring(0, openMatch.range.first) + trimmedNext
                }
            }
        }

        // Strategy 2: Suffix/prefix overlap deduplication (up to 800 chars down to 6 chars)
        val maxOverlap = minOf(800, accumulated.length, nextChunk.length)
        for (len in maxOverlap downTo 6) {
            if (accumulated.endsWith(nextChunk.substring(0, len))) {
                return accumulated + nextChunk.substring(len)
            }
        }

        // Strategy 3: Direct lossless concatenation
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
