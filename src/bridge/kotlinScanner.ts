import fs from "node:fs";
import path from "node:path";
import { buildPermissionBridgeMatrix } from "./permissionShims.ts";
import type { PermissionShimSpec } from "./permissionShims.ts";

export interface KotlinEnumEntry {
  name: string;
  label: string;
  rawArgs: string;
}

export interface KotlinEnumSymbol {
  name: string;
  entries: KotlinEnumEntry[];
}

export interface KotlinComposableSymbol {
  name: string;
  paramsSummary: string;
  lineNumber: number;
  widgetsUsed: string[];
}

export interface KotlinMethodSymbol {
  name: string;
  paramsSummary: string;
  returnType: string;
  lineNumber: number;
}

export interface KotlinModuleReport {
  relativePath: string;
  fileName: string;
  packageName: string;
  moduleRole:
    | "entry"
    | "ui"
    | "agent"
    | "ai"
    | "builder"
    | "vfs"
    | "security"
    | "theme"
    | "other";
  lineCount: number;
  byteSize: number;
  lastModifiedMs: number;
  status: "ok" | "warning";
  warnings: string[];
  classesAndObjects: string[];
  enums: KotlinEnumSymbol[];
  composables: KotlinComposableSymbol[];
  methods: KotlinMethodSymbol[];
  detectedPermissions: string[];
}

export interface BridgedProviderSpec {
  id: string;
  enumName: string;
  displayName: string;
  isFreeZeroKey: boolean;
  defaultBaseUrl: string;
  defaultModel: string;
}

export interface BridgedTabSpec {
  enumName: string;
  label: string;
}

export interface ManifestSummary {
  applicationClass: string;
  launchActivity: string;
  usesCleartextTraffic: boolean;
  permissions: string[];
  fileProviderAuthority: string;
}

export interface GradleSummary {
  namespace: string;
  applicationId: string;
  minSdk: number;
  targetSdk: number;
  versionCode: number;
  versionName: string;
  appName: string;
}

export interface ThemePaletteTokens {
  primary: string;
  onPrimary: string;
  primaryContainer: string;
  secondary: string;
  background: string;
  surface: string;
  surfaceContainer: string;
  outlineVariant: string;
  onSurface: string;
  onSurfaceVariant: string;
}

export interface KotlinBridgeSnapshot {
  bridgeEpoch: number;
  scannedAtMs: number;
  scanDurationMs: number;
  repoRoot: string;
  totalKotlinFiles: number;
  healthyModules: number;
  warningModules: number;
  manifest: ManifestSummary;
  gradle: GradleSummary;
  tabs: BridgedTabSpec[];
  providers: BridgedProviderSpec[];
  starterSuggestions: string[];
  themePalette: ThemePaletteTokens;
  permissionsMatrix: PermissionShimSpec[];
  modules: KotlinModuleReport[];
  globalWarnings: string[];
}

const DEFAULT_TABS: BridgedTabSpec[] = [
  { enumName: "STUDIO", label: "Studio" },
  { enumName: "FILES", label: "Files" },
  { enumName: "BUILD", label: "Build" },
  { enumName: "MODELS", label: "Models" }
];

const DEFAULT_PALETTE: ThemePaletteTokens = {
  primary: "#B3C5FF",
  onPrimary: "#0E2672",
  primaryContainer: "#283F8C",
  secondary: "#6FE0C2",
  background: "#0E111A",
  surface: "#121622",
  surfaceContainer: "#1B2132",
  outlineVariant: "#2B3248",
  onSurface: "#E3E6F2",
  onSurfaceVariant: "#A9B2CC"
};

const COMPOSE_WIDGET_REGEX =
  /\b(Scaffold|NavigationBar|NavigationRail|ElevatedCard|FloatingActionButton|TopAppBar|LargeTopAppBar|SingleChoiceSegmentedButtonRow|SegmentedButton|ModalBottomSheet|AlertDialog|FilterChip|AssistChip|OutlinedTextField|FilledTonalButton|OutlinedButton|LazyColumn|LazyRow)\b/g;

