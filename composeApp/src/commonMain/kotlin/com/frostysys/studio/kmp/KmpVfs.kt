package com.frostysys.studio.kmp

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class KmpVfsPersistedState(
    val projects: List<StudioProjectMeta>,
    val activeProjectId: String,
    val projectFiles: Map<String, Map<String, String>>,
    val projectCommits: Map<String, List<VfsCommitSnapshot>>,
    val historyCommits: Map<String, List<ArchivedHistoryCommit>>
)

class KmpVirtualFileSystem {
    private val json = Json { ignoreUnknownKeys = true }
    private val projects = mutableListOf<StudioProjectMeta>()
    private var activeProjectId: String = DEFAULT_PROJECT_ID
    private val projectFiles = mutableMapOf<String, LinkedHashMap<String, String>>()
    private val projectCommits = mutableMapOf<String, MutableList<VfsCommitSnapshot>>()
    private val historyCommits = mutableMapOf<String, MutableList<ArchivedHistoryCommit>>()
    private val modifiedPaths = mutableSetOf<String>()
    private val lastDiffByPath = mutableMapOf<String, String>()

    init {
        loadFromStorage()
    }

    private fun loadFromStorage() {
        val raw = kmpLoadStorage(STORAGE_KEY)
        if (!raw.isNullOrBlank()) {
            val loaded = runCatching { json.decodeFromString<KmpVfsPersistedState>(raw) }.getOrNull()
            if (loaded != null && loaded.projects.isNotEmpty()) {
                projects.clear()
                projects.addAll(loaded.projects)
                activeProjectId = loaded.activeProjectId
                projectFiles.clear()
                loaded.projectFiles.forEach { (pid, map) ->
                    projectFiles[pid] = LinkedHashMap(map)
                }
                projectCommits.clear()
                loaded.projectCommits.forEach { (pid, list) ->
                    projectCommits[pid] = list.toMutableList()
                }
                historyCommits.clear()
                loaded.historyCommits.forEach { (pid, list) ->
                    historyCommits[pid] = list.toMutableList()
                }
                return
            }
        }

        val now = kmpNowMillis()
        val meta = StudioProjectMeta(
            id = DEFAULT_PROJECT_ID,
            name = "MyAiAndroidApp",
            packageName = "com.example.aiapp",
            createdAtMs = now,
            updatedAtMs = now
        )
        projects.add(meta)
        activeProjectId = meta.id
        val starter = KmpProjectTemplates.createAndroidStarterFiles(meta.name, meta.packageName)
        projectFiles[meta.id] = LinkedHashMap(starter)
        projectCommits[meta.id] = mutableListOf(
            VfsCommitSnapshot(
                commitId = "commit-1",
                message = "Initial Android Compose starter template",
                timestampMs = now,
                changedPaths = starter.keys.toList(),
                files = starter
            )
        )
        historyCommits[meta.id] = mutableListOf()
        persist()
    }

    private fun persist() {
        val payload = KmpVfsPersistedState(
            projects = projects.toList(),
            activeProjectId = activeProjectId,
            projectFiles = projectFiles.mapValues { it.value.toMap() },
            projectCommits = projectCommits.mapValues { it.value.toList() },
            historyCommits = historyCommits.mapValues { it.value.toList() }
        )
        runCatching { kmpSaveStorage(STORAGE_KEY, json.encodeToString(payload)) }
    }

    fun listProjects(): List<StudioProjectMeta> = projects.toList()

    fun getActiveProject(): StudioProjectMeta =
        projects.firstOrNull { it.id == activeProjectId } ?: projects.first()

    fun setActiveProject(projectId: String): StudioProjectMeta? {
        val found = projects.firstOrNull { it.id == projectId } ?: return null
        activeProjectId = found.id
        modifiedPaths.clear()
        lastDiffByPath.clear()
        persist()
        return found
    }

    fun createProject(appName: String, packageName: String): StudioProjectMeta {
        val cleanName = appName.trim().ifBlank { "MyAndroidApp" }
        val cleanPkg = packageName.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").ifBlank { "com.example.app" }
        val now = kmpNowMillis()
        val id = "proj_$now"
        val meta = StudioProjectMeta(id, cleanName, cleanPkg, now, now)
        val starter = KmpProjectTemplates.createAndroidStarterFiles(cleanName, cleanPkg)
        projects.add(meta)
        activeProjectId = id
        projectFiles[id] = LinkedHashMap(starter)
        projectCommits[id] = mutableListOf(
            VfsCommitSnapshot("commit-1", "Initial template", now, starter.keys.toList(), starter)
        )
        historyCommits[id] = mutableListOf()
        modifiedPaths.clear()
        lastDiffByPath.clear()
        persist()
        return meta
    }

