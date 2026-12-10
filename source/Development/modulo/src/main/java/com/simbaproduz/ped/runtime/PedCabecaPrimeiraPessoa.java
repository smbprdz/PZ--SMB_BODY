package com.simbaproduz.ped.runtime;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.lwjgl.util.vector.Matrix4f;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.SkinningData;

public final class PedCabecaPrimeiraPessoa {
    static final String NOME_DA_CLASSE = "viewpoint.models.ModelCapture";
    static final String METODO = "collapse";
    static final String PREFIXO = "[SMB PED] cabeca na primeira pessoa: ";
    private static final Map<SkinningData, Entrada> CACHE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<String> LINHAS = Collections.synchronizedSet(new HashSet<>());
    private static final AtomicLong CHAMADAS = new AtomicLong();
    private static final AtomicLong ESCONDIDOS = new AtomicLong();
    private static final AtomicLong FALHAS = new AtomicLong();
    private static volatile String estado = "sem_viewpoint";
    private static volatile boolean ligado = true;
    private static volatile int extras;
    private static volatile Entrada ultima;
    private static volatile MethodHandle recolher;
    private static volatile Class<?> donoDoRecolher;

    private PedCabecaPrimeiraPessoa() {
    }

    record Entrada(SkinningData dados, String[] base, String[] nomes) {
    }

    public static String[] ossos(String[] base, SkinningData dados) {
        if (base == null || dados == null || !ligado) {
            return base;
        }
        try {
            CHAMADAS.incrementAndGet();
            Entrada e = ultima;
            if (e != null && e.dados() == dados && e.base() == base) {
                return e.nomes();
            }
            e = CACHE.get(dados);
            if (e == null || e.base() != base) {
                e = new Entrada(dados, base, montar(base, dados));
                CACHE.put(dados, e);
                extras = Math.max(extras, e.nomes().length - base.length);
            }
            ultima = e;
            return e.nomes();
        } catch (RuntimeException erro) {
            FALHAS.incrementAndGet();
            return base;
        }
    }

    public static void esconderExtras(Object desenhos, int primeiro, int limite, SkinningData dados, AnimationPlayer jogador,
            String[] base) {
        if (desenhos == null || dados == null || jogador == null || base == null || base.length == 0 || !ligado) {
            return;
        }
        try {
            int cabeca = jogador.getSkinningBoneIndex(base[0], -1);
            if (cabeca < 0) {
                return;
            }
            String[] nomes = ossos(base, dados);
            if (nomes == base || nomes.length <= base.length) {
                return;
            }
            MethodHandle m = recolher(desenhos.getClass());
            Matrix4f c = jogador.getModelTransformAt(cabeca);
            for (int i = base.length; i < nomes.length; i++) {
                Integer osso = dados.boneIndices.get(nomes[i]);
                if (osso != null && osso < limite) {
                    m.invoke(desenhos, primeiro + osso, c.m03, c.m13, c.m23);
                    ESCONDIDOS.incrementAndGet();
                }
            }
        } catch (VirtualMachineError erro) {
            throw erro;
        } catch (Throwable erro) {
            FALHAS.incrementAndGet();
            linha("falha", "falha ao esconder o que pende da cabeca (" + erro.getClass().getSimpleName() + ")");
        }
    }

    private static MethodHandle recolher(Class<?> classe) throws ReflectiveOperationException {
        MethodHandle m = recolher;
        if (m == null || donoDoRecolher != classe) {
            m = MethodHandles.publicLookup().findVirtual(classe, METODO,
                    MethodType.methodType(void.class, int.class, float.class, float.class, float.class));
            recolher = m;
            donoDoRecolher = classe;
        }
        return m;
    }

    static String[] montar(String[] base, SkinningData dados) {
        Map<String, Integer> indices = dados.boneIndices;
        List<Integer> pais = dados.skeletonHierarchy;
        if (base.length == 0 || indices == null || pais == null) {
            return base;
        }
        Integer cabeca = indices.get(base[0]);
        int total = pais.size();
        if (cabeca == null || cabeca < 0 || cabeca >= total) {
            return base;
        }
        String[] nomeDe = new String[total];
        for (Map.Entry<String, Integer> osso : indices.entrySet()) {
            Integer i = osso.getValue();
            if (i != null && i >= 0 && i < total && osso.getKey() != null) {
                nomeDe[i] = osso.getKey();
            }
        }
        LinkedHashSet<String> nomes = new LinkedHashSet<>(Arrays.asList(base));
        for (int i = 0; i < total; i++) {
            if (nomeDe[i] != null && i != cabeca && desce(i, cabeca, pais)) {
                nomes.add(nomeDe[i]);
            }
        }
        return nomes.size() == base.length ? base : nomes.toArray(new String[0]);
    }

    static boolean desce(int osso, int cabeca, List<Integer> pais) {
        int total = pais.size();
        Integer pai = pais.get(osso);
        for (int passos = 0; pai != null && pai >= 0 && pai < total && passos <= total; passos++) {
            if (pai == cabeca) {
                return true;
            }
            pai = pais.get(pai);
        }
        return false;
    }

    public static void situacao(String valor) {
        estado = valor == null ? "sem_viewpoint" : valor;
    }

    static String conferir(boolean viewpointAtivo) {
        if (!viewpointAtivo && "sem_viewpoint".equals(estado)) {
            linha("sem_viewpoint", "sem o Viewpoint, nada a esconder");
        }
        return estado();
    }

    static String estado() {
        return "estado=" + estado + ";ligado=" + ligado + ";chamadas=" + CHAMADAS.get() + ";escondidos=" + ESCONDIDOS.get()
                + ";extras=" + extras + ";falhas=" + FALHAS.get();
    }

    static boolean ligar(boolean valor) {
        ligado = valor;
        ultima = null;
        return ligado;
    }

    static boolean linhaJaEscrita(String chave) {
        return LINHAS.contains(chave);
    }

    private static void linha(String chave, String texto) {
        if (LINHAS.add(chave)) {
            System.out.println(PREFIXO + texto);
        }
    }
}