function inferModuleRole(relativePath: string): KotlinModuleReport["moduleRole"] {
  const norm = relativePath.replace(/\\/g, "/");
  if (norm.includes("/ui/theme/")) return "theme";
  if (norm.includes("/ui/")) return "ui";
  if (norm.includes("/agent/")) return "agent";
  if (norm.includes("/ai/")) return "ai";
  if (norm.includes("/builder/")) return "builder";
  if (norm.includes("/vfs/")) return "vfs";
  if (norm.includes("/security/")) return "security";
  if (norm.endsWith("MainActivity.kt") || norm.endsWith("StudioApplication.kt")) return "entry";
  return "other";
}

/**
 * Fault-tolerant brace checker that skips simple string literals and line comments
 * so malformed edits in a single .kt file yield isolated module warnings without
 * breaking the rest of the Kotlin-to-TypeScript bridge.
 */
export function checkKotlinBraceBalance(source: string): string[] {
  const warnings: string[] = [];
  let depth = 0;
  let inLineComment = false;
  let inBlockComment = false;
  let inString = false;
  let inChar = false;
  let line = 1;

  for (let i = 0; i < source.length; i++) {
    const ch = source[i];
    const next = source[i + 1];

    if (ch === "\n") {
      line++;
      inLineComment = false;
      inChar = false;
      continue;
    }

    if (inLineComment) continue;

    if (inBlockComment) {
      if (ch === "*" && next === "/") {
        inBlockComment = false;
        i++;
      }
      continue;
    }

    if (inChar) {
      if (ch === "\\") {
        i++;
        continue;
      }
      if (ch === "'") {
        inChar = false;
      }
      continue;
    }

    if (inString) {
      if (ch === "\\") {
        i++;
        continue;
      }
      if (ch === '"') {
        inString = false;
      }
      continue;
    }

    if (ch === "/" && next === "/") {
      inLineComment = true;
      i++;
      continue;
    }
    if (ch === "/" && next === "*") {
      inBlockComment = true;
      i++;
      continue;
    }
    if (ch === "'") {
      inChar = true;
      continue;
    }
    if (ch === '"') {
      if (source.slice(i, i + 3) === '"""') {
        let endTriple = source.indexOf('"""', i + 3);
        if (endTriple >= 0) {
          endTriple += 2;
          while (source[endTriple + 1] === '"') {
            endTriple += 1;
          }
          i = endTriple;
          continue;
        }
      }
      inString = true;
      continue;
    }

    if (ch === "{") depth++;
    else if (ch === "}") {
      depth--;
      if (depth < 0) {
        warnings.push(`Unexpected closing '}' near line ${line}`);
        depth = 0;
      }
    }
  }

  if (depth > 0) {
    warnings.push(`Unclosed '{' brace depth (${depth} remaining)`);
  }
  return warnings;
}

