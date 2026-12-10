package com.simbaproduz.ped.runtime;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.lwjgl.util.vector.Matrix4f;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.animation.Keyframe;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.network.GameServer;

public final class PedOssosDoRosto {
    public static final String[] OSSOS = {"SMB_LabioCima", "SMB_CantoD", "SMB_CantoE", "SMB_SobrancelhaD", "SMB_SobrancelhaE",
            "SMB_Mandibula", "SMB_LabioBaixo"};
    static final double CM = 182.0;
    private static final double PERTO = 1e-5;
    private static final int VAGAS = 256;
    private static final Map<SkinningData, Plano> PLANOS = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final Plano[] RAPIDO = new Plano[VAGAS];
    private static volatile boolean ligado = true;
    private static volatile Field listaAtual;
    private static volatile Field listaReserva;
    private static volatile Field malhaDaLista;
    private static volatile Field matrizesDaLista;
    private static volatile Field proximaDaLista;
    private static final int VAGAS_DO_CLIPE = 60;
    private static final String CLASSE_DA_VAGA = "zombie.core.skinnedmodel.animation.AnimationClip$KeyframeByBoneIndexElement";
    private static final AtomicLong CLIPES_LIMPOS = new AtomicLong();
    private static final AtomicLong CHAVES_TIRADAS = new AtomicLong();
    private static volatile boolean limpeza = true;
    private static volatile Field vagasDoClipe;
    private static volatile Constructor<?> novaVaga;
    private static volatile boolean coerencia = true;
    private static final Map<AnimationPlayer, float[]> LEMBRADOS = Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final ThreadLocal<Matrix4f> COERENTE = ThreadLocal.withInitial(Matrix4f::new);
    private static final ThreadLocal<Matrix4f> GUARDADO = ThreadLocal.withInitial(Matrix4f::new);
    private static final AtomicLong COERENCIAS = new AtomicLong();
    private static final ThreadLocal<Matrix4f> CABECA_DA_COPIA = ThreadLocal.withInitial(Matrix4f::new);
    private static final AtomicLong COPIAS = new AtomicLong();

    private PedOssosDoRosto() {
    }

    public static void coerencia(boolean valor) {
        coerencia = valor;
    }

    public static boolean coerencia() {
        return coerencia;
    }

    public static long coerencias() {
        return COERENCIAS.get();
    }

    public static void lembrar(AnimationPlayer jogador) {
        if (!ligado || jogador == null || GameServer.server) {
            return;
        }
        SkinningData dados = jogador.getSkinningData();
        if (dados == null) {
            return;
        }
        Plano p = plano(dados);
        if (!p.valido || p.maior >= jogador.getModelTransformsCount()) {
            return;
        }
        Matrix4f inversa = Matrix4f.invert(jogador.getModelTransformAt(p.cabeca), new Matrix4f());
        if (inversa == null) {
            return;
        }
        float[] f = new float[16 * p.osso.length];
        Matrix4f l = new Matrix4f();
        for (int k = 0; k < p.osso.length; k++) {
            Matrix4f.mul(jogador.getModelTransformAt(p.osso[k]), inversa, l);
            guardar(l, f, 16 * k);
        }
        LEMBRADOS.put(jogador, f);
    }

    public static Matrix4f coerente(AnimationPlayer jogador, int indice, Matrix4f pose) {
        if (!ligado || !coerencia || jogador == null || indice < 0) {
            return pose;
        }
        SkinningData dados = jogador.getSkinningData();
        if (dados == null) {
            return pose;
        }
        Plano p = plano(dados);
        if (!p.valido || indice > p.maior || p.deIndice[indice] < 0 || p.maior >= jogador.getModelTransformsCount()) {
            return pose;
        }
        int k = p.deIndice[indice];
        float[] f = LEMBRADOS.get(jogador);
        Matrix4f local;
        if (f != null && f.length == 16 * p.osso.length) {
            local = GUARDADO.get();
            ler(f, 16 * k, local);
        } else {
            local = p.naCabeca[k];
        }
        Matrix4f saida = COERENTE.get();
        Matrix4f.mul(local, jogador.getModelTransformAt(p.cabeca), saida);
        COERENCIAS.incrementAndGet();
        return saida;
    }

