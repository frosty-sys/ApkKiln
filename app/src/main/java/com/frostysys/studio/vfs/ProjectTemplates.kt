package com.frostysys.studio.vfs

/**
 * Pre-seeded, verified, fast-compiling native Android starter template (Kotlin + Jetpack Compose + Material 3).
 * Eliminates boilerplate waste so AI micro-tasks focus strictly on user features.
 */
object ProjectTemplates {

    fun createAndroidStarterFiles(
        appName: String = "MyAiAndroidApp",
        packageName: String = "com.example.aiapp"
    ): Map<String, String> {
        val packagePath = packageName.replace('.', '/')
        val safeAppName = appName.replace("\"", "").ifBlank { "MyAiAndroidApp" }
        return linkedMapOf(
            "build.gradle.kts" to rootBuildGradle(),
            "settings.gradle.kts" to settingsGradle(safeAppName),
            "gradle.properties" to gradleProperties(),
            ".github/workflows/build.yml" to githubBuildWorkflow(safeAppName),
            ".github/workflows/generate-keystore.yml" to githubKeystoreWorkflow(),
            "app/build.gradle.kts" to appBuildGradle(packageName),
            "app/src/main/AndroidManifest.xml" to androidManifest(),
            "app/src/main/res/values/strings.xml" to stringsXml(safeAppName),
            "app/src/main/res/values/themes.xml" to themesXml(),
            "app/src/main/res/xml/network_security_config.xml" to networkSecurityConfigXml(),
            "app/src/main/java/$packagePath/MainActivity.kt" to mainActivityKt(packageName),
            "app/src/main/java/$packagePath/ui/Theme.kt" to themeKt(packageName),
            "app/src/main/java/$packagePath/ui/MainScreen.kt" to mainScreenKt(packageName, safeAppName)
        )
    }

    private fun rootBuildGradle(): String = """
        plugins {
            id("com.android.application") version "8.7.3" apply false
            id("org.jetbrains.kotlin.android") version "2.0.21" apply false
            id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
        }
    """.trimIndent() + "\n"