export function detectPermissionsInKotlinSource(source: string): string[] {
  const perms = new Set<string>();
  if (/\b(OkHttpClient|HttpURLConnection|URL\(|Request\.Builder)\b/.test(source)) {
    perms.add("android.permission.INTERNET");
  }
  if (/\b(ConnectivityManager|NetworkCapabilities|activeNetwork)\b/.test(source)) {
    perms.add("android.permission.ACCESS_NETWORK_STATE");
  }
  if (/\b(PackageInstaller|ACTION_INSTALL_PACKAGE|REQUEST_INSTALL_PACKAGES|FileProvider)\b/.test(source)) {
    perms.add("android.permission.REQUEST_INSTALL_PACKAGES");
  }
  if (/\b(EncryptedSharedPreferences|MasterKey|getSharedPreferences)\b/.test(source)) {
    perms.add("studio.capability.SECURE_PREFS_STORAGE");
  }
  if (/\b(ProcessBuilder|Runtime\.getRuntime|kotlinc|apksigner|zipalign|aapt2)\b/.test(source)) {
    perms.add("studio.capability.LOCAL_PROCESS_TOOLCHAIN");
  }
  if (/\bACTION_VIEW\b/.test(source)) {
    perms.add("studio.capability.BROWSER_INTENT_VIEW");
  }
  return Array.from(perms);
}

function findMatchingParen(src: string, openIdx: number): number {
  let depth = 0;
  let inStr = false;
  for (let i = openIdx; i < src.length; i++) {
    const ch = src[i];
    if (inStr) {
      if (ch === "\\") {
        i++;
        continue;
      }
      if (ch === '"') inStr = false;
      continue;
    }
    if (ch === '"') {
      inStr = true;
    } else if (ch === "(") {
      depth++;
    } else if (ch === ")") {
      depth--;
      if (depth === 0) return i;
    }
  }
  return -1;
}

export function parseKotlinEnums(source: string): KotlinEnumSymbol[] {
  const results: KotlinEnumSymbol[] = [];
  const enumHeaderRegex = /\benum\s+class\s+([A-Za-z_][A-Za-z0-9_]*)\b[^{]*\{/g;
  let match: RegExpExecArray | null;

  while ((match = enumHeaderRegex.exec(source)) !== null) {
    const enumName = match[1];
    let idx = match.index + match[0].length;
    let depth = 1;
    let bodyEnd = source.length;
    for (; idx < source.length; idx++) {
      if (source[idx] === "{") depth++;
      else if (source[idx] === "}") {
        depth--;
        if (depth === 0) {
          bodyEnd = idx;
          break;
        }
      }
    }

    const body = source.slice(match.index + match[0].length, bodyEnd);
    const enumBlock = body.split(";")[0];
    const entries: KotlinEnumEntry[] = [];

    let cursor = 0;
    while (cursor < enumBlock.length) {
      // Skip whitespace, commas, and line comments
      while (cursor < enumBlock.length && /[\s,]/.test(enumBlock[cursor])) {
        cursor++;
      }
      if (enumBlock.slice(cursor, cursor + 2) === "//") {
        const nl = enumBlock.indexOf("\n", cursor);
        cursor = nl >= 0 ? nl + 1 : enumBlock.length;
        continue;
      }
      if (enumBlock.slice(cursor, cursor + 2) === "/*") {
        const closeC = enumBlock.indexOf("*/", cursor + 2);
        cursor = closeC >= 0 ? closeC + 2 : enumBlock.length;
        continue;
      }
      const keyMatch = enumBlock.slice(cursor).match(/^([A-Z][A-Z0-9_]*)/);
      if (!keyMatch) {
        const nl = enumBlock.indexOf("\n", cursor);
        cursor = nl >= 0 ? nl + 1 : enumBlock.length;
        continue;
      }
      const name = keyMatch[1];
      cursor += name.length;
      while (cursor < enumBlock.length && /\s/.test(enumBlock[cursor])) cursor++;

      let rawArgs = "";
      if (enumBlock[cursor] === "(") {
        const closeIdx = findMatchingParen(enumBlock, cursor);
        if (closeIdx > cursor) {
          rawArgs = enumBlock.slice(cursor + 1, closeIdx).trim();
          cursor = closeIdx + 1;
        }
      }

      const firstQuoted = rawArgs.match(/"([^"]*)"/);
      entries.push({
        name,
        label: firstQuoted ? firstQuoted[1] : name,
        rawArgs
      });
    }

    if (entries.length > 0) {
      results.push({ name: enumName, entries });
    }
  }

  return results;
}

export function parseKotlinSourceFile(
  relativePath: string,
  source: string,
  lastModifiedMs = Date.now(),
  byteSize = Buffer.byteLength(source, "utf8")
): KotlinModuleReport {
  const fileName = path.basename(relativePath);
  const warnings: string[] = [];

  try {
    const lines = source.replace(/\r\n/g, "\n").split("\n");
    const pkgMatch = source.match(/^\s*package\s+([A-Za-z0-9_.]+)/m);
    const packageName = pkgMatch ? pkgMatch[1] : "unknown";

    const classesAndObjects: string[] = [];
    const clsRegex = /\b(?:data\s+class|sealed\s+interface|sealed\s+class|class|object|interface)\s+([A-Za-z_][A-Za-z0-9_]*)/g;
    let clsMatch: RegExpExecArray | null;
    while ((clsMatch = clsRegex.exec(source)) !== null) {
      if (!classesAndObjects.includes(clsMatch[1])) {
        classesAndObjects.push(clsMatch[1]);
      }
    }

    const enums = parseKotlinEnums(source);

    const composables: KotlinComposableSymbol[] = [];
    const compRegex = /@Composable[\s\S]{0,80}?\bfun\s+([A-Za-z_][A-Za-z0-9_]*)\s*\(([^)]*)\)/g;
    let compMatch: RegExpExecArray | null;
    while ((compMatch = compRegex.exec(source)) !== null) {
      const before = source.slice(0, compMatch.index);
      const lineNumber = before.split("\n").length;
      const windowSlice = source.slice(compMatch.index, Math.min(source.length, compMatch.index + 3200));
      const widgets = Array.from(new Set(windowSlice.match(COMPOSE_WIDGET_REGEX) ?? []));
      composables.push({
        name: compMatch[1],
        paramsSummary: compMatch[2].replace(/\s+/g, " ").trim().slice(0, 120),
        lineNumber,
        widgetsUsed: widgets
      });
    }

    const methods: KotlinMethodSymbol[] = [];
    const funRegex = /^\s*(?:override\s+|suspend\s+|private\s+|internal\s+)?fun\s+([A-Za-z_][A-Za-z0-9_]*)\s*\(([^)]*)\)(?:\s*:\s*([A-Za-z0-9_<>, ?]+))?/gm;
    let funMatch: RegExpExecArray | null;
    while ((funMatch = funRegex.exec(source)) !== null) {
      const name = funMatch[1];
      if (composables.some((c) => c.name === name)) continue;
      const before = source.slice(0, funMatch.index);
      methods.push({
        name,
        paramsSummary: funMatch[2].replace(/\s+/g, " ").trim().slice(0, 100),
        returnType: (funMatch[3] ?? "Unit").trim(),
        lineNumber: before.split("\n").length
      });
    }

    const braceWarnings = checkKotlinBraceBalance(source);
    warnings.push(...braceWarnings);

    return {
      relativePath,
      fileName,
      packageName,
      moduleRole: inferModuleRole(relativePath),
      lineCount: lines.length,
      byteSize,
      lastModifiedMs,
      status: warnings.length > 0 ? "warning" : "ok",
      warnings,
      classesAndObjects,
      enums,
      composables,
      methods,
      detectedPermissions: detectPermissionsInKotlinSource(source)
    };
  } catch (err) {
    const message = err instanceof Error ? err.message : String(err);
    return {
      relativePath,
      fileName,
      packageName: "error",
      moduleRole: inferModuleRole(relativePath),
      lineCount: source.split("\n").length,
      byteSize,
      lastModifiedMs,
      status: "warning",
      warnings: [`Fault-isolated parser error: ${message}`],
      classesAndObjects: [],
      enums: [],
      composables: [],
      methods: [],
      detectedPermissions: []
    };
  }
}

