package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.ModelManager", methodName = "create", strictMatch = true)
public final class PedPatchCriacao {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object gerente) {
        PedEncaixe.criacaoEntra();
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object gerente) {
        PedEncaixe.criacaoSai();
    }
}
