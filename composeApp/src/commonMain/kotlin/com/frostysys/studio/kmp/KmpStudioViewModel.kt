package com.frostysys.studio.kmp

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KmpStudioUiState(
    val activeTab: StudioTabDestination = StudioTabDestination.STUDIO,
    val darkTheme: Boolean = true,
    val projects: List<StudioProjectMeta> = emptyList(),
    val activeProject: StudioProjectMeta? = null,
    val files: List<VfsFileEntry> = emptyList(),
    val selectedFilePath: String? = null,
    val selectedFileContent: String = "",
    val selectedFileDiff: String? = null,
    val commits: List<VfsCommitSnapshot> = emptyList(),
    val historyCommits: List<ArchivedHistoryCommit> = emptyList(),
    val compactedMemoryBullets: String? = null,
    val chatItems: List<StudioChatItem> = emptyList(),
    val liveActivity: AgentLiveActivity = AgentLiveActivity(),
    val liveActionPills: List<AgentActionPill> = emptyList(),
    val failedTurnContext: FailedTurnContext? = null,
    val noReasoningEnabled: Boolean = false,
    val buildState: CloudApkBuildState = CloudApkBuildState(),
    val gitHubState: KmpGitHubConnectionState = KmpGitHubConnectionState(),
    val providers: List<ProviderConfig> = emptyList(),
    val tierRouting: TierRoutingConfig = TierRoutingConfig(),
    val fetchingModelsProviderId: String? = null,
    val snackbarMessage: String? = null
)

