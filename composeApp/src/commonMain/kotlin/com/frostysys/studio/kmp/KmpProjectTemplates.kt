package com.frostysys.studio.kmp

object KmpProjectTemplates {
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
            "app/build.gradle.kts" to appBuildGradle(packageName),
            "app/src/main/AndroidManifest.xml" to androidManifest(),
            "app/src/main/res/values/strings.xml" to stringsXml(safeAppName),
            "app/src/main/res/values/themes.xml" to themesXml(),
            "app/src/main/java/$packagePath/MainActivity.kt" to mainActivityKt(packageName),
            "app/src/main/java/$packagePath/ui/theme/Theme.kt" to themeKt(packageName),
            "app/src/main/java/$packagePath/ui/MainScreen.kt" to mainScreenKt(packageName, safeAppName),
            ".github/workflows/build.yml" to githubBuildWorkflow(safeAppName),
            ".github/workflows/generate-keystore.yml" to githubKeystoreWorkflow()
        )
    }

    private fun rootBuildGradle(): String = """
        plugins {
            id("com.android.application") version "8.7.3" apply false
            id("org.jetbrains.kotlin.android") version "2.1.0" apply false
            id("org.jetbrains.kotlin.plugin.compose") version "2.1.0" apply false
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
            implementation(platform("androidx.compose:compose-bom:2025.02.00"))
            implementation("androidx.core:core-ktx:1.15.0")
            implementation("androidx.activity:activity-compose:1.10.0")
            implementation("androidx.compose.ui:ui")
            implementation("androidx.compose.ui:ui-graphics")
            implementation("androidx.compose.ui:ui-tooling-preview")
            implementation("androidx.compose.material3:material3:1.3.1")
            implementation("androidx.compose.material:material-icons-extended")
        }
    """.trimIndent() + "\n"

    private fun androidManifest(): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <manifest xmlns:android="http://schemas.android.com/apk/res/android">
            <application
                android:allowBackup="true"
                android:label="@string/app_name"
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
        <resources>
            <string name="app_name">$appName</string>
        </resources>
    """.trimIndent() + "\n"

    private fun themesXml(): String = """
        <resources>
            <style name="Theme.App" parent="android:Theme.Material.NoActionBar" />
        </resources>
    """.trimIndent() + "\n"

    private fun mainActivityKt(packageName: String): String = """
        package $packageName

        import android.os.Bundle
        import androidx.activity.ComponentActivity
        import androidx.activity.compose.setContent
        import androidx.activity.enableEdgeToEdge
        import $packageName.ui.MainScreen
        import $packageName.ui.theme.AppTheme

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
        package $packageName.ui.theme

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
            primary = Color(0xFFB3C5FF),
            onPrimary = Color(0xFF0E2672),
            primaryContainer = Color(0xFF283F8C),
            onPrimaryContainer = Color(0xFFDBE2FF),
            secondary = Color(0xFF6FE0C2),
            background = Color(0xFF0E111A),
            surface = Color(0xFF141824)
        )

        private val ExpressiveLightScheme = lightColorScheme(
            primary = Color(0xFF3954B0),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDBE2FF),
            onPrimaryContainer = Color(0xFF031963),
            secondary = Color(0xFF006B56),
            background = Color(0xFFF8F9FF),
            surface = Color(0xFFF2F4FC)
        )

        @Composable
        fun AppTheme(
            darkTheme: Boolean = isSystemInDarkTheme(),
            content: @Composable () -> Unit
        ) {
            val context = LocalContext.current
            val colorScheme = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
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
        import androidx.compose.material.icons.rounded.AutoAwesome
        import androidx.compose.material3.Button
        import androidx.compose.material3.ElevatedCard
        import androidx.compose.material3.ExperimentalMaterial3Api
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
        import androidx.compose.ui.Modifier
        import androidx.compose.ui.draw.scale
        import androidx.compose.ui.unit.dp

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun MainScreen() {
            var count by remember { mutableIntStateOf(0) }
            val scale by animateFloatAsState(
                targetValue = if (count % 2 == 0) 1f else 1.03f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "card_bounce"
            )

            Scaffold(
                topBar = {
                    LargeTopAppBar(title = { Text("$appName") })
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ElevatedCard(
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .scale(scale)
                    ) {
                        Column(modifier = Modifier.padding(22.dp)) {
                            Text(
                                text = "Material 3 Expressive Ready",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Built with ApkKiln Studio · Taps: ${'$'}count",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { count++ },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                        Text("  Interactive Action (${'$'}count)")
                    }
                }
            }
        }
    """.trimIndent() + "\n"

    fun githubBuildWorkflow(appName: String): String = """
        name: Build Signed Android APK

        on:
          push:
            branches: [ "main" ]
          workflow_dispatch:

        jobs:
          build-apk:
            runs-on: ubuntu-latest
            steps:
              - uses: actions/checkout@v4
              - uses: actions/setup-java@v4
                with:
                  java-version: '17'
                  distribution: 'temurin'
              - name: Setup Gradle
                uses: gradle/actions/setup-gradle@v4
                with:
                  gradle-version: '8.10.2'
              - name: Build Release APK
                run: gradle assembleRelease --stacktrace
              - name: Sign & Align APK
                env:
                  KEYSTORE_BASE64: ${'$'}{{ secrets.KEYSTORE_BASE64 }}
                  STORE_PASSWORD: ${'$'}{{ secrets.STORE_PASSWORD }}
                  KEY_PASSWORD: ${'$'}{{ secrets.KEY_PASSWORD }}
                run: |
                  RAW_APK=${'$'}(find app/build/outputs/apk/release -name "*.apk" | head -n 1)
                  BUILD_TOOLS=${'$'}(find "${'$'}ANDROID_HOME/build-tools" -maxdepth 1 -mindepth 1 | sort -V | tail -n 1)
                  if [ -n "${'$'}KEYSTORE_BASE64" ] && [ -n "${'$'}STORE_PASSWORD" ]; then
                    echo "${'$'}KEYSTORE_BASE64" | tr -d '[:space:]' | base64 --decode > release.jks
                    KEY_PASS="${'$'}{KEY_PASSWORD:-${'$'}STORE_PASSWORD}"
                  else
                    keytool -genkeypair -v -keystore release.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000 -storepass android -keypass android -dname "CN=$appName, O=ApkKilnStudio, C=US"
                    STORE_PASSWORD="android"
                    KEY_PASS="android"
                  fi
                  "${'$'}BUILD_TOOLS/zipalign" -p -f 4 "${'$'}RAW_APK" aligned.apk
                  "${'$'}BUILD_TOOLS/apksigner" sign --ks release.jks --ks-key-alias upload --ks-pass "pass:${'$'}STORE_PASSWORD" --key-pass "pass:${'$'}KEY_PASS" --out app-release-signed.apk aligned.apk
              - uses: actions/upload-artifact@v4
                with:
                  name: apkkiln-signed-apk
                  path: app-release-signed.apk
    """.trimIndent() + "\n"

    fun githubKeystoreWorkflow(): String = """
        name: Generate Persistent Signing Keystore

        on:
          workflow_dispatch:

        jobs:
          generate-keystore:
            runs-on: ubuntu-latest
            steps:
              - name: Generate Upload Keystore & Save Repo Secrets
                env:
                  GH_TOKEN: ${'$'}{{ secrets.USER_PAT }}
                run: |
                  PASS=${'$'}(openssl rand -hex 16)
                  keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000 -storepass "${'$'}PASS" -keypass "${'$'}PASS" -dname "CN=ApkKilnStudio, O=ApkKiln, C=US"
                  B64=${'$'}(base64 -w 0 upload.jks)
                  gh secret set KEYSTORE_BASE64 --body "${'$'}B64" --repo "${'$'}{{ github.repository }}"
                  gh secret set STORE_PASSWORD --body "${'$'}PASS" --repo "${'$'}{{ github.repository }}"
                  gh secret set KEY_PASSWORD --body "${'$'}PASS" --repo "${'$'}{{ github.repository }}"
                  rm -f upload.jks
    """.trimIndent() + "\n"
}
