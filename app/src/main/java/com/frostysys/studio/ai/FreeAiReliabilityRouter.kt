package com.frostysys.studio.ai

import android.content.Context
import android.util.Log
import com.frostysys.studio.security.SecurePrefsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Evolved from `RnaFreeAiRouter`:
 * Zero-Key Free AI Reliability Router supporting:
 * - Kilo Gateway (`kilo-auto/free` + live `/models`)
 * - FreeLLM API (`https://apifreellm.com/api/chat`)
 * - OVHcloud AI (`Qwen3.5-397B`, `Qwen3.6-27B`, `Qwen3.5-9B`, `Mistral-Small-3.2-24B`, live `/v1/models`)
 * - Pollinations.ai (`openai`, `qwen-coder`, `deepseek`, live `/models`)
 * - AI Horde community cluster (live online worker models)
 *
 * Preserves Bayesian empirical smoothing (K=2.0) + recency EWMA (alpha=0.35) + latency bonus +
 * transient failure cooldowns + `1,600ms` hedged fast-start race across top 2 distinct enabled providers.
 */
object FreeAiReliabilityRouter {
    private const val TAG = "FreeAiReliabilityRouter"
    private const val KEY_METRICS_JSON = "free_router_metrics_v1"
    private const val KEY_DISABLED_PROVIDERS = "free_router_disabled_providers"
    private const val LIVE_CATALOG_TTL_MS = 30 * 60_000L

    private val warmupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val kiloRefreshing = AtomicBoolean(false)
    private val ovhRefreshing = AtomicBoolean(false)
    private val pollinationsRefreshing = AtomicBoolean(false)
    private val hordeRefreshing = AtomicBoolean(false)

    @Volatile private var cachedKiloModels: List<String> = emptyList()
    @Volatile private var cachedKiloAt: Long = 0L
    @Volatile private var cachedOvhModels: List<String> = emptyList()
    @Volatile private var cachedOvhAt: Long = 0L
    @Volatile private var cachedPollinationsModels: List<String> = emptyList()
    @Volatile private var cachedPollinationsAt: Long = 0L
    @Volatile private var cachedHordeModels: List<String> = emptyList()
    @Volatile private var cachedHordeAt: Long = 0L

    val CATALOG: List<FreeModelSpec> = listOf(
        // Kilo Gateway (Tier 1 cold-start default)
        FreeModelSpec("kilo-auto", "Kilo Auto Free", "kilo", "kilo-auto/free", ModelSmartnessTier.ARCHITECT, 94, "256K", "200/hr"),
        FreeModelSpec("kilo-ultra", "Nemotron 3 Ultra 550B", "kilo", "nvidia/nemotron-3-ultra-550b-a55b:free", ModelSmartnessTier.ARCHITECT, 91, "1M", "200/hr"),
        FreeModelSpec("kilo-coder", "Qwen 3 Coder Free", "kilo", "qwen/qwen3-coder:free", ModelSmartnessTier.BUILDER, 92, "256K", "200/hr"),
        FreeModelSpec("kilo-lightning", "Nemotron 3.5 Lightning", "kilo", "nvidia/nemotron-3-nano-30b-a3b:free", ModelSmartnessTier.WORKER, 91, "1M", "200/hr"),

        // FreeLLM API
        FreeModelSpec("freellm-auto", "FreeLLM Auto", "freellm", "freellm-auto", ModelSmartnessTier.BUILDER, 84, "64K", "Free"),

        // OVHcloud AI
        FreeModelSpec("ovh-qwen-397b", "Qwen 3.5 397B", "ovh", "Qwen3.5-397B-A17B", ModelSmartnessTier.ARCHITECT, 82, "262K", "2 RPM"),
        FreeModelSpec("ovh-qwen-27b", "Qwen 3.6 27B", "ovh", "Qwen3.6-27B", ModelSmartnessTier.BUILDER, 81, "262K", "2 RPM"),
        FreeModelSpec("ovh-mistral-24b", "Mistral Small 3.2 24B", "ovh", "Mistral-Small-3.2-24B-Instruct-2506", ModelSmartnessTier.BUILDER, 80, "128K", "2 RPM"),
        FreeModelSpec("ovh-qwen-9b", "Qwen 3.5 9B", "ovh", "Qwen3.5-9B", ModelSmartnessTier.WORKER, 83, "262K", "2 RPM"),

        // Pollinations.ai
        FreeModelSpec("pollinations-openai-large", "Pollinations OpenAI Large", "pollinations", "openai-large", ModelSmartnessTier.ARCHITECT, 74, "128K", "Free"),
        FreeModelSpec("pollinations-qwen-coder", "Pollinations Qwen Coder", "pollinations", "qwen-coder", ModelSmartnessTier.BUILDER, 75, "128K", "Free"),
        FreeModelSpec("pollinations-openai-fast", "Pollinations OpenAI Fast", "pollinations", "openai-fast", ModelSmartnessTier.WORKER, 76, "128K", "Free"),

        // AI Horde backup pool
        FreeModelSpec("aihorde-gemma", "AI Horde Gemma 31B", "aihorde", "gemma-4-31b-heretic", ModelSmartnessTier.WORKER, 60, "32K", "Cluster")
    )

