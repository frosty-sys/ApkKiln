package com.frostysys.studio.kmp

sealed class XmlAction {
    data class Thought(val content: String) : XmlAction()
    data class Plan(val content: String) : XmlAction()
    data class FileRead(val path: String, val startLine: Int, val endLine: Int) : XmlAction()
    data class FileWrite(val path: String, val content: String) : XmlAction()
    data class FilePatch(val path: String, val search: String, val replace: String) : XmlAction()
    data class FileMove(val fromPath: String, val toPath: String) : XmlAction()
    data class FileCopy(val fromPath: String, val toPath: String) : XmlAction()
    data class FileDelete(val path: String) : XmlAction()
    data class HistoryRead(val commitId: String) : XmlAction()
    data class SpawnAgent(val task: String, val targetFiles: List<String>, val maxSteps: Int) : XmlAction()
    data class Message(val content: String) : XmlAction()
}

data class ParsedXmlTurn(
    val actions: List<XmlAction>,
    val userVisibleMessages: List<String>,
    val hasTruncatedOpenTags: Boolean
)

object KmpXmlProtocolParser {
    private val KNOWN_OPEN_TAGS = listOf(
        "thought", "plan", "file_read", "file_write", "file_patch",
        "file_move", "file_copy", "file_delete", "history_read", "spawn_agent", "message"
    )

    fun parseTurn(rawText: String): ParsedXmlTurn {
        val actions = mutableListOf<XmlAction>()
        val messages = mutableListOf<String>()
        val masked = StringBuilder(rawText)

        // Paired tags
        extractPaired(rawText, masked, "thought") { _, body -> actions.add(XmlAction.Thought(body.trim())) }
        extractPaired(rawText, masked, "plan") { _, body -> actions.add(XmlAction.Plan(body.trim())) }
        extractPaired(rawText, masked, "file_write") { attrs, body ->
            val path = parseAttr(attrs, "path")
            if (path.isNotBlank()) actions.add(XmlAction.FileWrite(path, trimSingleEdgeNewline(body)))
        }
        extractPaired(rawText, masked, "file_patch") { attrs, body ->
            val path = parseAttr(attrs, "path")
            val search = extractInnerBlock(body, "search")
            val replace = extractInnerBlock(body, "replace")
            if (path.isNotBlank() && search != null && replace != null) {
                actions.add(XmlAction.FilePatch(path, trimSingleEdgeNewline(search), trimSingleEdgeNewline(replace)))
            }
        }
        extractPaired(rawText, masked, "spawn_agent") { attrs, body ->
            val filesAttr = parseAttr(attrs, "files")
            val maxSteps = parseAttr(attrs, "max_steps").toIntOrNull()?.coerceIn(1, 6) ?: 4
            val files = filesAttr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (body.isNotBlank()) actions.add(XmlAction.SpawnAgent(body.trim(), files, maxSteps))
        }
        extractPaired(rawText, masked, "message") { _, body ->
            val clean = body.trim()
            if (clean.isNotEmpty()) {
                actions.add(XmlAction.Message(clean))
                messages.add(clean)
            }
        }

        // Self-closing or paired tags
        extractAnyTag(rawText, masked, "file_read") { attrs, _ ->
            val path = parseAttr(attrs, "path")
            val start = parseAttr(attrs, "start").toIntOrNull() ?: 1
            val end = parseAttr(attrs, "end").toIntOrNull() ?: (start + 499)
            if (path.isNotBlank()) actions.add(XmlAction.FileRead(path, start, end))
        }
        extractAnyTag(rawText, masked, "file_move") { attrs, _ ->
            val from = parseAttr(attrs, "from")
            val to = parseAttr(attrs, "to")
            if (from.isNotBlank() && to.isNotBlank()) actions.add(XmlAction.FileMove(from, to))
        }
        extractAnyTag(rawText, masked, "file_copy") { attrs, _ ->
            val from = parseAttr(attrs, "from")
            val to = parseAttr(attrs, "to")
            if (from.isNotBlank() && to.isNotBlank()) actions.add(XmlAction.FileCopy(from, to))
        }
        extractAnyTag(rawText, masked, "file_delete") { attrs, _ ->
            val path = parseAttr(attrs, "path")
            if (path.isNotBlank()) actions.add(XmlAction.FileDelete(path))
        }
        extractAnyTag(rawText, masked, "history_read") { attrs, body ->
            val id = parseAttr(attrs, "commit").ifBlank { body.trim() }.ifBlank { "list" }
            actions.add(XmlAction.HistoryRead(id))
        }

        val maskedStr = masked.toString()
        val hasTruncated = KNOWN_OPEN_TAGS.any { tag ->
            Regex("""<$tag(?:\s[^>]*)?>""", RegexOption.IGNORE_CASE).containsMatchIn(maskedStr)
        }

        return ParsedXmlTurn(
            actions = actions,
            userVisibleMessages = messages,
            hasTruncatedOpenTags = hasTruncated
        )
    }

