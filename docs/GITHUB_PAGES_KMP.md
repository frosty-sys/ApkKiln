# Hosting the Kotlin Multiplatform (WasmJS) Website on GitHub Pages

ApkKiln Studio's **Kotlin Multiplatform (`composeApp`) Compose for Web (WasmJS)** app is pre-configured for zero-config deployment on **GitHub Pages**. You only need to push to GitHub and enable **GitHub Actions** as the Pages source once.

---

## 1. One-Time GitHub Setup (2 Minutes)

1. **Push this repository to GitHub** on the `main` branch.
2. Open your repository on GitHub and go to:
   **`Settings` → `Pages` → `Build and deployment` → `Source`**
3. Change **Source** from *Deploy from a branch* to **`GitHub Actions`**.
4. Open the **`Actions`** tab in your repository.
   - If the **`Deploy KMP Website to GitHub Pages`** workflow didn't start automatically (for example, if you enabled Pages after your push), click it and choose **`Run workflow` → `main` → `Run workflow`**.
5. Wait ~3–4 minutes for the build and deploy jobs to turn green.
6. Your live site URL will appear directly inside the workflow summary and under **Settings → Pages**:
   ```text
   https://<your-github-username>.github.io/<your-repo-name>/
   ```

Every future push to `main` automatically rebuilds and updates the live website.

---

## 2. What Is Already Handled for You

You do **not** need to configure Webpack `publicPath`, Jekyll workarounds, or Node servers:

- **Automated CI/CD:** `.github/workflows/deploy-kmp-pages.yml` builds `:composeApp:wasmJsBrowserDistribution`, stages `composeApp/build/dist/wasmJs/productionExecutable/`, adds `.nojekyll` (so Compose Resources and generated files aren't ignored), copies `index.html` to `404.html`, and deploys via official GitHub Pages actions.
- **Project Subpath Safety:** `composeApp/src/wasmJsMain/resources/index.html` loads `./composeApp.js` with a relative path so it works identically at `https://<user>.github.io/<repo>/` and at a custom root domain.
- **Pinned Wasm Lockfile:** `kotlin-js-store/wasm/yarn.lock` is aligned with Kotlin `2.2.20` and Compose Multiplatform `1.10.0` so CI `--no-daemon` builds pass cleanly.
- **Browser Persistence & Downloads:** File edits, projects, provider settings, and tokens are stored locally in `window.localStorage`, and built APK `.zip` bundles download directly via browser `Blob` URLs.

---

## 3. Using AI & Cloud APK Builds on the Live Website

- **Zero-Key Free AI:** Works immediately out of the box in the **Studio** tab. (If an upstream zero-key endpoint restricts browser CORS, switch to another free provider or use a BYOK key in **Models**.)
- **BYOK Cloud AI (Recommended: Google Gemini):** Open the **Models** tab → **Google Gemini** (defaults to `gemini-3.5-flash-lite`), paste your API key, and tap **Fetch Models**.
- **Local Ollama from GitHub Pages:** Because browsers enforce CORS when an `https://` website calls `http://127.0.0.1:11434` or your LAN IP, launch Ollama with your GitHub Pages origin allowed:
  ```bash
  OLLAMA_ORIGINS="https://<your-github-username>.github.io" ollama serve
  ```
- **Building Android APKs from the Website:** Open **Models** → **GitHub Cloud APK Connection**, click **Create GitHub Token** (`repo` + `workflow` scopes), paste the PAT, and tap **Save & Verify**. Then click **Build APK** in the top bar or **Build** tab to compile on GitHub Actions and download the signed APK artifact zip.

---

## 4. Optional: Custom Domain

1. Go to **`Settings` → `Pages` → `Custom domain`**, enter your domain (e.g., `studio.example.com`), and save.
2. Add the matching `CNAME` DNS record at your DNS provider pointing to `<your-github-username>.github.io`.
3. Enable **Enforce HTTPS** once DNS propagates.

---

## 5. Local Testing & Troubleshooting

- **Run the KMP website locally:**
  ```bash
  ./gradlew :composeApp:wasmJsBrowserDevelopmentRun
  ```
- **Build the exact production GitHub Pages bundle locally:**
  ```bash
  ./gradlew :composeApp:wasmJsBrowserDistribution
  # Output is in composeApp/build/dist/wasmJs/productionExecutable/
  ```
- **Browser Compatibility:** Kotlin/Wasm Compose requires WebAssembly GC (enabled by default in current Chrome, Edge, Firefox, and Safari).
- **Workflow Permission Error:** Ensure **Settings → Actions → General → Workflow permissions** allows GitHub Actions (`pages: write` and `id-token: write` are already declared in `deploy-kmp-pages.yml`).
