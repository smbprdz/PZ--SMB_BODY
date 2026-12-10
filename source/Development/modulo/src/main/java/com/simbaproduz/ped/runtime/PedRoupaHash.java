package com.simbaproduz.ped.runtime;

final class PedRoupaHash {
    private long a;
    private long b;
    private long n;

    PedRoupaHash() {
        reiniciar();
    }

    PedRoupaHash reiniciar() {
        a = 0x243F6A8885A308D3L;
        b = 0x13198A2E03707344L;
        n = 0L;
        return this;
    }

    void longo(long x) {
        a = Long.rotateLeft(a ^ x * 0x9E3779B97F4A7C15L, 27) * 0xC2B2AE3D27D4EB4FL + 0x165667B19E3779F9L;
        b = Long.rotateLeft(b + (x ^ 0xD6E8FEB86659FD93L) * 0xFF51AFD7ED558CCDL, 31) * 0xC4CEB9FE1A85EC53L;
        n++;
    }

    void inteiro(int x) {
        longo(x);
    }

    void doubles(double[] d) {
        inteiro(d.length);
        for (double x : d) {
            longo(Double.doubleToRawLongBits(x));
        }
    }

    void ints(int[] v) {
        inteiro(v.length);
        for (int x : v) {
            longo(x);
        }
    }

    void booleanos(boolean[] v) {
        inteiro(v.length);
        long w = 0L;
        int k = 0;
        for (boolean x : v) {
            w = w << 1 | (x ? 1L : 0L);
            if (++k == 64) {
                longo(w);
                w = 0L;
                k = 0;
            }
        }
        longo(w);
    }

    void texto(String s) {
        inteiro(s.length());
        for (int i = 0; i < s.length(); i++) {
            longo(s.charAt(i));
        }
    }

    private static long misturar(long x) {
        x ^= x >>> 33;
        x *= 0xFF51AFD7ED558CCDL;
        x ^= x >>> 33;
        x *= 0xC4CEB9FE1A85EC53L;
        x ^= x >>> 33;
        return x;
    }

    long primeiro() {
        return misturar(a ^ n * 0x9E3779B97F4A7C15L ^ Long.rotateLeft(b, 17));
    }

    long segundo() {
        return misturar(b ^ n ^ Long.rotateLeft(a, 41));
    }

    long[] valor() {
        return new long[]{primeiro(), segundo()};
    }
}
