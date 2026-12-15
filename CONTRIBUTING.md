# Contributing to ApkKiln Studio

Thank you for helping build a local-first, privacy-respecting Android IDE & AI App Studio!

## Local Development Setup

1. Clone the repository and open it in Android Studio (or build from the command line with JDK 17 and Android SDK 36).
2. Do **not** commit `local.properties`, keystores (`.jks` / `.p12`), or `.env` files containing real tokens.
3. Run verification tasks locally before opening a pull request:

```bash
./gradlew testGithubDebugUnitTest
./gradlew lintGithubDebug
./gradlew assembleGithubDebug
```

## Engineering Guidelines

### Material 3 Expressive UI
- Use Jetpack Compose and Material 3 components exclusively.
- Respect edge-to-edge window insets (`enableEdgeToEdge()`, `Scaffold` insets) and adaptive layouts (`NavigationBar` on phones, `NavigationRail` on tablets).
- Keep UI copy concise and direct—avoid unnecessary helper subtext or filler paragraphs.
- Every interactive control must have a `48.dp` minimum touch target, meaningful `contentDescription`, and a `snake_case` `Modifier.testTag(...)`.

### XML Protocol & Agent Invariants
- Never execute shell commands from raw LLM strings—all workspace operations must go through typed XML actions in `XmlProtocolParser` and `VirtualFileSystem`.
- Preserve the 500-line `VirtualFileSystem` read cap and strict canonical path confinement.
- Keep `SurgicalPatchEngine` deterministic and reversible; add or update unit tests whenever touching patch matching or indentation alignment.
- Preserve the `SafeWebPageReader` SSRF guard (private/loopback/link-local IP blocking on every redirect hop).

### Privacy, Security & Licensing
- **Zero hardcoded keys:** Never commit API keys, GitHub tokens, or signing passwords (`AIza...`, `sk-...`, `ghp_...`).
- **No proprietary blobs:** Keep both `github` and `fdroid` flavors free of Google Play Services and analytics SDKs.
- **GPLv3 compliance:** All contributions are licensed under GPLv3. Any new third-party dependency must be GPLv3-compatible and documented in `THIRD_PARTY_LICENSES.md`.

## Commit Messages & Pull Requests

- Use [Conventional Commits](https://www.conventionalcommits.org/) (e.g., `feat(ai): add Ollama model auto-discovery`, `fix(vfs): clamp line ranges`, `docs: update contributing guide`).
- Fill out `.github/PULL_REQUEST_TEMPLATE.md` completely and link related issues.
