# Changelog

All notable changes to **ApkKiln Studio** are documented in this file.  
Format based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-14

### Added
- **Material 3 Expressive 4-Tab Mobile Studio:** Adaptive `NavigationBar` / `NavigationRail` across **Studio**, **Files**, **Build**, and **Models**.
- **Unified Multi-Provider AI Router:** Zero-Key Free adaptive router (Kilo Gateway, OVHcloud AI, Pollinations.ai `private: true`, AI Horde, FreeLLM) with Bayesian + EWMA reliability scoring and `1,600ms` hedged race, plus BYOK presets (Gemini `gemini-3.5-flash-lite`, OpenAI, OpenRouter, Groq) and local LAN Ollama / localhost support.
- **Global No-Reasoning Mode:** 3-step HTTP `400`/`422` parameter fallback, system prompt directive, and closed/unclosed `<think>` tag stripping.
- **Dual-Loop XML Agent & Parallel Sub-Agents:** Strict XML action parser (`<thought>`, `<plan>`, `<file_read>`, `<file_write>`, `<file_patch>`, `<file_move>`, `<file_copy>`, `<file_delete>`, `<history_read>`, `<web_open>`, `<spawn_agent>`, `<message>`), automatic `ARCHITECT`/`BUILDER`/`WORKER` smartness tiering, per-file-locked parallel workers, truncation detection, overlap continuation stitching, and cross-model partial-output recovery.
- **Surgical Patch Engine & Virtual File System:** Exact + whitespace-flexible patching with `+N / -M` diff badges, 1-tap Revert Patch, annotated file tree (`[OPEN]`, `[EMPTY]`, `[LARGE >500L]`, `[MODIFIED]`), snapshots, and `/commits` verbatim history archive.
- **Dual APK Build Engines:** Cloud GitHub Actions builder with 2-tap PAT setup, atomic Git Trees commits, 1-tap LibSodium persistent signing, live step logs, and Auto-Fix Compiler Errors; plus on-device local APK toolchain builder with persistent PKCS12 signing.
- **Security Hardening:** Android Keystore AES-256-GCM credential encryption, SSRF-guarded `SafeWebPageReader`, canonical VFS path confinement, and Zip-Slip artifact verification.
