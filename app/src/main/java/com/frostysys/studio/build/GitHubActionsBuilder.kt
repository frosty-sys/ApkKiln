package com.frostysys.studio.build

import android.content.Context
import com.frostysys.studio.security.SecurePrefsStore
import com.frostysys.studio.vfs.VirtualFileSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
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
    val status: String, // "pending", "in_progress", "completed", "failed"
    val conclusion: String? = null
)

data class GitHubConnectionState(
    val hasPat: Boolean = false,
    val username: String = "",
    val repoName: String = "my-ai-android-app",
    val branch: String = "main",
    val hasPersistentKeystore: Boolean = false,
    val verified: Boolean = false,
    val statusMessage: String = "Add a GitHub PAT with repo + workflow scopes"
)

data class ApkBuildState(
    val mode: BuildMode = BuildMode.GITHUB_CLOUD,
    val status: BuildStatus = BuildStatus.IDLE,
    val headline: String = "Ready to compile signed Android APK",
    val steps: List<BuildStepProgress> = emptyList(),
    val logs: List<String> = emptyList(),
    val outputApkPath: String? = null,
    val compilerErrorSummary: String? = null,
    val runUrl: String? = null,
    val usingPersistentKeystore: Boolean = false
)

/**
 * Engine A: GitHub Actions Cloud Builder (PAT-Only, Zero Developer Account)
 * - Atomic Multi-File Push via GitHub Git Trees REST API
 * - Stage 1: Instant test builds (ephemeral keytool OR persistent KEYSTORE_BASE64)
 * - Stage 2: 1-Tap Persistent Signing (encrypts USER_PAT via LibSodium SealedBox -> dispatches generate-keystore.yml)
 * - Auto-download artifact .zip -> extract .apk to cacheDir -> PackageInstaller
 */
