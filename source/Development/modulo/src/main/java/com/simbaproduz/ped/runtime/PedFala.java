package com.simbaproduz.ped.runtime;

import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLongArray;

public final class PedFala {
    public static final int DESLIGADA = -1;
    public static final int GENERICA = 0;
    public static final int VOLUME = 1;
    public static final int FORMAS = 2;
    static final int TAXA = 24000;
    static final int VAGAS = 16;
    static final int MAX_ID = 1024;
    static final int H = 32;
    static final int ATRASO = 8;
    static final int NF = 128;
    static final int N6 = 120;
    static final int NM = NF / 2;
    static final double RAIA = 6000.0 / NF;
    static final int SIL = 0;
    static final int VOGAL = 1;
    static final int MBP = 2;
    static final int CONS = 3;
    static final int CH_S = 4;
    static final int CH_F = 5;
    static final int CH_X = 6;
    static final int SO_VOLUME = 7;
    static final int SUSSURRO = 0;
    static final int NORMAL = 1;
    static final int GRITO = 2;
    static final double LIM_ABS_LIGA = -60.0;
    static final double LIM_ABS_DESLIGA = -63.0;
    static final double ACIMA_LIGA = 12.0;
    static final double ACIMA_DESLIGA = 9.0;
    static final double CHIADO = 0.45;
    static final double CHIADO_VOZ = 0.12;
    static final double VALE_DB = 5.0;
    static final double CHIADO_PISO = 30.0;
    static final double F_FRACO = 19.0;
    static final double PISO_VOZ = 26.0;
    static final double LOG16 = Math.log(1.6);
    static final double ANTECIPA_MANDIBULA = 0.07;
    static final double ANTECIPA_LABIO = 0.10;
    static final double VOLUME_MANDIBULA = 4.0;
    static final long JANELA_NS = 20_000_000L;
    static final long FOLGA_NS = 30_000_000L;
    static final long REANCORA_NS = 60_000_000L;
    static final long SEM_ANCORA = Long.MIN_VALUE;
    static final int VISTO_MS = 500;
    static final int MAX_PEDACOS = 15;
    static final int MAX_FECHOS = 50;
    static final int CALADO_TOMA = 150;
    static final int ALEM_DO_PUBLICADO = 5;
    static final double PX_SO_BOCA = 28.0;
    static final double TETO_FORMAS_NS = 50_000.0;
    static final double TETO_VOLUME_NS = 150_000.0;
    static final int AQUECIMENTO = 64;
    static final long ESPERA_MIN_NS = 10_000_000_000L;
    static final long ESPERA_MAX_NS = 320_000_000_000L;
    static final long RECAIDA_NS = 30_000_000_000L;
    static final double ATRASO_PADRAO_S = 0.333;
    static final double GEN_SILABA_HZ = 4.5;
    static final double GEN_ONDA_HZ = 0.8;
    static final double GEN_MANDIBULA = 2.4;
    static final double GEN_SOBE_S = 0.08;
    static final double GEN_DESCE_S = 0.35;
    static final long GEN_PAUSA_NS = 400_000_000L;

    static final double[] HANN = new double[NF];
    static final double[] COS = new double[NM / 2];
    static final double[] SEN = new double[NM / 2];
    static final double[] CK = new double[NM];
    static final double[] SK = new double[NM];
    static final int[] REV = new int[NM];
    static final double[] FR = new double[NF / 2 + 1];
    static final double[] FR2 = new double[NF / 2 + 1];
    static final double[] re = new double[NM];
    static final double[] im = new double[NM];
    static final double[] POT = new double[NM];

    static final short[] vagaDoId = new short[MAX_ID];
    static final int[] idDaVaga = new int[VAGAS];
    static final int[] nivelDaVaga = new int[VAGAS];
    static final long[] sHi = new long[VAGAS];
    static final long[] sMid = new long[VAGAS];
    static final long[] sU = new long[VAGAS];
    static final long[] sE = new long[VAGAS];
    static final int[][] u6 = new int[VAGAS][NF];
    static final int[] n6 = new int[VAGAS];
    static final double[] piso = new double[VAGAS];
    static final double[] teto = new double[VAGAS];
    static final double[] fala = new double[VAGAS];
    static final double[] pico = new double[VAGAS];
    static final double[] curto = new double[VAGAS];
    static final double[] brilho = new double[VAGAS];
    static final double[] brilhoCurto = new double[VAGAS];
    static final double[] f1Alto = new double[VAGAS];
    static final boolean[] ativo = new boolean[VAGAS];
    static final boolean[] comecou = new boolean[VAGAS];
    static final int[] histAlto = new int[VAGAS];
    static final int[] histBaixo = new int[VAGAS];
    static final int[] intensidade = new int[VAGAS];
    static final int[] janela = new int[VAGAS];
    static final int[] ultimoAcento = new int[VAGAS];
    static final int[] acentos = new int[VAGAS];
    static final int[] ultimaEnfase = new int[VAGAS];
    static final int[] vozVista = new int[VAGAS];
    static final int[] calado = new int[VAGAS];
    static final double[][] hDb = new double[VAGAS][H];
    static final double[][] hF1 = new double[VAGAS][H];
    static final double[][] hC2 = new double[VAGAS][H];
    static final double[][] hFd = new double[VAGAS][H];
    static final double[][] hAn = new double[VAGAS][H];
    static final double[][] hLv = new double[VAGAS][H];
    static final byte[][] hBruta = new byte[VAGAS][H];
    static final byte[][] hInt = new byte[VAGAS][H];
    static final byte[][] hEnf = new byte[VAGAS][H];
    static final byte[][] hCal = new byte[VAGAS][H];
    static final long[][] anel = new long[VAGAS][H];
    static final AtomicIntegerArray publicada = new AtomicIntegerArray(VAGAS);
    static final AtomicIntegerArray geracao = new AtomicIntegerArray(VAGAS);
    static final AtomicLongArray ancora = new AtomicLongArray(VAGAS);
    static final AtomicIntegerArray vistoMs = new AtomicIntegerArray(MAX_ID);
    static final int[] pedacos = new int[VAGAS];
    static final boolean[] descartando = new boolean[VAGAS];
    static final boolean[] tempoAntes = new boolean[VAGAS];
    static final int[] caladoDados = new int[VAGAS];
    static final long[] custoJanela = new long[VAGAS];
    static final Cara[] CARAS = new Cara[VAGAS];
    static final long[] genUltimo = new long[MAX_ID];
    static final long[] genInicio = new long[MAX_ID];
    static final long[] genFim = new long[MAX_ID];
    static final double[] genPeso = new double[MAX_ID];
    static final double[] genAlvo = new double[11];
    static final AtomicLongArray CONTAGEM = new AtomicLongArray(16);
    static final String[] CONTADORES = {"janelas", "ffts", "fechos_por_tempo", "reancoras", "atrasos", "vagas_dadas", "vagas_soltas",
            "sem_vaga", "quedas", "subidas", "falhas", "rostos_analise", "rostos_genericos", "reinicios", "volume", "locais"};

