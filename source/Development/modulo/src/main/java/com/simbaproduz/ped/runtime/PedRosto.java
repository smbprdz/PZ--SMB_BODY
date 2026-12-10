package com.simbaproduz.ped.runtime;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLongArray;
import org.lwjgl.util.vector.Matrix4f;
import zombie.characters.IsoPlayer;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.network.GameServer;

public final class PedRosto {
    public static final String[] OSSOS = {"SMB_Mandibula", "SMB_CantoE", "SMB_CantoD", "SMB_LabioCima", "SMB_LabioBaixo",
            "SMB_SobrancelhaD", "SMB_SobrancelhaE"};
    public static final String OSSO_CABECA = "Bip01_Head";
    public static final int NEUTRO = 0;
    static final int TOTAL = PedRostoDados.NOMES.length;
    static final double QPS = 30.0;
    static final int[][] PISCADAS = {{2, 1, 3}, {2, 0, 3}, {3, 2, 4}, {4, 4, 6}, {24, 36, 5}};
    static final int NORMAL = 0;
    static final int LENTA = 3;
    static final int ABERTO = 0;
    static final int MEIO = 1;
    static final int FECHADO = 2;
    static final double ENTRADA_S = 0.15;
    static final double DISSOLVE_S = 0.8;
    static final double SAIDA_S = 1.2;
    static final double ATRASO_SOBRANCELHA = 0.35;
    static final double PISCAR_MIN_S = 2.0;
    static final double PISCAR_MAX_S = 6.0;
    static final double PISCAR_DUPLA = 0.1;
    static final double DUPLA_S = 0.3;
    static final double NEUTRO_FASE_S = 8.0;
    static final double PX_ISO = 66.0;
    static final double PX_PERTO = 200.0;
    static final double MM = 1.0 / 1820.0;
    static final double CONTA_S = 0.03;
    static final double LIMITE_TRIG = 1.0e5;
    static final double DOIS_SOBRE_PI = 0.63661977236758134308;
    static final double MEIO_PI_A = 1.57079632673412561417;
    static final double MEIO_PI_B = 6.07710050650619224932e-11;
    static final double S1 = -1.66666666666666324348e-01;
    static final double S2 = 8.33333333332248946124e-03;
    static final double S3 = -1.98412698298579493134e-04;
    static final double S4 = 2.75573137070700676789e-06;
    static final double S5 = -2.50507602534068634195e-08;
    static final double S6 = 1.58969099521155010221e-10;
    static final double C1 = 4.16666666666666019037e-02;
    static final double C2 = -1.38888888888741095749e-03;
    static final double C3 = 2.48015872894767294178e-05;
    static final double C4 = -2.75573143513906633035e-07;
    static final double C5 = 2.08757232129817482790e-09;
    static final double C6 = -1.13596475577881948265e-11;
    static final double GRAU = Math.PI / 180.0;
    static final int RESPIRACAO = 0;
    static final int TREMOR = 1;
    static final double[][] PECAS = PedRostoDados.PECAS;
    static final Atuacao[] ATUACOES = new Atuacao[TOTAL];
    static final double[] ATM = new double[3];
    static final double[] EX = new double[3];
    static final double[] EY = new double[3];
    static final double[] EZ = new double[3];
    static final double FRENTE;
    static final double BAIXO;
    static final double CURVA;
    static final double[][] CENTRO = new double[2][3];
    public static final int BOB = 0;
    public static final int KATE = 1;
    static final double[][] PECAS_KATE = PedRostoDados.PECAS_KATE;
    static final double[][] CENTRO_KATE = new double[2][3];
    static final double[] SX = new double[2];
    static final double[] PIVO = new double[3];
    private static final Map<SkinningData, Esqueleto> ESQUELETOS = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final Object TRAVA = new Object();
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(6);
    private static volatile Rosto[] rostos = new Rosto[0];
    private static volatile boolean ligado = true;
    private static volatile double cabecaPx = 400.0;
    private static volatile boolean falhaAvisada;
    private static final long ORIGEM = System.nanoTime();

    static {
        for (int i = 0; i < TOTAL; i++) {
            ATUACOES[i] = Atuacao.ler(PedRostoDados.NOMES[i], PedRostoDados.ATUACOES[i]);
        }
        double[] c = PedRostoDados.CABECA;
        System.arraycopy(c, 0, ATM, 0, 3);
        System.arraycopy(c, 3, EX, 0, 3);
        System.arraycopy(c, 6, EY, 0, 3);
        System.arraycopy(c, 9, EZ, 0, 3);
        FRENTE = c[12];
        BAIXO = c[13];
        CURVA = c[14];
        System.arraycopy(c, 15, CENTRO[0], 0, 3);
        SX[0] = c[18];
        System.arraycopy(c, 19, CENTRO[1], 0, 3);
        SX[1] = c[22];
        double[] k = PedRostoDados.CENTRO_KATE;
        System.arraycopy(k, 0, CENTRO_KATE[0], 0, 3);
        System.arraycopy(k, 4, CENTRO_KATE[1], 0, 3);
        if (k[3] != SX[0] || k[7] != SX[1]) {
            throw new IllegalStateException("SMB PED rosto: lados da sobrancelha da Kate diferentes dos do Bob");
        }
        System.arraycopy(c, 23, PIVO, 0, 3);
    }

    private PedRosto() {
    }

    static final class Laco {
        int forma;
        double f;
        double close;
        double[] et;
        double[] ev;
        int[] ee;
        double[] pf;
        double[] pa;
        double[] pw;
        double somaPesos;
        double faseOnda;
        final double[] boca = new double[11];
        final double[] sob = new double[6];
        final double[] cab = new double[3];
        boolean temBoca;
        boolean temSob;
        boolean temCab;
    }

