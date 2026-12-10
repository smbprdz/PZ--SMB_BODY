package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.model.Model;

@Patch(className = "zombie.core.skinnedmodel.visual.HumanVisual", methodName = "getModel", strictMatch = true)
public final class PedPatchVisualModelo {
    @Patch.OnExit
    public static void sair(@Patch.This Object visual, @Patch.Return(readOnly = false) Model modelo) {
        modelo = (Model) PedEncaixe.visualModelo(visual, modelo);
    }
}
