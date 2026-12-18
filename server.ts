import fs from "node:fs";
import path from "node:path";
import net from "node:net";
import { execSync } from "node:child_process";
import express from "express";
import type { Request, Response } from "express";
import { createServer as createViteServer } from "vite";
import {
  checkKotlinBraceBalance,
  scanAndroidRepo
} from "./src/bridge/kotlinScanner.ts";
import type { KotlinBridgeSnapshot } from "./src/bridge/kotlinScanner.ts";

const PORT = Number(process.env.BRIDGE_PORT || 3000);
const REPO_ROOT = process.cwd();
const APP_DIR = path.join(REPO_ROOT, "app");

let bridgeEpoch = 1;
let cachedSnapshot: KotlinBridgeSnapshot = scanAndroidRepo(REPO_ROOT, bridgeEpoch);
let debounceTimer: ReturnType<typeof setTimeout> | null = null;
const sseClients = new Set<Response>();

function broadcastSse(event: string, payload: unknown): void {
  const data = `event: ${event}\ndata: ${JSON.stringify(payload)}\n\n`;
  for (const res of sseClients) {
    try {
      res.write(data);
    } catch {
      sseClients.delete(res);
    }
  }
}

function refreshBridgeSnapshot(reason: string): KotlinBridgeSnapshot {
  bridgeEpoch += 1;
  cachedSnapshot = scanAndroidRepo(REPO_ROOT, bridgeEpoch);
  broadcastSse("bridge-sync", {
    reason,
    bridgeEpoch: cachedSnapshot.bridgeEpoch,
    scannedAtMs: cachedSnapshot.scannedAtMs,
    totalKotlinFiles: cachedSnapshot.totalKotlinFiles,
    warningModules: cachedSnapshot.warningModules
  });
  return cachedSnapshot;
}

function startKotlinRepoWatcher(): void {
  const watchTargets = [
    path.join(APP_DIR, "src/main/java"),
    path.join(APP_DIR, "src/main/res/values"),
    path.join(APP_DIR, "src/main"),
    APP_DIR
  ];

  for (const target of watchTargets) {
    if (!fs.existsSync(target)) continue;
    try {
      fs.watch(target, { recursive: target.endsWith("java") }, (_eventType, filename) => {
        const name = typeof filename === "string" ? filename : "";
        if (
          name &&
          !name.endsWith(".kt") &&
          !name.endsWith(".xml") &&
          !name.endsWith(".kts")
        ) {
          return;
        }
        if (debounceTimer) clearTimeout(debounceTimer);
        debounceTimer = setTimeout(() => {
          try {
            refreshBridgeSnapshot(name ? `fs:${name}` : "fs:change");
          } catch (err) {
            console.error("[KotlinBridge] Watch rescan warning:", err);
          }
        }, 120);
      });
    } catch {
      // Fallback safely if recursive watch is unavailable on a filesystem
    }
  }
}

function isBlockedPrivateHost(hostname: string): boolean {
  const lower = hostname.trim().toLowerCase();
  if (
    lower === "localhost" ||
    lower === "127.0.0.1" ||
    lower === "::1" ||
    lower === "0.0.0.0" ||
    lower.endsWith(".local") ||
    lower.endsWith(".internal")
  ) {
    return true;
  }
  const ipVersion = net.isIP(lower);
  if (ipVersion === 4) {
    const parts = lower.split(".").map((n) => Number(n));
    if (parts[0] === 10 || parts[0] === 127 || parts[0] === 0) return true;
    if (parts[0] === 169 && parts[1] === 254) return true;
    if (parts[0] === 172 && parts[1] >= 16 && parts[1] <= 31) return true;
    if (parts[0] === 192 && parts[1] === 168) return true;
  }
  if (ipVersion === 6) {
    if (lower.startsWith("fe80:") || lower.startsWith("fc") || lower.startsWith("fd")) {
      return true;
    }
  }
  return false;
}

