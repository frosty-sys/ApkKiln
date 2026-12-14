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
    val sizeBytes: Int,
    val isModified: Boolean,
    val extension: String
)

data class VfsCommitSnapshot(
    val commitId: String,
    val message: String,
    val timestampMs: Long,
    val changedFiles: List<String>,
    val files: Map<String, String>
)

/**
 * Local-first Virtual File System persisted under `filesDir/studio_projects/<projectId>/`.
 * Supports pre-seeded Android starter templates, 500-line windowed reads, `[MODIFIED]` tracking,
 * commit snapshots (`/commits/commit-N`), verbatim history recall, and 1-tap Undo Turn restores.
 */
class VirtualFileSystem(context: Context) {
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
                    sizeBytes = text.toByteArray(Charsets.UTF_8).size,
                    isModified = rel in modifiedPaths,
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
    fun buildFileTreeSummary(): String {
        val entries = listFiles()
        val project = getActiveProject()
        return buildString {
            appendLine("PROJECT: ${project.name} (${project.packageName})")
            appendLine("FILES (${entries.size}):")
            entries.forEach { e ->
                val modTag = if (e.isModified) " [MODIFIED]" else ""
                appendLine("- ${e.path} (${e.lineCount} lines)$modTag")
            }
            val commits = listCommits()
            if (commits.isNotEmpty()) {
                appendLine("COMMITS: ${commits.takeLast(5).joinToString(", ") { it.commitId }}")
            }
        }.trimEnd()
    }

    @Synchronized
    fun readFile(relPath: String): String? {
        val target = resolveSafeFile(relPath) ?: return null
        if (!target.exists() || !target.isFile) return null
        return runCatching { target.readText() }.getOrNull()
    }

    /**
     * Windowed read capped at 500 lines per call to keep prompt budgets lean.
     */
    @Synchronized
    fun readFileWindow(relPath: String, startLine: Int = 1, endLine: Int = 500): String {
        val content = readFile(relPath) ?: return "ERROR: File not found: $relPath"
        val lines = content.replace("\r\n", "\n").split("\n")
        val total = lines.size
        val safeStart = startLine.coerceIn(1, total.coerceAtLeast(1))
        val safeEnd = endLine.coerceIn(safeStart, (safeStart + 499).coerceAtMost(total))
        return buildString {
            appendLine("FILE: $relPath (lines $safeStart-$safeEnd of $total)")
            for (i in safeStart..safeEnd) {
                appendLine("$i: ${lines[i - 1]}")
            }
            if (safeEnd < total) {
                appendLine("... (${total - safeEnd} more lines; call <file_read path=\"$relPath\" start=\"${safeEnd + 1}\" end=\"${(safeEnd + 500).coerceAtMost(total)}\" />)")
            }
        }.trimEnd()
    }

    @Synchronized
    fun writeFile(relPath: String, content: String, markModified: Boolean = true): Boolean {
        val clean = sanitizeRelativePath(relPath) ?: return false
        val previous = readFile(clean)
        writeRawFile(projectWorkDir(activeProjectId), clean, content)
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
        val clean = sanitizeRelativePath(relPath)
            ?: return SurgicalPatchEngine.PatchOutcome(false, SurgicalPatchEngine.MatchMode.NOT_FOUND, "", "", "Invalid path: $relPath")
        val current = readFile(clean)
            ?: return SurgicalPatchEngine.PatchOutcome(false, SurgicalPatchEngine.MatchMode.NOT_FOUND, "", "", "File not found: $clean")
        val outcome = SurgicalPatchEngine.applyPatch(current, search, replace)
        if (outcome.success) {
            writeRawFile(projectWorkDir(activeProjectId), clean, outcome.updatedContent)
            modifiedPaths.add(clean)
            lastDiffsByPath[clean] = outcome.diffPreview
            touchActiveProject()
        }
        return outcome
    }

    @Synchronized
    fun moveFile(fromRelPath: String, toRelPath: String): Boolean {
        val fromClean = sanitizeRelativePath(fromRelPath) ?: return false
        val toClean = sanitizeRelativePath(toRelPath) ?: return false
        val content = readFile(fromClean) ?: return false
        val fromFile = resolveSafeFile(fromClean) ?: return false
        writeRawFile(projectWorkDir(activeProjectId), toClean, content)
        fromFile.delete()
        modifiedPaths.remove(fromClean)
        modifiedPaths.add(toClean)
        touchActiveProject()
        return true
    }

    @Synchronized
    fun deleteFile(relPath: String): Boolean {
        val clean = sanitizeRelativePath(relPath) ?: return false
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

    @Synchronized
    fun readCommitVerbatim(commitId: String): String {
        val cleanId = commitId.trim().replace(Regex("[^A-Za-z0-9_-]"), "")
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

    // ── Internal Helpers ──────────────────────────────────────────────────────

    private fun projectWorkDir(projectId: String): File = File(File(rootDir, projectId), "workspace")

    private fun projectCommitsDir(projectId: String): File = File(File(rootDir, projectId), "commits")

    private fun resolveSafeFile(relPath: String): File? {
        val clean = sanitizeRelativePath(relPath) ?: return null
        val base = projectWorkDir(activeProjectId).canonicalFile
        val target = File(base, clean).canonicalFile
        if (!target.path.startsWith(base.path)) return null
        return target
    }

    private fun sanitizeRelativePath(raw: String): String? {
        val norm = raw.trim().replace('\\', '/').trimStart('/')
        if (norm.isEmpty() || norm.contains("..")) return null
        return norm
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
        val out = File(baseDir, relPath)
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
