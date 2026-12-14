package com.frostysys.studio.ui.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Undo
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frostysys.studio.agent.AgentActionPill
import com.frostysys.studio.agent.StudioChatItem
import com.frostysys.studio.agent.ToolActionType
import com.frostysys.studio.build.BuildMode
import com.frostysys.studio.ui.StudioUiState
import com.frostysys.studio.ui.StudioViewModel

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

    LaunchedEffect(state.chatItems.size, state.liveActionPills.size) {
        val total = state.chatItems.size + if (state.liveActivity.isRunning) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Expressive Top Header with Project Pill, No Reasoning Chip & Build APK Split-Button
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
                    // Active Project Pill
                    Surface(
                        onClick = onOpenProjectSwitcher,
                        shape = RoundedCornerShape(100),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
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

                    // Build APK Split-Button (Cloud GitHub Actions vs On-Device Local)
                    Box {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = { viewModel.startApkBuild(state.buildState.mode, jumpToBuildTab = true) },
                                shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp, topEnd = 4.dp, bottomEnd = 4.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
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
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp)) {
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
                                text = { Text("On-Device Local APK Build") },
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

                // Quick Control Row: No Reasoning Toggle + Undo Turn + Active Files Badge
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
                        label = { Text("No Reasoning") },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )

                    AssistChip(
                        onClick = { viewModel.undoLastTurn() },
                        enabled = state.commits.size >= 2 && !state.liveActivity.isRunning,
                        label = { Text("Undo Turn") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )

                    val modCount = state.files.count { it.isModified }
                    AssistChip(
                        onClick = { viewModel.selectTab(com.frostysys.studio.ui.StudioTabDestination.FILES) },
                        label = { Text(if (modCount > 0) "${state.files.size} files · $modCount modified" else "${state.files.size} starter files") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }
        }

        // Live Agent Activity Strip (micro-task, active tier, tok/s, Stop / Continue / Undo)
        AnimatedVisibility(
            visible = state.liveActivity.isRunning || state.failedTurnContext != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(22.dp),
                color = if (state.failedTurnContext != null && !state.liveActivity.isRunning) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.liveActivity.isRunning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.4.dp
                            )
                        } else {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (state.liveActivity.isRunning) {
                                    state.liveActivity.currentMicroTask.ifBlank { "Orchestrating micro-step..." }
                                } else {
                                    state.failedTurnContext?.errorReason ?: "Turn paused"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.liveActivity.isRunning) {
                                val speed = if (state.liveActivity.tokensPerSecond > 0.1) {
                                    " · ${"%.1f".format(state.liveActivity.tokensPerSecond)} tok/s"
                                } else ""
                                Text(
                                    text = "Step ${state.liveActivity.activeStep}/${state.liveActivity.maxSteps} · ${state.liveActivity.activeTier.badge} ${state.liveActivity.activeModelName}$speed",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        if (state.liveActivity.isRunning) {
                            FilledTonalButton(
                                onClick = { viewModel.stopActiveAgent() },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Stop, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stop")
                            }
                        } else if (state.failedTurnContext != null) {
                            FilledTonalButton(
                                onClick = { viewModel.continuePausedTurn() },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Continue")
                            }
                        }
                    }

                    if (state.liveActivity.isRunning) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp),
                            progress = {
                                (state.liveActivity.activeStep.toFloat() / state.liveActivity.maxSteps.coerceAtLeast(1)).coerceIn(0.08f, 1f)
                            }
                        )
                    }
                }
            }
        }

        // Expressive Chat Stream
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
                    onOpenFile = { path -> viewModel.openFileInEditor(path, jumpToFilesTab = true) }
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
                                text = "Live XML Tool Stream",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            ActionPillsFlow(
                                pills = state.liveActionPills,
                                onOpenFile = { path -> viewModel.openFileInEditor(path, jumpToFilesTab = true) }
                            )
                        }
                    }
                }
            }
        }

        // Quick Starter Suggestions when conversation only has welcome card
        if (state.chatItems.size <= 1 && !state.liveActivity.isRunning) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Build a Material 3 Pomodoro timer with spring animations",
                    "Create a habit tracker screen with streak cards",
                    "Add a 3-tab Bottom Navigation layout with Expenses & Stats"
                ).forEach { suggestion ->
                    SuggestionChip(
                        onClick = { viewModel.sendPrompt(suggestion) },
                        label = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        // Floating Prompt Composer Bar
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
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Describe an Android screen, Compose UI, or fix...") },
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
                    modifier = Modifier.padding(bottom = 4.dp).size(46.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = "Send prompt")
                }
            }
        }
    }
}

@Composable
private fun ChatMessageCard(
    item: StudioChatItem,
    onOpenFile: (String) -> Unit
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
                            text = if (item.modelBadge.isNotBlank()) item.modelBadge else "Android Architect",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.commitId != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = item.commitId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (item.actions.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        ActionPillsFlow(pills = item.actions, onOpenFile = onOpenFile)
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
private fun ActionPillsFlow(
    pills: List<AgentActionPill>,
    onOpenFile: (String) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        pills.forEach { pill ->
            val icon = when (pill.type) {
                ToolActionType.PLAN -> Icons.Rounded.AutoAwesome
                ToolActionType.FILE_READ -> Icons.Rounded.Description
                ToolActionType.FILE_WRITE -> Icons.Rounded.Code
                ToolActionType.FILE_PATCH -> Icons.Rounded.Difference
                ToolActionType.FILE_MOVE -> Icons.Rounded.Build
                ToolActionType.FILE_DELETE -> Icons.Rounded.DeleteOutline
                ToolActionType.HISTORY_READ -> Icons.Rounded.History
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
