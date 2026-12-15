package com.frostysys.studio.ai

import android.content.Context
import com.frostysys.studio.security.SecurePrefsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * OkHttp-backed low-level AI completion client with:
 * - Hard timeouts (15s connect / 55s read for chat; 6.5s for catalog fetches)
 * - Global "No Reasoning" 3-step payload fallback ladder on HTTP 400/422 ONLY
 * - System-prompt no-reasoning directive + full `<think>` stripping (including unclosed trailing `<think>`)
 * - HTML error-page rejection and string + array-of-parts `message.content` normalization
 */
object AiHttpClient {
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private const val NO_REASONING_SYSTEM_DIRECTIVE =
        "DIRECTIVE: Do not output chain-of-thought, internal monologue, or <think> blocks. Respond directly with the required XML tags."

    val chatClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(55, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .callTimeout(70, TimeUnit.SECONDS)
        .build()

    val catalogClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6_500, TimeUnit.MILLISECONDS)
        .readTimeout(6_500, TimeUnit.MILLISECONDS)
        .callTimeout(8_000, TimeUnit.MILLISECONDS)
        .build()

    fun stripThinkBlocks(raw: String): String {
        // Strip closed <think>...</think> and any unclosed trailing <think>...
        var cleaned = raw.replace(Regex("(?is)<think>.*?</think>"), "")
        val unclosedIdx = cleaned.indexOf("<think>", ignoreCase = true)
        if (unclosedIdx >= 0) {
            cleaned = cleaned.substring(0, unclosedIdx)
        }
        return cleaned.trim()
    }

    fun isHtmlErrorPage(raw: String): Boolean {
        val head = raw.trimStart().take(80).lowercase()
        return head.startsWith("<!doctype") || head.startsWith("<html")
    }

    fun estimateTokens(text: String?): Int {
        if (text.isNullOrBlank()) return 0
        return ((text.trim().length + 3) / 4).coerceAtLeast(1)
    }

