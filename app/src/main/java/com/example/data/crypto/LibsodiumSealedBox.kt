package com.example.data.crypto

import java.security.SecureRandom

/**
 * Pure-Kotlin implementation of Libsodium's `crypto_box_seal`
 * (X25519 ephemeral key exchange + BLAKE2b-192 nonce + HSalsa20 + XSalsa20-Poly1305)
 * required to encrypt GitHub Actions secrets before calling
 * PUT /repos/{owner}/{repo}/actions/secrets/{secret_name}.
 */
object LibsodiumSealedBox {

    private val SIGMA = byteArrayOf(
        'e'.code.toByte(), 'x'.code.toByte(), 'p'.code.toByte(), 'a'.code.toByte(),
        'n'.code.toByte(), 'd'.code.toByte(), ' '.code.toByte(), '3'.code.toByte(),
        '2'.code.toByte(), '-'.code.toByte(), 'b'.code.toByte(), 'y'.code.toByte(),
        't'.code.toByte(), 'e'.code.toByte(), ' '.code.toByte(), 'k'.code.toByte()
    )

    private val BASE_POINT = ByteArray(32).apply { this[0] = 9 }

    fun seal(message: ByteArray, recipientPublicKey: ByteArray): ByteArray {
        require(recipientPublicKey.size == 32) { "Recipient public key must be 32 bytes" }
        val ephemeralSk = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return sealWithEphemeralKey(message, recipientPublicKey, ephemeralSk)
    }

    internal fun sealWithEphemeralKey(
        message: ByteArray,
        recipientPublicKey: ByteArray,
        ephemeralSk: ByteArray
    ): ByteArray {
        val ephemeralPk = scalarMultBase(ephemeralSk)
        val nonce = blake2b(ephemeralPk + recipientPublicKey, 24)
        val sharedKey = boxBeforeNm(recipientPublicKey, ephemeralSk)
        val boxed = secretBox(message, nonce, sharedKey)
        return ephemeralPk + boxed
    }

    internal fun openSealedBox(
        sealed: ByteArray,
        recipientPublicKey: ByteArray,
        recipientSecretKey: ByteArray
    ): ByteArray? {
        if (sealed.size < 48) return null
        val ephemeralPk = sealed.copyOfRange(0, 32)
        val boxed = sealed.copyOfRange(32, sealed.size)
        val nonce = blake2b(ephemeralPk + recipientPublicKey, 24)
        val sharedKey = boxBeforeNm(ephemeralPk, recipientSecretKey)
        return secretBoxOpen(boxed, nonce, sharedKey)
    }

    internal fun scalarMultBase(secretKey: ByteArray): ByteArray = scalarMult(secretKey, BASE_POINT)

    internal fun scalarMult(n: ByteArray, p: ByteArray): ByteArray {
        val z = ByteArray(32)
        for (i in 0 until 32) z[i] = n[i]
        z[0] = (z[0].toInt() and 248).toByte()
        z[31] = ((z[31].toInt() and 127) or 64).toByte()

        val x = LongArray(16)
        unpack25519(x, p)
        val a = LongArray(16).apply { this[0] = 1 }
        val b = x.copyOf()
        val c = LongArray(16)
        val d = LongArray(16).apply { this[0] = 1 }
        val e = LongArray(16)
        val f = LongArray(16)
        val a24 = LongArray(16).apply {
            this[0] = 0xdb41
            this[1] = 1
        }

        for (i in 254 downTo 0) {
            val r = (z[i ushr 3].toInt() ushr (i and 7)) and 1
            sel25519(a, b, r)
            sel25519(c, d, r)
            feAdd(e, a, c)
            feSub(a, a, c)
            feAdd(c, b, d)
            feSub(b, b, d)
            feSquare(d, e)
            feSquare(f, a)
            feMul(a, c, a)
            feMul(c, b, e)
            feAdd(e, a, c)
            feSub(a, a, c)
            feSquare(b, a)
            feSub(c, d, f)
            feMul(a, c, a24)
            feAdd(a, a, d)
            feMul(c, c, a)
            feMul(a, d, f)
            feMul(d, b, x)
            feSquare(b, e)
            sel25519(a, b, r)
            sel25519(c, d, r)
        }

        val cInv = LongArray(16)
        inv25519(cInv, c)
        val outFe = LongArray(16)
        feMul(outFe, a, cInv)
        val out = ByteArray(32)
        pack25519(out, outFe)
        return out
    }

