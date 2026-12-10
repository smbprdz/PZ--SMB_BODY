package com.simbaproduz.ped.runtime;

import zombie.characters.IsoPlayer;

final class PedFalaRosto {
    private static boolean quebrado;

    private PedFalaRosto() {
    }

    static boolean somar(PedRosto.Rosto r, double px) {
        if (quebrado) {
            return false;
        }
        Object dono = r.dono.get();
        if (!(dono instanceof IsoPlayer jogador)) {
            return false;
        }
        try {
            PedFala.relatar();
            return PedFala.aplicar(jogador.getOnlineID(), jogador == IsoPlayer.getInstance(), jogador.isSpeek, px, r.atual == PedRosto.NEUTRO,
                    PedFala.agoraNs(), r.boca, r.vis, r.cab);
        } catch (Throwable erro) {
            quebrado = true;
            PedFisico.avisar(erro);
            return false;
        }
    }
}
