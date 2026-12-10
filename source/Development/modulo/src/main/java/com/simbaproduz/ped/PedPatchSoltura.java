package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "onReleased", strictMatch = true)
public final class PedPatchSoltura {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object jogador) {
        PedEncaixe.soltura(jogador);
    }
}
