package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.ModelManager", methodName = "update", strictMatch = true)
public final class PedPatchQuadro {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object gerente) {
        PedEncaixe.quadro(gerente);
    }
}
