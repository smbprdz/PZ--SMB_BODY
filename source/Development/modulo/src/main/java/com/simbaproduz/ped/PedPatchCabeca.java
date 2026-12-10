package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.SkinningData;

@Patch(className = "viewpoint.models.ModelCapture", methodName = "collapse", strictMatch = true)
public final class PedPatchCabeca {
    @Patch.OnExit
    public static void sair(@Patch.Argument(0) Object desenhos, @Patch.Argument(1) int primeiro, @Patch.Argument(2) int limite,
            @Patch.Argument(3) SkinningData dados, @Patch.Argument(4) AnimationPlayer jogador) {
        PedEncaixe.cabeca(desenhos, primeiro, limite, dados, jogador);
    }
}
