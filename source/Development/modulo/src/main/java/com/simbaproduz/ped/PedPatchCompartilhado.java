package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.animation.AnimationPlayer", methodName = "updateAnimation_SharedSkeleTrack", strictMatch = true)
public final class PedPatchCompartilhado {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object jogador, @Patch.Argument(0) Object faixa, @Patch.Argument(1) float passo,
            @Patch.Argument(2) float tempo) {
        PedEncaixe.compartilhadoEntra(jogador);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.Argument(0) Object faixa, @Patch.Argument(1) float passo, @Patch.Argument(2) float tempo) {
        PedEncaixe.compartilhadoSai();
    }
}