    public static long copias() {
        return COPIAS.get();
    }

    public static void naCopia(AnimationPlayer jogador, float[] linhas, int ossos) {
        if (!ligado || !coerencia || jogador == null || linhas == null || GameServer.server) {
            return;
        }
        SkinningData dados = jogador.getSkinningData();
        if (dados == null) {
            return;
        }
        Plano p = plano(dados);
        if (!p.valido || p.maior >= ossos || p.cabeca >= ossos || 12 * ossos > linhas.length) {
            return;
        }
        float[] f = LEMBRADOS.get(jogador);
        boolean lembrado = f != null && f.length == 16 * p.osso.length;
        Matrix4f cabeca = CABECA_DA_COPIA.get();
        lerLinhas(linhas, 12 * p.cabeca, cabeca);
        Matrix4f guardado = GUARDADO.get();
        Matrix4f saida = COERENTE.get();
        for (int k = 0; k < p.osso.length; k++) {
            Matrix4f local;
            if (lembrado) {
                ler(f, 16 * k, guardado);
                local = guardado;
            } else {
                local = p.naCabeca[k];
            }
            Matrix4f.mul(local, cabeca, saida);
            escreverLinhas(saida, linhas, 12 * p.osso[k]);
        }
        COPIAS.incrementAndGet();
    }

    private static void lerLinhas(float[] f, int o, Matrix4f m) {
        m.m00 = f[o]; m.m01 = f[o + 1]; m.m02 = f[o + 2]; m.m03 = f[o + 3];
        m.m10 = f[o + 4]; m.m11 = f[o + 5]; m.m12 = f[o + 6]; m.m13 = f[o + 7];
        m.m20 = f[o + 8]; m.m21 = f[o + 9]; m.m22 = f[o + 10]; m.m23 = f[o + 11];
        m.m30 = 0.0f; m.m31 = 0.0f; m.m32 = 0.0f; m.m33 = 1.0f;
    }

    private static void escreverLinhas(Matrix4f m, float[] f, int o) {
        f[o] = m.m00; f[o + 1] = m.m01; f[o + 2] = m.m02; f[o + 3] = m.m03;
        f[o + 4] = m.m10; f[o + 5] = m.m11; f[o + 6] = m.m12; f[o + 7] = m.m13;
        f[o + 8] = m.m20; f[o + 9] = m.m21; f[o + 10] = m.m22; f[o + 11] = m.m23;
    }

    private static void guardar(Matrix4f m, float[] f, int o) {
        f[o] = m.m00; f[o + 1] = m.m01; f[o + 2] = m.m02; f[o + 3] = m.m03;
        f[o + 4] = m.m10; f[o + 5] = m.m11; f[o + 6] = m.m12; f[o + 7] = m.m13;
        f[o + 8] = m.m20; f[o + 9] = m.m21; f[o + 10] = m.m22; f[o + 11] = m.m23;
        f[o + 12] = m.m30; f[o + 13] = m.m31; f[o + 14] = m.m32; f[o + 15] = m.m33;
    }

    private static void ler(float[] f, int o, Matrix4f m) {
        m.m00 = f[o]; m.m01 = f[o + 1]; m.m02 = f[o + 2]; m.m03 = f[o + 3];
        m.m10 = f[o + 4]; m.m11 = f[o + 5]; m.m12 = f[o + 6]; m.m13 = f[o + 7];
        m.m20 = f[o + 8]; m.m21 = f[o + 9]; m.m22 = f[o + 10]; m.m23 = f[o + 11];
        m.m30 = f[o + 12]; m.m31 = f[o + 13]; m.m32 = f[o + 14]; m.m33 = f[o + 15];
    }

    static final class Plano {
        final SkinningData dados;
        final boolean valido;
        final int cabeca;
        final int maior;
        final int[] osso;
        final int[] pai;
        final int[] ordem;
        final Matrix4f[] local;
        final double[] repouso;
        final Matrix4f[] naCabeca;
        final int[] deIndice;