    private fun boxBeforeNm(pk: ByteArray, sk: ByteArray): ByteArray {
        val s = scalarMult(sk, pk)
        return hsalsa20(ByteArray(16), s, SIGMA)
    }

    private fun secretBox(message: ByteArray, nonce: ByteArray, key: ByteArray): ByteArray {
        val subKey = hsalsa20(nonce.copyOfRange(0, 16), key, SIGMA)
        val streamNonce = nonce.copyOfRange(16, 24)
        val padAndMsg = ByteArray(32 + message.size)
        System.arraycopy(message, 0, padAndMsg, 32, message.size)
        val encrypted = salsa20Xor(padAndMsg, streamNonce, subKey)
        val polyKey = encrypted.copyOfRange(0, 32)
        val cipherText = encrypted.copyOfRange(32, encrypted.size)
        val mac = poly1305Auth(cipherText, polyKey)
        return mac + cipherText
    }

    private fun secretBoxOpen(boxed: ByteArray, nonce: ByteArray, key: ByteArray): ByteArray? {
        if (boxed.size < 16) return null
        val subKey = hsalsa20(nonce.copyOfRange(0, 16), key, SIGMA)
        val streamNonce = nonce.copyOfRange(16, 24)
        val tag = boxed.copyOfRange(0, 16)
        val cipherText = boxed.copyOfRange(16, boxed.size)
        val zeroPrefix = ByteArray(32 + cipherText.size)
        System.arraycopy(cipherText, 0, zeroPrefix, 32, cipherText.size)
        val decrypted = salsa20Xor(zeroPrefix, streamNonce, subKey)
        val polyKey = decrypted.copyOfRange(0, 32)
        val expectedTag = poly1305Auth(cipherText, polyKey)
        var diff = 0
        for (i in 0 until 16) diff = diff or (tag[i].toInt() xor expectedTag[i].toInt())
        if (diff != 0) return null
        return decrypted.copyOfRange(32, decrypted.size)
    }

    // --- Curve25519 field arithmetic (16 limbs of 16 bits, TweetNaCl layout) ---
    private fun unpack25519(o: LongArray, n: ByteArray) {
        for (i in 0 until 16) {
            o[i] = (n[2 * i].toInt() and 0xff).toLong() + ((n[2 * i + 1].toInt() and 0xff).toLong() shl 8)
        }
        o[15] = o[15] and 0x7fff
    }

    private fun car25519(o: LongArray) {
        for (i in 0 until 16) {
            o[i] += 1L shl 16
            val c = o[i] shr 16
            o[(i + 1) * (if (i < 15) 1 else 0)] += (c - 1) + 37 * (c - 1) * (if (i == 15) 1 else 0)
            o[i] -= c shl 16
        }
    }

    private fun sel25519(p: LongArray, q: LongArray, b: Int) {
        val c = -(b.toLong() and 1L)
        for (i in 0 until 16) {
            val t = c and (p[i] xor q[i])
            p[i] = p[i] xor t
            q[i] = q[i] xor t
        }
    }

    private fun pack25519(o: ByteArray, n: LongArray) {
        val m = LongArray(16)
        val t = n.copyOf()
        car25519(t)
        car25519(t)
        car25519(t)
        for (j in 0 until 2) {
            m[0] = t[0] - 0xffed
            for (i in 1 until 15) {
                m[i] = t[i] - 0xffff - ((m[i - 1] shr 16) and 1)
                m[i - 1] = m[i - 1] and 0xffff
            }
            m[15] = t[15] - 0x7fff - ((m[14] shr 16) and 1)
            val b = ((m[15] shr 16) and 1).toInt()
            m[14] = m[14] and 0xffff
            sel25519(t, m, 1 - b)
        }
        for (i in 0 until 16) {
            o[2 * i] = (t[i] and 0xff).toByte()
            o[2 * i + 1] = ((t[i] shr 8) and 0xff).toByte()
        }
    }

    private fun feAdd(o: LongArray, a: LongArray, b: LongArray) {
        for (i in 0 until 16) o[i] = a[i] + b[i]
    }

    private fun feSub(o: LongArray, a: LongArray, b: LongArray) {
        for (i in 0 until 16) o[i] = a[i] - b[i]
    }

