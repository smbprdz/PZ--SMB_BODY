package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel", methodName = "getAnimationPlayer", strictMatch = true)
public final class PedPatchVinculo {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object modelo, @Patch.Local("smbPedJogador") Object antes) {
        antes = PedEncaixe.jogadorDoModelo(modelo);
    }

    @Patch.OnExit
    public static void sair(@Patch.This Object modelo, @Patch.Local("smbPedJogador") Object antes, @Patch.Return Object agora) {
        PedEncaixe.vinculo(modelo, antes, agora);
    }
}