        Plano(SkinningData dados) {
            this.dados = dados;
            this.valido = false;
            this.cabeca = -1;
            this.maior = -1;
            this.osso = null;
            this.pai = null;
            this.ordem = null;
            this.local = null;
            this.repouso = null;
            this.naCabeca = null;
            this.deIndice = null;
        }

        Plano(SkinningData dados, int cabeca, int[] osso, int[] pai, int[] ordem, Matrix4f[] local, double[] repouso) {
            this.dados = dados;
            this.valido = true;
            this.cabeca = cabeca;
            int m = cabeca;
            for (int i : osso) {
                m = Math.max(m, i);
            }
            for (int i : pai) {
                m = Math.max(m, i);
            }
            this.maior = m;
            this.osso = osso;
            this.pai = pai;
            this.ordem = ordem;
            this.local = local;
            this.repouso = repouso;
            this.naCabeca = new Matrix4f[osso.length];
            for (int n = 0; n < ordem.length; n++) {
                int k = ordem[n];
                Matrix4f doPai = null;
                for (int q = 0; q < osso.length; q++) {
                    if (osso[q] == pai[k]) {
                        doPai = naCabeca[q];
                    }
                }
                Matrix4f l = local[k] == null ? new Matrix4f() : local[k];
                naCabeca[k] = doPai == null ? new Matrix4f(l) : Matrix4f.mul(l, doPai, new Matrix4f());
            }
            this.deIndice = new int[m + 1];
            java.util.Arrays.fill(deIndice, -1);
            for (int k = 0; k < osso.length; k++) {
                deIndice[osso[k]] = k;
            }
        }
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    public static boolean ligado() {
        return ligado;
    }

    public static void limpeza(boolean valor) {
        limpeza = valor;
    }

    public static boolean limpeza() {
        return limpeza;
    }

    public static long clipesLimpos() {
        return CLIPES_LIMPOS.get();
    }

    public static long chavesTiradas() {
        return CHAVES_TIRADAS.get();
    }

    public static void limpar(AnimationPlayer jogador, AnimationClip clipe) throws ReflectiveOperationException {
        if (!limpeza || jogador == null || clipe == null || clipe.isRagdoll || GameServer.server) {
            return;
        }
        SkinningData dados = jogador.getSkinningData();
        if (dados == null) {
            return;
        }
        Plano p = plano(dados);
        if (p.valido) {
            limpar(p, clipe);
        }
    }

    static int limpar(Plano p, AnimationClip clipe) throws ReflectiveOperationException {
        int tiradas = 0;
        Object[] vagas = null;
        for (int k = 0; k < p.osso.length; k++) {
            int i = p.osso[k];
            if (i >= VAGAS_DO_CLIPE) {
                continue;
            }
            Keyframe[] chaves = clipe.getBoneFramesAt(i);
            if (chaves == null || chaves.length == 0) {
                continue;
            }
            int ficam = 0;
            for (Keyframe chave : chaves) {
                if (!alheia(chave, OSSOS[k])) {
                    ficam++;
                }
            }
            if (ficam == chaves.length) {
                continue;
            }
            ArrayList<Keyframe> lista = new ArrayList<>(ficam);
            for (Keyframe chave : chaves) {
                if (!alheia(chave, OSSOS[k])) {
                    lista.add(chave);
                }
            }
            if (vagas == null) {
                prepararClipe();
                vagas = (Object[]) vagasDoClipe.get(clipe);
            }
            vagas[i] = novaVaga.newInstance(lista);
            tiradas += chaves.length - ficam;
        }
        if (tiradas > 0) {
            CLIPES_LIMPOS.incrementAndGet();
            CHAVES_TIRADAS.addAndGet(tiradas);
        }
        return tiradas;
    }

    static boolean alheia(Keyframe chave, String nome) {
        return chave != null && chave.boneName != null && !nome.equalsIgnoreCase(chave.boneName);
    }

    private static void prepararClipe() throws ReflectiveOperationException {
        if (novaVaga != null) {
            return;
        }
        vagasDoClipe = campo(AnimationClip.class, "keyFramesByBoneIndex");
        Constructor<?> k = Class.forName(CLASSE_DA_VAGA).getDeclaredConstructor(List.class);
        k.setAccessible(true);
        novaVaga = k;
    }