    static final class Atuacao {
        final String nome;
        double dur;
        double lacoDe;
        double lacoAte;
        double entrada;
        double mandibulaMin;
        final double[] trava = new double[6];
        boolean reacao;
        double[] bt;
        int[] be;
        double[] bs;
        double[] bp;
        double[] xt;
        int[] xp;
        final double[][] st = new double[2][];
        final double[][] sv = new double[2][];
        final int[][] se = new int[2][];
        final double[][] ct = new double[3][];
        final double[][] cv = new double[3][];
        final int[][] ce = new int[3][];
        double[] pt;
        int[] pk;
        Laco[] lacos;

        Atuacao(String nome) {
            this.nome = nome;
        }

        private static final class Leitor {
            private final String[] partes;
            private int i;

            Leitor(String texto) {
                partes = texto.trim().split(" ");
            }

            double d() {
                return Double.parseDouble(partes[i++]);
            }

            int n() {
                return (int) d();
            }

            boolean fim() {
                return i == partes.length;
            }
        }

        static Atuacao ler(String nome, String texto) {
            Leitor l = new Leitor(texto);
            Atuacao a = new Atuacao(nome);
            a.dur = l.d();
            a.lacoDe = l.d();
            a.lacoAte = l.d();
            a.entrada = l.d();
            a.mandibulaMin = l.d();
            for (int k = 0; k < 6; k++) {
                a.trava[k] = l.d();
            }
            a.reacao = l.d() > 0.5;
            int n = l.n();
            a.bt = new double[n];
            a.be = new int[n];
            a.bs = new double[n];
            a.bp = new double[11 * n];
            for (int k = 0; k < n; k++) {
                a.bt[k] = l.d();
                a.be[k] = l.n();
                a.bs[k] = l.d();
                for (int j = 0; j < 11; j++) {
                    a.bp[11 * k + j] = l.d();
                }
            }
            n = l.n();
            a.xt = new double[n];
            a.xp = new int[n];
            for (int k = 0; k < n; k++) {
                a.xt[k] = l.d();
                a.xp[k] = l.n();
            }
            for (int s = 0; s < 2; s++) {
                n = l.n();
                a.st[s] = new double[n];
                a.sv[s] = new double[3 * n];
                a.se[s] = new int[n];
                for (int k = 0; k < n; k++) {
                    a.st[s][k] = l.d();
                    a.sv[s][3 * k] = l.d();
                    a.sv[s][3 * k + 1] = l.d();
                    a.sv[s][3 * k + 2] = l.d();
                    a.se[s][k] = l.n();
                }
            }
            for (int c = 0; c < 3; c++) {
                n = l.n();
                a.ct[c] = new double[n];
                a.cv[c] = new double[n];
                a.ce[c] = new int[n];
                for (int k = 0; k < n; k++) {
                    a.ct[c][k] = l.d();
                    a.cv[c][k] = l.d();
                    a.ce[c][k] = l.n();
                }
            }
            n = l.n();
            a.pt = new double[n];
            a.pk = new int[n];
            for (int k = 0; k < n; k++) {
                a.pt[k] = l.d();
                a.pk[k] = l.n();
            }
            n = l.n();
            a.lacos = new Laco[n];
            for (int k = 0; k < n; k++) {
                Laco o = new Laco();
                o.forma = l.n();
                o.f = l.d();
                o.close = l.d();
                int m = l.n();
                o.et = new double[m];
                o.ev = new double[m];
                o.ee = new int[m];
                for (int j = 0; j < m; j++) {
                    o.et[j] = l.d();
                    o.ev[j] = l.d();
                    o.ee[j] = l.n();
                }
                m = l.n();
                o.pf = new double[m];
                o.pa = new double[m];
                o.pw = new double[m];
                for (int j = 0; j < m; j++) {
                    o.pf[j] = l.d();
                    o.pa[j] = l.d();
                    o.pw[j] = l.d();
                    o.somaPesos += o.pw[j];
                }
                o.faseOnda = l.d();
                for (int j = 0; j < 11; j++) {
                    o.boca[j] = l.d();
                    o.temBoca |= o.boca[j] != 0.0;
                }
                for (int j = 0; j < 6; j++) {
                    o.sob[j] = l.d();
                    o.temSob |= o.sob[j] != 0.0;
                }
                for (int j = 0; j < 3; j++) {
                    o.cab[j] = l.d();
                    o.temCab |= o.cab[j] != 0.0;
                }
                a.lacos[k] = o;
            }
            if (!l.fim()) {
                throw new IllegalStateException("SMB PED rosto: dado da atuacao " + nome + " com numeros sobrando");
            }
            return a;
        }
    }

    static final class Quadro {
        final double[] boca = new double[11];
        final double[] vis = new double[6];
        final double[] osso = new double[6];
        final double[] cab = new double[3];
        int piscar;
        int peca;
    }

    static final class Esqueleto {
        int cabeca;
        final int[] ossos = new int[7];
        boolean labioNaMandibula;
        int[] outros;
        int maior;
    }

