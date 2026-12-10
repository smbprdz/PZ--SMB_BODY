package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.textures.SmartTexture", methodName = "calculate", strictMatch = true)
public final class PedPatchCalculo {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object textura) {
        PedEncaixe.calculo(textura);
    }
}
