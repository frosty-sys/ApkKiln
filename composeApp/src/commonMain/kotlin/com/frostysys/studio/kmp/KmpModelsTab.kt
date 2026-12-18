package com.frostysys.studio.kmp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KmpModelsTab(
    state: KmpStudioUiState,
    controller: KmpStudioController
) {
    val freeProviders = remember(state.providers) { state.providers.filter { it.isFreeZeroKey } }
    val byokProviders = remember(state.providers) { state.providers.filter { !it.isFreeZeroKey } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tier Routing Card
        item {
            KmpTierRoutingCard(state = state, controller = controller)
        }

        // GitHub Connection Card
        item {
            KmpGitHubConnectionCard(state = state, controller = controller)
        }

        // Zero-Key Free Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Zero-Key Free AI Providers", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { controller.resetFreeReliabilityScores() }) {
                    Text("Reset Scores")
                }
            }
        }

        items(freeProviders, key = { it.id }) { cfg ->
            KmpProviderCard(
                cfg = cfg,
                isFetching = state.fetchingModelsProviderId == cfg.id,
                controller = controller
            )
        }

        // BYOK & LAN Ollama Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("BYOK Cloud & LAN Ollama", style = MaterialTheme.typography.titleMedium)
            }
        }

        items(byokProviders, key = { it.id }) { cfg ->
            KmpProviderCard(
                cfg = cfg,
                isFetching = state.fetchingModelsProviderId == cfg.id,
                controller = controller
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KmpTierRoutingCard(
    state: KmpStudioUiState,
    controller: KmpStudioController
) {
    val routing = state.tierRouting
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("AI Tier Routing", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("Single Model", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = routing.singleModelMode,
                    onCheckedChange = { checked ->
                        controller.updateTierRouting(routing.copy(singleModelMode = checked))
                    }
                )
            }

            if (routing.singleModelMode) {
                KmpProviderPickerRow(
                    label = "All Tiers",
                    selectedId = routing.singleModelProviderId,
                    providers = state.providers,
                    onSelect = { id -> controller.updateTierRouting(routing.copy(singleModelProviderId = id)) }
                )
            } else {
                KmpProviderPickerRow(
                    label = "ARCHITECT",
                    selectedId = routing.architectProviderId,
                    providers = state.providers,
                    onSelect = { id -> controller.updateTierRouting(routing.copy(architectProviderId = id)) }
                )
                KmpProviderPickerRow(
                    label = "BUILDER",
                    selectedId = routing.builderProviderId,
                    providers = state.providers,
                    onSelect = { id -> controller.updateTierRouting(routing.copy(builderProviderId = id)) }
                )
                KmpProviderPickerRow(
                    label = "WORKER",
                    selectedId = routing.workerProviderId,
                    providers = state.providers,
                    onSelect = { id -> controller.updateTierRouting(routing.copy(workerProviderId = id)) }
                )
            }
        }
    }
}

@Composable
private fun KmpProviderPickerRow(
    label: String,
    selectedId: String,
    providers: List<ProviderConfig>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = providers.firstOrNull { it.id == selectedId }?.displayName ?: selectedId
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        BoxWrapper {
            FilledTonalButton(onClick = { expanded = true }) {
                Text(selectedName)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                providers.forEach { p ->
                    DropdownMenuItem(
                        text = { Text("${p.displayName} (${p.selectedModel})") },
                        onClick = {
                            onSelect(p.id)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxWrapper(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box { content() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KmpProviderCard(
    cfg: ProviderConfig,
    isFetching: Boolean,
    controller: KmpStudioController
) {
    var baseUrl by remember(cfg.id, cfg.baseUrl) { mutableStateOf(cfg.baseUrl) }
    var modelId by remember(cfg.id, cfg.selectedModel) { mutableStateOf(cfg.selectedModel) }
    var apiKey by remember(cfg.id, cfg.apiKey) { mutableStateOf(cfg.apiKey) }
    var showModelsMenu by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(cfg.displayName, style = MaterialTheme.typography.titleSmall)
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = cfg.effectiveTier().label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Switch(
                    checked = cfg.enabled,
                    onCheckedChange = { controller.updateProvider(cfg.kind, enabled = it) }
                )
            }

            if (!cfg.isFreeZeroKey) {
                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = {
                        baseUrl = it
                        controller.updateProvider(cfg.kind, baseUrl = it)
                    },
                    label = { Text("Base URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (cfg.kind != ProviderKind.OLLAMA_LAN && cfg.kind != ProviderKind.LOCALHOST) {
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = {
                            apiKey = it
                            controller.updateProvider(cfg.kind, apiKey = it)
                        },
                        label = { Text("API Key (stored locally in browser)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = modelId,
                    onValueChange = {
                        modelId = it
                        controller.updateProvider(cfg.kind, modelId = it)
                    },
                    label = { Text("Model ID") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                BoxWrapper {
                    OutlinedButton(onClick = { showModelsMenu = true }) {
                        Text("Pick")
                    }
                    DropdownMenu(expanded = showModelsMenu, onDismissRequest = { showModelsMenu = false }) {
                        cfg.availableModels.forEach { m ->
                            DropdownMenuItem(
                                text = { Text(m) },
                                onClick = {
                                    modelId = m
                                    controller.updateProvider(cfg.kind, modelId = m)
                                    showModelsMenu = false
                                }
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = { controller.fetchModels(cfg.kind) },
                    enabled = !isFetching
                ) {
                    if (isFetching) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Fetch Models")
                }

                ModelSmartnessTier.entries.forEach { tier ->
                    val selected = cfg.hasManualTierOverride && cfg.assignedTier == tier
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) {
                                controller.updateProvider(cfg.kind, clearTierOverride = true)
                            } else {
                                controller.updateProvider(cfg.kind, tierOverride = tier)
                            }
                        },
                        label = { Text(tier.label) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KmpGitHubConnectionCard(
    state: KmpStudioUiState,
    controller: KmpStudioController
) {
    val gh = state.gitHubState
    var pat by remember { mutableStateOf("") }
    var repo by remember(gh.repoName) { mutableStateOf(gh.repoName) }
    var branch by remember(gh.branch) { mutableStateOf(gh.branch) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (gh.verified) Icons.Rounded.CheckCircle else Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    tint = if (gh.verified) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("GitHub Cloud APK Connection", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = gh.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (gh.verified) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = pat,
                onValueChange = { pat = it },
                label = { Text(if (gh.hasPat) "GitHub PAT (saved — paste to replace)" else "GitHub Personal Access Token") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = repo,
                    onValueChange = { repo = it },
                    label = { Text("Repository") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = branch,
                    onValueChange = { branch = it },
                    label = { Text("Branch") },
                    singleLine = true,
                    modifier = Modifier.width(120.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { controller.saveAndVerifyGitHub(pat, repo, branch) },
                    modifier = Modifier.testTag("verify_github_button")
                ) {
                    Text("Save & Verify")
                }
                OutlinedButton(
                    onClick = { kmpOpenExternalUrl(KmpGitHubActionsBuilder.PAT_CREATION_DEEP_LINK) }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create GitHub Token")
                }
                if (gh.hasPat) {
                    TextButton(onClick = { controller.disconnectGitHub() }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Disconnect")
                    }
                }
            }
        }
    }
}