    static final class Rosto {
        final WeakReference<Object> dono;
        long sorteio;
        int atual = NEUTRO;
        int corpo = BOB;
        double inicio;
        int anterior = -1;
        double inicioAnterior;
        double trocaEm = -1e9;
        double trocaDur = ENTRADA_S;
        double atraso = ATRASO_SOBRANCELHA;
        volatile int pedidoCodigo;
        volatile double pedidoDecorrido;
        volatile long pedidos;
        long atendidos;
        int peca = -1;
        int pecaAntes = -1;
        boolean segurando;
        double piscadaEm = -1e9;
        int piscadaTipo = NORMAL;
        double duplaEm = -1e9;
        double proximaPiscada = -1.0;
        int olho;
        int textura = -1;
        boolean comecou;
        long quadros;
        long piscadas;
        long trocas;
        long trocasDePeca;
        long trocasNaPiscada;
        long fechados;
        long contas;
        double contaEm = -1.0;
        final Quadro qa = new Quadro();
        final Quadro qb = new Quadro();
        final double[] boca = new double[11];
        final double[] vis = new double[6];
        final double[] osso = new double[6];
        final double[] cab = new double[3];
        final double[] locais = new double[96];
        final double[] velha = new double[12];
        final double[] nova = new double[12];
        final double[] tmp = new double[12];
        final double[] tmp2 = new double[12];
        final double[] giro = new double[36];
        SkinningData dados;
        Esqueleto esqueleto;
        Matrix4f[] alvo;
        Object instancia;
        Object texturaPosta;
        int texturaPostaIndice = -1;
        Object instanciaPosta;
        volatile Object pecaPedida;
        volatile int indicePedido = -1;
        volatile Object pecaAplicada;
        volatile int indiceAplicado = -1;
        volatile PedMaquiagem.Estado maquiagem;
        long maquiagemMs;

        Rosto(Object dono, long semente) {
            this.dono = new WeakReference<>(dono);
            this.sorteio = semente == 0 ? 0x5DEECE66DL : semente;
        }

        double sortear() {
            long x = sorteio;
            x ^= x << 13;
            x ^= x >>> 7;
            x ^= x << 17;
            sorteio = x;
            return (x >>> 11) * 0x1.0p-53;
        }
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    public static boolean ligado() {
        return ligado;
    }

    public static void cabecaPx(double px) {
        cabecaPx = px;
    }

    static double[][] pecas(int corpo) {
        return corpo == KATE ? PECAS_KATE : PECAS;
    }

    static double[][] centro(int corpo) {
        return corpo == KATE ? CENTRO_KATE : CENTRO;
    }

    static int corpoDe(boolean mulher) {
        return mulher ? KATE : BOB;
    }

    static double polSen(double r) {
        double z = r * r;
        return r + r * z * (S1 + z * (S2 + z * (S3 + z * (S4 + z * (S5 + z * S6)))));
    }

    static double polCos(double r) {
        double z = r * r;
        return 1.0 - 0.5 * z + z * z * (C1 + z * (C2 + z * (C3 + z * (C4 + z * (C5 + z * C6)))));
    }

    static double seno(double x) {
        if (!(Math.abs(x) < LIMITE_TRIG)) {
            return Math.sin(x);
        }
        double k = Math.rint(x * DOIS_SOBRE_PI);
        double r = (x - k * MEIO_PI_A) - k * MEIO_PI_B;
        int q = (int) k & 3;
        return q == 0 ? polSen(r) : q == 1 ? polCos(r) : q == 2 ? -polSen(r) : -polCos(r);
    }

    static double cosseno(double x) {
        if (!(Math.abs(x) < LIMITE_TRIG)) {
            return Math.cos(x);
        }
        double k = Math.rint(x * DOIS_SOBRE_PI);
        double r = (x - k * MEIO_PI_A) - k * MEIO_PI_B;
        int q = (int) k & 3;
        return q == 0 ? polCos(r) : q == 1 ? -polSen(r) : q == 2 ? -polCos(r) : polSen(r);
    }

    static double ease(int e, double x) {
        if (e == 4) {
            return x >= 1.0 ? 1.0 : 0.0;
        }
        double u = Math.min(Math.max(x, 0.0), 1.0);
        switch (e) {
            case 1:
                return u * u * (3 - 2 * u);
            case 2:
                double v = 1 - u;
                return 1 - v * v * v;
            case 3:
                return 0.5 - 0.5 * cosseno(Math.PI * u);
            default:
                return u;
        }
    }

    static double chave1(double[] ts, double[] vs, int[] es, double t) {
        int n = ts.length;
        if (t <= ts[0]) {
            return vs[0];
        }
        for (int i = 1; i < n; i++) {
            if (t <= ts[i]) {
                double u = ease(es[i], (t - ts[i - 1]) / Math.max(ts[i] - ts[i - 1], 1e-9));
                return vs[i - 1] + (vs[i] - vs[i - 1]) * u;
            }
        }
        return vs[n - 1];
    }

    static void chave3(double[] ts, double[] vs, int[] es, double t, double[] saida, int o) {
        int n = ts.length;
        if (t <= ts[0]) {
            saida[o] = vs[0];
            saida[o + 1] = vs[1];
            saida[o + 2] = vs[2];
            return;
        }
        for (int i = 1; i < n; i++) {
            if (t <= ts[i]) {
                double u = ease(es[i], (t - ts[i - 1]) / Math.max(ts[i] - ts[i - 1], 1e-9));
                for (int k = 0; k < 3; k++) {
                    double a = vs[3 * (i - 1) + k];
                    saida[o + k] = a + (vs[3 * i + k] - a) * u;
                }
                return;
            }
        }
        saida[o] = vs[3 * n - 3];
        saida[o + 1] = vs[3 * n - 2];
        saida[o + 2] = vs[3 * n - 1];
    }

