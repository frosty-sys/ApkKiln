package com.frostysys.studio.kmp

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

data class KmpCompletionResult(
    val text: String,
    val providerId: String,
    val providerName: String,
    val modelId: String,
    val finishReason: String,
    val tokensPerSecond: Double
)

@Serializable
private data class ReliabilityStat(
    val successes: Int = 0,
    val failures: Int = 0,
    val ewmaLatencyMs: Double = 1800.0
)

class KmpAiRouter {
    private val json = Json { ignoreUnknownKeys = true }
    private var providers: List<ProviderConfig> = loadProviders()
    private var tierRouting: TierRoutingConfig = loadRouting()
    private var noReasoning: Boolean = kmpLoadStorage(KEY_NO_REASONING) == "true"
    private val reliabilityStats = mutableMapOf<String, ReliabilityStat>()

    private fun loadProviders(): List<ProviderConfig> {
        val defaults = ProviderKind.entries.map { kind ->
            ProviderConfig(
                id = kind.id,
                displayName = kind.displayName,
                isFreeZeroKey = kind.isFreeZeroKey,
                enabled = kind.isFreeZeroKey,
                baseUrl = kind.defaultBaseUrl,
                apiKey = "",
                selectedModel = kind.defaultModel,
                availableModels = defaultModelsFor(kind),
                assignedTier = ModelSmartnessTier.classifyModel(kind.defaultModel),
                hasManualTierOverride = false
            )
        }
        val raw = kmpLoadStorage(KEY_PROVIDERS) ?: return defaults
        val saved = runCatching { json.decodeFromString<List<ProviderConfig>>(raw) }.getOrNull() ?: return defaults
        val byId = saved.associateBy { it.id }
        return defaults.map { def ->
            val prev = byId[def.id] ?: return@map def
            def.copy(
                enabled = prev.enabled,
                baseUrl = prev.baseUrl.ifBlank { def.baseUrl },
                apiKey = prev.apiKey,
                selectedModel = prev.selectedModel.ifBlank { def.selectedModel },
                availableModels = if (prev.availableModels.isNotEmpty()) prev.availableModels else def.availableModels,
                assignedTier = prev.assignedTier,
                hasManualTierOverride = prev.hasManualTierOverride
            )
        }
    }

    private fun loadRouting(): TierRoutingConfig {
        val raw = kmpLoadStorage(KEY_ROUTING) ?: return TierRoutingConfig()
        return runCatching { json.decodeFromString<TierRoutingConfig>(raw) }.getOrDefault(TierRoutingConfig())
    }

    private fun persistProviders() {
        runCatching { kmpSaveStorage(KEY_PROVIDERS, json.encodeToString(providers)) }
    }

    fun getAllProviderConfigs(): List<ProviderConfig> = providers

    fun getTierRouting(): TierRoutingConfig = tierRouting

    fun isNoReasoningEnabled(): Boolean = noReasoning

    fun setNoReasoningEnabled(enabled: Boolean) {
        noReasoning = enabled
        kmpSaveStorage(KEY_NO_REASONING, enabled.toString())
    }

    fun updateTierRouting(next: TierRoutingConfig) {
        tierRouting = next
        runCatching { kmpSaveStorage(KEY_ROUTING, json.encodeToString(next)) }
    }

    fun saveProviderConfig(
        kind: ProviderKind,
        enabled: Boolean? = null,
        baseUrl: String? = null,
        modelId: String? = null,
        apiKey: String? = null,
        tierOverride: ModelSmartnessTier? = null,
        clearTierOverride: Boolean = false
    ) {
        providers = providers.map { p ->
            if (p.id != kind.id) p
            else p.copy(
                enabled = enabled ?: p.enabled,
                baseUrl = baseUrl ?: p.baseUrl,
                selectedModel = modelId ?: p.selectedModel,
                apiKey = apiKey ?: p.apiKey,
                assignedTier = if (clearTierOverride) ModelSmartnessTier.classifyModel(modelId ?: p.selectedModel) else (tierOverride ?: p.assignedTier),
                hasManualTierOverride = if (clearTierOverride) false else (tierOverride != null || p.hasManualTierOverride)
            )
        }
        persistProviders()
    }

