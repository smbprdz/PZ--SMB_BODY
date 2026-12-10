package com.simbaproduz.ped.runtime;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import zombie.characters.SurvivorDesc;
import zombie.core.ImmutableColor;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;

public final class PedPrevia {
    static final String MARCADOR = "Base.SMB_PED_Marcador";
    static final int NIVEIS_FORMA = 3;
    static final int ALTURA_PRIMEIRO_BYTE = 188;
    static final int ALTURA_PASSO_BYTE = 3;
    static final int ALTURA_DEGRAUS = 9;
    static final float ALTURA_UNIDADE = 200f;
    static final int FORCA_MAX = 10;
    static final String PREFIXO_DO_PED = "Base.SMB_PED_";
    private static final Map<Object, Integer> BONECOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicLong QUADROS = new AtomicLong();
    private static volatile int ultimaSemente;
    private static volatile int ultimaRegistrada;
    private static volatile float ultimaEscala = Float.NaN;
    private static volatile WeakReference<AnimatedModel> ultimo = new WeakReference<>(null);
    private static volatile WeakReference<AnimatedModel> desenhado = new WeakReference<>(null);

    private PedPrevia() {
    }

    public record Marcador(int codigo, int peso, int forca, int alturaByte) {
        int corpo() {
            return codigo / (NIVEIS_FORMA * NIVEIS_FORMA);
        }
    }

    static int byteDoCanal(float valor) {
        return Math.max(0, Math.min(255, Math.round(valor * 255f - 0.25f)));
    }

    static Marcador ler(HumanVisual visual) {
        if (visual == null) {
            return null;
        }
        ItemVisuals lista = visual.getBodyVisuals();
        for (int i = 0; i < lista.size(); i++) {
            ItemVisual item = lista.get(i);
            if (item == null || !MARCADOR.equals(item.getItemType())) {
                continue;
            }
            ImmutableColor tinta = item.getTint();
            if (tinta == null) {
                return new Marcador(item.getBaseTexture(), 0, 0, 0);
            }
            return new Marcador(item.getBaseTexture(), byteDoCanal(tinta.getRedFloat()), byteDoCanal(tinta.getGreenFloat()),
                    byteDoCanal(tinta.getBlueFloat()));
        }
        return null;
    }

    static float altura(int alturaByte) {
        int deslocado = alturaByte - ALTURA_PRIMEIRO_BYTE;
        if (deslocado < 0 || deslocado % ALTURA_PASSO_BYTE != 0 || deslocado / ALTURA_PASSO_BYTE >= ALTURA_DEGRAUS) {
            return PedRegua.ALTURA_JOGADOR;
        }
        return alturaByte / ALTURA_UNIDADE;
    }

    static int semente(Marcador m, boolean mulher) {
        if (m == null || m.codigo() < 0 || m.corpo() != PedRegua.CORPO_SMB) {
            return 0;
        }
        boolean conhecido = m.peso() > 0;
        double kg = conhecido ? m.peso() : PedFisico.KG_NORMAL;
        int forca = conhecido ? Math.min(m.forca(), FORCA_MAX) : (int) PedFisico.FORCA_NORMAL;
        int ficha = PedFaixa.atualizar(0, kg, forca, mulher);
        return PedFaixa.comAltura(ficha, altura(m.alturaByte()));
    }

    static int sementeDoVisual(HumanVisual humano) {
        if (humano == null || humano.isZombie() || humano.isSkeleton()) {
            return 0;
        }
        return semente(ler(humano), humano.isFemale());
    }

    public static void registrar(Object boneco, Object visual) {
        if (!(boneco instanceof AnimatedModel animado)) {
            return;
        }
        int semente = 0;
        if (visual instanceof HumanVisual humano && animado.getCharacter() == null && animado.getGrappleable() == null) {
            semente = sementeDoVisual(humano);
        }
        if (semente == 0) {
            BONECOS.remove(animado);
            PedPreviaRoupa.esquecer(animado);
        } else {
            BONECOS.put(animado, semente);
            PedPreviaRoupa.lembrar(animado, visual);
            ultimaRegistrada = semente;
            ultimo = new WeakReference<>(animado);
        }
    }

    public static int semente(Object boneco) {
        Integer semente = BONECOS.get(boneco);
        return semente == null ? 0 : semente;
    }

    static int semente(SurvivorDesc desc) {
        return desc == null ? 0 : sementeDoVisual(desc.getHumanVisual());
    }

    static boolean tem(Object boneco) {
        return BONECOS.containsKey(boneco);
    }

    static void bonecos(List<Object> saida) {
        synchronized (BONECOS) {
            saida.addAll(BONECOS.keySet());
        }
    }

