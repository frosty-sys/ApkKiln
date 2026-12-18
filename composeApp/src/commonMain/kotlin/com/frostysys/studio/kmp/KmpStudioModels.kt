package com.frostysys.studio.kmp

import kotlinx.serialization.Serializable

enum class ModelSmartnessTier(val label: String) {
    ARCHITECT("ARCHITECT"),
    BUILDER("BUILDER"),
    WORKER("WORKER");

    companion object {
        fun classifyModel(modelId: String): ModelSmartnessTier {
            val lower = modelId.lowercase()
            if (listOf("opus", "pro", "405b", "235b", "120b", "r1", "o3", "o4", "reason", "architect").any { lower.contains(it) }) {
                return ARCHITECT
            }
            if (listOf("mini", "nano", "lite", "haiku", "flash-lite", "7b", "8b", "3b", "1b", "worker").any { lower.contains(it) }) {
                return WORKER
            }
            return BUILDER
        }
    }
}

enum class ProviderKind(
    val id: String,
    val displayName: String,
    val isFreeZeroKey: Boolean,
    val defaultBaseUrl: String,
    val defaultModel: String
) {
    KILO_GATEWAY("kilo", "Kilo Gateway", true, "https://ai-gateway.kilo.ai/api/v1", "kilo-auto/free"),
    OVH_AI("ovh", "OVHcloud AI", true, "https://oai.endpoints.kepler.ai.cloud.ovh.net/v1", "Meta-Llama-3_3-70B-Instruct"),
    POLLINATIONS("pollinations", "Pollinations.ai", true, "https://text.pollinations.ai/openai", "openai"),
    AI_HORDE("aihorde", "AI Horde", true, "https://aihorde.net/api/v2", "koboldcpp/LLaMA2-13B-Tiefighter"),
    FREE_LLM("freellm", "FreeLLM", true, "https://apifreellm.com/api", "apifreellm-default"),

    GEMINI_NATIVE("gemini", "Google Gemini", false, "https://generativelanguage.googleapis.com/v1beta", "gemini-3.5-flash-lite"),
    OPENAI("openai", "OpenAI", false, "https://api.openai.com/v1", "gpt-4.1-mini"),
    OPENROUTER("openrouter", "OpenRouter", false, "https://openrouter.ai/api/v1", "anthropic/claude-sonnet-4"),
    GROQ("groq", "Groq", false, "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile"),
    OLLAMA_LAN("ollama", "Ollama (LAN)", false, "http://192.168.1.100:11434/v1", "qwen2.5-coder:7b"),
    LOCALHOST("localhost", "Localhost (127.0.0.1)", false, "http://127.0.0.1:11434/v1", "qwen2.5-coder:7b"),
    CUSTOM_OPENAI("custom", "Custom OpenAI", false, "https://api.example.com/v1", "default")
}

@Serializable
data class ProviderConfig(
    val id: String,
    val displayName: String,
    val isFreeZeroKey: Boolean,
    val enabled: Boolean,
    val baseUrl: String,
    val apiKey: String = "",
    val selectedModel: String,
    val availableModels: List<String> = emptyList(),
    val assignedTier: ModelSmartnessTier = ModelSmartnessTier.BUILDER,
    val hasManualTierOverride: Boolean = false
) {
    val kind: ProviderKind
        get() = ProviderKind.entries.firstOrNull { it.id == id } ?: ProviderKind.CUSTOM_OPENAI

    fun effectiveTier(): ModelSmartnessTier =
        if (hasManualTierOverride) assignedTier else ModelSmartnessTier.classifyModel(selectedModel)
}

@Serializable
data class TierRoutingConfig(
    val singleModelMode: Boolean = false,
    val singleModelProviderId: String = ProviderKind.KILO_GATEWAY.id,
    val architectProviderId: String = ProviderKind.KILO_GATEWAY.id,
    val builderProviderId: String = ProviderKind.OVH_AI.id,
    val workerProviderId: String = ProviderKind.POLLINATIONS.id
)

enum class StudioTabDestination(val label: String) {
    STUDIO("Studio"),
    FILES("Files"),
    BUILD("Build"),
    MODELS("Models")
}

enum class ToolActionType {
    PLAN,
    FILE_READ,
    FILE_WRITE,
    FILE_PATCH,
    FILE_MOVE,
    FILE_COPY,
    FILE_DELETE,
    HISTORY_READ,
    SPAWN_AGENT
}

data class AgentActionPill(
    val id: String,
    val type: ToolActionType,
    val title: String,
    val targetPath: String? = null,
    val detail: String = "",
    val success: Boolean = true,
    val tier: ModelSmartnessTier = ModelSmartnessTier.BUILDER,
    val linesAdded: Int = 0,
    val linesRemoved: Int = 0,
    val matchedOriginal: String? = null,
    val appliedReplacement: String? = null,
    val reverted: Boolean = false
)

data class StudioChatItem(
    val id: String,
    val isUser: Boolean,
    val message: String,
    val actions: List<AgentActionPill> = emptyList(),
    val modelBadge: String = "",
    val tier: ModelSmartnessTier? = null,
    val commitId: String? = null,
    val timestampMs: Long = kmpNowMillis()
)

data class AgentLiveActivity(
    val isRunning: Boolean = false,
    val currentMicroTask: String = "",
    val activeStep: Int = 0,
    val maxSteps: Int = 8,
    val activeTier: ModelSmartnessTier = ModelSmartnessTier.ARCHITECT,
    val activeModelName: String = "",
    val tokensPerSecond: Double = 0.0,
    val activeSubAgentsCount: Int = 0
)

data class ChatTurnMessage(
    val role: String,
    val content: String
)

data class FailedTurnContext(
    val originalUserPrompt: String,
    val failedModelId: String,
    val agentSteps: List<ChatTurnMessage>,
    val partialAssistantOutput: String,
    val completedOuterSteps: Int,
    val errorReason: String
)

@Serializable
data class StudioProjectMeta(
    val id: String,
    val name: String,
    val packageName: String,
    val createdAtMs: Long,
    val updatedAtMs: Long
)

data class VfsFileEntry(
    val path: String,
    val lineCount: Int,
    val byteSize: Int,
    val isModified: Boolean = false
)

@Serializable
data class VfsCommitSnapshot(
    val commitId: String,
    val message: String,
    val timestampMs: Long,
    val changedPaths: List<String>,
    val files: Map<String, String>
)

@Serializable
data class ArchivedHistoryCommit(
    val commitId: String,
    val timestampMs: Long,
    val summary: String,
    val transcript: String
)