    public static void repousar(AnimationPlayer jogador) {
        if (!ligado || jogador == null || GameServer.server) {
            return;
        }
        SkinningData dados = jogador.getSkinningData();
        if (dados == null) {
            return;
        }
        Plano p = plano(dados);
        if (!p.valido || p.maior >= jogador.getModelTransformsCount()) {
            return;
        }
        int[] ordem = p.ordem;
        for (int n = 0; n < ordem.length; n++) {
            int k = ordem[n];
            Matrix4f pai = jogador.getModelTransformAt(p.pai[k]);
            Matrix4f osso = jogador.getModelTransformAt(p.osso[k]);
            Matrix4f local = p.local[k];
            if (local == null) {
                osso.load(pai);
            } else {
                Matrix4f.mul(local, pai, osso);
            }
        }
    }

    static Plano plano(SkinningData dados) {
        int vaga = System.identityHashCode(dados) & (VAGAS - 1);
        Plano p = RAPIDO[vaga];
        if (p != null && p.dados == dados) {
            return p;
        }
        p = PLANOS.get(dados);
        if (p == null) {
            p = montar(dados);
            PLANOS.put(dados, p);
        }
        RAPIDO[vaga] = p;
        return p;
    }

    static Plano montar(SkinningData dados) {
        Map<String, Integer> indices = dados.boneIndices;
        List<Integer> pais = dados.skeletonHierarchy;
        List<Matrix4f> encaixes = dados.boneOffset;
        if (indices == null || pais == null || encaixes == null) {
            return new Plano(dados);
        }
        Integer cabeca = indices.get(PedRosto.OSSO_CABECA);
        if (cabeca == null || cabeca < 0 || cabeca >= pais.size() || cabeca >= encaixes.size()) {
            return new Plano(dados);
        }
        int total = OSSOS.length;
        int[] osso = new int[total];
        int[] pai = new int[total];
        for (int k = 0; k < total; k++) {
            Integer i = indices.get(OSSOS[k]);
            if (i == null || i < 0 || i >= pais.size() || i >= encaixes.size()) {
                return new Plano(dados);
            }
            osso[k] = i;
            pai[k] = pais.get(i);
        }
        int[] ordem = new int[total];
        boolean[] posto = new boolean[total];
        int postos = 0;
        while (postos < total) {
            boolean andou = false;
            for (int k = 0; k < total; k++) {
                if (posto[k]) {
                    continue;
                }
                boolean pronto = pai[k] == cabeca;
                for (int q = 0; q < total && !pronto; q++) {
                    pronto = posto[q] && osso[q] == pai[k];
                }
                if (pronto) {
                    posto[k] = true;
                    ordem[postos++] = k;
                    andou = true;
                }
            }
            if (!andou) {
                return new Plano(dados);
            }
        }
        Matrix4f encaixeCabeca = encaixes.get(cabeca);
        Matrix4f[] local = new Matrix4f[total];
        double[] repouso = new double[3 * total];
        Matrix4f inversa = new Matrix4f();
        for (int k = 0; k < total; k++) {
            Matrix4f encaixe = encaixes.get(osso[k]);
            Matrix4f encaixePai = encaixes.get(pai[k]);
            if (encaixe == null || encaixePai == null || encaixeCabeca == null || Matrix4f.invert(encaixe, inversa) == null) {
                return new Plano(dados);
            }
            Matrix4f l = Matrix4f.mul(inversa, encaixePai, new Matrix4f());
            local[k] = identidade(l) ? null : l;
            Matrix4f naCabeca = Matrix4f.mul(inversa, encaixeCabeca, new Matrix4f());
            repouso[3 * k] = naCabeca.m03;
            repouso[3 * k + 1] = naCabeca.m13;
            repouso[3 * k + 2] = naCabeca.m23;
        }
        return new Plano(dados, cabeca, osso, pai, ordem, local, repouso);
    }