    static void boca(Atuacao a, double t, double[] saida) {
        double[] bt = a.bt;
        int n = bt.length;
        double[] bp = a.bp;
        if (t <= bt[0]) {
            System.arraycopy(bp, 0, saida, 0, 11);
            return;
        }
        for (int i = 1; i < n; i++) {
            if (t <= bt[i]) {
                double u = ease(a.be[i], (t - bt[i - 1]) / Math.max(bt[i] - bt[i - 1], 1e-9));
                double sobra = a.bs[i];
                double g = sobra == 0.0 ? 1.0 : 1 + sobra * seno(Math.PI * Math.min(u, 1.0));
                int x = 11 * (i - 1);
                int y = 11 * i;
                for (int k = 0; k < 11; k++) {
                    saida[k] = bp[x + k] + (bp[y + k] - bp[x + k]) * u * g;
                }
                return;
            }
        }
        System.arraycopy(bp, 11 * (n - 1), saida, 0, 11);
    }

    static int degrau(double[] ts, int[] vs, double t) {
        int v = vs[0];
        for (int i = 0; i < ts.length; i++) {
            if (t >= ts[i]) {
                v = vs[i];
            }
        }
        return v;
    }

    static int olhoDaPiscada(int tipo, double i) {
        int[] p = PISCADAS[tipo];
        int c = p[0];
        int k = p[1];
        int o = p[2];
        if (i < 0 || i >= c + k + o) {
            return ABERTO;
        }
        if (i < c - 1) {
            return MEIO;
        }
        if (i < c + k) {
            return FECHADO;
        }
        return i < c + k + o - 1 ? MEIO : ABERTO;
    }

    static int piscar(double[] ts, int[] tipos, double t) {
        double q = t * QPS;
        for (int n = 0; n < ts.length; n++) {
            int[] p = PISCADAS[tipos[n]];
            double i = q - ts[n] * QPS;
            if (i >= 0 && i < p[0] + p[1] + p[2]) {
                return olhoDaPiscada(tipos[n], i);
            }
        }
        return ABERTO;
    }

    static double valor(Laco l, double t) {
        double env = l.et.length == 0 ? 1.0 : chave1(l.et, l.ev, l.ee, t);
        if (env == 0.0) {
            return 0.0;
        }
        if (l.forma == RESPIRACAO) {
            return env * (0.5 - 0.5 * cosseno(2 * Math.PI * l.f * t));
        }
        double s = 0.0;
        for (int j = 0; j < l.pf.length; j++) {
            s += l.pw[j] * seno(2 * Math.PI * l.pf[j] * t + l.pa[j]);
        }
        s = s / l.somaPesos * 1.6;
        double r = Math.max(-1.0, Math.min(1.0, s)) * (0.62 + 0.38 * seno(2 * Math.PI * 0.37 * t + l.faseOnda));
        return env * (l.forma == TREMOR ? r : 0.5 + 0.5 * r);
    }

    static double perto(Laco l, double px) {
        if (l.close == 1.0) {
            return 1.0;
        }
        double k = Math.min(Math.max((px - PX_ISO) / (PX_PERTO - PX_ISO), 0.0), 1.0);
        return 1.0 + (l.close - 1.0) * k;
    }

    static void quadro(Atuacao a, double tempo, double px, Quadro q) {
        double t = tempo;
        if (a.lacoDe >= 0 && t >= a.dur) {
            t = a.lacoDe + (t - a.lacoDe) % (a.lacoAte - a.lacoDe);
        }
        boca(a, t, q.boca);
        for (int c = 0; c < 3; c++) {
            q.cab[c] = a.ct[c].length == 0 ? 0.0 : chave1(a.ct[c], a.cv[c], a.ce[c], t);
        }
        chave3(a.st[0], a.sv[0], a.se[0], t, q.vis, 0);
        chave3(a.st[1], a.sv[1], a.se[1], t, q.vis, 3);
        for (Laco l : a.lacos) {
            double s = valor(l, t);
            if (s == 0.0) {
                continue;
            }
            s *= perto(l, px);
            if (l.temBoca) {
                for (int k = 0; k < 11; k++) {
                    q.boca[k] += l.boca[k] * s;
                }
            }
            if (l.temSob) {
                for (int k = 0; k < 6; k++) {
                    q.vis[k] += l.sob[k] * s;
                }
            }
            if (l.temCab) {
                for (int k = 0; k < 3; k++) {
                    q.cab[k] += l.cab[k] * s;
                }
            }
        }
        q.boca[0] = Math.max(q.boca[0], a.mandibulaMin);
        q.peca = degrau(a.xt, a.xp, t);
        q.piscar = PECAS[q.peca][3] > 0.5 ? ABERTO : piscar(a.pt, a.pk, t);
        osso(a, PECAS[q.peca], q.vis, q.osso);
    }

    static void osso(Atuacao a, double[] p, double[] vis, double[] saida) {
        double[] tv = a.trava;
        for (int s = 0; s < 2; s++) {
            for (int k = 0; k < 3; k++) {
                double v = vis[3 * s + k] - p[4 + 3 * s + k];
                saida[3 * s + k] = Math.min(Math.max(v, tv[2 * k]), tv[2 * k + 1]);
            }
        }
    }

    static void girar(double[] e, double graus, double[] m, int o) {
        double a = graus * GRAU;
        double c = cosseno(a);
        double s = seno(a);
        double u = 1 - c;
        double x = e[0];
        double y = e[1];
        double z = e[2];
        m[o] = c + x * x * u;
        m[o + 1] = x * y * u - z * s;
        m[o + 2] = x * z * u + y * s;
        m[o + 4] = y * x * u + z * s;
        m[o + 5] = c + y * y * u;
        m[o + 6] = y * z * u - x * s;
        m[o + 8] = z * x * u - y * s;
        m[o + 9] = z * y * u + x * s;
        m[o + 10] = c + z * z * u;
    }

