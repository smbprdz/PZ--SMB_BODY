package com.simbaproduz.ped;

import java.nio.ByteBuffer;
import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.visual.HumanVisual", methodName = "load", strictMatch = true)
public final class PedPatchVisualCarga {
    @Patch.OnExit
    public static void sair(@Patch.This Object visual, @Patch.Argument(0) ByteBuffer entrada, @Patch.Argument(1) int versao) {
        PedEncaixe.visualNormalizar(visual);
    }
}
