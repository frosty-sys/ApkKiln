package com.frostysys.studio.builder

import android.content.Context
import android.util.Base64
import com.frostysys.studio.security.SecurePrefsStore
import com.frostysys.studio.vfs.ProjectTemplates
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
    val logs: List<String> = emptyList(),
    val steps: List<BuildStepProgress> = emptyList(),
    val runHtmlUrl: String? = null,
    val outputApkPath: String? = null,
    val compilerErrorSummary: String? = null
)

data class GitHubConnectionState(
    val hasPat: Boolean = false,
    val verified: Boolean = false,
    val username: String = "",
    val repoName: String = "apkkiln-workspace",
    val branch: String = "main",
    val repoHtmlUrl: String = "",
    val hasPersistentKeystore: Boolean = false,
    val statusMessage: String = "Not connected"
)

class GitHubActionsBuilder(
    private val context: Context,
    private val vfs: VirtualFileSystem
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun getConnectionState(): GitHubConnectionState {
        val pat = getPat()
        val user = prefs.getString(KEY_USERNAME, "").orEmpty()
        val repo = prefs.getString(KEY_REPO, DEFAULT_REPO).orEmpty().ifBlank { DEFAULT_REPO }
        val branch = prefs.getString(KEY_BRANCH, DEFAULT_BRANCH).orEmpty().ifBlank { DEFAULT_BRANCH }
        val hasKeystore = prefs.getBoolean(KEY_HAS_KEYSTORE, false)
        val verified = pat.isNotBlank() && user.isNotBlank()
        val repoUrl = if (user.isNotBlank()) "https://github.com/$user/$repo" else ""
        val statusMsg = when {
            pat.isBlank() -> "Add a GitHub PAT (repo + workflow)"
            verified -> "Connected as @$user"
            else -> "PAT saved · tap Save & Verify"
        }
        return GitHubConnectionState(
            hasPat = pat.isNotBlank(),
            verified = verified,
            username = user,
            repoName = repo,
            branch = branch,
            repoHtmlUrl = repoUrl,
            hasPersistentKeystore = hasKeystore,
            statusMessage = statusMsg
        )
    }

    fun saveSettings(pat: String?, repoName: String, branch: String) {
        if (!pat.isNullOrBlank()) {
            SecurePrefsStore.putSecret(context, SECRET_GITHUB_PAT, pat.trim())
        }
        prefs.edit()
            .putString(KEY_REPO, sanitizeRepoName(repoName))
            .putString(KEY_BRANCH, branch.trim().ifBlank { DEFAULT_BRANCH })
            .apply()
    }

    fun clearPat() {
        SecurePrefsStore.removeSecret(context, SECRET_GITHUB_PAT)
        prefs.edit()
            .remove(KEY_USERNAME)
            .putBoolean(KEY_HAS_KEYSTORE, false)
            .apply()
    }

    private fun getPat(): String = SecurePrefsStore.getSecret(context, SECRET_GITHUB_PAT)

    suspend fun verifyConnectionAndKeystore(): Result<GitHubConnectionState> = withContext(Dispatchers.IO) {
        runCatching {
            val pat = getPat()
            require(pat.isNotBlank()) { "GitHub PAT is required." }

            val userObj = apiJson("GET", "/user", pat)
            val username = userObj.optString("login")
            require(username.isNotBlank()) { "Could not resolve GitHub username." }

            val repo = prefs.getString(KEY_REPO, DEFAULT_REPO).orEmpty().ifBlank { DEFAULT_REPO }
            val branch = prefs.getString(KEY_BRANCH, DEFAULT_BRANCH).orEmpty().ifBlank { DEFAULT_BRANCH }
            ensureRepositoryExists(username, repo, pat)

            val hasKeystore = checkSecretExists(username, repo, "KEYSTORE_BASE64", pat)
            prefs.edit()
                .putString(KEY_USERNAME, username)
                .putBoolean(KEY_HAS_KEYSTORE, hasKeystore)
                .apply()

            GitHubConnectionState(
                hasPat = true,
                verified = true,
                username = username,
                repoName = repo,
                branch = branch,
                repoHtmlUrl = "https://github.com/$username/$repo",
                hasPersistentKeystore = hasKeystore,
                statusMessage = "Connected as @$username ($repo)"
            )
        }
    }

    suspend fun setupPersistentKeystore(onLog: (String) -> Unit): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val pat = getPat()
            require(pat.isNotBlank()) { "Connect GitHub PAT first." }
            val conn = verifyConnectionAndKeystore().getOrThrow()
            val owner = conn.username
            val repo = conn.repoName
            val branch = conn.branch

            onLog("Ensuring generate-keystore.yml workflow is in $owner/$repo...")
            val wfPath = ".github/workflows/generate-keystore.yml"
            val wfYaml = ProjectTemplates.githubKeystoreWorkflow()
            if (vfs.readFile(wfPath).isNullOrBlank()) {
                vfs.writeFile(wfPath, wfYaml)
            }
            pushAtomicCommit(owner, repo, branch, pat, mapOf(wfPath to wfYaml), "Add keystore generator workflow")

            onLog("Encrypting USER_PAT with repository LibSodium public key...")
            val pubKeyJson = apiJson("GET", "/repos/$owner/$repo/actions/secrets/public-key", pat)
            val keyId = pubKeyJson.getString("key_id")
            val pubKeyBytes = Base64.decode(pubKeyJson.getString("key"), Base64.DEFAULT)
            val sealed = SodiumSealedBox.seal(pat.toByteArray(Charsets.UTF_8), pubKeyBytes)
            val encryptedB64 = Base64.encodeToString(sealed, Base64.NO_WRAP)

            apiJson(
                method = "PUT",
                path = "/repos/$owner/$repo/actions/secrets/USER_PAT",
                pat = pat,
                body = JSONObject().put("encrypted_value", encryptedB64).put("key_id", keyId)
            )

            onLog("Dispatching generate-keystore.yml workflow...")
            val dispatchTime = System.currentTimeMillis()
            apiRaw(
                method = "POST",
                path = "/repos/$owner/$repo/actions/workflows/generate-keystore.yml/dispatches",
                pat = pat,
                body = JSONObject().put("ref", branch)
            )

            val runId = waitForWorkflowRun(owner, repo, "generate-keystore.yml", pat, dispatchTime)
            onLog("Keystore workflow #$runId started; waiting for completion...")
            val conclusion = waitForRunCompletion(owner, repo, runId, pat) { steps ->
                val active = steps.lastOrNull { it.status == "in_progress" }?.name
                if (!active.isNullOrBlank()) onLog("Step: $active")
            }

            runCatching { apiRaw("DELETE", "/repos/$owner/$repo/actions/secrets/USER_PAT", pat) }
            require(conclusion == "success") { "Keystore workflow ended with $conclusion." }

            val verifiedKeystore = checkSecretExists(owner, repo, "KEYSTORE_BASE64", pat)
            prefs.edit().putBoolean(KEY_HAS_KEYSTORE, verifiedKeystore).apply()
            onLog("Persistent release signing is active.")
            "Persistent signing keystore configured!"
        }
    }

    suspend fun runCloudBuild(onUpdate: (ApkBuildState) -> Unit) = withContext(Dispatchers.IO) {
        val logs = mutableListOf<String>()
        var state = ApkBuildState(
            mode = BuildMode.GITHUB_CLOUD,
            status = BuildStatus.PUSHING,
            headline = "Connecting to GitHub..."
        )
        fun emit(next: ApkBuildState) {
            state = next
            onUpdate(state)
        }
        fun log(msg: String) {
            logs.add(msg)
            emit(state.copy(logs = logs.toList()))
        }

        try {
            val pat = getPat()
            require(pat.isNotBlank()) { "Add a GitHub PAT in Models before running Cloud Build." }

            val conn = verifyConnectionAndKeystore().getOrThrow()
            val owner = conn.username
            val repo = conn.repoName
            val branch = conn.branch

            val files = vfs.readAllFilesMap().toMutableMap()
            if (!files.containsKey(".github/workflows/build.yml")) {
                files[".github/workflows/build.yml"] = ProjectTemplates.githubBuildWorkflow(vfs.getActiveProject().name)
            }

            log("Pushing ${files.size} workspace files to $owner/$repo ($branch)...")
            val pushStartMs = System.currentTimeMillis()
            val commitSha = pushAtomicCommit(owner, repo, branch, pat, files, "ApkKiln Studio build ${vfs.getActiveProject().name}")
            log("Committed ${commitSha.take(7)}. Waiting for GitHub Actions runner...")

            emit(state.copy(status = BuildStatus.QUEUED, headline = "Queued on GitHub Actions..."))
            val runId = waitForWorkflowRun(owner, repo, "build.yml", pat, pushStartMs)
            val runUrl = "https://github.com/$owner/$repo/actions/runs/$runId"
            emit(state.copy(status = BuildStatus.BUILDING, headline = "Building APK on GitHub Actions...", runHtmlUrl = runUrl))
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
                        status = BuildStatus.FAILED,
                        headline = "Cloud build failed ($conclusion)",
                        compilerErrorSummary = errLog.ifBlank { "GitHub Actions build concluded with $conclusion." }
                    )
                )
                return@withContext
            }

            emit(state.copy(status = BuildStatus.DOWNLOADING, headline = "Downloading compiled APK..."))
            log("Build succeeded. Fetching APK artifact...")
            val apkFile = downloadAndExtractApkArtifact(owner, repo, runId, pat)
            log("APK ready: ${apkFile.name} (${apkFile.length() / 1024} KB)")
            emit(
                state.copy(
                    status = BuildStatus.SUCCEEDED,
                    headline = "Signed APK ready to install",
                    outputApkPath = apkFile.absolutePath,
                    compilerErrorSummary = null
                )
            )
        } catch (e: Exception) {
            val msg = e.message ?: e.javaClass.simpleName
            log("Error: $msg")
            emit(
                state.copy(
                    status = BuildStatus.FAILED,
                    headline = "Cloud build failed",
                    compilerErrorSummary = msg
                )
            )
        }
    }

    private fun ensureRepositoryExists(owner: String, repo: String, pat: String) {
        val check = executeRaw("GET", "/repos/$owner/$repo", pat)
        if (check.first in 200..299) return
        apiJson(
            method = "POST",
            path = "/user/repos",
            pat = pat,
            body = JSONObject()
                .put("name", repo)
                .put("private", true)
                .put("auto_init", true)
                .put("description", "ApkKiln Studio Android workspace")
        )
    }

    private fun checkSecretExists(owner: String, repo: String, secretName: String, pat: String): Boolean {
        val (code, _) = executeRaw("GET", "/repos/$owner/$repo/actions/secrets/$secretName", pat)
        return code in 200..299
    }

    private fun pushAtomicCommit(
        owner: String,
        repo: String,
        branch: String,
        pat: String,
        files: Map<String, String>,
        message: String
    ): String {
        val refResp = executeRaw("GET", "/repos/$owner/$repo/git/ref/heads/$branch", pat)
        val parentSha: String?
        val baseTreeSha: String?

        if (refResp.first in 200..299) {
            val refObj = JSONObject(refResp.second)
            parentSha = refObj.getJSONObject("object").getString("sha")
            val commitObj = apiJson("GET", "/repos/$owner/$repo/git/commits/$parentSha", pat)
            baseTreeSha = commitObj.getJSONObject("tree").getString("sha")
        } else {
            parentSha = null
            baseTreeSha = null
        }

        val treeItems = JSONArray()
        for ((path, content) in files) {
            val cleanPath = path.trimStart('/')
            if (cleanPath.isBlank()) continue
            val mode = if (cleanPath == "gradlew") "100755" else "100644"
            val blob = apiJson(
                method = "POST",
                path = "/repos/$owner/$repo/git/blobs",
                pat = pat,
                body = JSONObject()
                    .put("content", Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP))
                    .put("encoding", "base64")
            )
            treeItems.put(
                JSONObject()
                    .put("path", cleanPath)
                    .put("mode", mode)
                    .put("type", "blob")
                    .put("sha", blob.getString("sha"))
            )
        }

        val treeBody = JSONObject().put("tree", treeItems)
        if (!baseTreeSha.isNullOrBlank()) treeBody.put("base_tree", baseTreeSha)
        val newTree = apiJson("POST", "/repos/$owner/$repo/git/trees", pat, treeBody)

        val commitBody = JSONObject()
            .put("message", message)
            .put("tree", newTree.getString("sha"))
        if (!parentSha.isNullOrBlank()) commitBody.put("parents", JSONArray().put(parentSha))
        val newCommit = apiJson("POST", "/repos/$owner/$repo/git/commits", pat, commitBody)
        val newSha = newCommit.getString("sha")

        if (parentSha != null) {
            apiJson(
                method = "PATCH",
                path = "/repos/$owner/$repo/git/refs/heads/$branch",
                pat = pat,
                body = JSONObject().put("sha", newSha).put("force", true)
            )
        } else {
            apiJson(
                method = "POST",
                path = "/repos/$owner/$repo/git/refs",
                pat = pat,
                body = JSONObject().put("ref", "refs/heads/$branch").put("sha", newSha)
            )
        }
        return newSha
    }

    private suspend fun waitForWorkflowRun(
        owner: String,
        repo: String,
        workflowFile: String,
        pat: String,
        sinceEpochMs: Long
    ): Long {
        repeat(24) {
            delay(3_000)
            val (code, body) = executeRaw("GET", "/repos/$owner/$repo/actions/workflows/$workflowFile/runs?per_page=5", pat)
            if (code in 200..299) {
                val runs = JSONObject(body).optJSONArray("workflow_runs")
                if (runs != null && runs.length() > 0) {
                    val latest = runs.getJSONObject(0)
                    val id = latest.optLong("id", -1L)
                    if (id > 0L) {
                        val status = latest.optString("status")
                        if (status == "queued" || status == "in_progress" || System.currentTimeMillis() - sinceEpochMs > 8_000) {
                            return id
                        }
                    }
                }
            }
        }
        error("Timed out waiting for GitHub Actions workflow $workflowFile to start.")
    }

    private suspend fun waitForRunCompletion(
        owner: String,
        repo: String,
        runId: Long,
        pat: String,
        onSteps: (List<BuildStepProgress>) -> Unit
    ): String {
        repeat(90) {
            val run = apiJson("GET", "/repos/$owner/$repo/actions/runs/$runId", pat)
            val jobsResp = executeRaw("GET", "/repos/$owner/$repo/actions/runs/$runId/jobs", pat)
            if (jobsResp.first in 200..299) {
                val jobs = JSONObject(jobsResp.second).optJSONArray("jobs")
                if (jobs != null && jobs.length() > 0) {
                    val stepsArr = jobs.getJSONObject(0).optJSONArray("steps")
                    if (stepsArr != null) {
                        val steps = buildList {
                            for (i in 0 until stepsArr.length()) {
                                val s = stepsArr.getJSONObject(i)
                                add(
                                    BuildStepProgress(
                                        name = s.optString("name", "Step ${i + 1}"),
                                        status = s.optString("status", "queued"),
                                        conclusion = s.optString("conclusion").takeIf { it.isNotBlank() && it != "null" }
                                    )
                                )
                            }
                        }
                        onSteps(steps)
                    }
                }
            }
            val status = run.optString("status")
            if (status == "completed") {
                return run.optString("conclusion", "failure")
            }
            delay(5_000)
        }
        return "timed_out"
    }

    private fun fetchFailedJobErrors(owner: String, repo: String, runId: Long, pat: String): String {
        val jobsResp = executeRaw("GET", "/repos/$owner/$repo/actions/runs/$runId/jobs", pat)
        if (jobsResp.first !in 200..299) return ""
        val jobs = JSONObject(jobsResp.second).optJSONArray("jobs") ?: return ""
        for (i in 0 until jobs.length()) {
            val job = jobs.getJSONObject(i)
            val jobId = job.optLong("id", -1L)
            if (jobId <= 0L) continue
            val (code, rawLog) = executeRaw("GET", "/repos/$owner/$repo/actions/jobs/$jobId/logs", pat)
            if (code in 200..299 && rawLog.isNotBlank()) {
                val errorLines = rawLog.lines().filter { line ->
                    line.contains("e: ") ||
                        line.contains("error:", ignoreCase = true) ||
                        line.contains("FAILURE:", ignoreCase = true) ||
                        line.contains("Unresolved reference")
                }
                return if (errorLines.isNotEmpty()) {
                    errorLines.takeLast(35).joinToString("\n")
                } else {
                    rawLog.lines().takeLast(35).joinToString("\n")
                }
            }
        }
        return ""
    }

    private fun downloadAndExtractApkArtifact(owner: String, repo: String, runId: Long, pat: String): File {
        val artifactsObj = apiJson("GET", "/repos/$owner/$repo/actions/runs/$runId/artifacts", pat)
        val arr = artifactsObj.optJSONArray("artifacts")
        require(arr != null && arr.length() > 0) { "No APK artifacts found for run #$runId." }

        val artifact = arr.getJSONObject(0)
        val downloadUrl = artifact.getString("archive_download_url")
        val req = Request.Builder()
            .url(downloadUrl)
            .header("Authorization", "Bearer $pat")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", API_VERSION)
            .build()

        val outDir = File(context.cacheDir, "built_apks").apply { mkdirs() }
        val canonicalOutDir = outDir.canonicalFile
        var extractedApk: File? = null

        client.newCall(req).execute().use { resp ->
            require(resp.isSuccessful) { "Artifact download HTTP ${resp.code}" }
            val stream = resp.body?.byteStream() ?: error("Empty artifact archive.")
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                        val safeName = File(entry.name).name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                        val destFile = File(canonicalOutDir, safeName).canonicalFile
                        require(destFile.path.startsWith(canonicalOutDir.path + File.separator)) {
                            "Blocked unsafe archive entry path: ${entry.name}"
                        }
                        FileOutputStream(destFile).use { fos -> zis.copyTo(fos) }
                        extractedApk = destFile
                        break
                    }
                    entry = zis.nextEntry
                }
            }
        }
        return extractedApk ?: error("No .apk file found inside downloaded artifact.")
    }

    private fun apiJson(method: String, path: String, pat: String, body: JSONObject? = null): JSONObject {
        val (code, text) = executeRaw(method, path, pat, body)
        if (code !in 200..299) {
            val apiMsg = runCatching { JSONObject(text).optString("message") }.getOrNull().orEmpty()
            error("GitHub API $method $path failed (HTTP $code): ${apiMsg.ifBlank { text.take(200) }}")
        }
        return if (text.isBlank()) JSONObject() else JSONObject(text)
    }

    private fun apiRaw(method: String, path: String, pat: String, body: JSONObject? = null): String {
        val (code, text) = executeRaw(method, path, pat, body)
        if (code !in 200..299) {
            error("GitHub API $method $path failed (HTTP $code): ${text.take(200)}")
        }
        return text
    }

    private fun executeRaw(method: String, path: String, pat: String, body: JSONObject? = null): Pair<Int, String> {
        val url = if (path.startsWith("http")) path else "$GITHUB_API$path"
        val builder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $pat")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", API_VERSION)
            .header("User-Agent", "ApkKilnStudio-Android/1.0")

        val reqBody = body?.toString()?.toRequestBody(jsonMedia)
        when (method.uppercase()) {
            "GET" -> builder.get()
            "DELETE" -> builder.delete(reqBody)
            "POST" -> builder.post(reqBody ?: "{}".toRequestBody(jsonMedia))
            "PUT" -> builder.put(reqBody ?: "{}".toRequestBody(jsonMedia))
            "PATCH" -> builder.patch(reqBody ?: "{}".toRequestBody(jsonMedia))
            else -> builder.method(method, reqBody)
        }
        client.newCall(builder.build()).execute().use { resp ->
            return resp.code to (resp.body?.string().orEmpty())
        }
    }

    private fun sanitizeRepoName(raw: String): String =
        raw.trim().replace(Regex("[^A-Za-z0-9._-]"), "-").ifBlank { DEFAULT_REPO }

    companion object {
        const val PAT_CREATION_DEEP_LINK =
            "https://github.com/settings/tokens/new?scopes=repo,workflow&description=ApkKiln%20Studio%20Cloud%20Builder"
        private const val GITHUB_API = "https://api.github.com"
        private const val API_VERSION = "2022-11-28"
        private const val PREFS_NAME = "apkkiln_github_prefs"
        private const val SECRET_GITHUB_PAT = "github_cloud_pat"
        private const val KEY_USERNAME = "gh_username"
        private const val KEY_REPO = "gh_repo"
        private const val KEY_BRANCH = "gh_branch"
        private const val KEY_HAS_KEYSTORE = "gh_has_keystore"
        private const val DEFAULT_REPO = "apkkiln-workspace"
        private const val DEFAULT_BRANCH = "main"
    }
}
