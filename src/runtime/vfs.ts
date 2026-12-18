import { applySurgicalPatch, generateUnifiedDiff } from "./surgicalPatch.ts";
import type { PatchOutcome } from "./surgicalPatch.ts";

export interface StudioProjectMeta {
  id: string;
  name: string;
  packageName: string;
  createdAtMs: number;
}

export interface VfsFileEntry {
  path: string;
  extension: string;
  lineCount: number;
  isModified: boolean;
  isEmpty: boolean;
  isLarge: boolean;
}

export interface VfsCommitSnapshot {
  commitId: string;
  message: string;
  changedPaths: string[];
  timestampMs: number;
  filesSnapshot: Record<string, string>;
}

export interface ArchivedHistoryCommit {
  commitId: string;
  summaryBullets: string;
  verbatimMessages: Array<{ role: string; content: string }>;
  timestampMs: number;
}

interface WorkspaceStore {
  activeProjectId: string;
  projects: StudioProjectMeta[];
  filesByProject: Record<string, Record<string, string>>;
  modifiedByProject: Record<string, string[]>;
  diffsByProject: Record<string, Record<string, string>>;
  commitsByProject: Record<string, VfsCommitSnapshot[]>;
  historyByProject: Record<string, ArchivedHistoryCommit[]>;
}

const STORAGE_KEY = "apkkiln_studio_vfs_v1";