    static void pivo(double[] m, int o, double[] p, double dx, double dy, double dz) {
        m[o + 3] = p[0] - (m[o] * p[0] + m[o + 1] * p[1] + m[o + 2] * p[2]) + dx;
        m[o + 7] = p[1] - (m[o + 4] * p[0] + m[o + 5] * p[1] + m[o + 6] * p[2]) + dy;
        m[o + 11] = p[2] - (m[o + 8] * p[0] + m[o + 9] * p[1] + m[o + 10] * p[2]) + dz;
    }

    static void translacao(double[] m, int o, double x, double y, double z) {
        m[o] = 1.0;
        m[o + 1] = 0.0;
        m[o + 2] = 0.0;
        m[o + 3] = x;
        m[o + 4] = 0.0;
        m[o + 5] = 1.0;
        m[o + 6] = 0.0;
        m[o + 7] = y;
        m[o + 8] = 0.0;
        m[o + 9] = 0.0;
        m[o + 10] = 1.0;
        m[o + 11] = z;
    }

    static void mul3x4(double[] a, int oa, double[] b, int ob, double[] c, int oc) {
        for (int i = 0; i < 3; i++) {
            double a0 = a[oa + 4 * i];
            double a1 = a[oa + 4 * i + 1];
            double a2 = a[oa + 4 * i + 2];
            double a3 = a[oa + 4 * i + 3];
            c[oc + 4 * i] = a0 * b[ob] + a1 * b[ob + 4] + a2 * b[ob + 8];
            c[oc + 4 * i + 1] = a0 * b[ob + 1] + a1 * b[ob + 5] + a2 * b[ob + 9];
            c[oc + 4 * i + 2] = a0 * b[ob + 2] + a1 * b[ob + 6] + a2 * b[ob + 10];
            c[oc + 4 * i + 3] = a0 * b[ob + 3] + a1 * b[ob + 7] + a2 * b[ob + 11] + a3;
        }
    }

    static void ossos(double[] boca, double[] osso, double[] cab, double[][] centro, double[] m, double[] tmp) {
        double g = boca[0];
        double fator = (1.0 - CURVA) + CURVA * g / 13.0;
        double fr = FRENTE * g * fator;
        double bx = BAIXO * g * fator;
        girar(EX, -g, m, 0);
        pivo(m, 0, ATM, 0.01 * (fr * EY[0] - bx * EZ[0]), 0.01 * (fr * EY[1] - bx * EZ[1]), 0.01 * (fr * EY[2] - bx * EZ[2]));
        translacao(m, 12, 0.01 * (boca[1] * EX[0] + boca[2] * EY[0] + boca[3] * EZ[0]),
                0.01 * (boca[1] * EX[1] + boca[2] * EY[1] + boca[3] * EZ[1]), 0.01 * (boca[1] * EX[2] + boca[2] * EY[2] + boca[3] * EZ[2]));
        translacao(m, 24, 0.01 * (-boca[4] * EX[0] + boca[5] * EY[0] + boca[6] * EZ[0]),
                0.01 * (-boca[4] * EX[1] + boca[5] * EY[1] + boca[6] * EZ[1]), 0.01 * (-boca[4] * EX[2] + boca[5] * EY[2] + boca[6] * EZ[2]));
        translacao(m, 36, 0.01 * (boca[7] * EY[0] + boca[8] * EZ[0]), 0.01 * (boca[7] * EY[1] + boca[8] * EZ[1]),
                0.01 * (boca[7] * EY[2] + boca[8] * EZ[2]));
        double lx = 0.01 * (boca[9] * EY[0] + boca[10] * EZ[0]);
        double ly = 0.01 * (boca[9] * EY[1] + boca[10] * EZ[1]);
        double lz = 0.01 * (boca[9] * EY[2] + boca[10] * EZ[2]);
        translacao(m, 48, m[0] * lx + m[4] * ly + m[8] * lz, m[1] * lx + m[5] * ly + m[9] * lz, m[2] * lx + m[6] * ly + m[10] * lz);
        for (int s = 0; s < 2; s++) {
            int o = 60 + 12 * s;
            double sx = SX[s];
            tmp[0] = -sx * EY[0];
            tmp[1] = -sx * EY[1];
            tmp[2] = -sx * EY[2];
            girar(tmp, osso[3 * s + 2], m, o);
            double sobe = osso[3 * s] * MM;
            double junta = osso[3 * s + 1] * MM * sx;
            pivo(m, o, centro[s], junta * EX[0] + sobe * EZ[0], junta * EX[1] + sobe * EZ[1], junta * EX[2] + sobe * EZ[2]);
        }
        girar(EZ, cab[1], tmp, 0);
        girar(EX, -cab[0], tmp, 12);
        tmp[3] = 0.0;
        tmp[7] = 0.0;
        tmp[11] = 0.0;
        tmp[15] = 0.0;
        tmp[19] = 0.0;
        tmp[23] = 0.0;
        mul3x4(tmp, 0, tmp, 12, tmp, 24);
        girar(EY, -cab[2], tmp, 0);
        mul3x4(tmp, 24, tmp, 0, m, 84);
        pivo(m, 84, PIVO, 0.0, 0.0, 0.0);
    }

    static double tempo(Rosto r, int codigo, double inicio, double agora) {
        return ATUACOES[codigo].entrada + (agora - inicio);
    }

