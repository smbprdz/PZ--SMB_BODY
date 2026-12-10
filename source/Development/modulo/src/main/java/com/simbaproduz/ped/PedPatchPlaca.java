package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "viewpoint.render.LivePoseGpu", methodName = "record", strictMatch = true)
public final class PedPatchPlaca {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) int linha, @Patch.Argument(1) Object linhas, @Patch.Argument(2) int quantos) {
        PedEncaixe.placa(linhas);
    }
}
