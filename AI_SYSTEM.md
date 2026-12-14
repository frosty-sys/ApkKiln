# 🧠 RNA. TV — AI System Architecture & Developer Guide

This document explains how **RNA. TV** delivers zero-configuration, keyless AI across its full-screen **RNA. AI** chat app, **EdVanced Voice Assistant**, **ADB AI Assistant**, and **Autonomous Screen Agent** — plus how any Android/Kotlin developer can reimplement the exact same multi-provider router, tool-calling DSL, and screen-agent loop in their own app.

---

## 1. High-Level Architecture

RNA. TV's AI stack is divided into **four decoupled layers** inside `app/src/main/java/com/frosty-sys/ui/tv/`:

| Layer | Source File(s) | Responsibility |
| --- | --- | --- |
| **1. Multi-Provider Free AI Router** | `RnaFreeAiRouter.kt` | Keyless routing across 4 free providers (Kilo Gateway, OVHcloud AI, Pollinations.ai, AI Horde) + optional user-provided BYOK Gemini key + optional OVH Whisper speech-to-text. Implements Bayesian/EWMA adaptive reliability scoring, background `/models` catalog caching, and 1,600ms hedged fast-start failover. |
| **2. Text-Bot Tool & App-Creation Engine** | `RnaAiToolsEngine.kt`, `RnaAiTvAppScreen.kt`, `TvVoiceAssistantOverlay.kt` | Translates inline model directives (`$start ... rna-tools;`, `$start ... app-tools;`, `$start [url] browser;`, `$start [pkg] app;`, `[OPEN_BROWSER: ...]`, `[OPEN_APP: ...]`, `[AGENT_GOAL: ...]`) into real Android TV OS actions, browser launches, Control Panel mutations, automation triggers, and instant web/HTML app creation while stripping raw directives from visible chat & TTS output. |
| **3. Autonomous Screen & DOM Agent** | `RnaAutonomousAgent.kt`, `RnaHomeInterceptorService.kt`, `TvBrowserTab.kt` | Multi-step vision + DOM control loop (up to 8 steps per goal) that captures TV screenshots, reads live interactive WebView DOM elements via `BrowserAgentBridge`, emits remote D-Pad / text / click / browser commands, and executes them natively through Android Accessibility and WebView JS injection. |
| **4. ADB Shell AI Agent** | `RnaAdbAiAssistant.kt`, `RnaAdbEngine.kt` | Conversational ADB agent with persistent memory that executes real wireless/local ADB shell commands, inspects stdout/stderr, and iteratively repairs or updates scripts. |

### Zero-Key Security Guarantee
- RNA. TV **never ships or uses a developer-bundled API key** (`BuildConfig.GEMINI_API_KEY` is intentionally excluded in `app/build.gradle.kts`).
- Every user gets **keyless free AI immediately on first launch**.
- If a user optionally adds their own Google Gemini API key (in TV Control Panel or Phone Controller), it is stored locally in `SharedPreferences` and prepended to the candidate catalog without disabling free fallback providers.

---

## 2. Complete Catalog of Free APIs, Endpoints & Models

### 2.1 Tier 1 (Cold-Start Default): Kilo Gateway (`kilo`)
Fast, OpenAI-compatible anonymous free gateway (~200 requests/hour anonymous tier).

- **Chat Completions Endpoint**: `POST https://api.kilo.ai/api/gateway/chat/completions`
- **Live Models Catalog (Background Cache, 30 min TTL)**:
  - Primary: `GET https://api.kilo.ai/api/gateway/models`
  - Fallback: `GET https://ai-gateway.kilo.ai/api/v1/models`
- **Required Headers**:
  ```http
  Content-Type: application/json; charset=UTF-8
  Accept: application/json
  Authorization: Bearer anonymous
  HTTP-Referer: https://rnatv.app
  X-Title: RNA TV
  ```