    fun preWarmCatalogs(context: Context) {
        val appCtx = context.applicationContext
        warmupScope.launch {
            if (isProviderEnabled(appCtx, "kilo")) refreshKiloCatalogAsync()
            if (isProviderEnabled(appCtx, "ovh")) refreshOvhCatalogAsync()
            if (isProviderEnabled(appCtx, "pollinations")) refreshPollinationsCatalogAsync()
            if (isProviderEnabled(appCtx, "aihorde")) refreshHordeCatalogAsync()
        }
    }

    fun isProviderEnabled(context: Context, providerId: String): Boolean {
        val disabled = SecurePrefsStore.plainPrefs(context)
            .getStringSet(KEY_DISABLED_PROVIDERS, emptySet()).orEmpty()
        return providerId.lowercase(Locale.US) !in disabled
    }

    fun setProviderEnabled(context: Context, providerId: String, enabled: Boolean) {
        val prefs = SecurePrefsStore.plainPrefs(context)
        val current = prefs.getStringSet(KEY_DISABLED_PROVIDERS, emptySet()).orEmpty().toMutableSet()
        val key = providerId.lowercase(Locale.US)
        if (enabled) current.remove(key) else current.add(key)
        prefs.edit().putStringSet(KEY_DISABLED_PROVIDERS, current).apply()
    }

    fun getProviderAverageReliability(context: Context, providerId: String): Int {
        val states = getRuntimeStates(context).filter { it.spec.provider.equals(providerId, ignoreCase = true) }
        if (states.isEmpty()) return 80
        return states.maxOf { it.effectiveReliability }
    }

    fun resetMetrics(context: Context) {
        SecurePrefsStore.plainPrefs(context).edit().remove(KEY_METRICS_JSON).apply()
    }

    fun getCachedCatalogForProvider(providerId: String): List<String> = when (providerId.lowercase(Locale.US)) {
        "kilo" -> cachedKiloModels.ifEmpty { listOf("kilo-auto/free", "qwen/qwen3-coder:free", "nvidia/nemotron-3-nano-30b-a3b:free") }
        "ovh" -> cachedOvhModels.ifEmpty { listOf("Qwen3.5-397B-A17B", "Qwen3.6-27B", "Mistral-Small-3.2-24B-Instruct-2506", "Qwen3.5-9B") }
        "pollinations" -> cachedPollinationsModels.ifEmpty { listOf("openai", "openai-large", "openai-fast", "qwen-coder", "deepseek") }
        "aihorde" -> cachedHordeModels.ifEmpty { listOf("gemma-4-31b-heretic", "llama-3.2-3b") }
        "freellm" -> listOf("freellm-auto")
        else -> emptyList()
    }