    static boolean identidade(Matrix4f m) {
        return Math.abs(m.m00 - 1f) < PERTO && Math.abs(m.m11 - 1f) < PERTO && Math.abs(m.m22 - 1f) < PERTO && Math.abs(m.m33 - 1f) < PERTO
                && Math.abs(m.m01) < PERTO && Math.abs(m.m02) < PERTO && Math.abs(m.m03) < PERTO && Math.abs(m.m10) < PERTO
                && Math.abs(m.m12) < PERTO && Math.abs(m.m13) < PERTO && Math.abs(m.m20) < PERTO && Math.abs(m.m21) < PERTO
                && Math.abs(m.m23) < PERTO && Math.abs(m.m30) < PERTO && Math.abs(m.m31) < PERTO && Math.abs(m.m32) < PERTO;
    }

    static AnimationPlayer jogadorDe(Object alvo) {
        if (alvo instanceof AnimationPlayer j) {
            return j;
        }
        if (alvo instanceof IsoGameCharacter c) {
            return c.hasAnimationPlayer() ? c.getAnimationPlayer() : null;
        }
        if (alvo instanceof AnimatedModel m) {
            return m.hasAnimationPlayer() ? m.getAnimationPlayer() : null;
        }
        return null;
    }

    static String cm(double v) {
        return String.format(Locale.ROOT, "%.2f", v * CM);
    }

    public static String medir(Object alvo) {
        return medir(alvo, null);
    }

    public static String medir(Object alvo, double[] mandado) {
        AnimationPlayer jogador = jogadorDe(alvo);
        if (jogador == null) {
            return null;
        }
        try {
            SkinningData dados = jogador.getSkinningData();
            if (dados == null) {
                return "sem_esqueleto;repouso=" + (ligado ? "ligado" : "desligado");
            }
            Plano p = plano(dados);
            if (!p.valido) {
                return "sem_ossos_do_rosto;esqueleto=" + dados.numBones() + ";repouso=" + (ligado ? "ligado" : "desligado");
            }
            if (p.maior >= jogador.getModelTransformsCount()) {
                return "sem_matrizes;esqueleto=" + dados.numBones() + ";matrizes=" + jogador.getModelTransformsCount();
            }
            Matrix4f inversa = Matrix4f.invert(jogador.getModelTransformAt(p.cabeca), new Matrix4f());
            if (inversa == null) {
                return "cabeca_sem_inversa;esqueleto=" + dados.numBones();
            }
            StringBuilder s = new StringBuilder(320);
            double maior = 0.0;
            String qual = OSSOS[0];
            Matrix4f rel = new Matrix4f();
            for (int k = 0; k < OSSOS.length; k++) {
                Matrix4f.mul(jogador.getModelTransformAt(p.osso[k]), inversa, rel);
                double dx = rel.m03 - p.repouso[3 * k];
                double dy = rel.m13 - p.repouso[3 * k + 1];
                double dz = rel.m23 - p.repouso[3 * k + 2];
                double n = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (n > maior) {
                    maior = n;
                    qual = OSSOS[k];
                }
                if (k > 0) {
                    s.append(';');
                }
                s.append(OSSOS[k]).append('=').append(cm(dx)).append(',').append(cm(dy)).append(',').append(cm(dz));
            }
            if (mandado != null && mandado.length >= 3 * OSSOS.length) {
                for (int k = 0; k < OSSOS.length; k++) {
                    s.append(";mandado_").append(OSSOS[k]).append('=');
                    for (int x = 0; x < 3; x++) {
                        double v = mandado[3 * k + x];
                        s.append(x > 0 ? "," : "").append(cm(Double.isNaN(v) ? 0.0 : v - p.repouso[3 * k + x]));
                    }
                }
            }
            s.append(";maior=").append(cm(maior)).append(";maior_osso=").append(qual);
            s.append(";repouso=").append(ligado ? "ligado" : "desligado");
            pele(jogador, s);
            s.append(";esqueleto=").append(dados.numBones());
            s.append(";clipes_limpos=").append(CLIPES_LIMPOS.get()).append(";chaves_tiradas=").append(CHAVES_TIRADAS.get());
            s.append(";limpeza=").append(limpeza ? "ligada" : "desligada");
            return s.toString();
        } catch (Throwable erro) {
            return "erro=" + erro.getClass().getSimpleName();
        }
    }

