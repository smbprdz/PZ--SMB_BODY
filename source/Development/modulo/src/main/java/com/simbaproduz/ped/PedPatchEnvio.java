package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.core.raknet.UdpConnection", methodName = "getConnectedGUID", strictMatch = true)
public final class PedPatchEnvio {
    @Patch.OnExit
    public static void sair() {
        PedEncaixe.envio();
    }
}
