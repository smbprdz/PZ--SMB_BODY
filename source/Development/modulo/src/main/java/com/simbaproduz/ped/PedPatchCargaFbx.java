package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.model.jassimp.ProcessedAiScene;

@Patch(className = "zombie.core.skinnedmodel.model.FileTask_LoadMesh", methodName = "loadFBX", strictMatch = true)
public final class PedPatchCargaFbx {
    @Patch.OnExit
    public static void sair(@Patch.This Object tarefa, @Patch.Return(readOnly = false) ProcessedAiScene cena) {
        cena = (ProcessedAiScene) PedEncaixe.carga(tarefa, cena);
    }
}