    suspend fun fetchLiveModelsForFreeProvider(providerId: String): List<String> = withContext(Dispatchers.IO) {
        when (providerId.lowercase(Locale.US)) {
            "kilo" -> {
                fetchKiloModelsNow()
                getCachedCatalogForProvider("kilo")
            }
            "ovh" -> {
                fetchOvhModelsNow()
                getCachedCatalogForProvider("ovh")
            }
            "pollinations" -> {
                fetchPollinationsModelsNow()
                getCachedCatalogForProvider("pollinations")
            }
            "aihorde" -> {
                fetchHordeModelsNow()
                getCachedCatalogForProvider("aihorde")
            }
            "freellm" -> listOf("freellm-auto")
            else -> emptyList()
        }
    }

    fun getRuntimeStates(context: Context, preferredTier: ModelSmartnessTier? = null): List<FreeModelRuntimeState> {
        val root = loadMetricsRoot(context)
        val nowMs = System.currentTimeMillis()
        val states = CATALOG.map { spec ->
            val m = root.optJSONObject(spec.id)
            val succ = m?.optInt("successCount", 0) ?: 0
            val fail = m?.optInt("failureCount", 0) ?: 0
            val consecFail = m?.optInt("consecutiveFailures", 0) ?: 0
            val avgLat = m?.optLong("avgLatencyMs", 0L) ?: 0L
            val lastFailMs = m?.optLong("lastFailureMs", 0L) ?: 0L
            val cooldownUntil = m?.optLong("cooldownUntilMs", 0L) ?: 0L
            val defaultPrior = (spec.baseReliability / 100.0).coerceIn(0.20, 0.96)
            val ewma = m?.optDouble("ewmaSuccess", defaultPrior) ?: defaultPrior

            val rel = computeAdaptiveReliabilityScore(
                spec = spec,
                successCount = succ,
                failureCount = fail,
                consecutiveFailures = consecFail,
                ewmaSuccess = ewma,
                avgLatencyMs = avgLat,
                lastFailureMs = lastFailMs,
                nowMs = nowMs
            )

            FreeModelRuntimeState(
                spec = spec,
                enabled = isProviderEnabled(context, spec.provider),
                effectiveReliability = rel,
                successCount = succ,
                failureCount = fail,
                consecutiveFailures = consecFail,
                avgLatencyMs = avgLat,
                cooldownUntilMs = cooldownUntil
            )
        }

        return states.sortedWith(
            compareByDescending<FreeModelRuntimeState> { !it.isInCooldown }
                .thenByDescending { preferredTier != null && it.spec.tierAffinity == preferredTier }
                .thenByDescending { it.effectiveReliability }
                .thenByDescending { providerColdStartPriority(it.spec.provider) }
        )
    }

