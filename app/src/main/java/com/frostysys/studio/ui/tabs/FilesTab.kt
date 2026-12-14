package com.frostysys.studio.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Difference
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostysys.studio.ui.StudioUiState
import com.frostysys.studio.ui.StudioViewModel
import com.frostysys.studio.ui.theme.MonoFontFamily
import com.frostysys.studio.vfs.VfsFileEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilesTab(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    var viewingEditor by remember { mutableStateOf(false) }
    var isEditingCode by remember { mutableStateOf(false) }
    var draftContent by remember(state.selectedFilePath, state.selectedFileContent) {
        mutableStateOf(state.selectedFileContent)
    }
    var searchQuery by remember { mutableStateOf("") }
    var showCommitsSheet by remember { mutableStateOf(false) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showDiffDialog by remember { mutableStateOf(false) }

    // If user jumped here from a chat action pill, open editor immediately
    LaunchedEffect(state.selectedFilePath) {
        if (state.selectedFilePath != null && state.files.any { it.path == state.selectedFilePath && it.isModified }) {
            draftContent = state.selectedFileContent
        }
    }

    if (viewingEditor && state.selectedFilePath != null) {
        CodeEditorView(
            path = state.selectedFilePath,
            content = draftContent,
            diffPreview = state.selectedFileDiff,
            isEditing = isEditingCode,
            onToggleEdit = { isEditingCode = !isEditingCode },
            onContentChange = { draftContent = it },
            onSave = {
                viewModel.saveManualFileEdit(state.selectedFilePath, draftContent)
                isEditingCode = false
            },
            onOpenDiff = { showDiffDialog = true },
            onBack = {
                isEditingCode = false
                viewingEditor = false
            }
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header bar
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Virtual Project Explorer",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = "${state.activeProject?.name ?: "Project"} · ${state.files.size} files · ${state.commits.size} snapshots",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showCommitsSheet = true }) {
                            Icon(Icons.Rounded.History, contentDescription = "Commits history")
                        }
                        FilledTonalButton(
                            onClick = { showNewFileDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("File")
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        placeholder = { Text("Filter Kotlin, XML, Gradle, or workflow files...") }
                    )
                }
            }

            val filtered = remember(state.files, searchQuery) {
                if (searchQuery.isBlank()) state.files
                else state.files.filter { it.path.contains(searchQuery, ignoreCase = true) }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.path }) { entry ->
                    FileTreeRowCard(
                        entry = entry,
                        isSelected = entry.path == state.selectedFilePath,
                        onOpen = {
                            viewModel.openFileInEditor(entry.path)
                            draftContent = state.selectedFileContent
                            viewingEditor = true
                            isEditingCode = false
                        },
                        onDelete = { viewModel.deleteVfsFile(entry.path) }
                    )
                }
            }
        }
    }

    if (showCommitsSheet) {
        val formatter = remember { SimpleDateFormat("MMM d, HH:mm:ss", Locale.US) }
        ModalBottomSheet(
            onDismissRequest = { showCommitsSheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text("/commits Snapshot History", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Restore any snapshot or let the agent recall commits via <history_read>",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.commits.reversed(), key = { it.commitId }) { snap ->
                        ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = snap.commitId,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = MonoFontFamily,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = formatter.format(Date(snap.timestampMs)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = snap.message,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${snap.changedFiles.size} file(s) touched",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        viewModel.restoreCommit(snap.commitId)
                                        showCommitsSheet = false
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (showNewFileDialog) {
        val pkgPath = (state.activeProject?.packageName ?: "com.example.aiapp").replace('.', '/')
        var relPath by remember { mutableStateOf("app/src/main/java/$pkgPath/ui/NewScreen.kt") }
        AlertDialog(
            onDismissRequest = { showNewFileDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("Create Virtual File") },
            text = {
                OutlinedTextField(
                    value = relPath,
                    onValueChange = { relPath = it },
                    label = { Text("Relative Project Path") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        viewModel.createNewVfsFile(relPath)
                        showNewFileDialog = false
                        viewingEditor = true
                        isEditingCode = true
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFileDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDiffDialog && state.selectedFileDiff != null) {
        AlertDialog(
            onDismissRequest = { showDiffDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Surgical Patch Diff Preview") },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        state.selectedFileDiff.lines().forEach { line ->
                            val color = when {
                                line.startsWith("+") -> Color(0xFF4ADE80)
                                line.startsWith("-") -> Color(0xFFF87171)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Text(
                                text = line,
                                fontFamily = MonoFontFamily,
                                fontSize = 12.sp,
                                color = color
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDiffDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun FileTreeRowCard(
    entry: VfsFileEntry,
    isSelected: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val (badgeLabel, badgeBg) = when (entry.extension) {
        "kt" -> "KT" to Color(0xFF6366F1)
        "xml" -> "XML" to Color(0xFF0EA5E9)
        "kts" -> "KTS" to Color(0xFF10B981)
        "yml", "yaml" -> "YML" to Color(0xFFF59E0B)
        else -> entry.extension.uppercase(Locale.US).take(3).ifBlank { "TXT" } to Color(0xFF64748B)
    }

    val fileName = entry.path.substringAfterLast('/')
    val parentDir = entry.path.substringBeforeLast('/', "")

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = badgeBg.copy(alpha = 0.18f)
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = badgeBg,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (entry.isModified) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "MODIFIED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (parentDir.isNotBlank()) "$parentDir · ${entry.lineCount} lines" else "${entry.lineCount} lines",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!entry.path.endsWith("MainActivity.kt") && !entry.path.endsWith("AndroidManifest.xml")) {
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete file",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeEditorView(
    path: String,
    content: String,
    diffPreview: String?,
    isEditing: Boolean,
    onToggleEdit: () -> Unit,
    onContentChange: (String) -> Unit,
    onSave: () -> Unit,
    onOpenDiff: () -> Unit,
    onBack: () -> Unit
) {
    val lines = remember(content) { content.replace("\r\n", "\n").split("\n") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back to file tree")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = path.substringAfterLast('/'),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$path (${lines.size} lines)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!diffPreview.isNullOrBlank()) {
                    IconButton(onClick = onOpenDiff) {
                        Icon(Icons.Rounded.Difference, contentDescription = "Diff preview")
                    }
                }
                if (isEditing) {
                    FilledTonalButton(
                        onClick = onSave,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                } else {
                    OutlinedButton(
                        onClick = onToggleEdit,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                }
            }
        }

        if (isEditing) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                BasicTextField(
                    value = content,
                    onValueChange = onContentChange,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = TextStyle(
                        fontFamily = MonoFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
                )
            }
        } else {
            val hScroll = rememberScrollState()
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                items(lines.indices.toList()) { idx ->
                    val lineText = lines[idx]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${idx + 1}".padStart(4, ' '),
                            fontFamily = MonoFontFamily,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.width(38.dp)
                        )
                        Text(
                            text = highlightCodeLine(lineText, MaterialTheme.colorScheme.onSurface),
                            fontFamily = MonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            softWrap = false,
                            modifier = Modifier.horizontalScroll(hScroll)
                        )
                    }
                }
            }
        }
    }
}

private val KOTLIN_KEYWORDS = setOf(
    "package", "import", "class", "object", "interface", "fun", "val", "var", "return",
    "if", "else", "when", "for", "while", "try", "catch", "private", "public", "internal",
    "override", "suspend", "data", "sealed", "enum", "companion", "true", "false", "null"
)

private fun highlightCodeLine(line: String, defaultColor: Color): AnnotatedString {
    val trimmed = line.trimStart()
    if (trimmed.startsWith("//") || trimmed.startsWith("/*") || trimmed.startsWith("*")) {
        return buildAnnotatedString {
            pushStyle(SpanStyle(color = Color(0xFF7B879E)))
            append(line)
            pop()
        }
    }
    return buildAnnotatedString {
        append(line)
        // Highlight annotations (@Composable, @OptIn, etc.)
        Regex("@[A-Za-z0-9_]+").findAll(line).forEach { m ->
            addStyle(SpanStyle(color = Color(0xFFFBBF24)), m.range.first, m.range.last + 1)
        }
        // Highlight string literals
        Regex("\"([^\"\\\\]|\\\\.)*\"").findAll(line).forEach { m ->
            addStyle(SpanStyle(color = Color(0xFF4ADE80)), m.range.first, m.range.last + 1)
        }
        // Highlight keywords
        Regex("\\b[a-z]+\\b").findAll(line).forEach { m ->
            if (m.value in KOTLIN_KEYWORDS) {
                addStyle(SpanStyle(color = Color(0xFF93C5FD), fontWeight = FontWeight.SemiBold), m.range.first, m.range.last + 1)
            }
        }
        // Highlight XML tags
        Regex("</?[A-Za-z0-9_.:-]+").findAll(line).forEach { m ->
            addStyle(SpanStyle(color = Color(0xFF67E8F9)), m.range.first, m.range.last + 1)
        }
    }
}
