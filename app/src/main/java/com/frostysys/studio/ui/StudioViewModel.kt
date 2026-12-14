package com.frostysys.studio.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.frostysys.studio.agent.AgentActionPill
import com.frostysys.studio.agent.AgentLiveActivity
import com.frostysys.studio.agent.AgentOrchestrator
import com.frostysys.studio.agent.FailedTurnContext
import com.frostysys.studio.agent.StudioChatItem
import com.frostysys.studio.ai.AiRouter
import com.frostysys.studio.ai.FreeAiReliabilityRouter
import com.frostysys.studio.ai.ProviderConfig
import com.frostysys.studio.ai.ProviderKind
import com.frostysys.studio.ai.TierRoutingConfig
import com.frostysys.studio.build.ApkBuildState
import com.frostysys.studio.build.ApkInstallerHelper
import com.frostysys.studio.build.BuildMode
import com.frostysys.studio.build.GitHubActionsBuilder
import com.frostysys.studio.build.GitHubConnectionState
import com.frostysys.studio.build.LocalApkBuilder
import com.frostysys.studio.build.LocalToolchainStatus
import com.frostysys.studio.vfs.StudioProjectMeta
import com.frostysys.studio.vfs.VfsCommitSnapshot
import com.frostysys.studio.vfs.VfsFileEntry
import com.frostysys.studio.vfs.VirtualFileSystem
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class StudioTabDestination(val label: String) {
    STUDIO("Studio"),
    FILES("Files"),
    BUILD("Build"),
    MODELS("Models")
}