- **Configured Models**:
  | Internal ID | Display Name | Upstream `model` ID | Context | Vision | Tools | Base Rel. |
  | --- | --- | --- | --- | :---: | :---: | :---: |
  | `kilo-auto` | Kilo Auto | `kilo-auto/free` | 256K | Yes | Yes | 94% |
  | `dots3-note-preview` | Dots3 Note Preview | `kilo-auto/free` (resolved live) | 512K | Yes | Yes | 93% |
  | `free-router` | Free Router | `kilo-auto/free` | 200K | Yes | Yes | 92% |
  | `nemotron-3.5-lightning` | Nemotron 3.5 Lightning | `nvidia/nemotron-3-nano-30b-a3b:free` | 1M | No | Yes | 91% |
  | `nemotron-3-ultra-550b` | Nemotron 3 Ultra 550B | `nvidia/nemotron-3-ultra-550b-a55b:free` | 1M | No | Yes | 90% |
  | `north-mini-code` | North Mini Code | `qwen/qwen3-coder:free` | 256K | No | Yes | 89% |
  | `nemotron-3.5-super-vl` | Nemotron 3.5 Super VL | `nvidia/nemotron-3.5-super-vl:free` | 256K | Yes | Yes | 89% |
  | `nemotron-3-nano-omni-reasoning` | Nemotron 3 Nano Omni Reasoning | `nvidia/nemotron-nano-12b-v2-vl:free` | 256K | Yes | Yes | 88% |

---

### 2.2 Tier 2: OVHcloud AI Endpoints (`ovh`) + Free Whisper STT
High-quality anonymous European inference endpoints (~2 RPM anonymous rate limit).

- **Chat Completions Endpoint**: `POST https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/chat/completions`
- **Live Models Catalog**: `GET https://oai.endpoints.kepler.ai.cloud.ovh.net/v1/models`
- **Headers**:
  ```http
  Content-Type: application/json; charset=UTF-8
  Accept: application/json
  User-Agent: RNA-TV-Launcher/3.8
  ```
- **Configured Chat & Vision Models**:
  | Internal ID | Display Name | Upstream `model` ID | Context | Vision | Base Rel. |
  | --- | --- | --- | --- | :---: | :---: |
  | `qwen3.5-9b` | Qwen3.5 9B | `Qwen3.5-9B` | 262K | No | 79% |
  | `llama-3.3-70b` | Llama 3.3 70B | `Meta-Llama-3_3-70B-Instruct` | 128K | No | 78% |
  | `qwen3.8-27b` / `qwen3.6-27b` | Qwen3.8 / Qwen3.6 27B | `Qwen3.6-27B` | 262K | No | 77% |
  | `qwen3.5-397b` | Qwen3.5 397B | `Qwen3.5-397B-A17B` | 262K | Yes | 76% |
  | `mistral-small-3.2-24b` | Mistral Small 3.2 24B | `Mistral-Small-3.2-24B-Instruct-2506` | 128K | Yes | 76% |
  | `qwen2.5-vl-72b` | Qwen2.5 VL 72B | `Qwen2.5-VL-72B-Instruct` | 128K | Yes | 75% |
  | `gpt-oss-120b` | GPT OSS 120B | `gpt-oss-120b` | 128K | No | 74% |
  | `gpt-oss-20b` | GPT OSS 20B | `gpt-oss-20b` | 128K | No | 74% |
  | `qwen3guard-gen-8b` / `0.6b` | Qwen3Guard 8B / 0.6B | `Qwen3Guard-Gen-8B` / `Qwen3Guard-Gen-0.6B` | 32K | No | 72% |

- **Optional Free Speech-to-Text (OVH Whisper — Disabled by Default, Fallback to Android `SpeechRecognizer`)**:
  - `POST https://whisper-large-v3-turbo.endpoints.kepler.ai.cloud.ovh.net/api/openai_compat/v1/audio/transcriptions`
  - `POST https://whisper-large-v3.endpoints.kepler.ai.cloud.ovh.net/api/openai_compat/v1/audio/transcriptions`
  - Captures 16 kHz mono 16-bit PCM via `AudioRecord`, detects silence (RMS `< 650.0` for `1,150ms` after speech start, max `4,500ms`), wraps raw PCM in a 44-byte RIFF/WAVE header, and uploads as `multipart/form-data` (`file=speech.wav`, `response_format=json`).

---

### 2.3 Tier 3 & Final Safety Net: Pollinations.ai (`pollinations`)
Keyless OpenAI-compatible text and vision gateway. Also serves as Pass 3 safety net when primary providers are rate-limited.

- **Chat Completions Endpoint**: `POST https://text.pollinations.ai/openai`
- **Live Models Catalog**: `GET https://text.pollinations.ai/models`
- **Payload Fields**: `model`, `messages`, `temperature`, `private: true`
- **Configured Models**: `openai` (vision), `openai-fast` (vision), `openai-large` (vision), `deepseek`, `qwen-coder`, `deepseek-reasoning`, `mistral`, `llama`.

