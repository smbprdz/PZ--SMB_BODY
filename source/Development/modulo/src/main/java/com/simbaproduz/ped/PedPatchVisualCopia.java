package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.visual.BaseVisual;

@Patch(className = "zombie.core.skinnedmodel.visual.HumanVisual", methodName = "copyFrom", strictMatch = true)
public final class PedPatchVisualCopia {
    @Patch.OnExit
    public static void sair(@Patch.This Object visual, @Patch.Argument(0) BaseVisual origem) {
        if (origem != null) {
            PedEncaixe.visualNormalizar(visual);
        }
    }
}
