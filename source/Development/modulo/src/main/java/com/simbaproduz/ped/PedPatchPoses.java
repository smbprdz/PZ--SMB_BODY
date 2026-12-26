package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.animation.AnimationPlayer;

@Patch(className = "viewpoint.models.LivePoses", methodName = "record", strictMatch = true)
public final class PedPatchPoses {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) Object vaga, @Patch.Argument(1) AnimationPlayer jogador, @Patch.Argument(2) int ossos,
            @Patch.Argument(3) long tempo) {
        PedEncaixe.placaEntra(vaga, jogador, ossos);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.Argument(0) Object vaga, @Patch.Argument(1) AnimationPlayer jogador, @Patch.Argument(2) int ossos,
            @Patch.Argument(3) long tempo) {
        PedEncaixe.placaSai();
    }
}
