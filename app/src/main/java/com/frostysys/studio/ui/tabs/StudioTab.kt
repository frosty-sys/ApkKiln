package com.frostysys.studio.ui.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostysys.studio.agent.AgentActionPill
import com.frostysys.studio.agent.FailedTurnContext
import com.frostysys.studio.agent.StudioChatItem
import com.frostysys.studio.agent.ToolActionType
import com.frostysys.studio.builder.BuildMode
import com.frostysys.studio.ui.StudioTabDestination
import com.frostysys.studio.ui.StudioUiState
import com.frostysys.studio.ui.StudioViewModel
import com.frostysys.studio.ui.theme.MonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioTab(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onOpenProjectSwitcher: () -> Unit
) {
    var inputPrompt by remember { mutableStateOf("") }
    var buildMenuExpanded by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val modelOptions = remember(state.providers) {
        listOf("auto_free" to "Auto Free Pool") +
            state.providers.map { it.kind.id to "${it.kind.displayName} (${it.modelId.substringAfterLast('/')})" }
    }

    LaunchedEffect(state.chatItems.size, state.liveActionPills.size) {
        val total = state.chatItems.size + if (state.liveActionPills.isNotEmpty()) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header: Project Pill + Build APK Split-Button + Quick Controls
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenProjectSwitcher,
                        shape = RoundedCornerShape(100),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.weight(1f).testTag("project_selector_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = state.activeProject?.name ?: "MyAiAndroidApp",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Rounded.ExpandMore,
                                contentDescription = "Switch project",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Build APK Split-Button
                    Box {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = { viewModel.startApkBuild(state.buildState.mode, jumpToBuildTab = true) },
                                shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("build_apk_primary_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (state.buildState.mode == BuildMode.GITHUB_CLOUD) {
                                            Icons.Rounded.CloudUpload
                                        } else {
                                            Icons.Rounded.Smartphone
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Build APK",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Spacer(Modifier.width(2.dp))
                            Surface(
                                onClick = { buildMenuExpanded = true },
                                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 18.dp, bottomEnd = 18.dp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("build_apk_menu_button")
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                                    Icon(
                                        Icons.Rounded.ArrowDropDown,
                                        contentDescription = "Choose build engine",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = buildMenuExpanded,
                            onDismissRequest = { buildMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Cloud Build (GitHub Actions)") },
                                leadingIcon = { Icon(Icons.Rounded.CloudUpload, null) },
                                onClick = {
                                    buildMenuExpanded = false
                                    viewModel.startApkBuild(BuildMode.GITHUB_CLOUD, jumpToBuildTab = true)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Local Build (On-Device)") },
                                leadingIcon = { Icon(Icons.Rounded.Smartphone, null) },
                                onClick = {
                                    buildMenuExpanded = false
                                    viewModel.startApkBuild(BuildMode.ON_DEVICE_LOCAL, jumpToBuildTab = true)
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.noReasoningEnabled,
                        onClick = { viewModel.toggleNoReasoning() },
                        modifier = Modifier.testTag("no_reasoning_chip"),
                        label = { Text("No Reasoning") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )

                    AssistChip(
                        onClick = { viewModel.undoLastTurn() },
                        enabled = state.commits.size >= 2 && !state.liveActivity.isRunning,
                        modifier = Modifier.testTag("undo_turn_chip"),
                        label = { Text("Undo Turn") },
                        leadingIcon = {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )

                    val modCount = state.files.count { it.isModified }
                    AssistChip(
                        onClick = { viewModel.selectTab(StudioTabDestination.FILES) },
                        label = {
                            Text(if (modCount > 0) "${state.files.size} files · $modCount modified" else "${state.files.size} files")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }
        }

        // Live Agent Activity Strip
        AnimatedVisibility(
            visible = state.liveActivity.isRunning,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.4.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.liveActivity.currentMicroTask.ifBlank { "Working..." },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val speed = if (state.liveActivity.tokensPerSecond > 0.1) {
                                " · ${"%.1f".format(state.liveActivity.tokensPerSecond)} tok/s"
                            } else ""
                            val sub = if (state.liveActivity.activeSubAgentsCount > 0) {
                                " · ${state.liveActivity.activeSubAgentsCount} workers"
                            } else ""
                            Text(
                                text = "Step ${state.liveActivity.activeStep}/${state.liveActivity.maxSteps} · ${state.liveActivity.activeTier.badge}$sub$speed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.stopActiveAgent() },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("stop_agent_button")
                        ) {
                            Icon(Icons.Rounded.Stop, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        progress = {
                            (state.liveActivity.activeStep.toFloat() / state.liveActivity.maxSteps.coerceAtLeast(1))
                                .coerceIn(0.08f, 1f)
                        }
                    )
                }
            }
        }

        // Failed / Stopped Recovery Card with Partial Output Preview + Model Picker
        AnimatedVisibility(
            visible = !state.liveActivity.isRunning && state.failedTurnContext != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            state.failedTurnContext?.let { ctx ->
                FailedTurnRecoveryCard(
                    context = ctx,
                    modelOptions = modelOptions,
                    onContinue = { providerId -> viewModel.continuePausedTurn(providerId) },
                    onRetry = { providerId -> viewModel.retryPausedTurnWithModel(providerId) }
                )
            }
        }

        // Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.chatItems, key = { it.id }) { item ->
                ChatMessageCard(
                    item = item,
                    onOpenFile = { path -> viewModel.openFileInEditor(path, jumpToFilesTab = true) },
                    onRevertPatch = { pillId -> viewModel.revertPatchAction(item.id, pillId) }
                )
            }

            if (state.liveActionPills.isNotEmpty()) {
                item(key = "live_pills") {
                    ElevatedCard(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Live Actions",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            ActionPillsSection(
                                pills = state.liveActionPills,
                                onOpenFile = { path -> viewModel.openFileInEditor(path, jumpToFilesTab = true) },
                                onRevertPatch = null
                            )
                        }
                    }
                }
            }
        }

        // Quick Starter Suggestions on fresh workspace
        if (state.chatItems.size <= 1 && !state.liveActivity.isRunning) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Build a Material 3 Pomodoro timer",
                    "Create a habit tracker with streak cards",
                    "Add a 3-tab Expense Tracker"
                ).forEach { suggestion ->
                    SuggestionChip(
                        onClick = { viewModel.sendPrompt(suggestion) },
                        label = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        // Prompt Composer Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                OutlinedTextField(
                    value = inputPrompt,
                    onValueChange = { inputPrompt = it },
                    modifier = Modifier.weight(1f).testTag("studio_prompt_input"),
                    placeholder = { Text("Prompt or /commits...") },
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
                Spacer(Modifier.width(6.dp))
                FilledIconButton(
                    onClick = {
                        if (inputPrompt.isNotBlank()) {
                            val toSend = inputPrompt
                            inputPrompt = ""
                            viewModel.sendPrompt(toSend)
                        }
                    },
                    enabled = inputPrompt.isNotBlank() && !state.liveActivity.isRunning,
                    shape = CircleShape,
                    modifier = Modifier.padding(bottom = 4.dp).size(48.dp).testTag("studio_send_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send prompt")
                }
            }
        }
    }
}

@Composable
private fun FailedTurnRecoveryCard(
    context: FailedTurnContext,
    modelOptions: List<Pair<String, String>>,
    onContinue: (String?) -> Unit,
    onRetry: (String) -> Unit
) {
    var partialExpanded by remember { mutableStateOf(false) }
    var modelMenuExpanded by remember { mutableStateOf(false) }
    var selectedProviderId by remember { mutableStateOf("auto_free") }
    val selectedLabel = modelOptions.firstOrNull { it.first == selectedProviderId }?.second ?: "Auto Free Pool"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = context.errorReason,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (context.partialAssistantOutput.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    onClick = { partialExpanded = !partialExpanded },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Partial Output (${context.partialAssistantOutput.length} chars)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (partialExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Toggle partial output",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (partialExpanded) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = context.partialAssistantOutput.takeLast(1200),
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    onClick = { modelMenuExpanded = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = selectedLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.ExpandMore, contentDescription = "Choose recovery model", modifier = Modifier.size(18.dp))
                    }
                }
                DropdownMenu(
                    expanded = modelMenuExpanded,
                    onDismissRequest = { modelMenuExpanded = false }
                ) {
                    modelOptions.forEach { (id, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                selectedProviderId = id
                                modelMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { onContinue(selectedProviderId) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("continue_turn_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Continue")
                }
                OutlinedButton(
                    onClick = { onRetry(selectedProviderId) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("retry_model_button")
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Retry")
                }
            }
        }
    }
}

@Composable
private fun ChatMessageCard(
    item: StudioChatItem,
    onOpenFile: (String) -> Unit,
    onRevertPatch: (String) -> Unit
) {
    val alignment = if (item.isUser) Alignment.End else Alignment.Start
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        if (item.isUser) {
            Surface(
                shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(0.88f)
            ) {
                Text(
                    text = item.message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        } else {
            ElevatedCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (item.modelBadge.isNotBlank()) item.modelBadge else "Studio",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.tier != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = item.tier.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (item.commitId != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = item.commitId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (item.actions.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        ActionPillsSection(
                            pills = item.actions,
                            onOpenFile = onOpenFile,
                            onRevertPatch = onRevertPatch
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = item.message.replace("**", ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActionPillsSection(
    pills: List<AgentActionPill>,
    onOpenFile: (String) -> Unit,
    onRevertPatch: ((String) -> Unit)?
) {
    val patchPills = pills.filter { it.type == ToolActionType.FILE_PATCH }
    val otherPills = pills.filterNot { it.type == ToolActionType.FILE_PATCH }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (otherPills.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                otherPills.forEach { pill ->
                    val icon = when (pill.type) {
                        ToolActionType.PLAN -> Icons.Rounded.AutoAwesome
                        ToolActionType.FILE_READ -> Icons.Rounded.Description
                        ToolActionType.FILE_WRITE -> Icons.Rounded.Code
                        ToolActionType.FILE_PATCH -> Icons.Rounded.Difference
                        ToolActionType.FILE_MOVE -> Icons.Rounded.Build
                        ToolActionType.FILE_COPY -> Icons.Rounded.ContentCopy
                        ToolActionType.FILE_DELETE -> Icons.Rounded.DeleteOutline
                        ToolActionType.HISTORY_READ -> Icons.Rounded.History
                        ToolActionType.WEB_OPEN -> Icons.Rounded.Language
                        ToolActionType.SPAWN_AGENT -> Icons.Rounded.Memory
                    }
                    AssistChip(
                        onClick = { pill.targetPath?.let(onOpenFile) },
                        label = {
                            Text(
                                text = pill.title,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (pill.success) icon else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (pill.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (pill.success) {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            }
                        )
                    )
                }
            }
        }

        // Collapsible Patch Cards with +N / -M diff stats and 1-tap Revert Patch
        patchPills.forEach { patch ->
            var expanded by remember(patch.id) { mutableStateOf(false) }
            Surface(
                onClick = { expanded = !expanded },
                shape = RoundedCornerShape(16.dp),
                color = if (patch.success) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.errorContainer
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (patch.success) Icons.Rounded.Difference else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (patch.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = patch.title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (patch.success) {
                            Text(
                                text = "+${patch.linesAdded} / -${patch.linesRemoved}",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF4ADE80)
                            )
                        }
                        if (patch.success && !patch.reverted && patch.matchedOriginal != null && onRevertPatch != null) {
                            TextButton(
                                onClick = { onRevertPatch(patch.id) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Revert", style = MaterialTheme.typography.labelSmall)
                            }
                        } else if (patch.reverted) {
                            Text(
                                text = "Reverted",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (expanded && patch.detail.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = patch.detail,
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
