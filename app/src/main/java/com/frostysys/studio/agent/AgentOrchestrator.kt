package com.frostysys.studio.agent

import com.frostysys.studio.ai.AiCompletionResult
import com.frostysys.studio.ai.AiRouter
import com.frostysys.studio.ai.ChatTurnMessage
import com.frostysys.studio.ai.ModelSmartnessTier
import com.frostysys.studio.vfs.VirtualFileSystem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.UUID

enum class ToolActionType {
    PLAN,
    FILE_READ,
    FILE_WRITE,
    FILE_PATCH,
    FILE_MOVE,
    FILE_COPY,
    FILE_DELETE,
    HISTORY_READ,
    WEB_OPEN,
    SPAWN_AGENT
}

data class AgentActionPill(
    val id: String = UUID.randomUUID().toString(),
    val type: ToolActionType,
    val title: String,
    val targetPath: String? = null,
    val detail: String = "",
    val success: Boolean = true,
    val tier: ModelSmartnessTier = ModelSmartnessTier.ARCHITECT,
    val linesAdded: Int = 0,
    val linesRemoved: Int = 0,
    val matchedOriginal: String? = null,
    val appliedReplacement: String? = null,
    val reverted: Boolean = false
)

data class StudioChatItem(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val message: String,
    val actions: List<AgentActionPill> = emptyList(),
    val modelBadge: String = "",
    val tier: ModelSmartnessTier? = null,
    val commitId: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class AgentLiveActivity(
    val isRunning: Boolean = false,
    val currentMicroTask: String = "",
    val activeStep: Int = 0,
    val maxSteps: Int = 12,
    val activeTier: ModelSmartnessTier = ModelSmartnessTier.ARCHITECT,
    val activeModelName: String = "",
    val tokensPerSecond: Double = 0.0,
    val activeSubAgentsCount: Int = 0
)

/**
 * Preserved across Stop, timeout, 6-chunk cutoff, or HTTP error so the user can inspect partial output
 * and tap Continue or Retry with Model on the same or any other model seamlessly.
 */
data class FailedTurnContext(
    val originalUserPrompt: String,
    val failedModelId: String,
    val agentSteps: List<ChatTurnMessage>,
    val partialAssistantOutput: String,
    val completedOuterSteps: Int,
    val errorReason: String
)

/**
 * XML-Stabilized PatchForge Dual-Loop Orchestrator:
 * - Inner Continuation Loop (up to 6 chunks) on truncated XML / finish_reason=="length"
 * - Outer Micro-Step Loop (up to 12 steps) applying VFS tools + SSRF-guarded web_open + per-file-locked parallel sub-agents
 * - Pre-turn VFS snapshots for exact 1-tap Undo Turn
 * - Cross-model FailedTurnContext recovery + background context compaction
 */
class AgentOrchestrator(
    private val vfs: VirtualFileSystem,
    private val aiRouter: AiRouter
) {
    companion object {
        const val MAX_OUTER_STEPS = 12
        const val MAX_INNER_CHUNKS = 6
        const val COMPACTION_MESSAGE_THRESHOLD = 10
        const val COMPACTION_CHAR_THRESHOLD = 14_000
        const val COMPACTION_KEEP_RECENT = 4

        val NATIVE_ANDROID_ARCHITECT_SYSTEM_PROMPT = """
You are an expert Native Android Architect (Kotlin + Jetpack Compose + Material 3 Expressive) inside a mobile IDE.
The project is pre-initialized with a working Android Gradle + Jetpack Compose + Material 3 starter template.
By default, you ONLY receive the file tree (not file contents).

QUALITY & MICRO-TASKING RULES:
- Keep every response focused so output quality stays high and never truncates.
- Write or patch at most ONE file (<= 180 lines) per turn yourself. For multi-file tasks, emit <spawn_agent> tags (one per target_file) OR complete one file now and continue remaining files on the next step.
- Build all UIs with Material 3 Expressive components (MaterialTheme, TopAppBar, NavigationBar, ElevatedCard, FloatingActionButton, dynamic colors, spring animations, proper insets).
- Never guess existing file contents; always call <file_read> before using <file_patch>.

OUTPUT PROTOCOL (STRICT XML TAGS — NO MARKDOWN FENCES):
Write raw unescaped code inside <file_write>, <search>, and <replace> (NEVER HTML-escape <, >, or &).

1. READ FILE (max 500 lines):
   <file_read path="app/src/main/java/com/example/aiapp/MainActivity.kt" />
   <file_read path="path/to/LargeFile.kt" start="1" end="500" />
2. CREATE OR WRITE SINGLE FILE:
   <file_write path="app/src/main/java/com/example/aiapp/ui/FeatureScreen.kt">
   raw Kotlin code
   </file_write>
3. SURGICAL PATCH (mandatory for existing files):
   <file_patch path="app/src/main/java/com/example/aiapp/MainActivity.kt">
   <search>
   exact existing lines from <file_read>
   </search>
   <replace>
   updated replacement lines
   </replace>
   </file_patch>
4. FILE OPS, HISTORY & WEB RECALL:
   <file_move from="old/Path.kt" to="new/Path.kt" />
   <file_copy from="src/Path.kt" to="dst/Path.kt" />
   <file_delete path="unused/Path.kt" />
   <history_read commit="commit-1" />
   <web_open url="https://example.com/docs" start="1" end="300" />
5. PARALLEL SUB-AGENT (isolated single-file work):
   <spawn_agent id="w1" tier="WORKER" target_file="app/src/main/java/com/example/aiapp/ui/Theme.kt">
   Complete instructions for this single file only. Output only <file_write> and <message>.
   </spawn_agent>
6. USER SUMMARY (always end every turn with this):
   <message>
   Brief summary of what you inspected, built, or patched.
   </message>
        """.trimIndent()
    }

    data class TurnExecutionResult(
        val finalMessage: String,
        val actionPills: List<AgentActionPill>,
        val lastModelBadge: String,
        val lastTier: ModelSmartnessTier,
        val commitId: String?,
        val failedContext: FailedTurnContext? = null
    )

    suspend fun runUserTurn(
        userPrompt: String,
        openFilePath: String? = null,
        compactedMemoryBullets: String? = null,
        resumeContext: FailedTurnContext? = null,
        overrideProviderId: String? = null,
        onActivityUpdate: (AgentLiveActivity) -> Unit,
        onActionPill: (AgentActionPill) -> Unit
    ): TurnExecutionResult = withContext(Dispatchers.IO) {
        val originalPrompt = resumeContext?.originalUserPrompt ?: userPrompt
        val conversation = mutableListOf<ChatTurnMessage>()

        // Ensure a baseline snapshot exists before editing so Undo Turn restores exact pre-turn state
        if (resumeContext == null && vfs.listCommits().isEmpty()) {
            vfs.createCommitSnapshot("Pre-turn baseline", emptyList())
        }

        if (resumeContext != null && resumeContext.agentSteps.isNotEmpty()) {
            conversation.addAll(resumeContext.agentSteps)
        } else {
            val sysText = if (!compactedMemoryBullets.isNullOrBlank()) {
                "$NATIVE_ANDROID_ARCHITECT_SYSTEM_PROMPT\n\nARCHIVED CONVERSATION SUMMARY (recall verbatim via <history_read commit=\"list\" />):\n$compactedMemoryBullets"
            } else {
                NATIVE_ANDROID_ARCHITECT_SYSTEM_PROMPT
            }
            conversation.add(ChatTurnMessage("system", sysText))
            conversation.add(
                ChatTurnMessage(
                    role = "user",
                    content = buildString {
                        appendLine("CURRENT WORKSPACE FILE TREE:")
                        appendLine(vfs.buildFileTreeSummary(openFilePath))
                        appendLine()
                        appendLine("USER REQUEST:")
                        appendLine(originalPrompt)
                    }
                )
            )
        }

        val collectedPills = mutableListOf<AgentActionPill>()
        val changedFiles = linkedSetOf<String>()
        var lastMessage = ""
        var lastModelBadge = resumeContext?.failedModelId.orEmpty()
        var lastTier = ModelSmartnessTier.ARCHITECT
        var currentStep = resumeContext?.completedOuterSteps ?: 0
        var partialCarryover = resumeContext?.partialAssistantOutput.orEmpty()
        var latestPartialForRecovery = partialCarryover

        try {
            while (currentStep < MAX_OUTER_STEPS) {
                ensureActive()
                currentStep++
                val stepTier = if (currentStep == 1) ModelSmartnessTier.ARCHITECT else ModelSmartnessTier.BUILDER
                lastTier = stepTier

                onActivityUpdate(
                    AgentLiveActivity(
                        isRunning = true,
                        currentMicroTask = if (currentStep == 1) "Planning micro-steps..." else "Executing step $currentStep...",
                        activeStep = currentStep,
                        maxSteps = MAX_OUTER_STEPS,
                        activeTier = stepTier,
                        activeModelName = lastModelBadge
                    )
                )

                val (fullOutput, completionMeta, stillTruncated) = callWithInnerContinuationLoop(
                    baseMessages = conversation,
                    initialPartial = partialCarryover,
                    originalUserPrompt = originalPrompt,
                    tier = stepTier,
                    stepIndex = currentStep,
                    overrideProviderId = overrideProviderId,
                    onPartialProgress = { latestPartialForRecovery = it },
                    onActivityUpdate = onActivityUpdate
                )
                partialCarryover = ""
                latestPartialForRecovery = fullOutput
                lastModelBadge = "${completionMeta.providerName} · ${completionMeta.modelId.substringAfterLast('/')}"

                if (stillTruncated) {
                    onActivityUpdate(AgentLiveActivity(isRunning = false))
                    val ctx = FailedTurnContext(
                        originalUserPrompt = originalPrompt,
                        failedModelId = lastModelBadge,
                        agentSteps = conversation.toList(),
                        partialAssistantOutput = fullOutput,
                        completedOuterSteps = (currentStep - 1).coerceAtLeast(0),
                        errorReason = "Reached $MAX_INNER_CHUNKS continuation chunks with incomplete output."
                    )
                    return@withContext TurnExecutionResult(
                        finalMessage = "Output reached the 6-chunk cutoff. Tap Continue or switch models to finish.",
                        actionPills = collectedPills,
                        lastModelBadge = lastModelBadge,
                        lastTier = lastTier,
                        commitId = null,
                        failedContext = ctx
                    )
                }

                conversation.add(ChatTurnMessage("assistant", fullOutput))

                val parsed = XmlProtocolParser.parse(fullOutput)
                if (parsed.userMessages.isNotEmpty()) {
                    lastMessage = parsed.userMessages.last()
                }

                if (!parsed.plan.isNullOrBlank()) {
                    val planPill = AgentActionPill(
                        type = ToolActionType.PLAN,
                        title = "Plan",
                        detail = parsed.plan.take(400),
                        success = true,
                        tier = stepTier
                    )
                    collectedPills.add(planPill)
                    onActionPill(planPill)
                }

                if (!parsed.hasExecutableTools) {
                    break
                }

                val toolResults = mutableListOf<String>()
                var needsAnotherLoop = false
                val spawnQueue = mutableListOf<XmlToolCommand.SpawnAgent>()

                for (cmd in parsed.commands) {
                    ensureActive()
                    when (cmd) {
                        is XmlToolCommand.Thought, is XmlToolCommand.Plan, is XmlToolCommand.UserMessage -> Unit
                        is XmlToolCommand.FileRead -> {
                            needsAnotherLoop = true
                            val content = vfs.readFileWindow(cmd.path, cmd.startLine, cmd.endLine)
                            val ok = !content.startsWith("ERROR:")
                            toolResults.add("READ ${cmd.path} (${cmd.startLine}-${cmd.endLine}):\n$content")
                            val pill = AgentActionPill(
                                type = ToolActionType.FILE_READ,
                                title = "Read ${cmd.path.substringAfterLast('/')}",
                                targetPath = cmd.path,
                                detail = "Lines ${cmd.startLine}–${cmd.endLine}",
                                success = ok,
                                tier = stepTier
                            )
                            collectedPills.add(pill)
                            onActionPill(pill)
                        }
                        is XmlToolCommand.HistoryRead -> {
                            needsAnotherLoop = true
                            val history = vfs.readCommitVerbatim(cmd.commitId)
                            toolResults.add("HISTORY ${cmd.commitId}:\n$history")
                            val pill = AgentActionPill(
                                type = ToolActionType.HISTORY_READ,
                                title = "History ${cmd.commitId}",
                                detail = history.take(180),
                                success = !history.startsWith("ERROR:"),
                                tier = stepTier
                            )
                            collectedPills.add(pill)
                            onActionPill(pill)
                        }
                        is XmlToolCommand.WebOpen -> {
                            needsAnotherLoop = true
                            val webRes = SafeWebPageReader.fetchPublicPageWindow(cmd.url, cmd.startLine, cmd.endLine)
                            val ok = webRes.isSuccess
                            val body = webRes.getOrElse { "ERROR: ${it.message}" }
                            toolResults.add("WEB_OPEN ${cmd.url}:\n$body")
                            val pill = AgentActionPill(
                                type = ToolActionType.WEB_OPEN,
                                title = "Web ${cmd.url.removePrefix("https://").removePrefix("http://").take(26)}",
                                detail = if (ok) "Lines ${cmd.startLine}–${cmd.endLine}" else body.take(140),
                                success = ok,
                                tier = stepTier
                            )
                            collectedPills.add(pill)
                            onActionPill(pill)
                        }
                        is XmlToolCommand.FileWrite -> {
                            val ok = vfs.writeFile(cmd.path, cmd.content)
                            if (ok) changedFiles.add(cmd.path)
                            val lines = cmd.content.lines().size
                            toolResults.add(
                                if (ok) "WRITE OK: ${cmd.path} ($lines lines)"
                                else "WRITE ERROR: Invalid path ${cmd.path}"
                            )
                            val pill = AgentActionPill(
                                type = ToolActionType.FILE_WRITE,
                                title = "Wrote ${cmd.path.substringAfterLast('/')}",
                                targetPath = cmd.path,
                                detail = "$lines lines",
                                success = ok,
                                tier = stepTier,
                                linesAdded = lines
                            )
                            collectedPills.add(pill)
                            onActionPill(pill)
                        }
                        is XmlToolCommand.FilePatch -> {
                            val outcome = vfs.patchFile(cmd.path, cmd.search, cmd.replace)
                            if (outcome.success) {
                                changedFiles.add(cmd.path)
                                toolResults.add("PATCH OK (${outcome.matchMode}, +${outcome.linesAdded}/-${outcome.linesRemoved}): ${cmd.path}")
                            } else {
                                needsAnotherLoop = true
                                toolResults.add("PATCH FAILED (${cmd.path}): ${outcome.errorMessage}")
                            }
                            val pill = AgentActionPill(
                                type = ToolActionType.FILE_PATCH,
                                title = "Patched ${cmd.path.substringAfterLast('/')}",
                                targetPath = cmd.path,
                                detail = if (outcome.success) outcome.diffPreview.take(400) else outcome.errorMessage.orEmpty(),
                                success = outcome.success,
                                tier = stepTier,
                                linesAdded = outcome.linesAdded,
                                linesRemoved = outcome.linesRemoved,
                                matchedOriginal = outcome.matchedOriginal.takeIf { outcome.success },
                                appliedReplacement = outcome.appliedReplacement.takeIf { outcome.success }
                            )
                            collectedPills.add(pill)
                            onActionPill(pill)
                        }
                        is XmlToolCommand.FileMove -> {
                            val ok = vfs.moveFile(cmd.from, cmd.to)
                            if (ok) changedFiles.add(cmd.to)
                            toolResults.add(if (ok) "MOVE OK: ${cmd.from} -> ${cmd.to}" else "MOVE ERROR: ${cmd.from}")
                            val pill = AgentActionPill(
                                type = ToolActionType.FILE_MOVE,
                                title = "Moved ${cmd.from.substringAfterLast('/')}",
                                targetPath = cmd.to,
                                detail = "-> ${cmd.to}",
                                success = ok,
                                tier = stepTier
                            )
                            collectedPills.add(pill)
                            onActionPill(pill)
                        }
                        is XmlToolCommand.FileCopy -> {
                            val ok = vfs.copyFile(cmd.from, cmd.to)
                            if (ok) changedFiles.add(cmd.to)
                            toolResults.add(if (ok) "COPY OK: ${cmd.from} -> ${cmd.to}" else "COPY ERROR: ${cmd.from}")
                            val pill = AgentActionPill(
                                type = ToolActionType.FILE_COPY,
                                title = "Copied ${cmd.from.substringAfterLast('/')}",
                                targetPath = cmd.to,
                                detail = "-> ${cmd.to}",
                                success = ok,
                                tier = stepTier
                            )
                            collectedPills.add(pill)
                            onActionPill(pill)
                        }
                        is XmlToolCommand.FileDelete -> {
                            val ok = vfs.deleteFile(cmd.path)
                            toolResults.add(if (ok) "DELETE OK: ${cmd.path}" else "DELETE ERROR: ${cmd.path}")
                            val pill = AgentActionPill(
                                type = ToolActionType.FILE_DELETE,
                                title = "Deleted ${cmd.path.substringAfterLast('/')}",
                                targetPath = cmd.path,
                                detail = cmd.path,
                                success = ok,
                                tier = stepTier
                            )
                            collectedPills.add(pill)
                            onActionPill(pill)
                        }
                        is XmlToolCommand.SpawnAgent -> {
                            spawnQueue.add(cmd)
                        }
                    }
                }

                // Execute parallel per-file-locked sub-agents!
                if (spawnQueue.isNotEmpty()) {
                    needsAnotherLoop = true
                    onActivityUpdate(
                        AgentLiveActivity(
                            isRunning = true,
                            currentMicroTask = "Running ${spawnQueue.size} worker sub-agent(s)...",
                            activeStep = currentStep,
                            maxSteps = MAX_OUTER_STEPS,
                            activeTier = ModelSmartnessTier.WORKER,
                            activeModelName = lastModelBadge,
                            activeSubAgentsCount = spawnQueue.size
                        )
                    )
                    val subResults = executePerFileLockedSubAgents(spawnQueue, overrideProviderId)
                    subResults.forEach { (agentCmd, summary, ok) ->
                        if (ok) changedFiles.add(agentCmd.targetFile)
                        toolResults.add("SUB-AGENT ${agentCmd.id} (${agentCmd.tier.badge} -> ${agentCmd.targetFile}): $summary")
                        val pill = AgentActionPill(
                            type = ToolActionType.SPAWN_AGENT,
                            title = "${agentCmd.tier.badge}: ${agentCmd.targetFile.substringAfterLast('/')}",
                            targetPath = agentCmd.targetFile,
                            detail = summary.take(180),
                            success = ok,
                            tier = agentCmd.tier
                        )
                        collectedPills.add(pill)
                        onActionPill(pill)
                    }
                }

                if (!needsAnotherLoop) {
                    break
                }

                // Feed TOOL EXECUTION RESULTS + updated file tree + reminder of user request
                conversation.add(
                    ChatTurnMessage(
                        role = "user",
                        content = buildString {
                            appendLine("TOOL EXECUTION RESULTS (Step $currentStep):")
                            toolResults.forEach { appendLine(it) }
                            appendLine()
                            appendLine("UPDATED WORKSPACE FILE TREE:")
                            appendLine(vfs.buildFileTreeSummary(openFilePath))
                            appendLine()
                            appendLine("REMINDER OF USER REQUEST:")
                            appendLine(originalPrompt)
                            appendLine()
                            appendLine("Continue the next micro-step (at most 1 file edit/patch or finish with <message> if complete).")
                        }
                    )
                )
            }

            val commitId = if (changedFiles.isNotEmpty()) {
                val snap = vfs.createCommitSnapshot(
                    message = originalPrompt.take(72),
                    changedFiles = changedFiles.toList()
                )
                snap.commitId
            } else null

            onActivityUpdate(AgentLiveActivity(isRunning = false))
            TurnExecutionResult(
                finalMessage = lastMessage.ifBlank {
                    if (changedFiles.isNotEmpty()) "Updated ${changedFiles.size} file(s)."
                    else "Done."
                },
                actionPills = collectedPills,
                lastModelBadge = lastModelBadge,
                lastTier = lastTier,
                commitId = commitId,
                failedContext = null
            )
        } catch (ce: CancellationException) {
            onActivityUpdate(AgentLiveActivity(isRunning = false))
            val ctx = FailedTurnContext(
                originalUserPrompt = originalPrompt,
                failedModelId = lastModelBadge.ifBlank { "Active Model" },
                agentSteps = conversation.toList(),
                partialAssistantOutput = latestPartialForRecovery,
                completedOuterSteps = (currentStep - 1).coerceAtLeast(0),
                errorReason = "Stopped by user."
            )
            TurnExecutionResult(
                finalMessage = "Generation stopped. Resume or retry with any model.",
                actionPills = collectedPills,
                lastModelBadge = lastModelBadge,
                lastTier = lastTier,
                commitId = null,
                failedContext = ctx
            )
        } catch (e: Exception) {
            onActivityUpdate(AgentLiveActivity(isRunning = false))
            val ctx = FailedTurnContext(
                originalUserPrompt = originalPrompt,
                failedModelId = lastModelBadge.ifBlank { "Active Model" },
                agentSteps = conversation.toList(),
                partialAssistantOutput = latestPartialForRecovery,
                completedOuterSteps = (currentStep - 1).coerceAtLeast(0),
                errorReason = e.message ?: "Model request failed"
            )
            TurnExecutionResult(
                finalMessage = "Request failed: ${e.message}. Continue or retry with another model.",
                actionPills = collectedPills,
                lastModelBadge = lastModelBadge,
                lastTier = lastTier,
                commitId = null,
                failedContext = ctx
            )
        }
    }

    /**
     * Feeds exact compiler errors (from GitHub Actions or LocalApkBuilder) straight to the ARCHITECT model
     * for automatic `<file_patch>` repair.
     */
    suspend fun healCompilerError(
        compilerErrorSummary: String,
        openFilePath: String? = null,
        onActivityUpdate: (AgentLiveActivity) -> Unit,
        onActionPill: (AgentActionPill) -> Unit
    ): TurnExecutionResult {
        val healPrompt = buildString {
            appendLine("AUTO-FIX COMPILER ERROR:")
            appendLine(compilerErrorSummary.take(2600))
            appendLine()
            appendLine("Inspect the failing file(s) using <file_read> and repair the error using <file_patch>.")
        }
        return runUserTurn(
            userPrompt = healPrompt,
            openFilePath = openFilePath,
            resumeContext = null,
            onActivityUpdate = onActivityUpdate,
            onActionPill = onActionPill
        )
    }

    /**
     * Background Context Compaction:
     * When chat reaches >= 10 messages (or > 4 messages & >= 14,000 chars), keeps 4 newest verbatim
     * and archives older messages into a verbatim history commit with <= 6 factual summary bullets.
     */
    suspend fun maybeCompactChatHistory(
        chatItems: List<StudioChatItem>
    ): Pair<List<StudioChatItem>, String>? = withContext(Dispatchers.IO) {
        val totalChars = chatItems.sumOf { it.message.length }
        val shouldCompact = chatItems.size >= COMPACTION_MESSAGE_THRESHOLD ||
            (chatItems.size > COMPACTION_KEEP_RECENT && totalChars >= COMPACTION_CHAR_THRESHOLD)
        if (!shouldCompact) return@withContext null

        val splitIndex = (chatItems.size - COMPACTION_KEEP_RECENT).coerceAtLeast(1)
        val toArchive = chatItems.subList(0, splitIndex)
        val keptRecent = chatItems.subList(splitIndex, chatItems.size)
        val pairs = toArchive.map { (if (it.isUser) "user" else "assistant") to it.message }
        val bullets = aiRouter.compactHistoryBullets(pairs)
        vfs.archiveHistoryCommit(summaryBullets = bullets, verbatimMessages = pairs)
        keptRecent to bullets
    }

    /**
     * Inner Continuation Loop (up to 6 chunks):
     * Quotes the last 900 chars of partialAssistantOutput and reminds the model of the original user request.
     */
    private suspend fun callWithInnerContinuationLoop(
        baseMessages: List<ChatTurnMessage>,
        initialPartial: String,
        originalUserPrompt: String,
        tier: ModelSmartnessTier,
        stepIndex: Int,
        overrideProviderId: String?,
        onPartialProgress: (String) -> Unit,
        onActivityUpdate: (AgentLiveActivity) -> Unit
    ): Triple<String, AiCompletionResult, Boolean> {
        var accumulated = initialPartial
        var lastResult: AiCompletionResult? = null
        var stillTruncated = false

        for (chunk in 1..MAX_INNER_CHUNKS) {
            val requestMessages = if (accumulated.isBlank()) {
                baseMessages
            } else {
                val tail = accumulated.takeLast(900)
                baseMessages + listOf(
                    ChatTurnMessage("assistant", accumulated),
                    ChatTurnMessage(
                        "user",
                        buildString {
                            appendLine("Your previous output stopped mid-response. Continue immediately from the exact character where you stopped without repeating finished tags.")
                            appendLine()
                            appendLine("LAST 900 CHARS:")
                            appendLine(tail)
                            appendLine()
                            appendLine("REMINDER OF USER REQUEST:")
                            appendLine(originalUserPrompt)
                        }
                    )
                )
            }

            val result = aiRouter.complete(
                messages = requestMessages,
                tier = tier,
                overrideProviderId = overrideProviderId
            )
            lastResult = result
            accumulated = if (accumulated.isBlank()) {
                result.text
            } else {
                XmlProtocolParser.stitchContinuation(accumulated, result.text)
            }
            onPartialProgress(accumulated)

            onActivityUpdate(
                AgentLiveActivity(
                    isRunning = true,
                    currentMicroTask = if (chunk == 1) "Step $stepIndex (${result.completionTokens} tok)"
                    else "Continuing chunk $chunk/$MAX_INNER_CHUNKS...",
                    activeStep = stepIndex,
                    maxSteps = MAX_OUTER_STEPS,
                    activeTier = tier,
                    activeModelName = "${result.providerName} · ${result.modelId.substringAfterLast('/')}",
                    tokensPerSecond = result.tokensPerSecond
                )
            )

            val truncated = XmlProtocolParser.isOutputTruncated(accumulated, result.finishReason)
            stillTruncated = truncated
            if (!truncated) {
                break
            }
        }
        return Triple(
            accumulated,
            lastResult ?: throw IllegalStateException("No completion returned"),
            stillTruncated
        )
    }

    /**
     * Per-File-Locked Parallel Sub-Agents:
     * Groups tasks by normalized `targetFile`. Distinct files run concurrently via `async`,
     * while multiple sub-agents targeting the same file run sequentially so they never corrupt each other.
     */
    private suspend fun executePerFileLockedSubAgents(
        agents: List<XmlToolCommand.SpawnAgent>,
        overrideProviderId: String?
    ): List<Triple<XmlToolCommand.SpawnAgent, String, Boolean>> = coroutineScope {
        val groupedByFile = agents.groupBy { vfs.normalizePath(it.targetFile) ?: it.targetFile.trim() }
        groupedByFile.values.map { sameFileQueue ->
            async(Dispatchers.IO) {
                sameFileQueue.map { agent ->
                    runSingleLockedSubAgent(agent, overrideProviderId)
                }
            }
        }.awaitAll().flatten()
    }

    private suspend fun runSingleLockedSubAgent(
        agent: XmlToolCommand.SpawnAgent,
        overrideProviderId: String?
    ): Triple<XmlToolCommand.SpawnAgent, String, Boolean> {
        return try {
            val cleanTarget = vfs.normalizePath(agent.targetFile)
                ?: return Triple(agent, "Blocked invalid target_file path", false)
            val existingWindow = vfs.readFile(cleanTarget)?.let {
                vfs.readFileWindow(cleanTarget, 1, VirtualFileSystem.MAX_AUTO_READ_LINES)
            }
            val symbolSummary = vfs.buildCompactSymbolSummary(excludePath = cleanTarget)

            val sysPrompt = """
You are a scoped single-file Android Kotlin/Compose sub-agent (${agent.tier.name}).
TARGET FILE LOCK: You may ONLY write or patch `$cleanTarget`.
Output raw unescaped Kotlin/XML inside <file_write path="$cleanTarget">...</file_write> (or <file_patch path="$cleanTarget">) and end with <message>...</message>.
Keep code clean, idiomatic Material 3 Expressive, and <= 180 lines.
            """.trimIndent()

            val userMsg = buildString {
                appendLine("TASK FOR $cleanTarget:")
                appendLine(agent.taskPrompt)
                if (existingWindow != null) {
                    appendLine()
                    appendLine("CURRENT CONTENT (<= 500 lines):")
                    appendLine(existingWindow)
                }
                if (symbolSummary.isNotBlank()) {
                    appendLine()
                    appendLine("RELATED PROJECT SYMBOLS (read-only):")
                    appendLine(symbolSummary)
                }
            }

            val completion = aiRouter.complete(
                messages = listOf(
                    ChatTurnMessage("system", sysPrompt),
                    ChatTurnMessage("user", userMsg)
                ),
                tier = agent.tier,
                overrideProviderId = overrideProviderId
            )
            val parsed = XmlProtocolParser.parse(completion.text)
            var applied = false
            var summary = parsed.userMessages.lastOrNull().orEmpty()

            for (cmd in parsed.commands) {
                when (cmd) {
                    is XmlToolCommand.FileWrite -> {
                        if (vfs.normalizePath(cmd.path) == cleanTarget) {
                            applied = vfs.writeFile(cleanTarget, cmd.content)
                            if (summary.isBlank()) summary = "Wrote ${cmd.content.lines().size} lines"
                        }
                    }
                    is XmlToolCommand.FilePatch -> {
                        if (vfs.normalizePath(cmd.path) == cleanTarget) {
                            val patchRes = vfs.patchFile(cleanTarget, cmd.search, cmd.replace)
                            applied = patchRes.success
                            if (summary.isBlank()) {
                                summary = if (applied) "+${patchRes.linesAdded}/-${patchRes.linesRemoved}"
                                else patchRes.errorMessage.orEmpty()
                            }
                        }
                    }
                    else -> Unit
                }
            }
            Triple(agent, summary.ifBlank { if (applied) "Completed" else "No edit emitted" }, applied)
        } catch (e: Exception) {
            Triple(agent, "Sub-agent error: ${e.message}", false)
        }
    }
}
