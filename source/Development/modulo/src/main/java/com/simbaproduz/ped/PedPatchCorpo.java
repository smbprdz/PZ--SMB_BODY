package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.model.Model;

@Patch(className = "zombie.core.skinnedmodel.ModelManager", methodName = "getBodyModel", strictMatch = true)
public final class PedPatchCorpo {
    @Patch.OnExit
    public static void sair(@Patch.Argument(0) IsoGameCharacter personagem, @Patch.Return(readOnly = false) Model modelo) {
        modelo = (Model) PedEncaixe.corpo(modelo, personagem);
    }
}