export function createAndroidStarterFiles(
  appName = "MyAiAndroidApp",
  packageName = "com.example.aiapp"
): Record<string, string> {
  const safeAppName = appName.replace(/"/g, "").trim() || "MyAiAndroidApp";
  const packagePath = packageName.replace(/\./g, "/");
  const rootName = safeAppName.replace(/[^A-Za-z0-9_-]/g, "") || "MyAiAndroidApp";

  return {
    "build.gradle.kts": `plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}
`,
    "settings.gradle.kts": `pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "${rootName}"
include(":app")
`,
    "gradle.properties": `org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
`,
    ".github/workflows/build.yml": `name: Build Signed Android APK

on:
  push:
    branches: [ "main" ]
  workflow_dispatch:

jobs:
  build-apk:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout repository
        uses: actions/checkout@v4
      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.10.2'
      - name: Build Release APK
        run: gradle assembleRelease --stacktrace
`,
    "app/build.gradle.kts": `plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "${packageName}"
    compileSdk = 35

    defaultConfig {
        applicationId = "${packageName}"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
}
`,
    "app/src/main/AndroidManifest.xml": `<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />

    <application
        android:allowBackup="true"
        android:label="@string/app_name"
        android:networkSecurityConfig="@xml/network_security_config"
        android:supportsRtl="true"
        android:theme="@style/Theme.App">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:theme="@style/Theme.App">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
`,
    "app/src/main/res/values/strings.xml": `<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">${safeAppName}</string>
</resources>
`,
    "app/src/main/res/values/themes.xml": `<?xml version="1.0" encoding="utf-8"?>
<resources>
    <style name="Theme.App" parent="android:Theme.Material.Light.NoActionBar" />
</resources>
`,
    "app/src/main/res/xml/network_security_config.xml": `<?xml version="1.0" encoding="utf-8"?>
<network-security-config>
    <base-config cleartextTrafficPermitted="false" />
</network-security-config>
`,
    [`app/src/main/java/${packagePath}/MainActivity.kt`]: `package ${packageName}

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ${packageName}.ui.AppTheme
import ${packageName}.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                MainScreen()
            }
        }
    }
}
`,
    [`app/src/main/java/${packagePath}/ui/Theme.kt`]: `package ${packageName}.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ExpressiveDarkScheme = darkColorScheme(
    primary = Color(0xFFB5C4FF),
    onPrimary = Color(0xFF102878),
    primaryContainer = Color(0xFF2B4190),
    secondary = Color(0xFF6FE0C2),
    background = Color(0xFF10131C),
    surface = Color(0xFF141824)
)

private val ExpressiveLightScheme = lightColorScheme(
    primary = Color(0xFF3E58B3),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF006B56),
    background = Color(0xFFFBFBFF),
    surface = Color(0xFFF5F6FC)
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ExpressiveDarkScheme else ExpressiveLightScheme,
        content = content
    )
}
`,
    [`app/src/main/java/${packagePath}/ui/MainScreen.kt`]: `package ${packageName}.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen() {
    var count by remember { mutableIntStateOf(0) }
    val scale by animateFloatAsState(
        targetValue = if (count % 2 == 0) 1f else 1.04f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "counterScale"
    )

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text(text = "${safeAppName}", fontWeight = FontWeight.Bold) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { count++ },
                shape = RoundedCornerShape(20.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increment")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth().scale(scale),
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ready to Build", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Text("$count", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    Text("Describe your Android app in Studio to customize this screen.")
                }
            }
        }
    }
}
`
  };
}

function createInitialStore(): WorkspaceStore {
  const defaultId = "proj-default";
  const starter = createAndroidStarterFiles("MyAiAndroidApp", "com.example.aiapp");
  return {
    activeProjectId: defaultId,
    projects: [
      {
        id: defaultId,
        name: "MyAiAndroidApp",
        packageName: "com.example.aiapp",
        createdAtMs: Date.now()
      }
    ],
    filesByProject: { [defaultId]: starter },
    modifiedByProject: { [defaultId]: [] },
    diffsByProject: { [defaultId]: {} },
    commitsByProject: {
      [defaultId]: [
        {
          commitId: "commit-1",
          message: "Initial Android Compose starter template",
          changedPaths: Object.keys(starter),
          timestampMs: Date.now(),
          filesSnapshot: { ...starter }
        }
      ]
    },
    historyByProject: { [defaultId]: [] }
  };
}

export class VirtualFileSystem {
  private store: WorkspaceStore;

  constructor() {
    this.store = this.load();
  }

  private load(): WorkspaceStore {
    if (typeof window !== "undefined" && window.localStorage) {
      try {
        const raw = window.localStorage.getItem(STORAGE_KEY);
        if (raw) {
          const parsed = JSON.parse(raw) as WorkspaceStore;
          if (parsed && parsed.projects && parsed.projects.length > 0) {
            return parsed;
          }
        }
      } catch {
        // Fallback to clean starter if localStorage is corrupted
      }
    }
    const fresh = createInitialStore();
    this.save(fresh);
    return fresh;
  }

  private save(nextStore = this.store): void {
    this.store = nextStore;
    if (typeof window !== "undefined" && window.localStorage) {
      try {
        window.localStorage.setItem(STORAGE_KEY, JSON.stringify(this.store));
      } catch {
        // Ignore quota warnings
      }
    }
  }

  listProjects(): StudioProjectMeta[] {
    return [...this.store.projects];
  }

  getActiveProject(): StudioProjectMeta {
    return (
      this.store.projects.find((p) => p.id === this.store.activeProjectId) ?? this.store.projects[0]
    );
  }

  setActiveProject(projectId: string): StudioProjectMeta | null {
    const found = this.store.projects.find((p) => p.id === projectId);
    if (!found) return null;
    this.store.activeProjectId = found.id;
    this.save();
    return found;
  }

  createProject(appName: string, packageName: string): StudioProjectMeta {
    const cleanName = appName.trim() || "MyAiAndroidApp";
    const cleanPkg = packageName.trim() || "com.example.aiapp";
    const id = `proj-${Date.now()}`;
    const meta: StudioProjectMeta = {
      id,
      name: cleanName,
      packageName: cleanPkg,
      createdAtMs: Date.now()
    };
    const starter = createAndroidStarterFiles(cleanName, cleanPkg);
    this.store.projects.push(meta);
    this.store.activeProjectId = id;
    this.store.filesByProject[id] = starter;
    this.store.modifiedByProject[id] = [];
    this.store.diffsByProject[id] = {};
    this.store.commitsByProject[id] = [
      {
        commitId: "commit-1",
        message: "Initial Android Compose starter template",
        changedPaths: Object.keys(starter),
        timestampMs: Date.now(),
        filesSnapshot: { ...starter }
      }
    ];
    this.store.historyByProject[id] = [];
    this.save();
    return meta;
  }

  deleteProject(projectId: string): boolean {
    if (this.store.projects.length <= 1) return false;
    this.store.projects = this.store.projects.filter((p) => p.id !== projectId);
    delete this.store.filesByProject[projectId];
    delete this.store.modifiedByProject[projectId];
    delete this.store.diffsByProject[projectId];
    delete this.store.commitsByProject[projectId];
    delete this.store.historyByProject[projectId];
    if (this.store.activeProjectId === projectId) {
      this.store.activeProjectId = this.store.projects[0].id;
    }
    this.save();
    return true;
  }

  getAllFilesMap(): Record<string, string> {
    return { ...(this.store.filesByProject[this.getActiveProject().id] ?? {}) };
  }

  listFiles(): VfsFileEntry[] {
    const pid = this.getActiveProject().id;
    const files = this.store.filesByProject[pid] ?? {};
    const modified = new Set(this.store.modifiedByProject[pid] ?? []);
    return Object.keys(files)
      .sort()
      .map((filePath) => {
        const content = files[filePath] ?? "";
        const lineCount = content === "" ? 0 : content.replace(/\r\n/g, "\n").split("\n").length;
        const dotIdx = filePath.lastIndexOf(".");
        const extension = dotIdx >= 0 ? filePath.slice(dotIdx + 1).toLowerCase() : "txt";
        return {
          path: filePath,
          extension,
          lineCount,
          isModified: modified.has(filePath),
          isEmpty: content.trim().length === 0,
          isLarge: lineCount > 500
        };
      });
  }

  readFile(relPath: string): string | null {
    const pid = this.getActiveProject().id;
    const files = this.store.filesByProject[pid] ?? {};
    return relPath in files ? files[relPath] : null;
  }

  readFileWindow(relPath: string, startLine = 1, endLine = 500): string | null {
    const content = this.readFile(relPath);
    if (content === null) return null;
    const lines = content.replace(/\r\n/g, "\n").split("\n");
    const s = Math.max(1, startLine);
    const e = Math.min(lines.length, Math.max(s, endLine));
    return lines
      .slice(s - 1, e)
      .map((line, idx) => `${String(s + idx).padStart(4, " ")} | ${line}`)
      .join("\n");
  }

  writeFile(relPath: string, content: string): boolean {
    const clean = relPath.replace(/^\/+/, "").trim();
    if (!clean) return false;
    const pid = this.getActiveProject().id;
    const files = (this.store.filesByProject[pid] ??= {});
    const prev = files[clean] ?? "";
    files[clean] = content;
    const mods = new Set(this.store.modifiedByProject[pid] ?? []);
    mods.add(clean);
    this.store.modifiedByProject[pid] = Array.from(mods);
    if (prev !== content) {
      (this.store.diffsByProject[pid] ??= {})[clean] = generateUnifiedDiff(prev, content);
    }
    this.save();
    return true;
  }

  patchFile(relPath: string, search: string, replace: string): PatchOutcome {
    const current = this.readFile(relPath);
    if (current === null) {
      return {
        success: false,
        matchMode: "NOT_FOUND",
        updatedContent: "",
        diffPreview: "",
        matchedOriginal: "",
        appliedReplacement: "",
        linesAdded: 0,
        linesRemoved: 0,
        errorMessage: `File not found: ${relPath}`
      };
    }
    const outcome = applySurgicalPatch(current, search, replace);
    if (outcome.success) {
      const pid = this.getActiveProject().id;
      this.store.filesByProject[pid][relPath] = outcome.updatedContent;
      const mods = new Set(this.store.modifiedByProject[pid] ?? []);
      mods.add(relPath);
      this.store.modifiedByProject[pid] = Array.from(mods);
      (this.store.diffsByProject[pid] ??= {})[relPath] = outcome.diffPreview;
      this.save();
    }
    return outcome;
  }

  moveFile(from: string, to: string): boolean {
    const content = this.readFile(from);
    if (content === null) return false;
    this.writeFile(to, content);
    this.deleteFile(from);
    return true;
  }

  copyFile(from: string, to: string): boolean {
    const content = this.readFile(from);
    if (content === null) return false;
    return this.writeFile(to, content);
  }

  deleteFile(relPath: string): boolean {
    const pid = this.getActiveProject().id;
    const files = this.store.filesByProject[pid] ?? {};
    if (!(relPath in files)) return false;
    delete files[relPath];
    this.store.modifiedByProject[pid] = (this.store.modifiedByProject[pid] ?? []).filter(
      (p) => p !== relPath
    );
    this.save();
    return true;
  }

  getLastDiff(relPath: string): string | null {
    const pid = this.getActiveProject().id;
    return this.store.diffsByProject[pid]?.[relPath] ?? null;
  }

  listCommits(): VfsCommitSnapshot[] {
    const pid = this.getActiveProject().id;
    return [...(this.store.commitsByProject[pid] ?? [])];
  }

  createCommitSnapshot(message: string, changedPaths: string[]): VfsCommitSnapshot {
    const pid = this.getActiveProject().id;
    const existing = (this.store.commitsByProject[pid] ??= []);
    const snap: VfsCommitSnapshot = {
      commitId: `commit-${existing.length + 1}`,
      message,
      changedPaths,
      timestampMs: Date.now(),
      filesSnapshot: { ...(this.store.filesByProject[pid] ?? {}) }
    };
    existing.push(snap);
    this.save();
    return snap;
  }

  restoreCommit(commitId: string): boolean {
    const pid = this.getActiveProject().id;
    const target = (this.store.commitsByProject[pid] ?? []).find((c) => c.commitId === commitId);
    if (!target) return false;
    this.store.filesByProject[pid] = { ...target.filesSnapshot };
    this.store.modifiedByProject[pid] = [];
    this.save();
    return true;
  }

  undoLastTurn(): string | null {
    const commits = this.listCommits();
    if (commits.length < 2) return null;
    const previous = commits[commits.length - 2];
    if (this.restoreCommit(previous.commitId)) {
      return previous.commitId;
    }
    return null;
  }

  listHistoryCommits(): ArchivedHistoryCommit[] {
    const pid = this.getActiveProject().id;
    return [...(this.store.historyByProject[pid] ?? [])];
  }

  archiveHistory(summaryBullets: string, verbatimMessages: Array<{ role: string; content: string }>): ArchivedHistoryCommit {
    const pid = this.getActiveProject().id;
    const list = (this.store.historyByProject[pid] ??= []);
    const entry: ArchivedHistoryCommit = {
      commitId: `history-${list.length + 1}`,
      summaryBullets,
      verbatimMessages,
      timestampMs: Date.now()
    };
    list.push(entry);
    this.save();
    return entry;
  }

  buildFileTreeSummary(openFilePath: string | null): string {
    return this.listFiles()
      .map((f) => {
        const tags = [
          f.path === openFilePath ? "OPEN" : "",
          f.isModified ? "MODIFIED" : "",
          f.isEmpty ? "EMPTY" : "",
          f.isLarge ? "LARGE" : ""
        ]
          .filter(Boolean)
          .join(",");
        return `- ${f.path} (${f.lineCount}L)${tags ? ` [${tags}]` : ""}`;
      })
      .join("\n");
  }
}
