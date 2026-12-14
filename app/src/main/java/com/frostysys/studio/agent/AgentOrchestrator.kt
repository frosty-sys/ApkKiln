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
    FILE_DELETE,
    HISTORY_READ,
    SPAWN_AGENT
}

data class AgentActionPill(
    val id: String = UUID.randomUUID().toString(),
    val type: ToolActionType,
    val title: String,
    val targetPath: String? = null,
    val detail: String = "",
    val success: Boolean = true,
    val tier: ModelSmartnessTier = ModelSmartnessTier.ARCHITECT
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
 * Preserved across Stop, timeout, or rate limit so the user can tap Continue on the same
 * or any switched model seamlessly.
 */
data class FailedTurnContext(
    val originalUserPrompt: String,
    val agentSteps: List<ChatTurnMessage>,
    val partialAssistantOutput: String,
    val completedOuterSteps: Int,
    val errorReason: String
)

/**
 * XML-Stabilized PatchForge Dual-Loop Orchestrator:
 * - Inner Continuation Loop (up to 6 chunks) on truncated XML / finish_reason=="length"
 * - Outer Micro-Step Loop (up to 12 steps) applying VFS tools + parallel single-file-locked sub-agents
 * - Full FailedTurnContext recovery + automatic commit snapshot for Undo Turn
 */
class AgentOrchestrator(
    private val vfs: VirtualFileSystem,
    private val aiRouter: AiRouter
) {
    companion object {
        const val MAX_OUTER_STEPS = 12
        const val MAX_INNER_CHUNKS = 6

        val NATIVE_ANDROID_ARCHITECT_SYSTEM_PROMPT = """
You are an expert Native Android Architect (Kotlin + Jetpack Compose + Material 3 Expressive) inside a mobile IDE.
The project is pre-initialized with a working Android Gradle + Jetpack Compose + Material 3 starter template.
By default, you ONLY receive the file tree (not file contents).

QUALITY & MICRO-TASKING RULES (CRITICAL):
- Keep every response focused and compact so output quality stays high and never truncates.
- Write or patch at most ONE file per turn yourself. If multiple new files are needed, either emit <spawn_agent> tags (one per target_file) OR complete one file now and continue the remaining files in the next step.
- Design all generated Android apps using Material 3 Expressive components (MaterialTheme, TopAppBar, NavigationBar, ElevatedCard, FloatingActionButton, dynamic colors, smooth spring animations, proper padding/insets).
- Never guess existing file contents; always call <file_read> before using <file_patch>.

OUTPUT PROTOCOL (STRICT XML TAGS — NO MARKDOWN FENCES):
Write raw unescaped code inside <file_write>, <search>, and <replace> (do NOT escape <, >, or &).

1. READ FILE (max 500 lines):
   <file_read path="app/src/main/java/com/example/aiapp/MainActivity.kt" />
   <file_read path="path/to/LargeFile.kt" start="1" end="500" />

2. CREATE OR WRITE SINGLE FILE (< 180 lines):
   <file_write path="app/src/main/java/com/example/aiapp/ui/CounterScreen.kt">
   raw Kotlin code here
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

4. FILE OPS & HISTORY RECALL:
   <file_move from="old/Path.kt" to="new/Path.kt" />
   <file_delete path="unused/Path.kt" />
   <history_read commit="commit-1" />

5. DELEGATE ISOLATED SINGLE-FILE WORK TO SUB-AGENT:
   <spawn_agent id="w1" tier="WORKER" target_file="app/src/main/java/com/example/aiapp/ui/Theme.kt">
   Write Theme.kt with an expressive Material 3 color palette. Output only <file_write> and <message>.
   </spawn_agent>

6. USER SUMMARY (always end every turn with this):
   <message>
   Brief summary of the micro-step completed.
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
        resumeContext: FailedTurnContext? = null,
        onActivityUpdate: (AgentLiveActivity) -> Unit,
        onActionPill: (AgentActionPill) -> Unit
    ): TurnExecutionResult = withContext(Dispatchers.IO) {
        val originalPrompt = resumeContext?.originalUserPrompt ?: userPrompt
        val conversation = mutableListOf<ChatTurnMessage>()

        if (resumeContext != null && resumeContext.agentSteps.isNotEmpty()) {
            conversation.addAll(resumeContext.agentSteps)
        } else {
            conversation.add(ChatTurnMessage("system", NATIVE_ANDROID_ARCHITECT_SYSTEM_PROMPT))
            conversation.add(
                ChatTurnMessage(
                    role = "user",
                    content = buildString {
                        appendLine("CURRENT WORKSPACE FILE TREE:")
                        appendLine(vfs.buildFileTreeSummary())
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
        var lastModelBadge = ""
        var lastTier = ModelSmartnessTier.ARCHITECT
        var currentStep = resumeContext?.completedOuterSteps ?: 0
        var partialCarryover = resumeContext?.partialAssistantOutput.orEmpty()

        try {
            while (currentStep < MAX_OUTER_STEPS) {
                ensureActive()
                currentStep++
                val stepTier = if (currentStep == 1) ModelSmartnessTier.ARCHITECT else ModelSmartnessTier.BUILDER
                lastTier = stepTier

                onActivityUpdate(
                    AgentLiveActivity(
                        isRunning = true,
                        currentMicroTask = if (currentStep == 1) "Analyzing workspace & planning micro-steps..." else "Executing micro-step $currentStep...",
                        activeStep = currentStep,
                        maxSteps = MAX_OUTER_STEPS,
                        activeTier = stepTier,
                        activeModelName = lastModelBadge
                    )
                )

                val (fullOutput, completionMeta) = callWithInnerContinuationLoop(
                    baseMessages = conversation,
                    initialPartial = partialCarryover,
                    tier = stepTier,
                    stepIndex = currentStep,
                    onActivityUpdate = onActivityUpdate
                )
                partialCarryover = ""
                lastModelBadge = "${completionMeta.providerName} · ${completionMeta.modelId.substringAfterLast('/')}"

                conversation.add(ChatTurnMessage("assistant", fullOutput))

                val parsed = XmlProtocolParser.parse(fullOutput)
                if (parsed.userMessages.isNotEmpty()) {
                    lastMessage = parsed.userMessages.last()
                }

                if (!parsed.plan.isNullOrBlank()) {
                    val planPill = AgentActionPill(
                        type = ToolActionType.PLAN,
                        title = "Micro-Step Plan",
                        detail = parsed.plan.take(260),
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
                        is XmlToolCommand.Plan, is XmlToolCommand.UserMessage -> Unit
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
                                title = "Recalled ${cmd.commitId}",
                                detail = history.take(120),
                                success = !history.startsWith("ERROR:"),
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
                                tier = stepTier
                            )
                            collectedPills.add(pill)
                            onActionPill(pill)
                        }
                        is XmlToolCommand.FilePatch -> {
                            val outcome = vfs.patchFile(cmd.path, cmd.search, cmd.replace)
                            if (outcome.success) {
                                changedFiles.add(cmd.path)
                                toolResults.add("PATCH OK (${outcome.matchMode}): ${cmd.path}")
                            } else {
                                needsAnotherLoop = true
                                toolResults.add("PATCH FAILED (${cmd.path}): ${outcome.errorMessage}")
                            }
                            val pill = AgentActionPill(
                                type = ToolActionType.FILE_PATCH,
                                title = "Patched ${cmd.path.substringAfterLast('/')}",
                                targetPath = cmd.path,
                                detail = if (outcome.success) outcome.matchMode.name else outcome.errorMessage.orEmpty(),
                                success = outcome.success,
                                tier = stepTier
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

                // Execute parallel single-file-locked sub-agents!
                if (spawnQueue.isNotEmpty()) {
                    needsAnotherLoop = true
                    onActivityUpdate(
                        AgentLiveActivity(
                            isRunning = true,
                            currentMicroTask = "Running ${spawnQueue.size} single-file worker sub-agent(s)...",
                            activeStep = currentStep,
                            maxSteps = MAX_OUTER_STEPS,
                            activeTier = ModelSmartnessTier.WORKER,
                            activeModelName = lastModelBadge,
                            activeSubAgentsCount = spawnQueue.size
                        )
                    )
                    val subResults = executeLockedSubAgents(spawnQueue)
                    subResults.forEach { (agentCmd, summary, ok) ->
                        if (ok) changedFiles.add(agentCmd.targetFile)
                        toolResults.add("SUB-AGENT ${agentCmd.id} (${agentCmd.tier.badge} -> ${agentCmd.targetFile}): $summary")
                        val pill = AgentActionPill(
                            type = ToolActionType.SPAWN_AGENT,
                            title = "${agentCmd.tier.badge}: ${agentCmd.targetFile.substringAfterLast('/')}",
                            targetPath = agentCmd.targetFile,
                            detail = summary.take(120),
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

                // Feed TOOL EXECUTION RESULTS + updated file tree + original user request back into outer loop
                conversation.add(
                    ChatTurnMessage(
                        role = "user",
                        content = buildString {
                            appendLine("TOOL EXECUTION RESULTS (Step $currentStep):")
                            toolResults.forEach { appendLine(it) }
                            appendLine()
                            appendLine("UPDATED WORKSPACE FILE TREE:")
                            appendLine(vfs.buildFileTreeSummary())
                            appendLine()
                            appendLine("ORIGINAL USER REQUEST:")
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
                    if (changedFiles.isNotEmpty()) "Updated ${changedFiles.size} file(s) in your Android project."
                    else "Completed analysis."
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
                agentSteps = conversation.toList(),
                partialAssistantOutput = partialCarryover,
                completedOuterSteps = (currentStep - 1).coerceAtLeast(0),
                errorReason = "Paused by user. Tap Continue to resume on the same or any switched model."
            )
            TurnExecutionResult(
                finalMessage = "Generation paused. Tap Continue to pick up right where it stopped.",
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
                agentSteps = conversation.toList(),
                partialAssistantOutput = partialCarryover,
                completedOuterSteps = (currentStep - 1).coerceAtLeast(0),
                errorReason = e.message ?: "Model request failed"
            )
            TurnExecutionResult(
                finalMessage = "Paused due to provider error: ${e.message}. Tap Continue or switch models.",
                actionPills = collectedPills,
                lastModelBadge = lastModelBadge,
                lastTier = lastTier,
                commitId = null,
                failedContext = ctx
            )
        }
    }

    /**
     * Feeds an exact compiler error (from GitHub Actions or LocalApkBuilder) to the ARCHITECT tier
     * so it reads the broken file and applies a surgical `<file_patch>` fix.
     */
    suspend fun healCompilerError(
        compilerErrorSummary: String,
        onActivityUpdate: (AgentLiveActivity) -> Unit,
        onActionPill: (AgentActionPill) -> Unit
    ): TurnExecutionResult {
        val healPrompt = buildString {
            appendLine("AUTO-HEAL COMPILER ERROR:")
            appendLine("The Android build failed with the following error:")
            appendLine(compilerErrorSummary.take(2500))
            appendLine()
            appendLine("Read the affected file(s) with <file_read>, diagnose the root cause, and fix it cleanly with <file_patch>.")
        }
        return runUserTurn(
            userPrompt = healPrompt,
            resumeContext = null,
            onActivityUpdate = onActivityUpdate,
            onActionPill = onActionPill
        )
    }

    /**
     * Inner Continuation Loop (up to 6 chunks):
     * Detects unclosed XML tags / odd fences / finish_reason == "length" and resumes seamlessly.
     */
    private suspend fun callWithInnerContinuationLoop(
        baseMessages: List<ChatTurnMessage>,
        initialPartial: String,
        tier: ModelSmartnessTier,
        stepIndex: Int,
        onActivityUpdate: (AgentLiveActivity) -> Unit
    ): Pair<String, AiCompletionResult> {
        var accumulated = initialPartial
        var lastResult: AiCompletionResult? = null

        for (chunk in 1..MAX_INNER_CHUNKS) {
            val requestMessages = if (accumulated.isBlank()) {
                baseMessages
            } else {
                baseMessages + listOf(
                    ChatTurnMessage("assistant", accumulated),
                    ChatTurnMessage(
                        "user",
                        "Your previous output was truncated mid-tag. Continue immediately from the exact character where you stopped without repeating earlier tags."
                    )
                )
            }

            val result = aiRouter.complete(messages = requestMessages, tier = tier)
            lastResult = result
            accumulated = if (accumulated.isBlank()) {
                result.text
            } else {
                XmlProtocolParser.stitchContinuation(accumulated, result.text)
            }

            onActivityUpdate(
                AgentLiveActivity(
                    isRunning = true,
                    currentMicroTask = if (chunk == 1) "Step $stepIndex received (${result.completionTokens} tok)"
                    else "Stitching continuation chunk $chunk/$MAX_INNER_CHUNKS...",
                    activeStep = stepIndex,
                    maxSteps = MAX_OUTER_STEPS,
                    activeTier = tier,
                    activeModelName = "${result.providerName} · ${result.modelId.substringAfterLast('/')}",
                    tokensPerSecond = result.tokensPerSecond
                )
            )

            if (!XmlProtocolParser.isOutputTruncated(accumulated, result.finishReason)) {
                break
            }
        }
        return accumulated to (lastResult ?: throw IllegalStateException("No completion returned"))
    }

    /**
     * Executes spawned sub-agents in parallel, strictly locking each sub-agent to its own `targetFile`.
     */
    private suspend fun executeLockedSubAgents(
        agents: List<XmlToolCommand.SpawnAgent>
    ): List<Triple<XmlToolCommand.SpawnAgent, String, Boolean>> = coroutineScope {
        agents.map { agent ->
            async(Dispatchers.IO) {
                try {
                    val existing = vfs.readFile(agent.targetFile)
                    val sysPrompt = """
You are a single-file Android Kotlin/Compose sub-agent (${agent.tier.name}).
TARGET FILE LOCK: You may ONLY write or patch `${agent.targetFile}`.
Output raw unescaped Kotlin/XML inside <file_write path="${agent.targetFile}">...</file_write> (or <file_patch path="${agent.targetFile}">) and finish with <message>...</message>.
Keep code clean, idiomatic Material 3 Expressive, and under 180 lines.
                    """.trimIndent()
                    val userMsg = buildString {
                        appendLine("TASK FOR ${agent.targetFile}:")
                        appendLine(agent.taskPrompt)
                        if (existing != null) {
                            appendLine()
                            appendLine("EXISTING CONTENT OF ${agent.targetFile}:")
                            appendLine(existing.take(6000))
                        }
                    }
                    val completion = aiRouter.complete(
                        messages = listOf(
                            ChatTurnMessage("system", sysPrompt),
                            ChatTurnMessage("user", userMsg)
                        ),
                        tier = agent.tier
                    )
                    val parsed = XmlProtocolParser.parse(completion.text)
                    var applied = false
                    var summary = parsed.userMessages.lastOrNull().orEmpty()

                    for (cmd in parsed.commands) {
                        when (cmd) {
                            is XmlToolCommand.FileWrite -> {
                                if (cmd.path.trim() == agent.targetFile.trim()) {
                                    applied = vfs.writeFile(agent.targetFile, cmd.content)
                                    if (summary.isBlank()) summary = "Wrote ${cmd.content.lines().size} lines"
                                }
                            }
                            is XmlToolCommand.FilePatch -> {
                                if (cmd.path.trim() == agent.targetFile.trim()) {
                                    val patchRes = vfs.patchFile(agent.targetFile, cmd.search, cmd.replace)
                                    applied = patchRes.success
                                    if (summary.isBlank()) summary = if (applied) "Patched (${patchRes.matchMode})" else patchRes.errorMessage.orEmpty()
                                }
                            }
                            else -> Unit
                        }
                    }
                    Triple(agent, summary.ifBlank { if (applied) "Completed" else "No matching file edit emitted" }, applied)
                } catch (e: Exception) {
                    Triple(agent, "Sub-agent error: ${e.message}", false)
                }
            }
        }.awaitAll()
    }
}