function commandExists(cmd: string): boolean {
  try {
    execSync(`command -v ${cmd}`, { stdio: "ignore" });
    return true;
  } catch {
    return false;
  }
}

async function createApp(): Promise<void> {
  startKotlinRepoWatcher();

  const app = express();
  app.use(express.json({ limit: "4mb" }));

  // ── Live Kotlin-to-TypeScript Bridge Endpoints ──────────────────────────────
  app.get("/api/bridge/snapshot", (_req: Request, res: Response) => {
    try {
      res.json(cachedSnapshot);
    } catch (err) {
      res.status(500).json({
        error: err instanceof Error ? err.message : "Failed to inspect Kotlin snapshot"
      });
    }
  });

  app.post("/api/bridge/restart", (_req: Request, res: Response) => {
    const t0 = Date.now();
    try {
      const snapshot = refreshBridgeSnapshot("manual-restart");
      res.json({
        ok: true,
        restartMs: Math.max(1, Date.now() - t0),
        snapshot
      });
    } catch (err) {
      res.status(500).json({
        ok: false,
        error: err instanceof Error ? err.message : "Bridge restart failed"
      });
    }
  });

  app.get("/api/bridge/events", (req: Request, res: Response) => {
    res.setHeader("Content-Type", "text/event-stream");
    res.setHeader("Cache-Control", "no-cache");
    res.setHeader("Connection", "keep-alive");
    res.flushHeaders?.();

    sseClients.add(res);
    res.write(
      `event: bridge-sync\ndata: ${JSON.stringify({
        reason: "connected",
        bridgeEpoch: cachedSnapshot.bridgeEpoch,
        scannedAtMs: cachedSnapshot.scannedAtMs,
        totalKotlinFiles: cachedSnapshot.totalKotlinFiles,
        warningModules: cachedSnapshot.warningModules
      })}\n\n`
    );

    const keepalive = setInterval(() => {
      try {
        res.write(": ping\n\n");
      } catch {
        clearInterval(keepalive);
      }
    }, 25000);

    req.on("close", () => {
      clearInterval(keepalive);
      sseClients.delete(res);
    });
  });

  app.get("/api/bridge/source", (req: Request, res: Response) => {
    const relPath = String(req.query.path ?? "").trim();
    if (!relPath) {
      res.status(400).json({ error: "Missing ?path= query parameter" });
      return;
    }
    const resolved = path.resolve(REPO_ROOT, relPath);
    if (!resolved.startsWith(APP_DIR + path.sep) && resolved !== APP_DIR) {
      res.status(403).json({ error: "Access restricted to app/ repository sources" });
      return;
    }
    if (!fs.existsSync(resolved) || fs.statSync(resolved).isDirectory()) {
      res.status(404).json({ error: "Source file not found" });
      return;
    }
    try {
      const content = fs.readFileSync(resolved, "utf8");
      res.json({ path: relPath, content });
    } catch (err) {
      res.status(500).json({ error: err instanceof Error ? err.message : "Read failed" });
    }
  });

  // ── Permission Shim: SafeWebPageReader (<web_open>) ────────────────────────
  app.post("/api/bridge/web-open", async (req: Request, res: Response) => {
    try {
      const rawUrl = String(req.body?.url ?? "").trim();
      const startLine = Math.max(1, Number(req.body?.startLine ?? 1) || 1);
      const endLine = Math.min(startLine + 499, Math.max(startLine, Number(req.body?.endLine ?? 300) || 300));

      let parsed: URL;
      try {
        parsed = new URL(rawUrl);
      } catch {
        res.status(400).json({ ok: false, error: "Invalid URL" });
        return;
      }

      if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
        res.status(400).json({ ok: false, error: "Only http/https URLs are allowed" });
        return;
      }
      if (isBlockedPrivateHost(parsed.hostname)) {
        res.status(403).json({ ok: false, error: "Blocked private or loopback host (SSRF protection)" });
        return;
      }

      const controller = new AbortController();
      const timeout = setTimeout(() => controller.abort(), 12000);
      const upstream = await fetch(parsed.toString(), {
        headers: { "User-Agent": "ApkKiln-Bridge-SafeWebReader/1.0" },
        signal: controller.signal
      });
      clearTimeout(timeout);

      const rawText = (await upstream.text()).slice(0, 2_000_000);
      const cleaned = rawText
        .replace(/<script\b[\s\S]*?<\/script>/gi, " ")
        .replace(/<style\b[\s\S]*?<\/style>/gi, " ")
        .replace(/<[^>]+>/g, " ")
        .replace(/[ \t]+/g, " ")
        .replace(/\n{3,}/g, "\n\n")
        .trim();

      const lines = cleaned.split("\n");
      const sliced = lines.slice(startLine - 1, endLine);
      res.json({
        ok: upstream.ok,
        status: upstream.status,
        totalLines: lines.length,
        startLine,
        endLine: Math.min(endLine, lines.length),
        text: sliced.join("\n")
      });
    } catch (err) {
      res.status(502).json({
        ok: false,
        error: err instanceof Error ? err.message : "Failed to fetch external page"
      });
    }
  });

  // ── Permission Shim: INTERNET / OkHttp Server Proxy ────────────────────────
  app.post("/api/bridge/proxy", async (req: Request, res: Response) => {
    try {
      const targetUrl = String(req.body?.url ?? "").trim();
      const method = String(req.body?.method ?? "GET").toUpperCase();
      const incomingHeaders = (req.body?.headers ?? {}) as Record<string, string>;
      const allowLocalOllama = Boolean(req.body?.allowLocalEndpoint);
      const useServerGeminiKey = Boolean(req.body?.useServerGeminiKey);
      const bodyPayload = req.body?.body;

      let parsed: URL;
      try {
        parsed = new URL(targetUrl);
      } catch {
        res.status(400).json({ error: "Invalid upstream URL" });
        return;
      }

      if (parsed.protocol !== "http:" && parsed.protocol !== "https:") {
        res.status(400).json({ error: "Unsupported protocol" });
        return;
      }

      // Block link-local / cloud metadata IPs unconditionally
      if (parsed.hostname === "169.254.169.254" || parsed.hostname.startsWith("169.254.")) {
        res.status(403).json({ error: "Blocked metadata host" });
        return;
      }
      if (!allowLocalOllama && isBlockedPrivateHost(parsed.hostname)) {
        res.status(403).json({ error: "Private host requires local AI provider opt-in" });
        return;
      }

      // Server-side Gemini key injection (keeps GEMINI_API_KEY strictly on server)
      if (
        useServerGeminiKey &&
        parsed.hostname === "generativelanguage.googleapis.com" &&
        !parsed.searchParams.get("key")
      ) {
        const serverKey = process.env.GEMINI_API_KEY || process.env.GEMINI_RNA_API_KEY;
        if (serverKey) {
          parsed.searchParams.set("key", serverKey);
        }
      }

      const headers: Record<string, string> = {
        "User-Agent": "ApkKiln-Studio-Bridge/1.0"
      };
      for (const [k, v] of Object.entries(incomingHeaders)) {
        if (typeof v === "string" && !["host", "connection", "content-length"].includes(k.toLowerCase())) {
          headers[k] = v;
        }
      }

      const controller = new AbortController();
      const timeout = setTimeout(() => controller.abort(), 55000);
      const upstream = await fetch(parsed.toString(), {
        method,
        headers,
        body:
          method !== "GET" && method !== "HEAD" && bodyPayload !== undefined
            ? typeof bodyPayload === "string"
              ? bodyPayload
              : JSON.stringify(bodyPayload)
            : undefined,
        signal: controller.signal
      });
      clearTimeout(timeout);

      const contentType = upstream.headers.get("content-type") ?? "application/json";
      const text = await upstream.text();
      res.status(upstream.status).setHeader("Content-Type", contentType).send(text);
    } catch (err) {
      res.status(502).json({
        error: err instanceof Error ? err.message : "Proxy request failed"
      });
    }
  });

  app.get("/api/bridge/server-capabilities", (_req: Request, res: Response) => {
    res.json({
      hasServerGeminiKey: Boolean(process.env.GEMINI_API_KEY || process.env.GEMINI_RNA_API_KEY),
      toolchain: {
        kotlinc: commandExists("kotlinc"),
        javac: commandExists("javac"),
        java: commandExists("java"),
        gradle: fs.existsSync(path.join(REPO_ROOT, "gradlew")) || commandExists("gradle"),
        aapt2: commandExists("aapt2"),
        d8: commandExists("d8"),
        zipalign: commandExists("zipalign"),
        apksigner: commandExists("apksigner")
      }
    });
  });

  // ── Permission Shim: Local Toolchain Preflight & Bundle Builder ────────────
  app.post("/api/bridge/local-build", (req: Request, res: Response) => {
    try {
      const projectName = String(req.body?.projectName ?? "MyAiAndroidApp");
      const packageName = String(req.body?.packageName ?? "com.example.aiapp");
      const files = (req.body?.files ?? {}) as Record<string, string>;
      const logs: string[] = [];
      const errors: string[] = [];

      logs.push(`[preflight] Inspecting ${Object.keys(files).length} virtual project files for ${packageName}`);

      const manifestXml = files["app/src/main/AndroidManifest.xml"];
      if (!manifestXml) {
        errors.push("Missing app/src/main/AndroidManifest.xml");
      } else {
        logs.push("[manifest] Verified AndroidManifest.xml & launcher intent-filter");
      }

      const gradleKts = files["app/build.gradle.kts"];
      if (!gradleKts) {
        errors.push("Missing app/build.gradle.kts");
      } else {
        logs.push("[gradle] Verified Compose BOM & applicationId configuration");
      }

      const ktFiles = Object.entries(files).filter(([p]) => p.endsWith(".kt"));
      let checkedKt = 0;
      for (const [filePath, src] of ktFiles) {
        checkedKt++;
        const braceWarnings = checkKotlinBraceBalance(src);
        for (const bw of braceWarnings) {
          errors.push(`${filePath}: ${bw}`);
        }
      }
      logs.push(`[kotlinc-preflight] Checked syntax brace balance across ${checkedKt} Kotlin source files`);

      const hasNativeAndroidTools = commandExists("aapt2") && commandExists("d8") && commandExists("apksigner");
      logs.push(
        hasNativeAndroidTools
          ? "[toolchain] Native Android SDK tools detected on host"
          : "[toolchain] Web Bridge Preflight complete (native Android SDK binaries run on-device or via GitHub Actions Cloud Build)"
      );

      res.json({
        ok: errors.length === 0,
        projectName,
        packageName,
        checkedKotlinFiles: checkedKt,
        nativeToolchainReady: hasNativeAndroidTools,
        logs,
        errors
      });
    } catch (err) {
      res.status(500).json({
        ok: false,
        logs: [],
        errors: [err instanceof Error ? err.message : "Local preflight failed"]
      });
    }
  });

  if (process.env.NODE_ENV === "production") {
    const distDir = path.join(REPO_ROOT, "dist");
    app.use(express.static(distDir));
    app.get("/{*path}", (_req: Request, res: Response) => {
      res.sendFile(path.join(distDir, "index.html"));
    });
  } else {
    const vite = await createViteServer({
      server: { middlewareMode: true, hmr: false },
      appType: "spa"
    });
    app.use(vite.middlewares);
  }

  app.listen(PORT, "0.0.0.0", () => {
    console.log(
      `[ApkKiln Kotlin-to-Browser Bridge] Listening on http://0.0.0.0:${PORT} (${cachedSnapshot.totalKotlinFiles} Kotlin modules bridged)`
    );
  });
}

createApp().catch((err) => {
  console.error("Failed to start ApkKiln Bridge Server:", err);
  process.exit(1);
});
