package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.model.SkinningData;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "getSkinTransforms", strictMatch = true)
public final class PedPatchPele {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object jogador, @Patch.Argument(0) SkinningData dados) {
        PedEncaixe.pele(jogador, dados);
    }
}
