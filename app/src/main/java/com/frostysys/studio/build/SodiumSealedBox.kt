package com.frostysys.studio.build

import android.util.Base64
import java.math.BigInteger
import java.security.SecureRandom

/**
 * Pure-Kotlin LibSodium `crypto_box_seal` implementation (X25519 + Blake2b-192 + HSalsa20 + XSalsa20-Poly1305)
 * used to encrypt GitHub Actions secrets (`USER_PAT`) against a repository's public key with zero JNI bloat.
 */
object SodiumSealedBox {
    private val P = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19))
    private val A24 = BigInteger.valueOf(121665)

    fun sealBase64(plainText: String, recipientPublicKeyBase64: String): String {
        val recipientPk = Base64.decode(recipientPublicKeyBase64.trim(), Base64.DEFAULT)
        require(recipientPk.size == 32) { "Invalid LibSodium public key length: ${recipientPk.size}" }
        val sealed = seal(plainText.toByteArray(Charsets.UTF_8), recipientPk)
        return Base64.encodeToString(sealed, Base64.NO_WRAP)
    }

    fun seal(message: ByteArray, recipientPk: ByteArray): ByteArray {
        val ephSk = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val basePoint = ByteArray(32).also { it[0] = 9 }
        val ephPk = x25519(ephSk, basePoint)
        val sharedPoint = x25519(ephSk, recipientPk)
        val sharedKey = hsalsa20(sharedPoint, ByteArray(16))
        val nonce = blake2b(ephPk + recipientPk, 24)
        val boxed = xsalsa20Poly1305Encrypt(sharedKey, nonce, message)
        return ephPk + boxed
    }

    // ── RFC 7748 X25519 ───────────────────────────────────────────────────────

    private fun x25519(scalar: ByteArray, uBytes: ByteArray): ByteArray {
        val k = scalar.copyOf()
        k[0] = (k[0].toInt() and 248).toByte()
        k[31] = ((k[31].toInt() and 127) or 64).toByte()
        val uCopy = uBytes.copyOf()
        uCopy[31] = (uCopy[31].toInt() and 127).toByte()

        val u = fromLittleEndian(uCopy).mod(P)
        var x2 = BigInteger.ONE
        var z2 = BigInteger.ZERO
        var x3 = u
        var z3 = BigInteger.ONE
        var swap = 0

        for (t in 254 downTo 0) {
            val kt = (k[t / 8].toInt() ushr (t % 8)) and 1
            swap = swap xor kt
            if (swap != 0) {
                val tx = x2; x2 = x3; x3 = tx
                val tz = z2; z2 = z3; z3 = tz
            }
            swap = kt

            val a = x2.add(z2).mod(P)
            val aa = a.multiply(a).mod(P)
            val b = x2.subtract(z2).mod(P)
            val bb = b.multiply(b).mod(P)
            val e = aa.subtract(bb).mod(P)
            val c = x3.add(z3).mod(P)
            val d = x3.subtract(z3).mod(P)
            val da = d.multiply(a).mod(P)
            val cb = c.multiply(b).mod(P)
            val x3Next = da.add(cb).mod(P)
            x3 = x3Next.multiply(x3Next).mod(P)
            val z3Diff = da.subtract(cb).mod(P)
            z3 = u.multiply(z3Diff.multiply(z3Diff).mod(P)).mod(P)
            x2 = aa.multiply(bb).mod(P)
            z2 = e.multiply(aa.add(A24.multiply(e)).mod(P)).mod(P)
        }
        if (swap != 0) {
            val tx = x2; x2 = x3; x3 = tx
            val tz = z2; z2 = z3; z3 = tz
        }
        val res = x2.multiply(z2.modPow(P.subtract(BigInteger.TWO), P)).mod(P)
        return toLittleEndian32(res)
    }

    private fun fromLittleEndian(bytes: ByteArray): BigInteger {
        val rev = ByteArray(bytes.size + 1)
        for (i in bytes.indices) rev[bytes.size - i] = bytes[i]
        return BigInteger(rev)
    }

    private fun toLittleEndian32(value: BigInteger): ByteArray {
        val be = value.toByteArray()
        val out = ByteArray(32)
        var srcIdx = be.lastIndex
        var dstIdx = 0
        while (srcIdx >= 0 && dstIdx < 32) {
            out[dstIdx++] = be[srcIdx--]
        }
        return out
    }

    // ── HSalsa20 / XSalsa20 / Poly1305 ────────────────────────────────────────

    private fun rotl32(v: Int, c: Int): Int = (v shl c) or (v ushr (32 - c))

    private fun loadLE32(b: ByteArray, off: Int): Int =
        (b[off].toInt() and 0xFF) or
            ((b[off + 1].toInt() and 0xFF) shl 8) or
            ((b[off + 2].toInt() and 0xFF) shl 16) or
            ((b[off + 3].toInt() and 0xFF) shl 24)

    private fun storeLE32(out: ByteArray, off: Int, v: Int) {
        out[off] = (v and 0xFF).toByte()
        out[off + 1] = ((v ushr 8) and 0xFF).toByte()
        out[off + 2] = ((v ushr 16) and 0xFF).toByte()
        out[off + 3] = ((v ushr 24) and 0xFF).toByte()
    }

    private fun salsa20Core(state: IntArray, addInput: Boolean): IntArray {
        val x = state.copyOf()
        repeat(10) {
            x[4] = x[4] xor rotl32(x[0] + x[12], 7)
            x[8] = x[8] xor rotl32(x[4] + x[0], 9)
            x[12] = x[12] xor rotl32(x[8] + x[4], 13)
            x[0] = x[0] xor rotl32(x[12] + x[8], 18)

            x[9] = x[9] xor rotl32(x[5] + x[1], 7)
            x[13] = x[13] xor rotl32(x[9] + x[5], 9)
            x[1] = x[1] xor rotl32(x[13] + x[9], 13)
            x[5] = x[5] xor rotl32(x[1] + x[13], 18)

            x[14] = x[14] xor rotl32(x[10] + x[6], 7)
            x[2] = x[2] xor rotl32(x[14] + x[10], 9)
            x[6] = x[6] xor rotl32(x[2] + x[14], 13)
            x[10] = x[10] xor rotl32(x[6] + x[2], 18)

            x[3] = x[3] xor rotl32(x[15] + x[11], 7)
            x[7] = x[7] xor rotl32(x[3] + x[15], 9)
            x[11] = x[11] xor rotl32(x[7] + x[3], 13)
            x[15] = x[15] xor rotl32(x[11] + x[7], 18)

            x[1] = x[1] xor rotl32(x[0] + x[3], 7)
            x[2] = x[2] xor rotl32(x[1] + x[0], 9)
            x[3] = x[3] xor rotl32(x[2] + x[1], 13)
            x[0] = x[0] xor rotl32(x[3] + x[2], 18)

            x[6] = x[6] xor rotl32(x[5] + x[4], 7)
            x[7] = x[7] xor rotl32(x[6] + x[5], 9)
            x[4] = x[4] xor rotl32(x[7] + x[6], 13)
            x[5] = x[5] xor rotl32(x[4] + x[7], 18)

            x[11] = x[11] xor rotl32(x[10] + x[9], 7)
            x[8] = x[8] xor rotl32(x[11] + x[10], 9)
            x[9] = x[9] xor rotl32(x[8] + x[11], 13)
            x[10] = x[10] xor rotl32(x[9] + x[8], 18)

            x[12] = x[12] xor rotl32(x[15] + x[14], 7)
            x[13] = x[13] xor rotl32(x[12] + x[15], 9)
            x[14] = x[14] xor rotl32(x[13] + x[12], 13)
            x[15] = x[15] xor rotl32(x[14] + x[13], 18)
        }
        if (addInput) {
            for (i in 0 until 16) x[i] += state[i]
        }
        return x
    }

    private fun hsalsa20(key: ByteArray, input16: ByteArray): ByteArray {
        val s = intArrayOf(
            0x61707865, loadLE32(key, 0), loadLE32(key, 4), loadLE32(key, 8),
            loadLE32(key, 12), 0x3320646e, loadLE32(input16, 0), loadLE32(input16, 4),
            loadLE32(input16, 8), loadLE32(input16, 12), 0x79622d32, loadLE32(key, 16),
            loadLE32(key, 20), loadLE32(key, 24), loadLE32(key, 28), 0x6b206574
        )
        val x = salsa20Core(s, addInput = false)
        val out = ByteArray(32)
        storeLE32(out, 0, x[0]); storeLE32(out, 4, x[5]); storeLE32(out, 8, x[10]); storeLE32(out, 12, x[15])
        storeLE32(out, 16, x[6]); storeLE32(out, 20, x[7]); storeLE32(out, 24, x[8]); storeLE32(out, 28, x[9])
        return out
    }

    private fun salsa20Xor(key: ByteArray, nonce8: ByteArray, input: ByteArray): ByteArray {
        val out = ByteArray(input.size)
        var counter = 0L
        var offset = 0
        while (offset < input.size) {
            val s = intArrayOf(
                0x61707865, loadLE32(key, 0), loadLE32(key, 4), loadLE32(key, 8),
                loadLE32(key, 12), 0x3320646e, loadLE32(nonce8, 0), loadLE32(nonce8, 4),
                (counter and 0xFFFFFFFFL).toInt(), (counter ushr 32).toInt(), 0x79622d32, loadLE32(key, 16),
                loadLE32(key, 20), loadLE32(key, 24), loadLE32(key, 28), 0x6b206574
            )
            val block = salsa20Core(s, addInput = true)
            val blockBytes = ByteArray(64)
            for (i in 0 until 16) storeLE32(blockBytes, i * 4, block[i])
            val len = minOf(64, input.size - offset)
            for (i in 0 until len) out[offset + i] = (input[offset + i].toInt() xor blockBytes[i].toInt()).toByte()
            offset += len
            counter++
        }
        return out
    }

    private fun xsalsa20Poly1305Encrypt(key: ByteArray, nonce24: ByteArray, plaintext: ByteArray): ByteArray {
        val subKey = hsalsa20(key, nonce24.copyOfRange(0, 16))
        val nonce8 = nonce24.copyOfRange(16, 24)
        val padded = ByteArray(32 + plaintext.size)
        System.arraycopy(plaintext, 0, padded, 32, plaintext.size)
        val stream = salsa20Xor(subKey, nonce8, padded)
        val polyKey = stream.copyOfRange(0, 32)
        val ciphertext = stream.copyOfRange(32, stream.size)
        val mac = poly1305Mac(polyKey, ciphertext)
        return mac + ciphertext
    }

    private fun poly1305Mac(key32: ByteArray, msg: ByteArray): ByteArray {
        val rBytes = key32.copyOfRange(0, 16)
        rBytes[3] = (rBytes[3].toInt() and 15).toByte()
        rBytes[7] = (rBytes[7].toInt() and 15).toByte()
        rBytes[11] = (rBytes[11].toInt() and 15).toByte()
        rBytes[15] = (rBytes[15].toInt() and 15).toByte()
        rBytes[4] = (rBytes[4].toInt() and 252).toByte()
        rBytes[8] = (rBytes[8].toInt() and 252).toByte()
        rBytes[12] = (rBytes[12].toInt() and 252).toByte()

        val r = fromLittleEndian(rBytes)
        val s = fromLittleEndian(key32.copyOfRange(16, 32))
        val p = BigInteger.ONE.shiftLeft(130).subtract(BigInteger.valueOf(5))
        var acc = BigInteger.ZERO

        var off = 0
        while (off < msg.size) {
            val chunkLen = minOf(16, msg.size - off)
            val block = ByteArray(chunkLen + 1)
            System.arraycopy(msg, off, block, 0, chunkLen)
            block[chunkLen] = 1
            acc = acc.add(fromLittleEndian(block)).multiply(r).mod(p)
            off += chunkLen
        }
        val tag = acc.add(s)
        val out = ByteArray(16)
        val tagLE = toLittleEndian32(tag)
        System.arraycopy(tagLE, 0, out, 0, 16)
        return out
    }

    // ── Blake2b (24-byte digest for crypto_box_seal nonce) ────────────────────

    private val BLAKE2B_IV = longArrayOf(
        0x6a09e667f3bcc908L, -0x4498517a7b3558c5L, 0x3c6ef372fe94f82bL, -0x5ab00ac5a0e2c90fL,
        0x510e527fade682d1L, -0x64fa9773d4c193e1L, 0x1f83d9abfb41bd6bL, 0x5be0cd19137e2179L
    )
    private val SIGMA = arrayOf(
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
        intArrayOf(14, 10, 4, 8, 9, 15, 13, 6, 1, 12, 0, 2, 11, 7, 5, 3),
        intArrayOf(11, 8, 12, 0, 5, 2, 15, 13, 10, 14, 3, 6, 7, 1, 9, 4),
        intArrayOf(7, 9, 3, 1, 13, 12, 11, 14, 2, 6, 5, 10, 4, 0, 15, 8),
        intArrayOf(9, 0, 5, 7, 2, 4, 10, 15, 14, 1, 11, 12, 6, 8, 3, 13),
        intArrayOf(2, 12, 6, 10, 0, 11, 8, 3, 4, 13, 7, 5, 15, 14, 1, 9),
        intArrayOf(12, 5, 1, 15, 14, 13, 4, 10, 0, 7, 6, 3, 9, 2, 8, 11),
        intArrayOf(13, 11, 7, 14, 12, 1, 3, 9, 5, 0, 15, 4, 8, 6, 2, 10),
        intArrayOf(6, 15, 14, 9, 11, 3, 0, 8, 12, 2, 13, 7, 1, 4, 10, 5),
        intArrayOf(10, 2, 8, 4, 7, 6, 1, 5, 15, 11, 9, 14, 3, 12, 13, 0)
    )

    private fun rotr64(v: Long, c: Int): Long = (v ushr c) or (v shl (64 - c))

    private fun loadLE64(b: ByteArray, off: Int): Long =
        (b[off].toLong() and 0xFFL) or
            ((b[off + 1].toLong() and 0xFFL) shl 8) or
            ((b[off + 2].toLong() and 0xFFL) shl 16) or
            ((b[off + 3].toLong() and 0xFFL) shl 24) or
            ((b[off + 4].toLong() and 0xFFL) shl 32) or
            ((b[off + 5].toLong() and 0xFFL) shl 40) or
            ((b[off + 6].toLong() and 0xFFL) shl 48) or
            ((b[off + 7].toLong() and 0xFFL) shl 56)

    private fun blake2b(input: ByteArray, outLen: Int): ByteArray {
        val h = BLAKE2B_IV.copyOf()
        h[0] = h[0] xor (0x01010000L or outLen.toLong())
        val padded = ByteArray(128)
        System.arraycopy(input, 0, padded, 0, input.size)
        val m = LongArray(16) { loadLE64(padded, it * 8) }
        val v = LongArray(16)
        for (i in 0 until 8) {
            v[i] = h[i]
            v[i + 8] = BLAKE2B_IV[i]
        }
        v[12] = v[12] xor input.size.toLong()
        v[14] = v[14] xor -1L

        fun g(a: Int, b: Int, c: Int, d: Int, x: Long, y: Long) {
            v[a] = v[a] + v[b] + x; v[d] = rotr64(v[d] xor v[a], 32)
            v[c] = v[c] + v[d]; v[b] = rotr64(v[b] xor v[c], 24)
            v[a] = v[a] + v[b] + y; v[d] = rotr64(v[d] xor v[a], 16)
            v[c] = v[c] + v[d]; v[b] = rotr64(v[b] xor v[c], 63)
        }

        for (r in 0 until 12) {
            val s = SIGMA[r % 10]
            g(0, 4, 8, 12, m[s[0]], m[s[1]])
            g(1, 5, 9, 13, m[s[2]], m[s[3]])
            g(2, 6, 10, 14, m[s[4]], m[s[5]])
            g(3, 7, 11, 15, m[s[6]], m[s[7]])
            g(0, 5, 10, 15, m[s[8]], m[s[9]])
            g(1, 6, 11, 12, m[s[10]], m[s[11]])
            g(2, 7, 8, 13, m[s[12]], m[s[13]])
            g(3, 4, 9, 14, m[s[14]], m[s[15]])
        }
        for (i in 0 until 8) h[i] = h[i] xor v[i] xor v[i + 8]
        val full = ByteArray(64)
        for (i in 0 until 8) {
            for (b in 0 until 8) {
                full[i * 8 + b] = ((h[i] ushr (b * 8)) and 0xFFL).toByte()
            }
        }
        return full.copyOf(outLen)
    }
}