    fun resetReliabilityMetrics() {
        reliabilityStats.clear()
    }

    suspend fun fetchModelsForProvider(kind: ProviderKind): Result<List<String>> = runCatching {
        val cfg = providers.first { it.id == kind.id }
        if (kind == ProviderKind.GEMINI_NATIVE) {
            require(cfg.apiKey.isNotBlank()) { "Add your Google Gemini API key first." }
            val resp = kmpHttpRequest(
                url = "https://generativelanguage.googleapis.com/v1beta/models?key=${encodeUrlPart(cfg.apiKey.trim())}",
                method = "GET",
                headers = mapOf("Accept" to "application/json")
            )
            require(resp.isSuccessful) { "HTTP ${resp.status}: ${resp.bodyText.take(180)}" }
            val root = json.parseToJsonElement(resp.bodyText).jsonObject
            val list = root["models"]?.jsonArray.orEmpty().mapNotNull { el ->
                val name = el.jsonObject["name"]?.jsonPrimitive?.contentOrNull?.removePrefix("models/") ?: return@mapNotNull null
                if (name.contains("gemini", ignoreCase = true)) name else null
            }
            require(list.isNotEmpty()) { "No Gemini models returned." }
            updateModelsList(kind, list)
            return@runCatching list
        }

        val cleanBase = cfg.baseUrl.trim().trimEnd('/')
        val url = if (cleanBase.endsWith("/models")) cleanBase else "$cleanBase/models"
        val headers = buildMap {
            put("Accept", "application/json")
            if (cfg.apiKey.isNotBlank()) put("Authorization", "Bearer ${cfg.apiKey.trim()}")
        }
        val resp = kmpHttpRequest(url = url, method = "GET", headers = headers)
        require(resp.isSuccessful) { "HTTP ${resp.status}: ${resp.bodyText.take(180)}" }
        val root = json.parseToJsonElement(resp.bodyText).jsonObject
        val arr = root["data"]?.jsonArray ?: root["models"]?.jsonArray ?: JsonArray(emptyList())
        val ids = arr.mapNotNull { el ->
            el.jsonObject["id"]?.jsonPrimitive?.contentOrNull
                ?: el.jsonObject["name"]?.jsonPrimitive?.contentOrNull
        }.filter { it.isNotBlank() }.distinct().take(60)
        require(ids.isNotEmpty()) { "No models returned." }
        updateModelsList(kind, ids)
        ids
    }

    private fun updateModelsList(kind: ProviderKind, list: List<String>) {
        providers = providers.map { p ->
            if (p.id != kind.id) p
            else p.copy(
                availableModels = list,
                selectedModel = if (list.contains(p.selectedModel)) p.selectedModel else list.first()
            )
        }
        persistProviders()
    }

