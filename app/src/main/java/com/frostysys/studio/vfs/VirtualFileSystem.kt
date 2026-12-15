package com.frostysys.studio.vfs

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class StudioProjectMeta(
    val id: String,
    val name: String,
    val packageName: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

data class VfsFileEntry(
    val path: String,
    val lineCount: Int,
    val charCount: Int,
    val sizeBytes: Int,
    val isModified: Boolean,
    val isEmpty: Boolean,
    val isLarge: Boolean,
    val extension: String
)

data class VfsCommitSnapshot(
    val commitId: String,
    val message: String,
    val timestampMs: Long,
    val changedFiles: List<String>,
    val files: Map<String, String>
)

data class ArchivedHistoryCommit(
    val commitId: String,
    val summaryBullets: String,
    val timestampMs: Long,
    val verbatimMessages: List<Pair<String, String>> // role to content
)

/**
 * Local-first Virtual File System persisted under `filesDir/studio_projects/<projectId>/`.
 * Features:
 * - Strict path traversal sanitizer (`normalizePath`) + trailing separator confinement check
 * - Tree-only default listing with `[OPEN]`, `[EMPTY]`, `[LARGE >500L]`, `[MODIFIED]` badges
 * - 500-line windowed reads (`MAX_AUTO_READ_LINES = 500`)
 * - Pre-turn & post-turn commit snapshots, surgical patch revert, and archived history commits
 */
class VirtualFileSystem(context: Context) {
    companion object {
        const val MAX_AUTO_READ_LINES = 500
        private val FORBIDDEN_PATH_CHARS = Regex("[\\u0000\\r\\n<>:\"|?*]")
    }

    private val appContext = context.applicationContext
    private val rootDir = File(appContext.filesDir, "studio_projects").apply { mkdirs() }
    private val indexFile = File(rootDir, "projects_index.json")

    private val projects = mutableListOf<StudioProjectMeta>()
    private var activeProjectId: String = ""
    private val modifiedPaths = linkedSetOf<String>()
    private val lastDiffsByPath = linkedMapOf<String, String>()

    init {
        loadProjectIndex()
        if (projects.isEmpty()) {
            val starter = createProject("MyAiAndroidApp", "com.example.aiapp")
            activeProjectId = starter.id
        } else {
            activeProjectId = projects.first().id
        }
    }

    @Synchronized
    fun listProjects(): List<StudioProjectMeta> = projects.toList()

    @Synchronized
    fun getActiveProject(): StudioProjectMeta =
        projects.firstOrNull { it.id == activeProjectId } ?: projects.first()

    @Synchronized
    fun setActiveProject(projectId: String): StudioProjectMeta? {
        val found = projects.firstOrNull { it.id == projectId } ?: return null
        activeProjectId = found.id
        modifiedPaths.clear()
        lastDiffsByPath.clear()
        return found
    }

    @Synchronized
    fun createProject(appName: String, packageName: String): StudioProjectMeta {
        val cleanName = appName.trim().ifBlank { "MyAiAndroidApp" }
        val cleanPkg = sanitizePackageName(packageName)
        val id = "proj_" + UUID.randomUUID().toString().take(8)
        val now = System.currentTimeMillis()
        val meta = StudioProjectMeta(
            id = id,
            name = cleanName,
            packageName = cleanPkg,
            createdAtMs = now,
            updatedAtMs = now
        )
        projects.add(0, meta)
        activeProjectId = id
        modifiedPaths.clear()
        lastDiffsByPath.clear()

        val files = ProjectTemplates.createAndroidStarterFiles(cleanName, cleanPkg)
        val workDir = projectWorkDir(id).apply { mkdirs() }
        files.forEach { (relPath, content) ->
            writeRawFile(workDir, relPath, content)
        }
        saveProjectIndex()
        createCommitSnapshot("Initial Android Compose Starter Template", files.keys.toList())
        return meta
    }

    @Synchronized
    fun deleteProject(projectId: String): Boolean {
        if (projects.size <= 1) return false
        val removed = projects.removeAll { it.id == projectId }
        if (!removed) return false
        File(rootDir, projectId).deleteRecursively()
        if (activeProjectId == projectId) {
            activeProjectId = projects.first().id
            modifiedPaths.clear()
            lastDiffsByPath.clear()
        }
        saveProjectIndex()
        return true
    }

    fun getActiveProjectDir(): File = projectWorkDir(activeProjectId)

    @Synchronized
    fun listFiles(): List<VfsFileEntry> {
        val base = projectWorkDir(activeProjectId)
        if (!base.exists()) return emptyList()
        return base.walkTopDown()
            .filter { it.isFile }
            .map { file ->
                val rel = file.relativeTo(base).path.replace('\\', '/')
                val text = runCatching { file.readText() }.getOrDefault("")
                val lines = if (text.isEmpty()) 0 else text.count { it == '\n' } + 1
                VfsFileEntry(
                    path = rel,
                    lineCount = lines,
                    charCount = text.length,
                    sizeBytes = text.toByteArray(Charsets.UTF_8).size,
                    isModified = rel in modifiedPaths,
                    isEmpty = text.isBlank(),
                    isLarge = lines > MAX_AUTO_READ_LINES,
                    extension = rel.substringAfterLast('.', "").lowercase()
                )
            }
            .sortedBy { it.path }
            .toList()
    }

    @Synchronized
    fun readAllFilesMap(): Map<String, String> {
        val base = projectWorkDir(activeProjectId)
        if (!base.exists()) return emptyMap()
        val result = linkedMapOf<String, String>()
        base.walkTopDown()
            .filter { it.isFile }
            .sortedBy { it.relativeTo(base).path }
            .forEach { file ->
                val rel = file.relativeTo(base).path.replace('\\', '/')
                result[rel] = runCatching { file.readText() }.getOrDefault("")
            }
        return result
    }

    @Synchronized
    fun buildFileTreeSummary(openFilePath: String? = null): String {
        val entries = listFiles()
        val project = getActiveProject()
        return buildString {
            appendLine("PROJECT: ${project.name} (${project.packageName})")
            appendLine("FILES (${entries.size}):")
            entries.forEach { e ->
                val tags = buildList {
                    if (openFilePath != null && e.path == openFilePath) add("[OPEN]")
                    if (e.isEmpty) add("[EMPTY]")
                    if (e.isLarge) add("[LARGE >500L — use line range]")
                    if (e.isModified) add("[MODIFIED]")
                }
                val suffix = if (tags.isNotEmpty()) " " + tags.joinToString(" ") else ""
                appendLine("- ${e.path} (${e.lineCount}L, ${e.charCount} chars)$suffix")
            }
            val historyCommits = listHistoryCommits()
            if (historyCommits.isNotEmpty()) {
                appendLine("ARCHIVED HISTORY: ${historyCommits.joinToString(", ") { it.commitId }}")
            }
            val commits = listCommits()
            if (commits.isNotEmpty()) {
                appendLine("SNAPSHOTS: ${commits.takeLast(5).joinToString(", ") { it.commitId }}")
            }
        }.trimEnd()
    }

    /**
     * Compact read-only symbol summary of related Kotlin files for scoped worker sub-agents.
     */
    @Synchronized
    fun buildCompactSymbolSummary(excludePath: String): String {
        val files = readAllFilesMap()
        val symbolRegex = Regex("""^\s*(package\s+[\w.]+|(?:public\s+|internal\s+|data\s+|sealed\s+|enum\s+)?(?:class|object|interface|fun)\s+[A-Za-z0-9_<>]+[^\n{]*)""")
        return buildString {
            files.forEach { (path, content) ->
                if (path == excludePath || !path.endsWith(".kt")) return@forEach
                val symbols = content.lineSequence()
                    .mapNotNull { line -> symbolRegex.find(line)?.groupValues?.getOrNull(1)?.trim() }
                    .take(12)
                    .toList()
                if (symbols.isNotEmpty()) {
                    appendLine("$path:")
                    symbols.forEach { appendLine("  $it") }
                }
            }
        }.take(2400).trimEnd()
    }

    @Synchronized
    fun readFile(relPath: String): String? {
        val target = resolveSafeFile(relPath) ?: return null
        if (!target.exists() || !target.isFile) return null
        return runCatching { target.readText() }.getOrNull()
    }

    /**
     * Windowed read capped at 500 lines (`MAX_AUTO_READ_LINES`) per call.
     */
    @Synchronized
    fun readFileWindow(relPath: String, startLine: Int = 1, endLine: Int = MAX_AUTO_READ_LINES): String {
        val clean = normalizePath(relPath) ?: return "ERROR: Invalid file path: $relPath"
        val content = readFile(clean) ?: return "ERROR: File not found: $clean"
        val lines = content.replace("\r\n", "\n").split("\n")
        val total = lines.size
        val safeStart = startLine.coerceIn(1, total.coerceAtLeast(1))
        val safeEnd = endLine.coerceIn(safeStart, (safeStart + MAX_AUTO_READ_LINES - 1).coerceAtMost(total))
        return buildString {
            appendLine("FILE: $clean (lines $safeStart-$safeEnd of $total)")
            for (i in safeStart..safeEnd) {
                appendLine("$i: ${lines[i - 1]}")
            }
            if (safeEnd < total) {
                val nextStart = safeEnd + 1
                val nextEnd = (safeEnd + MAX_AUTO_READ_LINES).coerceAtMost(total)
                appendLine("[NOTICE] ${total - safeEnd} more lines remain. Read next slice with: <file_read path=\"$clean\" start=\"$nextStart\" end=\"$nextEnd\" />")
            }
        }.trimEnd()
    }

    @Synchronized
    fun writeFile(relPath: String, content: String, markModified: Boolean = true): Boolean {
        val clean = normalizePath(relPath) ?: return false
        val previous = readFile(clean)
        val target = resolveSafeFile(clean) ?: return false
        target.parentFile?.mkdirs()
        target.writeText(content)
        if (markModified) {
            modifiedPaths.add(clean)
            if (previous != null && previous != content) {
                lastDiffsByPath[clean] = SurgicalPatchEngine.generateUnifiedDiff(previous, content)
            }
        }
        touchActiveProject()
        return true
    }

    @Synchronized
    fun patchFile(relPath: String, search: String, replace: String): SurgicalPatchEngine.PatchOutcome {
        val clean = normalizePath(relPath)
            ?: return SurgicalPatchEngine.PatchOutcome(false, SurgicalPatchEngine.MatchMode.NOT_FOUND, "", "", errorMessage = "Invalid path: $relPath")
        val current = readFile(clean)
            ?: return SurgicalPatchEngine.PatchOutcome(false, SurgicalPatchEngine.MatchMode.NOT_FOUND, "", "", errorMessage = "File not found: $clean")
        val outcome = SurgicalPatchEngine.applyPatch(current, search, replace)
        if (outcome.success) {
            val target = resolveSafeFile(clean)
                ?: return SurgicalPatchEngine.PatchOutcome(false, SurgicalPatchEngine.MatchMode.NOT_FOUND, "", "", errorMessage = "Invalid path: $relPath")
            target.parentFile?.mkdirs()
            target.writeText(outcome.updatedContent)
            modifiedPaths.add(clean)
            lastDiffsByPath[clean] = outcome.diffPreview
            touchActiveProject()
        }
        return outcome
    }

    @Synchronized
    fun revertPatch(relPath: String, appliedReplacement: String, matchedOriginal: String): SurgicalPatchEngine.PatchOutcome {
        val clean = normalizePath(relPath)
            ?: return SurgicalPatchEngine.PatchOutcome(false, SurgicalPatchEngine.MatchMode.NOT_FOUND, "", "", errorMessage = "Invalid path: $relPath")
        val current = readFile(clean)
            ?: return SurgicalPatchEngine.PatchOutcome(false, SurgicalPatchEngine.MatchMode.NOT_FOUND, "", "", errorMessage = "File not found: $clean")
        val outcome = SurgicalPatchEngine.revertAppliedPatch(current, appliedReplacement, matchedOriginal)
        if (outcome.success) {
            val target = resolveSafeFile(clean)
                ?: return SurgicalPatchEngine.PatchOutcome(false, SurgicalPatchEngine.MatchMode.NOT_FOUND, "", "", errorMessage = "Invalid path: $relPath")
            target.writeText(outcome.updatedContent)
            lastDiffsByPath[clean] = outcome.diffPreview
            touchActiveProject()
        }
        return outcome
    }

    @Synchronized
    fun copyFile(fromRelPath: String, toRelPath: String): Boolean {
        val fromClean = normalizePath(fromRelPath) ?: return false
        val toClean = normalizePath(toRelPath) ?: return false
        val content = readFile(fromClean) ?: return false
        val target = resolveSafeFile(toClean) ?: return false
        target.parentFile?.mkdirs()
        target.writeText(content)
        modifiedPaths.add(toClean)
        touchActiveProject()
        return true
    }

    @Synchronized
    fun moveFile(fromRelPath: String, toRelPath: String): Boolean {
        val fromClean = normalizePath(fromRelPath) ?: return false
        val toClean = normalizePath(toRelPath) ?: return false
        val content = readFile(fromClean) ?: return false
        val fromFile = resolveSafeFile(fromClean) ?: return false
        val toFile = resolveSafeFile(toClean) ?: return false
        toFile.parentFile?.mkdirs()
        toFile.writeText(content)
        fromFile.delete()
        modifiedPaths.remove(fromClean)
        modifiedPaths.add(toClean)
        touchActiveProject()
        return true
    }

    @Synchronized
    fun deleteFile(relPath: String): Boolean {
        val clean = normalizePath(relPath) ?: return false
        val target = resolveSafeFile(clean) ?: return false
        if (!target.exists()) return false
        val ok = target.delete()
        if (ok) {
            modifiedPaths.remove(clean)
            lastDiffsByPath.remove(clean)
            touchActiveProject()
        }
        return ok
    }

    @Synchronized
    fun getLastDiff(relPath: String): String? = lastDiffsByPath[relPath]

    @Synchronized
    fun clearModifiedFlags() {
        modifiedPaths.clear()
    }

    // ── Commit Snapshots & Undo Turn ──────────────────────────────────────────

    @Synchronized
    fun createCommitSnapshot(message: String, changedFiles: List<String>): VfsCommitSnapshot {
        val commitsDir = projectCommitsDir(activeProjectId).apply { mkdirs() }
        val nextNum = (listCommits().size + 1)
        val commitId = "commit-$nextNum"
        val filesMap = readAllFilesMap()
        val snapshot = VfsCommitSnapshot(
            commitId = commitId,
            message = message.ifBlank { "Studio update #$nextNum" },
            timestampMs = System.currentTimeMillis(),
            changedFiles = changedFiles.distinct(),
            files = filesMap
        )
        val obj = JSONObject().apply {
            put("commitId", snapshot.commitId)
            put("message", snapshot.message)
            put("timestampMs", snapshot.timestampMs)
            put("changedFiles", JSONArray(snapshot.changedFiles))
            val filesObj = JSONObject()
            filesMap.forEach { (k, v) -> filesObj.put(k, v) }
            put("files", filesObj)
        }
        File(commitsDir, "$commitId.json").writeText(obj.toString())
        return snapshot
    }

    @Synchronized
    fun listCommits(): List<VfsCommitSnapshot> {
        val commitsDir = projectCommitsDir(activeProjectId)
        if (!commitsDir.exists()) return emptyList()
        return commitsDir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            .orEmpty()
            .mapNotNull { file -> parseCommitFile(file) }
            .sortedBy { it.timestampMs }
    }

    // ── Archived Compacted History Commits ────────────────────────────────────

    @Synchronized
    fun archiveHistoryCommit(
        summaryBullets: String,
        verbatimMessages: List<Pair<String, String>>
    ): ArchivedHistoryCommit {
        val dir = projectHistoryCommitsDir(activeProjectId).apply { mkdirs() }
        val nextNum = listHistoryCommits().size + 1
        val commitId = "commit-$nextNum"
        val record = ArchivedHistoryCommit(
            commitId = commitId,
            summaryBullets = summaryBullets,
            timestampMs = System.currentTimeMillis(),
            verbatimMessages = verbatimMessages
        )
        val arr = JSONArray()
        verbatimMessages.forEach { (role, content) ->
            arr.put(JSONObject().put("role", role).put("content", content))
        }
        val obj = JSONObject().apply {
            put("commitId", record.commitId)
            put("summaryBullets", record.summaryBullets)
            put("timestampMs", record.timestampMs)
            put("messages", arr)
        }
        File(dir, "$commitId.json").writeText(obj.toString())
        return record
    }

    @Synchronized
    fun listHistoryCommits(): List<ArchivedHistoryCommit> {
        val dir = projectHistoryCommitsDir(activeProjectId)
        if (!dir.exists()) return emptyList()
        return dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            .orEmpty()
            .mapNotNull { parseHistoryCommitFile(it) }
            .sortedBy { it.timestampMs }
    }

    @Synchronized
    fun readCommitVerbatim(commitId: String): String {
        val trimmed = commitId.trim()
        if (trimmed.equals("list", ignoreCase = true)) {
            val hist = listHistoryCommits()
            val vfsCommits = listCommits()
            return buildString {
                if (hist.isNotEmpty()) {
                    appendLine("ARCHIVED CHAT HISTORY COMMITS:")
                    hist.forEach { h ->
                        appendLine("- ${h.commitId} (${h.verbatimMessages.size} msgs): ${h.summaryBullets.lineSequence().firstOrNull().orEmpty().take(100)}")
                    }
                }
                if (vfsCommits.isNotEmpty()) {
                    appendLine("VFS FILE SNAPSHOTS:")
                    vfsCommits.forEach { s ->
                        appendLine("- ${s.commitId}: ${s.message} (${s.changedFiles.size} file(s))")
                    }
                }
                if (hist.isEmpty() && vfsCommits.isEmpty()) {
                    appendLine("No commits recorded yet.")
                }
            }.trimEnd()
        }

        val cleanId = trimmed.replace(Regex("[^A-Za-z0-9_-]"), "")
        // Prefer archived chat history commit if present
        val histFile = File(projectHistoryCommitsDir(activeProjectId), "$cleanId.json")
        parseHistoryCommitFile(histFile)?.let { h ->
            return buildString {
                appendLine("ARCHIVED HISTORY COMMIT: ${h.commitId}")
                appendLine("SUMMARY:")
                appendLine(h.summaryBullets)
                appendLine()
                appendLine("VERBATIM MESSAGES (${h.verbatimMessages.size}):")
                h.verbatimMessages.forEachIndexed { idx, (role, content) ->
                    appendLine("[${idx + 1}] ${role.uppercase()}: ${content.take(1500)}")
                }
            }.trimEnd()
        }

        // Fall back to VFS snapshot commit
        val file = File(projectCommitsDir(activeProjectId), "$cleanId.json")
        val snap = parseCommitFile(file) ?: return "ERROR: Commit '$commitId' not found."
        return buildString {
            appendLine("COMMIT: ${snap.commitId}")
            appendLine("MESSAGE: ${snap.message}")
            appendLine("CHANGED FILES: ${snap.changedFiles.joinToString(", ")}")
            snap.changedFiles.take(4).forEach { path ->
                val text = snap.files[path]
                if (text != null) {
                    appendLine("--- $path ---")
                    appendLine(text.take(2500))
                }
            }
        }.trimEnd()
    }

    @Synchronized
    fun restoreCommit(commitId: String): Boolean {
        val cleanId = commitId.trim().replace(Regex("[^A-Za-z0-9_-]"), "")
        val file = File(projectCommitsDir(activeProjectId), "$cleanId.json")
        val snap = parseCommitFile(file) ?: return false
        val workDir = projectWorkDir(activeProjectId)
        workDir.deleteRecursively()
        workDir.mkdirs()
        snap.files.forEach { (relPath, content) ->
            writeRawFile(workDir, relPath, content)
        }
        modifiedPaths.clear()
        lastDiffsByPath.clear()
        touchActiveProject()
        return true
    }

    @Synchronized
    fun undoLastTurn(): String? {
        val commits = listCommits()
        if (commits.size < 2) return null
        val target = commits[commits.size - 2]
        val latest = commits.last()
        if (restoreCommit(target.commitId)) {
            File(projectCommitsDir(activeProjectId), "${latest.commitId}.json").delete()
            return target.commitId
        }
        return null
    }

    // ── Path Traversal Sanitizer & Confinement ────────────────────────────────

    fun normalizePath(raw: String): String? {
        if (FORBIDDEN_PATH_CHARS.containsMatchIn(raw)) return null
        var norm = raw.trim().replace('\\', '/')
        while (norm.startsWith("./")) norm = norm.removePrefix("./")
        norm = norm.trimStart('/')
        if (norm.isEmpty()) return null
        val segments = norm.split('/')
        if (segments.any { it.isEmpty() || it == "." || it == ".." }) return null
        return segments.joinToString("/")
    }

    private fun projectWorkDir(projectId: String): File = File(File(rootDir, projectId), "workspace")

    private fun projectCommitsDir(projectId: String): File = File(File(rootDir, projectId), "commits")

    private fun projectHistoryCommitsDir(projectId: String): File = File(File(rootDir, projectId), "history_commits")

    private fun resolveSafeFile(relPath: String): File? {
        val clean = normalizePath(relPath) ?: return null
        val base = projectWorkDir(activeProjectId).canonicalFile
        val target = File(base, clean).canonicalFile
        val basePrefix = if (base.path.endsWith(File.separator)) base.path else base.path + File.separator
        if (!target.path.startsWith(basePrefix)) return null
        return target
    }

    private fun sanitizePackageName(raw: String): String {
        val cleaned = raw.trim().lowercase()
            .replace(Regex("[^a-z0-9._]"), "")
            .split('.')
            .filter { it.isNotBlank() }
            .joinToString(".")
        return if (cleaned.contains('.') && cleaned.first().isLetter()) cleaned else "com.example.aiapp"
    }

    private fun writeRawFile(baseDir: File, relPath: String, content: String) {
        val clean = normalizePath(relPath) ?: return
        val baseCanonical = baseDir.canonicalFile
        val out = File(baseCanonical, clean).canonicalFile
        val basePrefix = if (baseCanonical.path.endsWith(File.separator)) baseCanonical.path else baseCanonical.path + File.separator
        if (!out.path.startsWith(basePrefix)) return
        out.parentFile?.mkdirs()
        out.writeText(content)
    }

    private fun touchActiveProject() {
        val idx = projects.indexOfFirst { it.id == activeProjectId }
        if (idx >= 0) {
            projects[idx] = projects[idx].copy(updatedAtMs = System.currentTimeMillis())
            saveProjectIndex()
        }
    }

    private fun parseCommitFile(file: File): VfsCommitSnapshot? {
        if (!file.exists()) return null
        return runCatching {
            val obj = JSONObject(file.readText())
            val changedArr = obj.optJSONArray("changedFiles") ?: JSONArray()
            val changed = List(changedArr.length()) { changedArr.optString(it) }
            val filesObj = obj.optJSONObject("files") ?: JSONObject()
            val filesMap = linkedMapOf<String, String>()
            filesObj.keys().forEach { k -> filesMap[k] = filesObj.optString(k, "") }
            VfsCommitSnapshot(
                commitId = obj.optString("commitId", file.nameWithoutExtension),
                message = obj.optString("message", ""),
                timestampMs = obj.optLong("timestampMs", 0L),
                changedFiles = changed,
                files = filesMap
            )
        }.getOrNull()
    }

    private fun parseHistoryCommitFile(file: File): ArchivedHistoryCommit? {
        if (!file.exists()) return null
        return runCatching {
            val obj = JSONObject(file.readText())
            val msgsArr = obj.optJSONArray("messages") ?: JSONArray()
            val msgs = buildList {
                for (i in 0 until msgsArr.length()) {
                    val m = msgsArr.optJSONObject(i) ?: continue
                    add(m.optString("role", "user") to m.optString("content", ""))
                }
            }
            ArchivedHistoryCommit(
                commitId = obj.optString("commitId", file.nameWithoutExtension),
                summaryBullets = obj.optString("summaryBullets", ""),
                timestampMs = obj.optLong("timestampMs", 0L),
                verbatimMessages = msgs
            )
        }.getOrNull()
    }

    private fun loadProjectIndex() {
        if (!indexFile.exists()) return
        runCatching {
            val arr = JSONArray(indexFile.readText())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                projects.add(
                    StudioProjectMeta(
                        id = obj.optString("id"),
                        name = obj.optString("name", "MyAiAndroidApp"),
                        packageName = obj.optString("packageName", "com.example.aiapp"),
                        createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                        updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
                    )
                )
            }
        }
    }

    private fun saveProjectIndex() {
        val arr = JSONArray()
        projects.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("packageName", p.packageName)
                    put("createdAtMs", p.createdAtMs)
                    put("updatedAtMs", p.updatedAtMs)
                }
            )
        }
        indexFile.writeText(arr.toString())
    }
}
