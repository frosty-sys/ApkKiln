package com.frostysys.studio.build

import android.util.Base64
import java.math.BigInteger
import java.security.SecureRandom

/**
 * Pure-Kotlin LibSodium `crypto_box_seal` implementation (X25519 + Blake2b-192 + HSalsa20 + XSalsa20-Poly1305)
 * for client-side encryption of GitHub Actions repository secrets (`PUT /actions/secrets/{name}`).
 * Produces the exact NaCl sealed-box wire format: `ephemeral_pk (32) || poly1305_mac (16) || ciphertext (N)`.
 */
object SodiumSealedBox {
    private val secureRandom = SecureRandom()
    private val P_25519 = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19))
    private val A24 = BigInteger.valueOf(121665)
    private val BASE_POINT_U = ByteArray(32).apply { this[0] = 9 }
    private val SIGMA = "expand 32-byte k".toByteArray(Charsets.US_ASCII)
    private val P_1305 = BigInteger.ONE.shiftLeft(130).subtract(BigInteger.valueOf(5))

    fun sealToBase64(plainText: String, recipientPublicKeyBase64: String): String {
        val recipientPk = Base64.decode(recipientPublicKeyBase64.trim(), Base64.DEFAULT)
        require(recipientPk.size == 32) { "Expected 32-byte LibSodium public key, got ${recipientPk.size} bytes" }
        val sealed = seal(plainText.toByteArray(Charsets.UTF_8), recipientPk)
        return Base64.encodeToString(sealed, Base64.NO_WRAP)
    }

    fun seal(message: ByteArray, recipientPk: ByteArray): ByteArray {
        require(recipientPk.size == 32) { "Public key must be 32 bytes" }
        val ephemeralSk = ByteArray(32).also { secureRandom.nextBytes(it) }
        val ephemeralPk = x25519(ephemeralSk, BASE_POINT_U)

        // Nonce = Blake2b-192(ephemeralPk || recipientPk) (24 bytes)
        val nonceInput = ByteArray(64)
        System.arraycopy(ephemeralPk, 0, nonceInput, 0, 32)
        System.arraycopy(recipientPk, 0, nonceInput, 32, 32)
        val nonce = blake2b(nonceInput, outLen = 24)

        // Shared secret via X25519 + HSalsa20(0, shared)
        val shared = x25519(ephemeralSk, recipientPk)
        val symmetricKey = hsalsa20(ByteArray(16), shared)

        // XSalsa20-Poly1305
        val boxed = secretBox(message, nonce, symmetricKey)

        // Sealed box = ephemeralPk (32) || mac (16) || ciphertext (N)
        val out = ByteArray(32 + boxed.size)
        System.arraycopy(ephemeralPk, 0, out, 0, 32)
        System.arraycopy(boxed, 0, out, 32, boxed.size)
        return out
    }

    // ── X25519 (RFC 7748 Montgomery Ladder) ───────────────────────────────────

    private fun x25519(scalarBytes: ByteArray, uBytes: ByteArray): ByteArray {
        val k = scalarBytes.copyOf(32)
        k[0] = (k[0].toInt() and 248).toByte()
        k[31] = (k[31].toInt() and 127).toByte()
        k[31] = (k[31].toInt() or 64).toByte()

        val u = uBytes.copyOf(32)
        u[31] = (u[31].toInt() and 127).toByte()

        val x1 = fromLittleEndian(u).mod(P_25519)
        var x2 = BigInteger.ONE
        var z2 = BigInteger.ZERO
        var x3 = x1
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

            val a = x2.add(z2).mod(P_25519)
            val aa = a.multiply(a).mod(P_25519)
            val b = x2.subtract(z2).mod(P_25519)
            val bb = b.multiply(b).mod(P_25519)
            val e = aa.subtract(bb).mod(P_25519)
            val c = x3.add(z3).mod(P_25519)
            val d = x3.subtract(z3).mod(P_25519)
            val da = d.multiply(a).mod(P_25519)
            val cb = c.multiply(b).mod(P_25519)
            val x3Next = da.add(cb).modPow(BigInteger.TWO, P_25519)
            val z3Next = x1.multiply(da.subtract(cb).modPow(BigInteger.TWO, P_25519)).mod(P_25519)
            val x2Next = aa.multiply(bb).mod(P_25519)
            val z2Next = e.multiply(aa.add(A24.multiply(e)).mod(P_25519)).mod(P_25519)

            x2 = x2Next; z2 = z2Next; x3 = x3Next; z3 = z3Next
        }
        if (swap != 0) {
            val tx = x2; x2 = x3; x3 = tx
            val tz = z2; z2 = z3; z3 = tz
        }
        val res = x2.multiply(z2.modPow(P_25519.subtract(BigInteger.TWO), P_25519)).mod(P_25519)
        return toLittleEndian32(res)
    }

    private fun fromLittleEndian(bytes: ByteArray): BigInteger {
        val rev = ByteArray(bytes.size + 1)
        for (i in bytes.indices) {
            rev[bytes.size - i] = bytes[i]
        }
        return BigInteger(rev)
    }

    private fun toLittleEndian32(v: BigInteger): ByteArray {
        val out = ByteArray(32)
        val be = v.toByteArray()
        var idx = 0
        for (i in be.size - 1 downTo 0) {
            if (idx >= 32) break
            out[idx++] = be[i]
        }
        return out
    }

    // ── XSalsa20-Poly1305 (NaCl crypto_secretbox) ─────────────────────────────

    private fun secretBox(message: ByteArray, nonce24: ByteArray, key32: ByteArray): ByteArray {
        val subkey = hsalsa20(nonce24.copyOfRange(0, 16), key32)
        val streamNonce = nonce24.copyOfRange(16, 24)

        val padded = ByteArray(32 + message.size)
        System.arraycopy(message, 0, padded, 32, message.size)
        val keystream = salsa20Stream(padded.size, streamNonce, subkey)
        for (i in padded.indices) {
            padded[i] = (padded[i].toInt() xor keystream[i].toInt()).toByte()
        }

        val polyKey = padded.copyOfRange(0, 32)
        val ciphertext = padded.copyOfRange(32, padded.size)
        val mac = poly1305Mac(ciphertext, polyKey)

        val out = ByteArray(16 + ciphertext.size)
        System.arraycopy(mac, 0, out, 0, 16)
        System.arraycopy(ciphertext, 0, out, 16, ciphertext.size)
        return out
    }

    private fun hsalsa20(input16: ByteArray, key32: ByteArray): ByteArray {
        val x = IntArray(16)
        x[0] = le32(SIGMA, 0)
        x[1] = le32(key32, 0)
        x[2] = le32(key32, 4)
        x[3] = le32(key32, 8)
        x[4] = le32(key32, 12)
        x[5] = le32(SIGMA, 4)
        x[6] = le32(input16, 0)
        x[7] = le32(input16, 4)
        x[8] = le32(input16, 8)
        x[9] = le32(input16, 12)
        x[10] = le32(SIGMA, 8)
        x[11] = le32(key32, 16)
        x[12] = le32(key32, 20)
        x[13] = le32(key32, 24)
        x[14] = le32(key32, 28)
        x[15] = le32(SIGMA, 12)

        salsa20Rounds(x)

        val out = ByteArray(32)
        putLe32(out, 0, x[0])
        putLe32(out, 4, x[5])
        putLe32(out, 8, x[10])
        putLe32(out, 12, x[15])
        putLe32(out, 16, x[6])
        putLe32(out, 20, x[7])
        putLe32(out, 24, x[8])
        putLe32(out, 28, x[9])
        return out
    }

    private fun salsa20Stream(length: Int, nonce8: ByteArray, key32: ByteArray): ByteArray {
        val out = ByteArray(length)
        var counter = 0L
        var offset = 0
        while (offset < length) {
            val block = salsa20Block(nonce8, counter++, key32)
            val take = minOf(64, length - offset)
            System.arraycopy(block, 0, out, offset, take)
            offset += take
        }
        return out
    }

    private fun salsa20Block(nonce8: ByteArray, counter: Long, key32: ByteArray): ByteArray {
        val init = IntArray(16)
        init[0] = le32(SIGMA, 0)
        init[1] = le32(key32, 0)
        init[2] = le32(key32, 4)
        init[3] = le32(key32, 8)
        init[4] = le32(key32, 12)
        init[5] = le32(SIGMA, 4)
        init[6] = le32(nonce8, 0)
        init[7] = le32(nonce8, 4)
        init[8] = (counter and 0xFFFFFFFFL).toInt()
        init[9] = ((counter ushr 32) and 0xFFFFFFFFL).toInt()
        init[10] = le32(SIGMA, 8)
        init[11] = le32(key32, 16)
        init[12] = le32(key32, 20)
        init[13] = le32(key32, 24)
        init[14] = le32(key32, 28)
        init[15] = le32(SIGMA, 12)

        val x = init.copyOf()
        salsa20Rounds(x)

        val out = ByteArray(64)
        for (i in 0 until 16) {
            putLe32(out, i * 4, x[i] + init[i])
        }
        return out
    }

    private fun salsa20Rounds(x: IntArray) {
        repeat(10) {
            // Column rounds
            x[4] = x[4] xor Integer.rotateLeft(x[0] + x[12], 7)
            x[8] = x[8] xor Integer.rotateLeft(x[4] + x[0], 9)
            x[12] = x[12] xor Integer.rotateLeft(x[8] + x[4], 13)
            x[0] = x[0] xor Integer.rotateLeft(x[12] + x[8], 18)

            x[9] = x[9] xor Integer.rotateLeft(x[5] + x[1], 7)
            x[13] = x[13] xor Integer.rotateLeft(x[9] + x[5], 9)
            x[1] = x[1] xor Integer.rotateLeft(x[13] + x[9], 13)
            x[5] = x[5] xor Integer.rotateLeft(x[1] + x[13], 18)

            x[14] = x[14] xor Integer.rotateLeft(x[10] + x[6], 7)
            x[2] = x[2] xor Integer.rotateLeft(x[14] + x[10], 9)
            x[6] = x[6] xor Integer.rotateLeft(x[2] + x[14], 13)
            x[10] = x[10] xor Integer.rotateLeft(x[6] + x[2], 18)

            x[3] = x[3] xor Integer.rotateLeft(x[15] + x[11], 7)
            x[7] = x[7] xor Integer.rotateLeft(x[3] + x[15], 9)
            x[11] = x[11] xor Integer.rotateLeft(x[7] + x[3], 13)
            x[15] = x[15] xor Integer.rotateLeft(x[11] + x[7], 18)

            // Row rounds
            x[1] = x[1] xor Integer.rotateLeft(x[0] + x[3], 7)
            x[2] = x[2] xor Integer.rotateLeft(x[1] + x[0], 9)
            x[3] = x[3] xor Integer.rotateLeft(x[2] + x[1], 13)
            x[0] = x[0] xor Integer.rotateLeft(x[3] + x[2], 18)

            x[6] = x[6] xor Integer.rotateLeft(x[5] + x[4], 7)
            x[7] = x[7] xor Integer.rotateLeft(x[6] + x[5], 9)
            x[4] = x[4] xor Integer.rotateLeft(x[7] + x[6], 13)
            x[5] = x[5] xor Integer.rotateLeft(x[4] + x[7], 18)

            x[11] = x[11] xor Integer.rotateLeft(x[10] + x[9], 7)
            x[8] = x[8] xor Integer.rotateLeft(x[11] + x[10], 9)
            x[9] = x[9] xor Integer.rotateLeft(x[8] + x[11], 13)
            x[10] = x[10] xor Integer.rotateLeft(x[9] + x[8], 18)

            x[12] = x[12] xor Integer.rotateLeft(x[15] + x[14], 7)
            x[13] = x[13] xor Integer.rotateLeft(x[12] + x[15], 9)
            x[14] = x[14] xor Integer.rotateLeft(x[13] + x[12], 13)
            x[15] = x[15] xor Integer.rotateLeft(x[14] + x[13], 18)
        }
    }

    // ── Poly1305 (RFC 7539 / NaCl) ────────────────────────────────────────────

    private fun poly1305Mac(msg: ByteArray, key32: ByteArray): ByteArray {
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
        var acc = BigInteger.ZERO

        var pos = 0
        while (pos < msg.size) {
            val len = minOf(16, msg.size - pos)
            val block = ByteArray(len + 1)
            System.arraycopy(msg, pos, block, 0, len)
            block[len] = 1
            val n = fromLittleEndian(block)
            acc = acc.add(n).multiply(r).mod(P_1305)
            pos += len
        }
        val tag = acc.add(s)
        val out = ByteArray(16)
        val full = toLittleEndian32(tag)
        System.arraycopy(full, 0, out, 0, 16)
        return out
    }

    // ── Blake2b (RFC 7693) ────────────────────────────────────────────────────

    private val BLAKE2B_IV = longArrayOf(
        0x6a09e667f3bcc908L, -0x4498517a7b3558c5L, 0x3c6ef372fe94f82bL, -0x5ab00ac5a0e2c90fL,
        0x510e527fade682d1L, -0x64fa9773d4c193e1L, 0x1f83d9abfb41bd6bL, 0x5be0cd19137e2179L
    )

    private val BLAKE2B_SIGMA = arrayOf(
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

    private fun blake2b(input: ByteArray, outLen: Int): ByteArray {
        val h = BLAKE2B_IV.copyOf()
        h[0] = h[0] xor (0x01010000L or outLen.toLong())

        var offset = 0
        var total = 0L
        while (input.size - offset > 128) {
            total += 128L
            blake2bCompress(h, input, offset, total, last = false)
            offset += 128
        }
        val rem = input.size - offset
        total += rem.toLong()
        val lastBlock = ByteArray(128)
        System.arraycopy(input, offset, lastBlock, 0, rem)
        blake2bCompress(h, lastBlock, 0, total, last = true)

        val out = ByteArray(outLen)
        for (i in 0 until outLen) {
            out[i] = ((h[i / 8] ushr (8 * (i % 8))) and 0xFFL).toByte()
        }
        return out
    }

    private fun blake2bCompress(h: LongArray, block: ByteArray, offset: Int, t: Long, last: Boolean) {
        val m = LongArray(16) { i -> le64(block, offset + i * 8) }
        val v = LongArray(16)
        for (i in 0 until 8) {
            v[i] = h[i]
            v[i + 8] = BLAKE2B_IV[i]
        }
        v[12] = v[12] xor t
        if (last) v[14] = v[14].inv()

        for (r in 0 until 12) {
            val s = BLAKE2B_SIGMA[r % 10]
            g(v, 0, 4, 8, 12, m[s[0]], m[s[1]])
            g(v, 1, 5, 9, 13, m[s[2]], m[s[3]])
            g(v, 2, 6, 10, 14, m[s[4]], m[s[5]])
            g(v, 3, 7, 11, 15, m[s[6]], m[s[7]])
            g(v, 0, 5, 10, 15, m[s[8]], m[s[9]])
            g(v, 1, 6, 11, 12, m[s[10]], m[s[11]])
            g(v, 2, 7, 8, 13, m[s[12]], m[s[13]])
            g(v, 3, 4, 9, 14, m[s[14]], m[s[15]])
        }
        for (i in 0 until 8) {
            h[i] = h[i] xor v[i] xor v[i + 8]
        }
    }

    private fun g(v: LongArray, a: Int, b: Int, c: Int, d: Int, x: Long, y: Long) {
        v[a] = v[a] + v[b] + x
        v[d] = java.lang.Long.rotateRight(v[d] xor v[a], 32)
        v[c] = v[c] + v[d]
        v[b] = java.lang.Long.rotateRight(v[b] xor v[c], 24)
        v[a] = v[a] + v[b] + y
        v[d] = java.lang.Long.rotateRight(v[d] xor v[a], 16)
        v[c] = v[c] + v[d]
        v[b] = java.lang.Long.rotateRight(v[b] xor v[c], 63)
    }

    private fun le32(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 0xFF) or
            ((b[o + 1].toInt() and 0xFF) shl 8) or
            ((b[o + 2].toInt() and 0xFF) shl 16) or
            ((b[o + 3].toInt() and 0xFF) shl 24)

    private fun putLe32(b: ByteArray, o: Int, v: Int) {
        b[o] = (v and 0xFF).toByte()
        b[o + 1] = ((v ushr 8) and 0xFF).toByte()
        b[o + 2] = ((v ushr 16) and 0xFF).toByte()
        b[o + 3] = ((v ushr 24) and 0xFF).toByte()
    }

    private fun le64(b: ByteArray, o: Int): Long {
        var r = 0L
        for (i in 0 until 8) {
            r = r or ((b[o + i].toLong() and 0xFFL) shl (8 * i))
        }
        return r
    }
}
