package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.animation.AnimationPlayer;

@Patch(className = "zombie.core.skinnedmodel.ModelManager", methodName = "newAdditionalModelInstance", strictMatch = true)
public final class PedPatchRoupa {
    @Patch.OnEnter
    public static void entrar(@Patch.Argument(value = 0, readOnly = false) String malha, @Patch.Argument(1) String textura,
            @Patch.Argument(2) IsoGameCharacter personagem, @Patch.Argument(3) AnimationPlayer jogador,
            @Patch.Argument(4) String sombreador) {
        malha = PedEncaixe.roupa(malha, textura, personagem, jogador, sombreador);
    }
}
