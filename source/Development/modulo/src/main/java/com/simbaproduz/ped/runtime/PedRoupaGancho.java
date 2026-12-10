package com.simbaproduz.ped.runtime;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import org.lwjgl.util.vector.Matrix4f;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.VertexBufferObject;
import zombie.network.GameServer;

public final class PedRoupaGancho {
    static final String MARCA = "smbped.";
    static final double LONGE_CM = 20.0;
    private static final int CORPOS = 2;
    private static final Map<Integer, Captura> CAPTURAS = new ConcurrentHashMap<>();
    private static final Map<Integer, PedRoupa.Corpo> CORPO = new ConcurrentHashMap<>();
    static final int NIVEIS_GUARDADOS = PedNiveis.TODOS;
    static final long ORCAMENTO_NIVEIS = 200L << 20;
    static volatile long orcamentoNiveis = ORCAMENTO_NIVEIS;
    private static final Map<Integer, PedRoupa.Nivel> NIVEL = new LinkedHashMap<>(64, 0.75f, true);
    private static final Object[] MONTANDO = new Object[PedNiveis.TODOS];
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(17);
    private static final int SEM_REGUA = 8;
    static final int CONHECIDAS = 9;
    static final int DESCONHECIDAS = 10;
    static final int TABELA_RECUSADA = 11;
    static final int DO_CACHE = 12;
    static final int CONHECIDA_RECUSADA = 13;
    static final int PRONTAS = 14;
    static final int SEM_AJUSTE = 15;
    static final int RENOVADAS = 16;
    static final String GERACAO_SUFIXO = ".r";
    static final long ESPERA_MIN_NS = 500_000_000L;
    static final long ESPERA_MAX_NS = 30_000_000_000L;
    static final long TENTATIVA_NS = 500_000_000L;
    static final int LIMITE_CONSOLE = 400;
    private static final AtomicIntegerArray GERACAO = new AtomicIntegerArray(PedNiveis.TODOS);
    private static final Set<String> MALHAS_SEM_AJUSTE = ConcurrentHashMap.newKeySet();
    private static final AtomicLong PENDENTES = new AtomicLong();
    private static final AtomicLong RENOVADOS = new AtomicLong();
    private static final Object FALHAS = new Object();
    private static final long[] FALHA_ATE = new long[PedNiveis.TODOS];
    private static final long[] ESPERA = new long[PedNiveis.TODOS];
    private static final String[] MOTIVO = new String[PedNiveis.TODOS];
    private static final PedRoupa.Nivel[] SEM_REGUA_NIVEL = new PedRoupa.Nivel[PedNiveis.TODOS];
    private static final AtomicLong LINHAS_NO_CONSOLE = new AtomicLong();
    private static volatile long proximaTentativa;
    static volatile LongSupplier relogio = System::nanoTime;
    private static final long[][] MASCARAS_DO_SEXO = new long[2][];
    private static volatile String versaoDoCache;
    private static final ThreadLocal<PedRoupaHash> HASH = ThreadLocal.withInitial(PedRoupaHash::new);
    private static final VertexBufferObject.VertexType[] TIPOS_DA_CHAVE = {VertexBufferObject.VertexType.VertexArray,
            VertexBufferObject.VertexType.NormalArray, VertexBufferObject.VertexType.BlendWeightArray, VertexBufferObject.VertexType.BlendIndexArray};
    private static volatile boolean ligada = true;
    private static volatile Consumer<String> diario;
    private static volatile boolean avisado;
    private static volatile int orientacao;
    private static Field cenaMalha;
    private static Field cenaEsqueleto;
    private static Field malhaVertices;
    private static Field malhaFaces;
    private static Field esqIndices;
    private static Field esqEncaixes;
    private static Field esqHierarquia;

    static {
        for (int k = 0; k < MONTANDO.length; k++) {
            MONTANDO[k] = new Object();
        }
    }

    private PedRoupaGancho() {
    }

    interface FonteDaRegua {
        PedRoupaRegua.Base base(boolean mulher, PedRoupa.Esqueleto esq);

        List<Map<String, double[]>> poses(PedRoupaRegua.Base bs, double kg, double forca);

        PedRoupaRegua.Corpo corpo(PedRoupaRegua.Base bs, boolean mulher, Captura normal, double[] dCm);

        List<PedRoupaRegua.Item> itens(String caminho, boolean mulher);

        long[] assinaturaDasMascaras(boolean mulher);
    }

    static volatile FonteDaRegua fonte = new PedRoupaJogo();

    static final class Captura {
        float[] uv;
        final float[] u;
        final int[] f;
        final String[] ossos;
        final int[][] osso;
        final double[][] peso;
        final double[][] mundo;
        final int[] pai;

        Captura(float[] u, int[] f, String[] ossos, int[][] osso, double[][] peso, double[][] mundo, int[] pai) {
            this.u = u;
            this.f = f;
            this.ossos = ossos;
            this.osso = osso;
            this.peso = peso;
            this.mundo = mundo;
            this.pai = pai;
        }

        double[] cm() {
            double[] p = new double[u.length];
            for (int k = 0; k < u.length; k++) {
                p[k] = u[k] * PedRoupa.CM;
            }
            return p;
        }

        long bytes() {
            long b = 4L * u.length;
            if (f != null) {
                b += 4L * f.length + 16L * 16 * mundo.length;
                for (int v = 0; v < osso.length; v++) {
                    b += 12L * osso[v].length + 32;
                }
            }
            return b;
        }
    }

    public static void ligar(boolean valor) {
        ligada = valor;
    }

    public static boolean ligada() {
        return ligada;
    }

    public static void diario(Consumer<String> destino) {
        diario = destino;
    }

    static int chave(boolean mulher, int g, int m) {
        return (mulher ? PedNiveis.TOTAL : 0) + g * PedNiveis.POR_EIXO + m;
    }

    static String marca(boolean mulher, int g, int m) {
        int geracao = GERACAO.get(chave(mulher, g, m));
        return MARCA + (mulher ? "Kate" : "Bob") + ".g" + g + "m" + m + (geracao > 0 ? GERACAO_SUFIXO + geracao : "");
    }

    static int geracao(boolean mulher, int g, int m) {
        return GERACAO.get(chave(mulher, g, m));
    }

    static int[] lerMarca(String caminho) {
        int i = caminho == null ? -1 : caminho.lastIndexOf(MARCA);
        if (i < 0) {
            return null;
        }
        String resto = caminho.substring(i + MARCA.length());
        boolean mulher;
        if (resto.startsWith("Kate.g")) {
            mulher = true;
            resto = resto.substring(6);
        } else if (resto.startsWith("Bob.g")) {
            mulher = false;
            resto = resto.substring(5);
        } else {
            return null;
        }
        if (resto.length() > 3) {
            String depois = resto.substring(3);
            if (!depois.startsWith(GERACAO_SUFIXO) || depois.length() <= GERACAO_SUFIXO.length() || depois.length() > GERACAO_SUFIXO.length() + 6) {
                return null;
            }
            for (int k = GERACAO_SUFIXO.length(); k < depois.length(); k++) {
                if (!Character.isDigit(depois.charAt(k))) {
                    return null;
                }
            }
            resto = resto.substring(0, 3);
        }
        if (resto.length() != 3 || resto.charAt(1) != 'm') {
            return null;
        }
        int g = resto.charAt(0) - '0';
        int m = resto.charAt(2) - '0';
        if (g < 0 || g >= PedNiveis.POR_EIXO || m < 0 || m >= PedNiveis.POR_EIXO) {
            return null;
        }
        return new int[]{mulher ? 1 : 0, g, m};
    }

