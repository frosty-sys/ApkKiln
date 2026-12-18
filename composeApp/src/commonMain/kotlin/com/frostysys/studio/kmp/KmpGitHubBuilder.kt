package com.frostysys.studio.kmp

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.put
import kotlinx.coroutines.delay
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

enum class CloudBuildStatus {
    IDLE,
    PUSHING,
    QUEUED,
    BUILDING,
    DOWNLOADING,
    SUCCEEDED,
    FAILED
}

data class CloudBuildStepProgress(
    val name: String,
    val status: String,
    val conclusion: String? = null
)

data class CloudApkBuildState(
    val status: CloudBuildStatus = CloudBuildStatus.IDLE,
    val headline: String = "Ready to build",
    val logs: List<String> = emptyList(),
    val steps: List<CloudBuildStepProgress> = emptyList(),
    val runHtmlUrl: String? = null,
    val downloadedZipName: String? = null,
    val compilerErrorSummary: String? = null
)

data class KmpGitHubConnectionState(
    val hasPat: Boolean = false,
    val verified: Boolean = false,
    val username: String = "",
    val repoName: String = "apkkiln-workspace",
    val branch: String = "main",
    val repoHtmlUrl: String = "",
    val hasPersistentKeystore: Boolean = false,
    val statusMessage: String = "Add a GitHub PAT (repo + workflow)"
)

@OptIn(ExperimentalEncodingApi::class)
class KmpGitHubActionsBuilder(private val vfs: KmpVirtualFileSystem) {
    private val json = Json { ignoreUnknownKeys = true }

    fun getConnectionState(): KmpGitHubConnectionState {
        val pat = getPat()
        val user = kmpLoadStorage(KEY_USER).orEmpty()
        val repo = kmpLoadStorage(KEY_REPO).orEmpty().ifBlank { DEFAULT_REPO }
        val branch = kmpLoadStorage(KEY_BRANCH).orEmpty().ifBlank { DEFAULT_BRANCH }
        val hasKs = kmpLoadStorage(KEY_HAS_KS) == "true"
        val verified = pat.isNotBlank() && user.isNotBlank()
        val repoUrl = if (user.isNotBlank()) "https://github.com/$user/$repo" else ""
        val status = when {
            pat.isBlank() -> "Add a GitHub PAT (repo + workflow)"
            verified -> "Connected as @$user"
            else -> "PAT saved · tap Save & Verify"
        }
        return KmpGitHubConnectionState(pat.isNotBlank(), verified, user, repo, branch, repoUrl, hasKs, status)
    }

    fun saveSettings(pat: String?, repoName: String, branch: String) {
        if (!pat.isNullOrBlank()) kmpSaveStorage(KEY_PAT, pat.trim())
        kmpSaveStorage(KEY_REPO, repoName.trim().replace(Regex("[^A-Za-z0-9._-]"), "-").ifBlank { DEFAULT_REPO })
        kmpSaveStorage(KEY_BRANCH, branch.trim().ifBlank { DEFAULT_BRANCH })
    }

    fun clearPat() {
        kmpRemoveStorage(KEY_PAT)
        kmpRemoveStorage(KEY_USER)
        kmpRemoveStorage(KEY_HAS_KS)
    }

    private fun getPat(): String = kmpLoadStorage(KEY_PAT).orEmpty()

    suspend fun verifyConnectionAndKeystore(): Result<KmpGitHubConnectionState> = runCatching {
        val pat = getPat()
        require(pat.isNotBlank()) { "GitHub PAT is required." }

        val userObj = apiJson("GET", "/user", pat)
        val username = userObj["login"]?.jsonPrimitive?.contentOrNull.orEmpty()
        require(username.isNotBlank()) { "Could not verify GitHub account." }

        val repo = kmpLoadStorage(KEY_REPO).orEmpty().ifBlank { DEFAULT_REPO }
        val branch = kmpLoadStorage(KEY_BRANCH).orEmpty().ifBlank { DEFAULT_BRANCH }
        ensureRepositoryExists(username, repo, pat)

        val ksCheck = kmpHttpRequest(
            url = "$GITHUB_API/repos/$username/$repo/actions/secrets/KEYSTORE_BASE64",
            method = "GET",
            headers = authHeaders(pat)
        )
        val hasKs = ksCheck.isSuccessful
        kmpSaveStorage(KEY_USER, username)
        kmpSaveStorage(KEY_HAS_KS, hasKs.toString())

        KmpGitHubConnectionState(
            hasPat = true,
            verified = true,
            username = username,
            repoName = repo,
            branch = branch,
            repoHtmlUrl = "https://github.com/$username/$repo",
            hasPersistentKeystore = hasKs,
            statusMessage = "Connected as @$username ($repo)"
        )
    }

