package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.visual.AnimalVisual;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", methodName = "init", strictMatch = true)
public final class PedPatchCriadorAnimal {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object criador, @Patch.Argument(0) AnimalVisual visual, @Patch.Argument(1) ModelInstance modelo) {
        PedEncaixe.criadorAnimal(criador);
    }
}