    fun applyNoReasoningDirective(messages: List<ChatTurnMessage>, noReasoning: Boolean): List<ChatTurnMessage> {
        if (!noReasoning) return messages
        val idx = messages.indexOfFirst { it.role == "system" }
        return if (idx >= 0) {
            messages.mapIndexed { i, m ->
                if (i == idx) m.copy(content = m.content + "\n\n" + NO_REASONING_SYSTEM_DIRECTIVE) else m
            }
        } else {
            listOf(ChatTurnMessage("system", NO_REASONING_SYSTEM_DIRECTIVE)) + messages
        }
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
        extraBodyFields: Map<String, Any> = emptyMap(),
        maxTokens: Int = 3600
    ): AiCompletionResult {
        val preparedMessages = applyNoReasoningDirective(messages, noReasoning)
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
            val msgArray = JSONArray()
            preparedMessages.forEach { m ->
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
                extraBodyFields.forEach { (k, v) -> put(k, v) }
            }

            val reqBuilder = Request.Builder()
                .url(endpointUrl)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("Accept", "application/json")
                .header("User-Agent", "ApkKiln-Studio/1.0")
            if (!apiKey.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer $apiKey")
            }
            extraHeaders.forEach { (k, v) -> reqBuilder.header(k, v) }

            try {
                chatClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val rawBody = resp.body?.string().orEmpty().trim()
                    if (!resp.isSuccessful) {
                        val ex = IllegalStateException("$providerName HTTP ${resp.code} ($modelId): ${rawBody.take(280)}")
                        lastError = ex
                        // Fall back ONLY on HTTP 400 or 422 parameter rejection
                        if ((resp.code == 400 || resp.code == 422) && stepIdx < reasoningPayloads.lastIndex) {
                            return@use
                        }
                        throw ex
                    }
                    if (isHtmlErrorPage(rawBody)) {
                        throw IllegalStateException("$providerName returned an HTML error page ($modelId)")
                    }
                    val latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    return parseOpenAiResponse(
                        rawBody = rawBody,
                        providerId = providerId,
                        providerName = providerName,
                        modelId = modelId,
                        latencyMs = latencyMs,
                        fallbackPrompt = preparedMessages.joinToString("\n") { it.content },
                        noReasoning = noReasoning,
                        tier = tier
                    )
                }
            } catch (e: Exception) {
                lastError = e
                throw e
            }
        }
        throw lastError ?: IllegalStateException("$providerName request failed")
    }

    fun callGeminiNative(
        apiKey: String,
        modelId: String,
        messages: List<ChatTurnMessage>,
        noReasoning: Boolean,
        tier: ModelSmartnessTier,
        maxTokens: Int = 4096
    ): AiCompletionResult {
        val cleanModel = modelId.removePrefix("models/").trim().ifBlank { "gemini-3.5-flash-lite" }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$apiKey"
        val preparedMessages = applyNoReasoningDirective(messages, noReasoning)
        val attempts = if (noReasoning) listOf(true, false) else listOf(false)
        var lastError: Exception? = null

        for ((idx, includeThinkingBudgetZero) in attempts.withIndex()) {
            val startMs = System.currentTimeMillis()
            val systemText = preparedMessages.filter { it.role == "system" }.joinToString("\n\n") { it.content }
            val contents = JSONArray()
            preparedMessages.filter { it.role != "system" }.forEach { msg ->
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
                put("maxOutputTokens", maxTokens)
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

            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .header("Content-Type", "application/json; charset=UTF-8")
                .build()

            try {
                chatClient.newCall(request).execute().use { resp ->
                    val body = resp.body?.string().orEmpty().trim()
                    if (!resp.isSuccessful) {
                        val ex = IllegalStateException("Gemini HTTP ${resp.code} ($cleanModel): ${body.take(280)}")
                        lastError = ex
                        if ((resp.code == 400 || resp.code == 422) && idx < attempts.lastIndex) return@use
                        throw ex
                    }
                    if (isHtmlErrorPage(body)) throw IllegalStateException("Gemini returned HTML error page")
                    val root = JSONObject(body)
                    val first = root.optJSONArray("candidates")?.optJSONObject(0)
                    val parts = first?.optJSONObject("content")?.optJSONArray("parts")
                    val rawText = buildString {
                        if (parts != null) {
                            for (i in 0 until parts.length()) {
                                val pObj = parts.optJSONObject(i) ?: continue
                                if (pObj.optBoolean("thought", false) && noReasoning) continue
                                val t = pObj.optString("text", "")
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
                        ?: estimateTokens(preparedMessages.joinToString("\n") { it.content })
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
                }
            } catch (e: Exception) {
                lastError = e
                throw e
            }
        }
        throw lastError ?: IllegalStateException("Gemini request failed")
    }

    private fun extractContentString(msg: JSONObject?): String {
        if (msg == null) return ""
        val raw = msg.opt("content") ?: return ""
        return when (raw) {
            is String -> raw.trim()
            is JSONArray -> buildString {
                for (i in 0 until raw.length()) {
                    val part = raw.opt(i)
                    when (part) {
                        is String -> append(part)
                        is JSONObject -> {
                            val type = part.optString("type", "")
                            if (type.equals("reasoning", ignoreCase = true) || type.equals("thinking", ignoreCase = true)) {
                                continue
                            }
                            val t = part.optString("text", part.optString("content", ""))
                            if (t.isNotEmpty()) append(t)
                        }
                    }
                }
            }.trim()
            else -> raw.toString().trim()
        }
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
        if (isHtmlErrorPage(rawBody)) {
            throw IllegalStateException("$providerName returned an HTML error page ($modelId)")
        }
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
                // Drop message.reasoning intentionally; normalize string and array-of-parts content
                val content = extractContentString(msg)
                text = if (content.isNotBlank() && !content.equals("null", ignoreCase = true)) {
                    content
                } else {
                    first.optString("text", "").trim()
                }
            }
        } else {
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
 * - Zero-Key Free Pool (Kilo Gateway, OVHcloud AI, Pollinations.ai, AI Horde, FreeLLM API)
 * - BYOK & Local Presets (Google Gemini, OpenAI, OpenRouter, Groq, Ollama LAN, Localhost, Custom OpenAI)
 * - Automatic Smartness-Tier classification with per-provider overrides & Single-Model Repeat fallback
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

            val manualTier = ModelSmartnessTier.fromNameOrNull(prefs.getString("prov_tier_${kind.id}", null))
            val assignedTier = manualTier ?: ModelSmartnessTier.classifyModel(modelId)

            ProviderConfig(
                kind = kind,
                enabled = enabled,
                baseUrl = baseUrl,
                modelId = modelId,
                hasApiKey = SecurePrefsStore.hasSecret(appContext, "api_key_${kind.id}"),
                fetchedModels = cachedModels,
                reliabilityScore = reliability,
                assignedTier = assignedTier,
                hasManualTierOverride = manualTier != null
            )
        }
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
        if (clearTierOverride) {
            prefs.remove("prov_tier_${kind.id}")
        } else if (tierOverride != null) {
            prefs.putString("prov_tier_${kind.id}", tierOverride.name)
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
                    val req = Request.Builder()
                        .url("https://generativelanguage.googleapis.com/v1beta/models?key=$key")
                        .get()
                        .build()
                    AiHttpClient.catalogClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("Gemini HTTP ${resp.code}")
                        val arr = JSONObject(resp.body?.string().orEmpty()).optJSONArray("models")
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
                }
                else -> {
                    val base = config.baseUrl.trimEnd('/')
                    val url = if (base.endsWith("/models")) base else "$base/models"
                    val key = getApiKey(kind)
                    val reqBuilder = Request.Builder()
                        .url(url)
                        .get()
                        .header("Accept", "application/json")
                    if (key.isNotBlank()) reqBuilder.header("Authorization", "Bearer $key")
                    AiHttpClient.catalogClient.newCall(reqBuilder.build()).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("${kind.displayName} HTTP ${resp.code}")
                        val raw = resp.body?.string().orEmpty().trim()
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
     * Resolves the target provider for a given smartness tier (`ARCHITECT`, `BUILDER`, `WORKER`),
     * honoring Single-Model Repeat Mode, configured BYOK/Local providers, or the hedged zero-key free pool.
     */
    suspend fun complete(
        messages: List<ChatTurnMessage>,
        tier: ModelSmartnessTier,
        overrideProviderId: String? = null,
        forceNoReasoning: Boolean? = null,
        maxTokens: Int = 3600
    ): AiCompletionResult = withContext(Dispatchers.IO) {
        val noReasoning = forceNoReasoning ?: isNoReasoningEnabled()
        val routing = getTierRouting()
        val configuredTarget = overrideProviderId ?: when {
            routing.singleModelRepeatMode -> routing.singleModelProviderId
            tier == ModelSmartnessTier.ARCHITECT -> routing.architectProviderId
            tier == ModelSmartnessTier.BUILDER -> routing.builderProviderId
            else -> routing.workerProviderId
        }

        // Prioritize an enabled BYOK/Local provider matching the requested tier if routing is auto_free
        val resolvedTarget = if (overrideProviderId == null && configuredTarget == "auto_free") {
            val enabledByokOrLocal = getAllProviderConfigs().filter { cfg ->
                !cfg.kind.isFreeZeroKey && cfg.enabled && (!cfg.kind.requiresApiKey || cfg.hasApiKey)
            }
            val tierMatch = enabledByokOrLocal.firstOrNull { it.assignedTier == tier }
            when {
                tierMatch != null -> tierMatch.kind.id
                enabledByokOrLocal.size == 1 -> enabledByokOrLocal.first().kind.id
                else -> "auto_free"
            }
        } else {
            configuredTarget
        }

        if (resolvedTarget == "auto_free" || resolvedTarget.isBlank()) {
            return@withContext FreeAiReliabilityRouter.generateWithHedgedFreePool(
                context = appContext,
                messages = messages,
                tier = tier,
                noReasoning = noReasoning,
                maxTokens = maxTokens
            )
        }

        val kind = ProviderKind.fromId(resolvedTarget)
        val config = getAllProviderConfigs().first { it.kind == kind }

        if (kind.isFreeZeroKey) {
            return@withContext FreeAiReliabilityRouter.generateWithHedgedFreePool(
                context = appContext,
                messages = messages,
                tier = tier,
                noReasoning = noReasoning,
                forcedProviderId = kind.id,
                forcedModelId = config.modelId,
                maxTokens = maxTokens
            )
        }

        val apiKey = getApiKey(kind)
        if (kind.requiresApiKey && apiKey.isBlank()) {
            return@withContext FreeAiReliabilityRouter.generateWithHedgedFreePool(
                context = appContext,
                messages = messages,
                tier = tier,
                noReasoning = noReasoning,
                maxTokens = maxTokens
            )
        }

        return@withContext when (kind) {
            ProviderKind.GEMINI -> AiHttpClient.callGeminiNative(
                apiKey = apiKey,
                modelId = config.modelId,
                messages = messages,
                noReasoning = noReasoning,
                tier = tier,
                maxTokens = maxTokens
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
                        mapOf("HTTP-Referer" to "https://apkkiln.app", "X-Title" to "ApkKiln Studio")
                    } else emptyMap(),
                    maxTokens = maxTokens
                )
            }
        }
    }

    /**
     * Background context compaction via `kilo-auto/free` (disableReasoning = true, max_tokens = 600)
     * with deterministic fallback if network is unavailable.
     */
    suspend fun compactHistoryBullets(messagesToCompact: List<Pair<String, String>>): String = withContext(Dispatchers.IO) {
        val transcript = messagesToCompact.joinToString("\n") { (role, content) ->
            "${role.uppercase()}: ${content.take(500)}"
        }.take(6000)

        runCatching {
            val res = FreeAiReliabilityRouter.generateWithHedgedFreePool(
                context = appContext,
                messages = listOf(
                    ChatTurnMessage(
                        "system",
                        "Summarize the archived Android coding conversation into at most 6 concise factual bullet points (decisions, files modified, errors fixed). Output bullets only."
                    ),
                    ChatTurnMessage("user", transcript)
                ),
                tier = ModelSmartnessTier.WORKER,
                noReasoning = true,
                forcedProviderId = "kilo",
                forcedModelId = "kilo-auto/free",
                maxTokens = 600
            )
            res.text.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(6)
                .joinToString("\n")
        }.getOrElse {
            // Deterministic fallback
            messagesToCompact.take(6).joinToString("\n") { (role, content) ->
                "- ${role.uppercase()}: ${content.replace('\n', ' ').trim().take(120)}"
            }
        }
    }
}