    static volatile int opcao = FORMAS;
    static volatile int nivelOrcamento = FORMAS;
    static volatile int nivelGlobal = FORMAS;
    static volatile boolean analisando = true;
    static volatile boolean quebrada;
    static volatile Throwable erro;
    static volatile boolean relatado;
    static volatile double pxRosto = 400.0;
    static volatile double atrasoS = ATRASO_PADRAO_S;
    static volatile long relogioFixo;
    static volatile double custoVisto;
    static double custoMedio;
    static int aquecendo = AQUECIMENTO;
    static long espera = ESPERA_MIN_NS;
    static long caiuEm;
    static long subiuEm = Long.MIN_VALUE / 2;
    static int idLocal = -1;
    static boolean dadosLocais;

    static final double[] F_REPOUSO = {0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0};
    static final double[] F_PAUSA = {0.6, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.02, 0.0, -0.02};
    static final double[] F_MBP = {0.0, -0.15, 0.06, 0.0, -0.15, 0.06, 0.0, 0.06, -0.02, 0.06, 0.02};
    static final double[] F_CONS = {1.0, 0.08, 0.0, 0.0, 0.08, 0.0, 0.0, 0.0, 0.12, 0.0, -0.10};
    static final double[] F_SZ = {0.5, 0.25, -0.05, 0.05, 0.25, -0.05, 0.05, 0.0, 0.14, 0.0, -0.14};
    static final double[] F_FV = {3.5, 0.10, 0.0, 0.0, 0.10, 0.0, 0.0, 0.0, 0.38, -0.45, 0.42};
    static final double[] F_CHX = {1.5, -0.75, 0.40, 0.0, -0.75, 0.40, 0.0, 0.35, 0.10, 0.35, -0.12};
    static final double[] F_I = {1.2, 0.55, -0.08, 0.12, 0.55, -0.08, 0.12, -0.02, 0.18, -0.02, -0.12};
    static final double[] F_E = {3.2, 0.42, -0.06, 0.08, 0.42, -0.06, 0.08, -0.02, 0.24, -0.02, -0.20};
    static final double[] F_MEIA = {3.0, -0.10, 0.0, -0.05, -0.10, 0.0, -0.05, 0.0, 0.14, 0.0, -0.10};
    static final double[] F_A = {7.5, -0.40, 0.08, -0.18, -0.40, 0.08, -0.18, 0.0, 0.30, 0.0, -0.08};
    static final double[] F_O = {6.0, -1.05, 0.35, -0.08, -1.05, 0.35, -0.08, 0.20, 0.04, 0.20, -0.20};
    static final double[] F_U = {3.5, -1.25, 0.60, 0.0, -1.25, 0.60, 0.0, 0.45, -0.02, 0.45, 0.04};
    static final double[] F_GRITO = {17.0, 0.45, -0.10, -0.45, 0.45, -0.10, -0.45, 0.0, 0.30, 0.0, -0.34};
    static final double[] SOB_GRITO = {-2.4, 1.1, -12.5};