    suspend fun routeCompletion(
        tier: ModelSmartnessTier,
        messages: List<ChatTurnMessage>,
        overrideProviderId: String? = null
    ): KmpCompletionResult {
        val preferredId = overrideProviderId ?: if (tierRouting.singleModelMode) {
            tierRouting.singleModelProviderId
        } else {
            when (tier) {
                ModelSmartnessTier.ARCHITECT -> tierRouting.architectProviderId
                ModelSmartnessTier.BUILDER -> tierRouting.builderProviderId
                ModelSmartnessTier.WORKER -> tierRouting.workerProviderId
            }
        }

        val readyProviders = providers.filter { p ->
            p.enabled && (p.isFreeZeroKey || p.apiKey.isNotBlank() || p.kind == ProviderKind.OLLAMA_LAN || p.kind == ProviderKind.LOCALHOST)
        }

        val primary = readyProviders.firstOrNull { it.id == preferredId }
        val others = readyProviders.filter { it.id != preferredId }
            .sortedByDescending { scoreProvider(it.id) }

        val ordered = listOfNotNull(primary) + others
        if (ordered.isEmpty()) {
            error("No enabled AI provider available. Enable a Zero-Key or BYOK provider in Models.")
        }

        // If primary is a zero-key provider and we have a backup zero-key, hedge after 1600ms if first fails
        var lastError = "All enabled AI providers failed."
        if (ordered.size >= 2 && ordered[0].isFreeZeroKey && ordered[1].isFreeZeroKey && overrideProviderId == null) {
            val raced = runCatching {
                coroutineScope {
                    val d1 = async { runCatching { callProvider(ordered[0], messages) } }
                    val d2 = async {
                        kotlinx.coroutines.delay(1_600)
                        runCatching { callProvider(ordered[1], messages) }
                    }
                    val firstDone = select<Result<KmpCompletionResult>> {
                        d1.onAwait { res -> if (res.isSuccess) res else d2.await() }
                        d2.onAwait { res -> if (res.isSuccess) res else d1.await() }
                    }
                    d1.cancel()
                    d2.cancel()
                    firstDone.getOrThrow()
                }
            }
            if (raced.isSuccess) return raced.getOrThrow()
            lastError = raced.exceptionOrNull()?.message ?: lastError
        }

        for (candidate in ordered) {
            val res = runCatching { callProvider(candidate, messages) }
            if (res.isSuccess) return res.getOrThrow()
            lastError = res.exceptionOrNull()?.message ?: lastError
        }
        error(lastError)
    }

    suspend fun compactHistoryBullets(transcript: String): String {
        val prompt = listOf(
            ChatTurnMessage("system", "Summarize the conversation into 4-6 concise technical bullet points preserving file names, architecture decisions, and user requirements."),
            ChatTurnMessage("user", transcript.take(12_000))
        )
        return runCatching { routeCompletion(ModelSmartnessTier.WORKER, prompt).text.trim() }
            .getOrElse { "- Compacted earlier workspace discussion and code changes." }
    }

    private suspend fun callProvider(provider: ProviderConfig, messages: List<ChatTurnMessage>): KmpCompletionResult {
        val t0 = kmpNowMillis()
        val directive = "DIRECTIVE: Do not output chain-of-thought, internal monologue, or <think> blocks. Respond directly with the required XML tags."
        val prepared = if (noReasoning) {
            messages.mapIndexed { idx, m ->
                if (idx == 0 && m.role == "system") m.copy(content = "${m.content}\n\n$directive") else m
            }
        } else {
            messages
        }

        val result = runCatching {
            if (provider.kind == ProviderKind.GEMINI_NATIVE) {
                callGeminiNative(provider, prepared, t0)
            } else {
                callOpenAiCompatibleWithLadder(provider, prepared, t0)
            }
        }

        val elapsed = (kmpNowMillis() - t0).coerceAtLeast(100L).toDouble()
        val old = reliabilityStats[provider.id] ?: ReliabilityStat()
        if (result.isSuccess) {
            reliabilityStats[provider.id] = old.copy(
                successes = old.successes + 1,
                ewmaLatencyMs = old.ewmaLatencyMs * 0.7 + elapsed * 0.3
            )
        } else {
            reliabilityStats[provider.id] = old.copy(failures = old.failures + 1)
        }
        return result.getOrThrow()
    }

