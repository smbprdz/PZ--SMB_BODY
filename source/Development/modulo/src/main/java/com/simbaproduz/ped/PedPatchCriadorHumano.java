package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", methodName = "init", strictMatch = true)
public final class PedPatchCriadorHumano {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object criador, @Patch.Argument(0) HumanVisual visual, @Patch.Argument(1) ItemVisuals itens,
            @Patch.Argument(2) ModelInstance modelo) {
        PedEncaixe.criadorHumanoEntra(criador, visual);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object criador, @Patch.Argument(0) HumanVisual visual, @Patch.Argument(1) ItemVisuals itens,
            @Patch.Argument(2) ModelInstance modelo, @Patch.Thrown Throwable erro) {
        PedEncaixe.criadorHumanoSai(criador, visual, modelo, erro);
    }
}
