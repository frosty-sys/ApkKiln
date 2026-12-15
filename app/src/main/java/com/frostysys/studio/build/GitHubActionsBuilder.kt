package com.frostysys.studio.build

import android.content.Context
import com.frostysys.studio.security.SecurePrefsStore
import com.frostysys.studio.vfs.VirtualFileSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

enum class BuildMode {
    GITHUB_CLOUD,
    ON_DEVICE_LOCAL
}

enum class BuildStatus {
    IDLE,
    PUSHING,
    QUEUED,
    BUILDING,
    DOWNLOADING,
    SUCCEEDED,
    FAILED
}

data class BuildStepProgress(
    val name: String,
    val status: String,
    val conclusion: String? = null
)

data class ApkBuildState(
    val mode: BuildMode = BuildMode.GITHUB_CLOUD,
    val status: BuildStatus = BuildStatus.IDLE,
    val headline: String = "Ready to build",
    val repoHtmlUrl: String? = null,
    val runHtmlUrl: String? = null,
    val steps: List<BuildStepProgress> = emptyList(),
    val logs: List<String> = emptyList(),
    val outputApkPath: String? = null,
    val compilerErrorSummary: String? = null
)

data class GitHubConnectionState(
    val hasPat: Boolean = false,
    val verified: Boolean = false,
    val username: String = "",
    val repoName: String = "apkkiln-studio-build",
    val branch: String = "main",
    val repoHtmlUrl: String = "",
    val hasPersistentKeystore: Boolean = false,
    val statusMessage: String = "Not connected"
)

data class LocalToolchainStatus(
    val sdkDir: String,
    val hasAapt2: Boolean,
    val hasKotlinc: Boolean,
    val hasD8: Boolean,
    val hasZipalign: Boolean,
    val hasApksigner: Boolean,
    val hasAndroidJar: Boolean,
    val hasLocalKeystore: Boolean,
    val keystoreFingerprint: String
)

/**
 * Engine A: GitHub Actions Cloud Builder (`GitHubApiClient` + atomic Git Trees API commit + workflow polling + APK artifact download).
 * Uses ONLY the user's Personal Access Token (stored in Android Keystore via SecurePrefsStore).
 */
