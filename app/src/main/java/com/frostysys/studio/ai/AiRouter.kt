package com.frostysys.studio.ai

import android.content.Context
import com.frostysys.studio.security.SecurePrefsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Low-level HTTP completion client with 3-step "No Reasoning" payload fallback
 * ({effort:"none", exclude:true} -> {exclude:true} -> plain) on HTTP 400/422,
 * plus `<think>` tag stripping and `finish_reason` extraction.
 */
object AiHttpClient {

    fun stripThinkBlocks(raw: String): String {
        val stripped = raw.replace(Regex("(?s)<think>.*?</think>"), "").trim()
        return stripped.ifBlank { raw.replace("<think>", "").replace("</think>", "").trim() }
    }

    fun estimateTokens(text: String?): Int {
        if (text.isNullOrBlank()) return 0
        return ((text.trim().length + 3) / 4).coerceAtLeast(1)
    }

    fun callOpenAiCompatible(
        endpointUrl: String,
        apiKey: String?,
        modelId: String,
        providerId: String,
        providerName: String,
        messages: List<ChatTurnMessage>,
        noReasoning: Boolean,
        tier: ModelSmartnessTier,
        extraHeaders: Map<String, String> = emptyMap(),
        maxTokens: Int = 3600
    ): AiCompletionResult {
        val reasoningPayloads: List<JSONObject?> = if (noReasoning) {
            listOf(
                JSONObject().put("effort", "none").put("exclude", true),
                JSONObject().put("exclude", true),
                null
            )
        } else {
            listOf(null)
        }

        var lastError: Exception? = null
        for ((stepIdx, reasoningObj) in reasoningPayloads.withIndex()) {
            val startMs = System.currentTimeMillis()
            try {
                val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8_000
                    readTimeout = 45_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "ApkKiln-Studio/1.0")
                    if (!apiKey.isNullOrBlank()) {
                        setRequestProperty("Authorization", "Bearer $apiKey")
                    }
                    extraHeaders.forEach { (k, v) -> setRequestProperty(k, v) }
                }

                val msgArray = JSONArray()
                messages.forEach { m ->
                    msgArray.put(JSONObject().put("role", m.role).put("content", m.content))
                }
                val payload = JSONObject().apply {
                    put("model", modelId)
                    put("messages", msgArray)
                    put("temperature", 0.25)
                    put("max_tokens", maxTokens)
                    if (reasoningObj != null) {
                        put("reasoning", reasoningObj)
                    }
                }

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                    it.write(payload.toString())
                    it.flush()
                }

                val code = conn.responseCode
                if (code !in 200..299) {
                    val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty().take(320)
                    val ex = IllegalStateException("$providerName HTTP $code ($modelId): $err")
                    lastError = ex
                    // 3-step No Reasoning fallback on HTTP 400/422
                    if ((code == 400 || code == 422) && stepIdx < reasoningPayloads.lastIndex) {
                        continue
                    }
                    throw ex
                }