---

### 2.4 Tier 4: AI Horde (`aihorde`)
Community-distributed volunteer GPU cluster for async text generation (no account required).

- **Live Online Workers Catalog**: `GET https://aihorde.net/api/v2/status/models?type=text`
- **Submit Async Job**: `POST https://aihorde.net/api/v2/generate/text/async`
- **Poll Job Status**: `GET https://aihorde.net/api/v2/generate/text/status/{jobId}` (polls up to 12 times at `1,250ms` intervals)
- **Required Headers**:
  ```http
  apikey: 0000000000
  Client-Agent: RNA-TV:3.8:android
  Content-Type: application/json; charset=UTF-8
  ```
- **Prompt Safety Clamp**: Prompts longer than 6,000 characters are head/tail clamped (`2,400` head + `3,400` tail) with `max_length = 384`, `max_context_length = 4096`.
- **Worker Matching**: Matches requested model names dynamically against live online workers sorted by worker count; omits `models` array if none match so any available volunteer worker picks up the job.

---

### 2.5 Optional BYOK: Google Gemini API (`gemini`)
Used **only** when the user pastes their own Gemini API key in Settings / Phone Controller.

- **Endpoint**: `POST https://generativelanguage.googleapis.com/v1beta/models/{modelName}:generateContent?key={apiKey}`
- **Lightweight Model List (`AVAILABLE_GEMINI_MODELS`)**:
  1. `gemini-3.5-flash-lite` *(Default Lightweight)*
  2. `gemini-3.6-flash` *(Fast Balanced)*
  3. `gemini-4-hydrogen` *(Compact Next-Gen)*
  4. `gemini-3.5-flash` *(Fast Multimodal)*
  5. `gemini-2.5-flash-lite` *(Ultra Low Latency)*
  6. `gemini-2.5-flash` *(Lightweight Stable)*
- **Alias Fallback Chain**: If a requested Gemini model ID returns HTTP 400/404, the router automatically walks `[spec.id, spec.openAiModelId, "gemini-2.5-flash", "gemini-2.0-flash"]` before falling back to the free providers.

---

## 3. Adaptive Reliability Scoring & Hedged Fast-Start Router

Rather than hardcoding one fragile free endpoint, `RnaFreeAiRouter` learns which providers work best **on each specific user's device, ISP, and TV profile** (stored under `ai_router_model_metrics_v3_<profileId>`).

### 3.1 Background Catalog Pre-Warming (0ms Request Overhead)
Calling `RnaFreeAiRouter.preWarmProviderCatalogs(context)` when RNA AI opens fetches `/models` catalogs asynchronously on `Dispatchers.IO` with a **30-minute TTL** (`LIVE_CATALOG_TTL_MS`). Live chat requests **never block** on catalog refreshes — they read `@Volatile` cached IDs in 0ms and trigger a background refresh only if stale.

### 3.2 Adaptive Reliability Formula (`computeAdaptiveReliabilityScore`)
1. **Cold Start (`successCount + failureCount == 0`)**:
   Returns the curated `baseReliability` prior (ordering Kilo → OVH → Pollinations → AI Horde).
2. **After Live Calls (`total >= 1`)**:
   - **Bayesian Empirical Rate** (`priorWeight K = 2.0`):
     $$\text{bayesian} = \frac{\text{successCount} + K \cdot \text{priorRate}}{\text{successCount} + \text{failureCount} + K}$$
   - **Recency EWMA** (`alpha = 0.35` on success or hard error; `0.25` on HTTP 429 rate-limit):
     $$\text{ewma}_{t} = (1 - \alpha)\,\text{ewma}_{t-1} + \alpha \cdot y_t \quad (y_t \in \{0, 1\})$$
   - **Blended Score**: `55% Bayesian + 45% EWMA` (scaled `0..100`).
   - **Real-Use Proof Bonus**: `+min(7.0, successCount * 1.75)` so proven models outrank untested cold-start priors.
   - **Measured Latency Bonus/Penalty**:
     - `avgLatencyMs <= 2,500ms` → `+3.0`
     - `avgLatencyMs <= 5,500ms` → `+1.5`
     - `avgLatencyMs > 12,000ms` → `-3.0`
   - **Time-Decaying Consecutive-Failure Streak Penalty**:
     - Raw penalty: `min(34.0, consecutiveFailures * 11.0)`
     - Decays to **50%** after 30 minutes and **25%** after 3 hours so previously down providers naturally recover.
