package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.characters.animals.IsoAnimal;
import zombie.core.skinnedmodel.visual.BaseVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;

@Patch(className = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel", methodName = "setModelData", strictMatch = true)
public final class PedPatchDadosDoModelo {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object modelo, @Patch.Argument(0) BaseVisual visual, @Patch.Argument(1) ItemVisuals itens,
            @Patch.Argument(2) IsoAnimal animal) {
        PedEncaixe.dadosDoModelo(modelo, visual);
    }
}
