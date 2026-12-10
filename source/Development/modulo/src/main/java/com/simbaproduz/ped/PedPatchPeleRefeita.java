package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "UpdateSkinTransforms", strictMatch = true)
public final class PedPatchPeleRefeita {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object jogador) {
        PedEncaixe.peleRefeita(jogador);
    }
}
