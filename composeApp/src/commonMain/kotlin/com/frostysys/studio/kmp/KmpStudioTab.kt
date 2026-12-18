package com.frostysys.studio.kmp

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KmpStudioTab(
    state: KmpStudioUiState,
    controller: KmpStudioController
) {
    var promptText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val mono = kmpMonoFontFamily()

    LaunchedEffect(state.chatItems.size, state.liveActionPills.size) {
        if (state.chatItems.isNotEmpty()) {
            listState.animateScrollToItem((state.chatItems.size - 1).coerceAtLeast(0))
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick Action Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.noReasoningEnabled,
                onClick = { controller.toggleNoReasoning() },
                label = { Text("No Reasoning") },
                leadingIcon = { Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = { controller.undoLastTurn() },
                enabled = state.commits.size >= 2 && !state.liveActivity.isRunning,
                label = { Text("Undo Turn") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Undo, null, modifier = Modifier.size(16.dp)) }
            )
            val modCount = state.files.count { it.isModified }
            AssistChip(
                onClick = { controller.selectTab(StudioTabDestination.FILES) },
                label = { Text(if (modCount > 0) "${state.files.size} files · $modCount mod" else "${state.files.size} files") },
                leadingIcon = { Icon(Icons.Rounded.Description, null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = { controller.startCloudApkBuild(jumpToBuildTab = true) },
                label = { Text("Cloud APK") },
                leadingIcon = { Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(16.dp)) }
            )
        }

        // Chat & XML Action Stream
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.chatItems, key = { it.id }) { item ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (item.isUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (item.isUser) 20.dp else 6.dp,
                            bottomEnd = if (item.isUser) 6.dp else 20.dp
                        ),
                        color = if (item.isUser) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(if (item.isUser) 0.86f else 0.96f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            if (!item.isUser && item.modelBadge.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = item.modelBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    item.commitId?.let { cid ->
                                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                            Text(
                                                text = cid,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = mono,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                            }
                            Text(
                                text = item.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (item.isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            if (item.actions.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item.actions.forEach { pill ->
                                        KmpActionPillCard(
                                            pill = pill,
                                            onOpenFile = { p -> controller.openFileInEditor(p, jumpToFiles = true) },
                                            onRevertPatch = { controller.revertPatchAction(item.id, pill.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.chatItems.size <= 1 && !state.liveActivity.isRunning) {
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Build a Material 3 Expressive Habit Tracker",
                            "Add a bottom navigation bar with 3 screens",
                            "Add dark/light theme switcher to MainScreen"
                        ).forEach { suggestion ->
                            AssistChip(
                                onClick = { controller.sendPrompt(suggestion) },
                                label = { Text(suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                }
            }

            if (state.liveActivity.isRunning) {
                item {
                    ElevatedCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.5.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(state.liveActivity.currentMicroTask, style = MaterialTheme.typography.titleSmall)
                                    if (state.liveActivity.activeModelName.isNotBlank()) {
                                        Text(
                                            text = "${state.liveActivity.activeTier.label} · ${state.liveActivity.activeModelName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { controller.stopActiveAgent() }) {
                                    Icon(Icons.Rounded.Stop, contentDescription = "Stop")
                                }
                            }
                            if (state.liveActionPills.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                state.liveActionPills.takeLast(4).forEach { pill ->
                                    KmpActionPillCard(
                                        pill = pill,
                                        onOpenFile = { p -> controller.openFileInEditor(p, jumpToFiles = true) },
                                        onRevertPatch = null
                                    )
                                }
                            }
                        }
                    }
                }
            }

            state.failedTurnContext?.let { failed ->
                item {
                    var modelPickerOpen by remember { mutableStateOf(false) }
                    val enabledModels = state.providers.filter { it.enabled }
                    var selectedProvider by remember(failed) {
                        mutableStateOf(enabledModels.firstOrNull { !it.isFreeZeroKey } ?: enabledModels.firstOrNull())
                    }
                    ElevatedCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(8.dp))
                                Text("Turn Interrupted", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(failed.errorReason, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalButton(onClick = { controller.continuePausedTurn(selectedProvider?.id) }) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Continue")
                                }
                                OutlinedButton(onClick = { selectedProvider?.let { controller.retryPausedTurnWithModel(it.id) } }) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Retry")
                                }
                                Box {
                                    OutlinedButton(onClick = { modelPickerOpen = true }) {
                                        Text(selectedProvider?.displayName ?: "Model", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    DropdownMenu(expanded = modelPickerOpen, onDismissRequest = { modelPickerOpen = false }) {
                                        enabledModels.forEach { p ->
                                            DropdownMenuItem(
                                                text = { Text("${p.displayName} (${p.selectedModel})") },
                                                onClick = {
                                                    selectedProvider = p
                                                    modelPickerOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prompt Input Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = { Text("Describe your Android app or /commits...") },
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(
                    onClick = {
                        val toSend = promptText
                        promptText = ""
                        controller.sendPrompt(toSend)
                    },
                    enabled = promptText.isNotBlank() && !state.liveActivity.isRunning,
                    modifier = Modifier.size(50.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
private fun KmpActionPillCard(
    pill: AgentActionPill,
    onOpenFile: (String) -> Unit,
    onRevertPatch: (() -> Unit)?
) {
    var expanded by remember { mutableStateOf(false) }
    val mono = kmpMonoFontFamily()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = when (pill.type) {
                        ToolActionType.FILE_PATCH -> Icons.Rounded.Difference
                        ToolActionType.FILE_WRITE -> Icons.Rounded.Code
                        ToolActionType.PLAN -> Icons.Rounded.Memory
                        ToolActionType.HISTORY_READ -> Icons.Rounded.History
                        else -> Icons.Rounded.Description
                    },
                    contentDescription = null,
                    tint = if (pill.success) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = pill.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (pill.linesAdded > 0 || pill.linesRemoved > 0) {
                    Text(
                        text = "+${pill.linesAdded}/-${pill.linesRemoved}",
                        fontFamily = mono,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF4ADE80),
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(6.dp))
                }
                if (pill.type == ToolActionType.FILE_PATCH && pill.success && !pill.reverted && pill.matchedOriginal != null && onRevertPatch != null) {
                    TextButton(onClick = onRevertPatch, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Revert", style = MaterialTheme.typography.labelSmall)
                    }
                } else if (pill.reverted) {
                    Text("Reverted", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    if (pill.detail.isNotBlank()) {
                        Text(pill.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    pill.targetPath?.let { path ->
                        TextButton(onClick = { onOpenFile(path) }, contentPadding = PaddingValues(0.dp)) {
                            Text("Open $path")
                        }
                    }
                }
            }
        }
    }
}
