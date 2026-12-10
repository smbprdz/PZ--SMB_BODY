package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.textures.SmartTexture", methodName = "addTexture", strictMatch = true)
public final class PedPatchPeleBase {
    @Patch.OnExit
    public static void sair(@Patch.This Object textura, @Patch.Argument(0) String nome, @Patch.Argument(1) int categoria,
            @Patch.Argument(2) Object cor, @Patch.Argument(3) float matiz) {
        PedEncaixe.depoisDaPele(textura);
    }
}
