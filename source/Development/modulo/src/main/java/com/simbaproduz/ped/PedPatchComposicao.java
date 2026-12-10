package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", methodName = "createFullCharacterTexture", strictMatch = true)
public final class PedPatchComposicao {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object criador) {
        PedEncaixe.composicaoEntra(criador);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object criador) {
        PedEncaixe.composicaoSai();
    }
}