    private fun settingsGradle(appName: String): String {
        val rootName = appName.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "MyAiAndroidApp" }
        return """
            pluginManagement {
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
            rootProject.name = "$rootName"
            include(":app")
        """.trimIndent() + "\n"
    }

    private fun gradleProperties(): String = """
        org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
        android.useAndroidX=true
        kotlin.code.style=official
        android.nonTransitiveRClass=true
    """.trimIndent() + "\n"

    private fun appBuildGradle(packageName: String): String = """
        plugins {
            id("com.android.application")
            id("org.jetbrains.kotlin.android")
            id("org.jetbrains.kotlin.plugin.compose")
        }

        android {
            namespace = "$packageName"
            compileSdk = 35

            defaultConfig {
                applicationId = "$packageName"
                minSdk = 26
                targetSdk = 35
                versionCode = 1
                versionName = "1.0.0"
            }

            buildTypes {
                release {
                    isMinifyEnabled = false
                    proguardFiles(
                        getDefaultProguardFile("proguard-android-optimize.txt"),
                        "proguard-rules.pro"
                    )
                }
            }

            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }

            kotlinOptions {
                jvmTarget = "17"
            }

            buildFeatures {
                compose = true
            }
        }

        dependencies {
            implementation(platform("androidx.compose:compose-bom:2024.12.01"))
            implementation("androidx.core:core-ktx:1.15.0")
            implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
            implementation("androidx.activity:activity-compose:1.9.3")
            implementation("androidx.compose.ui:ui")
            implementation("androidx.compose.ui:ui-graphics")
            implementation("androidx.compose.ui:ui-tooling-preview")
            implementation("androidx.compose.material3:material3")
            implementation("androidx.compose.material:material-icons-extended")
        }
    """.trimIndent() + "\n"

    private fun androidManifest(): String = """
        <?xml version="1.0" encoding="utf-8"?>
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
    """.trimIndent() + "\n"

    private fun stringsXml(appName: String): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <resources>
            <string name="app_name">$appName</string>
        </resources>
    """.trimIndent() + "\n"

    private fun themesXml(): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <resources>
            <style name="Theme.App" parent="android:Theme.Material.Light.NoActionBar" />
        </resources>
    """.trimIndent() + "\n"

    private fun networkSecurityConfigXml(): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <network-security-config>
            <base-config cleartextTrafficPermitted="false" />
        </network-security-config>
    """.trimIndent() + "\n"

    private fun mainActivityKt(packageName: String): String = """
        package $packageName

        import android.os.Bundle
        import androidx.activity.ComponentActivity
        import androidx.activity.compose.setContent
        import androidx.activity.enableEdgeToEdge
        import $packageName.ui.AppTheme
        import $packageName.ui.MainScreen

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
    """.trimIndent() + "\n"

    private fun themeKt(packageName: String): String = """
        package $packageName.ui

        import android.os.Build
        import androidx.compose.foundation.isSystemInDarkTheme
        import androidx.compose.material3.MaterialTheme
        import androidx.compose.material3.darkColorScheme
        import androidx.compose.material3.dynamicDarkColorScheme
        import androidx.compose.material3.dynamicLightColorScheme
        import androidx.compose.material3.lightColorScheme
        import androidx.compose.runtime.Composable
        import androidx.compose.ui.graphics.Color
        import androidx.compose.ui.platform.LocalContext

        private val ExpressiveDarkScheme = darkColorScheme(
            primary = Color(0xFFB5C4FF),
            onPrimary = Color(0xFF102878),
            primaryContainer = Color(0xFF2B4190),
            onPrimaryContainer = Color(0xFFDCE1FF),
            secondary = Color(0xFF6FE0C2),
            onSecondary = Color(0xFF00382C),
            background = Color(0xFF10131C),
            surface = Color(0xFF141824)
        )

        private val ExpressiveLightScheme = lightColorScheme(
            primary = Color(0xFF3E58B3),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDCE1FF),
            onPrimaryContainer = Color(0xFF061B66),
            secondary = Color(0xFF006B56),
            onSecondary = Color(0xFFFFFFFF),
            background = Color(0xFFFBFBFF),
            surface = Color(0xFFF5F6FC)
        )

        @Composable
        fun AppTheme(
            darkTheme: Boolean = isSystemInDarkTheme(),
            dynamicColor: Boolean = true,
            content: @Composable () -> Unit
        ) {
            val context = LocalContext.current
            val colorScheme = when {
                dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                }
                darkTheme -> ExpressiveDarkScheme
                else -> ExpressiveLightScheme
            }

            MaterialTheme(
                colorScheme = colorScheme,
                content = content
            )
        }
    """.trimIndent() + "\n"

    private fun mainScreenKt(packageName: String, appName: String): String = """
        package $packageName.ui

        import androidx.compose.animation.core.Spring
        import androidx.compose.animation.core.animateFloatAsState
        import androidx.compose.animation.core.spring
        import androidx.compose.foundation.layout.Arrangement
        import androidx.compose.foundation.layout.Column
        import androidx.compose.foundation.layout.Spacer
        import androidx.compose.foundation.layout.fillMaxSize
        import androidx.compose.foundation.layout.fillMaxWidth
        import androidx.compose.foundation.layout.height
        import androidx.compose.foundation.layout.padding
        import androidx.compose.foundation.shape.RoundedCornerShape
        import androidx.compose.material.icons.Icons
        import androidx.compose.material.icons.rounded.Add
        import androidx.compose.material3.ElevatedCard
        import androidx.compose.material3.ExperimentalMaterial3Api
        import androidx.compose.material3.FloatingActionButton
        import androidx.compose.material3.Icon
        import androidx.compose.material3.LargeTopAppBar
        import androidx.compose.material3.MaterialTheme
        import androidx.compose.material3.Scaffold
        import androidx.compose.material3.Text
        import androidx.compose.runtime.Composable
        import androidx.compose.runtime.getValue
        import androidx.compose.runtime.mutableIntStateOf
        import androidx.compose.runtime.remember
        import androidx.compose.runtime.setValue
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
                        title = {
                            Text(
                                text = "$appName",
                                fontWeight = FontWeight.Bold
                            )
                        }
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
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale),
                        shape = RoundedCornerShape(28.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Ready to Build",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "${'$'}count",
                                style = MaterialTheme.typography.displayLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Describe your Android app in Studio to customize this screen.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    """.trimIndent() + "\n"

    private fun githubBuildWorkflow(appName: String): String = """
        name: Build Signed Android APK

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

              - name: Align & Sign APK (Persistent or Ephemeral Keystore)
                env:
                  KEYSTORE_BASE64: ${'$'}{{ secrets.KEYSTORE_BASE64 }}
                  KEYSTORE_PASSWORD: ${'$'}{{ secrets.KEYSTORE_PASSWORD }}
                  KEY_ALIAS: ${'$'}{{ secrets.KEY_ALIAS }}
                  KEY_PASSWORD: ${'$'}{{ secrets.KEY_PASSWORD }}
                run: |
                  set -euo pipefail
                  BUILD_TOOLS=${'$'}(find "${'$'}ANDROID_HOME/build-tools" -maxdepth 1 -mindepth 1 | sort -V | tail -n 1)
                  RAW_APK=${'$'}(find app/build/outputs/apk/release -name "*.apk" | head -n 1)
                  if [ -z "${'$'}RAW_APK" ]; then
                    echo "ERROR: Release APK not found"
                    exit 1
                  fi

                  if [ -n "${'$'}KEYSTORE_BASE64" ]; then
                    echo "Signing with persistent repository keystore..."
                    echo "${'$'}KEYSTORE_BASE64" | base64 --decode > release.p12
                    KS_PASS="${'$'}{KEYSTORE_PASSWORD}"
                    K_ALIAS="${'$'}{KEY_ALIAS:-release}"
                    K_PASS="${'$'}{KEY_PASSWORD:-${'$'}KEYSTORE_PASSWORD}"
                  else
                    echo "No persistent keystore secret set; generating ephemeral test keystore..."
                    KS_PASS="ephemeral123"
                    K_ALIAS="ephemeral"
                    K_PASS="ephemeral123"
                    keytool -genkeypair -v -keystore release.p12 -storetype PKCS12 \
                      -keyalg RSA -keysize 2048 -validity 365 \
                      -alias "${'$'}K_ALIAS" -storepass "${'$'}KS_PASS" -keypass "${'$'}K_PASS" \
                      -dname "CN=$appName, OU=Studio, O=Local, L=Mobile, ST=Dev, C=US"
                  fi

                  "${'$'}BUILD_TOOLS/zipalign" -p -f 4 "${'$'}RAW_APK" aligned.apk
                  "${'$'}BUILD_TOOLS/apksigner" sign \
                    --ks release.p12 \
                    --ks-key-alias "${'$'}K_ALIAS" \
                    --ks-pass "pass:${'$'}KS_PASS" \
                    --key-pass "pass:${'$'}K_PASS" \
                    --out app-release-signed.apk \
                    aligned.apk
                  "${'$'}BUILD_TOOLS/apksigner" verify --print-certs app-release-signed.apk

              - name: Upload Signed APK Artifact
                uses: actions/upload-artifact@v4
                with:
                  name: app-release-signed
                  path: app-release-signed.apk
    """.trimIndent() + "\n"

    private fun githubKeystoreWorkflow(): String = """
        name: Generate Persistent Signing Keystore

        on:
          workflow_dispatch:

        jobs:
          generate-keystore:
            runs-on: ubuntu-latest
            steps:
              - name: Generate 10,000-day PKCS12 Keystore & Save Secrets
                env:
                  GH_TOKEN: ${'$'}{{ secrets.USER_PAT }}
                run: |
                  set -euo pipefail
                  if [ -z "${'$'}GH_TOKEN" ]; then
                    echo "ERROR: USER_PAT secret is required to persist keystore secrets."
                    exit 1
                  fi

                  KS_PASS=${'$'}(openssl rand -hex 16)
                  KEY_PASS=${'$'}(openssl rand -hex 16)
                  KEY_ALIAS="release"

                  keytool -genkeypair -v \
                    -keystore persistent-release.p12 \
                    -storetype PKCS12 \
                    -keyalg RSA -keysize 2048 -validity 10000 \
                    -alias "${'$'}KEY_ALIAS" \
                    -storepass "${'$'}KS_PASS" \
                    -keypass "${'$'}KEY_PASS" \
                    -dname "CN=ApkKiln Release, OU=Android, O=Studio, L=Mobile, ST=App, C=US"

                  KS_B64=${'$'}(base64 -w 0 persistent-release.p12)

                  gh secret set KEYSTORE_BASE64 --repo "${'$'}GITHUB_REPOSITORY" --body "${'$'}KS_B64"
                  gh secret set KEYSTORE_PASSWORD --repo "${'$'}GITHUB_REPOSITORY" --body "${'$'}KS_PASS"
                  gh secret set KEY_ALIAS --repo "${'$'}GITHUB_REPOSITORY" --body "${'$'}KEY_ALIAS"
                  gh secret set KEY_PASSWORD --repo "${'$'}GITHUB_REPOSITORY" --body "${'$'}KEY_PASS"

                  # Delete temporary USER_PAT secret immediately after storing keystore secrets
                  gh secret delete USER_PAT --repo "${'$'}GITHUB_REPOSITORY" || true
                  rm -f persistent-release.p12
                  echo "Persistent PKCS12 signing keystore stored in repository secrets."
    """.trimIndent() + "\n"
}