3. **Cooldown Windows (`recordModelFailure`)**:
   - HTTP `429` (rate limit): **90 seconds**
   - 1st consecutive error: **15 seconds** (quick skip)
   - 2nd consecutive error: **2 minutes** (`120s`)
   - 3+ consecutive errors: **8 minutes** (`480s`)

Models are sorted in `AUTO_RELIABILITY` mode by:
`(not in cooldown) → effectiveReliability → (has proven success with 0 streak) → providerColdStartPriority → overallScore → intelligenceScore`.

### 3.3 Multi-Pass Hedged Fast-Start Execution
To avoid waiting 10+ seconds when a free gateway silently stalls:
1. **Pass 1 — Hedged Race Across Distinct Providers**:
   - Selects the #1 candidate per distinct enabled provider (avoiding hammering the same rate-limited host).
   - Launches **Provider #1** at `t = 0ms`.
   - If Provider #1 has not responded within **`1,600ms`** (or fails sooner), launches **Provider #2** concurrently via a coroutine `Channel` race.
   - First valid non-empty response wins immediately; the slower coroutine is cancelled.
2. **Pass 1B — Remaining Distinct Providers**:
   - Walks remaining unattempted providers sequentially (skipping providers that returned HTTP 429 during this turn).
3. **Pass 2 — Secondary Models**:
   - Tries up to 2 additional high-scoring models from non-rate-limited providers.
4. **Pass 3 — Pollinations Safety Net**:
   - If all above fail and Pollinations is enabled, performs a final attempt on `pollinations-openai`.

Every request appends an `AiUsageLogRecord` (capped at 200 entries) tracking TTFT, total latency, estimated/reported tokens, tokens/sec, fallback trail, and post-call reliability score.

### 3.4 OpenAI Response Normalization
`extractOpenAiChatCompletionResult` handles quirks across free inference gateways:
- Supports both plain string `message.content` and array-of-parts `message.content[].text`.
- Strips reasoning tags (`<think>...</think>`) automatically while falling back to `reasoning_content` / `reasoning` if `content` is empty.
- Rejects accidental HTML error pages (`<!DOCTYPE` / `<html`) instead of leaking them into chat.
- Encodes vision attachments as JPEG (max `960×540`, quality `76`) inside standard `image_url` Base64 data URIs (`data:image/jpeg;base64,...`), or Gemini `inlineData` for BYOK calls.

---

## 4. How Text Bots Open Webpages, Launch Apps & Control the OS

RNA. TV does not rely on fragile vendor-specific JSON function-calling schemas (which many free models ignore or format inconsistently). Instead, it uses a **lightweight, human-readable inline directive DSL** injected into the system prompt and parsed via regex on the client before rendering or speaking the reply.

### 4.1 Browser & App Action Tags (Chat & Voice Assistant)
In `RnaAiTvAppScreen.kt` (`generateRnaAiChatResponse`) and `TvVoiceAssistantOverlay.kt`:
- **Open Webpage in Built-In RNA Browser** *(external browsers are explicitly blocked)*:
  - Chat tag: `[OPEN_BROWSER: https://example.com]`
  - Voice/Agent directive: `$start https://example.com browser;`
  - Parsed via `Regex("""\[OPEN_BROWSER:\s*([^\]]+)\]""", IGNORE_CASE)` and `Regex("""\$start\s+([^\s;]+(?:\s+[^\s;]+)*?)\s+(app|browser)\s*;?""", IGNORE_CASE)`.
  - Routed straight into RNA's built-in TV Browser (`handleAiBrowserUrl` / `TvBrowserTab` / `WebContainerActivity`).
- **Launch Installed TV App**:
  - `[OPEN_APP: package_or_app_name]` or `$start com.google.android.youtube.tv rna-tools;` or `$start com.google.android.youtube.tv app;`
  - Resolved against `installedApps` by package name or fuzzy display label.
- **Escalate to Autonomous Screen Agent**:
  - `[AGENT_GOAL: <multi-step goal description>]` — hands off control to `RnaAutonomousAgent.startGoal(...)`.

### 4.2 System Control DSL (`$start ... rna-tools;` in `RnaAiToolsEngine.kt`)
All `$start ... rna-tools;` commands are parsed, executed on the Main thread, summarized into a compact status chip, and stripped from the chat/TTS text:

| Category | Example Directive | Effect |
| --- | --- | --- |
| **Launch App** | `$start com.netflix.ninja rna-tools;` | Launches the package via `PackageManager` |
| **Change Wallpaper** | `$start wallpaper.wp_12.jpg rna-tools;` | Sets static or live wallpaper for the active profile (or `ProfileName.wp_15.jpg` for a specific profile) |
| **Switch Profile** | `$start profile.Kids rna-tools;` | Switches active TV profile (respecting profile/parental locks) |
| **Control Panel Settings** | `$start performance_mode.on rna-tools;` | Updates `icon_shape.`, `ambient_idle.`, `live_res.`, `performance_mode.`, `splash_screen.`, `usb_boot_auto_back.`, `taskbar.`, `rna_ai.`, `open_at_boot.` |
| **Triggers & Macros** | `$start trigger.add.... rna-tools;` | Creates, toggles, or removes RNA automation triggers (`trigger.add.`, `trigger.remove.`, `trigger.toggle.`) |

### 4.3 Instant App Builder DSL (`$start ... app-tools;`)
When the user asks RNA AI to build a web app or standalone HTML mini-app:
```text
$start app-name.Retro Snake app-tools;
$start app-name.Retro Snake.img-gen app-tools;
$start app-html.{<!DOCTYPE html>...} app-tools;
```
(or `$start app-url.https://example.com app-tools;` for a URL wrapper).
`RnaAiToolsEngine` extracts the app metadata, generates a clean SVG data-URI icon for `.img-gen`, writes the app into Room/storage, and triggers a floating `RnaAppHoverPreview` card so the user can launch or save the app immediately.

---

## 5. How the Autonomous Screen Agent Works

`RnaAutonomousAgent.kt` turns any vision-capable (or DOM-assisted) LLM into an on-TV operator that can see the screen, inspect live web elements, press remote buttons, type text, and open URLs.

### 5.1 Perception Pipeline (What the Agent Sees Each Step)
On every step (up to `MAX_STEPS = 8`, `60s` timeout per step):
1. **Screen Capture Cascade (`captureScreenBitmap`)**:
   - **Priority 1**: `RnaHomeInterceptorService.takeScreenshotBitmap()` (Android 11+ `AccessibilityService.takeScreenshot` — works across *any* foreground TV app, not just RNA. TV).
   - **Priority 2**: Active `Activity.window.decorView` software canvas snapshot (fallback on Android 6–10 or when Accessibility screenshot is unavailable).
   - **Priority 3**: Active `WebView` bitmap snapshot via `BrowserAgentBridge`.
   - Scaled down to max `960×540` JPEG before upload.
2. **Live WebView DOM Extraction (`BrowserAgentBridge`)**:
   - When the built-in browser is open, `TvBrowserTab` injects a lightweight DOM scanner that enumerates visible clickable elements (`a`, `button`, `input`, `[role="button"]`, video cards) and assigns each a concise deterministic slug (`SiteToolElement`, e.g., `search-box`, `play-first-video`, `sign-in-btn`).
   - This gives the LLM **exact semantic click targets** (`$start search-box site-tools;`) without relying on brittle pixel coordinates!

### 5.2 Unified Agent Command DSL (`parseAgentResponse`)
The LLM outputs one or more commands per step plus a brief explanation. `parseAgentResponse` extracts:

| Command Syntax | Execution Target |
| --- | --- |
| `$start screenshot tool;` | Captures a fresh screenshot and continues reasoning |
| `$start d-pad.ok tool;` / `up` / `down` / `left` / `right` (supports `hold` & `double`) | Dispatches remote navigation via Accessibility / `BrowserAgentBridge` |
| `$start volume.up tool;` / `down` / `mute` | Adjusts TV `AudioManager` stream volume |
| `$start home tool;` / `$start back tool;` | Triggers `GLOBAL_ACTION_HOME` / `GLOBAL_ACTION_BACK` |
| `$start [name] browser-tools;` | Controls built-in browser chrome (`back`, `forward`, `reload`, `url-bar`, `scroll-down`, `scroll-up`, `fullscreen`) |
| `$start [slug] site-tools;` | Clicks or focuses the matching live DOM element in the WebView |
| `$start {text} type;` | Injects text into the focused WebView input or Accessibility editable node |
| `$start [package] app;` | Launches an installed Android TV package |
| `$start [url] browser;` | Opens URL inside RNA's built-in browser (external browser requests are automatically intercepted & redirected here) |
| `[DONE]` | Cleanly terminates the autonomous loop and dismisses the glowing border overlay |