export function parseAndroidManifest(xml: string): ManifestSummary {
  const permissions: string[] = [];
  const permRegex = /<uses-permission\b[^>]*android:name\s*=\s*"([^"]+)"/g;
  let pm: RegExpExecArray | null;
  while ((pm = permRegex.exec(xml)) !== null) {
    if (!permissions.includes(pm[1])) permissions.push(pm[1]);
  }

  const appNameMatch = xml.match(/<application[\s\S]*?android:name\s*=\s*"([^"]+)"/);
  const activityMatch = xml.match(/<activity[\s\S]*?android:name\s*=\s*"([^"]+)"/);
  const authorityMatch = xml.match(/<provider[\s\S]*?android:authorities\s*=\s*"([^"]+)"/);
  const cleartext = /android:usesCleartextTraffic\s*=\s*"true"/.test(xml);

  return {
    applicationClass: appNameMatch ? appNameMatch[1] : ".StudioApplication",
    launchActivity: activityMatch ? activityMatch[1] : ".MainActivity",
    usesCleartextTraffic: cleartext,
    permissions,
    fileProviderAuthority: authorityMatch ? authorityMatch[1] : "${applicationId}.fileprovider"
  };
}

export function parseGradleAndStrings(gradleText: string, stringsXml: string): GradleSummary {
  const namespace = gradleText.match(/namespace\s*=\s*"([^"]+)"/)?.[1] ?? "com.frostysys.studio";
  const applicationId =
    gradleText.match(/applicationId\s*=\s*"([^"]+)"/)?.[1] ?? "com.frostysys.apkkiln";
  const minSdk = Number(gradleText.match(/minSdk\s*=\s*(\d+)/)?.[1] ?? 26);
  const targetSdk = Number(gradleText.match(/targetSdk\s*=\s*(\d+)/)?.[1] ?? 36);
  const versionCode = Number(gradleText.match(/versionCode\s*=\s*(\d+)/)?.[1] ?? 100);
  const versionName = gradleText.match(/versionName\s*=\s*"([^"]+)"/)?.[1] ?? "1.0.0";
  const appName =
    stringsXml.match(/<string\s+name="app_name">([^<]+)<\/string>/)?.[1] ?? "ApkKiln Studio";

  return {
    namespace,
    applicationId,
    minSdk,
    targetSdk,
    versionCode,
    versionName,
    appName
  };
}