    static void trocar(Rosto r, int codigo, double decorrido, double agora) {
        if (r.comecou) {
            boolean doNeutro = r.atual == NEUTRO;
            r.anterior = r.atual;
            r.inicioAnterior = r.inicio;
            r.trocaEm = agora;
            r.trocaDur = codigo == NEUTRO ? SAIDA_S : doNeutro ? ENTRADA_S : DISSOLVE_S;
            r.atraso = doNeutro && codigo != NEUTRO ? 0.0 : ATRASO_SOBRANCELHA;
            r.trocas++;
        }
        r.atual = codigo;
        double fase = codigo == NEUTRO ? NEUTRO_FASE_S * r.sortear() : 0.0;
        r.inicio = agora - decorrido - fase;
        if (codigo == NEUTRO) {
            r.proximaPiscada = agora + PISCAR_MIN_S + (PISCAR_MAX_S - PISCAR_MIN_S) * r.sortear();
        }
        if (!r.comecou) {
            r.comecou = true;
            return;
        }
        int desejada = degrau(ATUACOES[codigo].xt, ATUACOES[codigo].xp, tempo(r, codigo, r.inicio, agora));
        if (r.peca < 0 || desejada == r.peca) {
            r.segurando = false;
            return;
        }
        boolean velhaFechada = PECAS[r.peca][3] > 0.5;
        if (velhaFechada) {
            r.peca = desejada;
            r.segurando = false;
            r.trocasDePeca++;
            if (PECAS[desejada][3] < 0.5) {
                piscarAgora(r, agora - (PISCADAS[NORMAL][0] - 0.5) / QPS, NORMAL);
            }
            return;
        }
        r.segurando = true;
        r.pecaAntes = r.peca;
        piscarAgora(r, agora, codigo == NEUTRO ? LENTA : NORMAL);
    }

    static void piscarAgora(Rosto r, double quando, int tipo) {
        r.piscadaEm = quando;
        r.piscadaTipo = tipo;
        r.piscadas++;
    }

    static int olhoProprio(Rosto r, double agora) {
        int a = olhoDaPiscada(r.piscadaTipo, (agora - r.piscadaEm) * QPS);
        int b = olhoDaPiscada(NORMAL, (agora - r.duplaEm) * QPS);
        return Math.max(a, b);
    }

    static void passo(Rosto r, double agora, double px) {
        long p = r.pedidos;
        if (!r.comecou) {
            trocar(r, NEUTRO, 0.0, agora);
        }
        if (p != r.atendidos) {
            r.atendidos = p;
            trocar(r, r.pedidoCodigo, r.pedidoDecorrido, agora);
        }
        Atuacao b = ATUACOES[r.atual];
        double tb = tempo(r, r.atual, r.inicio, agora);
        if (b.lacoDe < 0 && tb >= b.dur) {
            trocar(r, NEUTRO, 0.0, agora);
            b = ATUACOES[r.atual];
            tb = tempo(r, r.atual, r.inicio, agora);
        }
        quadro(b, tb, px, r.qb);
        double desde = agora - r.trocaEm;
        boolean mistura = r.anterior >= 0 && desde < r.trocaDur * (1.0 + r.atraso);
        if (mistura) {
            quadro(ATUACOES[r.anterior], tempo(r, r.anterior, r.inicioAnterior, agora), px, r.qa);
            double wb = ease(3, desde / r.trocaDur);
            double ws = ease(3, (desde - r.atraso * r.trocaDur) / r.trocaDur);
            for (int k = 0; k < 11; k++) {
                r.boca[k] = r.qa.boca[k] + (r.qb.boca[k] - r.qa.boca[k]) * wb;
            }
            for (int k = 0; k < 3; k++) {
                r.cab[k] = r.qa.cab[k] + (r.qb.cab[k] - r.qa.cab[k]) * wb;
            }
            for (int k = 0; k < 6; k++) {
                r.vis[k] = r.qa.vis[k] + (r.qb.vis[k] - r.qa.vis[k]) * ws;
            }
        } else {
            r.anterior = -1;
            System.arraycopy(r.qb.boca, 0, r.boca, 0, 11);
            System.arraycopy(r.qb.cab, 0, r.cab, 0, 3);
            System.arraycopy(r.qb.vis, 0, r.vis, 0, 6);
        }
        boolean semPiscar = PedFalaRosto.somar(r, px);
        if (r.atual == NEUTRO && !mistura && r.proximaPiscada >= 0 && agora >= r.proximaPiscada) {
            piscarAgora(r, agora, NORMAL);
            if (r.sortear() < PISCAR_DUPLA) {
                r.duplaEm = agora + DUPLA_S;
                r.piscadas++;
            }
            r.proximaPiscada = agora + PISCAR_MIN_S + (PISCAR_MAX_S - PISCAR_MIN_S) * r.sortear();
        }
        int dosDados = r.atual == NEUTRO ? ABERTO : r.qb.piscar;
        int olho = semPiscar ? ABERTO : Math.max(dosDados, olhoProprio(r, agora));
        int desejada = r.qb.peca;
        if (r.peca < 0) {
            r.peca = desejada;
        }
        if (r.segurando) {
            if (olho == FECHADO || PECAS[r.pecaAntes][1] < 0) {
                r.segurando = false;
                if (r.peca != desejada) {
                    r.trocasDePeca++;
                    r.trocasNaPiscada += olho == FECHADO ? 1 : 0;
                }
                r.peca = desejada;
            }
        } else if (r.peca != desejada) {
            r.peca = desejada;
            r.trocasDePeca++;
        }
        if (PECAS[r.peca][3] > 0.5) {
            olho = ABERTO;
        }
        r.olho = olho;
        r.fechados += olho == FECHADO ? 1 : 0;
        double[] pc = PECAS[r.peca];
        int indice = (int) (olho == ABERTO ? pc[0] : olho == MEIO ? pc[1] : pc[2]);
        r.textura = indice < 0 ? (int) pc[0] : indice;
        osso(b, pecas(r.corpo)[r.peca], r.vis, r.osso);
        r.quadros++;
    }