    suspend fun runCloudBuild(onUpdate: (CloudApkBuildState) -> Unit) {
        val logs = mutableListOf<String>()
        var state = CloudApkBuildState(status = CloudBuildStatus.PUSHING, headline = "Connecting to GitHub...")
        fun emit(next: CloudApkBuildState) {
            state = next
            onUpdate(state)
        }
        fun log(msg: String) {
            logs.add(msg)
            emit(state.copy(logs = logs.toList()))
        }

        try {
            val pat = getPat()
            require(pat.isNotBlank()) { "Add your GitHub PAT in the Models tab first." }
            val conn = verifyConnectionAndKeystore().getOrThrow()
            val owner = conn.username
            val repo = conn.repoName
            val branch = conn.branch

            val files = vfs.readAllFilesMap().toMutableMap()
            if (!files.containsKey(".github/workflows/build.yml")) {
                files[".github/workflows/build.yml"] = KmpProjectTemplates.githubBuildWorkflow(vfs.getActiveProject().name)
            }
            log("Pushing ${files.size} workspace files to $owner/$repo ($branch)...")
            val pushStart = kmpNowMillis()
            val commitSha = pushAtomicCommit(owner, repo, branch, pat, files, "ApkKiln Studio KMP Web build")
            log("Committed ${commitSha.take(7)}. Waiting for GitHub Actions runner...")

            emit(state.copy(status = CloudBuildStatus.QUEUED, headline = "Queued on GitHub Actions..."))
            val runId = waitForWorkflowRun(owner, repo, "build.yml", pat, pushStart)
            val runUrl = "https://github.com/$owner/$repo/actions/runs/$runId"
            emit(state.copy(status = CloudBuildStatus.BUILDING, headline = "Building APK on GitHub Actions...", runHtmlUrl = runUrl))
            log("Workflow run #$runId: $runUrl")

            val conclusion = waitForRunCompletion(owner, repo, runId, pat) { steps ->
                emit(state.copy(steps = steps, headline = steps.lastOrNull { it.status == "in_progress" }?.name ?: "Building APK..."))
            }

            if (conclusion != "success") {
                val errLog = fetchFailedJobErrors(owner, repo, runId, pat)
                log("Build failed ($conclusion).")
                if (errLog.isNotBlank()) log(errLog.take(1600))
                emit(
                    state.copy(
                        status = CloudBuildStatus.FAILED,
                        headline = "Cloud build failed ($conclusion)",
                        compilerErrorSummary = errLog.ifBlank { "GitHub Actions build concluded with $conclusion." }
                    )
                )
                return
            }

            emit(state.copy(status = CloudBuildStatus.DOWNLOADING, headline = "Downloading APK artifact..."))
            val artifactsObj = apiJson("GET", "/repos/$owner/$repo/actions/runs/$runId/artifacts", pat)
            val arr = artifactsObj["artifacts"]?.jsonArray
            require(arr != null && arr.isNotEmpty()) { "No APK artifacts produced for run #$runId." }
            val downloadUrl = arr.first().jsonObject["archive_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val dlResp = kmpHttpRequest(
                url = downloadUrl,
                method = "GET",
                headers = authHeaders(pat),
                wantBinary = true
            )
            require(dlResp.isSuccessful && dlResp.bodyBytes != null) { "Artifact download failed (HTTP ${dlResp.status})." }
            val zipName = "${vfs.getActiveProject().name.replace(Regex("[^A-Za-z0-9._-]"), "_")}-apk.zip"
            kmpTriggerFileDownload(zipName, dlResp.bodyBytes, "application/zip")
            log("Downloaded $zipName (${dlResp.bodyBytes.size / 1024} KB).")
            emit(
                state.copy(
                    status = CloudBuildStatus.SUCCEEDED,
                    headline = "Signed APK bundle downloaded",
                    downloadedZipName = zipName,
                    compilerErrorSummary = null
                )
            )
        } catch (e: Exception) {
            val msg = e.message ?: "Cloud build error"
            log("Error: $msg")
            emit(state.copy(status = CloudBuildStatus.FAILED, headline = "Cloud build failed", compilerErrorSummary = msg))
        }
    }