function parseProviderCatalogFromAiModels(source: string): BridgedProviderSpec[] {
  const providers: BridgedProviderSpec[] = [];
  const enums = parseKotlinEnums(source);
  const providerEnum = enums.find((e) => e.name === "ProviderKind");
  if (!providerEnum) return providers;

  for (const entry of providerEnum.entries) {
    // ProviderKind args: id, displayName, isFreeZeroKey, defaultBaseUrl, defaultModel
    const strings = Array.from(entry.rawArgs.matchAll(/"([^"]*)"/g)).map((m) => m[1]);
    const isFreeMatch = entry.rawArgs.match(/\b(true|false)\b/);
    if (strings.length >= 4) {
      providers.push({
        id: strings[0],
        enumName: entry.name,
        displayName: strings[1],
        isFreeZeroKey: isFreeMatch ? isFreeMatch[1] === "true" : false,
        defaultBaseUrl: strings[2],
        defaultModel: strings[3]
      });
    }
  }
  return providers;
}

function parseStarterSuggestionsFromStudioTab(source: string): string[] {
  const blockMatch =
    source.match(/val\s+suggestions\s*=\s*listOf\(([^()]*)\)/) ??
    source.match(/listOf\(([^()]*)\)\s*\.forEach\s*\{\s*suggestion/);
  if (!blockMatch) return [];
  return Array.from(blockMatch[1].matchAll(/"([^"]+)"/g)).map((m) => m[1]);
}

function parseDarkThemeColors(source: string): ThemePaletteTokens {
  const extractHex = (token: string, fallback: string): string => {
    const m = source.match(new RegExp(`${token}\\s*=\\s*Color\\(0xFF([0-9A-Fa-f]{6})\\)`));
    return m ? `#${m[1].toUpperCase()}` : fallback;
  };
  return {
    primary: extractHex("primary", DEFAULT_PALETTE.primary),
    onPrimary: extractHex("onPrimary", DEFAULT_PALETTE.onPrimary),
    primaryContainer: extractHex("primaryContainer", DEFAULT_PALETTE.primaryContainer),
    secondary: extractHex("secondary", DEFAULT_PALETTE.secondary),
    background: extractHex("background", DEFAULT_PALETTE.background),
    surface: extractHex("surface", DEFAULT_PALETTE.surface),
    surfaceContainer: extractHex("surfaceContainer", DEFAULT_PALETTE.surfaceContainer),
    outlineVariant: extractHex("outlineVariant", DEFAULT_PALETTE.outlineVariant),
    onSurface: extractHex("onSurface", DEFAULT_PALETTE.onSurface),
    onSurfaceVariant: extractHex("onSurfaceVariant", DEFAULT_PALETTE.onSurfaceVariant)
  };
}

function walkKotlinFiles(dir: string, rootDir: string, acc: string[]): void {
  if (!fs.existsSync(dir)) return;
  const entries = fs.readdirSync(dir, { withFileTypes: true });
  for (const entry of entries) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walkKotlinFiles(full, rootDir, acc);
    } else if (entry.isFile() && entry.name.endsWith(".kt")) {
      acc.push(path.relative(rootDir, full).replace(/\\/g, "/"));
    }
  }
}

