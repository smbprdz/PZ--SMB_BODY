package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.raknet.VoiceManager", methodName = "UpdateVMClient", strictMatch = true)
public final class PedPatchVoz {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object gerente, @Patch.Local("smbPedVoz") long antes) {
        antes = PedEncaixe.vozEntra(gerente);
    }

    @Patch.OnExit(onThrowable = Throwable.class)
    public static void sair(@Patch.This Object gerente, @Patch.Local("smbPedVoz") long antes) {
        PedEncaixe.vozSai(gerente, antes);
    }
}
