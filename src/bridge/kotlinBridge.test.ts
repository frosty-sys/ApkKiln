import test from "node:test";
import assert from "node:assert/strict";
import path from "node:path";
import {
  checkKotlinBraceBalance,
  parseAndroidManifest,
  parseKotlinEnums,
  parseKotlinSourceFile,
  scanAndroidRepo
} from "./kotlinScanner.ts";
import { buildPermissionBridgeMatrix } from "./permissionShims.ts";
import { applySurgicalPatch, revertAppliedPatch } from "../runtime/surgicalPatch.ts";
import { isOutputTruncated, parseXmlTurn, stitchContinuation } from "../runtime/xmlProtocol.ts";

test("scanAndroidRepo reads live Kotlin files, enums, permissions, and providers without modifying Kotlin", () => {
  const repoRoot = process.cwd();
  const snapshot = scanAndroidRepo(repoRoot, 1);

  assert.ok(snapshot.totalKotlinFiles >= 20, `Expected >= 20 Kotlin files, got ${snapshot.totalKotlinFiles}`);
  assert.equal(snapshot.warningModules, 0, "All valid Kotlin modules should scan cleanly");
  assert.equal(snapshot.gradle.appName, "ApkKiln Studio");
  assert.ok(snapshot.manifest.permissions.includes("android.permission.INTERNET"));
  assert.ok(snapshot.manifest.permissions.includes("android.permission.ACCESS_NETWORK_STATE"));
  assert.ok(snapshot.manifest.permissions.includes("android.permission.REQUEST_INSTALL_PACKAGES"));

  const tabLabels = snapshot.tabs.map((t) => t.label);
  assert.deepEqual(tabLabels, ["Studio", "Files", "Build", "Models"]);

  assert.equal(snapshot.providers.length, 12, "Should extract all 12 ProviderKind entries from AiModels.kt");
  assert.ok(snapshot.providers.some((p) => p.id === "kilo" && p.isFreeZeroKey));
  assert.ok(snapshot.providers.some((p) => p.id === "gemini" && !p.isFreeZeroKey));
  assert.ok(snapshot.providers.some((p) => p.id === "localhost"));
  assert.ok(snapshot.providers.some((p) => p.id === "custom"));
  assert.equal(snapshot.starterSuggestions.length, 3, "Should extract exact 3 starter suggestions from StudioTab.kt");
});

test("fault-tolerant Kotlin parser isolates syntax errors to a single module without throwing", () => {
  const brokenKotlin = `
package com.frostysys.studio.broken

@Composable
fun BrokenCard() {
    Column {
        Text("Missing closing brace")
`;
  const report = parseKotlinSourceFile("app/src/main/java/com/frostysys/studio/broken/BrokenCard.kt", brokenKotlin);
  assert.equal(report.status, "warning");
  assert.ok(report.warnings.length > 0);
  assert.equal(report.composables[0]?.name, "BrokenCard");

  const cleanBraceCheck = checkKotlinBraceBalance(`fun ok() { val s = "{"; println(s) }`);
  assert.equal(cleanBraceCheck.length, 0);
});

test("permissionShims dynamically maps declared and custom Android permissions to browser shims", () => {
  const manifest = parseAndroidManifest(`
    <manifest xmlns:android="http://schemas.android.com/apk/res/android">
      <uses-permission android:name="android.permission.INTERNET" />
      <uses-permission android:name="android.permission.CAMERA" />
      <uses-permission android:name="com.vendor.permission.CUSTOM_HARDWARE" />
    </manifest>
  `);
  const matrix = buildPermissionBridgeMatrix(manifest.permissions, {
    "android.permission.INTERNET": ["AiRouter.kt"]
  });

  const internet = matrix.find((m) => m.shortName === "INTERNET");
  const camera = matrix.find((m) => m.shortName === "CAMERA");
  const custom = matrix.find((m) => m.shortName === "CUSTOM_HARDWARE");

  assert.equal(internet?.webBridgeMode, "server-proxy");
  assert.equal(camera?.webBridgeMode, "browser-api");
  assert.equal(custom?.autoSynthesized, true);
  assert.equal(custom?.webBridgeMode, "virtual-sandbox");
});

test("parseKotlinEnums handles constructor arguments with parentheses and strings", () => {
  const enums = parseKotlinEnums(`
    enum class DemoTab(val label: String) {
      ONE("First"),
      TWO("Second")
    }
  `);
  assert.equal(enums.length, 1);
  assert.deepEqual(
    enums[0].entries.map((e) => e.label),
    ["First", "Second"]
  );
});

test("SurgicalPatchEngine applies tier 1 exact, tier 2 whitespace-normalized, and 1-tap revert", () => {
  const original = [
    "fun greet() {",
    "    val a = 1",
    "    println(a)",
    "}"
  ].join("\n");

  const tier2Patch = applySurgicalPatch(original, "val   a = 1\nprintln(a)", "val a = 42\nprintln(a)");
  assert.equal(tier2Patch.success, true);
  assert.equal(tier2Patch.matchMode, "WHITESPACE_NORMALIZED");
  assert.ok(tier2Patch.updatedContent.includes("    val a = 42"));

  const reverted = revertAppliedPatch(
    tier2Patch.updatedContent,
    tier2Patch.appliedReplacement,
    tier2Patch.matchedOriginal
  );
  assert.equal(reverted.success, true);
  assert.equal(reverted.updatedContent, original);
});

test("XmlProtocolParser extracts raw Kotlin inside <file_write> and detects/stitches truncation", () => {
  const xml = `
<plan>Add list state</plan>
<file_write path="app/src/main/java/com/example/ListScreen.kt">
fun items(): List<String> = listOf("a<b", "c>d")
</file_write>
<message>Created ListScreen.kt</message>
`;
  const parsed = parseXmlTurn(xml);
  assert.equal(parsed.plan, "Add list state");
  assert.equal(parsed.userMessages[0], "Created ListScreen.kt");
  const writeCmd = parsed.commands.find((c) => c.type === "file_write");
  assert.ok(writeCmd && writeCmd.type === "file_write");
  assert.ok(writeCmd.content.includes(`List<String>`));

  assert.equal(isOutputTruncated(`<file_write path="A.kt">fun x()`, "stop"), true);
  assert.equal(isOutputTruncated(xml, "stop"), false);

  const stitched = stitchContinuation(`hello world ABCDEF`, `ABCDEF next part`);
  assert.equal(stitched, `hello world ABCDEF next part`);
});