    static {
        for (int i = 0; i < N6; i++) {
            HANN[i] = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * (i + 0.5) / N6);
        }
        for (int i = 0; i < NM / 2; i++) {
            COS[i] = Math.cos(2.0 * Math.PI * i / NM);
            SEN[i] = Math.sin(2.0 * Math.PI * i / NM);
        }
        for (int i = 0; i < NM; i++) {
            REV[i] = Integer.reverse(i) >>> 26;
            CK[i] = Math.cos(2.0 * Math.PI * i / NF);
            SK[i] = Math.sin(2.0 * Math.PI * i / NF);
        }
        for (int i = 0; i <= NF / 2; i++) {
            FR[i] = i * RAIA;
            FR2[i] = FR[i] * FR[i];
        }
        Arrays.fill(vagaDoId, (short) -1);
        for (int v = 0; v < VAGAS; v++) {
            CARAS[v] = new Cara();
            idDaVaga[v] = -1;
            zerarVaga(v, FORMAS);
        }
    }

    private PedFala() {
    }

    static final class Cara {
        final double[] boca = new double[11];
        final double[] labio = new double[11];
        final double[] ultVogal = new double[11];
        final double[] aL = new double[11];
        final double[] aM = new double[11];
        double mand;
        double peso;
        double grito;
        double gritoBoca;
        double sussurro;
        double enfaseEm = -1e9;
        double fechaAte = -1.0;
        double sobe;
        double junta;
        double gira;
        double inclina;
        double dtCache = -1.0;
        double k150;
        double k400;
        double k300;
        double k60;
        double k25;
        double k40;
        double k80;
        double k350;
        int prontos;
        int lida = -1;
        int forma;
        int intensidade = NORMAL;
        boolean semPiscar;
        boolean emFecho;
        double ultimoT = -1.0;
        double neutra = 1.0;
        int id = -1;
        int geracao = -1;
    }

    public static void opcao(int nivel) {
        opcao = Math.max(DESLIGADA, Math.min(FORMAS, nivel));
        calcularNivel();
    }

    public static int opcao() {
        return opcao;
    }

    public static int nivel() {
        return nivelGlobal;
    }

    public static void atraso(double segundos) {
        if (segundos >= 0.0 && segundos <= 0.6) {
            atrasoS = segundos;
        }
    }

    static long agoraNs() {
        long r = relogioFixo;
        return r != 0L ? r : System.nanoTime();
    }

    static int ms(long agora) {
        return (int) (agora / 1_000_000L) | 1;
    }

    static boolean visto(int id, long agora) {
        if (id < 0 || id >= MAX_ID) {
            return false;
        }
        int m = vistoMs.get(id);
        return m != 0 && ms(agora) - m <= VISTO_MS;
    }

    static void ver(int id, long agora) {
        if (id >= 0 && id < MAX_ID) {
            vistoMs.lazySet(id, ms(agora));
        }
    }

    static void contar(int i) {
        CONTAGEM.lazySet(i, CONTAGEM.get(i) + 1);
    }

    static int calcularNivel() {
        int n = Math.min(opcao, nivelOrcamento);
        if (n > VOLUME && pxRosto < PX_SO_BOCA) {
            n = VOLUME;
        }
        if (quebrada) {
            n = Math.min(n, GENERICA);
        }
        if (n != nivelGlobal) {
            nivelGlobal = n;
        }
        boolean a = n >= VOLUME;
        if (a != analisando) {
            analisando = a;
        }
        return n;
    }

    static void quebrou(Throwable falha) {
        if (erro == null) {
            erro = falha;
        }
        quebrada = true;
        contar(10);
        calcularNivel();
    }

    static void relatar() {
        Throwable e = erro;
        if (e != null && !relatado) {
            relatado = true;
            PedFisico.avisar(e);
        }
    }

    static void zerarVaga(int v, int nivel) {
        sHi[v] = 0L;
        sMid[v] = 0L;
        sU[v] = 0L;
        sE[v] = 0L;
        n6[v] = 0;
        publicada.set(v, 0);
        janela[v] = 0;
        comecou[v] = false;
        ativo[v] = false;
        vozVista[v] = 0;
        calado[v] = 0;
        histAlto[v] = 0;
        histBaixo[v] = 0;
        intensidade[v] = NORMAL;
        ultimoAcento[v] = 0;
        acentos[v] = 0;
        ultimaEnfase[v] = 0;
        f1Alto[v] = 600.0;
        Arrays.fill(anel[v], 0L);
        Arrays.fill(hBruta[v], (byte) 0);
        pedacos[v] = 0;
        descartando[v] = false;
        tempoAntes[v] = false;
        caladoDados[v] = 0;
        custoJanela[v] = 0L;
        nivelDaVaga[v] = nivel;
        ancora.set(v, SEM_ANCORA);
    }

    static void zerarCara(Cara f) {
        Arrays.fill(f.boca, 0.0);
        Arrays.fill(f.labio, 0.0);
        Arrays.fill(f.ultVogal, 0.0);
        Arrays.fill(f.aL, 0.0);
        Arrays.fill(f.aM, 0.0);
        f.mand = 0.0;
        f.peso = 0.0;
        f.grito = 0.0;
        f.gritoBoca = 0.0;
        f.sussurro = 0.0;
        f.enfaseEm = -1e9;
        f.fechaAte = -1.0;
        f.sobe = 0.0;
        f.junta = 0.0;
        f.gira = 0.0;
        f.inclina = 0.0;
        f.dtCache = -1.0;
        f.k150 = 0.0;
        f.k400 = 0.0;
        f.k300 = 0.0;
        f.k60 = 0.0;
        f.k25 = 0.0;
        f.k40 = 0.0;
        f.k80 = 0.0;
        f.k350 = 0.0;
        f.prontos = 0;
        f.lida = -1;
        f.forma = 0;
        f.intensidade = NORMAL;
        f.semPiscar = false;
        f.emFecho = false;
        f.ultimoT = -1.0;
        f.neutra = 1.0;
    }

    static void zerarTudo() {
        Arrays.fill(vagaDoId, (short) -1);
        for (int v = 0; v < VAGAS; v++) {
            idDaVaga[v] = -1;
            zerarVaga(v, FORMAS);
            zerarCara(CARAS[v]);
            CARAS[v].id = -1;
            CARAS[v].geracao = -1;
            geracao.set(v, 0);
        }
        for (int i = 0; i < MAX_ID; i++) {
            vistoMs.set(i, 0);
        }
        Arrays.fill(genUltimo, 0L);
        Arrays.fill(genInicio, 0L);
        Arrays.fill(genFim, 0L);
        Arrays.fill(genPeso, 0.0);
        for (int i = 0; i < CONTAGEM.length(); i++) {
            CONTAGEM.set(i, 0L);
        }
        opcao = FORMAS;
        nivelOrcamento = FORMAS;
        quebrada = false;
        erro = null;
        relatado = false;
        pxRosto = 400.0;
        atrasoS = ATRASO_PADRAO_S;
        custoMedio = 0.0;
        custoVisto = 0.0;
        aquecendo = AQUECIMENTO;
        espera = ESPERA_MIN_NS;
        caiuEm = 0L;
        subiuEm = Long.MIN_VALUE / 2;
        idLocal = -1;
        dadosLocais = false;
        calcularNivel();
    }

    static void reiniciar(int v, int nivel) {
        zerarVaga(v, nivel);
        geracao.incrementAndGet(v);
        contar(13);
    }

    static void soltar(int v) {
        int id = idDaVaga[v];
        if (id >= 0 && id < MAX_ID && vagaDoId[id] == v) {
            vagaDoId[id] = -1;
        }
        idDaVaga[v] = -1;
        geracao.incrementAndGet(v);
        contar(6);
    }

    static int atribuir(int id, long agora) {
        int livre = -1;
        int maisCalada = -1;
        int calada = -1;
        for (int k = 0; k < VAGAS; k++) {
            int dono = idDaVaga[k];
            if (dono < 0 || !visto(dono, agora)) {
                livre = k;
                break;
            }
            if (caladoDados[k] > calada) {
                calada = caladoDados[k];
                maisCalada = k;
            }
        }
        int v = livre >= 0 ? livre : calada >= CALADO_TOMA ? maisCalada : -1;
        if (v < 0) {
            contar(7);
            return -1;
        }
        if (idDaVaga[v] >= 0) {
            soltar(v);
        }
        zerarVaga(v, calcularNivel());
        idDaVaga[v] = id;
        vagaDoId[id] = (short) v;
        geracao.incrementAndGet(v);
        contar(5);
        return v;
    }

    static int vagaDosDados(int id) {
        int v = vagaDoId[id];
        if (v >= 0 && idDaVaga[v] == id) {
            return v;
        }
        long agora = agoraNs();
        if (!visto(id, agora)) {
            return -1;
        }
        return atribuir(id, agora);
    }

    static void pedaco(long id, byte[] buf, int n) {
        if (!analisando || id < 0 || id >= MAX_ID) {
            return;
        }
        int v = vagaDosDados((int) id);
        if (v < 0) {
            return;
        }
        if (descartando[v]) {
            return;
        }
        if (++pedacos[v] > MAX_PEDACOS) {
            descartando[v] = true;
            contar(4);
            reiniciar(v, nivelDaVaga[v]);
            descartando[v] = true;
            return;
        }
        int jm = janela[v];
        boolean mede = (jm & 7) == 0;
        long t0 = mede ? agoraNs() : 0L;
        entrar(v, buf, n);
        if (mede) {
            medir(v, jm, t0);
        }
    }

    static void fimDaPuxada(long id) {
        if (id < 0 || id >= MAX_ID) {
            return;
        }
        if (!analisando) {
            if (opcao > nivelOrcamento && !quebrada) {
                tentarSubir(agoraNs());
            }
            return;
        }
        int v = vagaDoId[(int) id];
        if (v < 0 || idDaVaga[v] != id) {
            return;
        }
        boolean vazia = pedacos[v] == 0;
        pedacos[v] = 0;
        if (descartando[v]) {
            descartando[v] = false;
            return;
        }
        if (vazia) {
            ociosa(v);
        }
        if (nivelOrcamento < opcao) {
            tentarSubir(agoraNs());
        }
    }

    static void local(long id, byte[] buf, long n) {
        if (!analisando || id < 0 || id >= MAX_ID) {
            return;
        }
        int bytes = (int) Math.min(n, buf.length);
        if (bytes <= 0) {
            return;
        }
        idLocal = (int) id;
        dadosLocais = true;
        int v = vagaDosDados((int) id);
        if (v < 0) {
            return;
        }
        contar(15);
        int jm = janela[v];
        boolean mede = (jm & 7) == 0;
        long t0 = mede ? agoraNs() : 0L;
        entrar(v, buf, bytes);
        if (mede) {
            medir(v, jm, t0);
        }
    }

    static void fimDoMicrofone() {
        int id = idLocal;
        if (id < 0) {
            return;
        }
        if (!analisando) {
            if (opcao > nivelOrcamento && !quebrada) {
                tentarSubir(agoraNs());
            }
            return;
        }
        boolean houve = dadosLocais;
        dadosLocais = false;
        if (houve) {
            return;
        }
        int v = vagaDoId[id];
        if (v < 0 || idDaVaga[v] != id) {
            return;
        }
        ociosa(v);
    }

    static void ociosa(int v) {
        int jm = janela[v];
        boolean mede = (jm & 7) == 0;
        long t0 = agoraNs();
        porTempo(v, t0);
        if (mede && idDaVaga[v] >= 0) {
            medir(v, jm, t0);
        }
    }

    static void porTempo(int v, long agora) {
        int fechos = 0;
        while (idDaVaga[v] >= 0) {
            long a = ancora.get(v);
            if (a == SEM_ANCORA || agora <= a + (janela[v] + 1) * JANELA_NS + FOLGA_NS) {
                return;
            }
            if (++fechos > MAX_FECHOS) {
                reiniciar(v, nivelDaVaga[v]);
                return;
            }
            tempoAntes[v] = true;
            caladoDados[v]++;
            contar(2);
            if (!fecharJanela(v, agora)) {
                return;
            }
        }
    }

    static void medir(int v, int jm, long t0) {
        long agora = agoraNs();
        custoJanela[v] += agora - t0;
        if (janela[v] != jm || idDaVaga[v] < 0) {
            long c = custoJanela[v];
            custoJanela[v] = 0L;
            orcamento(c, agora);
        }
    }

    static void orcamento(long custo, long agora) {
        if (aquecendo > 0) {
            aquecendo--;
            return;
        }
        int nv = nivelOrcamento;
        if (nv < VOLUME) {
            return;
        }
        double tetoNs = nv >= FORMAS ? TETO_FORMAS_NS : TETO_VOLUME_NS;
        double c = Math.min((double) custo, 2.0 * tetoNs);
        custoMedio += (c - custoMedio) / 16.0;
        custoVisto = custoMedio;
        if (custoMedio > tetoNs) {
            nivelOrcamento = nv - 1;
            espera = agora - subiuEm < RECAIDA_NS ? Math.min(espera * 2L, ESPERA_MAX_NS) : ESPERA_MIN_NS;
            caiuEm = agora;
            custoMedio = 0.0;
            contar(8);
            calcularNivel();
        }
    }

    static void tentarSubir(long agora) {
        int nv = nivelOrcamento;
        if (nv >= FORMAS || agora - caiuEm < espera) {
            return;
        }
        nivelOrcamento = nv + 1;
        subiuEm = agora;
        custoMedio = 0.0;
        contar(9);
        calcularNivel();
    }

    static void entrar(int v, byte[] buf, int n) {
        int i = 0;
        boolean formas = nivelDaVaga[v] == FORMAS;
        while (i + 7 < n) {
            int fim = Math.min(n, i + (N6 - n6[v]) * 8);
            i = formas ? somar(v, buf, i, fim) : somarVolume(v, buf, i, fim);
            if (n6[v] == N6) {
                if (!fecharPorDados(v)) {
                    return;
                }
                formas = nivelDaVaga[v] == FORMAS;
            }
        }
    }

    static boolean fecharPorDados(int v) {
        long agora = agoraNs();
        long o = agora - (janela[v] + 1) * JANELA_NS;
        long a = ancora.get(v);
        if (a == SEM_ANCORA || tempoAntes[v] || Math.abs(o - a) > REANCORA_NS) {
            if (a != SEM_ANCORA) {
                contar(3);
            }
            ancora.set(v, o);
        } else if (o != a) {
            ancora.lazySet(v, a + ((o - a) >> 4));
        }
        tempoAntes[v] = false;
        caladoDados[v] = 0;
        return fecharJanela(v, agora);
    }

    static boolean fecharJanela(int v, long agora) {
        if (!visto(idDaVaga[v], agora)) {
            soltar(v);
            return false;
        }
        int g = calcularNivel();
        if (g < VOLUME) {
            sHi[v] = 0L;
            sMid[v] = 0L;
            sU[v] = 0L;
            sE[v] = 0L;
            n6[v] = 0;
            return false;
        }
        if (nivelDaVaga[v] != g) {
            reiniciar(v, g);
            return true;
        }
        if (g == FORMAS) {
            fechar(v);
        } else {
            fecharVolume(v);
        }
        contar(0);
        return true;
    }

    static int somar(int v, byte[] buf, int de, int ate) {
        long hi = sHi[v];
        long mid = sMid[v];
        long su = sU[v];
        int[] u = u6[v];
        int k = n6[v];
        int i = de;
        for (; i + 7 < ate; i += 8) {
            int a = (buf[i] & 0xff) | (buf[i + 1] << 8);
            int b = (buf[i + 2] & 0xff) | (buf[i + 3] << 8);
            int c = (buf[i + 4] & 0xff) | (buf[i + 5] << 8);
            int d = (buf[i + 6] & 0xff) | (buf[i + 7] << 8);
            int lo0 = a + b;
            int lo1 = c + d;
            int h0 = a - b;
            int h1 = c - d;
            int x = lo0 + lo1;
            int m = lo0 - lo1;
            hi += (long) h0 * h0 + (long) h1 * h1;
            mid += (long) m * m;
            su += (long) x * x;
            if (k < N6) {
                u[k++] = x;
            }
        }
        sHi[v] = hi;
        sMid[v] = mid;
        sU[v] = su;
        n6[v] = k;
        return i;
    }

    static int somarVolume(int v, byte[] buf, int de, int ate) {
        long e = sE[v];
        long su = sU[v];
        int k = n6[v];
        int i = de;
        for (; i + 7 < ate; i += 8) {
            int a = (buf[i] & 0xff) | (buf[i + 1] << 8);
            int b = (buf[i + 2] & 0xff) | (buf[i + 3] << 8);
            int c = (buf[i + 4] & 0xff) | (buf[i + 5] << 8);
            int d = (buf[i + 6] & 0xff) | (buf[i + 7] << 8);
            int x = a + b + c + d;
            e += (long) a * a + (long) b * b + (long) c * c + (long) d * d;
            su += (long) x * x;
            k++;
        }
        sE[v] = e;
        sU[v] = su;
        n6[v] = k;
        return i;
    }

    static void fft64() {
        for (int i = 0; i < NM; i += 4) {
            double ar = re[i] + re[i + 1];
            double ai = im[i] + im[i + 1];
            double br = re[i] - re[i + 1];
            double bi = im[i] - im[i + 1];
            double cr = re[i + 2] + re[i + 3];
            double ci = im[i + 2] + im[i + 3];
            double dr = re[i + 2] - re[i + 3];
            double di = im[i + 2] - im[i + 3];
            re[i] = ar + cr;
            im[i] = ai + ci;
            re[i + 2] = ar - cr;
            im[i + 2] = ai - ci;
            re[i + 1] = br + di;
            im[i + 1] = bi - dr;
            re[i + 3] = br - di;
            im[i + 3] = bi + dr;
        }
        for (int tam = 8, passo = NM / 8; tam <= NM; tam <<= 1, passo >>= 1) {
            int meio = tam >> 1;
            for (int i = 0; i < NM; i += tam) {
                for (int q = 0, w = 0; q < meio; q++, w += passo) {
                    double c = COS[w];
                    double s = SEN[w];
                    int a = i + q;
                    int b = a + meio;
                    double xr = re[b] * c + im[b] * s;
                    double xi = im[b] * c - re[b] * s;
                    re[b] = re[a] - xr;
                    im[b] = im[a] - xi;
                    re[a] += xr;
                    im[a] += xi;
                }
            }
        }
    }

    static double passo(double a, double b, double x) {
        double t = (x - a) / (b - a);
        t = t < 0.0 ? 0.0 : t > 1.0 ? 1.0 : t;
        return t * t * (3.0 - 2.0 * t);
    }

    static int ouvir(int v, double db, double chi, int k) {
        if (!comecou[v]) {
            comecou[v] = true;
            piso[v] = db;
            teto[v] = Math.max(db + 20.0, -40.0);
            fala[v] = -30.0;
            pico[v] = db;
            curto[v] = db;
            brilho[v] = Math.log(0.06);
            brilhoCurto[v] = brilho[v];
        }
        piso[v] = db < piso[v] ? piso[v] + (db - piso[v]) * 0.5 : piso[v] + 0.01;
        double liga = Math.max(piso[v] + ACIMA_LIGA, LIM_ABS_LIGA);
        double desliga = Math.max(piso[v] + ACIMA_DESLIGA, LIM_ABS_DESLIGA);
        ativo[v] = ativo[v] ? db > desliga : db > liga;
        boolean at = ativo[v];
        teto[v] = db > teto[v] ? teto[v] + (db - teto[v]) * 0.3 : teto[v] - 0.02;
        teto[v] = Math.max(teto[v], liga + 15.0);
        boolean chiado = at && chi > CHIADO;
        double lb = Math.log(Math.max(chi, 1e-4));
        if (at) {
            vozVista[v]++;
            if (!chiado) {
                brilhoCurto[v] += (lb - brilhoCurto[v]) * 0.1;
            }
            pico[v] = Math.max(db, pico[v] - 0.3);
            if (vozVista[v] <= 100) {
                fala[v] += (pico[v] - fala[v]) / vozVista[v];
            } else if (intensidade[v] == NORMAL) {
                fala[v] += pico[v] > fala[v] ? 0.03 : -0.03;
                if (!chiado) {
                    brilho[v] += (lb - brilho[v]) * (vozVista[v] < 50 ? 0.05 : 0.01);
                }
            }
        }
        calado[v] = at ? 0 : calado[v] + 1;
        if (calado[v] == 75) {
            intensidade[v] = NORMAL;
            histAlto[v] = 0;
            histBaixo[v] = 0;
        }
        if (at) {
            double folga = intensidade[v] == GRITO ? 3.0 : 0.0;
            boolean alto = pico[v] > fala[v] + 7.0 - folga || (pico[v] > fala[v] + 4.0 - folga && brilhoCurto[v] - brilho[v] > LOG16);
            histAlto[v] = ((histAlto[v] << 1) | (alto ? 1 : 0)) & 0xFFFFF;
            histBaixo[v] = ((histBaixo[v] << 1) | (pico[v] < fala[v] - 4.0 ? 1 : 0)) & 0xFFFFF;
            int na = Integer.bitCount(histAlto[v]);
            int nb = Integer.bitCount(histBaixo[v]);
            int in = intensidade[v];
            if (vozVista[v] < 50) {
                in = NORMAL;
            } else if (in != GRITO && na >= 12) {
                in = GRITO;
            } else if (in == GRITO && na < 5) {
                in = NORMAL;
            }
            if (in != GRITO) {
                if (in != SUSSURRO && nb >= 14) {
                    in = SUSSURRO;
                } else if (in == SUSSURRO && nb < 6) {
                    in = NORMAL;
                }
            }
            intensidade[v] = in;
        }
        double nivelSilaba = at ? Math.min(Math.max((db - liga) / (teto[v] - liga), 0.0), 1.0) : 0.0;
        int enf = 0;
        if (at && intensidade[v] != SUSSURRO && db > curto[v] + 6.0 && nivelSilaba > 0.45 && k - ultimoAcento[v] > 20) {
            ultimoAcento[v] = k;
            int c = acentos[v]++;
            if ((c % 5 == 0 || c % 5 == 2) && k - ultimaEnfase[v] > 60) {
                enf = 1;
                ultimaEnfase[v] = k;
            }
        }
        curto[v] += (db - curto[v]) * 0.07;
        return enf;
    }

    static void fechar(int v) {
        double ehi = sHi[v] / 2.0;
        double emid = sMid[v] / 4.0;
        double eu = sU[v] / 4.0;
        double e = ehi + emid + eu;
        int nu = n6[v];
        sHi[v] = 0L;
        sMid[v] = 0L;
        sU[v] = 0L;
        n6[v] = 0;
        double db = 10.0 * Math.log10(e / 480.0 + 1.0) - 90.309;
        int k = janela[v]++;
        double chi = (ehi + emid) / Math.max(e, 1.0);
        int enf = ouvir(v, db, chi, k);
        boolean at = ativo[v];
        boolean chiado = at && chi > CHIADO;
        double f1 = 300.0;
        double c2 = 1500.0;
        double fd = 0.0;
        double an = 0.0;
        double e13 = 0.0;
        if (at) {
            contar(1);
            int[] u = u6[v];
            for (int i = nu; i < NF; i++) {
                u[i] = 0;
            }
            for (int i = 0; i < NM; i++) {
                int r = REV[i];
                re[r] = u[2 * i] * HANN[2 * i];
                im[r] = u[2 * i + 1] * HANN[2 * i + 1];
            }
            fft64();
            double[] pw = POT;
            for (int i = 3; i <= 62; i++) {
                double zr = re[i];
                double zi = im[i];
                double wr = re[NM - i];
                double wi = im[NM - i];
                double or = zi + wi;
                double oi = wr - zr;
                double xr = zr + wr + CK[i] * or + SK[i] * oi;
                double xi = zi - wi + CK[i] * oi - SK[i] * or;
                pw[i] = 0.25 * (xr * xr + xi * xi);
            }
            double tot = 1e-9;
            double b1 = 0.0;
            double b1f = 0.0;
            double cn = 0.0;
            double cd = 0.0;
            double em = 0.0;
            double ef = 0.0;
            double ea = 0.0;
            double s13 = 0.0;
            for (int i = 3; i <= 61; i++) {
                tot += pw[i];
            }
            for (int i = 4; i <= 21; i++) {
                b1 += pw[i];
                b1f += pw[i] * FR[i];
            }
            for (int i = 19; i <= 60; i++) {
                cn += pw[i] * FR2[i];
                cd += pw[i] * FR[i];
            }
            for (int i = 14; i <= 32; i++) {
                em += pw[i];
            }
            for (int i = 35; i <= 60; i++) {
                ef += pw[i];
            }
            for (int i = 25; i <= 35; i++) {
                ea += pw[i];
            }
            for (int i = 21; i <= 62; i++) {
                s13 += pw[i];
            }
            f1 = b1f / Math.max(b1, 1e-9);
            c2 = cn / Math.max(cd, 1e-9);
            fd = 10.0 * Math.log10((ef + 1e-9) / (em + 1e-9));
            an = 10.0 * Math.log10((ea + 1e-9) / (b1 + 1e-9));
            e13 = s13 / tot * eu;
        }
        int bruta;
        if (!at || db < fala[v] - PISO_VOZ) {
            bruta = SIL;
        } else if ((chiado || chi > CHIADO_VOZ) && db < fala[v] - CHIADO_PISO) {
            bruta = SIL;
        } else if (chiado || chi > CHIADO_VOZ) {
            double x13 = e13 + 1.0;
            bruta = x13 > ehi + 1.0 && x13 > 0.5 * (emid + 1.0) ? CH_X : chiado && db < fala[v] - F_FRACO ? CH_F : CH_S;
        } else {
            bruta = VOGAL;
        }
        double lv = at ? Math.min(Math.max((db - fala[v] + 14.0) / 14.0, 0.0), 2.0) : 0.0;
        if (bruta == VOGAL && lv > 0.7 && fd < -8.0) {
            f1Alto[v] += f1 > f1Alto[v] ? 1.2 : -0.25;
            f1Alto[v] = Math.min(Math.max(f1Alto[v], 520.0), 900.0);
        }
        int j = k & (H - 1);
        hDb[v][j] = db;
        hF1[v][j] = f1;
        hC2[v][j] = c2;
        hFd[v][j] = fd;
        hAn[v][j] = an;
        hLv[v][j] = lv;
        hBruta[v][j] = (byte) bruta;
        hInt[v][j] = (byte) intensidade[v];
        hEnf[v][j] = (byte) enf;
        hCal[v][j] = (byte) Math.min(calado[v], 24);
        if (k >= ATRASO) {
            decidir(v, k - ATRASO, k);
        }
    }

    static void fecharVolume(int v) {
        double e = sE[v];
        double eu = sU[v] / 4.0;
        sE[v] = 0L;
        sU[v] = 0L;
        n6[v] = 0;
        double db = 10.0 * Math.log10(e / 480.0 + 1.0) - 90.309;
        int k = janela[v]++;
        double chi = Math.max(e - eu, 0.0) / Math.max(e, 1.0);
        int enf = ouvir(v, db, chi, k);
        boolean at = ativo[v];
        double lv = at ? Math.min(Math.max((db - fala[v] + 14.0) / 14.0, 0.0), 2.0) : 0.0;
        int forma = at && db >= fala[v] - PISO_VOZ ? SO_VOLUME : SIL;
        contar(14);
        long s = forma
                | q8(lv / 2.0 * 63.0, 63) << 29
                | (long) intensidade[v] << 39
                | (long) enf << 41
                | (long) Math.min(calado[v], 24) << 42
                | 1L << 47
                | (long) (k & 0xFFFF) << 48;
        anel[v][k & (H - 1)] = s;
        publicada.lazySet(v, k + 1);
    }

    static void decidir(int v, int j, int k) {
        final int mascara = H - 1;
        double[] db = hDb[v];
        double[] hc2 = hC2[v];
        double[] hf1 = hF1[v];
        byte[] br = hBruta[v];
        double kap = f1Alto[v] / 600.0;
        int bruta = br[j & mascara];
        double dbj = db[j & mascara];
        double pa = -200.0;
        double pd = -200.0;
        for (int q = Math.max(j - 8, 0); q < j; q++) {
            if (br[q & mascara] == VOGAL && db[q & mascara] > pa) {
                pa = db[q & mascara];
            }
        }
        for (int q = j + 1; q <= k; q++) {
            if (br[q & mascara] == VOGAL && db[q & mascara] > pd) {
                pd = db[q & mascara];
            }
        }
        int forma = bruta;
        double fech = 0.0;
        int bAnt = j > 0 ? br[(j - 1) & mascara] : SIL;
        int bDep = br[(j + 1) & mascara];
        boolean vizChiado = bAnt >= CH_S || bDep >= CH_S;
        if (bruta >= CH_S && !vizChiado) {
            forma = pd > -100.0 || pa > -100.0 ? CONS : SIL;
        } else if ((bruta == SIL || bruta == VOGAL) && pd > -100.0 && !(bruta == VOGAL && vizChiado)) {
            double ref = pa > -100.0 ? Math.min(pa, pd) : pd;
            double prof = ref - dbj;
            boolean murmurio = bruta == VOGAL && hf1[j & mascara] < 295.0 * kap && hFd[v][j & mascara] < -17.0
                    && hAn[v][j & mascara] < -33.0 && pd > dbj + 3.0;
            if (bruta == SIL || prof > VALE_DB || murmurio) {
                fech = bruta == SIL || murmurio ? 1.0 : Math.min(Math.max((prof - 4.0) / 6.0, 0.0), 1.0);
                int r = -1;
                for (int q = j + 1; q <= k && r < 0; q++) {
                    if (br[q & mascara] == VOGAL && db[q & mascara] > ref - VALE_DB) {
                        r = q;
                    }
                }
                if (bruta == SIL && pa <= -100.0) {
                    forma = SIL;
                } else if (r >= 0) {
                    double fSolta = (2.0 * hc2[r & mascara] + hc2[Math.min(r + 1, k) & mascara]) / 3.0;
                    double fNucleo = hc2[Math.min(r + 3, k) & mascara];
                    boolean labial = fech > 0.99
                            ? fSolta < 1340.0 * kap || (fNucleo > 1750.0 * kap && fSolta < fNucleo - 80.0 && pd > fala[v] - 12.0)
                            : fSolta < 1200.0 * kap;
                    forma = labial && r - j <= 4 ? MBP : CONS;
                } else if (bruta == SIL) {
                    forma = SIL;
                }
            }
        }
        int n = j;
        for (int q = Math.max(j - 3, 0); q <= Math.min(j + 3, k); q++) {
            if (br[q & mascara] == VOGAL && db[q & mascara] > db[n & mascara] + 3.0) {
                n = q;
            }
        }
        double fd = hFd[v][n & mascara];
        double an = hAn[v][n & mascara];
        double p = passo(-12.0, -5.0, fd);
        double rr = (1.0 - p) * (1.0 - passo(-31.0, -27.0, an)) * (1.0 - passo(-17.0, -12.0, fd));
        long s = forma
                | q8((hf1[j & mascara] / kap - 150.0) / 3.0, 255) << 3
                | q8((hf1[n & mascara] / kap - 150.0) / 3.0, 255) << 11
                | q8(p * 31.0, 31) << 19
                | q8(rr * 31.0, 31) << 24
                | q8(hLv[v][j & mascara] / 2.0 * 63.0, 63) << 29
                | q8(fech * 15.0, 15) << 35
                | (long) hInt[v][j & mascara] << 39
                | (long) hEnf[v][j & mascara] << 41
                | (long) hCal[v][j & mascara] << 42
                | 1L << 47
                | (long) (j & 0xFFFF) << 48;
        anel[v][j & mascara] = s;
        publicada.lazySet(v, j + 1);
    }

    static long q8(double x, int max) {
        long q = Math.round(x);
        return q < 0 ? 0 : q > max ? max : q;
    }

    static long ler(int v, double t, int pub) {
        int qq = (int) Math.floor(t / 0.02);
        if (qq > pub - 1 + ALEM_DO_PUBLICADO) {
            return 0L;
        }
        int q = Math.min(qq, pub - 1);
        if (q < 0) {
            return 0L;
        }
        long s = anel[v][q & (H - 1)];
        return (s >>> 47 & 1) != 0 && (int) (s >>> 48) == (q & 0xFFFF) ? s : 0L;
    }

    static void alvo(Cara f, long s, int forma, double ganho, double[] sai, int n11) {
        if (forma == VOGAL) {
            double f1 = 150.0 + 3.0 * (s >>> 3 & 255);
            double f1n = 150.0 + 3.0 * (s >>> 11 & 255);
            double p = (s >>> 19 & 31) / 31.0;
            double r = (s >>> 24 & 31) / 31.0;
            double lv = (s >>> 29 & 63) / 63.0 * 2.0;
            double fech = (s >>> 35 & 15) / 15.0;
            double te = Math.min(Math.max((f1n - 270.0) / 160.0, 0.0), 1.0);
            double tr = Math.min(Math.max((f1n - 330.0) / 190.0, 0.0), 1.0);
            double tn = Math.min(Math.max((f1n - 420.0) / 180.0, 0.0), 1.0);
            double n = 1.0 - p - r;
            double lv1 = Math.min(lv, 1.0);
            double esc = (0.7 + 0.3 * lv1) * (1.0 - 0.4 * fech);
            for (int i = 0; i < n11; i++) {
                double x = p * (F_I[i] + (F_E[i] - F_I[i]) * te) + r * (F_U[i] + (F_O[i] - F_U[i]) * tr) + n * (F_MEIA[i] + (F_A[i] - F_MEIA[i]) * tn);
                sai[i] = i == 0 ? x : x * esc;
            }
            double gr = f.gritoBoca * passo(1.29, 1.64, lv);
            sai[0] *= Math.min(Math.max((f1 - 200.0) / Math.max(f1n - 200.0, 1.0), 0.5), 1.0) * (0.15 + 0.85 * lv1) * ganho * (1.0 + 0.7 * gr)
                    * (1.0 - 0.75 * fech);
            if (gr > 0.01) {
                double w = gr * 0.6 * n;
                for (int i = 0; i < n11; i++) {
                    sai[i] += (F_GRITO[i] - sai[i]) * w;
                }
            }
            return;
        }
        if (forma == SO_VOLUME) {
            double lv1 = Math.min((s >>> 29 & 63) / 63.0 * 2.0, 1.0);
            for (int i = 0; i < n11; i++) {
                sai[i] = F_MEIA[i] * lv1;
            }
            sai[0] = VOLUME_MANDIBULA * lv1 * ganho;
            return;
        }
        double[] o = forma == MBP ? F_MBP : forma == CH_S ? F_SZ : forma == CH_F ? F_FV : forma == CH_X ? F_CHX
                : forma == CONS ? F_CONS : (s == 0L ? 24 : (int) (s >>> 42 & 31)) <= 12 ? F_PAUSA : F_REPOUSO;
        if (n11 == 1) {
            sai[0] = o[0];
        } else if (forma == CONS) {
            for (int i = 1; i < 11; i++) {
                sai[i] = o[i] * 0.6 + f.ultVogal[i] * 0.4;
            }
            sai[0] = o[0];
        } else {
            System.arraycopy(o, 0, sai, 0, 11);
        }
    }

    static double k150(Cara f) {
        if ((f.prontos & 1) == 0) {
            f.k150 = 1.0 - Math.exp(-f.dtCache / 0.15);
            f.prontos |= 1;
        }
        return f.k150;
    }

    static double k400(Cara f) {
        if ((f.prontos & 2) == 0) {
            f.k400 = 1.0 - Math.exp(-f.dtCache / 0.4);
            f.prontos |= 2;
        }
        return f.k400;
    }

    static double k300(Cara f) {
        if ((f.prontos & 4) == 0) {
            f.k300 = 1.0 - Math.exp(-f.dtCache / 0.30);
            f.prontos |= 4;
        }
        return f.k300;
    }

    static double k60(Cara f) {
        if ((f.prontos & 8) == 0) {
            f.k60 = 1.0 - Math.exp(-f.dtCache / 0.060);
            f.prontos |= 8;
        }
        return f.k60;
    }

    static double k25(Cara f) {
        if ((f.prontos & 16) == 0) {
            f.k25 = 1.0 - Math.exp(-f.dtCache / 0.025);
            f.prontos |= 16;
        }
        return f.k25;
    }

    static double k40(Cara f) {
        if ((f.prontos & 32) == 0) {
            f.k40 = 1.0 - Math.exp(-f.dtCache / 0.040);
            f.prontos |= 32;
        }
        return f.k40;
    }

    static double k80(Cara f) {
        if ((f.prontos & 64) == 0) {
            f.k80 = 1.0 - Math.exp(-f.dtCache / 0.08);
            f.prontos |= 64;
        }
        return f.k80;
    }

    static double k350(Cara f) {
        if ((f.prontos & 128) == 0) {
            f.k350 = 1.0 - Math.exp(-f.dtCache / 0.35);
            f.prontos |= 128;
        }
        return f.k350;
    }

    static void rosto(Cara f, int v, double t) {
        double dt = f.ultimoT < 0 ? 1.0 / 30.0 : Math.max(t - f.ultimoT, 0.0);
        f.ultimoT = t;
        if (Math.abs(dt - f.dtCache) > 1e-4) {
            f.dtCache = dt;
            f.prontos = 0;
        }
        int pub = publicada.get(v);
        long sM = ler(v, t + ANTECIPA_MANDIBULA, pub);
        long sL = ler(v, t + ANTECIPA_LABIO, pub);
        int fM = (int) (sM & 7);
        int fL = (int) (sL & 7);
        int it = sL == 0L ? f.intensidade : (int) (sL >>> 39 & 3);
        f.intensidade = it;
        int desde = sL == 0L ? 24 : (int) (sL >>> 42 & 31);
        double gritoAlvo = it == GRITO ? 1.0 : 0.0;
        if (f.grito != gritoAlvo) {
            f.grito += (gritoAlvo - f.grito) * k150(f);
        }
        double sussurroAlvo = it == SUSSURRO ? 1.0 : 0.0;
        if (f.sussurro != sussurroAlvo) {
            f.sussurro += (sussurroAlvo - f.sussurro) * k400(f);
        }
        if (f.gritoBoca != gritoAlvo) {
            f.gritoBoca += (gritoAlvo - f.gritoBoca) * k300(f);
        }
        double ganho = 1.0 - 0.4 * f.sussurro;
        boolean falando = desde <= 12;
        if (fL == MBP) {
            f.fechaAte = t + 0.06;
            f.emFecho = true;
        } else if (fL == CONS && f.emFecho) {
            fL = MBP;
        } else if (t < f.fechaAte && (fL == VOGAL || fL == CONS || fL == SIL)) {
            fL = MBP;
        } else {
            f.emFecho = false;
        }
        alvo(f, sL, fL, ganho, f.aL, 11);
        alvo(f, sM, fM, ganho, f.aM, 1);
        if (fL == VOGAL) {
            System.arraycopy(f.aL, 0, f.ultVogal, 0, 11);
        }
        double am = fL == MBP ? 0.0 : f.aM[0];
        f.mand += (am - f.mand) * (fL == MBP ? k25(f) : am > f.mand ? k40(f) : k60(f));
        double kl = fL == MBP ? k25(f) : k40(f);
        for (int i = 1; i < 11; i++) {
            f.labio[i] += (f.aL[i] - f.labio[i]) * kl;
        }
        double pesoAlvo = falando ? 1.0 : 0.0;
        if (f.peso != pesoAlvo) {
            f.peso += (pesoAlvo - f.peso) * (falando ? k80(f) : k350(f));
        }
        f.forma = fL;
        int jL = sL == 0L ? -1 : Math.min((int) Math.floor((t + ANTECIPA_LABIO) / 0.02), pub - 1);
        for (int q = Math.max(f.lida + 1, jL - 3); q <= jL; q++) {
            long s = anel[v][q & (H - 1)];
            if (q >= 0 && (s >>> 47 & 1) != 0 && (int) (s >>> 48) == (q & 0xFFFF) && (s >>> 41 & 1) != 0) {
                f.enfaseEm = t;
            }
        }
        f.lida = jL;
        double e = t - f.enfaseEm;
        double env = e < 0 ? 0.0 : e < 0.08 ? e / 0.08 : e < 0.23 ? 1.0 : e < 0.53 ? 1.0 - (e - 0.23) / 0.3 : 0.0;
        env *= 1.0 - f.grito;
        f.sobe = 2.5 * env + SOB_GRITO[0] * f.grito * 0.7;
        f.junta = SOB_GRITO[1] * f.grito * 0.7;
        f.gira = SOB_GRITO[2] * f.grito * 0.7;
        double incE = 1.5 * (e < 0.05 ? 0.0 : e < 0.2 ? (e - 0.05) / 0.15 : e < 0.45 ? 1.0 - (e - 0.2) / 0.25 : 0.0);
        f.inclina = incE + 2.0 * f.sussurro;
        f.semPiscar = f.grito > 0.5;
        f.boca[0] = f.mand;
        for (int i = 1; i < 11; i++) {
            f.boca[i] = f.labio[i];
        }
    }

    static Cara cara(int v, int id) {
        Cara f = CARAS[v];
        int g = geracao.get(v);
        if (f.geracao != g || f.id != id) {
            zerarCara(f);
            f.geracao = g;
            f.id = id;
        }
        return f;
    }

    static void trilha(int v, double t, double[] saida) {
        Cara f = cara(v, idDaVaga[v]);
        rosto(f, v, t);
        saida[0] = f.peso;
        saida[1] = f.forma;
        saida[2] = f.intensidade;
        saida[3] = f.sobe;
        saida[4] = f.junta;
        saida[5] = f.gira;
        saida[6] = f.inclina;
        saida[7] = f.semPiscar ? 1.0 : 0.0;
        System.arraycopy(f.boca, 0, saida, 8, 11);
    }

    static boolean misturar(Cara f, boolean neutra, double[] boca, double[] vis, double[] cab) {
        double neutraAlvo = neutra ? 1.0 : 0.0;
        if (f.neutra != neutraAlvo) {
            f.neutra += (neutraAlvo - f.neutra) * k300(f);
        }
        double w = f.peso;
        double antes = boca[0];
        for (int i = 0; i < 11; i++) {
            boca[i] = boca[i] + (f.boca[i] - boca[i]) * w;
        }
        double fora = 1.0 - f.neutra;
        if (fora > 0.0 && antes > boca[0]) {
            boca[0] += (antes - boca[0]) * fora;
        }
        double n = f.neutra;
        for (int s = 0; s < 2; s++) {
            vis[3 * s] += f.sobe * n;
            vis[3 * s + 1] += f.junta * n;
            vis[3 * s + 2] += f.gira * n;
        }
        cab[0] += f.inclina * n;
        return f.semPiscar && f.neutra > 0.5;
    }

    static boolean generica(int id, boolean local, boolean falando, long agora, double[] boca) {
        long ultimo = genUltimo[id];
        genUltimo[id] = agora;
        double dt = ultimo == 0L ? 0.0 : Math.min(Math.max((agora - ultimo) * 1e-9, 0.0), 0.1);
        if (falando) {
            if (genFim[id] == 0L || agora - genFim[id] > GEN_PAUSA_NS) {
                genInicio[id] = agora;
            }
            genFim[id] = agora;
        }
        long ref = agora - (local ? 0L : Math.round(atrasoS * 1e9));
        boolean ativa = genFim[id] != 0L && ref >= genInicio[id] && ref <= genFim[id];
        double p = genPeso[id];
        p = ativa ? Math.min(1.0, p + dt / GEN_SOBE_S) : Math.max(0.0, p - dt / GEN_DESCE_S);
        genPeso[id] = p;
        if (p <= 0.0) {
            return false;
        }
        contar(12);
        if (ativa) {
            double tau = (ref - genInicio[id]) * 1e-9;
            double abre = 0.5 - 0.5 * PedRosto.cosseno(2.0 * Math.PI * GEN_SILABA_HZ * tau);
            double onda = 0.75 + 0.25 * PedRosto.seno(2.0 * Math.PI * GEN_ONDA_HZ * tau);
            for (int i = 0; i < 11; i++) {
                genAlvo[i] = i == 0 ? GEN_MANDIBULA * abre * onda : F_MEIA[i] * abre * onda;
            }
        } else {
            Arrays.fill(genAlvo, 0.0);
        }
        for (int i = 0; i < 11; i++) {
            boca[i] += (genAlvo[i] - boca[i]) * p;
        }
        return false;
    }

    static boolean aplicar(int id, boolean local, boolean falando, double px, boolean neutra, long agora, double[] boca, double[] vis,
                           double[] cab) {
        if (opcao == DESLIGADA || id < 0 || id >= MAX_ID) {
            return false;
        }
        if (px != pxRosto) {
            pxRosto = px;
        }
        ver(id, agora);
        int g = nivelGlobal;
        int v = vagaDoId[id];
        if (g >= VOLUME && v >= 0 && idDaVaga[v] == id && nivelDaVaga[v] >= VOLUME) {
            long a = ancora.get(v);
            if (a != SEM_ANCORA) {
                Cara f = cara(v, id);
                rosto(f, v, (agora - a) * 1e-9 - atrasoS);
                genPeso[id] = 0.0;
                contar(11);
                return misturar(f, neutra, boca, vis, cab);
            }
        }
        return generica(id, local, falando, agora, boca);
    }

    public static String contagem() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, "fala_opcao=%d;fala_nivel=%d;orcamento=%d;custo_ns=%.0f;espera_s=%.0f;quebrada=%s;atraso_s=%.3f;px=%.0f",
                opcao, nivelGlobal, nivelOrcamento, custoVisto, espera * 1e-9, quebrada, atrasoS, pxRosto));
        for (int i = 0; i < CONTADORES.length; i++) {
            sb.append(';').append(CONTADORES[i]).append('=').append(CONTAGEM.get(i));
        }
        int ocupadas = 0;
        for (int v = 0; v < VAGAS; v++) {
            ocupadas += idDaVaga[v] >= 0 ? 1 : 0;
        }
        sb.append(";vagas=").append(ocupadas);
        Throwable e = erro;
        if (e != null) {
            sb.append(";erro=").append(e.getClass().getSimpleName());
        }
        return sb.toString();
    }

    public static String vagas() {
        StringBuilder sb = new StringBuilder();
        for (int v = 0; v < VAGAS; v++) {
            int id = idDaVaga[v];
            if (id >= 0) {
                sb.append(sb.length() == 0 ? "" : " | ").append(descrever(id));
            }
        }
        return sb.length() == 0 ? "sem vagas" : sb.toString();
    }

    public static String descrever(int id) {
        if (id < 0 || id >= MAX_ID) {
            return null;
        }
        int v = vagaDoId[id];
        if (v < 0 || idDaVaga[v] != id) {
            return String.format(Locale.ROOT, "fala_id=%d;vaga=nenhuma;generica_peso=%.2f", id, genPeso[id]);
        }
        Cara f = CARAS[v];
        long a = ancora.get(v);
        return String.format(Locale.ROOT, "fala_id=%d;vaga=%d;nivel=%d;janelas=%d;publicada=%d;ancora=%s;peso=%.2f;forma=%d;intensidade=%d;"
                        + "mandibula=%.2f;calado=%d", id, v, nivelDaVaga[v], janela[v], publicada.get(v), a == SEM_ANCORA ? "sem" : "sim", f.peso,
                f.forma, f.intensidade, f.boca[0], caladoDados[v]);
    }
}