    /**
     * Runs a zero-key completion using the reliability-ranked pool + 1,600ms hedged fast-start race
     * across the top 2 distinct enabled free providers.
     */
    suspend fun generateWithHedgedFreePool(
        context: Context,
        messages: List<ChatTurnMessage>,
        tier: ModelSmartnessTier,
        noReasoning: Boolean,
        forcedProviderId: String? = null,
        forcedModelId: String? = null
    ): AiCompletionResult = withContext(Dispatchers.IO) {
        val ranked = getRuntimeStates(context, tier).filter { state ->
            state.enabled && (forcedProviderId == null || state.spec.provider.equals(forcedProviderId, ignoreCase = true))
        }
        if (ranked.isEmpty()) {
            throw IllegalStateException("No enabled zero-key free AI providers available. Enable a provider in Models & Keys.")
        }

        val distinctQueue = mutableListOf<FreeModelRuntimeState>()
        val seenProviders = mutableSetOf<String>()
        for (item in ranked) {
            if (seenProviders.add(item.spec.provider)) {
                distinctQueue.add(item)
            }
        }

        var lastError: Exception? = null
        val rateLimited = ConcurrentHashMap.newKeySet<String>()

        suspend fun attempt(state: FreeModelRuntimeState): AiCompletionResult? {
            val spec = state.spec
            val modelOverride = if (forcedProviderId != null && !forcedModelId.isNullOrBlank()) forcedModelId else null
            val startMs = System.currentTimeMillis()
            return try {
                val res = dispatchFreeProvider(
                    spec = spec,
                    modelOverride = modelOverride,
                    messages = messages,
                    noReasoning = noReasoning,
                    tier = tier
                )
                val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                val newRel = recordSuccess(context, spec.id, latency)
                res.copy(latencyMs = latency, reliabilityScore = newRel)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                val is429 = e.message.orEmpty().contains("HTTP 429")
                if (is429) rateLimited.add(spec.provider)
                recordFailure(context, spec.id, isRateLimited = is429)
                Log.w(TAG, "Free provider ${spec.provider}/${spec.id} failed: ${e.message}")
                null
            }
        }

        // 1,600ms hedged fast-start race across top 2 distinct enabled providers
        if (distinctQueue.size >= 2 && forcedProviderId == null) {
            val first = distinctQueue[0]
            val second = distinctQueue[1]
            val hedgedWinner = coroutineScope {
                val firstDeferred: Deferred<AiCompletionResult?> = async(Dispatchers.IO) { attempt(first) }
                val fast = withTimeoutOrNull(1_600L) { firstDeferred.await() }
                if (fast != null) return@coroutineScope fast
                if (firstDeferred.isCompleted) return@coroutineScope attempt(second)

                val secondDeferred: Deferred<AiCompletionResult?> = async(Dispatchers.IO) { attempt(second) }
                val channel = Channel<AiCompletionResult?>(2)
                val j1 = launch { channel.send(runCatching { firstDeferred.await() }.getOrNull()) }
                val j2 = launch { channel.send(runCatching { secondDeferred.await() }.getOrNull()) }
                var winner: AiCompletionResult? = null
                repeat(2) {
                    val outcome = channel.receive()
                    if (outcome != null && winner == null) {
                        winner = outcome
                        firstDeferred.cancel()
                        secondDeferred.cancel()
                        j1.cancel()
                        j2.cancel()
                    }
                }
                channel.close()
                winner
            }
            if (hedgedWinner != null) return@withContext hedgedWinner
        } else {
            attempt(distinctQueue.first())?.let { return@withContext it }
        }

        // Remaining distinct providers sequentially
        for (i in (if (forcedProviderId == null) 2 else 1) until distinctQueue.size) {
            val candidate = distinctQueue[i]
            if (candidate.spec.provider in rateLimited) continue
            attempt(candidate)?.let { return@withContext it }
        }

        throw IllegalStateException(
            lastError?.message ?: "All free AI providers are temporarily busy. Switch provider or retry."
        )
    }

    private suspend fun dispatchFreeProvider(
        spec: FreeModelSpec,
        modelOverride: String?,
        messages: List<ChatTurnMessage>,
        noReasoning: Boolean,
        tier: ModelSmartnessTier
    ): AiCompletionResult {
        return when (spec.provider) {
            "kilo" -> {
                val resolvedModel = modelOverride ?: resolveKiloModel(spec)
                AiHttpClient.callOpenAiCompatible(
                    endpointUrl = "https://api.kilo.ai/api/gateway/chat/completions",
                    apiKey = "anonymous",
                    modelId = resolvedModel,
                    providerId = "kilo",
                    providerName = "Kilo Gateway",
                    messages = messages,
                    noReasoning = noReasoning,
                    tier = tier,
                    extraHeaders = mapOf(
                        "HTTP-Referer" to "https://apkkiln.local",
                        "X-Title" to "ApkKiln Studio"
                    )
                )
            }
            "freellm" -> callFreeLlmEndpoint(messages, noReasoning, tier)
            "ovh" -> {
                val resolvedModel = modelOverride ?: resolveOvhModel(spec)
                AiHttpClient.callOpenAiCompatible(
                    endpointUrl = "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions",
                    apiKey = null,
                    modelId = resolvedModel,
                    providerId = "ovh",
                    providerName = "OVHcloud AI",
                    messages = messages,
                    noReasoning = noReasoning,
                    tier = tier
                )
            }
            "pollinations" -> {
                val resolvedModel = modelOverride ?: spec.openAiModelId
                AiHttpClient.callOpenAiCompatible(
                    endpointUrl = "https://text.pollinations.ai/openai",
                    apiKey = null,
                    modelId = resolvedModel,
                    providerId = "pollinations",
                    providerName = "Pollinations.ai",
                    messages = messages,
                    noReasoning = noReasoning,
                    tier = tier
                )
            }
            "aihorde" -> callAiHorde(spec, messages, noReasoning, tier)
            else -> throw IllegalStateException("Unsupported free provider: ${spec.provider}")
        }
    }