    private suspend fun ensureRepositoryExists(owner: String, repo: String, pat: String) {
        val check = kmpHttpRequest("$GITHUB_API/repos/$owner/$repo", "GET", authHeaders(pat))
        if (check.isSuccessful) return
        val body = buildJsonObject {
            put("name", repo)
            put("private", true)
            put("auto_init", true)
            put("description", "ApkKiln Studio Android workspace")
        }
        apiJson("POST", "/user/repos", pat, body)
    }

    private suspend fun pushAtomicCommit(
        owner: String,
        repo: String,
        branch: String,
        pat: String,
        files: Map<String, String>,
        message: String
    ): String {
        val refResp = kmpHttpRequest("$GITHUB_API/repos/$owner/$repo/git/ref/heads/$branch", "GET", authHeaders(pat))
        var parentSha: String? = null
        var baseTreeSha: String? = null
        if (refResp.isSuccessful) {
            val refObj = json.parseToJsonElement(refResp.bodyText).jsonObject
            parentSha = refObj["object"]?.jsonObject?.get("sha")?.jsonPrimitive?.contentOrNull
            if (!parentSha.isNullOrBlank()) {
                val commitObj = apiJson("GET", "/repos/$owner/$repo/git/commits/$parentSha", pat)
                baseTreeSha = commitObj["tree"]?.jsonObject?.get("sha")?.jsonPrimitive?.contentOrNull
            }
        }

        val treeItems = mutableListOf<JsonObject>()
        for ((path, content) in files) {
            val clean = path.trimStart('/')
            if (clean.isBlank()) continue
            val blob = apiJson(
                "POST",
                "/repos/$owner/$repo/git/blobs",
                pat,
                buildJsonObject {
                    put("content", Base64.encode(content.encodeToByteArray()))
                    put("encoding", "base64")
                }
            )
            treeItems.add(
                buildJsonObject {
                    put("path", clean)
                    put("mode", if (clean == "gradlew") "100755" else "100644")
                    put("type", "blob")
                    put("sha", blob["sha"]?.jsonPrimitive?.contentOrNull.orEmpty())
                }
            )
        }

        val treeBody = buildJsonObject {
            put("tree", JsonArray(treeItems))
            if (!baseTreeSha.isNullOrBlank()) put("base_tree", baseTreeSha)
        }
        val newTree = apiJson("POST", "/repos/$owner/$repo/git/trees", pat, treeBody)
        val commitBody = buildJsonObject {
            put("message", message)
            put("tree", newTree["sha"]?.jsonPrimitive?.contentOrNull.orEmpty())
            if (!parentSha.isNullOrBlank()) put("parents", buildJsonArray { add(kotlinx.serialization.json.JsonPrimitive(parentSha)) })
        }
        val newCommit = apiJson("POST", "/repos/$owner/$repo/git/commits", pat, commitBody)
        val newSha = newCommit["sha"]?.jsonPrimitive?.contentOrNull.orEmpty()

        if (parentSha != null) {
            apiJson("PATCH", "/repos/$owner/$repo/git/refs/heads/$branch", pat, buildJsonObject {
                put("sha", newSha)
                put("force", true)
            })
        } else {
            apiJson("POST", "/repos/$owner/$repo/git/refs", pat, buildJsonObject {
                put("ref", "refs/heads/$branch")
                put("sha", newSha)
            })
        }
        return newSha
    }

    private suspend fun waitForWorkflowRun(
        owner: String,
        repo: String,
        workflowFile: String,
        pat: String,
        sinceMs: Long
    ): Long {
        repeat(24) {
            delay(3_000)
            val resp = kmpHttpRequest("$GITHUB_API/repos/$owner/$repo/actions/workflows/$workflowFile/runs?per_page=5", "GET", authHeaders(pat))
            if (resp.isSuccessful) {
                val runs = json.parseToJsonElement(resp.bodyText).jsonObject["workflow_runs"]?.jsonArray
                val first = runs?.firstOrNull()?.jsonObject
                val id = first?.get("id")?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: -1L
                val status = first?.get("status")?.jsonPrimitive?.contentOrNull.orEmpty()
                if (id > 0L && (status == "queued" || status == "in_progress" || kmpNowMillis() - sinceMs > 8_000)) {
                    return id
                }
            }
        }
        error("Timed out waiting for GitHub Actions workflow $workflowFile.")
    }

