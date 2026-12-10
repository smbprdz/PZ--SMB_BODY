package com.simbaproduz.ped.runtime;

import java.io.File;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.function.Consumer;
import zombie.ZomboidFileSystem;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.network.GameServer;

public final class PedBarba {
    static final String METODO = "newAdditionalModelInstance";
    static final String DESCRITOR_DO_JOGO = "(Ljava/lang/String;Ljava/lang/String;Lzombie/characters/IsoGameCharacter;"
            + "Lzombie/core/skinnedmodel/animation/AnimationPlayer;Ljava/lang/String;)Lzombie/core/skinnedmodel/model/ModelInstance;";
    static final String GANCHO = "com/simbaproduz/ped/runtime/PedBarba";
    static final String DESCRITOR = "(Ljava/lang/String;Lzombie/core/skinnedmodel/animation/AnimationPlayer;)Ljava/lang/String;";
    static final int MALHA = 1;
    static final int JOGADOR = 4;
    static final String PASTA = "skinned/beards/";
    static final String PREFIXO = "smb_hair_";
    static final String SUFIXO = "_ped";
    static final String RAIZ = "media/models_x/";
    static final String[] EXTENSOES = {".fbx", ".glb", ".x"};
    static final String GATILHO = "SMB_Mandibula";
    static final String[] OSSOS = {"SMB_LabioBaixo", "SMB_LabioCima", "SMB_CantoD", "SMB_CantoE", PedRosto.OSSO_CABECA};
    static final String[] OSSOS_DA_BOCA = {GATILHO, "SMB_LabioBaixo", "SMB_LabioCima", "SMB_CantoD", "SMB_CantoE"};
    static final int TROCAS = 0;
    static final int SEM_OSSOS = 1;
    static final int SEM_GEMEO = 2;
    static final int DECIDIDAS = 3;
    static final int FALHAS = 4;
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(5);
    private static final Map<String, Decisao> DECISOES = new ConcurrentHashMap<>();
    private static final AtomicBoolean AVISADA = new AtomicBoolean();
    private static volatile boolean ligada = true;
    private static volatile boolean quebrada;
    private static volatile Consumer<String> avisos;
    private static volatile Consumer<String> diario;

    private PedBarba() {
    }

    record Decisao(String gemeo, String relativo, String absoluto, String relativoDoGemeo, String absolutoDoGemeo, String motivo) {
    }

    public static void ligar(boolean valor) {
        ligada = valor;
    }

    public static boolean ligada() {
        return ligada;
    }

    public static void avisos(Consumer<String> destino) {
        avisos = destino;
    }

    public static void diario(Consumer<String> destino) {
        diario = destino;
    }

    static void zerar() {
        DECISOES.clear();
        AVISADA.set(false);
        quebrada = false;
        for (int i = 0; i < CONTAGEM.length(); i++) {
            CONTAGEM.set(i, 0L);
        }
    }

    static long contados(int qual) {
        return CONTAGEM.get(qual);
    }

    public static String nome(String malha, AnimationPlayer jogador) {
        if (!ligada || quebrada || malha == null || GameServer.server || !daBarba(malha)) {
            return malha;
        }
        try {
            if (!temOsOssos(jogador)) {
                CONTAGEM.incrementAndGet(SEM_OSSOS);
                return malha;
            }
            Decisao d = DECISOES.get(malha);
            if (d == null || !valida(d)) {
                d = decidir(malha);
                DECISOES.put(malha, d);
                CONTAGEM.incrementAndGet(DECIDIDAS);
                registrar(malha, d);
            }
            if (d.gemeo() == null) {
                CONTAGEM.incrementAndGet(SEM_GEMEO);
                avisar(malha, d);
                return malha;
            }
            CONTAGEM.incrementAndGet(TROCAS);
            return d.gemeo();
        } catch (Throwable erro) {
            quebrada = true;
            CONTAGEM.incrementAndGet(FALHAS);
            PedFisico.avisar(erro);
            return malha;
        }
    }

    static boolean daBarba(String malha) {
        int n = malha.length();
        int inicio = PASTA.length();
        if (n <= inicio + PREFIXO.length()) {
            return false;
        }
        for (int i = 0; i < inicio; i++) {
            if (Character.toLowerCase(malha.charAt(i)) != PASTA.charAt(i)) {
                return false;
            }
        }
        if (!malha.regionMatches(true, inicio, PREFIXO, 0, PREFIXO.length())) {
            return false;
        }
        for (int i = inicio; i < n; i++) {
            char c = malha.charAt(i);
            if (c == '/' || c == '\\' || c == '.' || c == '|' || c <= ' ') {
                return false;
            }
        }
        return !malha.regionMatches(true, n - SUFIXO.length(), SUFIXO, 0, SUFIXO.length());
    }

    static boolean temOsOssos(AnimationPlayer jogador) {
        SkinningData dados = jogador == null ? null : jogador.getSkinningData();
        Map<String, Integer> indices = dados == null ? null : dados.boneIndices;
        if (indices == null || !indices.containsKey(GATILHO)) {
            return false;
        }
        for (String osso : OSSOS) {
            if (!indices.containsKey(osso)) {
                return false;
            }
        }
        return true;
    }

