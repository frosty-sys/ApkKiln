package com.frostysys.studio.ui.tabs

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.frostysys.studio.build.BuildMode
import com.frostysys.studio.build.BuildStatus
import com.frostysys.studio.build.BuildStepProgress
import com.frostysys.studio.ui.StudioTabDestination
import com.frostysys.studio.ui.StudioUiState
import com.frostysys.studio.ui.StudioViewModel
import com.frostysys.studio.ui.theme.MonoFontFamily

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BuildTab(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val build = state.buildState
    val isBusy = build.status in setOf(
        BuildStatus.PUSHING,
        BuildStatus.QUEUED,
        BuildStatus.BUILDING,
        BuildStatus.DOWNLOADING
    )

    val projectPreviewInfo = remember(state.files, state.activeProject) {
        val filesMap = viewModel.getVfsFilesSnapshot()
        val composables = filesMap.values.flatMap { code ->
            Regex("@Composable\\s+fun\\s+([A-Za-z0-9_]+)").findAll(code).map { it.groupValues[1] }.toList()
        }.distinct()
        val m3Components = listOf(
            "Scaffold", "TopAppBar", "LargeTopAppBar", "NavigationBar", "ElevatedCard",
            "FloatingActionButton", "SingleChoiceSegmentedButtonRow", "ModalBottomSheet"
        ).filter { comp -> filesMap.values.any { it.contains(comp) } }
        composables to m3Components
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Build & Preview",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Dual APK compiler: GitHub Actions Cloud or On-Device Local toolchain",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(14.dp))

            // Expressive Segmented Mode Switcher
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = build.mode == BuildMode.GITHUB_CLOUD,
                    onClick = { viewModel.setBuildMode(BuildMode.GITHUB_CLOUD) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text("GitHub Cloud")
                }
                SegmentedButton(
                    selected = build.mode == BuildMode.ON_DEVICE_LOCAL,
                    onClick = { viewModel.setBuildMode(BuildMode.ON_DEVICE_LOCAL) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.Smartphone, null, modifier = Modifier.size(18.dp)) }
                ) {
                    Text("On-Device Local")
                }
            }
        }

        // Mode-Specific Config & Action Card
        item {
            ElevatedCard(shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    if (build.mode == BuildMode.GITHUB_CLOUD) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mode A · GitHub Actions Cloud",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = state.gitHubState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (state.gitHubState.hasPersistentKeystore) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.VerifiedUser,
                                        null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (state.gitHubState.hasPersistentKeystore) "Persistent Key" else "Ephemeral Key",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (!state.gitHubState.hasPat) {
                                        viewModel.selectTab(StudioTabDestination.MODELS)
                                        viewModel.showMessage("Add your GitHub PAT in Models & Keys first.")
                                    } else {
                                        viewModel.startApkBuild(BuildMode.GITHUB_CLOUD, jumpToBuildTab = false)
                                    }
                                },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.gitHubState.hasPat) "Build Signed APK" else "Connect GitHub")
                            }

                            if (state.gitHubState.hasPat && !state.gitHubState.hasPersistentKeystore) {
                                FilledTonalButton(
                                    onClick = { viewModel.triggerPersistentKeystoreWorkflow() },
                                    enabled = !state.isSettingUpKeystore && !isBusy,
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Rounded.Key, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (state.isSettingUpKeystore) "Setting up..." else "1-Tap Keystore")
                                }
                            }
                        }
                    } else {
                        val tc = state.localToolchain
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mode B · On-Device Local Builder",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Offline incremental pipeline: aapt2 -> kotlinc -> d8 -> apksigner",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        if (tc != null) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ToolchainBadge("aapt2", tc.hasAapt2)
                                ToolchainBadge("kotlinc", tc.hasKotlinc)
                                ToolchainBadge("d8", tc.hasD8)
                                ToolchainBadge("android.jar", tc.hasAndroidJar)
                                ToolchainBadge("local_release.p12", tc.hasLocalKeystore)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "SDK dir: ${tc.sdkDir}\nKeystore SHA-256: ${tc.keystoreFingerprint}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = MonoFontFamily,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.startApkBuild(BuildMode.ON_DEVICE_LOCAL, jumpToBuildTab = false) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Build, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Compile Local APK")
                            }
                            if (tc?.hasLocalKeystore != true) {
                                OutlinedButton(
                                    onClick = { viewModel.ensureLocalKeystore() },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Icon(Icons.Rounded.Key, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Init Key")
                                }
                            }
                        }
                    }

                    // 1-Tap Install APK CTA when build succeeded
                    if (build.status == BuildStatus.SUCCEEDED && !build.outputApkPath.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = { viewModel.installBuiltApk() },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.InstallMobile, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Install Signed APK (PackageInstaller)")
                        }
                    }

                    // Compiler Error Self-Healing CTA
                    if (build.status == BuildStatus.FAILED && !build.compilerErrorSummary.isNullOrBlank()) {
                        Spacer(Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = { viewModel.healBuildErrorWithArchitect() },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Auto-Heal Error with Architect")
                        }
                    }
                }
            }
        }

        // Live Step Progress & Compiler Console
        if (build.steps.isNotEmpty() || build.logs.isNotEmpty()) {
            item {
                ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = build.headline,
                            style = MaterialTheme.typography.titleMedium,
                            color = when (build.status) {
                                BuildStatus.SUCCEEDED -> Color(0xFF4ADE80)
                                BuildStatus.FAILED -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                        if (build.steps.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            build.steps.forEach { step ->
                                BuildStepRow(step)
                            }
                        }
                        if (build.logs.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.surfaceContainerLowest,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = build.logs.takeLast(24).joinToString("\n"),
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Compose Structure & Screen Preview Inspector
        item {
            ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Visibility,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Compose Architecture Inspector", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Package: ${state.activeProject?.packageName ?: "com.example.aiapp"} · compileSdk 35 · minSdk 26",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Detected @Composable Screens", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        projectPreviewInfo.first.ifEmpty { listOf("MainScreen") }.forEach { screen ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "$screen()",
                                    fontFamily = MonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    if (projectPreviewInfo.second.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("Material 3 Expressive Components", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            projectPreviewInfo.second.forEach { widget ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = widget,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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

@Composable
private fun ToolchainBadge(label: String, ready: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (ready) Color(0xFF10B981).copy(alpha = 0.18f)
        else MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.Pending,
                contentDescription = null,
                tint = if (ready) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun BuildStepRow(step: BuildStepProgress) {
    val icon = when {
        step.conclusion == "success" -> Icons.Rounded.CheckCircle
        step.conclusion == "failure" -> Icons.Rounded.Error
        step.status == "in_progress" -> Icons.Rounded.PlayArrow
        else -> Icons.Rounded.Pending
    }
    val tint = when {
        step.conclusion == "success" -> Color(0xFF4ADE80)
        step.conclusion == "failure" -> MaterialTheme.colorScheme.error
        step.status == "in_progress" -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = step.name,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = step.conclusion ?: step.status,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}