    private fun feMul(o: LongArray, a: LongArray, b: LongArray) {
        val t = LongArray(31)
        for (i in 0 until 16) {
            for (j in 0 until 16) {
                t[i + j] += a[i] * b[j]
            }
        }
        for (i in 0 until 15) t[i] += 38 * t[i + 16]
        for (i in 0 until 16) o[i] = t[i]
        car25519(o)
        car25519(o)
    }

    private fun feSquare(o: LongArray, a: LongArray) = feMul(o, a, a)

    private fun inv25519(o: LongArray, i: LongArray) {
        val c = i.copyOf()
        for (a in 253 downTo 0) {
            feSquare(c, c)
            if (a != 2 && a != 4) feMul(c, c, i)
        }
        for (a in 0 until 16) o[a] = c[a]
    }

    // --- Salsa20 / HSalsa20 ---
    private fun load32Le(x: ByteArray, off: Int): Int =
        (x[off].toInt() and 0xff) or
            ((x[off + 1].toInt() and 0xff) shl 8) or
            ((x[off + 2].toInt() and 0xff) shl 16) or
            ((x[off + 3].toInt() and 0xff) shl 24)

    private fun store32Le(out: ByteArray, off: Int, u: Int) {
        out[off] = (u and 0xff).toByte()
        out[off + 1] = ((u ushr 8) and 0xff).toByte()
        out[off + 2] = ((u ushr 16) and 0xff).toByte()
        out[off + 3] = ((u ushr 24) and 0xff).toByte()
    }

    private fun rotl32(v: Int, c: Int): Int = (v shl c) or (v ushr (32 - c))

    private fun coreSalsa20(out: ByteArray, input: ByteArray, key: ByteArray, c: ByteArray, hsalsa: Boolean) {
        val w = IntArray(16)
        val x = IntArray(16)
        val y = IntArray(16)
        val t = IntArray(4)

        for (i in 0 until 4) {
            x[5 * i] = load32Le(c, 4 * i)
            x[1 + i] = load32Le(key, 4 * i)
            x[6 + i] = load32Le(input, 4 * i)
            x[11 + i] = load32Le(key, 16 + 4 * i)
        }
        for (i in 0 until 16) y[i] = x[i]

        for (round in 0 until 20) {
            for (j in 0 until 4) {
                for (m in 0 until 4) t[m] = x[(5 * j + 4 * m) % 16]
                t[1] = t[1] xor rotl32(t[0] + t[3], 7)
                t[2] = t[2] xor rotl32(t[1] + t[0], 9)
                t[3] = t[3] xor rotl32(t[2] + t[1], 13)
                t[0] = t[0] xor rotl32(t[3] + t[2], 18)
                for (m in 0 until 4) w[4 * j + (j + m) % 4] = t[m]
            }
            for (m in 0 until 16) x[m] = w[m]
        }

        if (hsalsa) {
            for (i in 0 until 16) x[i] += y[i]
            for (i in 0 until 4) {
                x[5 * i] -= load32Le(c, 4 * i)
                x[6 + i] -= load32Le(input, 4 * i)
            }
            for (i in 0 until 4) {
                store32Le(out, 4 * i, x[5 * i])
                store32Le(out, 16 + 4 * i, x[6 + i])
            }
        } else {
            for (i in 0 until 16) store32Le(out, 4 * i, x[i] + y[i])
        }
    }

    private fun hsalsa20(input16: ByteArray, key32: ByteArray, sigma16: ByteArray): ByteArray {
        val out = ByteArray(32)
        coreSalsa20(out, input16, key32, sigma16, hsalsa = true)
        return out
    }

    private fun salsa20Xor(message: ByteArray, nonce8: ByteArray, key32: ByteArray): ByteArray {
        val out = ByteArray(message.size)
        val z = ByteArray(16)
        val block = ByteArray(64)
        for (i in 0 until 8) z[i] = nonce8[i]
        var offset = 0
        while (offset < message.size) {
            coreSalsa20(block, z, key32, SIGMA, hsalsa = false)
            val take = minOf(64, message.size - offset)
            for (i in 0 until take) {
                out[offset + i] = (message[offset + i].toInt() xor block[i].toInt()).toByte()
            }
            var u = 1
            for (i in 8 until 16) {
                u += z[i].toInt() and 0xff
                z[i] = (u and 0xff).toByte()
                u = u ushr 8
            }
            offset += 64
        }
        return out
    }

    // --- Poly1305 (TweetNaCl 17-byte radix-256) ---
    private val MINUSP = intArrayOf(5, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 252)

