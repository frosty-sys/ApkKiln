package com.frostysys.studio.builder

import java.math.BigInteger
import java.security.SecureRandom

/**
 * Pure-Kotlin LibSodium-compatible `crypto_box_seal` (X25519 + Blake2b-192 + HSalsa20 + XSalsa20-Poly1305)
 * for encrypting GitHub Actions repository secrets without external native libraries.
 */
object SodiumSealedBox {
    private const val KEY_BYTES = 32
    private const val NONCE_BYTES = 24
    private val CURVE_P = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19))
    private val A24 = BigInteger.valueOf(121665)

    fun seal(plaintext: ByteArray, recipientPublicKey: ByteArray): ByteArray {
        require(recipientPublicKey.size == KEY_BYTES) { "Recipient public key must be 32 bytes." }

        val ephPriv = ByteArray(KEY_BYTES)
        SecureRandom().nextBytes(ephPriv)
        val ephPub = x25519Base(ephPriv)

        val sharedSecret = x25519(ephPriv, recipientPublicKey)
        val boxKey = hsalsa20(sharedSecret, ByteArray(16))

        val nonceInput = ByteArray(KEY_BYTES * 2)
        System.arraycopy(ephPub, 0, nonceInput, 0, KEY_BYTES)
        System.arraycopy(recipientPublicKey, 0, nonceInput, KEY_BYTES, KEY_BYTES)
        val nonce = blake2b(nonceInput, NONCE_BYTES)

        val cipherWithTag = secretBoxEasy(plaintext, nonce, boxKey)

        val out = ByteArray(KEY_BYTES + cipherWithTag.size)
        System.arraycopy(ephPub, 0, out, 0, KEY_BYTES)
        System.arraycopy(cipherWithTag, 0, out, KEY_BYTES, cipherWithTag.size)
        return out
    }

    private fun x25519Base(scalar: ByteArray): ByteArray {
        val basePoint = ByteArray(32)
        basePoint[0] = 9
        return x25519(scalar, basePoint)
    }

    private fun x25519(scalar: ByteArray, uBytes: ByteArray): ByteArray {
        val k = scalar.copyOf()
        k[0] = (k[0].toInt() and 248).toByte()
        k[31] = ((k[31].toInt() and 127) or 64).toByte()

        val u = uBytes.copyOf()
        u[31] = (u[31].toInt() and 127).toByte()

        val x1 = fromLittleEndian(u).mod(CURVE_P)
        var x2 = BigInteger.ONE
        var z2 = BigInteger.ZERO
        var x3 = x1
        var z3 = BigInteger.ONE
        var swap = 0

        for (t in 254 downTo 0) {
            val kt = (k[t ushr 3].toInt() ushr (t and 7)) and 1
            swap = swap xor kt
            if (swap != 0) {
                val tx = x2; x2 = x3; x3 = tx
                val tz = z2; z2 = z3; z3 = tz
            }
            swap = kt

            val a = x2.add(z2).mod(CURVE_P)
            val aa = a.multiply(a).mod(CURVE_P)
            val b = x2.subtract(z2).mod(CURVE_P)
            val bb = b.multiply(b).mod(CURVE_P)
            val e = aa.subtract(bb).mod(CURVE_P)
            val c = x3.add(z3).mod(CURVE_P)
            val d = x3.subtract(z3).mod(CURVE_P)
            val da = d.multiply(a).mod(CURVE_P)
            val cb = c.multiply(b).mod(CURVE_P)

            val daPlusCb = da.add(cb).mod(CURVE_P)
            val daMinusCb = da.subtract(cb).mod(CURVE_P)
            x3 = daPlusCb.multiply(daPlusCb).mod(CURVE_P)
            z3 = x1.multiply(daMinusCb.multiply(daMinusCb).mod(CURVE_P)).mod(CURVE_P)
            x2 = aa.multiply(bb).mod(CURVE_P)
            z2 = e.multiply(aa.add(A24.multiply(e).mod(CURVE_P)).mod(CURVE_P)).mod(CURVE_P)
        }
        if (swap != 0) {
            val tx = x2; x2 = x3; x3 = tx
            val tz = z2; z2 = z3; z3 = tz
        }
        val res = x2.multiply(z2.modPow(CURVE_P.subtract(BigInteger.TWO), CURVE_P)).mod(CURVE_P)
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
        for (i in 0 until minOf(32, be.size)) {
            out[i] = be[be.size - 1 - i]
        }
        return out
    }

    private fun secretBoxEasy(msg: ByteArray, nonce24: ByteArray, key32: ByteArray): ByteArray {
        val subkey = hsalsa20(key32, nonce24.copyOfRange(0, 16))
        val nonce8 = nonce24.copyOfRange(16, 24)

        val padded = ByteArray(32 + msg.size)
        System.arraycopy(msg, 0, padded, 32, msg.size)

        val stream = salsa20Xor(padded, nonce8, subkey)
        val polyKey = stream.copyOfRange(0, 32)
        val ciphertext = stream.copyOfRange(32, stream.size)
        val tag = poly1305Mac(ciphertext, polyKey)

        val out = ByteArray(16 + ciphertext.size)
        System.arraycopy(tag, 0, out, 0, 16)
        System.arraycopy(ciphertext, 0, out, 16, ciphertext.size)
        return out
    }

    private fun hsalsa20(key: ByteArray, nonce16: ByteArray): ByteArray {
        val x = IntArray(16)
        x[0] = 0x61707865
        x[1] = load32LE(key, 0)
        x[2] = load32LE(key, 4)
        x[3] = load32LE(key, 8)
        x[4] = load32LE(key, 12)
        x[5] = 0x3320646e
        x[6] = load32LE(nonce16, 0)
        x[7] = load32LE(nonce16, 4)
        x[8] = load32LE(nonce16, 8)
        x[9] = load32LE(nonce16, 12)
        x[10] = 0x79622d32
        x[11] = load32LE(key, 16)
        x[12] = load32LE(key, 20)
        x[13] = load32LE(key, 24)
        x[14] = load32LE(key, 28)
        x[15] = 0x6b206574

        salsa20Rounds(x)
        val out = ByteArray(32)
        store32LE(out, 0, x[0])
        store32LE(out, 4, x[5])
        store32LE(out, 8, x[10])
        store32LE(out, 12, x[15])
        store32LE(out, 16, x[6])
        store32LE(out, 20, x[7])
        store32LE(out, 24, x[8])
        store32LE(out, 28, x[9])
        return out
    }

    private fun salsa20Xor(input: ByteArray, nonce8: ByteArray, key32: ByteArray): ByteArray {
        val out = ByteArray(input.size)
        var counter = 0L
        var offset = 0
        val block = ByteArray(64)
        while (offset < input.size) {
            salsa20Block(block, key32, nonce8, counter)
            val n = minOf(64, input.size - offset)
            for (i in 0 until n) {
                out[offset + i] = (input[offset + i].toInt() xor block[i].toInt()).toByte()
            }
            offset += n
            counter++
        }
        return out
    }

    private fun salsa20Block(out: ByteArray, key: ByteArray, nonce8: ByteArray, counter: Long) {
        val init = intArrayOf(
            0x61707865,
            load32LE(key, 0), load32LE(key, 4), load32LE(key, 8), load32LE(key, 12),
            0x3320646e,
            load32LE(nonce8, 0), load32LE(nonce8, 4),
            counter.toInt(), (counter ushr 32).toInt(),
            0x79622d32,
            load32LE(key, 16), load32LE(key, 20), load32LE(key, 24), load32LE(key, 28),
            0x6b206574
        )
        val x = init.copyOf()
        salsa20Rounds(x)
        for (i in 0 until 16) {
            store32LE(out, i * 4, x[i] + init[i])
        }
    }

    private fun salsa20Rounds(x: IntArray) {
        for (i in 0 until 10) {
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
    }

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
        val p = BigInteger.ONE.shiftLeft(130).subtract(BigInteger.valueOf(5))

        var acc = BigInteger.ZERO
        var offset = 0
        while (offset < msg.size) {
            val n = minOf(16, msg.size - offset)
            val block = ByteArray(n + 1)
            System.arraycopy(msg, offset, block, 0, n)
            block[n] = 1
            acc = acc.add(fromLittleEndian(block)).multiply(r).mod(p)
            offset += n
        }
        val tagNum = acc.add(s)
        val out = ByteArray(16)
        val be = tagNum.toByteArray()
        for (i in 0 until minOf(16, be.size)) {
            out[i] = be[be.size - 1 - i]
        }
        return out
    }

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
        intArrayOf(10, 2, 8, 4, 7, 6, 1, 5, 15, 11, 9, 14, 3, 12, 13, 0),
        intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15),
        intArrayOf(14, 10, 4, 8, 9, 15, 13, 6, 1, 12, 0, 2, 11, 7, 5, 3)
    )

    private fun blake2b(input: ByteArray, outLen: Int): ByteArray {
        val h = BLAKE2B_IV.copyOf()
        h[0] = h[0] xor (0x01010000L or outLen.toLong())

        var pos = 0
        var t = 0L
        while (pos + 128 < input.size) {
            t += 128
            blake2bCompress(h, input, pos, t, false)
            pos += 128
        }
        val lastBlock = ByteArray(128)
        val rem = input.size - pos
        System.arraycopy(input, pos, lastBlock, 0, rem)
        t += rem
        blake2bCompress(h, lastBlock, 0, t, true)

        val out = ByteArray(outLen)
        for (i in 0 until outLen) {
            out[i] = (h[i / 8] ushr ((i % 8) * 8)).toByte()
        }
        return out
    }

    private fun blake2bCompress(h: LongArray, block: ByteArray, offset: Int, t: Long, last: Boolean) {
        val v = LongArray(16)
        val m = LongArray(16)
        for (i in 0 until 8) {
            v[i] = h[i]
            v[i + 8] = BLAKE2B_IV[i]
        }
        v[12] = v[12] xor t
        if (last) v[14] = v[14].inv()
        for (i in 0 until 16) m[i] = load64LE(block, offset + i * 8)

        fun g(a: Int, b: Int, c: Int, d: Int, x: Long, y: Long) {
            v[a] = v[a] + v[b] + x
            v[d] = java.lang.Long.rotateRight(v[d] xor v[a], 32)
            v[c] = v[c] + v[d]
            v[b] = java.lang.Long.rotateRight(v[b] xor v[c], 24)
            v[a] = v[a] + v[b] + y
            v[d] = java.lang.Long.rotateRight(v[d] xor v[a], 16)
            v[c] = v[c] + v[d]
            v[b] = java.lang.Long.rotateRight(v[b] xor v[c], 63)
        }

        for (r in 0 until 12) {
            val s = BLAKE2B_SIGMA[r]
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
    }

    private fun rotl32(v: Int, c: Int): Int = (v shl c) or (v ushr (32 - c))

    private fun load32LE(b: ByteArray, o: Int): Int =
        (b[o].toInt() and 0xff) or
            ((b[o + 1].toInt() and 0xff) shl 8) or
            ((b[o + 2].toInt() and 0xff) shl 16) or
            ((b[o + 3].toInt() and 0xff) shl 24)

    private fun store32LE(b: ByteArray, o: Int, v: Int) {
        b[o] = v.toByte()
        b[o + 1] = (v ushr 8).toByte()
        b[o + 2] = (v ushr 16).toByte()
        b[o + 3] = (v ushr 24).toByte()
    }

    private fun load64LE(b: ByteArray, o: Int): Long {
        var r = 0L
        for (i in 0 until 8) {
            r = r or ((b[o + i].toLong() and 0xffL) shl (i * 8))
        }
        return r
    }
}
