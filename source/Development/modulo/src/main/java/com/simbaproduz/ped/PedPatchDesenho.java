package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", methodName = "render", strictMatch = true)
public final class PedPatchDesenho {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object criador, @Patch.Local("smbPedPronto") boolean antes) {
        antes = PedEncaixe.desenhoEntra(criador);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object criador, @Patch.Local("smbPedPronto") boolean antes, @Patch.Thrown Throwable erro) {
        PedEncaixe.desenhoSai(criador, antes, erro);
    }
}