    private fun callFreeLlmEndpoint(
        messages: List<ChatTurnMessage>,
        noReasoning: Boolean,
        tier: ModelSmartnessTier
    ): AiCompletionResult {
        val combined = messages.joinToString("\n\n") { "${it.role.uppercase(Locale.US)}:\n${it.content}" }
        val startMs = System.currentTimeMillis()
        val conn = (URL("https://apifreellm.com/api/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "ApkKiln-Studio/1.0")
        }
        val payload = JSONObject().put("message", combined.take(12_000))
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
            it.write(payload.toString())
            it.flush()
        }
        val code = conn.responseCode
        if (code !in 200..299) {
            val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty().take(240)
            throw IllegalStateException("FreeLLM HTTP $code: $err")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }.trim()
        val parsed = if (body.startsWith("{")) {
            val json = JSONObject(body)
            json.optString("response", json.optString("message", json.optString("text", ""))).trim()
        } else {
            body
        }
        val cleanText = if (noReasoning) AiHttpClient.stripThinkBlocks(parsed) else parsed
        if (cleanText.isBlank()) throw IllegalStateException("Empty FreeLLM response")
        val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        return AiCompletionResult(
            text = cleanText,
            providerId = "freellm",
            providerName = "FreeLLM API",
            modelId = "freellm-auto",
            finishReason = "stop",
            latencyMs = latency,
            promptTokens = AiHttpClient.estimateTokens(combined),
            completionTokens = AiHttpClient.estimateTokens(cleanText),
            reliabilityScore = 84,
            tier = tier
        )
    }

