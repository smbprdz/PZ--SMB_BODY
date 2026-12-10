package com.simbaproduz.ped.runtime;

import java.util.concurrent.atomic.AtomicLong;
import zombie.core.skinnedmodel.model.CharacterMask;
import zombie.core.skinnedmodel.model.ModelInstance;

public final class PedRoupaMascara {
    private static final AtomicLong SOB_A_ROUPA = new AtomicLong();
    private static final AtomicLong AVISOS = new AtomicLong();
    private static volatile boolean ligada = true;

    private PedRoupaMascara() {
    }

    public static void ligar(boolean valor) {
        ligada = valor;
    }

    public static boolean ligada() {
        return ligada;
    }

    public static CharacterMask mascara(CharacterMask daCamada, ModelInstance instancia, CharacterMask doCorpo) {
        if (!ligada || instancia != null || doCorpo == null) {
            return daCamada;
        }
        SOB_A_ROUPA.incrementAndGet();
        if (AVISOS.getAndIncrement() == 0) {
            PedRoupaGancho.console("[SMB PED] roupa: visual do corpo so de textura segue a mascara da roupa, como a pele");
        }
        return doCorpo;
    }

    public static String pasta(String daCamada, ModelInstance instancia, String doCorpo) {
        if (!ligada || instancia != null || doCorpo == null) {
            return daCamada;
        }
        return doCorpo;
    }

    static String resumo() {
        return "visuais_sob_mascara:" + SOB_A_ROUPA.get();
    }

    static void zerar() {
        SOB_A_ROUPA.set(0L);
        AVISOS.set(0L);
    }
}
