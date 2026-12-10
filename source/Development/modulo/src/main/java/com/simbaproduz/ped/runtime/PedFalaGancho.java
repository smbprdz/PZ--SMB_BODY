package com.simbaproduz.ped.runtime;

public final class PedFalaGancho {
    private static volatile boolean quebrado;

    private PedFalaGancho() {
    }

    public static void recebido(long id, byte[] buf, int n) {
        if (quebrado || buf == null) {
            return;
        }
        try {
            PedFala.pedaco(id, buf, n);
        } catch (Throwable falha) {
            quebrar(falha);
        }
    }

    public static void fimDaPuxada(long id) {
        if (quebrado) {
            return;
        }
        try {
            PedFala.fimDaPuxada(id);
        } catch (Throwable falha) {
            quebrar(falha);
        }
    }

    public static void enviado(long id, byte[] buf, long n) {
        if (quebrado || buf == null) {
            return;
        }
        try {
            PedFala.local(id, buf, n);
        } catch (Throwable falha) {
            quebrar(falha);
        }
    }

    public static void microfoneParou() {
        if (quebrado) {
            return;
        }
        try {
            PedFala.fimDoMicrofone();
        } catch (Throwable falha) {
            quebrar(falha);
        }
    }

    static boolean quebrado() {
        return quebrado;
    }

    static void quebrar(Throwable falha) {
        quebrado = true;
        try {
            PedFala.quebrou(falha);
        } catch (Throwable ignorada) {
            quebrado = true;
        }
    }
}