class GitHubActionsBuilder(
    private val context: Context,
    private val vfs: VirtualFileSystem
) {
    companion object {
        private const val SECRET_GH_PAT = "github_pat_token"
        private const val PREF_GH_USER = "github_username"
        private const val PREF_GH_REPO = "github_repo_name"
        private const val PREF_GH_BRANCH = "github_branch"
        private const val API_BASE = "https://api.github.com"
    }

    fun getConnectionState(): GitHubConnectionState {
        val prefs = SecurePrefsStore.plainPrefs(context)
        val hasPat = SecurePrefsStore.hasSecret(context, SECRET_GH_PAT)
        val user = prefs.getString(PREF_GH_USER, "").orEmpty()
        val repo = prefs.getString(PREF_GH_REPO, "my-ai-android-app").orEmpty().ifBlank { "my-ai-android-app" }
        val branch = prefs.getString(PREF_GH_BRANCH, "main").orEmpty().ifBlank { "main" }
        return GitHubConnectionState(
            hasPat = hasPat,
            username = user,
            repoName = repo,
            branch = branch,
            verified = hasPat && user.isNotBlank(),
            statusMessage = if (hasPat && user.isNotBlank()) "Connected as @$user/$repo"
            else "Add a GitHub PAT (repo + workflow scopes)"
        )
    }

    fun saveSettings(pat: String?, repoName: String, branch: String = "main") {
        if (pat != null) {
            SecurePrefsStore.putSecret(context, SECRET_GH_PAT, pat)
        }
        SecurePrefsStore.plainPrefs(context).edit()
            .putString(PREF_GH_REPO, repoName.trim().ifBlank { "my-ai-android-app" })
            .putString(PREF_GH_BRANCH, branch.trim().ifBlank { "main" })
            .apply()
    }

    fun clearPat() {
        SecurePrefsStore.removeSecret(context, SECRET_GH_PAT)
        SecurePrefsStore.plainPrefs(context).edit().remove(PREF_GH_USER).apply()
    }

    suspend fun verifyConnectionAndKeystore(): Result<GitHubConnectionState> = withContext(Dispatchers.IO) {
        runCatching {
            val pat = SecurePrefsStore.getSecret(context, SECRET_GH_PAT)
            if (pat.isBlank()) throw IllegalStateException("GitHub Personal Access Token is empty.")
            val userJson = JSONObject(ghRequest("GET", "/user", pat))
            val login = userJson.optString("login", "").trim()
            if (login.isBlank()) throw IllegalStateException("Could not verify GitHub account.")

            val prefs = SecurePrefsStore.plainPrefs(context)
            prefs.edit().putString(PREF_GH_USER, login).apply()
            val repoName = prefs.getString(PREF_GH_REPO, "my-ai-android-app").orEmpty().ifBlank { "my-ai-android-app" }
            val branch = prefs.getString(PREF_GH_BRANCH, "main").orEmpty().ifBlank { "main" }

            var hasPersistentKeystore = false
            val secretsResp = runCatching { ghRequest("GET", "/repos/$login/$repoName/actions/secrets", pat) }.getOrNull()
            if (secretsResp != null) {
                val arr = JSONObject(secretsResp).optJSONArray("secrets")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        if (arr.optJSONObject(i)?.optString("name") == "KEYSTORE_BASE64") {
                            hasPersistentKeystore = true
                            break
                        }
                    }
                }
            }

            GitHubConnectionState(
                hasPat = true,
                username = login,
                repoName = repoName,
                branch = branch,
                hasPersistentKeystore = hasPersistentKeystore,
                verified = true,
                statusMessage = "Connected to @$login/$repoName • ${if (hasPersistentKeystore) "Persistent Keystore" else "Ephemeral Signing"}"
            )
        }
    }

    /**
     * Stage 2: Encrypts USER_PAT with repository LibSodium public key, stores it as a temporary
     * GitHub Actions secret, and dispatches `generate-keystore.yml` to create a 10,000-day PKCS12 keystore.
     */
    suspend fun setupPersistentKeystore(onLog: (String) -> Unit): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = verifyConnectionAndKeystore().getOrThrow()
            val pat = SecurePrefsStore.getSecret(context, SECRET_GH_PAT)
            ensureRepositoryExists(conn.username, conn.repoName, pat, onLog)
            pushProjectFilesAtomically(conn.username, conn.repoName, conn.branch, pat, "Sync workflows for keystore generation", onLog)

            onLog("Fetching repository LibSodium public key...")
            val pubJson = JSONObject(ghRequest("GET", "/repos/${conn.username}/${conn.repoName}/actions/secrets/public-key", pat))
            val keyId = pubJson.getString("key_id")
            val pubKey = pubJson.getString("key")

            onLog("Encrypting temporary USER_PAT with X25519 + XSalsa20-Poly1305 SealedBox...")
            val encryptedPat = SodiumSealedBox.sealBase64(pat, pubKey)
            ghRequest(
                method = "PUT",
                path = "/repos/${conn.username}/${conn.repoName}/actions/secrets/USER_PAT",
                pat = pat,
                body = JSONObject().put("encrypted_value", encryptedPat).put("key_id", keyId).toString()
            )

            onLog("Dispatching generate-keystore.yml workflow...")
            ghRequest(
                method = "POST",
                path = "/repos/${conn.username}/${conn.repoName}/actions/workflows/generate-keystore.yml/dispatches",
                pat = pat,
                body = JSONObject().put("ref", conn.branch).toString()
            )
            onLog("Persistent 10,000-day PKCS12 keystore workflow dispatched! USER_PAT will auto-delete upon completion.")
            "Keystore workflow dispatched on @${conn.username}/${conn.repoName}"
        }
    }

    /**
     * Full Cloud Build Pipeline: Atomic Git Tree push -> Poll Actions run & job steps ->
     * Download signed APK artifact zip -> Extract `.apk` into cacheDir.
     */
    suspend fun runCloudBuild(
        onStateUpdate: (ApkBuildState) -> Unit
    ): ApkBuildState = withContext(Dispatchers.IO) {
        val logs = mutableListOf<String>()
        fun emit(
            status: BuildStatus,
            headline: String,
            steps: List<BuildStepProgress> = emptyList(),
            apkPath: String? = null,
            errorSummary: String? = null,
            runUrl: String? = null,
            persistentKs: Boolean = false
        ): ApkBuildState {
            val state = ApkBuildState(
                mode = BuildMode.GITHUB_CLOUD,
                status = status,
                headline = headline,
                steps = steps,
                logs = logs.toList(),
                outputApkPath = apkPath,
                compilerErrorSummary = errorSummary,
                runUrl = runUrl,
                usingPersistentKeystore = persistentKs
            )
            onStateUpdate(state)
            return state
        }

        try {
            logs.add("[Cloud] Verifying GitHub PAT & repository status...")
            emit(BuildStatus.PUSHING, "Verifying GitHub connection...")
            val conn = verifyConnectionAndKeystore().getOrThrow()
            val pat = SecurePrefsStore.getSecret(context, SECRET_GH_PAT)
            val owner = conn.username
            val repo = conn.repoName
            val branch = conn.branch

            ensureRepositoryExists(owner, repo, pat) { logs.add("[GitHub] $it") }
            emit(
                BuildStatus.PUSHING,
                "Pushing project files atomically to $owner/$repo...",
                persistentKs = conn.hasPersistentKeystore
            )

            val commitSha = pushProjectFilesAtomically(
                owner = owner,
                repo = repo,
                branch = branch,
                pat = pat,
                commitMessage = "ApkKiln Studio build: ${vfs.getActiveProject().name}",
                onLog = { logs.add("[Git] $it") }
            )
            logs.add("[Git] Pushed commit ${commitSha.take(7)} to $owner/$repo ($branch)")

            emit(
                BuildStatus.QUEUED,
                "Waiting for GitHub Actions runner...",
                steps = listOf(
                    BuildStepProgress("Atomic Git Tree Push", "completed", "success"),
                    BuildStepProgress("Queue build.yml Workflow", "in_progress")
                ),
                persistentKs = conn.hasPersistentKeystore
            )

            // Wait for workflow run matching our pushed commit SHA
            var runId: Long? = null
            var runHtmlUrl: String? = null
            repeat(20) {
                delay(3_000L)
                val runsJson = JSONObject(ghRequest("GET", "/repos/$owner/$repo/actions/runs?per_page=5", pat))
                val runs = runsJson.optJSONArray("workflow_runs")
                if (runs != null) {
                    for (i in 0 until runs.length()) {
                        val r = runs.optJSONObject(i) ?: continue
                        if (r.optString("head_sha") == commitSha) {
                            runId = r.optLong("id")
                            runHtmlUrl = r.optString("html_url")
                            break
                        }
                    }
                }
                if (runId != null) return@repeat
            }

            val resolvedRunId = runId ?: throw IllegalStateException(
                "Timed out waiting for build.yml run. Verify PAT has 'workflow' scope."
            )
            logs.add("[Actions] Tracking workflow run #$resolvedRunId")

            // Poll job steps until completed (up to 10 minutes)
            var finalConclusion = ""
            var latestSteps = emptyList<BuildStepProgress>()
            var failedJobId: Long? = null

            repeat(120) {
                val runObj = JSONObject(ghRequest("GET", "/repos/$owner/$repo/actions/runs/$resolvedRunId", pat))
                val runStatus = runObj.optString("status")
                finalConclusion = runObj.optString("conclusion")

                val jobsObj = runCatching {
                    JSONObject(ghRequest("GET", "/repos/$owner/$repo/actions/runs/$resolvedRunId/jobs", pat))
                }.getOrNull()
                val firstJob = jobsObj?.optJSONArray("jobs")?.optJSONObject(0)
                if (firstJob != null) {
                    if (firstJob.optString("conclusion") == "failure") {
                        failedJobId = firstJob.optLong("id")
                    }
                    val stepsArr = firstJob.optJSONArray("steps")
                    if (stepsArr != null) {
                        latestSteps = List(stepsArr.length()) { idx ->
                            val s = stepsArr.getJSONObject(idx)
                            BuildStepProgress(
                                name = s.optString("name", "Step ${idx + 1}"),
                                status = s.optString("status", "queued"),
                                conclusion = s.optString("conclusion").takeIf { it.isNotBlank() && it != "null" }
                            )
                        }
                    }
                }

                emit(
                    status = if (runStatus == "queued") BuildStatus.QUEUED else BuildStatus.BUILDING,
                    headline = "Building APK on GitHub Actions ($runStatus)...",
                    steps = latestSteps,
                    runUrl = runHtmlUrl,
                    persistentKs = conn.hasPersistentKeystore
                )

                if (runStatus == "completed") return@repeat
                delay(5_000L)
            }

            if (finalConclusion != "success") {
                val errLog = extractFailedJobErrors(owner, repo, failedJobId, pat)
                logs.add("[Error] Cloud build failed ($finalConclusion).")
                if (errLog.isNotBlank()) logs.add(errLog)
                return@withContext emit(
                    status = BuildStatus.FAILED,
                    headline = "Cloud build failed ($finalConclusion)",
                    steps = latestSteps,
                    errorSummary = errLog.ifBlank { "GitHub Actions build failed with conclusion: $finalConclusion" },
                    runUrl = runHtmlUrl,
                    persistentKs = conn.hasPersistentKeystore
                )
            }

            emit(
                status = BuildStatus.DOWNLOADING,
                headline = "Downloading signed APK artifact...",
                steps = latestSteps,
                runUrl = runHtmlUrl,
                persistentKs = conn.hasPersistentKeystore
            )

            val apkFile = downloadAndExtractApkArtifact(owner, repo, resolvedRunId, pat) {
                logs.add("[Artifact] $it")
            }

            return@withContext emit(
                status = BuildStatus.SUCCEEDED,
                headline = "Signed APK ready (${apkFile.length() / 1024} KB)",
                steps = latestSteps,
                apkPath = apkFile.absolutePath,
                runUrl = runHtmlUrl,
                persistentKs = conn.hasPersistentKeystore
            )
        } catch (e: Exception) {
            logs.add("[Error] ${e.message}")
            emit(
                status = BuildStatus.FAILED,
                headline = "Cloud build error",
                errorSummary = e.message ?: "Unknown GitHub Actions error"
            )
        }
    }

    private fun ensureRepositoryExists(owner: String, repo: String, pat: String, onLog: (String) -> Unit) {
        val exists = runCatching { ghRequest("GET", "/repos/$owner/$repo", pat) }.isSuccess
        if (!exists) {
            onLog("Creating private repository $owner/$repo...")
            ghRequest(
                method = "POST",
                path = "/user/repos",
                pat = pat,
                body = JSONObject()
                    .put("name", repo)
                    .put("private", true)
                    .put("auto_init", true)
                    .put("description", "Android app built with ApkKiln Studio")
                    .toString()
            )
            Thread.sleep(2_000L)
        }
    }

    private fun pushProjectFilesAtomically(
        owner: String,
        repo: String,
        branch: String,
        pat: String,
        commitMessage: String,
        onLog: (String) -> Unit
    ): String {
        val files = vfs.readAllFilesMap()
        if (files.isEmpty()) throw IllegalStateException("Project workspace has no files to push.")

        onLog("Resolving HEAD reference for $branch...")
        val refJson = JSONObject(ghRequest("GET", "/repos/$owner/$repo/git/ref/heads/$branch", pat))
        val baseCommitSha = refJson.getJSONObject("object").getString("sha")
        val commitJson = JSONObject(ghRequest("GET", "/repos/$owner/$repo/git/commits/$baseCommitSha", pat))
        val baseTreeSha = commitJson.getJSONObject("tree").getString("sha")

        onLog("Creating atomic Git tree with ${files.size} project files...")
        val treeArray = JSONArray()
        files.forEach { (relPath, content) ->
            treeArray.put(
                JSONObject()
                    .put("path", relPath)
                    .put("mode", "100644")
                    .put("type", "blob")
                    .put("content", content)
            )
        }
        val newTreeJson = JSONObject(
            ghRequest(
                method = "POST",
                path = "/repos/$owner/$repo/git/trees",
                pat = pat,
                body = JSONObject().put("base_tree", baseTreeSha).put("tree", treeArray).toString()
            )
        )
        val newTreeSha = newTreeJson.getString("sha")

        val newCommitJson = JSONObject(
            ghRequest(
                method = "POST",
                path = "/repos/$owner/$repo/git/commits",
                pat = pat,
                body = JSONObject()
                    .put("message", commitMessage)
                    .put("tree", newTreeSha)
                    .put("parents", JSONArray().put(baseCommitSha))
                    .toString()
            )
        )
        val newCommitSha = newCommitJson.getString("sha")

        ghRequest(
            method = "PATCH",
            path = "/repos/$owner/$repo/git/refs/heads/$branch",
            pat = pat,
            body = JSONObject().put("sha", newCommitSha).put("force", true).toString()
        )
        vfs.clearModifiedFlags()
        return newCommitSha
    }

    private fun downloadAndExtractApkArtifact(
        owner: String,
        repo: String,
        runId: Long,
        pat: String,
        onLog: (String) -> Unit
    ): File {
        val artJson = JSONObject(ghRequest("GET", "/repos/$owner/$repo/actions/runs/$runId/artifacts", pat))
        val artifacts = artJson.optJSONArray("artifacts")
            ?: throw IllegalStateException("No artifacts produced by build run #$runId")
        if (artifacts.length() == 0) throw IllegalStateException("Build succeeded but no APK artifact was uploaded.")

        val targetArt = artifacts.getJSONObject(0)
        val downloadUrl = targetArt.getString("archive_download_url")
        onLog("Downloading artifact '${targetArt.optString("name")}'...")

        // Follow GitHub's 302 redirect without sending Authorization header to external storage URL
        val initConn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 30_000
            setRequestProperty("Authorization", "Bearer $pat")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "ApkKiln-Studio/1.0")
        }
        val code = initConn.responseCode
        val finalStream = if (code in 300..399) {
            val redirectUrl = initConn.getHeaderField("Location")
                ?: throw IllegalStateException("Missing artifact redirect URL")
            val dlConn = (URL(redirectUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 60_000
            }
            dlConn.inputStream
        } else if (code in 200..299) {
            initConn.inputStream
        } else {
            throw IllegalStateException("Artifact download HTTP $code")
        }

        val outDir = File(context.cacheDir, "built_apks").apply { mkdirs() }
        var extractedApk: File? = null
        ZipInputStream(finalStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                    val outFile = File(outDir, "${vfs.getActiveProject().name.replace(" ", "_")}_cloud.apk")
                    FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                    extractedApk = outFile
                    break
                }
                entry = zis.nextEntry
            }
        }
        return extractedApk ?: throw IllegalStateException("Artifact zip did not contain an .apk file.")
    }

    private fun extractFailedJobErrors(owner: String, repo: String, jobId: Long?, pat: String): String {
        if (jobId == null) return ""
        return runCatching {
            val conn = (URL("$API_BASE/repos/$owner/$repo/actions/jobs/$jobId/logs").openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                setRequestProperty("Authorization", "Bearer $pat")
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "ApkKiln-Studio/1.0")
            }
            val rawLog = if (conn.responseCode in 300..399) {
                val loc = conn.getHeaderField("Location") ?: return@runCatching ""
                URL(loc).openStream().bufferedReader().use { it.readText() }
            } else if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else ""

            rawLog.lines()
                .filter { line ->
                    line.contains("e: ", ignoreCase = false) ||
                        line.contains("Unresolved reference", ignoreCase = true) ||
                        line.contains("FAILURE:", ignoreCase = true) ||
                        line.contains("ERROR:", ignoreCase = true) ||
                        line.contains(".kt:", ignoreCase = true)
                }
                .takeLast(25)
                .joinToString("\n")
        }.getOrDefault("")
    }

    private fun ghRequest(method: String, path: String, pat: String, body: String? = null): String {
        val conn = (URL("$API_BASE$path").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 25_000
            setRequestProperty("Authorization", "Bearer $pat")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "ApkKiln-Studio/1.0")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
        }
        if (body != null) {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                it.write(body)
                it.flush()
            }
        }
        val code = conn.responseCode
        if (code == 204) return "{}"
        if (code !in 200..299) {
            val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty().take(320)
            throw IllegalStateException("GitHub API $method $path -> HTTP $code: $err")
        }
        return conn.inputStream.bufferedReader().use { it.readText() }
    }
}