    private suspend fun waitForRunCompletion(
        owner: String,
        repo: String,
        runId: Long,
        pat: String,
        onSteps: (List<CloudBuildStepProgress>) -> Unit
    ): String {
        repeat(90) {
            val run = apiJson("GET", "/repos/$owner/$repo/actions/runs/$runId", pat)
            val jobsResp = kmpHttpRequest("$GITHUB_API/repos/$owner/$repo/actions/runs/$runId/jobs", "GET", authHeaders(pat))
            if (jobsResp.isSuccessful) {
                val jobs = json.parseToJsonElement(jobsResp.bodyText).jsonObject["jobs"]?.jsonArray
                val stepsArr = jobs?.firstOrNull()?.jsonObject?.get("steps")?.jsonArray
                if (stepsArr != null) {
                    onSteps(stepsArr.mapIndexed { idx, el ->
                        val obj = el.jsonObject
                        CloudBuildStepProgress(
                            name = obj["name"]?.jsonPrimitive?.contentOrNull ?: "Step ${idx + 1}",
                            status = obj["status"]?.jsonPrimitive?.contentOrNull ?: "queued",
                            conclusion = obj["conclusion"]?.jsonPrimitive?.contentOrNull
                        )
                    })
                }
            }
            if (run["status"]?.jsonPrimitive?.contentOrNull == "completed") {
                return run["conclusion"]?.jsonPrimitive?.contentOrNull ?: "failure"
            }
            delay(5_000)
        }
        return "timed_out"
    }

    private suspend fun fetchFailedJobErrors(owner: String, repo: String, runId: Long, pat: String): String {
        val jobsResp = kmpHttpRequest("$GITHUB_API/repos/$owner/$repo/actions/runs/$runId/jobs", "GET", authHeaders(pat))
        if (!jobsResp.isSuccessful) return ""
        val jobs = json.parseToJsonElement(jobsResp.bodyText).jsonObject["jobs"]?.jsonArray ?: return ""
        for (el in jobs) {
            val id = el.jsonObject["id"]?.jsonPrimitive?.contentOrNull ?: continue
            val logResp = kmpHttpRequest("$GITHUB_API/repos/$owner/$repo/actions/jobs/$id/logs", "GET", authHeaders(pat))
            if (logResp.isSuccessful && logResp.bodyText.isNotBlank()) {
                val lines = logResp.bodyText.lines().filter {
                    it.contains("e: ") || it.contains("error:", ignoreCase = true) || it.contains("FAILURE:", ignoreCase = true)
                }
                return (if (lines.isNotEmpty()) lines else logResp.bodyText.lines()).takeLast(30).joinToString("\n")
            }
        }
        return ""
    }

    private suspend fun apiJson(method: String, path: String, pat: String, body: JsonObject? = null): JsonObject {
        val url = if (path.startsWith("http")) path else "$GITHUB_API$path"
        val resp = kmpHttpRequest(
            url = url,
            method = method,
            headers = authHeaders(pat) + mapOf("Content-Type" to "application/json"),
            body = body?.toString()
        )
        if (!resp.isSuccessful) {
            val msg = runCatching { json.parseToJsonElement(resp.bodyText).jsonObject["message"]?.jsonPrimitive?.contentOrNull }.getOrNull()
            error("GitHub API $method $path failed (HTTP ${resp.status}): ${msg ?: resp.bodyText.take(180)}")
        }
        return if (resp.bodyText.isBlank()) JsonObject(emptyMap()) else json.parseToJsonElement(resp.bodyText).jsonObject
    }

    private fun authHeaders(pat: String): Map<String, String> = mapOf(
        "Authorization" to "Bearer $pat",
        "Accept" to "application/vnd.github+json",
        "X-GitHub-Api-Version" to "2022-11-28"
    )

    companion object {
        const val PAT_CREATION_DEEP_LINK =
            "https://github.com/settings/tokens/new?scopes=repo,workflow&description=ApkKiln%20Studio%20Web%20Builder"
        private const val GITHUB_API = "https://api.github.com"
        private const val KEY_PAT = "apkkiln_kmp_gh_pat"
        private const val KEY_USER = "apkkiln_kmp_gh_user"
        private const val KEY_REPO = "apkkiln_kmp_gh_repo"
        private const val KEY_BRANCH = "apkkiln_kmp_gh_branch"
        private const val KEY_HAS_KS = "apkkiln_kmp_gh_ks"
        private const val DEFAULT_REPO = "apkkiln-workspace"
        private const val DEFAULT_BRANCH = "main"
    }
}
