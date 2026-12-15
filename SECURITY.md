# Security Policy

## Reporting a Vulnerability

Please do **not** open public GitHub issues for security vulnerabilities. Instead, report vulnerabilities privately through GitHub's **Security Advisories** ("Report a vulnerability") tab on this repository. Include:

- Affected component (e.g., `VirtualFileSystem`, `SafeWebPageReader`, `GitHubActionsBuilder`, `SecurePrefsStore`).
- Steps to reproduce or a minimal proof of concept.
- Potential impact and any suggested remediation.

We aim to acknowledge reports within 72 hours and publish fixes as rapidly as possible.

## Security Architecture & Guarantees

ApkKiln Studio is designed with defense-in-depth for local-first AI development:

1. **Encrypted Credential Storage (`SecurePrefsStore`):** All BYOK API keys and GitHub Personal Access Tokens are encrypted locally using Android Keystore **AES-256-GCM** (`AndroidKeyStore`) and never transmitted anywhere except the user-selected provider or GitHub API endpoint.
2. **Workspace Path Confinement (`VirtualFileSystem`):** Every AI file action (`file_read`, `file_write`, `file_patch`, `file_move`, `file_copy`, `file_delete`) passes through `normalizePath()` and canonical root-boundary checks with trailing-separator validation, preventing path traversal (`../`) or writes outside the active project sandbox.
3. **SSRF Protection (`SafeWebPageReader`):** The `<web_open>` tool restricts requests to `http`/`https`, manually inspects every redirect hop, resolves DNS via `InetAddress.getAllByName`, and blocks loopback, RFC1918 private networks, RFC6598 CGNAT (`100.64.0.0/10`), link-local/cloud metadata (`169.254.0.0/16`), multicast, and IPv6 ULA/link-local addresses. Response sizes are capped at 512 KB.
4. **Zip-Slip Protection (`GitHubActionsBuilder`):** Downloaded GitHub Actions APK artifacts are extracted only after validating canonical destination paths stay strictly inside the target extraction directory.
5. **Client-Side Secret Encryption (`SodiumSealedBox`):** When configuring persistent GitHub Actions signing, `USER_PAT` is encrypted on-device with the repository's LibSodium public key (`crypto_box_seal`) before upload and removed once the keystore workflow finishes.
6. **Cleartext LAN Policy (`network_security_config.xml`):** Cleartext HTTP is enabled specifically to allow users to connect to local LAN Ollama (`http://192.168.x.x:11434/v1`) and on-device `127.0.0.1` inference servers. Cloud providers always use HTTPS.
7. **Zero Telemetry:** ApkKiln Studio collects no analytics, crash reports, or usage telemetry.