data class StudioUiState(
    val activeTab: StudioTabDestination = StudioTabDestination.STUDIO,
    val projects: List<StudioProjectMeta> = emptyList(),
    val activeProject: StudioProjectMeta? = null,
    val files: List<VfsFileEntry> = emptyList(),
    val selectedFilePath: String? = null,
    val selectedFileContent: String = "",
    val selectedFileDiff: String? = null,
    val commits: List<VfsCommitSnapshot> = emptyList(),

    // Studio chat & agent activity
    val chatItems: List<StudioChatItem> = emptyList(),
    val liveActivity: AgentLiveActivity = AgentLiveActivity(),
    val liveActionPills: List<AgentActionPill> = emptyList(),
    val failedTurnContext: FailedTurnContext? = null,
    val noReasoningEnabled: Boolean = false,

    // Build & Preview
    val buildState: ApkBuildState = ApkBuildState(),
    val gitHubState: GitHubConnectionState = GitHubConnectionState(),
    val localToolchain: LocalToolchainStatus? = null,
    val isSettingUpKeystore: Boolean = false,

    // Models & Providers
    val providers: List<ProviderConfig> = emptyList(),
    val tierRouting: TierRoutingConfig = TierRoutingConfig(),
    val fetchingModelsProviderId: String? = null,

    // Transient feedback
    val snackbarMessage: String? = null
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
    private val vfs = VirtualFileSystem(appCtx)
    private val aiRouter = AiRouter(appCtx)
    private val orchestrator = AgentOrchestrator(vfs, aiRouter)
    private val githubBuilder = GitHubActionsBuilder(appCtx, vfs)
    private val localBuilder = LocalApkBuilder(appCtx, vfs)

    private var activeAgentJob: Job? = null
    private var activeBuildJob: Job? = null

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        refreshAllState()
        _uiState.update { state ->
            val projName = state.activeProject?.name ?: "MyAiAndroidApp"
            state.copy(
                chatItems = listOf(
                    StudioChatItem(
                        isUser = false,
                        message = "Workspace **$projName** is pre-seeded with a verified Jetpack Compose + Material 3 starter template. Describe the Android screen, interaction, or feature you want to build — I'll plan micro-steps and apply surgical patches."
                    )
                )
            )
        }
    }

    fun refreshAllState() {
        val activeProj = vfs.getActiveProject()
        val files = vfs.listFiles()
        val currentSelected = _uiState.value.selectedFilePath
            ?.takeIf { path -> files.any { it.path == path } }
            ?: files.firstOrNull { it.path.endsWith("MainScreen.kt") }?.path
            ?: files.firstOrNull()?.path
        val content = currentSelected?.let { vfs.readFile(it) }.orEmpty()
        val diff = currentSelected?.let { vfs.getLastDiff(it) }

        _uiState.update { state ->
            state.copy(
                projects = vfs.listProjects(),
                activeProject = activeProj,
                files = files,
                selectedFilePath = currentSelected,
                selectedFileContent = content,
                selectedFileDiff = diff,
                commits = vfs.listCommits(),
                noReasoningEnabled = aiRouter.isNoReasoningEnabled(),
                providers = aiRouter.getAllProviderConfigs(),
                tierRouting = aiRouter.getTierRouting(),
                gitHubState = githubBuilder.getConnectionState(),
                localToolchain = localBuilder.inspectToolchain()
            )
        }
    }

    fun selectTab(tab: StudioTabDestination) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == StudioTabDestination.FILES || tab == StudioTabDestination.BUILD) {
            refreshAllState()
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    // ── Project & VFS Actions ─────────────────────────────────────────────────

    fun createNewProject(appName: String, packageName: String) {
        val created = vfs.createProject(appName, packageName)
        refreshAllState()
        _uiState.update { state ->
            state.copy(
                failedTurnContext = null,
                buildState = ApkBuildState(mode = state.buildState.mode),
                chatItems = listOf(
                    StudioChatItem(
                        isUser = false,
                        message = "Created project **${created.name}** (`${created.packageName}`) with starter Gradle, Compose, Material 3, and GitHub Actions workflows."
                    )
                ),
                snackbarMessage = "Created ${created.name}"
            )
        }
    }

    fun switchProject(projectId: String) {
        val switched = vfs.setActiveProject(projectId) ?: return
        refreshAllState()
        _uiState.update {
            it.copy(
                failedTurnContext = null,
                snackbarMessage = "Switched to ${switched.name}"
            )
        }
    }

    fun deleteProject(projectId: String) {
        if (vfs.deleteProject(projectId)) {
            refreshAllState()
            showMessage("Project deleted")
        } else {
            showMessage("At least one project must remain in the workspace.")
        }
    }

    fun openFileInEditor(path: String, jumpToFilesTab: Boolean = false) {
        val content = vfs.readFile(path) ?: return
        val diff = vfs.getLastDiff(path)
        _uiState.update { state ->
            state.copy(
                selectedFilePath = path,
                selectedFileContent = content,
                selectedFileDiff = diff,
                activeTab = if (jumpToFilesTab) StudioTabDestination.FILES else state.activeTab
            )
        }
    }

    fun saveManualFileEdit(path: String, updatedContent: String) {
        if (vfs.writeFile(path, updatedContent)) {
            vfs.createCommitSnapshot("Manual edit: ${path.substringAfterLast('/')}", listOf(path))
            refreshAllState()
            showMessage("Saved ${path.substringAfterLast('/')}")
        }
    }

    fun createNewVfsFile(relPath: String) {
        val clean = relPath.trim()
        if (clean.isEmpty()) return
        val starter = if (clean.endsWith(".kt")) {
            val pkg = vfs.getActiveProject().packageName
            "package $pkg\n\n"
        } else ""
        if (vfs.writeFile(clean, starter)) {
            refreshAllState()
            openFileInEditor(clean)
            showMessage("Created $clean")
        }
    }

    fun deleteVfsFile(relPath: String) {
        if (vfs.deleteFile(relPath)) {
            refreshAllState()
            showMessage("Deleted ${relPath.substringAfterLast('/')}")
        }
    }

    fun restoreCommit(commitId: String) {
        if (vfs.restoreCommit(commitId)) {
            refreshAllState()
            showMessage("Restored workspace to $commitId")
        }
    }

    fun undoLastTurn() {
        val restored = vfs.undoLastTurn()
        if (restored != null) {
            refreshAllState()
            showMessage("Undid turn -> restored $restored")
        } else {
            showMessage("Nothing to undo yet.")
        }
    }

    // ── Studio Agent Dual-Loop Execution ──────────────────────────────────────

    fun toggleNoReasoning() {
        val next = !_uiState.value.noReasoningEnabled
        aiRouter.setNoReasoningEnabled(next)
        _uiState.update { it.copy(noReasoningEnabled = next) }
    }

    fun sendPrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _uiState.value.liveActivity.isRunning) return

        _uiState.update { state ->
            state.copy(
                chatItems = state.chatItems + StudioChatItem(isUser = true, message = clean),
                liveActionPills = emptyList(),
                failedTurnContext = null
            )
        }
        launchAgentExecution(userPrompt = clean, resumeContext = null)
    }

    fun continuePausedTurn() {
        val ctx = _uiState.value.failedTurnContext ?: return
        if (_uiState.value.liveActivity.isRunning) return
        _uiState.update { it.copy(failedTurnContext = null, liveActionPills = emptyList()) }
        launchAgentExecution(userPrompt = ctx.originalUserPrompt, resumeContext = ctx)
    }

    fun stopActiveAgent() {
        activeAgentJob?.cancel()
    }

    fun healBuildErrorWithArchitect() {
        val errorSummary = _uiState.value.buildState.compilerErrorSummary ?: return
        if (_uiState.value.liveActivity.isRunning) return

        _uiState.update { state ->
            state.copy(
                activeTab = StudioTabDestination.STUDIO,
                chatItems = state.chatItems + StudioChatItem(
                    isUser = true,
                    message = "Auto-heal build error:\n${errorSummary.take(400)}"
                ),
                liveActionPills = emptyList(),
                failedTurnContext = null
            )
        }

        activeAgentJob = viewModelScope.launch {
            val result = orchestrator.healCompilerError(
                compilerErrorSummary = errorSummary,
                onActivityUpdate = { act -> _uiState.update { it.copy(liveActivity = act) } },
                onActionPill = { pill -> _uiState.update { it.copy(liveActionPills = it.liveActionPills + pill) } }
            )
            finishAgentTurn(result)
        }
    }

    private fun launchAgentExecution(userPrompt: String, resumeContext: FailedTurnContext?) {
        activeAgentJob = viewModelScope.launch {
            val result = orchestrator.runUserTurn(
                userPrompt = userPrompt,
                resumeContext = resumeContext,
                onActivityUpdate = { act -> _uiState.update { it.copy(liveActivity = act) } },
                onActionPill = { pill -> _uiState.update { it.copy(liveActionPills = it.liveActionPills + pill) } }
            )
            finishAgentTurn(result)
        }
    }

    private fun finishAgentTurn(result: AgentOrchestrator.TurnExecutionResult) {
        refreshAllState()
        _uiState.update { state ->
            state.copy(
                chatItems = state.chatItems + StudioChatItem(
                    isUser = false,
                    message = result.finalMessage,
                    actions = result.actionPills,
                    modelBadge = result.lastModelBadge,
                    tier = result.lastTier,
                    commitId = result.commitId
                ),
                liveActionPills = emptyList(),
                failedTurnContext = result.failedContext
            )
        }
    }

    // ── Dual APK Build Engine (Cloud GitHub Actions + On-Device Local) ────────

    fun setBuildMode(mode: BuildMode) {
        _uiState.update { it.copy(buildState = it.buildState.copy(mode = mode)) }
    }

    fun startApkBuild(modeOverride: BuildMode? = null, jumpToBuildTab: Boolean = true) {
        val targetMode = modeOverride ?: _uiState.value.buildState.mode
        activeBuildJob?.cancel()
        _uiState.update { state ->
            state.copy(
                activeTab = if (jumpToBuildTab) StudioTabDestination.BUILD else state.activeTab,
                buildState = state.buildState.copy(mode = targetMode, compilerErrorSummary = null)
            )
        }

        activeBuildJob = viewModelScope.launch {
            when (targetMode) {
                BuildMode.GITHUB_CLOUD -> {
                    githubBuilder.runCloudBuild { nextState ->
                        _uiState.update { it.copy(buildState = nextState) }
                    }
                }
                BuildMode.ON_DEVICE_LOCAL -> {
                    localBuilder.runLocalBuild { nextState ->
                        _uiState.update { it.copy(buildState = nextState) }
                    }
                }
            }
            refreshAllState()
        }
    }

    fun installBuiltApk() {
        val apkPath = _uiState.value.buildState.outputApkPath
        if (apkPath.isNullOrBlank()) {
            showMessage("No compiled APK available yet.")
            return
        }
        ApkInstallerHelper.launchInstallApk(appCtx, File(apkPath))
            .onFailure { err -> showMessage(err.message ?: "Could not launch PackageInstaller") }
    }

    fun ensureLocalKeystore() {
        localBuilder.ensureLocalKeystore()
            .onSuccess {
                refreshAllState()
                showMessage("Local PKCS12 signing keystore ready")
            }
            .onFailure { showMessage("Keystore error: ${it.message}") }
    }

    // ── Models, Providers & GitHub Settings ───────────────────────────────────

    fun updateProvider(
        kind: ProviderKind,
        enabled: Boolean? = null,
        baseUrl: String? = null,
        modelId: String? = null,
        apiKey: String? = null
    ) {
        aiRouter.saveProviderConfig(kind, enabled, baseUrl, modelId, apiKey)
        refreshAllState()
    }

    fun fetchModels(kind: ProviderKind) {
        if (_uiState.value.fetchingModelsProviderId != null) return
        _uiState.update { it.copy(fetchingModelsProviderId = kind.id) }
        viewModelScope.launch {
            val res = aiRouter.fetchModelsForProvider(kind)
            _uiState.update { it.copy(fetchingModelsProviderId = null) }
            res.onSuccess { list ->
                refreshAllState()
                showMessage("Fetched ${list.size} model(s) from ${kind.displayName}")
            }.onFailure { err ->
                showMessage("Fetch failed (${kind.displayName}): ${err.message}")
            }
        }
    }

    fun updateTierRouting(config: TierRoutingConfig) {
        aiRouter.updateTierRouting(config)
        refreshAllState()
    }

    fun resetFreeReliabilityScores() {
        FreeAiReliabilityRouter.resetMetrics(appCtx)
        refreshAllState()
        showMessage("Reset adaptive Bayesian/EWMA reliability scores")
    }

    fun saveAndVerifyGitHub(pat: String?, repoName: String, branch: String) {
        githubBuilder.saveSettings(pat?.takeIf { it.isNotBlank() }, repoName, branch)
        viewModelScope.launch {
            githubBuilder.verifyConnectionAndKeystore()
                .onSuccess { conn ->
                    _uiState.update { it.copy(gitHubState = conn, snackbarMessage = conn.statusMessage) }
                }
                .onFailure { err ->
                    refreshAllState()
                    showMessage("GitHub verify failed: ${err.message}")
                }
        }
    }

    fun disconnectGitHub() {
        githubBuilder.clearPat()
        refreshAllState()
        showMessage("Removed GitHub PAT from Android Keystore")
    }

    fun triggerPersistentKeystoreWorkflow() {
        if (_uiState.value.isSettingUpKeystore) return
        _uiState.update { it.copy(isSettingUpKeystore = true) }
        viewModelScope.launch {
            val logs = mutableListOf<String>()
            val result = githubBuilder.setupPersistentKeystore { line ->
                logs.add(line)
                _uiState.update { s ->
                    s.copy(buildState = s.buildState.copy(logs = s.buildState.logs + "[Keystore] $line"))
                }
            }
            _uiState.update { it.copy(isSettingUpKeystore = false) }
            result.onSuccess { msg -> showMessage(msg) }
                .onFailure { err -> showMessage("Keystore setup failed: ${err.message}") }
        }
    }

    fun getVfsFilesSnapshot(): Map<String, String> = vfs.readAllFilesMap()
}
