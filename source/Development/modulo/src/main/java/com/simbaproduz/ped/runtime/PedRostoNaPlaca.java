package com.simbaproduz.ped.runtime;

import java.util.concurrent.atomic.AtomicLong;
import zombie.core.skinnedmodel.animation.AnimationPlayer;

public final class PedRostoNaPlaca {
    static final String NOME_DA_CLASSE = "viewpoint.models.LivePoses";
    static final String PREFIXO = "[SMB PED] rosto na pose da placa: ";
    private static final AtomicLong CHAMADAS = new AtomicLong();
    private static final AtomicLong FALHAS = new AtomicLong();
    private static volatile String estado = "sem_viewpoint";
    private static volatile boolean avisado;

    private PedRostoNaPlaca() {
    }

    public static void copia(AnimationPlayer jogador, float[] linhas, int ossos) {
        try {
            PedOssosDoRosto.naCopia(jogador, linhas, ossos);
            CHAMADAS.incrementAndGet();
        } catch (VirtualMachineError erro) {
            throw erro;
        } catch (Throwable erro) {
            FALHAS.incrementAndGet();
            if (!avisado) {
                avisado = true;
                System.out.println(PREFIXO + "falha ao prender o rosto na copia (" + erro.getClass().getSimpleName() + ")");
            }
        }
    }

    public static void situacao(String valor) {
        estado = valor == null ? "sem_viewpoint" : valor;
    }

    public static String estado() {
        return "estado=" + estado + ";chamadas=" + CHAMADAS.get() + ";falhas=" + FALHAS.get() + ";rostos="
                + PedOssosDoRosto.copias();
    }
}