export function scanAndroidRepo(repoRoot: string, bridgeEpoch = 1): KotlinBridgeSnapshot {
  const startedAt = Date.now();
  const globalWarnings: string[] = [];

  let manifest: ManifestSummary = {
    applicationClass: ".StudioApplication",
    launchActivity: ".MainActivity",
    usesCleartextTraffic: true,
    permissions: ["android.permission.INTERNET"],
    fileProviderAuthority: "${applicationId}.fileprovider"
  };

  try {
    const manifestPath = path.join(repoRoot, "app/src/main/AndroidManifest.xml");
    if (fs.existsSync(manifestPath)) {
      manifest = parseAndroidManifest(fs.readFileSync(manifestPath, "utf8"));
    } else {
      globalWarnings.push("AndroidManifest.xml not found; using safe fallback manifest.");
    }
  } catch (err) {
    globalWarnings.push(`Manifest scan warning: ${err instanceof Error ? err.message : String(err)}`);
  }

  let gradle: GradleSummary = {
    namespace: "com.frostysys.studio",
    applicationId: "com.frostysys.apkkiln",
    minSdk: 26,
    targetSdk: 36,
    versionCode: 100,
    versionName: "1.0.0",
    appName: "ApkKiln Studio"
  };

  try {
    const gradlePath = path.join(repoRoot, "app/build.gradle.kts");
    const stringsPath = path.join(repoRoot, "app/src/main/res/values/strings.xml");
    const gradleText = fs.existsSync(gradlePath) ? fs.readFileSync(gradlePath, "utf8") : "";
    const stringsText = fs.existsSync(stringsPath) ? fs.readFileSync(stringsPath, "utf8") : "";
    gradle = parseGradleAndStrings(gradleText, stringsText);
  } catch (err) {
    globalWarnings.push(`Gradle scan warning: ${err instanceof Error ? err.message : String(err)}`);
  }

  const ktPaths: string[] = [];
  walkKotlinFiles(path.join(repoRoot, "app/src/main/java"), repoRoot, ktPaths);
  ktPaths.sort();

  const modules: KotlinModuleReport[] = [];
  const capabilityUsageByPermission: Record<string, string[]> = {};
  let tabs: BridgedTabSpec[] = DEFAULT_TABS;
  let providers: BridgedProviderSpec[] = [];
  let starterSuggestions: string[] = [];
  let themePalette: ThemePaletteTokens = DEFAULT_PALETTE;

  for (const relPath of ktPaths) {
    try {
      const fullPath = path.join(repoRoot, relPath);
      const stat = fs.statSync(fullPath);
      const source = fs.readFileSync(fullPath, "utf8");
      const report = parseKotlinSourceFile(relPath, source, stat.mtimeMs, stat.size);
      modules.push(report);

      for (const perm of report.detectedPermissions) {
        if (!capabilityUsageByPermission[perm]) capabilityUsageByPermission[perm] = [];
        capabilityUsageByPermission[perm].push(relPath);
      }

      const tabEnum = report.enums.find((e) => e.name === "StudioTabDestination");
      if (tabEnum && tabEnum.entries.length > 0) {
        tabs = tabEnum.entries.map((e) => ({ enumName: e.name, label: e.label }));
      }

      if (relPath.endsWith("AiModels.kt")) {
        const parsedProviders = parseProviderCatalogFromAiModels(source);
        if (parsedProviders.length > 0) providers = parsedProviders;
      }

      if (relPath.endsWith("StudioTab.kt")) {
        const parsedSuggestions = parseStarterSuggestionsFromStudioTab(source);
        if (parsedSuggestions.length > 0) starterSuggestions = parsedSuggestions;
      }

      if (relPath.endsWith("StudioTheme.kt")) {
        themePalette = parseDarkThemeColors(source);
      }
    } catch (err) {
      modules.push({
        relativePath: relPath,
        fileName: path.basename(relPath),
        packageName: "error",
        moduleRole: inferModuleRole(relPath),
        lineCount: 0,
        byteSize: 0,
        lastModifiedMs: Date.now(),
        status: "warning",
        warnings: [`Failed to read module: ${err instanceof Error ? err.message : String(err)}`],
        classesAndObjects: [],
        enums: [],
        composables: [],
        methods: [],
        detectedPermissions: []
      });
    }
  }

  for (const declaredPerm of manifest.permissions) {
    if (!capabilityUsageByPermission[declaredPerm]) {
      capabilityUsageByPermission[declaredPerm] = ["app/src/main/AndroidManifest.xml"];
    }
  }

  const permissionsMatrix = buildPermissionBridgeMatrix(
    manifest.permissions,
    capabilityUsageByPermission
  );

  const healthyModules = modules.filter((m) => m.status === "ok").length;
  const warningModules = modules.length - healthyModules;

  return {
    bridgeEpoch,
    scannedAtMs: Date.now(),
    scanDurationMs: Math.max(1, Date.now() - startedAt),
    repoRoot,
    totalKotlinFiles: modules.length,
    healthyModules,
    warningModules,
    manifest,
    gradle,
    tabs,
    providers,
    starterSuggestions,
    themePalette,
    permissionsMatrix,
    modules,
    globalWarnings
  };
}
