package com.frostysys.studio.build

import android.content.Context
import com.frostysys.studio.vfs.VirtualFileSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Engine B: On-Device Local APK Compiler (`aapt2` -> `kotlinc`/`ecj` -> `d8` -> `zipalign` -> `apksigner`).
 * Manages a persistent local PKCS12 keystore (`filesDir/keystore/local_release.p12`) and cached SDK binaries
 * under `filesDir/sdk/`, executing every stage via safe `ProcessBuilder` argument lists (no shell execution).
 */
class LocalApkBuilder(
    context: Context,
    private val vfs: VirtualFileSystem
) {
    companion object {
        private const val LOCAL_KS_ALIAS = "local_release"
        private const val LOCAL_KS_PASS = "apkkiln_local_signing"
    }

    private val appContext = context.applicationContext
    private val sdkDir = File(appContext.filesDir, "sdk").apply { mkdirs() }
    private val keystoreDir = File(appContext.filesDir, "keystore").apply { mkdirs() }
    private val localKeystoreFile = File(keystoreDir, "local_release.p12")

    fun inspectToolchain(): LocalToolchainStatus {
        val nativeLibDir = File(appContext.applicationInfo.nativeLibraryDir)
        val aapt2 = findExecutable("aapt2", "libaapt2.so", nativeLibDir)
        val kotlinc = findExecutable("kotlinc", "libkotlinc.so", nativeLibDir)
            ?: findExecutable("ecj", "libecj.so", nativeLibDir)
        val d8 = findExecutable("d8", "libd8.so", nativeLibDir)
        val zipalign = findExecutable("zipalign", "libzipalign.so", nativeLibDir)
        val apksigner = findExecutable("apksigner", "libapksigner.so", nativeLibDir)
        val androidJar = File(sdkDir, "android.jar").takeIf { it.exists() && it.length() > 0L }

        val hasKs = localKeystoreFile.exists() && localKeystoreFile.length() > 0L
        val fingerprint = if (hasKs) readKeystoreFingerprint() else "Not generated"

        return LocalToolchainStatus(
            sdkDir = sdkDir.absolutePath,
            hasAapt2 = aapt2 != null,
            hasKotlinc = kotlinc != null,
            hasD8 = d8 != null,
            hasZipalign = zipalign != null,
            hasApksigner = apksigner != null,
            hasAndroidJar = androidJar != null,
            hasLocalKeystore = hasKs,
            keystoreFingerprint = fingerprint
        )
    }

    fun ensureLocalKeystore(): Result<File> = runCatching {
        if (localKeystoreFile.exists() && localKeystoreFile.length() > 0L) {
            return@runCatching localKeystoreFile
        }
        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048, SecureRandom())
        val pair = kpg.generateKeyPair()
        val cert = generateSelfSignedX509Cert(
            subjectCn = "ApkKiln Local Release",
            publicKey = pair.public,
            privateKey = pair.private,
            validityDays = 10_000L
        )
        val ks = KeyStore.getInstance("PKCS12")
        ks.load(null, null)
        ks.setKeyEntry(LOCAL_KS_ALIAS, pair.private, LOCAL_KS_PASS.toCharArray(), arrayOf(cert))
        FileOutputStream(localKeystoreFile).use { fos ->
            ks.store(fos, LOCAL_KS_PASS.toCharArray())
        }
        localKeystoreFile
    }

    suspend fun runLocalBuild(onStateUpdate: (ApkBuildState) -> Unit) = withContext(Dispatchers.IO) {
        val logs = mutableListOf<String>()
        val steps = mutableListOf(
            BuildStepProgress("1. Resources (aapt2)", "queued"),
            BuildStepProgress("2. Compile (kotlinc / ecj)", "queued"),
            BuildStepProgress("3. Dex (d8)", "queued"),
            BuildStepProgress("4. Package & Align (zipalign)", "queued"),
            BuildStepProgress("5. Sign (apksigner)", "queued")
        )
        var state = ApkBuildState(
            mode = BuildMode.ON_DEVICE_LOCAL,
            status = BuildStatus.BUILDING,
            headline = "Starting local APK compiler...",
            steps = steps.toList()
        )

        fun emit(next: ApkBuildState) {
            state = next
            onStateUpdate(next)
        }
        fun log(line: String) {
            logs.add(line)
            emit(state.copy(logs = logs.toList()))
        }
        fun markStep(index: Int, status: String, conclusion: String? = null) {
            steps[index] = steps[index].copy(status = status, conclusion = conclusion)
            emit(state.copy(steps = steps.toList()))
        }

        try {
            val ksFile = ensureLocalKeystore().getOrThrow()
            log("Local keystore ready: ${ksFile.name}")

            val nativeLibDir = File(appContext.applicationInfo.nativeLibraryDir)
            val aapt2 = findExecutable("aapt2", "libaapt2.so", nativeLibDir)
            val kotlinc = findExecutable("kotlinc", "libkotlinc.so", nativeLibDir)
                ?: findExecutable("ecj", "libecj.so", nativeLibDir)
            val d8 = findExecutable("d8", "libd8.so", nativeLibDir)
            val zipalign = findExecutable("zipalign", "libzipalign.so", nativeLibDir)
            val apksigner = findExecutable("apksigner", "libapksigner.so", nativeLibDir)
            val androidJar = File(sdkDir, "android.jar").takeIf { it.exists() && it.length() > 0L }

            val missing = buildList {
                if (aapt2 == null) add("aapt2")
                if (kotlinc == null) add("kotlinc/ecj")
                if (d8 == null) add("d8")
                if (androidJar == null) add("android.jar")
            }

            if (missing.isNotEmpty()) {
                val msg = "Missing local SDK tools in ${sdkDir.absolutePath}: ${missing.joinToString(", ")}. Place ARM64 toolchain binaries + android.jar in that directory, or switch to GitHub Cloud Build."
                log(msg)
                markStep(0, "completed", "failure")
                emit(state.copy(status = BuildStatus.FAILED, headline = "Local SDK tools not installed", compilerErrorSummary = null))
                return@withContext
            }

            val projectDir = vfs.getActiveProjectDir()
            val workDir = File(appContext.cacheDir, "local_build_work").apply {
                deleteRecursively()
                mkdirs()
            }
            val compiledResZip = File(workDir, "res_compiled.zip")
            val resourcesAp = File(workDir, "resources.ap_")
            val genDir = File(workDir, "gen").apply { mkdirs() }
            val classesDir = File(workDir, "classes").apply { mkdirs() }
            val dexDir = File(workDir, "dex").apply { mkdirs() }
            val unsignedApk = File(workDir, "app-unsigned.apk")
            val alignedApk = File(workDir, "app-aligned.apk")
            val buildsDir = File(appContext.cacheDir, "builds").apply { mkdirs() }
            val signedApk = File(buildsDir, "${vfs.getActiveProject().name.replace(Regex("[^A-Za-z0-9_-]"), "_")}-local-signed.apk")

            // Stage 1: aapt2 compile + link
            markStep(0, "in_progress")
            val resDir = File(projectDir, "app/src/main/res")
            val manifest = File(projectDir, "app/src/main/AndroidManifest.xml")
            runTool(listOf(aapt2!!.absolutePath, "compile", "--dir", resDir.absolutePath, "-o", compiledResZip.absolutePath), workDir, ::log)
            runTool(
                listOf(
                    aapt2.absolutePath, "link",
                    "-I", androidJar!!.absolutePath,
                    "--manifest", manifest.absolutePath,
                    "--java", genDir.absolutePath,
                    "-o", resourcesAp.absolutePath,
                    compiledResZip.absolutePath
                ),
                workDir,
                ::log
            )
            markStep(0, "completed", "success")

            // Stage 2: kotlinc / ecj
            markStep(1, "in_progress")
            val srcRoot = File(projectDir, "app/src/main/java")
            val sourceFiles = (srcRoot.walkTopDown().filter { it.isFile && (it.extension == "kt" || it.extension == "java") } +
                genDir.walkTopDown().filter { it.isFile && it.extension == "java" })
                .map { it.absolutePath }
                .toList()
            val libJars = File(sdkDir, "libs").listFiles { f -> f.extension == "jar" }.orEmpty()
            val classpath = (listOf(androidJar.absolutePath) + libJars.map { it.absolutePath }).joinToString(File.pathSeparator)

            runTool(
                listOf(kotlinc!!.absolutePath, "-classpath", classpath, "-d", classesDir.absolutePath) + sourceFiles,
                workDir,
                ::log
            )
            markStep(1, "completed", "success")

            // Stage 3: d8
            markStep(2, "in_progress")
            val classFiles = classesDir.walkTopDown().filter { it.isFile && it.extension == "class" }.map { it.absolutePath }.toList()
            val preDexedLibs = File(sdkDir, "predex").listFiles { f -> f.extension == "dex" || f.extension == "jar" }.orEmpty().map { it.absolutePath }
            runTool(
                listOf(d8!!.absolutePath, "--lib", androidJar.absolutePath, "--output", dexDir.absolutePath) + classFiles + preDexedLibs,
                workDir,
                ::log
            )
            markStep(2, "completed", "success")

            // Stage 4: Package resources.ap_ + classes*.dex -> zipalign
            markStep(3, "in_progress")
            packageApk(resourcesAp, dexDir, unsignedApk)
            val apkForSigning = if (zipalign != null) {
                runTool(listOf(zipalign.absolutePath, "-p", "-f", "4", unsignedApk.absolutePath, alignedApk.absolutePath), workDir, ::log)
                alignedApk
            } else {
                unsignedApk
            }
            markStep(3, "completed", "success")

            // Stage 5: apksigner
            markStep(4, "in_progress")
            if (apksigner == null) {
                throw IllegalStateException("apksigner binary missing in ${sdkDir.absolutePath}")
            }
            runTool(
                listOf(
                    apksigner.absolutePath, "sign",
                    "--ks", ksFile.absolutePath,
                    "--ks-type", "PKCS12",
                    "--ks-key-alias", LOCAL_KS_ALIAS,
                    "--ks-pass", "pass:$LOCAL_KS_PASS",
                    "--key-pass", "pass:$LOCAL_KS_PASS",
                    "--out", signedApk.absolutePath,
                    apkForSigning.absolutePath
                ),
                workDir,
                ::log
            )
            markStep(4, "completed", "success")

            log("Signed local APK ready: ${signedApk.name} (${signedApk.length() / 1024} KB)")
            emit(
                state.copy(
                    status = BuildStatus.SUCCEEDED,
                    headline = "Local APK compiled & signed",
                    outputApkPath = signedApk.absolutePath
                )
            )
        } catch (e: Exception) {
            val errMsg = e.message ?: "Local compiler error"
            log("ERROR: $errMsg")
            val failedIdx = steps.indexOfFirst { it.status == "in_progress" }.takeIf { it >= 0 } ?: 0
            markStep(failedIdx, "completed", "failure")
            emit(
                state.copy(
                    status = BuildStatus.FAILED,
                    headline = "Local build failed",
                    compilerErrorSummary = (logs.takeLast(25) + errMsg).joinToString("\n")
                )
            )
        }
    }

    private fun runTool(command: List<String>, workDir: File, onLog: (String) -> Unit) {
        val proc = ProcessBuilder(command)
            .directory(workDir)
            .redirectErrorStream(true)
            .start()
        val outputLines = mutableListOf<String>()
        proc.inputStream.bufferedReader().useLines { seq ->
            seq.forEach { line ->
                outputLines.add(line)
                onLog(line)
            }
        }
        val exitCode = proc.waitFor()
        if (exitCode != 0) {
            val toolName = File(command.first()).name
            val tail = outputLines.takeLast(20).joinToString("\n")
            throw IllegalStateException("$toolName exited with code $exitCode:\n$tail")
        }
    }

    private fun packageApk(resourcesAp: File, dexDir: File, outApk: File) {
        ZipOutputStream(FileOutputStream(outApk)).use { zos ->
            ZipInputStream(FileInputStream(resourcesAp)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    zos.putNextEntry(ZipEntry(entry.name))
                    zis.copyTo(zos)
                    zos.closeEntry()
                    entry = zis.nextEntry
                }
            }
            dexDir.listFiles { f -> f.isFile && f.extension == "dex" }
                .orEmpty()
                .sortedBy { it.name }
                .forEach { dexFile ->
                    zos.putNextEntry(ZipEntry(dexFile.name))
                    FileInputStream(dexFile).use { it.copyTo(zos) }
                    zos.closeEntry()
                }
        }
    }

    private fun findExecutable(binName: String, soName: String, nativeLibDir: File): File? {
        val candidates = listOf(
            File(sdkDir, binName),
            File(File(sdkDir, "bin"), binName),
            File(nativeLibDir, soName)
        )
        return candidates.firstOrNull { it.exists() && it.canExecute() }
    }

    private fun readKeystoreFingerprint(): String {
        return runCatching {
            val ks = KeyStore.getInstance("PKCS12")
            FileInputStream(localKeystoreFile).use { ks.load(it, LOCAL_KS_PASS.toCharArray()) }
            val cert = ks.getCertificate(LOCAL_KS_ALIAS) ?: return@runCatching "Unknown"
            val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
            digest.take(8).joinToString(":") { "%02X".format(it) } + "..."
        }.getOrDefault("Unavailable")
    }

    // ── Pure-Kotlin Self-Signed X.509 v3 DER Certificate Generator ────────────

    private fun generateSelfSignedX509Cert(
        subjectCn: String,
        publicKey: PublicKey,
        privateKey: PrivateKey,
        validityDays: Long
    ): X509Certificate {
        val now = Date()
        val expiry = Date(now.time + validityDays * 86_400_000L)
        val serial = BigInteger(64, SecureRandom()).abs().max(BigInteger.ONE)

        val sigAlgId = derSeq(derOid(intArrayOf(1, 2, 840, 113549, 1, 1, 11)), derNull()) // sha256WithRSAEncryption
        val name = derSeq(
            derSet(
                derSeq(
                    derOid(intArrayOf(2, 5, 4, 3)), // CN
                    derUtf8(subjectCn)
                )
            )
        )
        val validity = derSeq(derTime(now), derTime(expiry))
        val version = derExplicit(0, derInt(BigInteger.TWO)) // v3

        val tbs = derSeq(
            version,
            derInt(serial),
            sigAlgId,
            name,
            validity,
            name,
            publicKey.encoded
        )

        val signer = Signature.getInstance("SHA256withRSA")
        signer.initSign(privateKey)
        signer.update(tbs)
        val sigBytes = signer.sign()

        val certDer = derSeq(tbs, sigAlgId, derBitString(sigBytes))
        return CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(certDer)) as X509Certificate
    }

    private fun derSeq(vararg items: ByteArray): ByteArray = derWrap(0x30, concat(*items))
    private fun derSet(vararg items: ByteArray): ByteArray = derWrap(0x31, concat(*items))
    private fun derExplicit(tagNum: Int, inner: ByteArray): ByteArray = derWrap(0xA0 or tagNum, inner)
    private fun derNull(): ByteArray = byteArrayOf(0x05, 0x00)
    private fun derInt(v: BigInteger): ByteArray = derWrap(0x02, v.toByteArray())
    private fun derUtf8(s: String): ByteArray = derWrap(0x0C, s.toByteArray(Charsets.UTF_8))

    private fun derBitString(bytes: ByteArray): ByteArray {
        val content = ByteArray(bytes.size + 1)
        content[0] = 0
        System.arraycopy(bytes, 0, content, 1, bytes.size)
        return derWrap(0x03, content)
    }

    private fun derTime(date: Date): ByteArray {
        val sdf = SimpleDateFormat("yyyyMMddHHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return derWrap(0x18, sdf.format(date).toByteArray(Charsets.US_ASCII)) // GeneralizedTime
    }

    private fun derOid(arcs: IntArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(arcs[0] * 40 + arcs[1])
        for (i in 2 until arcs.size) {
            var v = arcs[i]
            val stack = IntArray(8)
            var len = 0
            stack[len++] = v and 0x7F
            v = v ushr 7
            while (v > 0) {
                stack[len++] = (v and 0x7F) or 0x80
                v = v ushr 7
            }
            for (j in len - 1 downTo 0) out.write(stack[j])
        }
        return derWrap(0x06, out.toByteArray())
    }

    private fun derWrap(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        val len = content.size
        when {
            len < 128 -> out.write(len)
            len < 256 -> {
                out.write(0x81)
                out.write(len)
            }
            len < 65536 -> {
                out.write(0x82)
                out.write((len ushr 8) and 0xFF)
                out.write(len and 0xFF)
            }
            else -> {
                out.write(0x83)
                out.write((len ushr 16) and 0xFF)
                out.write((len ushr 8) and 0xFF)
                out.write(len and 0xFF)
            }
        }
        out.write(content)
        return out.toByteArray()
    }

    private fun concat(vararg arrays: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        arrays.forEach { out.write(it) }
        return out.toByteArray()
    }
}