class GitHubActionsBuilder(
    context: Context,
    private val vfs: VirtualFileSystem
) {
    companion object {
        const val PAT_CREATION_DEEP_LINK =
            "https://github.com/settings/tokens/new?scopes=repo,workflow&description=ApkKilnStudio"

        private const val SECRET_GITHUB_PAT = "github_pat_secret"
        private const val PREF_GH_USER = "gh_cached_user"
        private const val PREF_GH_REPO = "gh_target_repo"
        private const val PREF_GH_BRANCH = "gh_target_branch"
        private const val PREF_GH_PERSISTENT_KS = "gh_has_persistent_keystore"
        private const val API_BASE = "https://api.github.com"
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    private val appContext = context.applicationContext
    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    fun getConnectionState(): GitHubConnectionState {
        val prefs = SecurePrefsStore.plainPrefs(appContext)
        val hasPat = SecurePrefsStore.hasSecret(appContext, SECRET_GITHUB_PAT)
        val user = prefs.getString(PREF_GH_USER, "").orEmpty()
        val repo = prefs.getString(PREF_GH_REPO, "apkkiln-studio-build").orEmpty().ifBlank { "apkkiln-studio-build" }
        val branch = prefs.getString(PREF_GH_BRANCH, "main").orEmpty().ifBlank { "main" }
        val hasKs = prefs.getBoolean(PREF_GH_PERSISTENT_KS, false)
        val repoUrl = if (user.isNotBlank()) "https://github.com/$user/$repo" else ""
        val status = when {
            !hasPat -> "Add a GitHub PAT (repo + workflow)"
            user.isBlank() -> "PAT saved · tap Save & Verify"
            hasKs -> "$user/$repo · Persistent Signing Active"
            else -> "$user/$repo · Temporary Test Key"
        }
        return GitHubConnectionState(
            hasPat = hasPat,
            verified = hasPat && user.isNotBlank(),
            username = user,
            repoName = repo,
            branch = branch,
            repoHtmlUrl = repoUrl,
            hasPersistentKeystore = hasKs,
            statusMessage = status
        )
    }

    fun saveSettings(pat: String?, repoName: String, branch: String) {
        if (!pat.isNullOrBlank()) {
            SecurePrefsStore.putSecret(appContext, SECRET_GITHUB_PAT, pat.trim())
        }
        val cleanRepo = repoName.trim().replace(Regex("[^A-Za-z0-9._-]"), "").ifBlank { "apkkiln-studio-build" }
        val cleanBranch = branch.trim().replace(Regex("[^A-Za-z0-9._/-]"), "").ifBlank { "main" }
        SecurePrefsStore.plainPrefs(appContext).edit()
            .putString(PREF_GH_REPO, cleanRepo)
            .putString(PREF_GH_BRANCH, cleanBranch)
            .apply()
    }

    fun clearPat() {
        SecurePrefsStore.removeSecret(appContext, SECRET_GITHUB_PAT)
        SecurePrefsStore.plainPrefs(appContext).edit()
            .remove(PREF_GH_USER)
            .putBoolean(PREF_GH_PERSISTENT_KS, false)
            .apply()
    }

    suspend fun verifyConnectionAndKeystore(): Result<GitHubConnectionState> = withContext(Dispatchers.IO) {
        runCatching {
            val pat = SecurePrefsStore.getSecret(appContext, SECRET_GITHUB_PAT)
            if (pat.isBlank()) throw IllegalStateException("Enter a GitHub PAT first.")

            val userJson = apiGetJson("$API_BASE/user", pat)
            val login = userJson.optString("login", "").trim()
            if (login.isBlank()) throw IllegalStateException("Unable to verify GitHub user.")

            val prefs = SecurePrefsStore.plainPrefs(appContext)
            val repo = prefs.getString(PREF_GH_REPO, "apkkiln-studio-build").orEmpty().ifBlank { "apkkiln-studio-build" }

            // Check KEYSTORE_BASE64 secret (200 = Persistent Signing Active, 404 = Temporary Test Key)
            val hasPersistent = checkSecretExists(login, repo, "KEYSTORE_BASE64", pat)
            prefs.edit()
                .putString(PREF_GH_USER, login)
                .putBoolean(PREF_GH_PERSISTENT_KS, hasPersistent)
                .apply()

            getConnectionState()
        }
    }

    /**
     * 1-Tap Persistent Signing Upgrade:
     * Fetches repo LibSodium public key, seals USER_PAT client-side, uploads USER_PAT secret,
     * and dispatches `generate-keystore.yml` (which creates a 10,000-day PKCS12 keystore & deletes USER_PAT).
     */
    suspend fun setupPersistentKeystore(onLog: (String) -> Unit): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val pat = SecurePrefsStore.getSecret(appContext, SECRET_GITHUB_PAT)
            if (pat.isBlank()) throw IllegalStateException("Connect GitHub PAT first.")

            val conn = verifyConnectionAndKeystore().getOrThrow()
            val owner = conn.username
            val repo = conn.repoName
            val branch = conn.branch

            onLog("Ensuring repository $owner/$repo exists...")
            ensureRepositoryExists(owner, repo, pat)

            // Ensure workflows are committed so generate-keystore.yml exists
            onLog("Syncing workflow files to $owner/$repo ($branch)...")
            commitVfsAtomically(owner, repo, branch, pat, "Sync ApkKiln workflows")

            onLog("Fetching repository LibSodium public key...")
            val pkJson = apiGetJson("$API_BASE/repos/$owner/$repo/actions/secrets/public-key", pat)
            val keyId = pkJson.getString("key_id")
            val publicKeyB64 = pkJson.getString("key")

            onLog("Encrypting temporary USER_PAT client-side with LibSodium sealed box...")
            val encryptedValue = SodiumSealedBox.sealToBase64(pat, publicKeyB64)

            val putPayload = JSONObject()
                .put("encrypted_value", encryptedValue)
                .put("key_id", keyId)
            apiRequest(
                method = "PUT",
                url = "$API_BASE/repos/$owner/$repo/actions/secrets/USER_PAT",
                pat = pat,
                bodyJson = putPayload.toString()
            )

            onLog("Dispatching generate-keystore.yml workflow...")
            apiRequest(
                method = "POST",
                url = "$API_BASE/repos/$owner/$repo/actions/workflows/generate-keystore.yml/dispatches",
                pat = pat,
                bodyJson = JSONObject().put("ref", branch).toString()
            )

            onLog("Waiting for GitHub Actions to store KEYSTORE_BASE64...")
            repeat(18) {
                delay(5_000L)
                if (checkSecretExists(owner, repo, "KEYSTORE_BASE64", pat)) {
                    SecurePrefsStore.plainPrefs(appContext).edit()
                        .putBoolean(PREF_GH_PERSISTENT_KS, true)
                        .apply()
                    onLog("Persistent Signing Active! Temporary USER_PAT cleaned up.")
                    return@runCatching "Persistent signing keystore is now active."
                }
            }
            "Keystore workflow dispatched — refresh status in a moment."
        }
    }

    /**
     * Full Cloud Build flow:
     * 1. Atomic Git Trees commit of all VFS files
     * 2. Poll Actions workflow run & job steps
     * 3. Download signed APK artifact zip, extract to cacheDir, or capture compiler error summary
     */
    suspend fun runCloudBuild(onStateUpdate: (ApkBuildState) -> Unit) = withContext(Dispatchers.IO) {
        val logs = mutableListOf<String>()
        var state = ApkBuildState(
            mode = BuildMode.GITHUB_CLOUD,
            status = BuildStatus.PUSHING,
            headline = "Connecting to GitHub..."
        )
        fun emit(next: ApkBuildState) {
            state = next
            onStateUpdate(next)
        }
        fun log(line: String) {
            logs.add(line)
            emit(state.copy(logs = logs.toList()))
        }

        try {
            val pat = SecurePrefsStore.getSecret(appContext, SECRET_GITHUB_PAT)
            if (pat.isBlank()) {
                throw IllegalStateException("GitHub PAT not configured. Add it in Models & Keys.")
            }

            val conn = verifyConnectionAndKeystore().getOrThrow()
            val owner = conn.username
            val repo = conn.repoName
            val branch = conn.branch
            val repoUrl = "https://github.com/$owner/$repo"
            emit(state.copy(repoHtmlUrl = repoUrl))

            log("Repository: $owner/$repo ($branch)")
            log(if (conn.hasPersistentKeystore) "Signing: Persistent Keystore" else "Signing: Temporary Test Key")
            ensureRepositoryExists(owner, repo, pat)

            emit(state.copy(status = BuildStatus.PUSHING, headline = "Pushing VFS via Git Trees API..."))
            val commitSha = commitVfsAtomically(
                owner = owner,
                repo = repo,
                branch = branch,
                pat = pat,
                message = "ApkKiln build: ${vfs.getActiveProject().name}"
            )
            log("Committed atomic tree -> ${commitSha.take(8)}")

            emit(state.copy(status = BuildStatus.QUEUED, headline = "Waiting for GitHub Actions runner..."))
            val runId = waitForWorkflowRun(owner, repo, commitSha, pat, ::log)
            val runUrl = "$repoUrl/actions/runs/$runId"
            emit(state.copy(status = BuildStatus.BUILDING, headline = "Compiling APK on GitHub Actions...", runHtmlUrl = runUrl))
            log("Workflow run #$runId started")

            val conclusion = pollRunUntilComplete(owner, repo, runId, pat) { steps, statusStr ->
                emit(
                    state.copy(
                        status = if (statusStr == "queued") BuildStatus.QUEUED else BuildStatus.BUILDING,
                        steps = steps
                    )
                )
            }

            if (conclusion != "success") {
                val errLog = fetchFailedJobLogSnippet(owner, repo, runId, pat)
                log("Build failed ($conclusion).")
                emit(
                    state.copy(
                        status = BuildStatus.FAILED,
                        headline = "Cloud build failed ($conclusion)",
                        compilerErrorSummary = errLog
                    )
                )
                return@withContext
            }

            emit(state.copy(status = BuildStatus.DOWNLOADING, headline = "Downloading signed APK artifact..."))
            val apkFile = downloadSignedApkArtifact(owner, repo, runId, pat, ::log)
            log("Ready to install: ${apkFile.name} (${apkFile.length() / 1024} KB)")
            emit(
                state.copy(
                    status = BuildStatus.SUCCEEDED,
                    headline = "Signed APK ready",
                    outputApkPath = apkFile.absolutePath
                )
            )
        } catch (e: Exception) {
            val msg = e.message ?: "Cloud build failed"
            log("ERROR: $msg")
            emit(
                state.copy(
                    status = BuildStatus.FAILED,
                    headline = "Build failed",
                    compilerErrorSummary = msg
                )
            )
        }
    }

    // ── GitHub REST Helpers ───────────────────────────────────────────────────

    private fun ensureRepositoryExists(owner: String, repo: String, pat: String) {
        val req = Request.Builder()
            .url("$API_BASE/repos/$owner/$repo")
            .get()
            .header("Authorization", "Bearer $pat")
            .header("Accept", "application/vnd.github+json")
            .build()
        http.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) return
            if (resp.code != 404) {
                throw IllegalStateException("GitHub repo check HTTP ${resp.code}")
            }
        }
        val payload = JSONObject()
            .put("name", repo)
            .put("private", true)
            .put("auto_init", true)
            .put("description", "Android project built with ApkKiln Studio")
        apiRequest("POST", "$API_BASE/user/repos", pat, payload.toString())
    }

    private fun commitVfsAtomically(
        owner: String,
        repo: String,
        branch: String,
        pat: String,
        message: String
    ): String {
        val files = vfs.readAllFilesMap()
        if (files.isEmpty()) throw IllegalStateException("Workspace has no files to commit.")

        val refJson = apiGetJson("$API_BASE/repos/$owner/$repo/git/ref/heads/$branch", pat)
        val parentCommitSha = refJson.getJSONObject("object").getString("sha")
        val parentCommitJson = apiGetJson("$API_BASE/repos/$owner/$repo/git/commits/$parentCommitSha", pat)
        val baseTreeSha = parentCommitJson.getJSONObject("tree").getString("sha")

        val treeItems = JSONArray()
        for ((relPath, content) in files) {
            val blobReq = JSONObject()
                .put("content", content)
                .put("encoding", "utf-8")
            val blobResp = apiRequest("POST", "$API_BASE/repos/$owner/$repo/git/blobs", pat, blobReq.toString())
            val blobSha = JSONObject(blobResp).getString("sha")
            treeItems.put(
                JSONObject()
                    .put("path", relPath)
                    .put("mode", "100644")
                    .put("type", "blob")
                    .put("sha", blobSha)
            )
        }

        val createTreePayload = JSONObject()
            .put("base_tree", baseTreeSha)
            .put("tree", treeItems)
        val newTreeSha = JSONObject(
            apiRequest("POST", "$API_BASE/repos/$owner/$repo/git/trees", pat, createTreePayload.toString())
        ).getString("sha")

        val createCommitPayload = JSONObject()
            .put("message", message)
            .put("tree", newTreeSha)
            .put("parents", JSONArray().put(parentCommitSha))
        val newCommitSha = JSONObject(
            apiRequest("POST", "$API_BASE/repos/$owner/$repo/git/commits", pat, createCommitPayload.toString())
        ).getString("sha")

        val updateRefPayload = JSONObject()
            .put("sha", newCommitSha)
            .put("force", false)
        apiRequest("PATCH", "$API_BASE/repos/$owner/$repo/git/refs/heads/$branch", pat, updateRefPayload.toString())

        return newCommitSha
    }

    private suspend fun waitForWorkflowRun(
        owner: String,
        repo: String,
        commitSha: String,
        pat: String,
        onLog: (String) -> Unit
    ): Long {
        repeat(20) { attempt ->
            delay(if (attempt == 0) 3_000L else 4_000L)
            val runsJson = apiGetJson("$API_BASE/repos/$owner/$repo/actions/runs?per_page=8", pat)
            val runs = runsJson.optJSONArray("workflow_runs") ?: JSONArray()
            for (i in 0 until runs.length()) {
                val run = runs.optJSONObject(i) ?: continue
                if (run.optString("head_sha") == commitSha) {
                    return run.getLong("id")
                }
            }
            if (attempt == 4) onLog("Waiting for GitHub Actions trigger...")
        }
        throw IllegalStateException("Timed out waiting for GitHub Actions workflow run.")
    }

    private suspend fun pollRunUntilComplete(
        owner: String,
        repo: String,
        runId: Long,
        pat: String,
        onProgress: (List<BuildStepProgress>, String) -> Unit
    ): String {
        repeat(90) {
            val runJson = apiGetJson("$API_BASE/repos/$owner/$repo/actions/runs/$runId", pat)
            val status = runJson.optString("status", "in_progress")
            val conclusion = runJson.optString("conclusion", "")

            val jobsJson = apiGetJson("$API_BASE/repos/$owner/$repo/actions/runs/$runId/jobs", pat)
            val jobs = jobsJson.optJSONArray("jobs") ?: JSONArray()
            val stepsList = mutableListOf<BuildStepProgress>()
            for (i in 0 until jobs.length()) {
                val steps = jobs.optJSONObject(i)?.optJSONArray("steps") ?: continue
                for (s in 0 until steps.length()) {
                    val stepObj = steps.optJSONObject(s) ?: continue
                    stepsList.add(
                        BuildStepProgress(
                            name = stepObj.optString("name", "Step"),
                            status = stepObj.optString("status", "queued"),
                            conclusion = stepObj.optString("conclusion", "").ifBlank { null }
                        )
                    )
                }
            }
            onProgress(stepsList, status)
            if (status == "completed") {
                return conclusion.ifBlank { "failure" }
            }
            delay(5_000L)
        }
        return "timed_out"
    }

    private fun fetchFailedJobLogSnippet(owner: String, repo: String, runId: Long, pat: String): String {
        return runCatching {
            val jobsJson = apiGetJson("$API_BASE/repos/$owner/$repo/actions/runs/$runId/jobs", pat)
            val jobs = jobsJson.optJSONArray("jobs") ?: return@runCatching "Workflow failed."
            for (i in 0 until jobs.length()) {
                val job = jobs.optJSONObject(i) ?: continue
                if (job.optString("conclusion") == "failure") {
                    val jobId = job.getLong("id")
                    val req = Request.Builder()
                        .url("$API_BASE/repos/$owner/$repo/actions/jobs/$jobId/logs")
                        .get()
                        .header("Authorization", "Bearer $pat")
                        .header("Accept", "application/vnd.github+json")
                        .build()
                    http.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val raw = resp.body?.string().orEmpty()
                            val errorLines = raw.lines().filter { line ->
                                line.contains("e: ", ignoreCase = false) ||
                                    line.contains("error:", ignoreCase = true) ||
                                    line.contains("FAILURE:", ignoreCase = false) ||
                                    line.contains("Unresolved reference", ignoreCase = true)
                            }
                            if (errorLines.isNotEmpty()) {
                                return@runCatching errorLines.takeLast(35).joinToString("\n")
                            }
                            return@runCatching raw.lines().takeLast(40).joinToString("\n")
                        }
                    }
                }
            }
            "GitHub Actions build failed. Inspect workflow logs."
        }.getOrElse { "GitHub Actions build failed: ${it.message}" }
    }

    private fun downloadSignedApkArtifact(
        owner: String,
        repo: String,
        runId: Long,
        pat: String,
        onLog: (String) -> Unit
    ): File {
        val artifactsJson = apiGetJson("$API_BASE/repos/$owner/$repo/actions/runs/$runId/artifacts", pat)
        val arr = artifactsJson.optJSONArray("artifacts") ?: JSONArray()
        if (arr.length() == 0) throw IllegalStateException("No APK artifact uploaded by workflow.")
        val artifact = arr.getJSONObject(0)
        val downloadUrl = artifact.getString("archive_download_url")
        val artifactName = artifact.optString("name", "app-release-signed")
        onLog("Downloading artifact '$artifactName'...")

        val buildsDir = File(appContext.cacheDir, "builds").apply { mkdirs() }
        val zipFile = File(buildsDir, "artifact_$runId.zip")
        val req = Request.Builder()
            .url(downloadUrl)
            .get()
            .header("Authorization", "Bearer $pat")
            .header("Accept", "application/vnd.github+json")
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Artifact download HTTP ${resp.code}")
            resp.body?.byteStream()?.use { input ->
                FileOutputStream(zipFile).use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("Empty artifact stream")
        }

        // Safely extract .apk file from artifact zip (with Zip Slip confinement)
        val canonicalBuilds = buildsDir.canonicalFile
        val canonicalPrefix = canonicalBuilds.path + File.separator
        var extractedApk: File? = null
        ZipInputStream(zipFile.inputStream()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                    val safeName = File(entry.name).name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    val outFile = File(buildsDir, safeName).canonicalFile
                    if (!outFile.path.startsWith(canonicalPrefix)) {
                        throw SecurityException("Blocked unsafe zip entry: ${entry.name}")
                    }
                    FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                    extractedApk = outFile
                    break
                }
                entry = zis.nextEntry
            }
        }
        zipFile.delete()
        return extractedApk ?: throw IllegalStateException("Downloaded artifact zip did not contain an .apk file.")
    }

    private fun checkSecretExists(owner: String, repo: String, secretName: String, pat: String): Boolean {
        val req = Request.Builder()
            .url("$API_BASE/repos/$owner/$repo/actions/secrets/$secretName")
            .get()
            .header("Authorization", "Bearer $pat")
            .header("Accept", "application/vnd.github+json")
            .build()
        return runCatching {
            http.newCall(req).execute().use { it.code == 200 }
        }.getOrDefault(false)
    }

    private fun apiGetJson(url: String, pat: String): JSONObject {
        val body = apiRequest("GET", url, pat, null)
        return JSONObject(body)
    }

    private fun apiRequest(method: String, url: String, pat: String, bodyJson: String?): String {
        val builder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $pat")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((bodyJson ?: "{}").toRequestBody(JSON_MEDIA))
            "PUT" -> builder.put((bodyJson ?: "{}").toRequestBody(JSON_MEDIA))
            "PATCH" -> builder.patch((bodyJson ?: "{}").toRequestBody(JSON_MEDIA))
            else -> throw IllegalArgumentException("Unsupported method $method")
        }
        http.newCall(builder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("GitHub API $method HTTP ${resp.code}: ${raw.take(260)}")
            }
            return raw
        }
    }
}
