package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.raknet.VoiceManager", methodName = "getUserPlaySound", strictMatch = true)
public final class PedPatchOuvinte {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) short indice) {
        PedEncaixe.ouvinte(indice);
    }
}
