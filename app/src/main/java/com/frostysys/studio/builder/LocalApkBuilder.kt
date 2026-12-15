package com.frostysys.studio.builder

import android.content.Context
import com.frostysys.studio.vfs.VirtualFileSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class LocalToolchainStatus(
    val sdkDir: String,
    val hasAapt2: Boolean,
    val hasKotlinc: Boolean,
    val hasD8: Boolean,
    val hasZipalign: Boolean,
    val hasApksigner: Boolean,
    val hasAndroidJar: Boolean,
    val hasLocalKeystore: Boolean,
    val keystoreFingerprint: String
)

class LocalApkBuilder(
    private val context: Context,
    private val vfs: VirtualFileSystem
) {
    private val sdkRoot: File
        get() = File(context.filesDir, "android-sdk").apply { mkdirs() }

    private val keystoreFile: File
        get() = File(File(context.filesDir, "keystore").apply { mkdirs() }, "local_release.p12")

    fun inspectToolchain(): LocalToolchainStatus {
        val binDir = File(sdkRoot, "bin")
        val hasAapt2 = findExecutable(binDir, "aapt2") != null
        val hasKotlinc = findExecutable(binDir, "kotlinc") != null || findExecutable(binDir, "ecj") != null
        val hasD8 = findExecutable(binDir, "d8") != null
        val hasZipalign = findExecutable(binDir, "zipalign") != null
        val hasApksigner = findExecutable(binDir, "apksigner") != null
        val hasAndroidJar = File(sdkRoot, "platforms/android.jar").exists() || File(sdkRoot, "android.jar").exists()
        val hasKey = keystoreFile.exists()
        val fingerprint = if (hasKey) readKeystoreFingerprint() else "Not initialized"
        return LocalToolchainStatus(
            sdkDir = sdkRoot.absolutePath,
            hasAapt2 = hasAapt2,
            hasKotlinc = hasKotlinc,
            hasD8 = hasD8,
            hasZipalign = hasZipalign,
            hasApksigner = hasApksigner,
            hasAndroidJar = hasAndroidJar,
            hasLocalKeystore = hasKey,
            keystoreFingerprint = fingerprint
        )
    }

    fun ensureLocalKeystore(): Result<File> = runCatching {
        if (keystoreFile.exists() && keystoreFile.length() > 0L) return@runCatching keystoreFile

        val kpg = KeyPairGenerator.getInstance("RSA")
        kpg.initialize(2048)
        val keyPair = kpg.generateKeyPair()
        val cert = generateSelfSignedX509Cert(keyPair.public, keyPair.private)

        val ks = KeyStore.getInstance("PKCS12")
        ks.load(null, null)
        ks.setKeyEntry(KEY_ALIAS, keyPair.private, KEY_PASS.toCharArray(), arrayOf(cert))
        FileOutputStream(keystoreFile).use { fos ->
            ks.store(fos, KEY_PASS.toCharArray())
        }
        keystoreFile
    }

    suspend fun runLocalBuild(onUpdate: (ApkBuildState) -> Unit) = withContext(Dispatchers.IO) {
        val logs = mutableListOf<String>()
        var state = ApkBuildState(
            mode = BuildMode.ON_DEVICE_LOCAL,
            status = BuildStatus.BUILDING,
            headline = "Inspecting local Android toolchain..."
        )
        fun emit(next: ApkBuildState) {
            state = next
            onUpdate(state)
        }
        fun log(msg: String) {
            logs.add(msg)
            emit(state.copy(logs = logs.toList()))
        }

        try {
            val keystore = ensureLocalKeystore().getOrThrow()
            log("Signing keystore ready: ${keystore.name}")

            val tc = inspectToolchain()
            val missing = buildList {
                if (!tc.hasAapt2) add("aapt2")
                if (!tc.hasKotlinc) add("kotlinc/ecj")
                if (!tc.hasD8) add("d8")
                if (!tc.hasZipalign) add("zipalign")
                if (!tc.hasApksigner) add("apksigner")
                if (!tc.hasAndroidJar) add("android.jar")
            }
            if (missing.isNotEmpty()) {
                val msg = "Missing local tools in ${sdkRoot.absolutePath}/bin: ${missing.joinToString(", ")}. Switch to Cloud Build or install local toolchain binaries."
                log(msg)
                emit(
                    state.copy(
                        status = BuildStatus.FAILED,
                        headline = "Local toolchain incomplete",
                        compilerErrorSummary = msg
                    )
                )
                return@withContext
            }

            val binDir = File(sdkRoot, "bin")
            val aapt2 = findExecutable(binDir, "aapt2")!!
            val kotlinc = findExecutable(binDir, "kotlinc") ?: findExecutable(binDir, "ecj")!!
            val d8 = findExecutable(binDir, "d8")!!
            val zipalign = findExecutable(binDir, "zipalign")!!
            val apksigner = findExecutable(binDir, "apksigner")!!
            val androidJar = File(sdkRoot, "platforms/android.jar").takeIf { it.exists() }
                ?: File(sdkRoot, "android.jar")

            val workDir = File(context.cacheDir, "local_build_${System.currentTimeMillis()}").apply { mkdirs() }
            val projectRoot = vfs.getActiveProjectDir()
            val resDir = File(projectRoot, "app/src/main/res")
            val manifestFile = File(projectRoot, "app/src/main/AndroidManifest.xml")
            val resZip = File(workDir, "res.zip")
            val unalignedApk = File(workDir, "unaligned.apk")
            val alignedApk = File(workDir, "aligned.apk")
            val outApkDir = File(context.cacheDir, "built_apks").apply { mkdirs() }
            val signedApk = File(outApkDir, "${vfs.getActiveProject().name.replace(Regex("[^A-Za-z0-9._-]"), "_")}-local.apk")
            val classesDir = File(workDir, "classes").apply { mkdirs() }
            val dexDir = File(workDir, "dex").apply { mkdirs() }

            val steps = mutableListOf(
                BuildStepProgress("Compile resources (aapt2)", "in_progress"),
                BuildStepProgress("Compile Kotlin/Java", "queued"),
                BuildStepProgress("Dex bytecode (d8)", "queued"),
                BuildStepProgress("Align & Sign APK", "queued")
            )
            emit(state.copy(steps = steps.toList(), headline = "Compiling resources (aapt2)..."))

            runProcess(listOf(aapt2.absolutePath, "compile", "--dir", resDir.absolutePath, "-o", resZip.absolutePath), workDir, ::log)
            runProcess(
                listOf(
                    aapt2.absolutePath, "link",
                    "-o", unalignedApk.absolutePath,
                    "-I", androidJar.absolutePath,
                    "--manifest", manifestFile.absolutePath,
                    resZip.absolutePath
                ),
                workDir,
                ::log
            )
            steps[0] = steps[0].copy(status = "completed", conclusion = "success")
            steps[1] = steps[1].copy(status = "in_progress")
            emit(state.copy(steps = steps.toList(), headline = "Compiling Kotlin sources..."))

            val sourceFiles = File(projectRoot, "app/src/main/java")
                .walkTopDown()
                .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
                .map { it.absolutePath }
                .toList()
            require(sourceFiles.isNotEmpty()) { "No Kotlin/Java source files found in workspace." }

            runProcess(
                listOf(kotlinc.absolutePath, "-cp", androidJar.absolutePath, "-d", classesDir.absolutePath) + sourceFiles,
                workDir,
                ::log
            )
            steps[1] = steps[1].copy(status = "completed", conclusion = "success")
            steps[2] = steps[2].copy(status = "in_progress")
            emit(state.copy(steps = steps.toList(), headline = "Dexing bytecode (d8)..."))

            val classFiles = classesDir.walkTopDown().filter { it.isFile && it.extension == "class" }.map { it.absolutePath }.toList()
            runProcess(
                listOf(d8.absolutePath, "--lib", androidJar.absolutePath, "--output", dexDir.absolutePath) + classFiles,
                workDir,
                ::log
            )
            steps[2] = steps[2].copy(status = "completed", conclusion = "success")
            steps[3] = steps[3].copy(status = "in_progress")
            emit(state.copy(steps = steps.toList(), headline = "Aligning & signing APK..."))

            runProcess(listOf(zipalign.absolutePath, "-p", "-f", "4", unalignedApk.absolutePath, alignedApk.absolutePath), workDir, ::log)
            runProcess(
                listOf(
                    apksigner.absolutePath, "sign",
                    "--ks", keystore.absolutePath,
                    "--ks-type", "PKCS12",
                    "--ks-key-alias", KEY_ALIAS,
                    "--ks-pass", "pass:$KEY_PASS",
                    "--key-pass", "pass:$KEY_PASS",
                    "--out", signedApk.absolutePath,
                    alignedApk.absolutePath
                ),
                workDir,
                ::log
            )
            steps[3] = steps[3].copy(status = "completed", conclusion = "success")
            emit(
                state.copy(
                    status = BuildStatus.SUCCEEDED,
                    headline = "Local signed APK ready",
                    steps = steps.toList(),
                    outputApkPath = signedApk.absolutePath,
                    compilerErrorSummary = null
                )
            )
        } catch (e: Exception) {
            val msg = e.message ?: e.javaClass.simpleName
            log("Local build error: $msg")
            emit(
                state.copy(
                    status = BuildStatus.FAILED,
                    headline = "Local build failed",
                    compilerErrorSummary = msg
                )
            )
        }
    }

    private fun runProcess(args: List<String>, workDir: File, onLog: (String) -> Unit) {
        val proc = ProcessBuilder(args)
            .directory(workDir)
            .redirectErrorStream(true)
            .start()
        val output = proc.inputStream.bufferedReader().readText()
        val exitCode = proc.waitFor()
        output.lines().filter { it.isNotBlank() }.takeLast(20).forEach(onLog)
        if (exitCode != 0) {
            error("Command ${args.first().substringAfterLast('/')} failed (exit $exitCode):\n${output.takeLast(1200)}")
        }
    }

    private fun findExecutable(binDir: File, name: String): File? {
        val local = File(binDir, name)
        if (local.exists() && local.canExecute()) return local
        val pathEnv = System.getenv("PATH").orEmpty().split(":")
        for (dir in pathEnv) {
            if (dir.isBlank()) continue
            val candidate = File(dir, name)
            if (candidate.exists() && candidate.canExecute()) return candidate
        }
        return null
    }

    private fun readKeystoreFingerprint(): String = runCatching {
        val ks = KeyStore.getInstance("PKCS12")
        keystoreFile.inputStream().use { ks.load(it, KEY_PASS.toCharArray()) }
        val cert = ks.getCertificate(KEY_ALIAS) ?: return@runCatching "PKCS12 Ready"
        val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        digest.take(6).joinToString(":") { "%02X".format(it) }
    }.getOrDefault("PKCS12 Ready")

    private fun generateSelfSignedX509Cert(publicKey: PublicKey, privateKey: PrivateKey): X509Certificate {
        val now = System.currentTimeMillis()
        val notBefore = Date(now - 86_400_000L)
        val notAfter = Date(now + 10L * 365L * 86_400_000L)
        val serial = BigInteger.valueOf(now and 0x7FFFFFFFFFFFFFFFL)

        val sha256WithRsaAlg = derSequence(
            derOid(intArrayOf(1, 2, 840, 113549, 1, 1, 11)),
            byteArrayOf(0x05, 0x00)
        )
        val dn = derSequence(
            derSet(
                derSequence(
                    derOid(intArrayOf(2, 5, 4, 3)),
                    derUtf8("ApkKiln Local Debug")
                )
            )
        )
        val validity = derSequence(derUtcTime(notBefore), derUtcTime(notAfter))
        val tbsCert = derSequence(
            derExplicit(0, derInteger(BigInteger.valueOf(2))),
            derInteger(serial),
            sha256WithRsaAlg,
            dn,
            validity,
            dn,
            publicKey.encoded
        )

        val sig = Signature.getInstance("SHA256withRSA")
        sig.initSign(privateKey)
        sig.update(tbsCert)
        val sigBytes = sig.sign()

        val certDer = derSequence(tbsCert, sha256WithRsaAlg, derBitString(sigBytes))
        val cf = CertificateFactory.getInstance("X.509")
        return cf.generateCertificate(certDer.inputStream()) as X509Certificate
    }

    private fun derSequence(vararg parts: ByteArray): ByteArray = derTag(0x30, concat(*parts))
    private fun derSet(vararg parts: ByteArray): ByteArray = derTag(0x31, concat(*parts))
    private fun derExplicit(tagNum: Int, content: ByteArray): ByteArray = derTag(0xA0 or tagNum, content)
    private fun derInteger(v: BigInteger): ByteArray = derTag(0x02, v.toByteArray())
    private fun derUtf8(s: String): ByteArray = derTag(0x0C, s.toByteArray(Charsets.UTF_8))

    private fun derBitString(bytes: ByteArray): ByteArray {
        val content = ByteArray(bytes.size + 1)
        System.arraycopy(bytes, 0, content, 1, bytes.size)
        return derTag(0x03, content)
    }

    private fun derUtcTime(date: Date): ByteArray {
        val fmt = SimpleDateFormat("yyMMddHHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return derTag(0x17, fmt.format(date).toByteArray(Charsets.US_ASCII))
    }

    private fun derOid(arcs: IntArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(arcs[0] * 40 + arcs[1])
        for (i in 2 until arcs.size) {
            var v = arcs[i]
            val stack = IntArray(8)
            var idx = 0
            stack[idx++] = v and 0x7F
            v = v ushr 7
            while (v > 0) {
                stack[idx++] = (v and 0x7F) or 0x80
                v = v ushr 7
            }
            for (j in idx - 1 downTo 0) out.write(stack[j])
        }
        return derTag(0x06, out.toByteArray())
    }

    private fun derTag(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        val len = content.size
        when {
            len < 128 -> out.write(len)
            len < 256 -> {
                out.write(0x81)
                out.write(len)
            }
            else -> {
                out.write(0x82)
                out.write((len ushr 8) and 0xFF)
                out.write(len and 0xFF)
            }
        }
        out.write(content)
        return out.toByteArray()
    }

    private fun concat(vararg parts: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        for (p in parts) out.write(p)
        return out.toByteArray()
    }

    companion object {
        private const val KEY_ALIAS = "apkkiln_local"
        private const val KEY_PASS = "apkkiln-local-store"
    }
}