                val rawBody = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                val latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                return parseOpenAiResponse(
                    rawBody = rawBody,
                    providerId = providerId,
                    providerName = providerName,
                    modelId = modelId,
                    latencyMs = latencyMs,
                    fallbackPrompt = messages.joinToString("\n") { it.content },
                    noReasoning = noReasoning,
                    tier = tier
                )
            } catch (e: Exception) {
                lastError = e
                if (stepIdx >= reasoningPayloads.lastIndex) throw e
            }
        }
        throw lastError ?: IllegalStateException("$providerName request failed")
    }

    fun callGeminiNative(
        apiKey: String,
        modelId: String,
        messages: List<ChatTurnMessage>,
        noReasoning: Boolean,
        tier: ModelSmartnessTier
    ): AiCompletionResult {
        val cleanModel = modelId.removePrefix("models/").trim().ifBlank { "gemini-2.5-flash" }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$apiKey"
        val attempts = if (noReasoning) listOf(true, false) else listOf(false)
        var lastError: Exception? = null

        for ((idx, includeThinkingBudgetZero) in attempts.withIndex()) {
            val startMs = System.currentTimeMillis()
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8_000
                    readTimeout = 45_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }

                val systemText = messages.filter { it.role == "system" }.joinToString("\n\n") { it.content }
                val contents = JSONArray()
                messages.filter { it.role != "system" }.forEach { msg ->
                    val geminiRole = if (msg.role == "assistant") "model" else "user"
                    contents.put(
                        JSONObject().apply {
                            put("role", geminiRole)
                            put("parts", JSONArray().put(JSONObject().put("text", msg.content)))
                        }
                    )
                }

                val genConfig = JSONObject().apply {
                    put("temperature", 0.25)
                    put("maxOutputTokens", 4096)
                    if (includeThinkingBudgetZero) {
                        put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                    }
                }

                val payload = JSONObject().apply {
                    if (systemText.isNotBlank()) {
                        put(
                            "systemInstruction",
                            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText)))
                        )
                    }
                    put("contents", contents)
                    put("generationConfig", genConfig)
                }

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                    it.write(payload.toString())
                    it.flush()
                }

                val code = conn.responseCode
                if (code !in 200..299) {
                    val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty().take(320)
                    val ex = IllegalStateException("Gemini HTTP $code ($cleanModel): $err")
                    lastError = ex
                    if ((code == 400 || code == 422) && idx < attempts.lastIndex) continue
                    throw ex
                }

                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val first = root.optJSONArray("candidates")?.optJSONObject(0)
                val parts = first?.optJSONObject("content")?.optJSONArray("parts")
                val rawText = buildString {
                    if (parts != null) {
                        for (i in 0 until parts.length()) {
                            val t = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                            if (t.isNotEmpty()) append(t)
                        }
                    }
                }.trim()
                val text = if (noReasoning) stripThinkBlocks(rawText) else rawText
                if (text.isBlank()) throw IllegalStateException("Empty Gemini response")

                val rawFinish = first?.optString("finishReason", "STOP").orEmpty()
                val normalizedFinish = if (rawFinish.equals("MAX_TOKENS", ignoreCase = true)) "length" else "stop"
                val usage = root.optJSONObject("usageMetadata")
                val pTok = usage?.optInt("promptTokenCount", 0)?.takeIf { it > 0 }
                    ?: estimateTokens(messages.joinToString("\n") { it.content })
                val cTok = usage?.optInt("candidatesTokenCount", 0)?.takeIf { it > 0 }
                    ?: estimateTokens(text)

                return AiCompletionResult(
                    text = text,
                    providerId = "gemini",
                    providerName = "Google Gemini",
                    modelId = cleanModel,
                    finishReason = normalizedFinish,
                    latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L),
                    promptTokens = pTok,
                    completionTokens = cTok,
                    reliabilityScore = 98,
                    tier = tier
                )
            } catch (e: Exception) {
                lastError = e
                if (idx >= attempts.lastIndex) throw e
            }
        }
        throw lastError ?: IllegalStateException("Gemini request failed")
    }

    private fun parseOpenAiResponse(
        rawBody: String,
        providerId: String,
        providerName: String,
        modelId: String,
        latencyMs: Long,
        fallbackPrompt: String,
        noReasoning: Boolean,
        tier: ModelSmartnessTier
    ): AiCompletionResult {
        var text = ""
        var finishReason = "stop"
        var pTok = 0
        var cTok = 0

        if (rawBody.startsWith("{")) {
            val json = JSONObject(rawBody)
            json.optJSONObject("error")?.let { err ->
                throw IllegalStateException("$providerName error: ${err.optString("message", err.toString()).take(240)}")
            }
            json.optJSONObject("usage")?.let { usage ->
                pTok = usage.optInt("prompt_tokens", 0)
                cTok = usage.optInt("completion_tokens", 0)
            }
            val first = json.optJSONArray("choices")?.optJSONObject(0)
            if (first != null) {
                finishReason = first.optString("finish_reason", "stop").ifBlank { "stop" }
                val msg = first.optJSONObject("message")
                val content = msg?.optString("content", "").orEmpty().trim()
                text = if (content.isNotBlank() && !content.equals("null", ignoreCase = true)) {
                    content
                } else {
                    first.optString("text", "").trim()
                }
            }
        } else if (!rawBody.startsWith("<!DOCTYPE", true) && !rawBody.startsWith("<html", true)) {
            text = rawBody
        }

        val cleaned = if (noReasoning) stripThinkBlocks(text) else text
        if (cleaned.isBlank()) throw IllegalStateException("Empty response from $providerName ($modelId)")
        if (pTok <= 0) pTok = estimateTokens(fallbackPrompt)
        if (cTok <= 0) cTok = estimateTokens(cleaned)

        return AiCompletionResult(
            text = cleaned,
            providerId = providerId,
            providerName = providerName,
            modelId = modelId,
            finishReason = finishReason,
            latencyMs = latencyMs,
            promptTokens = pTok,
            completionTokens = cTok,
            reliabilityScore = 95,
            tier = tier
        )
    }
}

