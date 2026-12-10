package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "fmod.javafmod", methodName = "FMOD_Sound_GetData", strictMatch = true)
public final class PedPatchMicrofone {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(0) long som, @Patch.Argument(1) Object buffer, @Patch.Argument(2) Object dados) {
        PedEncaixe.microfoneEntra(buffer, dados);
    }

    @Patch.OnExit
    public static void sair(@Patch.Argument(0) long som, @Patch.Argument(1) Object buffer, @Patch.Argument(2) Object dados,
            @Patch.Return int resultado) {
        PedEncaixe.microfoneSai(resultado);
    }
}