    fun stitchContinuation(existing: String, continuation: String): String {
        if (continuation.isBlank()) return existing
        if (existing.isBlank()) return continuation

        // Strategy 1: Exact overlap between suffix of existing and prefix of continuation (800..6 chars)
        val maxCheck = minOf(800, existing.length, continuation.length)
        for (len in maxCheck downTo 6) {
            if (existing.endsWith(continuation.substring(0, len))) {
                return existing + continuation.substring(len)
            }
        }

        // Strategy 2: Trimmed suffix match
        val trimmedCont = continuation.trimStart()
        val maxTrimCheck = minOf(500, existing.length, trimmedCont.length)
        for (len in maxTrimCheck downTo 8) {
            if (existing.endsWith(trimmedCont.substring(0, len))) {
                return existing + trimmedCont.substring(len)
            }
        }

        // Strategy 3: Line boundary overlap
        val existLines = existing.lines()
        val contLines = continuation.lines()
        for (k in minOf(12, existLines.size, contLines.size) downTo 2) {
            if (existLines.takeLast(k) == contLines.take(k)) {
                return existing + "\n" + contLines.drop(k).joinToString("\n")
            }
        }

        return existing + continuation
    }

    private fun extractPaired(
        raw: String,
        masked: StringBuilder,
        tag: String,
        onMatch: (attrs: String, body: String) -> Unit
    ) {
        val regex = Regex("""<$tag(\s[^>]*)?>([\s\S]*?)</$tag>""", RegexOption.IGNORE_CASE)
        for (m in regex.findAll(raw)) {
            onMatch(m.groupValues[1], m.groupValues[2])
            maskRange(masked, m.range.first, m.range.last)
        }
    }

    private fun extractAnyTag(
        raw: String,
        masked: StringBuilder,
        tag: String,
        onMatch: (attrs: String, body: String) -> Unit
    ) {
        val selfClosing = Regex("""<$tag(\s[^>]*?)/>""", RegexOption.IGNORE_CASE)
        for (m in selfClosing.findAll(raw)) {
            onMatch(m.groupValues[1], "")
            maskRange(masked, m.range.first, m.range.last)
        }
        val paired = Regex("""<$tag(\s[^>]*)?>([\s\S]*?)</$tag>""", RegexOption.IGNORE_CASE)
        for (m in paired.findAll(raw)) {
            onMatch(m.groupValues[1], m.groupValues[2])
            maskRange(masked, m.range.first, m.range.last)
        }
    }

    private fun extractInnerBlock(body: String, tag: String): String? {
        val m = Regex("""<$tag>([\s\S]*?)</$tag>""", RegexOption.IGNORE_CASE).find(body)
        return m?.groupValues?.get(1)
    }

    private fun parseAttr(attrs: String, name: String): String {
        val m = Regex("""\b$name\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE).find(attrs)
        return m?.groupValues?.get(1)?.trim() ?: ""
    }

    private fun trimSingleEdgeNewline(s: String): String {
        var out = s
        if (out.startsWith("\r\n")) out = out.drop(2) else if (out.startsWith("\n")) out = out.drop(1)
        if (out.endsWith("\r\n")) out = out.dropLast(2) else if (out.endsWith("\n")) out = out.dropLast(1)
        return out
    }

    private fun maskRange(sb: StringBuilder, start: Int, endInclusive: Int) {
        for (i in start..endInclusive.coerceAtMost(sb.length - 1)) {
            sb.set(i, ' ')
        }
    }
}
