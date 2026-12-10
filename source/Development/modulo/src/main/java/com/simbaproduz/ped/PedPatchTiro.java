package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.physics.BallisticsTarget", methodName = "getBoneTransforms", strictMatch = true)
public final class PedPatchTiro {
    @Patch.OnExit
    public static void sair(@Patch.This Object alvo) {
        PedEncaixe.tiro(alvo);
    }
}
