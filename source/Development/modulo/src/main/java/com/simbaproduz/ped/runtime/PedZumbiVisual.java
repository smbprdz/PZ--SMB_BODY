package com.simbaproduz.ped.runtime;

import java.util.Set;
import zombie.core.skinnedmodel.population.PopTemplateManager;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;

public final class PedZumbiVisual {
    private static final Set<String> PECAS_HUMANAS = Set.of(
            "Base.SMB_PED_Branco", "Base.SMB_PED_Olhar",
            "Base.SMB_PED_Expressao0", "Base.SMB_PED_Expressao1", "Base.SMB_PED_Expressao2",
            "Base.SMB_PED_Expressao3", "Base.SMB_PED_Expressao4",
            "Base.SMB_PED_KateBranco", "Base.SMB_PED_KateOlhar",
            "Base.SMB_PED_KateExpressao0", "Base.SMB_PED_KateExpressao1", "Base.SMB_PED_KateExpressao2",
            "Base.SMB_PED_KateExpressao3", "Base.SMB_PED_KateExpressao4");
    private static final int BASE_REANIMADO = 0x20000000;

    private PedZumbiVisual() {
    }

    public static void normalizar(HumanVisual visual, String peleNomeada) {
        if (!visual.isZombie()) {
            return;
        }
        if (!visual.getBodyVisuals().removeIf(PedZumbiVisual::pecaHumana)) {
            return;
        }
        if (peleNomeada != null && (PopTemplateManager.instance.maleSkins.contains(peleNomeada)
                || PopTemplateManager.instance.femaleSkins.contains(peleNomeada))) {
            visual.setSkinTextureName(null);
        }
        if (visual.getSkinTextureIndex() < 0) {
            visual.setSkinTextureIndex(0);
        }
    }

    private static boolean pecaHumana(ItemVisual item) {
        String tipo = item.getItemType();
        return tipo != null && PECAS_HUMANAS.contains(tipo);
    }

    static int semente(HumanVisual visual, boolean mulher) {
        int semente = BASE_REANIMADO | Math.max(0, visual.getSkinTextureIndex()) & 0x7fff;
        return mulher ? semente | Integer.MIN_VALUE : semente;
    }
}