class KmpStudioController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val vfs = KmpVirtualFileSystem()
    private val aiRouter = KmpAiRouter()
    private val orchestrator = KmpAgentOrchestrator(vfs, aiRouter)
    private val githubBuilder = KmpGitHubActionsBuilder(vfs)

    private var activeAgentJob: Job? = null
    private var activeBuildJob: Job? = null

    private val _uiState = MutableStateFlow(KmpStudioUiState())
    val uiState: StateFlow<KmpStudioUiState> = _uiState.asStateFlow()

    init {
        refreshAllState()
        _uiState.update { s ->
            val projName = s.activeProject?.name ?: "MyAiAndroidApp"
            s.copy(
                chatItems = listOf(
                    StudioChatItem(
                        id = "welcome",
                        isUser = false,
                        message = "Workspace $projName is ready. Describe an Android screen or feature to build."
                    )
                )
            )
        }
    }

    fun refreshAllState() {
        val activeProj = vfs.getActiveProject()
        val files = vfs.listFiles()
        val selected = _uiState.value.selectedFilePath
            ?.takeIf { p -> files.any { it.path == p } }
            ?: files.firstOrNull { it.path.endsWith("MainScreen.kt") }?.path
            ?: files.firstOrNull()?.path
        val content = selected?.let { vfs.readFile(it) }.orEmpty()
        val diff = selected?.let { vfs.getLastDiff(it) }

        _uiState.update { s ->
            s.copy(
                projects = vfs.listProjects(),
                activeProject = activeProj,
                files = files,
                selectedFilePath = selected,
                selectedFileContent = content,
                selectedFileDiff = diff,
                commits = vfs.listCommits(),
                historyCommits = vfs.listHistoryCommits(),
                noReasoningEnabled = aiRouter.isNoReasoningEnabled(),
                providers = aiRouter.getAllProviderConfigs(),
                tierRouting = aiRouter.getTierRouting(),
                gitHubState = githubBuilder.getConnectionState()
            )
        }
    }

    fun selectTab(tab: StudioTabDestination) {
        _uiState.update { it.copy(activeTab = tab) }
        refreshAllState()
    }

    fun toggleDarkTheme() {
        _uiState.update { it.copy(darkTheme = !it.darkTheme) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun createNewProject(appName: String, packageName: String) {
        val created = vfs.createProject(appName, packageName)
        refreshAllState()
        _uiState.update { s ->
            s.copy(
                failedTurnContext = null,
                compactedMemoryBullets = null,
                buildState = CloudApkBuildState(),
                chatItems = listOf(
                    StudioChatItem("welcome_${kmpNowMillis()}", false, "Created ${created.name} (${created.packageName}).")
                ),
                snackbarMessage = "Created ${created.name}"
            )
        }
    }

    fun switchProject(projectId: String) {
        val switched = vfs.setActiveProject(projectId) ?: return
        refreshAllState()
        _uiState.update {
            it.copy(failedTurnContext = null, compactedMemoryBullets = null, snackbarMessage = "Switched to ${switched.name}")
        }
    }

    fun deleteProject(projectId: String) {
        if (vfs.deleteProject(projectId)) {
            refreshAllState()
            showMessage("Project deleted")
        } else {
            showMessage("At least one project must remain.")
        }
    }

    fun openFileInEditor(path: String, jumpToFiles: Boolean = false) {
        val content = vfs.readFile(path) ?: return
        val diff = vfs.getLastDiff(path)
        _uiState.update { s ->
            s.copy(
                selectedFilePath = path,
                selectedFileContent = content,
                selectedFileDiff = diff,
                activeTab = if (jumpToFiles) StudioTabDestination.FILES else s.activeTab
            )
        }
    }

    fun saveManualFileEdit(path: String, content: String) {
        if (vfs.writeFile(path, content)) {
            vfs.createCommitSnapshot("Manual edit: ${path.substringAfterLast('/')}", listOf(path))
            refreshAllState()
            showMessage("Saved ${path.substringAfterLast('/')}")
        }
    }

    fun createNewVfsFile(relPath: String) {
        val clean = relPath.trim()
        if (clean.isEmpty()) return
        val starter = if (clean.endsWith(".kt")) "package ${vfs.getActiveProject().packageName}\n\n" else ""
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
            showMessage("Restored $commitId")
        }
    }

    fun undoLastTurn() {
        val restored = vfs.undoLastTurn()
        if (restored != null) {
            refreshAllState()
            showMessage("Restored $restored")
        } else {
            showMessage("Nothing to undo.")
        }
    }

    fun revertPatchAction(chatItemId: String, pillId: String) {
        val item = _uiState.value.chatItems.firstOrNull { it.id == chatItemId } ?: return
        val pill = item.actions.firstOrNull { it.id == pillId } ?: return
        val path = pill.targetPath ?: return
        val original = pill.matchedOriginal ?: return
        val replacement = pill.appliedReplacement ?: return
        val outcome = vfs.revertPatch(path, replacement, original)
        if (outcome.success) {
            vfs.createCommitSnapshot("Revert patch: ${path.substringAfterLast('/')}", listOf(path))
            _uiState.update { s ->
                s.copy(
                    chatItems = s.chatItems.map { chat ->
                        if (chat.id != chatItemId) chat
                        else chat.copy(actions = chat.actions.map { p -> if (p.id == pillId) p.copy(reverted = true) else p })
                    }
                )
            }
            refreshAllState()
            showMessage("Reverted patch on ${path.substringAfterLast('/')}")
        } else {
            showMessage("Could not revert: file changed since patch.")
        }
    }

    fun toggleNoReasoning() {
        val next = !_uiState.value.noReasoningEnabled
        aiRouter.setNoReasoningEnabled(next)
        _uiState.update { it.copy(noReasoningEnabled = next) }
    }

    fun sendPrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty() || _uiState.value.liveActivity.isRunning) return

        if (clean.equals("/commits", ignoreCase = true) || clean.startsWith("/commit ", ignoreCase = true)) {
            val targetId = if (clean.equals("/commits", ignoreCase = true)) "list" else clean.substringAfter(" ").trim().ifBlank { "list" }
            val verbatim = vfs.readCommitVerbatim(targetId)
            _uiState.update { s ->
                s.copy(
                    chatItems = s.chatItems +
                        StudioChatItem("u_${kmpNowMillis()}", true, clean) +
                        StudioChatItem("c_${kmpNowMillis() + 1}", false, verbatim, modelBadge = "Commits")
                )
            }
            return
        }

        _uiState.update { s ->
            s.copy(
                chatItems = s.chatItems + StudioChatItem("u_${kmpNowMillis()}", true, clean),
                liveActionPills = emptyList(),
                failedTurnContext = null
            )
        }
        launchAgent(clean, null, null)
    }

    fun continuePausedTurn(overrideProviderId: String? = null) {
        val ctx = _uiState.value.failedTurnContext ?: return
        if (_uiState.value.liveActivity.isRunning) return
        _uiState.update { it.copy(failedTurnContext = null, liveActionPills = emptyList()) }
        launchAgent(ctx.originalUserPrompt, ctx, overrideProviderId)
    }

    fun retryPausedTurnWithModel(overrideProviderId: String) {
        val ctx = _uiState.value.failedTurnContext ?: return
        if (_uiState.value.liveActivity.isRunning) return
        _uiState.update { it.copy(failedTurnContext = null, liveActionPills = emptyList()) }
        launchAgent(ctx.originalUserPrompt, null, overrideProviderId)
    }

    fun stopActiveAgent() {
        activeAgentJob?.cancel()
        _uiState.update { it.copy(liveActivity = AgentLiveActivity(isRunning = false)) }
    }

    fun healBuildErrorWithArchitect() {
        val err = _uiState.value.buildState.compilerErrorSummary ?: return
        selectTab(StudioTabDestination.STUDIO)
        sendPrompt("Fix these Kotlin/Android compiler errors surgically:\n${err.take(1600)}")
    }

    private fun launchAgent(prompt: String, resume: FailedTurnContext?, overrideProviderId: String?) {
        activeAgentJob = scope.launch {
            val res = orchestrator.runUserTurn(
                userPrompt = prompt,
                openFilePath = _uiState.value.selectedFilePath,
                compactedMemoryBullets = _uiState.value.compactedMemoryBullets,
                resumeContext = resume,
                overrideProviderId = overrideProviderId,
                onActivityUpdate = { act -> _uiState.update { it.copy(liveActivity = act) } },
                onActionPill = { pill -> _uiState.update { it.copy(liveActionPills = it.liveActionPills + pill) } }
            )
            refreshAllState()
            _uiState.update { s ->
                s.copy(
                    chatItems = s.chatItems + StudioChatItem(
                        id = "a_${kmpNowMillis()}",
                        isUser = false,
                        message = res.finalMessage,
                        actions = res.actionPills,
                        modelBadge = res.lastModelBadge,
                        tier = res.lastTier,
                        commitId = res.commitId
                    ),
                    liveActionPills = emptyList(),
                    failedTurnContext = res.failedContext
                )
            }
            val snapshotItems = _uiState.value.chatItems
            scope.launch {
                val compacted = orchestrator.maybeCompactChatHistory(snapshotItems)
                if (compacted != null) {
                    val (kept, bullets) = compacted
                    _uiState.update { s ->
                        s.copy(
                            chatItems = kept,
                            compactedMemoryBullets = listOfNotNull(s.compactedMemoryBullets, bullets).joinToString("\n"),
                            historyCommits = vfs.listHistoryCommits()
                        )
                    }
                }
            }
        }
    }

    fun startCloudApkBuild(jumpToBuildTab: Boolean = true) {
        activeBuildJob?.cancel()
        _uiState.update { s ->
            s.copy(
                activeTab = if (jumpToBuildTab) StudioTabDestination.BUILD else s.activeTab,
                buildState = CloudApkBuildState()
            )
        }
        activeBuildJob = scope.launch {
            githubBuilder.runCloudBuild { next ->
                _uiState.update { it.copy(buildState = next) }
            }
            refreshAllState()
        }
    }

    fun updateProvider(
        kind: ProviderKind,
        enabled: Boolean? = null,
        baseUrl: String? = null,
        modelId: String? = null,
        apiKey: String? = null,
        tierOverride: ModelSmartnessTier? = null,
        clearTierOverride: Boolean = false
    ) {
        aiRouter.saveProviderConfig(kind, enabled, baseUrl, modelId, apiKey, tierOverride, clearTierOverride)
        refreshAllState()
    }

    fun fetchModels(kind: ProviderKind) {
        if (_uiState.value.fetchingModelsProviderId != null) return
        _uiState.update { it.copy(fetchingModelsProviderId = kind.id) }
        scope.launch {
            val res = aiRouter.fetchModelsForProvider(kind)
            _uiState.update { it.copy(fetchingModelsProviderId = null) }
            res.onSuccess { list ->
                refreshAllState()
                showMessage("Fetched ${list.size} model(s) from ${kind.displayName}")
            }.onFailure { err ->
                showMessage("Fetch failed: ${err.message}")
            }
        }
    }

    fun updateTierRouting(config: TierRoutingConfig) {
        aiRouter.updateTierRouting(config)
        refreshAllState()
    }

    fun resetFreeReliabilityScores() {
        aiRouter.resetReliabilityMetrics()
        refreshAllState()
        showMessage("Reliability scores reset")
    }

    fun saveAndVerifyGitHub(pat: String?, repoName: String, branch: String) {
        githubBuilder.saveSettings(pat?.takeIf { it.isNotBlank() }, repoName, branch)
        scope.launch {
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
        showMessage("GitHub PAT removed")
    }

    fun getVfsFilesSnapshot(): Map<String, String> = vfs.readAllFilesMap()
}
