package com.frostysys.studio.ui.tabs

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frostysys.studio.ai.ModelSmartnessTier
import com.frostysys.studio.ai.ProviderConfig
import com.frostysys.studio.ai.ProviderKind
import com.frostysys.studio.builder.GitHubActionsBuilder
import com.frostysys.studio.ui.StudioUiState
import com.frostysys.studio.ui.StudioViewModel
import com.frostysys.studio.ui.theme.MonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModelsTab(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val freeProviders = remember(state.providers) { state.providers.filter { it.kind.isFreeZeroKey } }
    val byokAndLocalProviders = remember(state.providers) { state.providers.filterNot { it.kind.isFreeZeroKey } }
    val routingOptions = remember(state.providers) {
        listOf("auto_free" to "Auto Free Pool") +
            state.providers.map { it.kind.id to "${it.kind.displayName} (${it.modelId.substringAfterLast('/')})" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Models & Keys", style = MaterialTheme.typography.headlineMedium)
        }

        // Smartness-Tier Routing Card
        item {
            ElevatedCard(shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Tier Routing", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Single-Model Mode",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = state.tierRouting.singleModelRepeatMode,
                            onCheckedChange = { checked ->
                                viewModel.updateTierRouting(state.tierRouting.copy(singleModelRepeatMode = checked))
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    if (state.tierRouting.singleModelRepeatMode) {
                        TierDropdownSelector(
                            label = "Active Model",
                            selectedId = state.tierRouting.singleModelProviderId,
                            options = routingOptions,
                            onSelect = { id ->
                                viewModel.updateTierRouting(state.tierRouting.copy(singleModelProviderId = id))
                            }
                        )
                    } else {
                        TierDropdownSelector(
                            label = ModelSmartnessTier.ARCHITECT.badge,
                            selectedId = state.tierRouting.architectProviderId,
                            options = routingOptions,
                            onSelect = { id ->
                                viewModel.updateTierRouting(state.tierRouting.copy(architectProviderId = id))
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        TierDropdownSelector(
                            label = ModelSmartnessTier.BUILDER.badge,
                            selectedId = state.tierRouting.builderProviderId,
                            options = routingOptions,
                            onSelect = { id ->
                                viewModel.updateTierRouting(state.tierRouting.copy(builderProviderId = id))
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        TierDropdownSelector(
                            label = ModelSmartnessTier.WORKER.badge,
                            selectedId = state.tierRouting.workerProviderId,
                            options = routingOptions,
                            onSelect = { id ->
                                viewModel.updateTierRouting(state.tierRouting.copy(workerProviderId = id))
                            }
                        )
                    }
                }
            }
        }

        // GitHub Connection Card with 2-Tap PAT Deep Link
        item {
            GitHubConnectionCard(state = state, viewModel = viewModel)
        }

        // Zero-Key Free Providers
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Zero-Key Free", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { viewModel.resetFreeReliabilityScores() }) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
            }
        }

        items(freeProviders, key = { it.kind.id }) { config ->
            ProviderConfigCard(
                config = config,
                isFetching = state.fetchingModelsProviderId == config.kind.id,
                onUpdate = { enabled, url, model, key, tier, clearTier ->
                    viewModel.updateProvider(config.kind, enabled, url, model, key, tier, clearTier)
                },
                onFetchModels = { viewModel.fetchModels(config.kind) }
            )
        }

        // BYOK & Local Presets
        item {
            Spacer(Modifier.height(4.dp))
            Text("BYOK & Local", style = MaterialTheme.typography.titleLarge)
        }

        items(byokAndLocalProviders, key = { it.kind.id }) { config ->
            ProviderConfigCard(
                config = config,
                isFetching = state.fetchingModelsProviderId == config.kind.id,
                onUpdate = { enabled, url, model, key, tier, clearTier ->
                    viewModel.updateProvider(config.kind, enabled, url, model, key, tier, clearTier)
                },
                onFetchModels = { viewModel.fetchModels(config.kind) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderConfigCard(
    config: ProviderConfig,
    isFetching: Boolean,
    onUpdate: (
        enabled: Boolean?,
        baseUrl: String?,
        modelId: String?,
        apiKey: String?,
        tierOverride: ModelSmartnessTier?,
        clearTierOverride: Boolean
    ) -> Unit,
    onFetchModels: () -> Unit
) {
    var modelInput by remember(config.kind.id, config.modelId) { mutableStateOf(config.modelId) }
    var baseUrlInput by remember(config.kind.id, config.baseUrl) { mutableStateOf(config.baseUrl) }
    var apiKeyInput by remember(config.kind.id) { mutableStateOf("") }

    ElevatedCard(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = config.kind.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (config.kind.isFreeZeroKey) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${config.reliabilityScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    } else if (config.hasApiKey) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = "Key saved",
                            tint = Color(0xFF4ADE80),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = { onUpdate(it, null, null, null, null, false) }
                )
            }

            // Smartness Tier Override Chips
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ModelSmartnessTier.entries.forEach { tier ->
                    val selected = config.assignedTier == tier
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected && config.hasManualTierOverride) {
                                onUpdate(null, null, null, null, null, true)
                            } else {
                                onUpdate(null, null, null, null, tier, false)
                            }
                        },
                        label = { Text(tier.badge, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (!config.kind.isFreeZeroKey && (config.kind.isLocalPreset || config.kind == ProviderKind.CUSTOM)) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = baseUrlInput,
                    onValueChange = {
                        baseUrlInput = it
                        onUpdate(null, it, null, null, null, false)
                    },
                    label = { Text("Base URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            if (!config.kind.isFreeZeroKey && (config.kind.requiresApiKey || config.kind == ProviderKind.CUSTOM)) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = {
                            Text(if (config.hasApiKey) "API Key saved" else "API Key")
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    FilledTonalButton(
                        onClick = {
                            if (apiKeyInput.isNotBlank()) {
                                onUpdate(true, null, null, apiKeyInput, null, false)
                                apiKeyInput = ""
                            }
                        },
                        enabled = apiKeyInput.isNotBlank(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save")
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = modelInput,
                    onValueChange = {
                        modelInput = it
                        onUpdate(null, null, it, null, null, false)
                    },
                    label = { Text("Model ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedButton(
                    onClick = onFetchModels,
                    enabled = !isFetching,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    modifier = Modifier.testTag("fetch_models_${config.kind.id}")
                ) {
                    if (isFetching) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text("Fetch")
                }
            }

            if (config.fetchedModels.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    config.fetchedModels.take(8).forEach { id ->
                        AssistChip(
                            onClick = {
                                modelInput = id
                                onUpdate(null, null, id, null, null, false)
                            },
                            label = {
                                Text(
                                    text = id.substringAfterLast('/'),
                                    fontFamily = MonoFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GitHubConnectionCard(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val uriHandler = LocalUriHandler.current
    val gh = state.gitHubState
    var patInput by remember { mutableStateOf("") }
    var repoInput by remember(gh.repoName) { mutableStateOf(gh.repoName) }
    var branchInput by remember(gh.branch) { mutableStateOf(gh.branch) }

    ElevatedCard(shape = RoundedCornerShape(26.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (gh.verified) Icons.Rounded.CloudDone else Icons.Rounded.Key,
                    null,
                    tint = if (gh.verified) Color(0xFF4ADE80) else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("GitHub Connection", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = gh.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (gh.hasPat) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = { runCatching { uriHandler.openUri(GitHubActionsBuilder.PAT_CREATION_DEEP_LINK) } },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("github_generate_pat_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Generate GitHub PAT (repo + workflow)")
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = patInput,
                onValueChange = { patInput = it },
                label = {
                    Text(if (gh.hasPat) "PAT saved (paste to replace)" else "GitHub PAT")
                },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("github_pat_input"),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    label = { Text("Repo") },
                    singleLine = true,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = branchInput,
                    onValueChange = { branchInput = it },
                    label = { Text("Branch") },
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        viewModel.saveAndVerifyGitHub(patInput.ifBlank { null }, repoInput, branchInput)
                        patInput = ""
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("github_save_verify_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save & Verify")
                }
                if (gh.hasPat) {
                    OutlinedButton(
                        onClick = { viewModel.triggerPersistentKeystoreWorkflow() },
                        enabled = !state.isSettingUpKeystore,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (gh.hasPersistentKeystore) "Rotate Key" else "1-Tap Key")
                    }
                    TextButton(onClick = { viewModel.disconnectGitHub() }) {
                        Text("Clear", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun TierDropdownSelector(
    label: String,
    selectedId: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedId }?.second ?: selectedId

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Box {
            Surface(
                onClick = { expanded = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Rounded.ExpandMore, null)
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { (id, title) ->
                    DropdownMenuItem(
                        text = { Text(title) },
                        onClick = {
                            expanded = false
                            onSelect(id)
                        }
                    )
                }
            }
        }
    }
}