    fun deleteProject(projectId: String): Boolean {
        if (projects.size <= 1) return false
        val removed = projects.removeAll { it.id == projectId }
        if (!removed) return false
        projectFiles.remove(projectId)
        projectCommits.remove(projectId)
        historyCommits.remove(projectId)
        if (activeProjectId == projectId) {
            activeProjectId = projects.first().id
        }
        persist()
        return true
    }

    fun normalizePath(rawPath: String): String? {
        val trimmed = rawPath.trim().replace('\\', '/').trimStart('/')
        if (trimmed.isEmpty() || trimmed.contains('\u0000')) return null
        val parts = trimmed.split('/')
        val resolved = mutableListOf<String>()
        for (p in parts) {
            if (p.isEmpty() || p == ".") continue
            if (p == "..") {
                if (resolved.isEmpty()) return null
                resolved.removeAt(resolved.lastIndex)
            } else {
                resolved.add(p)
            }
        }
        return if (resolved.isEmpty()) null else resolved.joinToString("/")
    }

    private fun activeMap(): LinkedHashMap<String, String> =
        projectFiles.getOrPut(activeProjectId) { LinkedHashMap() }

    fun listFiles(): List<VfsFileEntry> {
        return activeMap().entries
            .sortedBy { it.key }
            .map { (path, content) ->
                VfsFileEntry(
                    path = path,
                    lineCount = if (content.isEmpty()) 0 else content.count { it == '\n' } + 1,
                    byteSize = content.encodeToByteArray().size,
                    isModified = modifiedPaths.contains(path)
                )
            }
    }

    fun readAllFilesMap(): Map<String, String> = activeMap().toMap()

    fun readFile(rawPath: String): String? {
        val rel = normalizePath(rawPath) ?: return null
        return activeMap()[rel]
    }

    fun readFileLines(rawPath: String, startLine: Int = 1, endLine: Int = 500): String? {
        val text = readFile(rawPath) ?: return null
        val lines = text.replace("\r\n", "\n").split("\n")
        val safeStart = startLine.coerceIn(1, maxOf(1, lines.size))
        val clampedEnd = endLine.coerceIn(safeStart, minOf(lines.size, safeStart + MAX_READ_LINES - 1))
        val body = (safeStart..clampedEnd).joinToString("\n") { ln ->
            "${ln.toString().padStart(4)}: ${lines[ln - 1]}"
        }
        val notice = if (clampedEnd < lines.size) "\n... [${lines.size - clampedEnd} more lines; read next range]" else ""
        return "File: ${normalizePath(rawPath)} (lines $safeStart..$clampedEnd of ${lines.size})\n$body$notice"
    }

    fun writeFile(rawPath: String, content: String): Boolean {
        val rel = normalizePath(rawPath) ?: return false
        val previous = activeMap()[rel]
        activeMap()[rel] = content
        modifiedPaths.add(rel)
        if (previous != null && previous != content) {
            lastDiffByPath[rel] = "--- $rel (before)\n+++ $rel (after)\nLines: ${previous.lines().size} -> ${content.lines().size}"
        }
        touchActiveProject()
        persist()
        return true
    }

    fun patchFile(rawPath: String, search: String, replace: String): SurgicalPatchResult {
        val rel = normalizePath(rawPath)
            ?: return SurgicalPatchResult(false, "", "invalid_path", "Invalid path: $rawPath")
        val current = activeMap()[rel]
            ?: return SurgicalPatchResult(false, "", "not_found", "File not found: $rel")
        val res = KmpSurgicalPatchEngine.applyPatch(current, search, replace)
        if (res.success) {
            activeMap()[rel] = res.updatedContent
            modifiedPaths.add(rel)
            lastDiffByPath[rel] = "--- $rel\n- ${search.lines().size} lines\n+ ${replace.lines().size} lines"
            touchActiveProject()
            persist()
        }
        return res
    }

    fun revertPatch(rawPath: String, appliedReplacement: String, matchedOriginal: String): SurgicalPatchResult {
        val rel = normalizePath(rawPath)
            ?: return SurgicalPatchResult(false, "", "invalid_path", "Invalid path")
        val current = activeMap()[rel]
            ?: return SurgicalPatchResult(false, "", "not_found", "File not found")
        val res = KmpSurgicalPatchEngine.revertAppliedPatch(current, appliedReplacement, matchedOriginal)
        if (res.success) {
            activeMap()[rel] = res.updatedContent
            modifiedPaths.add(rel)
            touchActiveProject()
            persist()
        }
        return res
    }

    fun moveFile(fromRaw: String, toRaw: String): Boolean {
        val from = normalizePath(fromRaw) ?: return false
        val to = normalizePath(toRaw) ?: return false
        val content = activeMap().remove(from) ?: return false
        activeMap()[to] = content
        modifiedPaths.add(to)
        touchActiveProject()
        persist()
        return true
    }

