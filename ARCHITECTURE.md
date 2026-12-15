# ApkKiln Studio Architecture

ApkKiln Studio is structured as a local-first MVVM Android application written in Kotlin and Jetpack Compose with zero proprietary cloud dependencies.

## Package Layout

- `com.frostysys.studio.ai`
  - `AiModels.kt`: Provider definitions, presets (Zero-Key Free, Gemini `gemini-3.5-flash-lite`, OpenAI, OpenRouter, Groq, Ollama LAN, Localhost, Custom OpenAI), and `ModelSmartnessTier` classification (`ARCHITECT`, `BUILDER`, `WORKER`).
  - `AiRouter.kt`: Unified OkHttp client (`15s` connect / `55s` read; `6.5s` catalog), 3-step `disableReasoning` parameter fallback on HTTP `400`/`422`, `<think>` stripping, and chat history compaction.
  - `FreeAiReliabilityRouter.kt`: Bayesian + EWMA provider scoring, `1,600ms` hedged race failover, and multi-pass zero-key routing (Kilo Gateway, OVHcloud AI, Pollinations.ai `private: true`, AI Horde, FreeLLM).
- `com.frostysys.studio.agent`
  - `XmlProtocolParser.kt`: Strict tag-boundary XML action parser (`<thought>`, `<plan>`, `<file_read>`, `<file_write>`, `<file_patch>`, `<file_move>`, `<file_copy>`, `<file_delete>`, `<history_read>`, `<web_open>`, `<spawn_agent>`, `<message>`), 1:1 offset masking for truncation detection, and 3-strategy overlap continuation stitching.
  - `AgentOrchestrator.kt`: Dual-loop outer micro-step / inner continuation engine, per-file-locked parallel sub-agent execution, scoped worker context + compact symbol summary, `FailedTurnContext` cross-model recovery, and background context compaction.
  - `SafeWebPageReader.kt`: SSRF-hardened webpage fetcher validating resolved DNS IP addresses on every redirect hop, capping payloads at 512 KB, and returning clamped readable lines.
- `com.frostysys.studio.vfs`
  - `VirtualFileSystem.kt`: Root-confined workspace storage with canonical path normalization, 500-line read windows, annotated file tree summaries (`[OPEN]`, `[EMPTY]`, `[LARGE >500L]`, `[MODIFIED]`), project snapshots, and verbatim archived chat commits.
  - `SurgicalPatchEngine.kt`: 2-tier exact + whitespace-flexible search/replace patcher with indentation alignment, diff stats (`+N / -M`), and deterministic revert metadata.
  - `ProjectTemplates.kt`: Pre-seeded native Kotlin + Jetpack Compose + Material 3 starter project and GitHub Actions cloud workflows (`build.yml`, `generate-keystore.yml`).
- `com.frostysys.studio.builder`
  - `GitHubActionsBuilder.kt`: Atomic Git Trees commits, LibSodium sealed-box secret upload for 1-tap persistent signing, workflow dispatch, live step polling, error log extraction, and Zip-Slip-safe artifact extraction.
  - `SodiumSealedBox.kt`: Pure-Kotlin LibSodium `crypto_box_seal` (X25519 + Blake2b-192 + HSalsa20 + XSalsa20-Poly1305).
  - `LocalApkBuilder.kt`: On-device toolchain pipeline (`aapt2`, `kotlinc`/`ecj`, `d8`, `zipalign`, `apksigner`) with persistent PKCS12 release keystore and self-signed X.509 v3 certificate generator.
  - `ApkInstallerHelper.kt`: `FileProvider` + Android installer intent helper with F-Droid flavor awareness.
- `com.frostysys.studio.security`
  - `SecurePrefsStore.kt`: Android Keystore AES-256-GCM encrypted local storage for API keys and GitHub PATs.
- `com.frostysys.studio.ui`
  - `StudioViewModel.kt`, `StudioApp.kt`, `ui/theme/StudioTheme.kt`, and `ui/tabs/{StudioTab,FilesTab,BuildTab,ModelsTab}.kt`: Material 3 Expressive 4-tab adaptive UI (`NavigationBar` / `NavigationRail`).