    private static Field campo(Class<?> classe, String nome) throws ReflectiveOperationException {
        Field f = classe.getDeclaredField(nome);
        f.setAccessible(true);
        return f;
    }

    private static void prepararCampos() throws ReflectiveOperationException {
        if (proximaDaLista != null) {
            return;
        }
        Class<?> lista = Class.forName("zombie.core.skinnedmodel.animation.AnimationPlayer$SkinTransformData");
        listaAtual = campo(AnimationPlayer.class, "skinTransformData");
        listaReserva = campo(AnimationPlayer.class, "skinTransformDataPool");
        malhaDaLista = campo(lista, "skinnedTo");
        matrizesDaLista = campo(lista, "transforms");
        proximaDaLista = campo(lista, "next");
    }

    private static boolean temOsRosto(SkinningData malha) {
        if (malha == null || malha.boneIndices == null || !malha.boneIndices.containsKey(PedRosto.OSSO_CABECA)) {
            return false;
        }
        for (String nome : OSSOS) {
            if (!malha.boneIndices.containsKey(nome)) {
                return false;
            }
        }
        return true;
    }

    private static Object achar(Object inicio) throws ReflectiveOperationException {
        int passos = 0;
        for (Object d = inicio; d != null && passos < 64; d = proximaDaLista.get(d), passos++) {
            if (temOsRosto((SkinningData) malhaDaLista.get(d)) && matrizesDaLista.get(d) != null) {
                return d;
            }
        }
        return null;
    }

    private static void pele(AnimationPlayer jogador, StringBuilder s) {
        try {
            prepararCampos();
            String fonte = "atual";
            Object d = achar(listaAtual.get(jogador));
            if (d == null) {
                fonte = "reserva";
                d = achar(listaReserva.get(jogador));
            }
            if (d == null) {
                s.append(";pele=sem_malha");
                return;
            }
            SkinningData malha = (SkinningData) malhaDaLista.get(d);
            Matrix4f[] pele = (Matrix4f[]) matrizesDaLista.get(d);
            int cabeca = malha.boneIndices.get(PedRosto.OSSO_CABECA);
            Matrix4f encaixeCabeca = malha.boneOffset.get(cabeca);
            Matrix4f inv = new Matrix4f();
            Matrix4f efetivaCabeca = Matrix4f.mul(Matrix4f.invert(encaixeCabeca, inv), pele[cabeca], new Matrix4f());
            Matrix4f inversaCabeca = Matrix4f.invert(efetivaCabeca, new Matrix4f());
            if (inversaCabeca == null) {
                s.append(";pele=cabeca_sem_inversa");
                return;
            }
            double maior = 0.0;
            String qual = OSSOS[0];
            Matrix4f efetiva = new Matrix4f();
            Matrix4f rel = new Matrix4f();
            Matrix4f naCabeca = new Matrix4f();
            for (String nome : OSSOS) {
                int i = malha.boneIndices.get(nome);
                Matrix4f encaixe = malha.boneOffset.get(i);
                if (Matrix4f.invert(encaixe, inv) == null) {
                    s.append(";pele=encaixe_sem_inversa");
                    return;
                }
                Matrix4f.mul(inv, pele[i], efetiva);
                Matrix4f.mul(efetiva, inversaCabeca, rel);
                Matrix4f.mul(inv, encaixeCabeca, naCabeca);
                double dx = rel.m03 - naCabeca.m03;
                double dy = rel.m13 - naCabeca.m13;
                double dz = rel.m23 - naCabeca.m23;
                double n = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (n > maior) {
                    maior = n;
                    qual = nome;
                }
            }
            s.append(";pele_maior=").append(cm(maior)).append(";pele_osso=").append(qual).append(";pele_fonte=").append(fonte);
            s.append(";malha=").append(malha.numBones());
        } catch (Throwable erro) {
            s.append(";pele=erro_").append(erro.getClass().getSimpleName());
        }
    }
}
