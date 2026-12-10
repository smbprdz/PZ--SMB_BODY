package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "startClip", strictMatch = true)
public final class PedPatchClipe {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object jogador, @Patch.Argument(0) Object clipe, @Patch.Argument(1) boolean laco,
            @Patch.Argument(2) float tempo) {
        PedEncaixe.clipe(jogador, clipe);
    }
}