    private suspend fun callAiHorde(
        spec: FreeModelSpec,
        messages: List<ChatTurnMessage>,
        noReasoning: Boolean,
        tier: ModelSmartnessTier
    ): AiCompletionResult {
        val combined = messages.joinToString("\n\n") { "${it.role.uppercase(Locale.US)}:\n${it.content}" }
        val clamped = if (combined.length > 6000) combined.take(2200) + "\n...\n" + combined.takeLast(3600) else combined
        val startMs = System.currentTimeMillis()
        val conn = (URL("https://aihorde.net/api/v2/generate/text/async").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 6_000
            readTimeout = 8_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("apikey", "0000000000")
            setRequestProperty("Client-Agent", "ApkKilnStudio:1.0:android")
        }
        val payload = JSONObject().apply {
            put("prompt", clamped)
            cachedHordeModels.firstOrNull()?.let { put("models", JSONArray().put(it)) }
            put("trusted_workers", false)
            put("slow_workers", true)
            put("params", JSONObject().apply {
                put("max_length", 512)
                put("max_context_length", 4096)
                put("temperature", 0.25)
            })
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
        val code = conn.responseCode
        if (code !in 200..299) {
            val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty().take(200)
            throw IllegalStateException("AI Horde HTTP $code: $err")
        }
        val jobId = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optString("id")
        if (jobId.isBlank()) throw IllegalStateException("AI Horde missing job id")

        repeat(12) {
            delay(1_250L)
            val pollConn = (URL("https://aihorde.net/api/v2/generate/text/status/$jobId").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                setRequestProperty("Client-Agent", "ApkKilnStudio:1.0:android")
            }
            if (pollConn.responseCode in 200..299) {
                val json = JSONObject(pollConn.inputStream.bufferedReader().use { it.readText() })
                if (json.optBoolean("done", false)) {
                    val rawText = json.optJSONArray("generations")?.optJSONObject(0)?.optString("text", "")?.trim().orEmpty()
                    val clean = if (noReasoning) AiHttpClient.stripThinkBlocks(rawText) else rawText
                    if (clean.isNotBlank()) {
                        val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                        return AiCompletionResult(
                            text = clean,
                            providerId = "aihorde",
                            providerName = "AI Horde",
                            modelId = spec.openAiModelId,
                            finishReason = "stop",
                            latencyMs = latency,
                            promptTokens = AiHttpClient.estimateTokens(clamped),
                            completionTokens = AiHttpClient.estimateTokens(clean),
                            reliabilityScore = 60,
                            tier = tier
                        )
                    }
                }
                if (json.optBoolean("faulted", false)) throw IllegalStateException("AI Horde job faulted")
            }
        }
        throw IllegalStateException("AI Horde queue timed out")
    }

    // ── Live Catalog Warmups ──────────────────────────────────────────────────

    private fun resolveKiloModel(spec: FreeModelSpec): String {
        if (System.currentTimeMillis() - cachedKiloAt >= LIVE_CATALOG_TTL_MS) refreshKiloCatalogAsync()
        val live = cachedKiloModels
        if (spec.id == "kilo-auto") return "kilo-auto/free"
        if (live.isNotEmpty()) {
            live.firstOrNull { it.equals(spec.openAiModelId, ignoreCase = true) }?.let { return it }
            if (spec.id.contains("coder")) live.firstOrNull { it.contains("coder", ignoreCase = true) }?.let { return it }
            if (spec.id.contains("ultra")) live.firstOrNull { it.contains("ultra", ignoreCase = true) }?.let { return it }
        }
        return spec.openAiModelId
    }

    private fun resolveOvhModel(spec: FreeModelSpec): String {
        if (System.currentTimeMillis() - cachedOvhAt >= LIVE_CATALOG_TTL_MS) refreshOvhCatalogAsync()
        val live = cachedOvhModels
        if (live.isNotEmpty()) {
            live.firstOrNull { it.equals(spec.openAiModelId, ignoreCase = true) }?.let { return it }
            live.firstOrNull { !it.contains("guard", ignoreCase = true) }?.let { return it }
        }
        return spec.openAiModelId
    }

    private fun refreshKiloCatalogAsync() {
        if (!kiloRefreshing.compareAndSet(false, true)) return
        warmupScope.launch {
            try { fetchKiloModelsNow() } finally { kiloRefreshing.set(false) }
        }
    }

    private fun fetchKiloModelsNow() {
        try {
            val conn = (URL("https://api.kilo.ai/api/gateway/models").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_000
                readTimeout = 5_000
                setRequestProperty("Authorization", "Bearer anonymous")
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                val arr = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("data")
                val freeIds = mutableListOf<String>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val id = item.optString("id", "").trim()
                        val promptPrice = item.optJSONObject("pricing")?.optString("prompt", "")?.trim()
                        val zero = promptPrice == "0" || promptPrice == "0.0" || promptPrice == "0.00"
                        if (id.isNotEmpty() && (id.contains(":free", true) || id.endsWith("/free", true) || zero)) {
                            freeIds.add(id)
                        }
                    }
                }
                if (freeIds.isNotEmpty()) cachedKiloModels = freeIds.distinct()
            }
        } catch (_: Exception) {
        } finally {
            cachedKiloAt = System.currentTimeMillis()
        }
    }

    private fun refreshOvhCatalogAsync() {
        if (!ovhRefreshing.compareAndSet(false, true)) return
        warmupScope.launch {
            try { fetchOvhModelsNow() } finally { ovhRefreshing.set(false) }
        }
    }

    private fun fetchOvhModelsNow() {
        try {
            val conn = (URL("https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/models").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_000
                readTimeout = 5_000
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                val arr = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).optJSONArray("data")
                val ids = mutableListOf<String>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val id = arr.optJSONObject(i)?.optString("id", "")?.trim().orEmpty()
                        val lower = id.lowercase(Locale.US)
                        val nonChat = lower.contains("whisper") || lower.contains("embed") || lower.contains("bge") || lower.contains("audio")
                        if (id.isNotEmpty() && !nonChat) ids.add(id)
                    }
                }
                if (ids.isNotEmpty()) cachedOvhModels = ids.distinct()
            }
        } catch (_: Exception) {
        } finally {
            cachedOvhAt = System.currentTimeMillis()
        }
    }

    private fun refreshPollinationsCatalogAsync() {
        if (!pollinationsRefreshing.compareAndSet(false, true)) return
        warmupScope.launch {
            try { fetchPollinationsModelsNow() } finally { pollinationsRefreshing.set(false) }
        }
    }

    private fun fetchPollinationsModelsNow() {
        try {
            val conn = (URL("https://text.pollinations.ai/models").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_000
                readTimeout = 5_000
            }
            if (conn.responseCode in 200..299) {
                val raw = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                val arr = if (raw.startsWith("[")) JSONArray(raw) else JSONObject(raw).optJSONArray("data")
                val names = mutableListOf<String>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val name = obj.optString("name", obj.optString("id", "")).trim()
                        if (name.isNotEmpty()) names.add(name)
                    }
                }
                if (names.isNotEmpty()) cachedPollinationsModels = names.distinct()
            }
        } catch (_: Exception) {
        } finally {
            cachedPollinationsAt = System.currentTimeMillis()
        }
    }

    private fun refreshHordeCatalogAsync() {
        if (!hordeRefreshing.compareAndSet(false, true)) return
        warmupScope.launch {
            try { fetchHordeModelsNow() } finally { hordeRefreshing.set(false) }
        }
    }

    private fun fetchHordeModelsNow() {
        try {
            val conn = (URL("https://aihorde.net/api/v2/status/models?type=text").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 4_000
                readTimeout = 5_000
                setRequestProperty("Client-Agent", "ApkKilnStudio:1.0:android")
            }
            if (conn.responseCode in 200..299) {
                val arr = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
                val list = mutableListOf<Pair<String, Int>>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim()
                    val count = obj.optInt("count", 0)
                    if (name.isNotEmpty() && count > 0) list.add(name to count)
                }
                if (list.isNotEmpty()) cachedHordeModels = list.sortedByDescending { it.second }.map { it.first }
            }
        } catch (_: Exception) {
        } finally {
            cachedHordeAt = System.currentTimeMillis()
        }
    }

    // ── Bayesian + EWMA Reliability Scoring ───────────────────────────────────

    private fun providerColdStartPriority(provider: String): Int = when (provider.lowercase(Locale.US)) {
        "kilo" -> 5
        "freellm" -> 4
        "ovh" -> 3
        "pollinations" -> 2
        else -> 1
    }

    private fun computeAdaptiveReliabilityScore(
        spec: FreeModelSpec,
        successCount: Int,
        failureCount: Int,
        consecutiveFailures: Int,
        ewmaSuccess: Double,
        avgLatencyMs: Long,
        lastFailureMs: Long,
        nowMs: Long
    ): Int {
        val total = successCount + failureCount
        if (total <= 0) return spec.baseReliability.coerceIn(10, 99)

        val priorProb = (spec.baseReliability / 100.0).coerceIn(0.20, 0.96)
        val bayesian = (successCount + 2.0 * priorProb) / (total + 2.0)
        val blended = (0.55 * bayesian) + (0.45 * ewmaSuccess.coerceIn(0.0, 1.0))
        val proofBonus = if (successCount > 0 && consecutiveFailures == 0) min(7.0, successCount * 1.75) else 0.0
        val speedAdj = when {
            avgLatencyMs in 1L..2500L -> 3.0
            avgLatencyMs in 2501L..5500L -> 1.5
            avgLatencyMs > 12_000L -> -3.0
            else -> 0.0
        }
        val rawPenalty = min(34.0, consecutiveFailures * 11.0)
        val penalty = if (consecutiveFailures > 0 && lastFailureMs > 0L) {
            val age = (nowMs - lastFailureMs).coerceAtLeast(0L)
            when {
                age > 3 * 60 * 60_000L -> rawPenalty * 0.25
                age > 30 * 60_000L -> rawPenalty * 0.50
                else -> rawPenalty
            }
        } else rawPenalty

        return ((blended * 100.0) + proofBonus + speedAdj - penalty).roundToInt().coerceIn(5, 99)
    }

    private fun loadMetricsRoot(context: Context): JSONObject {
        val raw = SecurePrefsStore.plainPrefs(context).getString(KEY_METRICS_JSON, null) ?: return JSONObject()
        return runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
    }

    @Synchronized
    private fun recordSuccess(context: Context, modelId: String, latencyMs: Long): Int {
        val spec = CATALOG.firstOrNull { it.id == modelId }
        val root = loadMetricsRoot(context)
        val now = System.currentTimeMillis()
        val entry = root.optJSONObject(modelId) ?: JSONObject()
        val succ = entry.optInt("successCount", 0) + 1
        val fail = entry.optInt("failureCount", 0)
        val prior = ((spec?.baseReliability ?: 75) / 100.0).coerceIn(0.20, 0.96)
        val prevEwma = entry.optDouble("ewmaSuccess", prior)
        val newEwma = (0.65 * prevEwma) + (0.35 * 1.0)
        val prevLat = entry.optLong("avgLatencyMs", 0L)
        val newLat = if (prevLat <= 0L) latencyMs else ((prevLat * 65L) + (latencyMs * 35L)) / 100L
        val score = if (spec != null) {
            computeAdaptiveReliabilityScore(spec, succ, fail, 0, newEwma, newLat, entry.optLong("lastFailureMs", 0L), now)
        } else (newEwma * 100.0).roundToInt().coerceIn(10, 99)

        entry.put("successCount", succ)
        entry.put("failureCount", fail)
        entry.put("consecutiveFailures", 0)
        entry.put("ewmaSuccess", newEwma)
        entry.put("avgLatencyMs", newLat)
        entry.put("cooldownUntilMs", 0L)
        root.put(modelId, entry)
        SecurePrefsStore.plainPrefs(context).edit().putString(KEY_METRICS_JSON, root.toString()).apply()
        return score
    }

    @Synchronized
    private fun recordFailure(context: Context, modelId: String, isRateLimited: Boolean) {
        val spec = CATALOG.firstOrNull { it.id == modelId }
        val root = loadMetricsRoot(context)
        val now = System.currentTimeMillis()
        val entry = root.optJSONObject(modelId) ?: JSONObject()
        val succ = entry.optInt("successCount", 0)
        val fail = entry.optInt("failureCount", 0) + 1
        val consec = entry.optInt("consecutiveFailures", 0) + 1
        val prior = ((spec?.baseReliability ?: 75) / 100.0).coerceIn(0.20, 0.96)
        val prevEwma = entry.optDouble("ewmaSuccess", prior)
        val alpha = if (isRateLimited) 0.25 else 0.35
        val newEwma = (1.0 - alpha) * prevEwma
        val cooldown = when {
            isRateLimited -> 90_000L
            consec == 1 -> 15_000L
            consec == 2 -> 120_000L
            else -> 480_000L
        }
        entry.put("successCount", succ)
        entry.put("failureCount", fail)
        entry.put("consecutiveFailures", consec)
        entry.put("ewmaSuccess", newEwma)
        entry.put("lastFailureMs", now)
        entry.put("cooldownUntilMs", now + cooldown)
        root.put(modelId, entry)
        SecurePrefsStore.plainPrefs(context).edit().putString(KEY_METRICS_JSON, root.toString()).apply()
    }
}