    static Esqueleto esqueleto(SkinningData dados) {
        Esqueleto e = ESQUELETOS.get(dados);
        if (e != null || ESQUELETOS.containsKey(dados)) {
            return e;
        }
        e = montarEsqueleto(dados.boneIndices, dados.skeletonHierarchy);
        ESQUELETOS.put(dados, e);
        return e;
    }

    static Esqueleto montarEsqueleto(Map<String, Integer> indices, List<Integer> pais) {
        Integer cabeca = indices.get(OSSO_CABECA);
        if (cabeca == null) {
            return null;
        }
        Esqueleto e = new Esqueleto();
        e.cabeca = cabeca;
        e.maior = cabeca;
        for (int k = 0; k < OSSOS.length; k++) {
            Integer i = indices.get(OSSOS[k]);
            if (i == null) {
                return null;
            }
            e.ossos[k] = i;
            e.maior = Math.max(e.maior, i);
        }
        for (int k = 0; k < OSSOS.length; k++) {
            int pai = pais.get(e.ossos[k]);
            if (k == 4) {
                e.labioNaMandibula = pai == e.ossos[0];
                if (!e.labioNaMandibula && pai != cabeca) {
                    return null;
                }
            } else if (pai != cabeca) {
                return null;
            }
        }
        List<Integer> outros = new ArrayList<>();
        for (int i = 0; i < pais.size(); i++) {
            boolean doRosto = false;
            for (int o : e.ossos) {
                doRosto |= o == i;
            }
            if (doRosto || i == cabeca) {
                continue;
            }
            int p = pais.get(i);
            while (p >= 0 && p != cabeca) {
                p = pais.get(p);
            }
            if (p == cabeca) {
                outros.add(i);
                e.maior = Math.max(e.maior, i);
            }
        }
        e.outros = outros.stream().mapToInt(Integer::intValue).toArray();
        return e;
    }

    static void ler(Matrix4f m, double[] d) {
        d[0] = m.m00;
        d[1] = m.m01;
        d[2] = m.m02;
        d[3] = m.m03;
        d[4] = m.m10;
        d[5] = m.m11;
        d[6] = m.m12;
        d[7] = m.m13;
        d[8] = m.m20;
        d[9] = m.m21;
        d[10] = m.m22;
        d[11] = m.m23;
    }

    static void gravar(double[] d, int o, Matrix4f m) {
        m.m00 = (float) d[o];
        m.m01 = (float) d[o + 1];
        m.m02 = (float) d[o + 2];
        m.m03 = (float) d[o + 3];
        m.m10 = (float) d[o + 4];
        m.m11 = (float) d[o + 5];
        m.m12 = (float) d[o + 6];
        m.m13 = (float) d[o + 7];
        m.m20 = (float) d[o + 8];
        m.m21 = (float) d[o + 9];
        m.m22 = (float) d[o + 10];
        m.m23 = (float) d[o + 11];
    }

    static void inversaRigida(double[] a, double[] b) {
        b[0] = a[0];
        b[1] = a[4];
        b[2] = a[8];
        b[4] = a[1];
        b[5] = a[5];
        b[6] = a[9];
        b[8] = a[2];
        b[9] = a[6];
        b[10] = a[10];
        b[3] = -(b[0] * a[3] + b[1] * a[7] + b[2] * a[11]);
        b[7] = -(b[4] * a[3] + b[5] * a[7] + b[6] * a[11]);
        b[11] = -(b[8] * a[3] + b[9] * a[7] + b[10] * a[11]);
    }

    static void alvos(AnimationPlayer jogador, Esqueleto e, Matrix4f[] alvo) {
        alvo[0] = jogador.getModelTransformAt(e.cabeca);
        for (int k = 0; k < 7; k++) {
            alvo[1 + k] = jogador.getModelTransformAt(e.ossos[k]);
        }
        for (int k = 0; k < e.outros.length; k++) {
            alvo[8 + k] = jogador.getModelTransformAt(e.outros[k]);
        }
    }

    static void escrever(Matrix4f[] alvo, Esqueleto e, Rosto r) {
        double[] m = r.locais;
        Matrix4f cabeca = alvo[0];
        ler(cabeca, r.velha);
        mul3x4(r.velha, 0, m, 84, r.nova, 0);
        gravar(r.nova, 0, cabeca);
        for (int k = 0; k < 7; k++) {
            if (k == 4) {
                continue;
            }
            int o = k < 4 ? 12 * k : 12 * (k - 5) + 60;
            mul3x4(r.nova, 0, m, o, r.tmp, 0);
            gravar(r.tmp, 0, alvo[1 + k]);
            if (k == 0) {
                System.arraycopy(r.tmp, 0, r.tmp2, 0, 12);
            }
        }
        if (e.labioNaMandibula) {
            mul3x4(r.tmp2, 0, m, 48, r.tmp, 0);
        } else {
            mul3x4(m, 0, m, 48, r.tmp2, 0);
            mul3x4(r.nova, 0, r.tmp2, 0, r.tmp, 0);
        }
        gravar(r.tmp, 0, alvo[5]);
        if (e.outros.length > 0) {
            inversaRigida(r.velha, r.tmp2);
            mul3x4(r.nova, 0, r.tmp2, 0, r.velha, 0);
            for (int k = 0; k < e.outros.length; k++) {
                Matrix4f x = alvo[8 + k];
                ler(x, r.tmp);
                mul3x4(r.velha, 0, r.tmp, 0, r.tmp2, 0);
                gravar(r.tmp2, 0, x);
            }
        }
    }

    static void posarEm(Rosto r, Esqueleto e, Matrix4f[] alvo, double agora, double px) {
        if (r.contaEm < 0.0 || agora < r.contaEm || agora - r.contaEm >= CONTA_S) {
            passo(r, agora, px);
            ossos(r.boca, r.osso, r.cab, centro(r.corpo), r.locais, r.giro);
            r.contaEm = agora;
            r.contas++;
        }
        escrever(alvo, e, r);
    }

