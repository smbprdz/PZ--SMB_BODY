package com.simbaproduz.ped.runtime;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import zombie.characters.SurvivorDesc;
import zombie.characters.WornItems.BodyLocationGroup;
import zombie.characters.WornItems.BodyLocations;
import zombie.characters.WornItems.WornItems;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.population.ClothingItem;
import zombie.core.skinnedmodel.population.PopTemplateManager;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.inventory.InventoryItem;

public final class PedPreviaRoupa {
    private static final Map<Object, Object> DESCS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Integer> REFEITOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicLong REFACOES = new AtomicLong();
    private static final Map<Object, String> ALINHADOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicLong PELO_NIVEL = new AtomicLong();
    private static volatile Fonte fonte = new DoJogo();

    private PedPreviaRoupa() {
    }

    interface Fonte {
        Object desc(Object visual) throws ReflectiveOperationException;

        int prontas(Object desc);

        int noBoneco(Object boneco) throws ReflectiveOperationException;

        void refazer(Object boneco, Object desc);

        PedRoupaNivel.Resumo nivel(Object boneco);

        void refazerSemDesc(Object boneco);

        String texto(Object boneco, Object desc) throws ReflectiveOperationException;
    }

    private static final class DoJogo implements Fonte {
        private static volatile Field dono;
        private static volatile Field itens;

        private static Field campo(Class<?> classe, String nome) throws ReflectiveOperationException {
            Field f = classe.getDeclaredField(nome);
            f.setAccessible(true);
            return f;
        }

        private static ItemVisuals doBoneco(Object boneco) throws ReflectiveOperationException {
            Field f = itens;
            if (f == null) {
                f = campo(AnimatedModel.class, "itemVisuals");
                itens = f;
            }
            return (ItemVisuals) f.get(boneco);
        }

        @Override
        public Object desc(Object visual) throws ReflectiveOperationException {
            if (!(visual instanceof HumanVisual)) {
                return null;
            }
            Field f = dono;
            if (f == null) {
                f = campo(HumanVisual.class, "owner");
                dono = f;
            }
            Object quem = f.get(visual);
            return quem instanceof SurvivorDesc ? quem : null;
        }

        @Override
        public int prontas(Object desc) {
            WornItems vestidas = ((SurvivorDesc) desc).getWornItems();
            int prontas = 0;
            for (int i = 0; i < vestidas.size(); i++) {
                InventoryItem item = vestidas.get(i).getItem();
                ClothingItem roupa = item == null ? null : item.getClothingItem();
                if (roupa != null && roupa.isReady()) {
                    prontas++;
                }
            }
            return prontas;
        }

        @Override
        public int noBoneco(Object boneco) throws ReflectiveOperationException {
            ItemVisuals lista = doBoneco(boneco);
            return lista == null ? 0 : lista.size();
        }

        @Override
        public void refazer(Object boneco, Object desc) {
            ((AnimatedModel) boneco).setSurvivorDesc((SurvivorDesc) desc);
        }

        @Override
        public PedRoupaNivel.Resumo nivel(Object boneco) {
            AnimatedModel animado = (AnimatedModel) boneco;
            return PedRoupaNivel.conferir(animado.getModelInstance(), PedPrevia.semente(animado));
        }

        @Override
        public void refazerSemDesc(Object boneco) {
            ((AnimatedModel) boneco).clothingItemChanged(null);
        }