### 5.3 Execution Loop, Speed Profiles & Human-in-the-Loop Interruption
- **Step Pacing (`AgentSpeedMode`)**:
  - `Fast` (`220ms` inter-command delay)
  - `Balanced` (`420ms` default)
  - `Careful` (`700ms` for slower low-RAM TV boxes)
- **Pause, Resume & Voice Interruption**:
  - `pauseExecution()` suspends mid-queue while preserving `pendingCommandsQueue` and `conversationHistory`.
  - `prepareForUserVoiceInterruption()` lets the user talk mid-task to redirect the agent ("actually click the second video instead"), appending the new instruction to the live conversation history before resuming.
- **Visual Feedback**:
  - Displays a system-wide glowing neon border & status pill via `RnaUniversalOverlayComposables.kt` whenever the agent is active so the user always knows automation is running and can press **Stop** at any time.

---

## 6. Clean Kotlin Reimplementation Guide

Want to build a similar keyless multi-provider router + tool-calling bot in your own Android/Kotlin app? Below is a minimal, self-contained blueprint you can drop into any Kotlin project (requires only `kotlinx-coroutines-android` and `org.json` / standard `HttpURLConnection`).

### Step 1: Define Model Specs & Per-Model Adaptive Metrics
```kotlin
data class ModelSpec(
    val id: String,
    val provider: String,       // "kilo", "ovh", "pollinations", "aihorde"
    val endpointUrl: String,
    val modelId: String,
    val baseReliability: Int,   // Cold-start prior (0..100)
    val hasVision: Boolean = false
)

data class ModelStats(
    val successes: Int = 0,
    val failures: Int = 0,
    val consecutiveFailures: Int = 0,
    val ewmaSuccess: Double = 0.85,
    val avgLatencyMs: Long = 0L,
    val lastFailureMs: Long = 0L,
    val cooldownUntilMs: Long = 0L
)

fun adaptiveScore(spec: ModelSpec, s: ModelStats, nowMs: Long): Int {
    val total = s.successes + s.failures
    if (total == 0) return spec.baseReliability

    val prior = (spec.baseReliability / 100.0).coerceIn(0.20, 0.96)
    val bayesian = (s.successes + 2.0 * prior) / (total + 2.0)
    val blended = (0.55 * bayesian + 0.45 * s.ewmaSuccess) * 100.0

    val proofBonus = minOf(7.0, s.successes * 1.75)
    val latencyAdj = when {
        s.avgLatencyMs in 1..2500 -> 3.0
        s.avgLatencyMs in 2501..5500 -> 1.5
        s.avgLatencyMs > 12_000 -> -3.0
        else -> 0.0
    }
    val rawStreakPenalty = minOf(34.0, s.consecutiveFailures * 11.0)
    val elapsedSinceFail = (nowMs - s.lastFailureMs).coerceAtLeast(0L)
    val decay = when {
        elapsedSinceFail > 3 * 3_600_000L -> 0.25
        elapsedSinceFail > 30 * 60_000L -> 0.50
        else -> 1.0
    }
    return (blended + proofBonus + latencyAdj - rawStreakPenalty * decay)
        .toInt().coerceIn(5, 99)
}
```

### Step 2: OpenAI-Compatible Keyless Caller (Kilo, OVH, Pollinations)
```kotlin
fun callOpenAiCompat(
    spec: ModelSpec,
    systemPrompt: String,
    userPrompt: String,
    temperature: Double = 0.35
): String {
    val conn = (java.net.URL(spec.endpointUrl).openConnection() as java.net.HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 5_000
        readTimeout = 14_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        setRequestProperty("Accept", "application/json")
        if (spec.provider == "kilo") {
            setRequestProperty("Authorization", "Bearer anonymous")
            setRequestProperty("HTTP-Referer", "https://yourapp.example")
            setRequestProperty("X-Title", "YourApp")
        }
    }

    val messages = org.json.JSONArray()
        .put(org.json.JSONObject().put("role", "system").put("content", systemPrompt))
        .put(org.json.JSONObject().put("role", "user").put("content", userPrompt))

    val body = org.json.JSONObject()
        .put("model", spec.modelId)
        .put("messages", messages)
        .put("temperature", temperature)
        .apply { if (spec.provider == "pollinations") put("private", true) }

    conn.outputStream.bufferedWriter().use { it.write(body.toString()) }
    if (conn.responseCode !in 200..299) {
        throw IllegalStateException("${spec.provider} HTTP ${conn.responseCode}")
    }
    val json = org.json.JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
    val raw = json.getJSONArray("choices").getJSONObject(0)
        .getJSONObject("message").optString("content", "")
    return raw.replace(Regex("(?s)<think>.*?</think>"), "").trim()
        .ifBlank { error("Empty completion") }
}
```

