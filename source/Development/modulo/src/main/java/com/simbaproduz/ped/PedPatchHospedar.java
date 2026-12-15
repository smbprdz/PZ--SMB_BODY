package com.simbaproduz.ped;

import com.simbaproduz.ped.hospedar.Hospedar;
import me.zed_0xff.zombie_buddy.Patch;

@Patch(className = "zombie.network.CoopMaster", methodName = "getGarbageCollector", strictMatch = true)
public final class PedPatchHospedar {
    @Patch.OnExit
    public static void sair(@Patch.Return(readOnly = false) String coletor) {
        coletor = Hospedar.coletor(coletor);
    }
}
