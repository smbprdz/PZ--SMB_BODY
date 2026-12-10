package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.skinnedmodel.model.FileTask_LoadMesh", methodName = "getMeshName", strictMatch = true)
public final class PedPatchNomeDaMalha {
    @Patch.OnExit
    public static void sair(@Patch.Return(readOnly = false) String nome) {
        nome = PedEncaixe.nomeDaMalha(nome);
    }
}