        @Override
        public String texto(Object boneco, Object desc) throws ReflectiveOperationException {
            AnimatedModel animado = (AnimatedModel) boneco;
            ItemVisuals lista = doBoneco(animado);
            int vestidas = desc == null ? -1 : ((SurvivorDesc) desc).getWornItems().size();
            int prontas = desc == null ? -1 : prontas(desc);
            int esperadas = 0;
            int desenhadas = 0;
            BodyLocationGroup grupo = BodyLocations.getGroup("Human");
            ModelInstance corpo = animado.getModelInstance();
            for (int i = 0; lista != null && i < lista.size(); i++) {
                ItemVisual iv = lista.get(i);
                ClothingItem roupa = iv == null ? null : iv.getClothingItem();
                String malha = roupa == null || !roupa.isReady() ? null : roupa.getModel(animado.isFemale());
                if (malha == null || malha.isBlank() || PopTemplateManager.instance.isItemModelHidden(grupo, lista, iv)) {
                    continue;
                }
                esperadas++;
                for (int k = 0; corpo != null && k < corpo.sub.size(); k++) {
                    ModelInstance peca = corpo.sub.get(k);
                    if (peca != null && peca.getItemVisual() == iv && peca.model != null) {
                        desenhadas++;
                        break;
                    }
                }
            }
            return ";vestidas=" + vestidas + ";vestidas_prontas=" + prontas + ";no_boneco=" + (lista == null ? 0 : lista.size()) + ";roupas_3d="
                    + desenhadas + ";roupas_3d_esperadas=" + esperadas;
        }
    }

    static void fonte(Fonte outra) {
        fonte = outra == null ? new DoJogo() : outra;
    }

    static void lembrar(Object boneco, Object visual) {
        try {
            Object desc = fonte.desc(visual);
            if (desc != null) {
                DESCS.put(boneco, desc);
            }
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        }
    }

    static void esquecer(Object boneco) {
        DESCS.remove(boneco);
        REFEITOS.remove(boneco);
        ALINHADOS.remove(boneco);
    }

    static void zerar() {
        DESCS.clear();
        REFEITOS.clear();
        ALINHADOS.clear();
        REFACOES.set(0L);
        PELO_NIVEL.set(0L);
    }

    public static void alinhar(Object boneco) {
        try {
            Fonte f = fonte;
            PedRoupaNivel.Resumo r = f.nivel(boneco);
            if (r.erradas == 0) {
                ALINHADOS.remove(boneco);
                return;
            }
            String chave = r.esperada + "#" + r.chave;
            if (chave.equals(ALINHADOS.get(boneco))) {
                return;
            }
            ALINHADOS.put(boneco, chave);
            PELO_NIVEL.incrementAndGet();
            PedRoupaGancho.registrar("[SMB PED] previa: roupa fora do nivel do corpo " + r.corpo + " (esperada " + (r.esperada.isEmpty() ? "-" : r.esperada)
                    + "): " + r.lista + "; boneco refeito");
            Object desc = DESCS.get(boneco);
            if (desc != null) {
                f.refazer(boneco, desc);
            } else {
                f.refazerSemDesc(boneco);
            }
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        }
    }

    static Object desc(Object boneco) {
        return DESCS.get(boneco);
    }

    public static void vestir(Object boneco) {
        Object desc = DESCS.get(boneco);
        if (desc == null) {
            return;
        }
        try {
            Fonte f = fonte;
            int prontas = f.prontas(desc);
            if (prontas <= f.noBoneco(boneco)) {
                REFEITOS.remove(boneco);
                return;
            }
            Integer ja = REFEITOS.get(boneco);
            if (ja != null && ja == prontas) {
                return;
            }
            REFEITOS.put(boneco, prontas);
            REFACOES.incrementAndGet();
            f.refazer(boneco, desc);
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        }
    }

    static String texto(Object boneco) {
        try {
            return fonte.texto(boneco, DESCS.get(boneco)) + ";roupa_refeita=" + REFACOES.get() + ";roupa_refeita_pelo_nivel=" + PELO_NIVEL.get();
        } catch (Throwable erro) {
            return ";vestidas=-1;vestidas_prontas=-1;no_boneco=-1;roupas_3d=-1;roupas_3d_esperadas=-1;roupa_refeita=" + REFACOES.get()
                    + ";roupa_refeita_pelo_nivel=" + PELO_NIVEL.get();
        }
    }
}
