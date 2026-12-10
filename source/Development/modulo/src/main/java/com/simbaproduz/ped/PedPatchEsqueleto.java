package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "updateModelTransformsInternal", strictMatch = true)
public final class PedPatchEsqueleto {
    @Patch.OnExit
    public static void sair(@Patch.This Object jogador) {
        PedEncaixe.esqueleto(jogador);
    }
}