    private fun add1305(h: IntArray, c: IntArray) {
        var u = 0
        for (j in 0 until 17) {
            u += h[j] + c[j]
            h[j] = u and 255
            u = u ushr 8
        }
    }

    private fun squeeze1305(h: IntArray, hr: IntArray) {
        var u = 0
        for (j in 0 until 16) {
            u += hr[j]
            h[j] = u and 255
            u = u ushr 8
        }
        u += hr[16]
        h[16] = u and 3
        u = 5 * (u ushr 2)
        for (j in 0 until 16) {
            u += h[j]
            h[j] = u and 255
            u = u ushr 8
        }
        u += h[16]
        h[16] = u
    }

    private fun freeze1305(h: IntArray) {
        val horig = h.copyOf()
        add1305(h, MINUSP)
        val negative = -(h[16] ushr 7)
        for (j in 0 until 17) {
            h[j] = h[j] xor (negative and (horig[j] xor h[j]))
        }
    }

    private fun poly1305Auth(m: ByteArray, key32: ByteArray): ByteArray {
        val r = IntArray(17)
        val h = IntArray(17)
        val c = IntArray(17)
        val hr = IntArray(17)
        for (j in 0 until 16) r[j] = key32[j].toInt() and 0xff
        r[3] = r[3] and 15
        r[4] = r[4] and 252
        r[7] = r[7] and 15
        r[8] = r[8] and 252
        r[11] = r[11] and 15
        r[12] = r[12] and 252
        r[15] = r[15] and 15

        var pos = 0
        var remaining = m.size
        while (remaining > 0) {
            for (j in 0 until 17) c[j] = 0
            val take = minOf(16, remaining)
            for (j in 0 until take) c[j] = m[pos + j].toInt() and 0xff
            c[take] = 1
            pos += take
            remaining -= take
            add1305(h, c)
            for (i in 0 until 17) {
                var u = 0
                for (j in 0..i) u += h[j] * r[i - j]
                for (j in (i + 1) until 17) u += 320 * h[j] * r[i + 17 - j]
                hr[i] = u
            }
            squeeze1305(h, hr)
        }
        freeze1305(h)
        for (j in 0 until 16) c[j] = key32[j + 16].toInt() and 0xff
        c[16] = 0
        add1305(h, c)
        val out = ByteArray(16)
        for (j in 0 until 16) out[j] = (h[j] and 0xff).toByte()
        return out
    }

    // --- BLAKE2b (RFC 7693) ---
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

    internal fun blake2b(input: ByteArray, outLen: Int): ByteArray {
        val h = BLAKE2B_IV.copyOf()
        h[0] = h[0] xor (0x01010000L or outLen.toLong())

        var pos = 0
        var total = 0L
        while (input.size - pos > 128) {
            total += 128
            blake2bCompress(h, input, pos, total, isLast = false)
            pos += 128
        }
        val lastBlock = ByteArray(128)
        val rem = input.size - pos
        System.arraycopy(input, pos, lastBlock, 0, rem)
        total += rem
        blake2bCompress(h, lastBlock, 0, total, isLast = true)

        val out = ByteArray(outLen)
        for (i in 0 until outLen) {
            out[i] = ((h[i ushr 3] ushr (8 * (i and 7))) and 0xffL).toByte()
        }
        return out
    }

    private fun blake2bCompress(h: LongArray, block: ByteArray, off: Int, t: Long, isLast: Boolean) {
        val v = LongArray(16)
        val m = LongArray(16)
        for (i in 0 until 8) {
            v[i] = h[i]
            v[i + 8] = BLAKE2B_IV[i]
        }
        v[12] = v[12] xor t
        if (isLast) v[14] = v[14].inv()

        for (i in 0 until 16) {
            val idx = off + i * 8
            m[i] = (block[idx].toLong() and 0xffL) or
                ((block[idx + 1].toLong() and 0xffL) shl 8) or
                ((block[idx + 2].toLong() and 0xffL) shl 16) or
                ((block[idx + 3].toLong() and 0xffL) shl 24) or
                ((block[idx + 4].toLong() and 0xffL) shl 32) or
                ((block[idx + 5].toLong() and 0xffL) shl 40) or
                ((block[idx + 6].toLong() and 0xffL) shl 48) or
                ((block[idx + 7].toLong() and 0xffL) shl 56)
        }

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
            val s = BLAKE2B_SIGMA[r % 10]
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
}