    private suspend fun callGeminiNative(
        provider: ProviderConfig,
        messages: List<ChatTurnMessage>,
        startedMs: Long
    ): KmpCompletionResult {
        val key = provider.apiKey.trim()
        require(key.isNotBlank()) { "Google Gemini requires a BYOK API key." }
        val model = provider.selectedModel.removePrefix("models/").ifBlank { "gemini-3.5-flash-lite" }
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${encodeUrlPart(key)}"

        val sysText = messages.filter { it.role == "system" }.joinToString("\n\n") { it.content }
        val payload = buildJsonObject {
            if (sysText.isNotBlank()) {
                put("systemInstruction", buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", sysText) })
                    })
                })
            }
            put("contents", buildJsonArray {
                messages.filter { it.role != "system" }.forEach { m ->
                    add(buildJsonObject {
                        put("role", if (m.role == "assistant") "model" else "user")
                        put("parts", buildJsonArray {
                            add(buildJsonObject { put("text", m.content) })
                        })
                    })
                }
            })
            put("generationConfig", buildJsonObject {
                put("temperature", 0.25)
                put("maxOutputTokens", 4096)
            })
        }

        val resp = kmpHttpRequest(
            url = endpoint,
            method = "POST",
            headers = mapOf("Content-Type" to "application/json", "Accept" to "application/json"),
            body = payload.toString()
        )
        if (!resp.isSuccessful) {
            error("Gemini HTTP ${resp.status}: ${resp.bodyText.take(220)}")
        }
        val root = json.parseToJsonElement(resp.bodyText).jsonObject
        val cand = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
        val parts = cand?.get("content")?.jsonObject?.get("parts")?.jsonArray.orEmpty()
        val rawText = parts.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }.joinToString("")
        val cleanText = if (noReasoning) stripThinkTags(rawText) else rawText
        require(cleanText.isNotBlank()) { "Gemini returned an empty response." }
        val finish = if (cand?.get("finishReason")?.jsonPrimitive?.contentOrNull == "MAX_TOKENS") "length" else "stop"
        val sec = ((kmpNowMillis() - startedMs).coerceAtLeast(200L)) / 1000.0
        return KmpCompletionResult(
            text = cleanText,
            providerId = provider.id,
            providerName = provider.displayName,
            modelId = model,
            finishReason = finish,
            tokensPerSecond = ((cleanText.length / 4.0) / sec)
        )
    }

    private suspend fun callOpenAiCompatibleWithLadder(
        provider: ProviderConfig,
        messages: List<ChatTurnMessage>,
        startedMs: Long
    ): KmpCompletionResult {
        val cleanBase = provider.baseUrl.trim().trimEnd('/')
        val endpoint = if (cleanBase.endsWith("/chat/completions")) cleanBase else "$cleanBase/chat/completions"
        val headers = buildMap {
            put("Content-Type", "application/json")
            put("Accept", "application/json")
            if (provider.apiKey.isNotBlank()) put("Authorization", "Bearer ${provider.apiKey.trim()}")
        }

        val reasoningModes = if (noReasoning) listOf("full_flags", "minimal_flags", "plain") else listOf("plain")
        var lastErr = ""
        for (mode in reasoningModes) {
            val payload = buildJsonObject {
                put("model", provider.selectedModel)
                put("messages", buildJsonArray {
                    messages.forEach { m ->
                        add(buildJsonObject {
                            put("role", m.role)
                            put("content", m.content)
                        })
                    }
                })
                put("temperature", 0.25)
                put("max_tokens", 3600)
                if (provider.kind == ProviderKind.POLLINATIONS) {
                    put("private", true)
                }
                if (mode == "full_flags") {
                    put("reasoning", buildJsonObject { put("effort", "none") })
                    put("include_reasoning", false)
                    put("enable_thinking", false)
                } else if (mode == "minimal_flags") {
                    put("enable_thinking", false)
                }
            }

            val resp = kmpHttpRequest(url = endpoint, method = "POST", headers = headers, body = payload.toString())
            val bodyTrim = resp.bodyText.trimStart().lowercase()
            if (bodyTrim.startsWith("<!doctype") || bodyTrim.startsWith("<html")) {
                error("${provider.displayName} returned an HTML error page.")
            }
            if (!resp.isSuccessful) {
                lastErr = "${provider.displayName} HTTP ${resp.status}: ${resp.bodyText.take(200)}"
                if ((resp.status == 400 || resp.status == 422) && mode != reasoningModes.last()) {
                    continue
                }
                error(lastErr)
            }

            val root = json.parseToJsonElement(resp.bodyText).jsonObject
            val choice = root["choices"]?.jsonArray?.firstOrNull()?.jsonObject
            val msgObj = choice?.get("message")?.jsonObject
            val contentEl = msgObj?.get("content")
            val rawText = when (contentEl) {
                is JsonPrimitive -> contentEl.contentOrNull.orEmpty()
                is JsonArray -> contentEl.mapNotNull { part ->
                    part.jsonObject["text"]?.jsonPrimitive?.contentOrNull
                }.joinToString("")
                else -> root["response"]?.jsonPrimitive?.contentOrNull.orEmpty()
            }
            val cleanText = if (noReasoning) stripThinkTags(rawText) else rawText
            require(cleanText.isNotBlank()) { "${provider.displayName} returned an empty response." }
            val finish = choice?.get("finish_reason")?.jsonPrimitive?.contentOrNull ?: "stop"
            val sec = ((kmpNowMillis() - startedMs).coerceAtLeast(200L)) / 1000.0
            return KmpCompletionResult(
                text = cleanText,
                providerId = provider.id,
                providerName = provider.displayName,
                modelId = provider.selectedModel,
                finishReason = finish,
                tokensPerSecond = (cleanText.length / 4.0) / sec
            )
        }
        error(lastErr.ifBlank { "${provider.displayName} failed." })
    }

    private fun scoreProvider(id: String): Double {
        val st = reliabilityStats[id] ?: return 0.75
        val bayesianSuccess = (st.successes + 2.0) / (st.successes + st.failures + 3.0)
        val latencyFactor = (1500.0 / st.ewmaLatencyMs.coerceAtLeast(300.0)).coerceIn(0.2, 1.5)
        return bayesianSuccess * 0.75 + latencyFactor * 0.25
    }

    private fun stripThinkTags(raw: String): String {
        var cleaned = raw.replace(Regex("""<think>[\s\S]*?</think>""", RegexOption.IGNORE_CASE), "")
        val idx = cleaned.lowercase().indexOf("<think>")
        if (idx >= 0) cleaned = cleaned.substring(0, idx)
        return cleaned.trim()
    }

    private fun defaultModelsFor(kind: ProviderKind): List<String> = when (kind) {
        ProviderKind.KILO_GATEWAY -> listOf("kilo-auto/free", "qwen/qwen3-coder:free", "deepseek/deepseek-chat:free")
        ProviderKind.OVH_AI -> listOf("Meta-Llama-3_3-70B-Instruct", "Qwen2.5-Coder-32B-Instruct", "Mistral-Nemo-Instruct-2407")
        ProviderKind.POLLINATIONS -> listOf("openai", "qwen-coder", "mistral")
        ProviderKind.GEMINI_NATIVE -> listOf("gemini-3.5-flash-lite", "gemini-2.5-flash", "gemini-2.5-pro")
        ProviderKind.OPENAI -> listOf("gpt-4.1-mini", "gpt-4.1", "o4-mini")
        ProviderKind.OPENROUTER -> listOf("anthropic/claude-sonnet-4", "google/gemini-2.5-flash", "qwen/qwen-2.5-coder-32b-instruct")
        ProviderKind.GROQ -> listOf("llama-3.3-70b-versatile", "qwen-qwq-32b", "llama-3.1-8b-instant")
        else -> listOf(kind.defaultModel)
    }

    private fun encodeUrlPart(raw: String): String = buildString {
        for (c in raw) {
            if (c.isLetterOrDigit() || c in "-_.~") append(c)
            else {
                for (b in c.toString().encodeToByteArray()) {
                    val hex = (b.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0')
                    append('%').append(hex)
                }
            }
        }
    }

    companion object {
        private const val KEY_PROVIDERS = "apkkiln_kmp_providers_v1"
        private const val KEY_ROUTING = "apkkiln_kmp_routing_v1"
        private const val KEY_NO_REASONING = "apkkiln_kmp_no_reasoning_v1"
    }
}