    static void desenhou(AnimatedModel animado) {
        if (desenhado.get() != animado) {
            desenhado = new WeakReference<>(animado);
        }
    }

    static Object dono(AnimatedModel animado) {
        return BONECOS.containsKey(animado) ? animado : null;
    }

    static void aplicou(Object dono, int semente, float escala) {
        if (dono instanceof AnimatedModel) {
            ultimaSemente = semente;
            ultimaEscala = escala;
            QUADROS.incrementAndGet();
        }
    }

    static void esquecer() {
        BONECOS.clear();
        QUADROS.set(0L);
        ultimaSemente = 0;
        ultimaRegistrada = 0;
        ultimaEscala = Float.NaN;
        ultimo = new WeakReference<>(null);
        desenhado = new WeakReference<>(null);
        PedPreviaRoupa.zerar();
    }

    static String roupas(ModelInstance corpo) {
        int roupas = 0;
        int doNivel = 0;
        int estaticas = 0;
        if (corpo != null) {
            for (int i = 0; i < corpo.sub.size(); i++) {
                ModelInstance peca = corpo.sub.get(i);
                ItemVisual item = peca == null ? null : peca.getItemVisual();
                String tipo = item == null ? null : item.getItemType();
                if (tipo == null || tipo.startsWith(PREFIXO_DO_PED) || peca.model == null) {
                    continue;
                }
                roupas++;
                if (peca.model.isStatic) {
                    estaticas++;
                    continue;
                }
                String caminho = peca.model.mesh == null || peca.model.mesh.getPath() == null ? null : peca.model.mesh.getPath().getPath();
                if (caminho != null && caminho.contains(PedRoupaGancho.MARCA)) {
                    doNivel++;
                }
            }
        }
        return ";roupas=" + roupas + ";roupas_do_nivel=" + doNivel + ";roupas_estaticas=" + estaticas;
    }

    static int pronto(AnimatedModel animado) {
        try {
            return animado.isReadyToRender() ? 1 : 0;
        } catch (RuntimeException erro) {
            return 0;
        }
    }

    static String nivel() {
        AnimatedModel visto = desenhado.get();
        AnimatedModel animado = visto != null && tem(visto) ? visto : ultimo.get();
        if (animado == null || !tem(animado)) {
            return ";nivel=nenhum;malha=nenhum;pronto=0;roupas=0;roupas_do_nivel=0;roupas_estaticas=0;vestidas=-1;vestidas_prontas=-1;no_boneco=-1"
                    + ";roupas_3d=-1;roupas_3d_esperadas=-1;roupa_refeita=0;roupa_refeita_pelo_nivel=0;roupa_esperada=-;roupa_corpo=nenhum;roupa_pecas=-"
                    + ";roupa_ajustadas=0;roupa_do_jogo=0;roupa_sem_ajuste=-1;roupa_nivel_errado=-1;roupa_gancho=" + PedRoupaGancho.resumo();
        }
        int semente = semente(animado);
        int indice = PedNiveis.indiceDaSemente(semente);
        ModelInstance corpo = animado.getModelInstance();
        String esperado = indice < 0 ? "nenhum" : PedNiveis.nome(indice);
        String malha = corpo == null ? "nenhum" : PedNiveis.nomeDoModelo(corpo.model);
        return ";nivel=" + esperado + ";malha=" + malha + ";pronto=" + pronto(animado) + roupas(corpo) + PedPreviaRoupa.texto(animado)
                + PedRoupaNivel.conferir(corpo, semente).texto() + ";roupa_gancho=" + PedRoupaGancho.resumo();
    }

    public static String descrever() {
        int bonecos = BONECOS.size();
        int semente = ultimaSemente;
        int registrada = ultimaRegistrada;
        StringBuilder s = new StringBuilder(320);
        s.append(String.format(Locale.ROOT, "bonecos=%d;quadros=%d;escala=%.4f;semente=%d", bonecos, QUADROS.get(), ultimaEscala, semente));
        PedFaixa.Faixa faixa = PedFisico.faixaDaSemente(semente);
        if (faixa != null) {
            s.append(';').append(faixa.texto());
        }
        PedFaixa.Faixa f = PedFisico.faixaDaSemente(registrada);
        s.append(";registrada=").append(registrada);
        if (f != null) {
            s.append(String.format(Locale.ROOT, "/altura=%.3f/kg=%.1f/forca=%.1f/mulher=%d", f.altura(), f.kg(), f.forca(), f.mulher() ? 1 : 0));
        }
        s.append(nivel());
        return s.toString();
    }
}
