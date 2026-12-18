package com.frostysys.studio.kmp

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KmpFilesTab(
    state: KmpStudioUiState,
    controller: KmpStudioController
) {
    var showNewFileDialog by remember { mutableStateOf(false) }
    var newFilePath by remember { mutableStateOf("app/src/main/java/com/example/aiapp/ui/NewScreen.kt") }
    var showCommitsSheet by remember { mutableStateOf(false) }
    var editorText by remember(state.selectedFilePath, state.selectedFileContent) {
        mutableStateOf(state.selectedFileContent)
    }
    val mono = kmpMonoFontFamily()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= 780.dp
        if (wide) {
            Row(modifier = Modifier.fillMaxSize()) {
                KmpFileTreePane(
                    state = state,
                    controller = controller,
                    onNewFile = { showNewFileDialog = true },
                    onOpenCommits = { showCommitsSheet = true },
                    modifier = Modifier.width(300.dp).fillMaxHeight()
                )
                KmpEditorPane(
                    selectedPath = state.selectedFilePath,
                    editorText = editorText,
                    onEditorChange = { editorText = it },
                    onSave = { state.selectedFilePath?.let { controller.saveManualFileEdit(it, editorText) } },
                    mono = mono,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        } else {
            var editingOnMobile by remember { mutableStateOf(false) }
            if (editingOnMobile && state.selectedFilePath != null) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { editingOnMobile = false }) { Text("Files") }
                        Spacer(Modifier.weight(1f))
                    }
                    KmpEditorPane(
                        selectedPath = state.selectedFilePath,
                        editorText = editorText,
                        onEditorChange = { editorText = it },
                        onSave = { controller.saveManualFileEdit(state.selectedFilePath, editorText) },
                        mono = mono,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            } else {
                KmpFileTreePane(
                    state = state,
                    controller = controller,
                    onNewFile = { showNewFileDialog = true },
                    onOpenCommits = { showCommitsSheet = true },
                    onFileOpened = { editingOnMobile = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (showNewFileDialog) {
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            title = { Text("New Workspace File") },
            text = {
                OutlinedTextField(
                    value = newFilePath,
                    onValueChange = { newFilePath = it },
                    label = { Text("Relative path") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    controller.createNewVfsFile(newFilePath)
                    showNewFileDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCommitsSheet) {
        ModalBottomSheet(onDismissRequest = { showCommitsSheet = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Project Snapshots & /commits", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.commits.reversed(), key = { it.commitId }) { snap ->
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(snap.commitId, fontFamily = mono, style = MaterialTheme.typography.labelLarge)
                                    Text(snap.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                FilledTonalButton(onClick = {
                                    controller.restoreCommit(snap.commitId)
                                    showCommitsSheet = false
                                }) {
                                    Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore")
                                }
                            }
                        }
                    }
                    if (state.historyCommits.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(8.dp))
                            Text("Archived Chat Memory", style = MaterialTheme.typography.titleMedium)
                        }
                        items(state.historyCommits.reversed(), key = { "arch_${it.commitId}" }) { arch ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                    Text(arch.commitId, fontFamily = mono, style = MaterialTheme.typography.labelMedium)
                                    Text(arch.summary, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KmpFileTreePane(
    state: KmpStudioUiState,
    controller: KmpStudioController,
    onNewFile: () -> Unit,
    onOpenCommits: () -> Unit,
    onFileOpened: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val mono = kmpMonoFontFamily()
    Column(modifier = modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Files", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = onOpenCommits) { Icon(Icons.Rounded.History, contentDescription = "Commits") }
            IconButton(onClick = onNewFile) { Icon(Icons.Rounded.Add, contentDescription = "New File") }
        }
        Spacer(Modifier.height(6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.files, key = { it.path }) { entry ->
                val isSelected = entry.path == state.selectedFilePath
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = {
                        controller.openFileInEditor(entry.path)
                        onFileOpened()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Description, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.path.substringAfterLast('/'),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${entry.path} · ${entry.lineCount}L" +
                                    (if (isSelected) " [OPEN]" else "") +
                                    (if (entry.lineCount == 0) " [EMPTY]" else "") +
                                    (if (entry.lineCount > 500) " [LARGE >500L]" else "") +
                                    (if (entry.isModified) " [MODIFIED]" else ""),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = mono,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { controller.deleteVfsFile(entry.path) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KmpEditorPane(
    selectedPath: String?,
    editorText: String,
    onEditorChange: (String) -> Unit,
    onSave: () -> Unit,
    mono: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = selectedPath ?: "Select a file",
                fontFamily = mono,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            FilledTonalButton(onClick = onSave, enabled = selectedPath != null) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save")
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(18.dp))
                .padding(8.dp)
        ) {
            OutlinedTextField(
                value = editorText,
                onValueChange = onEditorChange,
                textStyle = TextStyle(fontFamily = mono, fontSize = 12.5.sp, lineHeight = 18.sp),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