    static double relogio() {
        return (System.nanoTime() - ORIGEM) * 1e-9;
    }

    static Rosto[] todos() {
        return rostos;
    }

    static Rosto achar(Object dono) {
        Rosto[] lista = rostos;
        for (Rosto r : lista) {
            if (r.dono.get() == dono) {
                return r;
            }
        }
        return null;
    }

    static Rosto rosto(Object dono) {
        Rosto r = achar(dono);
        if (r != null) {
            return r;
        }
        synchronized (TRAVA) {
            r = achar(dono);
            if (r != null) {
                return r;
            }
            List<Rosto> vivos = new ArrayList<>();
            for (Rosto x : rostos) {
                if (x.dono.get() != null) {
                    vivos.add(x);
                } else {
                    PedMaquiagem.descartar(x);
                }
            }
            r = new Rosto(dono, semente(dono));
            vivos.add(r);
            rostos = vivos.toArray(new Rosto[0]);
            CONTAGEM.incrementAndGet(5);
            return r;
        }
    }

    static long semente(Object dono) {
        String nome = dono instanceof IsoPlayer p ? p.getUsername() : null;
        long h = 0x534D42524F53544FL;
        if (nome != null) {
            for (int i = 0; i < nome.length(); i++) {
                h = (h ^ nome.charAt(i)) * 0x100000001B3L;
            }
        }
        return h;
    }

    public static void posar(AnimationPlayer jogador) {
        if (!ligado || jogador == null || GameServer.server) {
            return;
        }
        try {
            Object dono = jogador.getIsoGameCharacter();
            if (!(dono instanceof IsoPlayer jogadorDoRosto)) {
                return;
            }
            SkinningData dados = jogador.getSkinningData();
            if (dados == null) {
                return;
            }
            Rosto r = rosto(dono);
            int corpo = corpoDe(jogadorDoRosto.isFemale());
            if (r.corpo != corpo) {
                r.corpo = corpo;
                r.instancia = null;
            }
            if (r.dados != dados) {
                r.esqueleto = esqueleto(dados);
                r.dados = dados;
                r.alvo = r.esqueleto == null ? null : new Matrix4f[8 + r.esqueleto.outros.length];
            }
            Esqueleto e = r.esqueleto;
            if (e == null || e.maior >= jogador.getModelTransformsCount()) {
                return;
            }
            alvos(jogador, e, r.alvo);
            double agora = relogio();
            PedRostoVivo.decidir(jogadorDoRosto, r, agora);
            posarEm(r, e, r.alvo, agora, cabecaPx);
            PedRostoTextura.aplicar(dono, r);
            CONTAGEM.incrementAndGet(0);
        } catch (Throwable erro) {
            CONTAGEM.incrementAndGet(4);
            if (!falhaAvisada) {
                falhaAvisada = true;
                PedFisico.avisar(erro);
            }
        }
    }

    public static boolean tocar(Object personagem, int codigo, double decorrido) {
        if (!(personagem instanceof IsoPlayer) || codigo < 0 || codigo >= TOTAL || !(decorrido >= 0.0) || decorrido > 86400.0) {
            return false;
        }
        Rosto r = rosto(personagem);
        r.pedidoCodigo = codigo;
        r.pedidoDecorrido = decorrido;
        r.pedidos++;
        CONTAGEM.incrementAndGet(1);
        return true;
    }

    public static int codigo(String nome) {
        for (int i = 0; i < TOTAL; i++) {
            if (PedRostoDados.NOMES[i].equals(nome)) {
                return i;
            }
        }
        return -1;
    }

    public static String descrever(Object personagem) {
        Rosto r = achar(personagem);
        if (r == null) {
            return null;
        }
        double t = tempo(r, r.atual, r.inicio, relogio());
        return String.format(Locale.ROOT, "atuacao=%s;t=%.2f;peca=%s;olho=%d;textura=%d;piscadas=%d;trocas=%d;trocas_de_peca=%d;"
                        + "na_piscada=%d;fechados=%d;quadros=%d;mandibula=%.3f;osso_D=%.3f,%.3f,%.3f;osso_E=%.3f,%.3f,%.3f;cabeca=%.3f,%.3f,%.3f;"
                        + "esqueleto=%s;corpo=%s;textura_posta=%s",
                PedRostoDados.NOMES[r.atual], t, PedRostoDados.PECAS_NOMES[Math.max(r.peca, 0)], r.olho, r.textura, r.piscadas, r.trocas,
                r.trocasDePeca, r.trocasNaPiscada, r.fechados, r.quadros, r.boca[0], r.osso[0], r.osso[1], r.osso[2], r.osso[3], r.osso[4], r.osso[5],
                r.cab[0], r.cab[1], r.cab[2], r.esqueleto == null ? "sem" : "42", r.corpo == KATE ? "kate" : "bob", PedRostoTextura.descrever(r));
    }

    public static String contagem() {
        return String.format(Locale.ROOT, "rosto_quadros=%d;rosto_pedidos=%d;rosto_texturas=%d;rosto_sem_peca=%d;rosto_falhas=%d;rostos=%d;"
                        + "ligado=%s;px=%.0f", CONTAGEM.get(0), CONTAGEM.get(1), CONTAGEM.get(2), CONTAGEM.get(3), CONTAGEM.get(4),
                CONTAGEM.get(5), ligado, cabecaPx);
    }

    static void contar(int i) {
        CONTAGEM.incrementAndGet(i);
    }

    public static String nomes() {
        return String.join(",", PedRostoDados.NOMES);
    }
}
