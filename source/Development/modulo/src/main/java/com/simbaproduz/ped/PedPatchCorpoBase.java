package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.model.ModelMesh;

@Patch(className = "zombie.core.skinnedmodel.ModelManager", methodName = "loadModel", strictMatch = true)
public final class PedPatchCorpoBase {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(value = 0, readOnly = false) String malha, @Patch.Argument(1) String textura,
            @Patch.Argument(2) ModelMesh animacoes) {
        malha = PedEncaixe.corpoBase(malha);
    }
}
