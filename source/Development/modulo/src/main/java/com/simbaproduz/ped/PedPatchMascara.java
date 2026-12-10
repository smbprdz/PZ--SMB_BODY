package com.simbaproduz.ped;

import me.zed_0xff.zombie_buddy.Patch;
import zombie.core.skinnedmodel.model.CharacterMask;

@Patch(className = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator", methodName = "addClothingItem", strictMatch = true)
public final class PedPatchMascara {
    @Patch.OnEnter
    public static void entrar(@Patch.This Object criador, @Patch.Argument(0) Object instancia, @Patch.Argument(1) Object item,
            @Patch.Argument(2) Object roupa, @Patch.Argument(value = 3, readOnly = false) CharacterMask mascara,
            @Patch.Argument(value = 4, readOnly = false) String pasta) {
        if (PedEncaixe.visualDoCorpo(criador, instancia, item)) {
            mascara = (CharacterMask) PedEncaixe.mascaraDoCorpo(criador, mascara);
            pasta = PedEncaixe.pastaDoCorpo(criador, pasta);
        }
    }
}