    fun copyFile(fromRaw: String, toRaw: String): Boolean {
        val from = normalizePath(fromRaw) ?: return false
        val to = normalizePath(toRaw) ?: return false
        val content = activeMap()[from] ?: return false
        activeMap()[to] = content
        modifiedPaths.add(to)
        touchActiveProject()
        persist()
        return true
    }

    fun deleteFile(rawPath: String): Boolean {
        val rel = normalizePath(rawPath) ?: return false
        val removed = activeMap().remove(rel) != null
        if (removed) {
            modifiedPaths.remove(rel)
            lastDiffByPath.remove(rel)
            touchActiveProject()
            persist()
        }
        return removed
    }

    fun getLastDiff(path: String): String? = lastDiffByPath[path]

    fun createCommitSnapshot(message: String, changedPaths: List<String> = emptyList()): VfsCommitSnapshot {
        val list = projectCommits.getOrPut(activeProjectId) { mutableListOf() }
        val snap = VfsCommitSnapshot(
            commitId = "commit-${list.size + 1}",
            message = message,
            timestampMs = kmpNowMillis(),
            changedPaths = changedPaths,
            files = activeMap().toMap()
        )
        list.add(snap)
        if (list.size > 40) list.removeAt(0)
        persist()
        return snap
    }

    fun listCommits(): List<VfsCommitSnapshot> =
        projectCommits[activeProjectId]?.toList().orEmpty()

    fun restoreCommit(commitId: String): Boolean {
        val snap = projectCommits[activeProjectId]?.firstOrNull { it.commitId == commitId } ?: return false
        activeMap().clear()
        activeMap().putAll(snap.files)
        modifiedPaths.clear()
        touchActiveProject()
        persist()
        return true
    }

    fun undoLastTurn(): String? {
        val list = projectCommits[activeProjectId] ?: return null
        if (list.size < 2) return null
        list.removeAt(list.lastIndex)
        val prev = list.last()
        activeMap().clear()
        activeMap().putAll(prev.files)
        modifiedPaths.clear()
        touchActiveProject()
        persist()
        return prev.commitId
    }

    fun archiveHistoryCommit(summary: String, transcript: String): ArchivedHistoryCommit {
        val list = historyCommits.getOrPut(activeProjectId) { mutableListOf() }
        val commit = ArchivedHistoryCommit(
            commitId = "commit-${list.size + 1}",
            timestampMs = kmpNowMillis(),
            summary = summary,
            transcript = transcript
        )
        list.add(commit)
        if (list.size > 40) list.removeAt(0)
        persist()
        return commit
    }

    fun listHistoryCommits(): List<ArchivedHistoryCommit> =
        historyCommits[activeProjectId]?.toList().orEmpty()

    fun readCommitVerbatim(commitId: String): String {
        val commits = listHistoryCommits()
        if (commitId.equals("list", ignoreCase = true) || commitId.isBlank()) {
            if (commits.isEmpty()) return "No archived chat commits yet."
            return commits.joinToString("\n") { "${it.commitId}: ${it.summary}" }
        }
        val target = commits.firstOrNull { it.commitId == commitId }
            ?: return "Archived commit $commitId not found."
        return "=== ${target.commitId} (${target.summary}) ===\n${target.transcript}"
    }

    fun buildFileTreeSummary(openFilePath: String? = null): String {
        return listFiles().joinToString("\n") { f ->
            val tags = mutableListOf<String>()
            if (f.path == openFilePath) tags.add("OPEN")
            if (f.lineCount == 0) tags.add("EMPTY")
            if (f.lineCount > MAX_READ_LINES) tags.add("LARGE >500L — use line range")
            if (f.isModified) tags.add("MODIFIED")
            val badge = if (tags.isNotEmpty()) " [${tags.joinToString(" | ")}]" else ""
            "- ${f.path} (${f.lineCount}L)$badge"
        }
    }

    fun buildCompactSymbolSummary(): String {
        val lines = mutableListOf<String>()
        for ((path, content) in activeMap().entries.sortedBy { it.key }) {
            if (!path.endsWith(".kt")) continue
            val decls = Regex("""\b(class|object|interface|enum\s+class|fun)\s+([A-Za-z_][A-Za-z0-9_]*)""")
                .findAll(content)
                .map { "${it.groupValues[1]} ${it.groupValues[2]}" }
                .distinct()
                .take(8)
                .toList()
            if (decls.isNotEmpty()) {
                lines.add("$path: ${decls.joinToString(", ")}")
            }
        }
        return lines.joinToString("\n")
    }

    private fun touchActiveProject() {
        val idx = projects.indexOfFirst { it.id == activeProjectId }
        if (idx >= 0) {
            projects[idx] = projects[idx].copy(updatedAtMs = kmpNowMillis())
        }
    }

    companion object {
        const val MAX_READ_LINES = 500
        private const val DEFAULT_PROJECT_ID = "default_android_studio_project"
        private const val STORAGE_KEY = "apkkiln_kmp_vfs_v1"
    }
}