    static int[] nivelDoCorpo(String caminho) {
        if (caminho == null || caminho.indexOf('|') >= 0) {
            return null;
        }
        String c = caminho.replace('\\', '/');
        String nome = c.substring(c.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        if (nome.endsWith(".x")) {
            nome = nome.substring(0, nome.length() - 2);
        }
        boolean mulher;
        String resto;
        if (nome.startsWith("smb_kate_g")) {
            mulher = true;
            resto = nome.substring(10);
        } else if (nome.startsWith("smb_bob_g")) {
            mulher = false;
            resto = nome.substring(9);
        } else {
            return null;
        }
        if (resto.length() != 3 || resto.charAt(1) != 'm') {
            return null;
        }
        int g = resto.charAt(0) - '0';
        int m = resto.charAt(2) - '0';
        if (g < 0 || g >= PedNiveis.POR_EIXO || m < 0 || m >= PedNiveis.POR_EIXO) {
            return null;
        }
        return new int[]{mulher ? 1 : 0, g, m};
    }

    static boolean excluida(String malha) {
        String c = malha.replace('\\', '/').toLowerCase(Locale.ROOT);
        return c.contains("/hair/") || c.startsWith("hair/") || c.contains("/beards/") || c.startsWith("beards/")
                || nivelDoCorpo(malha) != null;
    }

    static boolean capturado(boolean mulher, int g, int m) {
        return CAPTURAS.containsKey(chave(mulher, g, m)) && CAPTURAS.containsKey(chave(mulher, PedRoupa.NORMAL, PedRoupa.NORMAL));
    }

    public static String nome(String malha, IsoGameCharacter personagem) {
        if (personagem == null || GameServer.server) {
            return malha;
        }
        try {
            return nomeDoDono(malha, personagem);
        } catch (Throwable erro) {
            avisar(erro);
            return malha;
        }
    }

    public static String nome(String malha, IsoGameCharacter personagem, AnimationPlayer jogador) {
        if (personagem != null || jogador == null || GameServer.server) {
            return nome(malha, personagem);
        }
        try {
            Object dono = PedFisico.dono(jogador);
            return dono == null ? malha : nomeDoDono(malha, dono);
        } catch (Throwable erro) {
            avisar(erro);
            return malha;
        }
    }

    static String nomeDoDono(String malha, Object dono) throws ReflectiveOperationException {
        if (!ligada || malha == null || dono == null || malha.indexOf('|') >= 0 || !PedFisico.ligado()) {
            return malha;
        }
        return nomeDaSemente(malha, PedNiveis.sementeDoNivel(dono));
    }

    static String nomeDaSemente(String malha, int semente) {
        if (!ligada || malha == null || malha.indexOf('|') >= 0 || !PedFisico.ligado() || excluida(malha)) {
            return malha;
        }
        String marca = marcaEsperada(semente);
        if (marca.isEmpty()) {
            return malha;
        }
        CONTAGEM.incrementAndGet(0);
        return malha + "|" + marca;
    }

    static String marcaEsperada(int semente) {
        if (!ligada || !PedFisico.ligado()) {
            return "";
        }
        try {
            int indice = PedNiveis.indiceDaSemente(semente);
            if (indice < 0) {
                return "";
            }
            int noCorpo = indice % PedNiveis.TOTAL;
            int g = noCorpo / PedNiveis.POR_EIXO;
            int m = noCorpo % PedNiveis.POR_EIXO;
            if (g == PedRoupa.NORMAL && m == PedRoupa.NORMAL) {
                return "";
            }
            boolean mulher = PedNiveis.daMulher(indice);
            Object doJogo = PedNiveis.corpoDoJogo(mulher);
            if (doJogo == null || PedNiveis.decidir(doJogo, semente) == doJogo || !capturado(mulher, g, m)) {
                return "";
            }
            return marca(mulher, g, m);
        } catch (Throwable erro) {
            avisar(erro);
            return "";
        }
    }

    static boolean semAjuste(String caminho) {
        return caminho != null && MALHAS_SEM_AJUSTE.contains(caminho);
    }

    static String sexo(boolean mulher) {
        return mulher ? "Kate" : "Bob";
    }

    static void ficouSemAjuste(String caminho, boolean mulher, int g, int m, String motivo) {
        if (caminho != null) {
            MALHAS_SEM_AJUSTE.add(caminho);
        }
        long bit = 1L << chave(mulher, g, m);
        PENDENTES.getAndUpdate(p -> p | bit);
        CONTAGEM.incrementAndGet(SEM_AJUSTE);
        registrar(String.format(Locale.ROOT, "[SMB PED] roupa %s %s g%dm%d: SEM AJUSTE (%s); fica pendente e e repedida quando a regua existir",
                caminho, sexo(mulher), g, m, motivo));
    }

    static void tentarPendentes() {
        long pendentes = PENDENTES.get();
        if (pendentes == 0L) {
            return;
        }
        long agora = relogio.getAsLong();
        if (agora < proximaTentativa) {
            return;
        }
        proximaTentativa = agora + TENTATIVA_NS;
        for (int k = 0; k < PedNiveis.TODOS; k++) {
            if ((pendentes >> k & 1L) == 0L) {
                continue;
            }
            boolean mulher = k >= PedNiveis.TOTAL;
            int noCorpo = k % PedNiveis.TOTAL;
            int g = noCorpo / PedNiveis.POR_EIXO;
            int m = noCorpo % PedNiveis.POR_EIXO;
            PedRoupa.Nivel nv;
            try {
                nv = nivel(mulher, g, m);
            } catch (Throwable erro) {
                avisar(erro);
                continue;
            }
            if (nv == null || nv.regua == null) {
                continue;
            }
            long bit = 1L << k;
            GERACAO.incrementAndGet(k);
            PENDENTES.getAndUpdate(p -> p & ~bit);
            RENOVADOS.getAndUpdate(p -> p | bit);
            CONTAGEM.incrementAndGet(RENOVADAS);
            registrar(String.format(Locale.ROOT, "[SMB PED] roupa: regua pronta para %s g%dm%d; as pecas desse nivel sao repedidas como %s e o personagem e refeito",
                    sexo(mulher), g, m, marca(mulher, g, m)));
        }
    }

    static long renovados() {
        return RENOVADOS.getAndSet(0L);
    }

    static long pendentes() {
        return PENDENTES.get();
    }

    public static void console(String linha) {
        long n = LINHAS_NO_CONSOLE.incrementAndGet();
        if (n < LIMITE_CONSOLE) {
            System.out.println(linha);
        } else if (n == LIMITE_CONSOLE) {
            System.out.println("[SMB PED] roupa: limite de " + LIMITE_CONSOLE + " linhas no console; a contagem segue em smbPedRoupas");
        }
    }

    static String resumo() {
        long geracoes = 0;
        for (int k = 0; k < PedNiveis.TODOS; k++) {
            geracoes += GERACAO.get(k);
        }
        return "sem_regua:" + CONTAGEM.get(SEM_REGUA) + ",sem_ajuste:" + CONTAGEM.get(SEM_AJUSTE) + ",malhas_sem_ajuste:" + MALHAS_SEM_AJUSTE.size()
                + ",pendentes:" + Long.bitCount(PENDENTES.get()) + ",geracoes:" + geracoes + ",renovadas:" + CONTAGEM.get(RENOVADAS) + ",ajustadas:"
                + CONTAGEM.get(6) + ",prontas:" + CONTAGEM.get(PRONTAS) + ",do_cache:" + CONTAGEM.get(DO_CACHE) + ",originais:" + CONTAGEM.get(2) + ","
                + PedRoupaClipes.resumo() + "," + PedRoupaMascara.resumo() + "," + PedRoupaCobertura.resumo();
    }

    public static String nomeDaMalha(String depoisDaBarra) {
        if (depoisDaBarra == null) {
            return null;
        }
        int i = depoisDaBarra.indexOf(MARCA);
        if (i < 0) {
            return depoisDaBarra;
        }
        return i == 0 ? null : depoisDaBarra.substring(0, i - 1);
    }

    public static Object carregada(Object cena, ModelMesh malha) {
        if (cena == null || malha == null || malha.getPath() == null) {
            return cena;
        }
        try {
            String caminho = malha.getPath().getPath();
            int[] corpo = nivelDoCorpo(caminho);
            if (corpo != null) {
                Captura c = capturar(cena, corpo[1] == PedRoupa.NORMAL && corpo[2] == PedRoupa.NORMAL);
                if (c != null) {
                    CAPTURAS.put(chave(corpo[0] == 1, corpo[1], corpo[2]), c);
                    CONTAGEM.incrementAndGet(1);
                    PedRoupaAquecer.talvez();
                }
                return cena;
            }
            int[] marca = lerMarca(caminho);
            if (marca == null && ligada) {
                PedRoupaCobertura.naCargaDoNormal(cena, caminho);
            }
            if (marca != null && ligada) {
                try {
                    ajustarNaCarga(cena, marca[0] == 1, marca[1], marca[2], caminho);
                } catch (Throwable erro) {
                    ficouSemAjuste(caminho, marca[0] == 1, marca[1], marca[2], "falha " + erro.getClass().getSimpleName());
                    throw erro;
                }
                PedRoupaCobertura.naCargaMarcada(cena, caminho, marca[0] == 1, marca[1], marca[2]);
            }
        } catch (Throwable erro) {
            CONTAGEM.incrementAndGet(5);
            avisar(erro);
        }
        return cena;
    }

    private static synchronized void campos(Object cena) throws ReflectiveOperationException {
        if (cenaMalha != null) {
            return;
        }
        Class<?> c = cena.getClass();
        Field a = c.getDeclaredField("skinnedMesh");
        Field b = c.getDeclaredField("skeleton");
        a.setAccessible(true);
        b.setAccessible(true);
        Field v = a.getType().getDeclaredField("vertices");
        Field e = a.getType().getDeclaredField("elements");
        v.setAccessible(true);
        e.setAccessible(true);
        Field i = b.getType().getDeclaredField("boneIndices");
        Field o = b.getType().getDeclaredField("skinOffsetMatrices");
        Field h = b.getType().getDeclaredField("skeletonHierarchy");
        i.setAccessible(true);
        o.setAccessible(true);
        h.setAccessible(true);
        malhaVertices = v;
        malhaFaces = e;
        esqIndices = i;
        esqEncaixes = o;
        esqHierarquia = h;
        cenaEsqueleto = b;
        cenaMalha = a;
    }

    static double[] coluna(Matrix4f x) {
        return new double[]{x.m00, x.m01, x.m02, x.m03, x.m10, x.m11, x.m12, x.m13, x.m20, x.m21, x.m22, x.m23, x.m30, x.m31, x.m32, x.m33};
    }

    static final class Lida {
        final VertexBufferObject.VertexArray va;
        final int[] f;
        final String[] ossos;
        final int[][] osso;
        final double[][] peso;
        final double[][] encaixe;
        final int[] pai;
        final double[] p;

        Lida(VertexBufferObject.VertexArray va, int[] f, String[] ossos, int[][] osso, double[][] peso, double[][] encaixe, int[] pai, double[] p) {
            this.va = va;
            this.f = f;
            this.ossos = ossos;
            this.osso = osso;
            this.peso = peso;
            this.encaixe = encaixe;
            this.pai = pai;
            this.p = p;
        }
    }

    @SuppressWarnings("unchecked")
    static Lida ler(Object cena) throws ReflectiveOperationException {
        campos(cena);
        Object sm = cenaMalha.get(cena);
        Object sk = cenaEsqueleto.get(cena);
        if (sm == null || sk == null) {
            return null;
        }
        VertexBufferObject.VertexArray va = (VertexBufferObject.VertexArray) malhaVertices.get(sm);
        int[] f = (int[]) malhaFaces.get(sm);
        Map<String, Integer> indices = (Map<String, Integer>) esqIndices.get(sk);
        List<Matrix4f> encaixes = (List<Matrix4f>) esqEncaixes.get(sk);
        List<Integer> hierarquia = (List<Integer>) esqHierarquia.get(sk);
        if (va == null || f == null || indices == null || encaixes == null) {
            return null;
        }
        int nb = encaixes.size();
        String[] ossos = new String[nb];
        for (Map.Entry<String, Integer> e : indices.entrySet()) {
            if (e.getValue() >= 0 && e.getValue() < nb) {
                ossos[e.getValue()] = e.getKey();
            }
        }
        for (int b = 0; b < nb; b++) {
            if (ossos[b] == null) {
                ossos[b] = "smbped_sem_nome_" + b;
            }
        }
        double[][] encaixe = new double[nb][];
        for (int b = 0; b < nb; b++) {
            encaixe[b] = coluna(encaixes.get(b));
        }
        int[] pai = new int[nb];
        for (int b = 0; b < nb; b++) {
            pai[b] = hierarquia != null && b < hierarquia.size() && hierarquia.get(b) != null ? hierarquia.get(b) : -1;
        }
        int pos = va.format.indexOf(VertexBufferObject.VertexType.VertexArray);
        int pw = va.format.indexOf(VertexBufferObject.VertexType.BlendWeightArray);
        int pi = va.format.indexOf(VertexBufferObject.VertexType.BlendIndexArray);
        if (pos < 0 || pw < 0 || pi < 0) {
            return null;
        }
        int n = va.numVertices;
        double[] p = new double[3 * n];
        int[][] osso = new int[n][];
        double[][] peso = new double[n][];
        for (int v = 0; v < n; v++) {
            for (int k = 0; k < 3; k++) {
                p[3 * v + k] = va.getElementFloat(v, pos, k) * PedRoupa.CM;
            }
            int q = 0;
            int[] oi = new int[4];
            double[] ow = new double[4];
            for (int k = 0; k < 4; k++) {
                double w = va.getElementFloat(v, pw, k);
                int b = (int) va.getElementFloat(v, pi, k);
                if (w != 0.0 && b >= 0 && b < nb) {
                    oi[q] = b;
                    ow[q] = w;
                    q++;
                }
            }
            osso[v] = java.util.Arrays.copyOf(oi, q);
            peso[v] = java.util.Arrays.copyOf(ow, q);
        }
        return new Lida(va, f.clone(), ossos, osso, peso, encaixe, pai, p);
    }

    static double[] transposta(double[] m) {
        double[] t = new double[16];
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                t[4 * i + j] = m[4 * j + i];
            }
        }
        return t;
    }

    static double[] encaixe(double[] coluna) {
        return orientacao == 2 ? transposta(coluna) : coluna;
    }

    static boolean confere(Lida l, double[][] mundo) {
        double[] lo = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
        double[] hi = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (int v = 0; v < l.p.length / 3; v++) {
            for (int k = 0; k < 3; k++) {
                lo[k] = Math.min(lo[k], l.p[3 * v + k]);
                hi[k] = Math.max(hi[k], l.p[3 * v + k]);
            }
        }
        String[] nomes = {"Bip01_Pelvis", "Bip01_Head", "Bip01_L_Hand", "Bip01_R_Hand"};
        double[][] pos = new double[4][];
        for (int b = 0; b < l.ossos.length; b++) {
            for (int q = 0; q < 4; q++) {
                if (nomes[q].equals(l.ossos[b])) {
                    pos[q] = new double[]{mundo[b][3] * PedRoupa.CM, mundo[b][7] * PedRoupa.CM, mundo[b][11] * PedRoupa.CM};
                }
            }
        }
        for (double[] x : pos) {
            if (x == null) {
                return false;
            }
            for (int k = 0; k < 3; k++) {
                if (x[k] < lo[k] - 10.0 || x[k] > hi[k] + 10.0) {
                    return false;
                }
            }
        }
        return distancia(pos[0], pos[1]) > 40.0 && distancia(pos[2], pos[3]) > 60.0;
    }

    static double distancia(double[] a, double[] b) {
        double x = a[0] - b[0];
        double y = a[1] - b[1];
        double z = a[2] - b[2];
        return Math.sqrt(x * x + y * y + z * z);
    }

    static Captura capturar(Object cena, boolean completa) throws ReflectiveOperationException {
        return capturarLida(ler(cena), completa);
    }

    static Captura capturarLida(Lida l, boolean completa) {
        if (l == null) {
            return null;
        }
        double[][] mundo = new double[l.encaixe.length][];
        if (orientacao == 0) {
            for (int b = 0; b < mundo.length; b++) {
                mundo[b] = PedRoupa.inversa4(l.encaixe[b]);
            }
            if (confere(l, mundo)) {
                orientacao = 1;
            } else {
                for (int b = 0; b < mundo.length; b++) {
                    mundo[b] = PedRoupa.inversa4(transposta(l.encaixe[b]));
                }
                if (!confere(l, mundo)) {
                    registrar("[SMB PED] roupa: o esqueleto do corpo nao confere com a malha; a roupa fica a do jogo");
                    return null;
                }
                orientacao = 2;
            }
            registrar("[SMB PED] roupa: encaixe lido " + (orientacao == 1 ? "direto" : "transposto"));
        }
        for (int b = 0; b < mundo.length; b++) {
            mundo[b] = PedRoupa.inversa4(encaixe(l.encaixe[b]));
        }
        if (!confere(l, mundo)) {
            return null;
        }
        float[] u = new float[l.p.length];
        for (int k = 0; k < u.length; k++) {
            u[k] = l.va.getElementFloat(k / 3, l.va.format.indexOf(VertexBufferObject.VertexType.VertexArray), k % 3);
        }
        if (!completa) {
            return new Captura(u, null, null, null, null, null, null);
        }
        Captura cap = new Captura(u, l.f, l.ossos, l.osso, l.peso, mundo, l.pai);
        int pt = l.va.format.indexOf(VertexBufferObject.VertexType.TextureCoordArray);
        if (pt >= 0) {
            float[] uv = new float[2 * (u.length / 3)];
            for (int v = 0; v < uv.length / 2; v++) {
                uv[2 * v] = l.va.getElementFloat(v, pt, 0);
                uv[2 * v + 1] = l.va.getElementFloat(v, pt, 1);
            }
            cap.uv = uv;
        }
        return cap;
    }

    static void capturaDeProva(boolean mulher, int g, int m, Captura c) {
        CAPTURAS.put(chave(mulher, g, m), c);
    }

    static Captura captura(boolean mulher, int g, int m) {
        return CAPTURAS.get(chave(mulher, g, m));
    }

    static PedRoupa.Corpo corpo(boolean mulher) {
        int k = mulher ? 1 : 0;
        PedRoupa.Corpo c = CORPO.get(k);
        if (c != null) {
            return c;
        }
        synchronized (PedRoupaGancho.class) {
            c = CORPO.get(k);
            if (c == null) {
                Captura n = CAPTURAS.get(chave(mulher, PedRoupa.NORMAL, PedRoupa.NORMAL));
                if (n == null) {
                    return null;
                }
                String[] pais = new String[n.ossos.length];
                for (int b = 0; b < pais.length; b++) {
                    pais[b] = n.pai[b] >= 0 && n.pai[b] < pais.length ? n.ossos[n.pai[b]] : null;
                }
                PedRoupa.Esqueleto esq = new PedRoupa.Esqueleto(n.ossos, pais, n.mundo);
                c = new PedRoupa.Corpo(esq, new PedRoupa.Malha(n.cm(), n.f, n.ossos, n.osso, n.peso), mulher);
                CORPO.put(k, c);
            }
            return c;
        }
    }

    static PedRoupa.Nivel nivel(boolean mulher, int g, int m) {
        int k = chave(mulher, g, m);
        PedRoupa.Nivel nv = guardado(k);
        if (nv != null) {
            return nv;
        }
        if (k < 0 || k >= MONTANDO.length) {
            return montar(mulher, g, m, k);
        }
        synchronized (MONTANDO[k]) {
            nv = guardado(k);
            return nv != null ? nv : montar(mulher, g, m, k);
        }
    }

    private static PedRoupa.Nivel guardado(int k) {
        synchronized (NIVEL) {
            return NIVEL.get(k);
        }
    }

    private static PedRoupa.Nivel montar(boolean mulher, int g, int m, int k) {
        PedRoupa.Corpo c = corpo(mulher);
        Captura cap = CAPTURAS.get(k);
        if (c == null || cap == null || cap.u.length != c.normal.p.length) {
            return null;
        }
        synchronized (FALHAS) {
            if (SEM_REGUA_NIVEL[k] != null && relogio.getAsLong() < FALHA_ATE[k]) {
                return SEM_REGUA_NIVEL[k];
            }
        }
        double[] p = cap.cm();
        double[] d = new double[p.length];
        for (int q = 0; q < d.length; q++) {
            d[q] = p[q] - c.normal.p[q];
        }
        PedRoupa.Nivel novo = null;
        FonteDaRegua fr = fonte;
        try {
            PedRoupaRegua.Base bs = fr == null ? null : fr.base(mulher, c.esq);
            List<Map<String, double[]>> sn = bs == null ? null : fr.poses(bs, PedRoupa.KG[PedRoupa.NORMAL], PedRoupa.FORCA[PedRoupa.NORMAL]);
            List<Map<String, double[]>> sl = sn == null ? null : fr.poses(bs, PedRoupa.KG[g], PedRoupa.FORCA[m]);
            PedRoupaRegua.Corpo rc = sl == null ? null : fr.corpo(bs, mulher, CAPTURAS.get(chave(mulher, PedRoupa.NORMAL, PedRoupa.NORMAL)), d);
            if (rc != null) {
                List<double[][]> in = new java.util.ArrayList<>();
                List<double[][]> il = new java.util.ArrayList<>();
                for (int q = 0; q < sl.size(); q++) {
                    in.add(PedRoupaRegua.porIndice(c.esq, sn.get(q)));
                    il.add(PedRoupaRegua.porIndice(c.esq, sl.get(q)));
                }
                novo = new PedRoupa.Nivel(c, g, m, d, in, il, rc, sl);
            }
        } catch (RuntimeException e) {
            novo = null;
        }
        if (novo == null) {
            CONTAGEM.incrementAndGet(SEM_REGUA);
            String motivo = fr instanceof PedRoupaJogo jogo ? jogo.motivo : fr == null ? "sem fonte" : "fonte sem regua";
            novo = new PedRoupa.Nivel(c, g, m, d);
            boolean dizer;
            synchronized (FALHAS) {
                ESPERA[k] = ESPERA[k] == 0L ? ESPERA_MIN_NS : Math.min(ESPERA_MAX_NS, 2L * ESPERA[k]);
                FALHA_ATE[k] = relogio.getAsLong() + ESPERA[k];
                SEM_REGUA_NIVEL[k] = novo;
                dizer = !motivo.equals(MOTIVO[k]);
                MOTIVO[k] = motivo;
            }
            if (dizer) {
                registrar(String.format(Locale.ROOT, "[SMB PED] roupa: sem a regua do jogo (%s) %s g%dm%d; o nivel nao fica guardado e a roupa dele fica pendente",
                        motivo, sexo(mulher), g, m));
            }
            return novo;
        }
        synchronized (FALHAS) {
            SEM_REGUA_NIVEL[k] = null;
            ESPERA[k] = 0L;
            FALHA_ATE[k] = 0L;
            MOTIVO[k] = null;
        }
        synchronized (NIVEL) {
            PedRoupa.Nivel nv = NIVEL.get(k);
            if (nv != null) {
                return nv;
            }
            NIVEL.put(k, novo);
            podarNiveis(k);
            return novo;
        }
    }

    private static void podarNiveis(int manter) {
        long total = 0L;
        for (PedRoupa.Nivel n : NIVEL.values()) {
            total += n.bytes();
        }
        java.util.Iterator<Map.Entry<Integer, PedRoupa.Nivel>> it = NIVEL.entrySet().iterator();
        while (it.hasNext() && NIVEL.size() > 1 && (NIVEL.size() > NIVEIS_GUARDADOS || total > orcamentoNiveis)) {
            Map.Entry<Integer, PedRoupa.Nivel> e = it.next();
            if (e.getKey() == manter) {
                continue;
            }
            total -= e.getValue().bytes();
            it.remove();
        }
    }

    static long memoria() {
        long b = 0L;
        for (Captura c : CAPTURAS.values()) {
            b += c.bytes();
        }
        for (PedRoupa.Corpo c : CORPO.values()) {
            b += c.bytes();
        }
        synchronized (NIVEL) {
            for (PedRoupa.Nivel n : NIVEL.values()) {
                b += n.bytes();
            }
        }
        return b;
    }

    @SuppressWarnings("unchecked")
    static void ajustarNaCarga(Object cena, boolean mulher, int g, int m, String caminho) throws ReflectiveOperationException {
        campos(cena);
        Object sm = cenaMalha.get(cena);
        Object sk = cenaEsqueleto.get(cena);
        if (sm != null && sk != null) {
            VertexBufferObject.VertexArray va = (VertexBufferObject.VertexArray) malhaVertices.get(sm);
            int[] f = (int[]) malhaFaces.get(sm);
            Map<String, Integer> indices = (Map<String, Integer>) esqIndices.get(sk);
            List<Matrix4f> encaixes = (List<Matrix4f>) esqEncaixes.get(sk);
            if (va != null && f != null && indices != null && encaixes != null && doCache(va, f, indices, encaixes, mulher, g, m) >= 0) {
                registrar(String.format(Locale.ROOT, "[SMB PED] roupa %s %s g%dm%d: do cache do disco", semMarca(caminho), sexo(mulher), g, m));
                return;
            }
        }
        ajustarLida(ler(cena), mulher, g, m, caminho);
    }

    static String versaoDoCache() {
        String v = versaoDoCache;
        if (v != null) {
            return v;
        }
        PedRoupaHash h = new PedRoupaHash();
        int achadas = 0;
        for (Class<?> c : new Class<?>[]{PedRoupa.class, PedRoupaRegua.class, PedRoupaGancho.class, PedRoupaJogo.class, PedRoupaTabela.class,
                PedRoupaTabelaDados.class, PedRoupaCache.class, PedRoupaHash.class, PedFisico.class, PedRoupaProntos.class}) {
            try (java.io.InputStream in = c.getResourceAsStream(c.getSimpleName() + ".class")) {
                if (in != null) {
                    byte[] b = in.readAllBytes();
                    h.inteiro(b.length);
                    for (byte x : b) {
                        h.inteiro(x);
                    }
                    achadas++;
                }
            } catch (java.io.IOException e) {
                h.inteiro(-1);
            }
        }
        v = "roupa-cache f" + PedRoupaCache.FORMATO + " conta=" + PedRoupa.VERSAO + " tabela=" + PedRoupaTabelaDados.VERSAO + " prontos="
                + PedRoupaProntosDados.VERSAO + " codigo="
                + (achadas > 0 ? Long.toHexString(h.primeiro()) + "/" + achadas : "?");
        versaoDoCache = v;
        return v;
    }

    static void prepararCache() {
        if (PedRoupaCache.versao.isEmpty()) {
            PedRoupaCache.versao = versaoDoCache();
        }
        if (PedRoupaCache.raiz == null && fonte instanceof PedRoupaJogo && !GameServer.server) {
            try {
                String d = zombie.ZomboidFileSystem.instance.getCacheDirSub(PedRoupaCache.PASTA);
                if (d != null) {
                    PedRoupaCache.raiz = java.nio.file.Path.of(d);
                }
            } catch (RuntimeException e) {
                registrar("[SMB PED] roupa: sem a pasta do cache: " + e);
            }
        }
    }

    static long[] mascarasDoSexo(boolean mulher) {
        int k = mulher ? 1 : 0;
        synchronized (MASCARAS_DO_SEXO) {
            if (MASCARAS_DO_SEXO[k] == null) {
                FonteDaRegua fr = fonte;
                long[] a = fr == null ? null : fr.assinaturaDasMascaras(mulher);
                MASCARAS_DO_SEXO[k] = a == null ? new long[0] : a;
            }
            return MASCARAS_DO_SEXO[k];
        }
    }

    private static PedRoupaHash chaveComum(PedRoupa.Nivel nv, VertexBufferObject.VertexArray va, int[] f, boolean mulher) {
        long[] masc = mascarasDoSexo(mulher);
        if (masc.length != 2) {
            return null;
        }
        PedRoupaHash h = HASH.get().reiniciar();
        h.longo(nv.assinatura[0]);
        h.longo(nv.assinatura[1]);
        h.longo(masc[0]);
        h.longo(masc[1]);
        h.inteiro(orientacao);
        h.inteiro(mulher ? 1 : 0);
        int n = va.numVertices;
        h.inteiro(n);
        for (VertexBufferObject.VertexType tipo : TIPOS_DA_CHAVE) {
            int e = va.format.indexOf(tipo);
            h.inteiro(e);
            if (e < 0) {
                continue;
            }
            int comps = tipo == VertexBufferObject.VertexType.VertexArray || tipo == VertexBufferObject.VertexType.NormalArray ? 3 : 4;
            for (int v = 0; v < n; v++) {
                for (int c = 0; c < comps; c++) {
                    h.inteiro(Float.floatToRawIntBits(va.getElementFloat(v, e, c)));
                }
            }
        }
        h.ints(f);
        return h;
    }

    static boolean chaveDoCacheJogo(PedRoupa.Nivel nv, VertexBufferObject.VertexArray va, int[] f, Map<String, Integer> indices, List<Matrix4f> encaixes,
                                    boolean mulher, long[] saida) {
        PedRoupaHash h = chaveComum(nv, va, f, mulher);
        if (h == null) {
            return false;
        }
        int nb = encaixes.size();
        h.inteiro(nb);
        for (String nome : nv.corpo.esq.nomes) {
            Integer i = indices.get(nome);
            h.inteiro(i == null || i < 0 || i >= nb ? -1 : i);
        }
        for (int b = 0; b < nb; b++) {
            Matrix4f x = encaixes.get(b);
            if (x == null) {
                h.inteiro(-1);
                continue;
            }
            h.inteiro(Float.floatToRawIntBits(x.m00));
            h.inteiro(Float.floatToRawIntBits(x.m01));
            h.inteiro(Float.floatToRawIntBits(x.m02));
            h.inteiro(Float.floatToRawIntBits(x.m03));
            h.inteiro(Float.floatToRawIntBits(x.m10));
            h.inteiro(Float.floatToRawIntBits(x.m11));
            h.inteiro(Float.floatToRawIntBits(x.m12));
            h.inteiro(Float.floatToRawIntBits(x.m13));
            h.inteiro(Float.floatToRawIntBits(x.m20));
            h.inteiro(Float.floatToRawIntBits(x.m21));
            h.inteiro(Float.floatToRawIntBits(x.m22));
            h.inteiro(Float.floatToRawIntBits(x.m23));
            h.inteiro(Float.floatToRawIntBits(x.m30));
            h.inteiro(Float.floatToRawIntBits(x.m31));
            h.inteiro(Float.floatToRawIntBits(x.m32));
            h.inteiro(Float.floatToRawIntBits(x.m33));
        }
        saida[0] = h.primeiro();
        saida[1] = h.segundo();
        return true;
    }

    static boolean chaveDoCacheLida(PedRoupa.Nivel nv, Lida l, boolean mulher, long[] saida) {
        PedRoupaHash h = chaveComum(nv, l.va, l.f, mulher);
        if (h == null) {
            return false;
        }
        int nb = l.encaixe.length;
        h.inteiro(nb);
        for (String nome : nv.corpo.esq.nomes) {
            int achou = -1;
            for (int b = 0; b < l.ossos.length && achou < 0; b++) {
                if (nome.equals(l.ossos[b])) {
                    achou = b;
                }
            }
            h.inteiro(achou);
        }
        for (int b = 0; b < nb; b++) {
            double[] x = l.encaixe[b];
            if (x == null) {
                h.inteiro(-1);
                continue;
            }
            for (int k = 0; k < 16; k++) {
                h.inteiro(Float.floatToRawIntBits((float) x[k]));
            }
        }
        saida[0] = h.primeiro();
        saida[1] = h.segundo();
        return true;
    }

    private static final ThreadLocal<long[]> CHAVE = ThreadLocal.withInitial(() -> new long[2]);

    static int doCache(VertexBufferObject.VertexArray va, int[] f, Map<String, Integer> indices, List<Matrix4f> encaixes, boolean mulher, int g, int m) {
        if (orientacao == 0) {
            return -1;
        }
        prepararCache();
        PedRoupa.Nivel nv = nivel(mulher, g, m);
        if (nv == null || nv.regua == null && !nv.neutro()) {
            return -1;
        }
        long[] k = CHAVE.get();
        if (!chaveDoCacheJogo(nv, va, f, indices, encaixes, mulher, k)) {
            return -1;
        }
        int r = PedRoupaCache.ler(k[0], k[1], va);
        if (r >= 0) {
            CONTAGEM.incrementAndGet(DO_CACHE);
        }
        return r;
    }

    static final String[] PARTES_DO_SINAL = {"soldados", "area", "campo", "poses", "soma das poses"};
    static final java.util.Set<Integer> RECUSAS_DITAS = ConcurrentHashMap.newKeySet();

    static String recusa(long[] doJogo, long[] daTabela, int posesDoJogo, int posesDaTabela) {
        StringBuilder sb = new StringBuilder();
        if (posesDoJogo != posesDaTabela) {
            sb.append("numero de poses ").append(posesDoJogo).append(" na malha, ").append(posesDaTabela).append(" na tabela; ");
        }
        for (int i = 0; i < PARTES_DO_SINAL.length; i++) {
            long a = i < doJogo.length ? doJogo[i] : Long.MIN_VALUE;
            long b = daTabela != null && i < daTabela.length ? daTabela[i] : Long.MIN_VALUE;
            if (a != b) {
                sb.append(PARTES_DO_SINAL[i]).append(' ').append(a).append(" no jogo, ").append(b).append(" na tabela; ");
            }
        }
        return sb.toString();
    }

    static void dizerRecusa(PedRoupaTabela tb, PedRoupa.Nivel nv, boolean mulher, int indiceDoNivel) {
        if (RECUSAS_DITAS.add((mulher ? PedRoupaTabela.NIVEIS : 0) + indiceDoNivel)) {
            registrar(String.format(Locale.ROOT, "[SMB PED] roupa: tabela recusou o corpo %s g%dm%d: %s", mulher ? "Kate" : "Bob", nv.g, nv.m,
                    recusa(nv.sinal, tb.sinais[mulher ? 1 : 0][indiceDoNivel], nv.nivel.length, tb.poses)));
        }
    }

    static PedRoupa.Resultado escolher(PedRoupa.Nivel nv, PedRoupa.Malha malha, VertexBufferObject.VertexArray va, int[] f, boolean mulher, String caminho) {
        PedRoupaTabela tb = PedRoupaTabela.doPacote();
        int indiceDoNivel = nv.g * PedNiveis.POR_EIXO + nv.m;
        if (tb != null) {
            if (!tb.confere(mulher, indiceDoNivel, nv.sinal, nv.nivel.length)) {
                CONTAGEM.incrementAndGet(TABELA_RECUSADA);
                dizerRecusa(tb, nv, mulher, indiceDoNivel);
            } else {
                long[] tk = PedRoupaTabela.chave(va, f);
                int e = tb.procurar(tk[0], tk[1], va.numVertices, mulher);
                int c = e < 0 ? PedRoupaTabela.SEM_DECISAO : tb.codigoDe(e, indiceDoNivel);
                if (c != PedRoupaTabela.SEM_DECISAO) {
                    PedRoupa.Resultado r = PedRoupa.ajustarConhecida(nv, malha, PedRoupaTabela.degrau(c), PedRoupaTabela.fatores(c), tb.mascaraDe(e, indiceDoNivel));
                    if (r != null) {
                        CONTAGEM.incrementAndGet(CONHECIDAS);
                        return r;
                    }
                    CONTAGEM.incrementAndGet(CONHECIDA_RECUSADA);
                }
            }
        }
        CONTAGEM.incrementAndGet(DESCONHECIDAS);
        FonteDaRegua fr = fonte;
        return PedRoupa.ajustar(nv, malha, fr == null ? null : fr.itens(caminho, mulher));
    }

    static double[][] aoRepouso(PedRoupa.Esqueleto esq, double[] p, String[] ossos, int[][] osso, double[][] peso, double[][] encaixe,
                                double[] noCorpo) {
        int n = p.length / 3;
        double[][] ida = new double[n][];
        double[][] porOsso = new double[ossos.length][];
        for (int b = 0; b < ossos.length; b++) {
            int ob = esq.osso(ossos[b]);
            porOsso[b] = ob >= 0 && encaixe[b] != null ? PedRoupa.mul(esq.mundo[ob], encaixe[b]) : null;
        }
        for (int v = 0; v < n; v++) {
            double[] a = new double[12];
            double soma = 0.0;
            for (int q = 0; q < osso[v].length; q++) {
                double[] M = porOsso[osso[v][q]];
                if (M == null) {
                    continue;
                }
                double w = peso[v][q];
                soma += w;
                for (int k = 0; k < 12; k++) {
                    a[k] += w * M[k];
                }
            }
            if (soma <= 1e-9) {
                a = new double[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
            } else {
                for (int k = 0; k < 12; k++) {
                    a[k] /= soma;
                }
            }
            ida[v] = a;
            double x = p[3 * v];
            double y = p[3 * v + 1];
            double z = p[3 * v + 2];
            for (int i = 0; i < 3; i++) {
                noCorpo[3 * v + i] = a[4 * i] * x + a[4 * i + 1] * y + a[4 * i + 2] * z + a[4 * i + 3] * PedRoupa.CM;
            }
        }
        return ida;
    }

    static PedRoupa.Resultado ajustarLida(Lida l, boolean mulher, int g, int m, String caminho) {
        long t0 = System.nanoTime();
        PedRoupa.Nivel nv = nivel(mulher, g, m);
        if (l == null) {
            CONTAGEM.incrementAndGet(4);
            return null;
        }
        if (nv == null || orientacao == 0) {
            CONTAGEM.incrementAndGet(4);
            ficouSemAjuste(caminho, mulher, g, m, nv == null ? "sem o corpo do nivel capturado" : "sem o encaixe do esqueleto");
            return null;
        }
        if (nv.regua == null && !nv.neutro()) {
            ficouSemAjuste(caminho, mulher, g, m, "sem a regua do jogo");
            return null;
        }
        if (PedRoupaProntos.aplicar(nv, l.va, l.f, mulher) == 1) {
            CONTAGEM.incrementAndGet(PRONTAS);
            CONTAGEM.addAndGet(7, (System.nanoTime() - t0) / 1000L);
            registrar(String.format(Locale.ROOT, "[SMB PED] roupa %s %s g%dm%d: pronto, %d vertices, %.1f ms", semMarca(caminho), sexo(mulher), g, m,
                    l.va.numVertices, (System.nanoTime() - t0) / 1e6));
            return new PedRoupa.Resultado(null, PedRoupa.PRONTO, Double.NaN, Double.NaN, new double[0], new double[]{Double.NaN, Double.NaN, Double.NaN});
        }
        PedRoupa.Esqueleto esq = nv.corpo.esq;
        int n = l.p.length / 3;
        double[] noCorpo = new double[3 * n];
        double[][] enc = new double[l.ossos.length][];
        for (int b = 0; b < l.ossos.length; b++) {
            enc[b] = encaixe(l.encaixe[b]);
        }
        double[][] ida = aoRepouso(esq, l.p, l.ossos, l.osso, l.peso, enc, noCorpo);
        prepararCache();
        long[] ck = new long[2];
        boolean comCache = chaveDoCacheLida(nv, l, mulher, ck);
        if (longe(nv.corpo, noCorpo)) {
            CONTAGEM.incrementAndGet(3);
            registrar(String.format(Locale.ROOT, "[SMB PED] roupa longe do corpo, fica a do jogo: %s", caminho));
            if (comCache) {
                PedRoupaCache.gravar(ck[0], ck[1], l.va, true);
            }
            return null;
        }
        PedRoupa.Resultado r = escolher(nv, new PedRoupa.Malha(noCorpo, l.f, l.ossos, l.osso, l.peso), l.va, l.f, mulher, caminho);
        if (!r.mexeu()) {
            CONTAGEM.incrementAndGet(2);
            if (comCache) {
                PedRoupaCache.gravar(ck[0], ck[1], l.va, true);
            }
            registrar(String.format(Locale.ROOT, "[SMB PED] roupa %s %s g%dm%d: %s pela regua, %d vertices, %.1f ms", semMarca(caminho), sexo(mulher), g, m,
                    r.degrau, n, (System.nanoTime() - t0) / 1e6));
            return r;
        }
        double[] novo = new double[3 * n];
        for (int v = 0; v < n; v++) {
            double dx = r.p[3 * v] - noCorpo[3 * v];
            double dy = r.p[3 * v + 1] - noCorpo[3 * v + 1];
            double dz = r.p[3 * v + 2] - noCorpo[3 * v + 2];
            double[] A = PedRoupa.inversa3(ida[v], false);
            novo[3 * v] = l.p[3 * v] + A[0] * dx + A[1] * dy + A[2] * dz;
            novo[3 * v + 1] = l.p[3 * v + 1] + A[3] * dx + A[4] * dy + A[5] * dz;
            novo[3 * v + 2] = l.p[3 * v + 2] + A[6] * dx + A[7] * dy + A[8] * dz;
        }
        escreverNovo(l, novo, n);
        if (comCache) {
            PedRoupaCache.gravar(ck[0], ck[1], l.va, false);
        }
        CONTAGEM.incrementAndGet(6);
        CONTAGEM.addAndGet(7, (System.nanoTime() - t0) / 1000L);
        registrar(String.format(Locale.ROOT, "[SMB PED] roupa %s %s g%dm%d: %s, %d vertices, maior %.1f cm, %.1f ms", semMarca(caminho),
                sexo(mulher), g, m, r.degrau, n, r.maior, (System.nanoTime() - t0) / 1e6));
        return r;
    }

    static String semMarca(String caminho) {
        if (caminho == null) {
            return "?";
        }
        int i = caminho.indexOf('|');
        return i > 0 ? caminho.substring(0, i) : caminho;
    }

    static void escreverNovo(Lida l, double[] novo, int n) {
        int pos = l.va.format.indexOf(VertexBufferObject.VertexType.VertexArray);
        int pn = l.va.format.indexOf(VertexBufferObject.VertexType.NormalArray);
        double[] antes = normaisDeFace(l.p, l.f, n);
        double[] depois = normaisDeFace(novo, l.f, n);
        for (int v = 0; v < n; v++) {
            l.va.setElement(v, pos, (float) (novo[3 * v] / PedRoupa.CM), (float) (novo[3 * v + 1] / PedRoupa.CM),
                    (float) (novo[3 * v + 2] / PedRoupa.CM));
            if (pn >= 0) {
                double nx = l.va.getElementFloat(v, pn, 0) + depois[3 * v] - antes[3 * v];
                double ny = l.va.getElementFloat(v, pn, 1) + depois[3 * v + 1] - antes[3 * v + 1];
                double nz = l.va.getElementFloat(v, pn, 2) + depois[3 * v + 2] - antes[3 * v + 2];
                double L = Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (L > 1e-9) {
                    l.va.setElement(v, pn, (float) (nx / L), (float) (ny / L), (float) (nz / L));
                }
            }
        }
    }

    static boolean longe(PedRoupa.Corpo c, double[] p) {
        int n = p.length / 3;
        if (n == 0) {
            return true;
        }
        int ntri = c.cen.length / 3;
        int passo = Math.max(1, n / 64);
        int perto = 0;
        int vistos = 0;
        for (int v = 0; v < n; v += passo) {
            double melhor = Double.POSITIVE_INFINITY;
            for (int t = 0; t < ntri; t++) {
                double ex = c.cen[3 * t] - p[3 * v];
                double ey = c.cen[3 * t + 1] - p[3 * v + 1];
                double ez = c.cen[3 * t + 2] - p[3 * v + 2];
                melhor = Math.min(melhor, ex * ex + ey * ey + ez * ez);
            }
            vistos++;
            if (melhor <= LONGE_CM * LONGE_CM) {
                perto++;
            }
        }
        return 2 * perto < vistos;
    }

    static double[] normaisDeFace(double[] p, int[] f, int n) {
        double[] out = new double[3 * n];
        for (int t = 0; t < f.length / 3; t++) {
            int a = f[3 * t];
            int b = f[3 * t + 1];
            int c = f[3 * t + 2];
            double[] x = PedRoupa.cruz(p[3 * b] - p[3 * a], p[3 * b + 1] - p[3 * a + 1], p[3 * b + 2] - p[3 * a + 2],
                    p[3 * c] - p[3 * a], p[3 * c + 1] - p[3 * a + 1], p[3 * c + 2] - p[3 * a + 2]);
            for (int v : new int[]{a, b, c}) {
                out[3 * v] += x[0];
                out[3 * v + 1] += x[1];
                out[3 * v + 2] += x[2];
            }
        }
        for (int v = 0; v < n; v++) {
            double L = Math.sqrt(out[3 * v] * out[3 * v] + out[3 * v + 1] * out[3 * v + 1] + out[3 * v + 2] * out[3 * v + 2]);
            if (L > 1e-12) {
                out[3 * v] /= L;
                out[3 * v + 1] /= L;
                out[3 * v + 2] /= L;
            }
        }
        return out;
    }

    static void registrar(String linha) {
        Consumer<String> d = diario;
        if (d != null) {
            d.accept(linha);
        }
    }

    static void avisar(Throwable erro) {
        if (!avisado) {
            avisado = true;
            registrar("[SMB PED] roupa falhou e ficou a do jogo: " + erro);
        }
        PedFisico.avisar(erro);
    }

    static void zerar() {
        CAPTURAS.clear();
        CORPO.clear();
        synchronized (NIVEL) {
            NIVEL.clear();
        }
        for (int i = 0; i < CONTAGEM.length(); i++) {
            CONTAGEM.set(i, 0L);
        }
        synchronized (MASCARAS_DO_SEXO) {
            MASCARAS_DO_SEXO[0] = null;
            MASCARAS_DO_SEXO[1] = null;
        }
        ligada = true;
        avisado = false;
        orientacao = 0;
        for (int k = 0; k < PedNiveis.TODOS; k++) {
            GERACAO.set(k, 0);
        }
        MALHAS_SEM_AJUSTE.clear();
        PENDENTES.set(0L);
        RENOVADOS.set(0L);
        synchronized (FALHAS) {
            java.util.Arrays.fill(FALHA_ATE, 0L);
            java.util.Arrays.fill(ESPERA, 0L);
            java.util.Arrays.fill(MOTIVO, null);
            java.util.Arrays.fill(SEM_REGUA_NIVEL, null);
        }
        LINHAS_NO_CONSOLE.set(0L);
        proximaTentativa = 0L;
    }

    public static String contagem() {
        return String.format(Locale.ROOT, "marcadas=%d corpos_capturados=%d originais=%d longe=%d sem_nivel=%d erros=%d ajustadas=%d ms_ajuste=%.1f kb=%d sem_regua=%d"
                        + " conhecidas=%d desconhecidas=%d tabela_recusada=%d do_cache=%d conhecida_recusada=%d prontas=%d sem_ajuste=%d renovadas=%d %s",
                CONTAGEM.get(0), CONTAGEM.get(1), CONTAGEM.get(2), CONTAGEM.get(3), CONTAGEM.get(4), CONTAGEM.get(5), CONTAGEM.get(6),
                CONTAGEM.get(7) / 1000.0, memoria() / 1024L, CONTAGEM.get(SEM_REGUA), CONTAGEM.get(CONHECIDAS), CONTAGEM.get(DESCONHECIDAS),
                CONTAGEM.get(TABELA_RECUSADA), CONTAGEM.get(DO_CACHE), CONTAGEM.get(CONHECIDA_RECUSADA), CONTAGEM.get(PRONTAS), CONTAGEM.get(SEM_AJUSTE),
                CONTAGEM.get(RENOVADAS), PedRoupaCache.contagem());
    }

    static Map<String, Integer> estado() {
        Map<String, Integer> m = new HashMap<>();
        m.put("capturas", CAPTURAS.size());
        m.put("corpos", CORPO.size());
        synchronized (NIVEL) {
            m.put("niveis", NIVEL.size());
        }
        m.put("corpos_por_sexo", CORPOS);
        return m;
    }
}
