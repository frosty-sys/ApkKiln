# ApkKiln Studio

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Android API](https://img.shields.io/badge/Android-API%2026%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20M3-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![CI](https://github.com/frosty-sys/apkkiln/actions/workflows/ci-pr-check.yml/badge.svg)](.github/workflows/ci-pr-check.yml)

**Local-first, privacy-focused, GPLv3 native Android IDE & AI App Studio.**  
Design, edit, patch, and compile real signed Android APKs directly from your phone using zero-key free AI models, BYOK cloud APIs, or local LAN Ollama servers.

---

## Core Capabilities

- **100% Native Android Target:** Pre-seeded Kotlin + Jetpack Compose + Material 3 Expressive starter workspace (`app/build.gradle.kts`, `MainActivity.kt`, M3 theme, edge-to-edge setup).
- **Unified Multi-Provider AI Router:**
  - **Zero-Key Free Mode:** Adaptive reliability router with hedged failover across Kilo Gateway, OVHcloud AI, Pollinations.ai (`private: true`), AI Horde, and FreeLLM.
  - **BYOK Cloud Providers:** Google Gemini (`gemini-3.5-flash-lite` default), OpenAI, OpenRouter, Groq, or any OpenAI-compatible endpoint.
  - **Local / LAN Models:** Direct HTTP support for LAN **Ollama** (`http://192.168.x.x:11434/v1`) and on-device `127.0.0.1` servers.
  - **Global No-Reasoning Mode:** 3-step parameter fallback ladder (`400`/`422` safe), system prompt directive, and `<think>` block stripping.
- **Dual-Loop XML Agent & Surgical Patching:**
  - Automatic `ARCHITECT` / `BUILDER` / `WORKER` tier routing with per-provider manual overrides.
  - Parallel per-file-locked `<spawn_agent>` sub-agents with scoped worker context and symbol outlines.
  - Exact + indentation-aware 2-tier `SurgicalPatchEngine` with diff stats (`+N / -M`) and 1-tap **Revert Patch**.
  - Truncation detection, overlap-stitched continuation, and cross-model retry/continue on partial output.
- **Dual APK Build Engines:**
  - **Cloud GitHub Actions Build:** 2-tap GitHub PAT setup, atomic Git Trees push, 1-tap persistent release signing via LibSodium sealed-box secret upload, live step polling, and 1-tap APK install.
  - **On-Device Local Build:** Local toolchain pipeline (`aapt2`, `kotlinc`/`ecj`, `d8`, `zipalign`, `apksigner`) with persistent PKCS12 keystore (`filesDir/keystore/local_release.p12`).
  - **Auto-Fix Compiler Errors:** Pipe Gradle/Kotlin build failures straight back into the AI agent for targeted surgical fixes.
- **Virtual File System & Commits History:** Strict root-confined workspace, syntax-highlighted editor, 1-tap project snapshots, and verbatim archived chat commits (`/commits`).

---

## Quickstart

### 1. Zero-Key Free Mode (Instant)
Open **ApkKiln Studio**, stay on **Studio**, type what Android app you want to build, and send. The adaptive reliability router automatically picks the healthiest zero-key endpoint.

### 2. Local LAN Ollama
1. Start Ollama on your computer with LAN binding (`OLLAMA_HOST=0.0.0.0 ollama serve`).
2. Open the **Models** tab and select **Ollama (LAN)**.
3. Set the base URL to `http://<your-lan-ip>:11434/v1`, tap **Fetch Models**, and pick your model.

### 3. BYOK Cloud Providers (Gemini / OpenAI / OpenRouter / Groq)
1. Open the **Models** tab and choose a provider (e.g., **Gemini** with `gemini-3.5-flash-lite`).
2. Paste your API key (encrypted at rest using Android Keystore AES-256-GCM) and tap **Fetch Models**.

### 4. 2-Tap GitHub Actions Cloud APK Build
1. Open **Models** (or **Build**) and tap **Create GitHub Token** to open GitHub's pre-filled fine-grained/classic PAT page (`repo` + `workflow`).
2. Paste your token, switch to **Build**, optionally tap **Setup Persistent Signing**, and tap **Build APK**.

---

## Architecture Overview

```text
┌─────────────────────────────────────────────────────────────┐
│             Jetpack Compose Material 3 Expressive           │
│     [Studio]       [Files & Commits]    [Build]    [Models] │
└───────────────────────────────┬─────────────────────────────┘
                                │ StudioViewModel (StateFlow)
        ┌───────────────────────┼───────────────────────┐
        ▼                       ▼                       ▼
┌───────────────┐     ┌───────────────────┐     ┌───────────────┐
│  Agent Engine │     │  VirtualFileSystem│     │  APK Builders │
│ XmlProtocol   │◄───►│ SurgicalPatcher   │◄───►│ GitHubActions │
│ Sub-Agents    │     │ Snapshots/Commits │     │ LocalApkBuild │
│ SafeWebReader │     └───────────────────┘     │ ApkInstaller  │
└───────┬───────┘                               └───────────────┘
        │
        ▼
┌─────────────────────────────────────────────────────────────┐
│        AiRouter + FreeAiReliabilityRouter (OkHttp)          │
│  [Zero-Key Hedged Race] [BYOK Cloud] [Local LAN Ollama]     │
└─────────────────────────────────────────────────────────────┘
```

Read [ARCHITECTURE.md](ARCHITECTURE.md) for deep technical details and [CONTRIBUTING.md](CONTRIBUTING.md) to get involved.

---

## Building from Source

```bash
# Run unit tests
./gradlew testGithubDebugUnitTest

# Assemble debug APK (GitHub flavor)
./gradlew assembleGithubDebug

# Assemble F-Droid flavor APK
./gradlew assembleFdroidDebug

# Build Kotlin Multiplatform (WasmJS) web bundle
./gradlew :composeApp:wasmJsBrowserDistribution
```

## Live Web App (GitHub Pages KMP)

You can host the full Kotlin Multiplatform (`composeApp`) Compose for Web version of ApkKiln Studio directly on **GitHub Pages** with no server required:

1. Push to `main`.
2. In your GitHub repo, open **Settings → Pages → Build and deployment → Source** and choose **GitHub Actions**.
3. Wait for the **Deploy KMP Website to GitHub Pages** workflow (`.github/workflows/deploy-kmp-pages.yml`) to finish and open `https://<your-username>.github.io/<your-repo>/`.

See [docs/GITHUB_PAGES_KMP.md](docs/GITHUB_PAGES_KMP.md) for full details, custom domain setup, and Ollama CORS instructions.

## License & Privacy

ApkKiln Studio is free and open-source software licensed under the **GNU General Public License v3.0** ([LICENSE](LICENSE)). No telemetry, no analytics, and no proprietary SDKs are included. See [SECURITY.md](SECURITY.md) and [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).
