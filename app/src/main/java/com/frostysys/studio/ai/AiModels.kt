package com.frostysys.studio.ai

enum class ModelSmartnessTier(val label: String, val badge: String, val description: String) {
    ARCHITECT(
        label = "Architect",
        badge = "ARCH",
        description = "Plans architecture, wires navigation, heals compiler errors, spawns workers"
    ),
    BUILDER(
        label = "Builder",
        badge = "BUILD",
        description = "Implements single feature screens & ViewModels (<= 180 lines per turn)"
    ),
    WORKER(
        label = "Worker",
        badge = "WORK",
        description = "Fast single-file edits: Theme.kt, strings.xml, models, surgical patches"
    )
}

enum class ProviderKind(
    val id: String,
    val displayName: String,
    val isFreeZeroKey: Boolean,
    val defaultBaseUrl: String,
    val defaultModelId: String,
    val requiresApiKey: Boolean,
    val isLocalPreset: Boolean = false
) {
    // Zero-Key Free Providers
    KILO(
        id = "kilo",
        displayName = "Kilo Gateway",
        isFreeZeroKey = true,
        defaultBaseUrl = "https://api.kilo.ai/api/gateway",
        defaultModelId = "kilo-auto/free",
        requiresApiKey = false
    ),
    FREELM(
        id = "freellm",
        displayName = "FreeLLM API",
        isFreeZeroKey = true,
        defaultBaseUrl = "https://apifreellm.com/api",
        defaultModelId = "freellm-auto",
        requiresApiKey = false
    ),
    OVH(
        id = "ovh",
        displayName = "OVHcloud AI",
        isFreeZeroKey = true,
        defaultBaseUrl = "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1",
        defaultModelId = "Qwen3.6-27B",
        requiresApiKey = false
    ),
    POLLINATIONS(
        id = "pollinations",
        displayName = "Pollinations.ai",
        isFreeZeroKey = true,
        defaultBaseUrl = "https://text.pollinations.ai",
        defaultModelId = "openai",
        requiresApiKey = false
    ),
    AI_HORDE(
        id = "aihorde",
        displayName = "AI Horde",
        isFreeZeroKey = true,
        defaultBaseUrl = "https://aihorde.net/api/v2",
        defaultModelId = "gemma-4-31b-heretic",
        requiresApiKey = false
    ),

    // BYOK & Local Presets
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini (Native)",
        isFreeZeroKey = false,
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModelId = "gemini-2.5-flash",
        requiresApiKey = true
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        isFreeZeroKey = false,
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModelId = "gpt-4o-mini",
        requiresApiKey = true
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter",
        isFreeZeroKey = false,
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModelId = "qwen/qwen3-coder:free",
        requiresApiKey = true
    ),
    GROQ(
        id = "groq",
        displayName = "Groq",
        isFreeZeroKey = false,
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModelId = "llama-3.3-70b-versatile",
        requiresApiKey = true
    ),
    OLLAMA(
        id = "ollama",
        displayName = "Ollama (LAN)",
        isFreeZeroKey = false,
        defaultBaseUrl = "http://192.168.1.100:11434/v1",
        defaultModelId = "qwen2.5-coder:14b",
        requiresApiKey = false,
        isLocalPreset = true
    ),
    LOCALHOST(
        id = "localhost",
        displayName = "Localhost Server",
        isFreeZeroKey = false,
        defaultBaseUrl = "http://127.0.0.1:8080/v1",
        defaultModelId = "local-model",
        requiresApiKey = false,
        isLocalPreset = true
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom OpenAI Endpoint",
        isFreeZeroKey = false,
        defaultBaseUrl = "https://api.example.com/v1",
        defaultModelId = "custom-model",
        requiresApiKey = false,
        isLocalPreset = false
    );

    companion object {
        fun fromId(id: String?): ProviderKind =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: KILO
    }
}

data class ProviderConfig(
    val kind: ProviderKind,
    val enabled: Boolean,
    val baseUrl: String,
    val modelId: String,
    val hasApiKey: Boolean,
    val fetchedModels: List<String> = emptyList(),
    val reliabilityScore: Int = 85
)

data class TierRoutingConfig(
    val architectProviderId: String = "auto_free",
    val builderProviderId: String = "auto_free",
    val workerProviderId: String = "auto_free",
    val singleModelRepeatMode: Boolean = false,
    val singleModelProviderId: String = "auto_free"
)

data class ChatTurnMessage(
    val role: String, // "system", "user", "assistant"
    val content: String
)

data class AiCompletionResult(
    val text: String,
    val providerId: String,
    val providerName: String,
    val modelId: String,
    val finishReason: String,
    val latencyMs: Long,
    val promptTokens: Int,
    val completionTokens: Int,
    val reliabilityScore: Int,
    val tier: ModelSmartnessTier
) {
    val tokensPerSecond: Double
        get() = if (latencyMs > 0L) (completionTokens * 1000.0) / latencyMs else 0.0
}

data class FreeModelSpec(
    val id: String,
    val displayName: String,
    val provider: String, // "kilo", "freellm", "ovh", "pollinations", "aihorde"
    val openAiModelId: String,
    val tierAffinity: ModelSmartnessTier,
    val baseReliability: Int,
    val contextBadge: String,
    val rateLimitBadge: String
)

data class FreeModelRuntimeState(
    val spec: FreeModelSpec,
    val enabled: Boolean,
    val effectiveReliability: Int,
    val successCount: Int,
    val failureCount: Int,
    val consecutiveFailures: Int,
    val avgLatencyMs: Long,
    val cooldownUntilMs: Long
) {
    val isInCooldown: Boolean get() = cooldownUntilMs > System.currentTimeMillis()
}
