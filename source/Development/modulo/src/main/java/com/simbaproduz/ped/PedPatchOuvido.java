package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "fmod.javafmod", methodName = "FMOD_System_RAWPlayData", strictMatch = true)
public final class PedPatchOuvido {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) long som, @Patch.Argument(1) Object buffer, @Patch.Argument(2) long tamanho) {
        PedEncaixe.ouvido(buffer, tamanho);
    }
}