### Step 3: 1,600ms Hedged Fast-Start Race Across Two Distinct Providers
```kotlin
suspend fun generateHedged(
    candidates: List<ModelSpec>, // Already sorted by adaptiveScore, 1 per distinct provider
    systemPrompt: String,
    userPrompt: String
): Pair<ModelSpec, String> = kotlinx.coroutines.coroutineScope {
    val primary = candidates[0]
    val secondary = candidates.getOrNull(1)
        ?: return@coroutineScope primary to callOpenAiCompat(primary, systemPrompt, userPrompt)

    val results = kotlinx.coroutines.channels.Channel<Result<Pair<ModelSpec, String>>>(2)

    val job1 = launch(kotlinx.coroutines.Dispatchers.IO) {
        results.send(runCatching { primary to callOpenAiCompat(primary, systemPrompt, userPrompt) })
    }
    val job2 = launch(kotlinx.coroutines.Dispatchers.IO) {
        kotlinx.coroutines.delay(1_600L) // Hedge only if primary stalls > 1.6s
        results.send(runCatching { secondary to callOpenAiCompat(secondary, systemPrompt, userPrompt) })
    }

    var firstFailure: Throwable? = null
    repeat(2) {
        val outcome = results.receive()
        outcome.onSuccess { winner ->
            job1.cancel()
            job2.cancel()
            return@coroutineScope winner
        }.onFailure { err ->
            firstFailure = err
        }
    }
    throw firstFailure ?: IllegalStateException("All hedged providers failed")
}
```

### Step 4: Parse Inline `$start` Tool Commands Safely
```kotlin
data class ParsedBotReply(
    val displayText: String,
    val browserUrls: List<String>,
    val launchPackages: List<String>
)

fun parseInlineDirectives(rawOutput: String): ParsedBotReply {
    val cmdRegex = Regex("""\$start\s+([^\n;]+?)\s+(browser|app)\s*;?""", RegexOption.IGNORE_CASE)
    val urls = mutableListOf<String>()
    val pkgs = mutableListOf<String>()

    cmdRegex.findAll(rawOutput).forEach { match ->
        val arg = match.groupValues[1].trim()
        when (match.groupValues[2].lowercase()) {
            "browser" -> urls += arg
            "app" -> pkgs += arg
        }
    }
    val cleaned = rawOutput.replace(cmdRegex, "").trim()
    return ParsedBotReply(displayText = cleaned.ifBlank { "Done." }, browserUrls = urls, launchPackages = pkgs)
}
```

---

## 7. Related Source Files

- `app/src/main/java/com/frosty-sys/ui/tv/RnaFreeAiRouter.kt` — Provider catalog, adaptive scorer, hedged router, OVH Whisper STT, usage telemetry.
- `app/src/main/java/com/frosty-sys/ui/tv/RnaAiToolsEngine.kt` — `$start ... rna-tools;` & `$start ... app-tools;` system prompt & executor.
- `app/src/main/java/com/frosty-sys/ui/tv/RnaAutonomousAgent.kt` — Autonomous multi-step vision/DOM loop & `BrowserAgentBridge`.
- `app/src/main/java/com/frosty-sys/ui/tv/RnaAiTvAppScreen.kt` — Full-screen TV chat UI, conversation history, `[OPEN_BROWSER:]` / `[AGENT_GOAL:]` parser.
- `app/src/main/java/com/frosty-sys/ui/tv/TvVoiceAssistantOverlay.kt` — Global overlay voice assistant with TTS & inline `$start` execution.
- `app/src/main/java/com/frosty-sys/ui/tv/RnaAdbAiAssistant.kt` — Memory-backed ADB shell AI agent.