/**
 * Unified Multi-Provider AI Router supporting:
 * - Zero-Key Free Pool (FreeLLM, Kilo, OVH, Pollinations, AI Horde via Bayesian/EWMA + 1600ms hedged race)
 * - BYOK & Local Presets (Gemini Native, OpenAI, OpenRouter, Groq, Ollama LAN, Localhost, Custom OpenAI)
 * - Smartness-Tier Routing (`ARCHITECT`, `BUILDER`, `WORKER`) + Single-Model Repeat Mode
 * - 1-tap Fetch Models for every provider
 */
class AiRouter(context: Context) {
    private val appContext = context.applicationContext

    companion object {
        private const val KEY_NO_REASONING = "ai_global_no_reasoning"
        private const val KEY_ARCH_PROVIDER = "ai_tier_architect_provider"
        private const val KEY_BUILD_PROVIDER = "ai_tier_builder_provider"
        private const val KEY_WORK_PROVIDER = "ai_tier_worker_provider"
        private const val KEY_SINGLE_REPEAT = "ai_single_model_repeat"
        private const val KEY_SINGLE_PROVIDER = "ai_single_model_provider"
    }

    fun isNoReasoningEnabled(): Boolean =
        SecurePrefsStore.plainPrefs(appContext).getBoolean(KEY_NO_REASONING, false)

    fun setNoReasoningEnabled(enabled: Boolean) {
        SecurePrefsStore.plainPrefs(appContext).edit().putBoolean(KEY_NO_REASONING, enabled).apply()
    }

    fun getTierRouting(): TierRoutingConfig {
        val p = SecurePrefsStore.plainPrefs(appContext)
        return TierRoutingConfig(
            architectProviderId = p.getString(KEY_ARCH_PROVIDER, "auto_free").orEmpty().ifBlank { "auto_free" },
            builderProviderId = p.getString(KEY_BUILD_PROVIDER, "auto_free").orEmpty().ifBlank { "auto_free" },
            workerProviderId = p.getString(KEY_WORK_PROVIDER, "auto_free").orEmpty().ifBlank { "auto_free" },
            singleModelRepeatMode = p.getBoolean(KEY_SINGLE_REPEAT, false),
            singleModelProviderId = p.getString(KEY_SINGLE_PROVIDER, "auto_free").orEmpty().ifBlank { "auto_free" }
        )
    }

    fun updateTierRouting(config: TierRoutingConfig) {
        SecurePrefsStore.plainPrefs(appContext).edit()
            .putString(KEY_ARCH_PROVIDER, config.architectProviderId)
            .putString(KEY_BUILD_PROVIDER, config.builderProviderId)
            .putString(KEY_WORK_PROVIDER, config.workerProviderId)
            .putBoolean(KEY_SINGLE_REPEAT, config.singleModelRepeatMode)
            .putString(KEY_SINGLE_PROVIDER, config.singleModelProviderId)
            .apply()
    }

