package com.linkyoshi90.harmontide.paint;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Python's random.Random (the Mersenne Twister and CPython's seeding), so the paints the game bakes (PaintGen) scatter their
 * sparkles, drips and sprinkles exactly where tools/gen_paints.py did.
 */
final class PyRandom {
    private static final int N = 624, M = 397;
    private final int[] mt = new int[N];
    private int mti;

    PyRandom(long seed) {
        BigInteger n = BigInteger.valueOf(seed).abs();
        this.seedArray(words(n));
    }

    /** A str seed: CPython hashes it, the text's bytes followed by their SHA-512. */
    PyRandom(String seed) {
        byte[] text = seed.getBytes(StandardCharsets.UTF_8);
        byte[] digest;
        try {
            digest = MessageDigest.getInstance("SHA-512").digest(text);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        byte[] all = new byte[text.length + digest.length];
        System.arraycopy(text, 0, all, 0, text.length);
        System.arraycopy(digest, 0, all, text.length, digest.length);
        this.seedArray(words(new BigInteger(1, all)));
    }

    /** The number as 32-bit words, least significant first ([0] for zero). */
    private static int[] words(BigInteger n) {
        int count = Math.max(1, (n.bitLength() + 31) / 32);
        int[] key = new int[count];
        for (int i = 0; i < count; i++) key[i] = n.shiftRight(32 * i).intValue();
        return key;
    }

    private void initGenrand(int s) {
        this.mt[0] = s;
        for (this.mti = 1; this.mti < N; this.mti++) {
            this.mt[this.mti] = 1812433253 * (this.mt[this.mti - 1] ^ (this.mt[this.mti - 1] >>> 30)) + this.mti;
        }
    }

    private void seedArray(int[] key) {
        this.initGenrand(19650218);
        int i = 1, j = 0;
        for (int k = Math.max(N, key.length); k > 0; k--) {
            this.mt[i] = (this.mt[i] ^ ((this.mt[i - 1] ^ (this.mt[i - 1] >>> 30)) * 1664525)) + key[j] + j;
            i++;
            j++;
            if (i >= N) {
                this.mt[0] = this.mt[N - 1];
                i = 1;
            }
            if (j >= key.length) j = 0;
        }
        for (int k = N - 1; k > 0; k--) {
            this.mt[i] = (this.mt[i] ^ ((this.mt[i - 1] ^ (this.mt[i - 1] >>> 30)) * 1566083941)) - i;
            i++;
            if (i >= N) {
                this.mt[0] = this.mt[N - 1];
                i = 1;
            }
        }
        this.mt[0] = 0x80000000;
    }

    private int next() {
        if (this.mti >= N) {
            int kk;
            for (kk = 0; kk < N - M; kk++) {
                int y = (this.mt[kk] & 0x80000000) | (this.mt[kk + 1] & 0x7fffffff);
                this.mt[kk] = this.mt[kk + M] ^ (y >>> 1) ^ ((y & 1) != 0 ? 0x9908b0df : 0);
            }
            for (; kk < N - 1; kk++) {
                int y = (this.mt[kk] & 0x80000000) | (this.mt[kk + 1] & 0x7fffffff);
                this.mt[kk] = this.mt[kk + (M - N)] ^ (y >>> 1) ^ ((y & 1) != 0 ? 0x9908b0df : 0);
            }
            int y = (this.mt[N - 1] & 0x80000000) | (this.mt[0] & 0x7fffffff);
            this.mt[N - 1] = this.mt[M - 1] ^ (y >>> 1) ^ ((y & 1) != 0 ? 0x9908b0df : 0);
            this.mti = 0;
        }
        int y = this.mt[this.mti++];
        y ^= y >>> 11;
        y ^= (y << 7) & 0x9d2c5680;
        y ^= (y << 15) & 0xefc60000;
        y ^= y >>> 18;
        return y;
    }

    /** random.random(): a double in [0, 1). */
    double random() {
        long a = (this.next() & 0xFFFFFFFFL) >>> 5, b = (this.next() & 0xFFFFFFFFL) >>> 6;
        return (a * 67108864.0 + b) * (1.0 / 9007199254740992.0);
    }

    /** random.randrange(n) for a small n. */
    int randrange(int n) {
        int k = 32 - Integer.numberOfLeadingZeros(n);
        int r;
        do {
            r = (int) ((this.next() & 0xFFFFFFFFL) >>> (32 - k));
        } while (r >= n);
        return r;
    }
}