    static boolean valida(Decisao d) {
        if (d.relativo() == null) {
            return false;
        }
        ZomboidFileSystem fs = ZomboidFileSystem.instance;
        if (fs.getAbsolutePath(d.relativo()) != d.absoluto()) {
            return false;
        }
        return d.relativoDoGemeo() == null || fs.getAbsolutePath(d.relativoDoGemeo()) == d.absolutoDoGemeo();
    }

    static Decisao decidir(String malha) {
        String base = malha.toLowerCase(Locale.ROOT);
        String[] normal = queCarrega(base);
        if (normal == null) {
            return new Decisao(null, RAIZ + base + ".x", null, null, null, "barba_sem_arquivo");
        }
        String[] doGemeo = queCarrega(base + SUFIXO);
        if (doGemeo == null) {
            return new Decisao(null, normal[0], normal[1], null, null, "sem_gemeo");
        }
        if (!mesmaPasta(normal[1], doGemeo[1])) {
            return new Decisao(null, normal[0], normal[1], null, null, "gemeo_em_outra_pasta");
        }
        return new Decisao(malha + SUFIXO, normal[0], normal[1], doGemeo[0], doGemeo[1], "gemeo");
    }

    static String[] queCarrega(String base) {
        ZomboidFileSystem fs = ZomboidFileSystem.instance;
        for (String extensao : EXTENSOES) {
            String relativo = RAIZ + base + extensao;
            String absoluto = fs.getAbsolutePath(relativo);
            if (absoluto != null && new File(absoluto).exists()) {
                return new String[]{relativo, absoluto};
            }
        }
        return null;
    }

    static boolean mesmaPasta(String a, String b) {
        return Objects.equals(new File(a).getParentFile(), new File(b).getParentFile());
    }

    private static void registrar(String malha, Decisao d) {
        Consumer<String> destino = diario;
        if (destino != null) {
            destino.accept("barba " + malha + " -> " + (d.gemeo() == null ? "fica a normal" : d.gemeo()) + " (" + d.motivo() + ") "
                    + (d.gemeo() == null ? d.absoluto() : d.absolutoDoGemeo()));
        }
    }

    private static void avisar(String malha, Decisao d) {
        if (!AVISADA.compareAndSet(false, true)) {
            return;
        }
        Consumer<String> destino = avisos;
        if (destino != null) {
            destino.accept("sem o gemeo " + malha + SUFIXO + " no mod carregado (" + d.motivo()
                    + "): fica a barba normal; as outras barbas sem gemeo nao sao avisadas");
        }
    }

    private static String malhaDe(ModelInstance instancia) {
        Model modelo = instancia == null ? null : instancia.model;
        if (modelo == null || modelo.mesh == null || modelo.mesh.getPath() == null) {
            return null;
        }
        return modelo.mesh.getPath().getPath();
    }

    static boolean daPasta(String malha) {
        return malha != null && malha.length() > PASTA.length() && malha.replace('\\', '/').regionMatches(true, 0, PASTA, 0, PASTA.length());
    }

    public static String medir(Object alvo) {
        ModelInstance raiz = alvo instanceof IsoGameCharacter c ? c.getModelInstance() : alvo instanceof AnimatedModel m ? m.getModelInstance() : null;
        AnimationPlayer jogador = PedOssosDoRosto.jogadorDe(alvo);
        if (raiz == null && jogador == null) {
            return null;
        }
        try {
            StringBuilder s = new StringBuilder(256);
            s.append("esqueleto_boca=").append(temOsOssos(jogador) ? "sim" : "nao");
            ModelInstance barba = null;
            String malha = null;
            if (raiz != null) {
                for (int i = 0; i < raiz.sub.size() && barba == null; i++) {
                    String nome = malhaDe(raiz.sub.get(i));
                    if (daPasta(nome)) {
                        barba = raiz.sub.get(i);
                        malha = nome;
                    }
                }
            }
            if (barba == null) {
                s.append(";barba=nenhuma");
            } else {
                Model modelo = barba.model;
                SkinningData dados = modelo.mesh.skinningData;
                int daBoca = 0;
                for (String osso : OSSOS_DA_BOCA) {
                    daBoca += dados != null && dados.boneIndices != null && dados.boneIndices.containsKey(osso) ? 1 : 0;
                }
                boolean gemeo = malha.regionMatches(true, malha.length() - SUFIXO.length(), SUFIXO, 0, SUFIXO.length());
                s.append(";barba=").append(malha).append(";gemeo=").append(gemeo ? "sim" : "nao");
                s.append(";arquivo=").append(modelo.mesh.fullPath == null ? "carregando" : modelo.mesh.fullPath);
                s.append(";pronta=").append(modelo.isReady() && modelo.mesh.isReady() ? "sim" : "nao");
                s.append(";ossos_da_boca_na_barba=").append(daBoca);
            }
            s.append(";troca=").append(ligada ? "ligada" : "desligada");
            return s.toString();
        } catch (Throwable erro) {
            return "erro=" + erro.getClass().getSimpleName();
        }
    }

    public static String contagem() {
        return "barba_trocas=" + CONTAGEM.get(TROCAS) + ";barba_sem_ossos=" + CONTAGEM.get(SEM_OSSOS) + ";barba_sem_gemeo=" + CONTAGEM.get(SEM_GEMEO)
                + ";barba_decididas=" + CONTAGEM.get(DECIDIDAS) + ";barba_falhas=" + CONTAGEM.get(FALHAS) + ";barbas=" + DECISOES.size()
                + ";ligada=" + ligada + ";quebrada=" + quebrada;
    }
}