    fun getAllProviderConfigs(): List<ProviderConfig> {
        val prefs = SecurePrefsStore.plainPrefs(appContext)
        return ProviderKind.entries.map { kind ->
            val enabled = if (kind.isFreeZeroKey) {
                FreeAiReliabilityRouter.isProviderEnabled(appContext, kind.id)
            } else {
                prefs.getBoolean("prov_enabled_${kind.id}", false)
            }
            val baseUrl = prefs.getString("prov_url_${kind.id}", kind.defaultBaseUrl)
                .orEmpty().ifBlank { kind.defaultBaseUrl }
            val modelId = prefs.getString("prov_model_${kind.id}", kind.defaultModelId)
                .orEmpty().ifBlank { kind.defaultModelId }
            val cachedModelsRaw = prefs.getString("prov_models_cache_${kind.id}", "").orEmpty()
            val cachedModels = if (cachedModelsRaw.isNotBlank()) {
                cachedModelsRaw.split("|").filter { it.isNotBlank() }
            } else if (kind.isFreeZeroKey) {
                FreeAiReliabilityRouter.getCachedCatalogForProvider(kind.id)
            } else {
                listOf(modelId)
            }
            val reliability = if (kind.isFreeZeroKey) {
                FreeAiReliabilityRouter.getProviderAverageReliability(appContext, kind.id)
            } else 96

            ProviderConfig(
                kind = kind,
                enabled = enabled,
                baseUrl = baseUrl,
                modelId = modelId,
                hasApiKey = SecurePrefsStore.hasSecret(appContext, "api_key_${kind.id}"),
                fetchedModels = cachedModels,
                reliabilityScore = reliability
            )
        }
    }

    fun saveProviderConfig(
        kind: ProviderKind,
        enabled: Boolean? = null,
        baseUrl: String? = null,
        modelId: String? = null,
        apiKey: String? = null
    ) {
        val prefs = SecurePrefsStore.plainPrefs(appContext).edit()
        if (enabled != null) {
            if (kind.isFreeZeroKey) {
                FreeAiReliabilityRouter.setProviderEnabled(appContext, kind.id, enabled)
            } else {
                prefs.putBoolean("prov_enabled_${kind.id}", enabled)
            }
        }
        if (baseUrl != null) {
            prefs.putString("prov_url_${kind.id}", baseUrl.trim())
        }
        if (modelId != null) {
            prefs.putString("prov_model_${kind.id}", modelId.trim())
        }
        prefs.apply()
        if (apiKey != null) {
            SecurePrefsStore.putSecret(appContext, "api_key_${kind.id}", apiKey)
        }
    }

    fun getApiKey(kind: ProviderKind): String =
        SecurePrefsStore.getSecret(appContext, "api_key_${kind.id}")

