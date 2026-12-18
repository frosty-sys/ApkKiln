package com.frostysys.studio.kmp

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class KmpAgentOrchestrator(
    private val vfs: KmpVirtualFileSystem,
    private val aiRouter: KmpAiRouter
) {
    data class TurnExecutionResult(
        val finalMessage: String,
        val actionPills: List<AgentActionPill>,
        val lastModelBadge: String,
        val lastTier: ModelSmartnessTier,
        val commitId: String?,
        val failedContext: FailedTurnContext?
    )

    suspend fun runUserTurn(
        userPrompt: String,
        openFilePath: String?,
        compactedMemoryBullets: String? = null,
        resumeContext: FailedTurnContext? = null,
        overrideProviderId: String? = null,
        onActivityUpdate: (AgentLiveActivity) -> Unit,
        onActionPill: (AgentActionPill) -> Unit
    ): TurnExecutionResult {
        val allPills = mutableListOf<AgentActionPill>()
        val changedPaths = mutableListOf<String>()
        var lastModelBadge = "AI Router"
        var lastTier = ModelSmartnessTier.ARCHITECT
        val conversation = resumeContext?.agentSteps?.toMutableList() ?: mutableListOf(
            ChatTurnMessage("system", buildSystemPrompt(openFilePath, compactedMemoryBullets)),
            ChatTurnMessage("user", buildInitialUserMessage(userPrompt, openFilePath))
        )

        val maxOuterSteps = 8
        var completedSteps = resumeContext?.completedOuterSteps ?: 0
        val finalUserMessages = mutableListOf<String>()

        try {
            var pendingContinuationText = resumeContext?.partialAssistantOutput.orEmpty()
            while (completedSteps < maxOuterSteps) {
                completedSteps++
                onActivityUpdate(
                    AgentLiveActivity(
                        isRunning = true,
                        currentMicroTask = if (pendingContinuationText.isNotBlank()) "Resuming output..." else "Architect step $completedSteps/$maxOuterSteps...",
                        activeStep = completedSteps,
                        maxSteps = maxOuterSteps,
                        activeTier = ModelSmartnessTier.ARCHITECT,
                        activeModelName = lastModelBadge
                    )
                )

                var assembled = pendingContinuationText
                pendingContinuationText = ""
                var attempts = 0
                while (attempts < 3) {
                    val reqMessages = if (assembled.isBlank()) {
                        conversation
                    } else {
                        conversation + ChatTurnMessage(
                            "user",
                            "Continue seamlessly from the exact end of your truncated XML output below. Repeat only the final few characters if needed for overlap:\n${assembled.takeLast(900)}"
                        )
                    }
                    val completion = aiRouter.routeCompletion(
                        tier = if (completedSteps == 1) ModelSmartnessTier.ARCHITECT else ModelSmartnessTier.BUILDER,
                        messages = reqMessages,
                        overrideProviderId = overrideProviderId
                    )
                    lastModelBadge = "${completion.providerName} · ${completion.modelId}"
                    lastTier = ModelSmartnessTier.classifyModel(completion.modelId)
                    assembled = if (assembled.isBlank()) completion.text
                    else KmpXmlProtocolParser.stitchContinuation(assembled, completion.text)

                    onActivityUpdate(
                        AgentLiveActivity(
                            isRunning = true,
                            currentMicroTask = "Executing XML actions...",
                            activeStep = completedSteps,
                            maxSteps = maxOuterSteps,
                            activeTier = lastTier,
                            activeModelName = lastModelBadge,
                            tokensPerSecond = completion.tokensPerSecond
                        )
                    )

                    val parsedCheck = KmpXmlProtocolParser.parseTurn(assembled)
                    if (!parsedCheck.hasTruncatedOpenTags && completion.finishReason != "length") {
                        break
                    }
                    attempts++
                }

                conversation.add(ChatTurnMessage("assistant", assembled))
                val parsed = KmpXmlProtocolParser.parseTurn(assembled)
                finalUserMessages.addAll(parsed.userVisibleMessages)

                if (parsed.actions.isEmpty()) {
                    if (finalUserMessages.isEmpty()) finalUserMessages.add(assembled.trim())
                    break
                }

                val toolFeedback = mutableListOf<String>()
                var hadToolStep = false
                val spawnActions = mutableListOf<XmlAction.SpawnAgent>()

                for (action in parsed.actions) {
                    when (action) {
                        is XmlAction.Thought -> Unit
                        is XmlAction.Plan -> {
                            val pill = AgentActionPill(
                                id = "pill_${kmpNowMillis()}_${allPills.size}",
                                type = ToolActionType.PLAN,
                                title = "Architecture Plan",
                                detail = action.content,
                                tier = lastTier
                            )
                            allPills.add(pill)
                            onActionPill(pill)
                        }
                        is XmlAction.FileRead -> {
                            hadToolStep = true
                            val content = vfs.readFileLines(action.path, action.startLine, action.endLine)
                            val ok = content != null
                            val pill = AgentActionPill(
                                id = "pill_${kmpNowMillis()}_${allPills.size}",
                                type = ToolActionType.FILE_READ,
                                title = "Read ${action.path.substringAfterLast('/')}",
                                targetPath = action.path,
                                detail = content ?: "File not found: ${action.path}",
                                success = ok,
                                tier = lastTier
                            )
                            allPills.add(pill)
                            onActionPill(pill)
                            toolFeedback.add(content ?: "ERROR: File not found: ${action.path}")
                        }
                        is XmlAction.FileWrite -> {
                            hadToolStep = true
                            val ok = vfs.writeFile(action.path, action.content)
                            if (ok) changedPaths.add(action.path)
                            val linesCount = action.content.lines().size
                            val pill = AgentActionPill(
                                id = "pill_${kmpNowMillis()}_${allPills.size}",
                                type = ToolActionType.FILE_WRITE,
                                title = "Write ${action.path.substringAfterLast('/')}",
                                targetPath = action.path,
                                detail = "$linesCount lines written",
                                success = ok,
                                tier = lastTier,
                                linesAdded = linesCount
                            )
                            allPills.add(pill)
                            onActionPill(pill)
                            toolFeedback.add(if (ok) "OK: Wrote ${action.path} ($linesCount lines)" else "ERROR: Invalid path ${action.path}")
                        }
                        is XmlAction.FilePatch -> {
                            hadToolStep = true
                            val res = vfs.patchFile(action.path, action.search, action.replace)
                            if (res.success) changedPaths.add(action.path)
                            val pill = AgentActionPill(
                                id = "pill_${kmpNowMillis()}_${allPills.size}",
                                type = ToolActionType.FILE_PATCH,
                                title = "Patch ${action.path.substringAfterLast('/')}",
                                targetPath = action.path,
                                detail = res.errorMessage ?: "Strategy: ${res.strategyUsed}",
                                success = res.success,
                                tier = lastTier,
                                linesAdded = res.linesAdded,
                                linesRemoved = res.linesRemoved,
                                matchedOriginal = res.matchedOriginal,
                                appliedReplacement = res.appliedReplacement
                            )
                            allPills.add(pill)
                            onActionPill(pill)
                            toolFeedback.add(
                                if (res.success) "OK: Patched ${action.path} (+${res.linesAdded}/-${res.linesRemoved})"
                                else "PATCH FAILED on ${action.path}: ${res.errorMessage}"
                            )
                        }
                        is XmlAction.FileMove -> {
                            hadToolStep = true
                            val ok = vfs.moveFile(action.fromPath, action.toPath)
                            if (ok) changedPaths.add(action.toPath)
                            val pill = AgentActionPill(
                                id = "pill_${kmpNowMillis()}_${allPills.size}",
                                type = ToolActionType.FILE_MOVE,
                                title = "Move ${action.fromPath.substringAfterLast('/')} -> ${action.toPath.substringAfterLast('/')}",
                                targetPath = action.toPath,
                                success = ok,
                                tier = lastTier
                            )
                            allPills.add(pill)
                            onActionPill(pill)
                            toolFeedback.add(if (ok) "OK: Moved to ${action.toPath}" else "ERROR: Move failed")
                        }
                        is XmlAction.FileCopy -> {
                            hadToolStep = true
                            val ok = vfs.copyFile(action.fromPath, action.toPath)
                            if (ok) changedPaths.add(action.toPath)
                            val pill = AgentActionPill(
                                id = "pill_${kmpNowMillis()}_${allPills.size}",
                                type = ToolActionType.FILE_COPY,
                                title = "Copy -> ${action.toPath.substringAfterLast('/')}",
                                targetPath = action.toPath,
                                success = ok,
                                tier = lastTier
                            )
                            allPills.add(pill)
                            onActionPill(pill)
                            toolFeedback.add(if (ok) "OK: Copied to ${action.toPath}" else "ERROR: Copy failed")
                        }
                        is XmlAction.FileDelete -> {
                            hadToolStep = true
                            val ok = vfs.deleteFile(action.path)
                            val pill = AgentActionPill(
                                id = "pill_${kmpNowMillis()}_${allPills.size}",
                                type = ToolActionType.FILE_DELETE,
                                title = "Delete ${action.path.substringAfterLast('/')}",
                                targetPath = action.path,
                                success = ok,
                                tier = lastTier
                            )
                            allPills.add(pill)
                            onActionPill(pill)
                            toolFeedback.add(if (ok) "OK: Deleted ${action.path}" else "ERROR: Delete failed")
                        }
                        is XmlAction.HistoryRead -> {
                            hadToolStep = true
                            val verbatim = vfs.readCommitVerbatim(action.commitId)
                            val pill = AgentActionPill(
                                id = "pill_${kmpNowMillis()}_${allPills.size}",
                                type = ToolActionType.HISTORY_READ,
                                title = "Read History ${action.commitId}",
                                detail = verbatim.take(400),
                                tier = ModelSmartnessTier.WORKER
                            )
                            allPills.add(pill)
                            onActionPill(pill)
                            toolFeedback.add(verbatim)
                        }
                        is XmlAction.SpawnAgent -> spawnActions.add(action)
                        is XmlAction.Message -> Unit
                    }
                }

                if (spawnActions.isNotEmpty()) {
                    hadToolStep = true
                    onActivityUpdate(
                        AgentLiveActivity(
                            isRunning = true,
                            currentMicroTask = "Running ${spawnActions.size} sub-agent(s)...",
                            activeStep = completedSteps,
                            maxSteps = maxOuterSteps,
                            activeTier = ModelSmartnessTier.WORKER,
                            activeModelName = lastModelBadge,
                            activeSubAgentsCount = spawnActions.size
                        )
                    )
                    val subResults = executeSubAgents(spawnActions)
                    subResults.forEach { (pill, feedback, paths) ->
                        allPills.add(pill)
                        onActionPill(pill)
                        toolFeedback.add(feedback)
                        changedPaths.addAll(paths)
                    }
                }

                if (!hadToolStep || (parsed.userVisibleMessages.isNotEmpty() && toolFeedback.isEmpty())) {
                    break
                }
                if (toolFeedback.isNotEmpty()) {
                    conversation.add(
                        ChatTurnMessage(
                            "user",
                            "Tool Execution Results:\n${toolFeedback.joinToString("\n\n")}\n\nProceed with remaining changes or summarize in <message>...</message>."
                        )
                    )
                } else {
                    break
                }
            }

            val commitId = if (changedPaths.isNotEmpty()) {
                vfs.createCommitSnapshot(userPrompt.take(72), changedPaths.distinct()).commitId
            } else {
                null
            }
            onActivityUpdate(AgentLiveActivity(isRunning = false))
            return TurnExecutionResult(
                finalMessage = finalUserMessages.joinToString("\n\n").ifBlank {
                    "Completed workspace update (${changedPaths.distinct().size} files updated)."
                },
                actionPills = allPills,
                lastModelBadge = lastModelBadge,
                lastTier = lastTier,
                commitId = commitId,
                failedContext = null
            )
        } catch (e: Exception) {
            onActivityUpdate(AgentLiveActivity(isRunning = false))
            val errMsg = e.message ?: "Generation interrupted"
            val failedCtx = FailedTurnContext(
                originalUserPrompt = userPrompt,
                failedModelId = lastModelBadge,
                agentSteps = conversation,
                partialAssistantOutput = "",
                completedOuterSteps = completedSteps,
                errorReason = errMsg
            )
            return TurnExecutionResult(
                finalMessage = "Turn interrupted: $errMsg",
                actionPills = allPills,
                lastModelBadge = lastModelBadge,
                lastTier = lastTier,
                commitId = null,
                failedContext = failedCtx
            )
        }
    }

    private suspend fun executeSubAgents(
        spawns: List<XmlAction.SpawnAgent>
    ): List<Triple<AgentActionPill, String, List<String>>> = coroutineScope {
        val vfsMutex = Mutex()
        val symbolSummary = vfs.buildCompactSymbolSummary()
        spawns.map { sp ->
            async {
                val scopedFiles = vfsMutex.withLock {
                    sp.targetFiles.mapNotNull { path ->
                        vfs.readFileLines(path, 1, 500)?.let { "=== $path ===\n$it" }
                    }.joinToString("\n\n")
                }
                val workerMessages = listOf(
                    ChatTurnMessage(
                        "system",
                        "You are a focused Kotlin/Compose WORKER sub-agent. Use <file_write> or <file_patch> and <message>."
                    ),
                    ChatTurnMessage(
                        "user",
                        "Task: ${sp.task}\n\nProject Symbols:\n$symbolSummary\n\nScoped Files:\n$scopedFiles"
                    )
                )
                val res = runCatching { aiRouter.routeCompletion(ModelSmartnessTier.WORKER, workerMessages) }
                if (res.isFailure) {
                    val err = res.exceptionOrNull()?.message ?: "Worker failed"
                    return@async Triple(
                        AgentActionPill(
                            id = "pill_sub_${kmpNowMillis()}",
                            type = ToolActionType.SPAWN_AGENT,
                            title = "Sub-Agent Failed",
                            detail = err,
                            success = false,
                            tier = ModelSmartnessTier.WORKER
                        ),
                        "Sub-agent failed: $err",
                        emptyList<String>()
                    )
                }
                val text = res.getOrThrow().text
                val parsed = KmpXmlProtocolParser.parseTurn(text)
                val edited = mutableListOf<String>()
                vfsMutex.withLock {
                    for (act in parsed.actions) {
                        when (act) {
                            is XmlAction.FileWrite -> if (vfs.writeFile(act.path, act.content)) edited.add(act.path)
                            is XmlAction.FilePatch -> if (vfs.patchFile(act.path, act.search, act.replace).success) edited.add(act.path)
                            else -> Unit
                        }
                    }
                }
                Triple(
                    AgentActionPill(
                        id = "pill_sub_${kmpNowMillis()}_${edited.size}",
                        type = ToolActionType.SPAWN_AGENT,
                        title = "Worker: ${sp.task.take(40)}",
                        targetPath = edited.firstOrNull(),
                        detail = "Modified: ${edited.joinToString(", ").ifBlank { "none" }}",
                        success = true,
                        tier = ModelSmartnessTier.WORKER
                    ),
                    "Sub-agent completed (${edited.joinToString(", ")}): ${parsed.userVisibleMessages.joinToString(" ")}",
                    edited
                )
            }
        }.awaitAll()
    }

    suspend fun maybeCompactChatHistory(items: List<StudioChatItem>): Pair<List<StudioChatItem>, String>? {
        val totalChars = items.sumOf { it.message.length }
        if (items.size < 10 && !(items.size > 4 && totalChars >= 14_000)) return null
        val splitIdx = (items.size - 4).coerceAtLeast(1)
        val older = items.subList(0, splitIdx)
        val kept = items.subList(splitIdx, items.size)
        val transcript = older.joinToString("\n\n") { item ->
            "${if (item.isUser) "USER" else "ASSISTANT"}: ${item.message}"
        }
        val bullets = aiRouter.compactHistoryBullets(transcript)
        vfs.archiveHistoryCommit(bullets.lines().firstOrNull().orEmpty().take(70), transcript)
        return kept to bullets
    }

    private fun buildSystemPrompt(openFilePath: String?, memoryBullets: String?): String = buildString {
        appendLine("You are an expert Native Android Architect (Kotlin + Jetpack Compose + Material 3 Expressive) inside ApkKiln Studio.")
        appendLine("OUTPUT PROTOCOL (STRICT XML TAGS):")
        appendLine("Write raw unescaped Kotlin/XML code inside <file_write>, <search>, and <replace>.")
        appendLine("1. <plan>Short architectural plan</plan>")
        appendLine("2. <file_read path=\"...\" start=\"1\" end=\"500\" />")
        appendLine("3. <file_write path=\"...\">raw file content</file_write>")
        appendLine("4. <file_patch path=\"...\"><search>exact block</search><replace>new block</replace></file_patch>")
        appendLine("5. <file_move from=\"...\" to=\"...\" />  |  <file_copy from=\"...\" to=\"...\" />  |  <file_delete path=\"...\" />")
        appendLine("6. <history_read commit=\"list\" />")
        appendLine("7. <spawn_agent files=\"path1,path2\" max_steps=\"4\">Sub-task</spawn_agent>")
        appendLine("8. <message>Concise summary for the user.</message>")
        if (!memoryBullets.isNullOrBlank()) {
            appendLine("\nEarlier Session Memory:\n$memoryBullets")
        }
        if (!openFilePath.isNullOrBlank()) {
            appendLine("\nCurrently Open File: $openFilePath")
        }
    }

    private fun buildInitialUserMessage(userPrompt: String, openFilePath: String?): String = buildString {
        appendLine("Project: ${vfs.getActiveProject().name} (${vfs.getActiveProject().packageName})")
        appendLine("Workspace Files:\n${vfs.buildFileTreeSummary(openFilePath)}")
        appendLine("\nUser Request:\n$userPrompt")
    }
}