    suspend fun fetchModelsForProvider(kind: ProviderKind): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val config = getAllProviderConfigs().first { it.kind == kind }
            val models: List<String> = when {
                kind.isFreeZeroKey -> FreeAiReliabilityRouter.fetchLiveModelsForFreeProvider(kind.id)
                kind == ProviderKind.GEMINI -> {
                    val key = getApiKey(kind)
                    if (key.isBlank()) throw IllegalStateException("Enter your Gemini API key first.")
                    val conn = (URL("https://generativelanguage.googleapis.com/v1beta/models?key=$key").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 6_000
                        readTimeout = 10_000
                    }
                    if (conn.responseCode !in 200..299) {
                        throw IllegalStateException("Gemini HTTP ${conn.responseCode}")
                    }
                    val arr = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("models")
                    buildList {
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val obj = arr.optJSONObject(i) ?: continue
                                val name = obj.optString("name", "").removePrefix("models/").trim()
                                val methods = obj.optJSONArray("supportedGenerationMethods")?.toString().orEmpty()
                                if (name.isNotBlank() && methods.contains("generateContent")) add(name)
                            }
                        }
                    }
                }
                else -> {
                    val base = config.baseUrl.trimEnd('/')
                    val url = if (base.endsWith("/models")) base else "$base/models"
                    val key = getApiKey(kind)
                    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 6_000
                        readTimeout = 10_000
                        setRequestProperty("Accept", "application/json")
                        if (key.isNotBlank()) setRequestProperty("Authorization", "Bearer $key")
                    }
                    if (conn.responseCode !in 200..299) {
                        throw IllegalStateException("${kind.displayName} HTTP ${conn.responseCode}")
                    }
                    val raw = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                    val arr = if (raw.startsWith("[")) JSONArray(raw) else JSONObject(raw).optJSONArray("data")
                        ?: JSONObject(raw).optJSONArray("models")
                    buildList {
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val item = arr.optJSONObject(i) ?: continue
                                val id = item.optString("id", item.optString("name", "")).trim()
                                if (id.isNotBlank()) add(id)
                            }
                        }
                    }
                }
            }.distinct().take(60)

            if (models.isEmpty()) throw IllegalStateException("No models returned by ${kind.displayName}")
            SecurePrefsStore.plainPrefs(appContext).edit()
                .putString("prov_models_cache_${kind.id}", models.joinToString("|"))
                .apply()
            models
        }
    }

    /**
     * Resolves the target provider for a given smartness tier (`ARCHITECT`, `BUILDER`, `WORKER`)
     * respecting Single-Model Repeat Mode and BYOK/Local configurations, then executes completion.
     */
    suspend fun complete(
        messages: List<ChatTurnMessage>,
        tier: ModelSmartnessTier,
        overrideProviderId: String? = null
    ): AiCompletionResult = withContext(Dispatchers.IO) {
        val noReasoning = isNoReasoningEnabled()
        val routing = getTierRouting()
        val targetId = overrideProviderId ?: when {
            routing.singleModelRepeatMode -> routing.singleModelProviderId
            tier == ModelSmartnessTier.ARCHITECT -> routing.architectProviderId
            tier == ModelSmartnessTier.BUILDER -> routing.builderProviderId
            else -> routing.workerProviderId
        }

        if (targetId == "auto_free" || targetId.isBlank()) {
            return@withContext FreeAiReliabilityRouter.generateWithHedgedFreePool(
                context = appContext,
                messages = messages,
                tier = tier,
                noReasoning = noReasoning
            )
        }

        val kind = ProviderKind.fromId(targetId)
        val config = getAllProviderConfigs().first { it.kind == kind }

        if (kind.isFreeZeroKey) {
            return@withContext FreeAiReliabilityRouter.generateWithHedgedFreePool(
                context = appContext,
                messages = messages,
                tier = tier,
                noReasoning = noReasoning,
                forcedProviderId = kind.id,
                forcedModelId = config.modelId
            )
        }

        val apiKey = getApiKey(kind)
        if (kind.requiresApiKey && apiKey.isBlank()) {
            // Gracefully fail over to zero-key free pool if BYOK key isn't entered yet
            return@withContext FreeAiReliabilityRouter.generateWithHedgedFreePool(
                context = appContext,
                messages = messages,
                tier = tier,
                noReasoning = noReasoning
            )
        }

        return@withContext when (kind) {
            ProviderKind.GEMINI -> AiHttpClient.callGeminiNative(
                apiKey = apiKey,
                modelId = config.modelId,
                messages = messages,
                noReasoning = noReasoning,
                tier = tier
            )
            else -> {
                val base = config.baseUrl.trimEnd('/')
                val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
                AiHttpClient.callOpenAiCompatible(
                    endpointUrl = endpoint,
                    apiKey = apiKey.ifBlank { null },
                    modelId = config.modelId,
                    providerId = kind.id,
                    providerName = kind.displayName,
                    messages = messages,
                    noReasoning = noReasoning,
                    tier = tier,
                    extraHeaders = if (kind == ProviderKind.OPENROUTER) {
                        mapOf("HTTP-Referer" to "https://apkkiln.local", "X-Title" to "ApkKiln Studio")
                    } else emptyMap()
                )
            }
        }
    }
}
