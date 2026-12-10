package com.simbaproduz.ped.runtime;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public final class PedRoupa {
    static final String VERSAO = "roupa-tomb v1";
    static final double CM = 182.0;
    static final double DENTRO = 3.0;
    static final double FORA = 6.0;
    static final double REGUA = 1.5;
    static final double FURA = -0.3;
    static final double MARGEM = 0.3;
    static final double ALVO = 1.0;
    static final double TETO = 20.0;
    static final int VOLTAS = 3;
    static final double[] FATORES = {1.0, 0.5};
    static final int K_TRI = 12;
    static final double LADO_RAIOS = 3.0;
    static final double QUANTO = 1e9;
    static final double PESO_OSSO = 0.1;
    static final double CAIDOS_GRAUS = 60.0;
    static final double BALANCO_BRACO = 30.0;
    static final double BALANCO_COXA = 25.0;
    static final double ERGUIDOS_GRAUS = 50.0;
    static final double FRENTE_GRAUS = 70.0;
    static final double TORCER_GRAUS = 25.0;
    static final int POSES = 6;
    static final int T = 0;
    static final int CAIDOS = 1;
    static final int ANDAR = 2;
    static final int ERGUIDOS = 3;
    static final int FRENTE = 4;
    static final int TORCER = 5;
    static final double[] KG = {52.0, 65.0, 80.0, 92.5, 105.0};
    static final double[] FORCA = {0.0, 2.5, 5.0, 7.5, 10.0};
    static final int NORMAL = 2;
    static final String ORIGINAL = "original";
    static final String SO_O_CAMPO = "so o campo";
    static final String CAMPO_E_CONSERTO = "campo e conserto";
    static final String PRONTO = "pronto";
    private static final String[] BRACO_L = {"Bip01_L_UpperArm", "Bip01_L_Hand"};
    private static final String[] BRACO_R = {"Bip01_R_UpperArm", "Bip01_R_Hand"};

    private PedRoupa() {
    }

    static final class Esqueleto {
        final String[] nomes;
        final int[] pai;
        final double[][] mundo;
        final Map<String, Integer> indice = new HashMap<>();
        final Map<String, String> paiDeFora = new HashMap<>();

        Esqueleto(String[] nomes, String[] pais, double[][] mundo) {
            this.nomes = nomes.clone();
            this.mundo = new double[mundo.length][];
            for (int i = 0; i < nomes.length; i++) {
                indice.put(nomes[i], i);
                this.mundo[i] = mundo[i].clone();
            }
            this.pai = new int[nomes.length];
            for (int i = 0; i < nomes.length; i++) {
                Integer p = pais[i] == null ? null : indice.get(pais[i]);
                pai[i] = p == null ? -1 : p;
            }
        }

        int osso(String nome) {
            Integer i = indice.get(nome);
            return i == null ? -1 : i;
        }

        boolean abaixo(int osso, int raiz) {
            int n = osso;
            int passos = 0;
            while (n >= 0 && pai[n] >= 0 && passos < 256) {
                n = pai[n];
                passos++;
                if (n == raiz) {
                    return true;
                }
            }
            return false;
        }

        double[] posicao(int osso) {
            return new double[]{mundo[osso][3], mundo[osso][7], mundo[osso][11]};
        }
    }

    static final class Malha {
        final int n;
        final double[] p;
        final int[] f;
        final String[] ossos;
        final int[][] osso;
        final double[][] peso;

        Malha(double[] p, int[] f, String[] ossos, int[][] osso, double[][] peso) {
            this.n = p.length / 3;
            this.p = p;
            this.f = f;
            this.ossos = ossos;
            this.osso = osso;
            this.peso = peso;
        }

        boolean semPeso(int v) {
            double s = 0.0;
            for (double w : peso[v]) {
                s += w;
            }
            return s <= 1e-9;
        }
    }

    static final class Solda {
        final int[] de;
        final int n;
        final int[] fw;
        final int[] arestas;
        final int[] copias;

        Solda(double[] pUnidade, int[] f) {
            int nv = pUnidade.length / 3;
            long[][] chave = new long[nv][];
            for (int v = 0; v < nv; v++) {
                chave[v] = new long[]{(long) Math.rint(pUnidade[3 * v] / 1e-6), (long) Math.rint(pUnidade[3 * v + 1] / 1e-6),
                        (long) Math.rint(pUnidade[3 * v + 2] / 1e-6)};
            }
            Integer[] ordem = new Integer[nv];
            for (int v = 0; v < nv; v++) {
                ordem[v] = v;
            }
            Arrays.sort(ordem, (a, b) -> {
                for (int k = 0; k < 3; k++) {
                    int c = Long.compare(chave[a][k], chave[b][k]);
                    if (c != 0) {
                        return c;
                    }
                }
                return Integer.compare(a, b);
            });
            de = new int[nv];
            int atual = -1;
            long[] ultima = null;
            for (int k = 0; k < nv; k++) {
                int v = ordem[k];
                if (ultima == null || !Arrays.equals(ultima, chave[v])) {
                    atual++;
                    ultima = chave[v];
                }
                de[v] = atual;
            }
            n = atual + 1;
            copias = new int[n];
            for (int v = 0; v < nv; v++) {
                copias[de[v]]++;
            }
            int nf = f.length / 3;
            int[] tmp = new int[f.length];
            int boas = 0;
            for (int t = 0; t < nf; t++) {
                int a = de[f[3 * t]];
                int b = de[f[3 * t + 1]];
                int c = de[f[3 * t + 2]];
                if (a != b && b != c && c != a) {
                    tmp[3 * boas] = a;
                    tmp[3 * boas + 1] = b;
                    tmp[3 * boas + 2] = c;
                    boas++;
                }
            }
            fw = Arrays.copyOf(tmp, 3 * boas);
            long[] pares = new long[3 * boas];
            for (int t = 0; t < boas; t++) {
                for (int k = 0; k < 3; k++) {
                    int a = fw[3 * t + k];
                    int b = fw[3 * t + (k + 1) % 3];
                    pares[3 * t + k] = (long) Math.min(a, b) << 32 | Math.max(a, b);
                }
            }
            Arrays.sort(pares);
            int u = 0;
            for (int k = 0; k < pares.length; k++) {
                if (k == 0 || pares[k] != pares[k - 1]) {
                    pares[u++] = pares[k];
                }
            }
            arestas = new int[2 * u];
            for (int k = 0; k < u; k++) {
                arestas[2 * k] = (int) (pares[k] >>> 32);
                arestas[2 * k + 1] = (int) (pares[k] & 0xFFFFFFFFL);
            }
        }

        double[] media(double[] p) {
            double[] out = new double[3 * n];
            for (int v = 0; v < de.length; v++) {
                int w = de[v];
                out[3 * w] += p[3 * v];
                out[3 * w + 1] += p[3 * v + 1];
                out[3 * w + 2] += p[3 * v + 2];
            }
            for (int w = 0; w < n; w++) {
                out[3 * w] /= copias[w];
                out[3 * w + 1] /= copias[w];
                out[3 * w + 2] /= copias[w];
            }
            return out;
        }
    }

    static final class Corpo {
        final Esqueleto esq;
        final Malha normal;
        final boolean mulher;
        final Solda solda;
        final int[] zona;
        final double[] area;
        final double[] cen;
        final double[] nf;
        final boolean[][] ossoTri;
        final int[] ossoDoCorpo;
        final boolean[] sem;
        volatile Pose[] normais;

        long bytes() {
            long b = 8L * (normal.p.length + area.length + cen.length + nf.length) + 4L * (normal.f.length + zona.length + solda.de.length
                    + solda.fw.length + solda.arestas.length) + (long) ossoTri.length * (16 + (ossoTri.length > 0 ? ossoTri[0].length : 0));
            for (int v = 0; v < normal.n; v++) {
                b += 12L * normal.osso[v].length + 32;
            }
            return b + 16L * 8 * esq.mundo.length;
        }

        Corpo(Esqueleto esq, Malha normal, boolean mulher) {
            this.esq = esq;
            this.normal = normal;
            this.mulher = mulher;
            int n = normal.n;
            double[] unidade = new double[3 * n];
            for (int k = 0; k < 3 * n; k++) {
                unidade[k] = normal.p[k] / CM;
            }
            solda = new Solda(unidade, normal.f);
            int nb = normal.ossos.length;
            ossoDoCorpo = new int[nb];
            for (int b = 0; b < nb; b++) {
                ossoDoCorpo[b] = b;
            }
            double[] cabeca = new double[n];
            double[] ponta = new double[n];
            sem = new boolean[n];
            for (int v = 0; v < n; v++) {
                for (int k = 0; k < normal.osso[v].length; k++) {
                    String nome = normal.ossos[normal.osso[v][k]];
                    double w = normal.peso[v][k];
                    if (nome.contains("Head") || nome.contains("SMB_")) {
                        cabeca[v] += w;
                    }
                    if (nome.contains("Hand") || nome.contains("Finger") || nome.contains("Foot") || nome.contains("Toe")) {
                        ponta[v] += w;
                    }
                }
                sem[v] = normal.semPeso(v);
            }
            boolean[] dentro = new boolean[solda.n];
            boolean[] ruim = new boolean[solda.n];
            for (int v = 0; v < n; v++) {
                if (cabeca[v] < 0.5 && ponta[v] < 0.5) {
                    dentro[solda.de[v]] = true;
                } else {
                    ruim[solda.de[v]] = true;
                }
            }
            int nz = 0;
            for (int w = 0; w < solda.n; w++) {
                if (dentro[w] && !ruim[w]) {
                    nz++;
                }
            }
            zona = new int[nz];
            nz = 0;
            for (int w = 0; w < solda.n; w++) {
                if (dentro[w] && !ruim[w]) {
                    zona[nz++] = w;
                }
            }
            int nf3 = normal.f.length;
            int ntri = nf3 / 3;
            area = new double[solda.n];
            double[] a = new double[ntri];
            cen = new double[3 * ntri];
            nf = new double[3 * ntri];
            double[] p = normal.p;
            for (int t = 0; t < ntri; t++) {
                int i0 = normal.f[3 * t];
                int i1 = normal.f[3 * t + 1];
                int i2 = normal.f[3 * t + 2];
                double[] c = cruz(p[3 * i1] - p[3 * i0], p[3 * i1 + 1] - p[3 * i0 + 1], p[3 * i1 + 2] - p[3 * i0 + 2],
                        p[3 * i2] - p[3 * i0], p[3 * i2 + 1] - p[3 * i0 + 1], p[3 * i2 + 2] - p[3 * i0 + 2]);
                a[t] = 0.5 * Math.sqrt(c[0] * c[0] + c[1] * c[1] + c[2] * c[2]);
                double L = Math.max(Math.sqrt(c[0] * c[0] + c[1] * c[1] + c[2] * c[2]), 1e-12);
                nf[3 * t] = c[0] / L;
                nf[3 * t + 1] = c[1] / L;
                nf[3 * t + 2] = c[2] / L;
                for (int k = 0; k < 3; k++) {
                    cen[3 * t + k] = (p[3 * i0 + k] + p[3 * i1 + k] + p[3 * i2 + k]) / 3.0;
                }
            }
            for (int k = 0; k < 3; k++) {
                for (int t = 0; t < ntri; t++) {
                    area[solda.de[normal.f[3 * t + k]]] += a[t] / 3.0;
                }
            }
            double[] mc = new double[3];
            for (int t = 0; t < ntri; t++) {
                for (int k = 0; k < 3; k++) {
                    mc[k] += cen[3 * t + k];
                }
            }
            for (int k = 0; k < 3; k++) {
                mc[k] /= ntri;
            }
            double s = 0.0;
            for (int t = 0; t < ntri; t++) {
                s += nf[3 * t] * (cen[3 * t] - mc[0]) + nf[3 * t + 1] * (cen[3 * t + 1] - mc[1]) + nf[3 * t + 2] * (cen[3 * t + 2] - mc[2]);
            }
            if (s / ntri < 0) {
                for (int k = 0; k < nf.length; k++) {
                    nf[k] = -nf[k];
                }
            }
            ossoTri = new boolean[ntri][nb];
            for (int t = 0; t < ntri; t++) {
                for (int k = 0; k < 3; k++) {
                    int v = normal.f[3 * t + k];
                    for (int q = 0; q < normal.osso[v].length; q++) {
                        if (normal.peso[v][q] > PESO_OSSO) {
                            ossoTri[t][normal.osso[v][q]] = true;
                        }
                    }
                }
            }
        }
    }

    static final class Pose {
        final double[][] s;
        final double[] pw;
        final double[] nw;
        private int[] zona;
        private volatile Raios raios;

        Pose(double[][] s, double[] pw, double[] nw) {
            this.s = s;
            this.pw = pw;
            this.nw = nw;
        }

        void comRaios(int[] zona) {
            this.zona = zona;
        }

        boolean temRaios() {
            return zona != null;
        }

        Raios raios() {
            Raios r = raios;
            if (r == null && zona != null) {
                synchronized (this) {
                    r = raios;
                    if (r == null) {
                        r = new Raios(pw, nw, zona, DENTRO, FORA, LADO_RAIOS);
                        raios = r;
                    }
                }
            }
            return r;
        }

        Raios raiosProntos() {
            return raios;
        }
    }

    static final class Nivel {
        final Corpo corpo;
        final int g;
        final int m;
        final double kg;
        final double forca;
        final double[] d;
        final Pose[] normal;
        final Pose[] nivel;
        final PedRoupaRegua.Corpo regua;
        private volatile PedRoupaRegua.Posado[] reguaPoses;
        final java.util.List<Map<String, double[]>> reguaS;
        private volatile Raios[] reguaRaios;
        final long[] assinatura;
        final long[] sinal;

        Nivel(Corpo corpo, int g, int m, double[] d) {
            this(corpo, g, m, d, sinteticas(corpo.esq, KG[NORMAL], FORCA[NORMAL], corpo.mulher), sinteticas(corpo.esq, KG[g], FORCA[m],
                    corpo.mulher), null, null);
        }

        Nivel(Corpo corpo, int g, int m, double[] d, java.util.List<double[][]> sNormal, java.util.List<double[][]> sNivel,
              PedRoupaRegua.Corpo regua, java.util.List<Map<String, double[]>> reguaS) {
            this.corpo = corpo;
            this.g = g;
            this.m = m;
            this.kg = KG[g];
            this.forca = FORCA[m];
            this.d = d;
            Malha mn = corpo.normal;
            double[] pl = new double[mn.p.length];
            for (int k = 0; k < pl.length; k++) {
                pl[k] = mn.p[k] + d[k];
            }
            int np = sNivel.size();
            Pose[] cache = corpo.normais;
            boolean reusa = cache != null && cache.length == np && regua != null;
            for (int pose = 0; reusa && pose < np; pose++) {
                reusa = Arrays.deepEquals(cache[pose].s, sNormal.get(pose));
            }
            normal = reusa ? cache : new Pose[np];
            nivel = new Pose[np];
            for (int pose = 0; pose < np; pose++) {
                if (!reusa) {
                    normal[pose] = posarCorpo(corpo, sNormal.get(pose), mn.p);
                }
                nivel[pose] = posarCorpo(corpo, sNivel.get(pose), pl);
                if (regua != null) {
                    if (!reusa) {
                        normal[pose].comRaios(corpo.zona);
                    }
                    nivel[pose].comRaios(corpo.zona);
                }
            }
            if (regua != null && !reusa) {
                corpo.normais = normal;
            }
            this.regua = regua;
            this.reguaS = reguaS;
            assinatura = assinar(corpo, d, sNormal, sNivel, regua);
            sinal = sinalDoNivel(corpo, d, sNivel);
        }

        boolean neutro() {
            return g == NORMAL && m == NORMAL;
        }

        PedRoupaRegua.Posado[] reguaPoses() {
            prepararReguaPoses();
            return reguaPoses;
        }

        Raios[] reguaRaios() {
            prepararReguaRaios();
            return reguaRaios;
        }

        boolean reguaPronta() {
            return reguaPoses != null;
        }

        private void prepararReguaPoses() {
            if (regua == null || reguaPoses != null) {
                return;
            }
            synchronized (this) {
                if (reguaPoses != null) {
                    return;
                }
                PedRoupaRegua.Posado[] rp = new PedRoupaRegua.Posado[reguaS.size()];
                for (int q = 0; q < rp.length; q++) {
                    rp[q] = PedRoupaRegua.posarCorpo(regua, reguaS.get(q));
                }
                reguaPoses = rp;
            }
        }

        private void prepararReguaRaios() {
            if (regua == null || reguaRaios != null) {
                return;
            }
            prepararReguaPoses();
            synchronized (this) {
                if (reguaRaios != null) {
                    return;
                }
                PedRoupaRegua.Posado[] rp = reguaPoses;
                Raios[] rr = new Raios[rp.length];
                for (int q = 0; q < rp.length; q++) {
                    rr[q] = new Raios(rp[q].p, rp[q].nrm, regua.idx, PedRoupaRegua.DENTRO, PedRoupaRegua.FORA, LADO_RAIOS);
                }
                reguaRaios = rr;
            }
        }

        long bytes() {
            long b = 8L * d.length + (regua != null ? regua.bytes() + 16L * 8 * corpo.esq.nomes.length * reguaS.size() * 2 : 0);
            PedRoupaRegua.Posado[] rp = reguaPoses;
            Raios[] rr = reguaRaios;
            if (rp != null) {
                for (PedRoupaRegua.Posado p : rp) {
                    b += 8L * (p.p.length + p.nrm.length);
                }
            }
            if (rr != null) {
                for (Raios r : rr) {
                    b += r != null ? r.bytes() : 0;
                }
            }
            for (Pose p : nivel) {
                b += p.raiosProntos() != null ? p.raiosProntos().bytes() : 0;
            }
            for (Pose[] lado : new Pose[][]{normal, nivel}) {
                for (Pose p : lado) {
                    b += 8L * (p.pw.length + p.nw.length) + 16L * 8 * p.s.length;
                }
            }
            return b;
        }
    }

    static long[] assinar(Corpo corpo, double[] d, java.util.List<double[][]> sNormal, java.util.List<double[][]> sNivel, PedRoupaRegua.Corpo regua) {
        PedRoupaHash h = new PedRoupaHash();
        h.texto(VERSAO);
        h.doubles(corpo.normal.p);
        h.ints(corpo.normal.f);
        for (int v = 0; v < corpo.normal.n; v++) {
            h.ints(corpo.normal.osso[v]);
            h.doubles(corpo.normal.peso[v]);
        }
        for (String nome : corpo.esq.nomes) {
            h.texto(nome);
        }
        for (double[] mw : corpo.esq.mundo) {
            h.doubles(mw);
        }
        h.doubles(d);
        for (java.util.List<double[][]> lado : java.util.List.of(sNormal, sNivel)) {
            h.inteiro(lado.size());
            for (double[][] s : lado) {
                for (double[] x : s) {
                    h.doubles(x);
                }
            }
        }
        h.inteiro(regua == null ? 0 : 1);
        if (regua != null) {
            regua.assinar(h);
        }
        return h.valor();
    }

    static long[] sinalDoNivel(Corpo corpo, double[] d, java.util.List<double[][]> sNivel) {
        double soma = 0.0;
        double[] dw = corpo.solda.media(d);
        for (int w = 0; w < corpo.solda.n; w++) {
            soma += Math.sqrt(dw[3 * w] * dw[3 * w] + dw[3 * w + 1] * dw[3 * w + 1] + dw[3 * w + 2] * dw[3 * w + 2]);
        }
        double area = 0.0;
        for (double a : corpo.area) {
            area += a;
        }
        double poses = 0.0;
        for (double[][] s : sNivel) {
            for (double[] x : s) {
                for (int k = 0; k < 12; k++) {
                    poses += Math.abs(x[k]);
                }
            }
        }
        return new long[]{corpo.solda.n, Math.round(area), Math.round(soma), sNivel.size(), Math.round(poses)};
    }

    private static Pose posarCorpo(Corpo c, double[][] s, double[] p) {
        double[][] mv = afim(c.normal, c.esq, s);
        double[] pp = posar(mv, p, c.sem);
        double[] pw = c.solda.media(pp);
        return new Pose(s, pw, normais(pw, c.solda.fw, c.solda.n));
    }

    static double[] cruz(double ax, double ay, double az, double bx, double by, double bz) {
        return new double[]{ay * bz - az * by, az * bx - ax * bz, ax * by - ay * bx};
    }

    static double[] normais(double[] p, int[] f, int n) {
        double[] out = new double[3 * n];
        int nf = f.length / 3;
        double[][] c = new double[nf][];
        for (int t = 0; t < nf; t++) {
            int a = f[3 * t];
            int b = f[3 * t + 1];
            int d = f[3 * t + 2];
            c[t] = cruz(p[3 * b] - p[3 * a], p[3 * b + 1] - p[3 * a + 1], p[3 * b + 2] - p[3 * a + 2],
                    p[3 * d] - p[3 * a], p[3 * d + 1] - p[3 * a + 1], p[3 * d + 2] - p[3 * a + 2]);
        }
        for (int k = 0; k < 3; k++) {
            for (int t = 0; t < nf; t++) {
                int v = f[3 * t + k];
                out[3 * v] += c[t][0];
                out[3 * v + 1] += c[t][1];
                out[3 * v + 2] += c[t][2];
            }
        }
        double[] mc = new double[3];
        for (int v = 0; v < n; v++) {
            double L = Math.max(Math.sqrt(out[3 * v] * out[3 * v] + out[3 * v + 1] * out[3 * v + 1] + out[3 * v + 2] * out[3 * v + 2]), 1e-12);
            out[3 * v] /= L;
            out[3 * v + 1] /= L;
            out[3 * v + 2] /= L;
            mc[0] += p[3 * v];
            mc[1] += p[3 * v + 1];
            mc[2] += p[3 * v + 2];
        }
        for (int k = 0; k < 3; k++) {
            mc[k] /= n;
        }
        double s = 0.0;
        for (int v = 0; v < n; v++) {
            s += out[3 * v] * (p[3 * v] - mc[0]) + out[3 * v + 1] * (p[3 * v + 1] - mc[1]) + out[3 * v + 2] * (p[3 * v + 2] - mc[2]);
        }
        if (s / n < 0) {
            for (int k = 0; k < out.length; k++) {
                out[k] = -out[k];
            }
        }
        return out;
    }

    static double[] mul(double[] a, double[] b) {
        double[] r = new double[16];
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                double s = 0.0;
                for (int k = 0; k < 4; k++) {
                    s += a[4 * i + k] * b[4 * k + j];
                }
                r[4 * i + j] = s;
            }
        }
        return r;
    }

    static double[] inversa4(double[] m) {
        double[] a = m.clone();
        double[] r = new double[16];
        for (int i = 0; i < 4; i++) {
            r[5 * i] = 1.0;
        }
        for (int c = 0; c < 4; c++) {
            int piv = c;
            for (int i = c + 1; i < 4; i++) {
                if (Math.abs(a[4 * i + c]) > Math.abs(a[4 * piv + c])) {
                    piv = i;
                }
            }
            if (piv != c) {
                for (int j = 0; j < 4; j++) {
                    double t = a[4 * c + j];
                    a[4 * c + j] = a[4 * piv + j];
                    a[4 * piv + j] = t;
                    t = r[4 * c + j];
                    r[4 * c + j] = r[4 * piv + j];
                    r[4 * piv + j] = t;
                }
            }
            double d = a[4 * c + c];
            for (int j = 0; j < 4; j++) {
                a[4 * c + j] /= d;
                r[4 * c + j] /= d;
            }
            for (int i = 0; i < 4; i++) {
                if (i != c) {
                    double f = a[4 * i + c];
                    for (int j = 0; j < 4; j++) {
                        a[4 * i + j] -= f * a[4 * c + j];
                        r[4 * i + j] -= f * r[4 * c + j];
                    }
                }
            }
        }
        return r;
    }

    static double[] girar(double kx, double ky, double kz, double ang) {
        double L = Math.sqrt(kx * kx + ky * ky + kz * kz);
        kx /= L;
        ky /= L;
        kz /= L;
        double[] K = {0, -kz, ky, kz, 0, -kx, -ky, kx, 0};
        double[] KK = new double[9];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                double s = 0.0;
                for (int k = 0; k < 3; k++) {
                    s += K[3 * i + k] * K[3 * k + j];
                }
                KK[3 * i + j] = s;
            }
        }
        double sa = Math.sin(ang);
        double ca = 1.0 - Math.cos(ang);
        double[] R = new double[9];
        for (int i = 0; i < 9; i++) {
            R[i] = (i % 4 == 0 ? 1.0 : 0.0) + sa * K[i] + ca * KK[i];
        }
        return R;
    }

    static double[] mul3(double[] a, double[] b) {
        double[] r = new double[9];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                double s = 0.0;
                for (int k = 0; k < 3; k++) {
                    s += a[3 * i + k] * b[3 * k + j];
                }
                r[3 * i + j] = s;
            }
        }
        return r;
    }

    private static void rodar(Esqueleto e, double[][] s, int raiz, double[] R) {
        double[] p = e.posicao(raiz);
        double[] G = new double[16];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                G[4 * i + j] = R[3 * i + j];
            }
            G[4 * i + 3] = p[i] - (R[3 * i] * p[0] + R[3 * i + 1] * p[1] + R[3 * i + 2] * p[2]);
        }
        G[15] = 1.0;
        for (int o = 0; o < e.nomes.length; o++) {
            if (o == raiz || e.abaixo(o, raiz)) {
                s[o] = mul(G, s[o]);
            }
        }
    }

    static double[] forma(String nome, double[] bind, double kg, double forca, boolean mulher) {
        float[] f = PedFisico.fatores(nome, kg, forca, mulher);
        if (f == null) {
            return null;
        }
        double sy = f[0];
        double sz = f[1];
        double c0 = f[2];
        double c1 = f[3];
        double c2 = f[4];
        double[] M = new double[16];
        M[0] = 1.0;
        M[5] = sy;
        M[7] = (1.0 - sy) * c1;
        M[10] = sz;
        M[11] = (1.0 - sz) * c0;
        M[8] = (1.0 - sz) * c2;
        M[15] = 1.0;
        return mul(mul(bind, M), inversa4(bind));
    }

    static double[][] matrizes(Esqueleto e, int pose, double kg, double forca, boolean mulher) {
        int nb = e.nomes.length;
        double[][] s = new double[nb][];
        for (int o = 0; o < nb; o++) {
            double[] f = forma(e.nomes[o], e.mundo[o], kg, forca, mulher);
            if (f == null) {
                f = new double[16];
                for (int i = 0; i < 4; i++) {
                    f[5 * i] = 1.0;
                }
            }
            s[o] = f;
        }
        if (pose == T) {
            return s;
        }
        double[] pescoco = e.posicao(e.osso("Bip01_Neck"));
        double[] pelve = e.posicao(e.osso("Bip01_Pelvis"));
        double[] cima = unit(pescoco[0] - pelve[0], pescoco[1] - pelve[1], pescoco[2] - pelve[2]);
        double[] l = e.posicao(e.osso(BRACO_L[0]));
        double[] r = e.posicao(e.osso(BRACO_R[0]));
        double[] lado = {l[0] - r[0], l[1] - r[1], l[2] - r[2]};
        double pc = lado[0] * cima[0] + lado[1] * cima[1] + lado[2] * cima[2];
        lado = unit(lado[0] - cima[0] * pc, lado[1] - cima[1] * pc, lado[2] - cima[2] * pc);
        String[][] bracos = {BRACO_L, BRACO_R};
        for (int k = 0; k < 2; k++) {
            int raiz = e.osso(bracos[k][0]);
            int mao = e.osso(bracos[k][1]);
            if (raiz < 0 || mao < 0) {
                continue;
            }
            double[] p0 = e.posicao(raiz);
            double[] p1 = e.posicao(mao);
            double[] b = unit(p1[0] - p0[0], p1[1] - p0[1], p1[2] - p0[2]);
            double[] eixo = cruz(b[0], b[1], b[2], -cima[0], -cima[1], -cima[2]);
            if (pose == CAIDOS || pose == ANDAR || pose == FRENTE || pose == TORCER) {
                double[] R = girar(eixo[0], eixo[1], eixo[2], Math.toRadians(CAIDOS_GRAUS));
                if (pose == ANDAR || pose == FRENTE) {
                    R = mul3(girar(lado[0], lado[1], lado[2], Math.toRadians(pose == ANDAR ? BALANCO_BRACO : FRENTE_GRAUS) * (k == 0 ? 1.0 : -1.0)), R);
                }
                rodar(e, s, raiz, R);
            } else if (pose == ERGUIDOS) {
                rodar(e, s, raiz, girar(eixo[0], eixo[1], eixo[2], -Math.toRadians(ERGUIDOS_GRAUS)));
            }
        }
        if (pose == ANDAR) {
            String[] coxas = {"Bip01_L_Thigh", "Bip01_R_Thigh"};
            for (int k = 0; k < 2; k++) {
                int raiz = e.osso(coxas[k]);
                if (raiz >= 0) {
                    rodar(e, s, raiz, girar(lado[0], lado[1], lado[2], Math.toRadians(BALANCO_COXA) * (k == 0 ? 1.0 : -1.0)));
                }
            }
        }
        int tronco = e.osso("Bip01_Spine1");
        if (pose == TORCER && tronco >= 0) {
            rodar(e, s, tronco, girar(cima[0], cima[1], cima[2], Math.toRadians(TORCER_GRAUS)));
        }
        return s;
    }

    static double[] unit(double x, double y, double z) {
        double L = Math.sqrt(x * x + y * y + z * z);
        return new double[]{x / L, y / L, z / L};
    }

    static double[] matrizDoOsso(Esqueleto e, double[][] s, String nome) {
        int o = e.osso(nome);
        if (o >= 0) {
            return s[o];
        }
        if (nome.startsWith("SMB_")) {
            int h = e.osso("Bip01_Head");
            if (h >= 0) {
                return s[h];
            }
        } else {
            String p = e.paiDeFora.get(nome);
            int po = p == null ? -1 : e.osso(p);
            if (po >= 0) {
                return s[po];
            }
        }
        double[] id = new double[16];
        for (int i = 0; i < 4; i++) {
            id[5 * i] = 1.0;
        }
        return id;
    }

    static double[][] afim(Malha m, Esqueleto e, double[][] s) {
        double[][] pilha = new double[m.ossos.length][];
        for (int b = 0; b < m.ossos.length; b++) {
            pilha[b] = matrizDoOsso(e, s, m.ossos[b]);
        }
        double[][] mv = new double[m.n][12];
        for (int v = 0; v < m.n; v++) {
            double[] a = mv[v];
            for (int q = 0; q < m.osso[v].length; q++) {
                double w = m.peso[v][q];
                double[] M = pilha[m.osso[v][q]];
                for (int k = 0; k < 12; k++) {
                    a[k] += w * M[k];
                }
            }
        }
        return mv;
    }

    static double[] posar(double[][] mv, double[] p, boolean[] sem) {
        return posar(mv, p, sem, null);
    }

    static double[] posar(double[][] mv, double[] p, boolean[] sem, double[] saida) {
        int n = mv.length;
        double[] out = saida != null && saida.length == 3 * n ? saida : new double[3 * n];
        for (int v = 0; v < n; v++) {
            double x = p[3 * v];
            double y = p[3 * v + 1];
            double z = p[3 * v + 2];
            if (sem[v]) {
                out[3 * v] = x;
                out[3 * v + 1] = y;
                out[3 * v + 2] = z;
                continue;
            }
            double[] M = mv[v];
            for (int i = 0; i < 3; i++) {
                out[3 * v + i] = M[4 * i] * x + M[4 * i + 1] * y + M[4 * i + 2] * z + M[4 * i + 3] * CM;
            }
        }
        return out;
    }

    static final class Perto {
        int tri;
        double u0;
        double u1;
        double u2;
        double d2;
    }

    static void pertoTri(double px, double py, double pz, double[] p, int ia, int ib, int ic, Perto out) {
        double ax = p[3 * ia];
        double ay = p[3 * ia + 1];
        double az = p[3 * ia + 2];
        double bx = p[3 * ib];
        double by = p[3 * ib + 1];
        double bz = p[3 * ib + 2];
        double cx = p[3 * ic];
        double cy = p[3 * ic + 1];
        double cz = p[3 * ic + 2];
        double abx = bx - ax;
        double aby = by - ay;
        double abz = bz - az;
        double acx = cx - ax;
        double acy = cy - ay;
        double acz = cz - az;
        double apx = px - ax;
        double apy = py - ay;
        double apz = pz - az;
        double d1 = abx * apx + aby * apy + abz * apz;
        double d2 = acx * apx + acy * apy + acz * apz;
        double bpx = px - bx;
        double bpy = py - by;
        double bpz = pz - bz;
        double d3 = abx * bpx + aby * bpy + abz * bpz;
        double d4 = acx * bpx + acy * bpy + acz * bpz;
        double cpx = px - cx;
        double cpy = py - cy;
        double cpz = pz - cz;
        double d5 = abx * cpx + aby * cpy + abz * cpz;
        double d6 = acx * cpx + acy * cpy + acz * cpz;
        double va = d3 * d6 - d5 * d4;
        double vb = d5 * d2 - d1 * d6;
        double vc = d1 * d4 - d3 * d2;
        double u0;
        double u1;
        double u2;
        if (d1 <= 0 && d2 <= 0) {
            u0 = 1;
            u1 = 0;
            u2 = 0;
        } else if (d3 >= 0 && d4 <= d3) {
            u0 = 0;
            u1 = 1;
            u2 = 0;
        } else if (d6 >= 0 && d5 <= d6) {
            u0 = 0;
            u1 = 0;
            u2 = 1;
        } else if (vc <= 0 && d1 >= 0 && d3 <= 0) {
            double v = d1 / (d1 - d3);
            u0 = 1 - v;
            u1 = v;
            u2 = 0;
        } else if (vb <= 0 && d2 >= 0 && d6 <= 0) {
            double w = d2 / (d2 - d6);
            u0 = 1 - w;
            u1 = 0;
            u2 = w;
        } else if (va <= 0 && (d4 - d3) >= 0 && (d5 - d6) >= 0) {
            double w = (d4 - d3) / ((d4 - d3) + (d5 - d6));
            u0 = 0;
            u1 = 1 - w;
            u2 = w;
        } else {
            double den = 1.0 / (va + vb + vc);
            double v = vb * den;
            double w = vc * den;
            u0 = 1 - v - w;
            u1 = v;
            u2 = w;
        }
        double qx = u0 * ax + u1 * bx + u2 * cx;
        double qy = u0 * ay + u1 * by + u2 * cy;
        double qz = u0 * az + u1 * bz + u2 * cz;
        out.u0 = u0;
        out.u1 = u1;
        out.u2 = u2;
        out.d2 = (px - qx) * (px - qx) + (py - qy) * (py - qy) + (pz - qz) * (pz - qz);
    }

    static final class Peca {
        final Malha malha;
        final Solda solda;
        final double[] xw;
        final boolean[] sem;
        final int[] mapa;

        Peca(Malha malha, Esqueleto esq) {
            this.malha = malha;
            double[] unidade = new double[malha.p.length];
            for (int k = 0; k < unidade.length; k++) {
                unidade[k] = malha.p[k] / CM;
            }
            solda = new Solda(unidade, malha.f);
            xw = solda.media(malha.p);
            sem = new boolean[malha.n];
            for (int v = 0; v < malha.n; v++) {
                sem[v] = malha.semPeso(v);
            }
            mapa = new int[malha.ossos.length];
            for (int b = 0; b < mapa.length; b++) {
                mapa[b] = esq.osso(malha.ossos[b]);
            }
        }
    }

    static final class Folgas {
        final double[] g;
        final int[] face;
        final double[] t;
        final double[] q;

        Folgas(double[] g, int[] face) {
            this.g = g;
            this.face = face;
            this.t = new double[g.length];
            this.q = new double[g.length];
        }
    }

    static final class Grade {
        double lado;
        final double[] min = new double[3];
        final double[] max = new double[3];
        final int[] tam = new int[3];
        int[] inicio = new int[2];
        int[] lista = new int[64];
        int[] caixa = new int[64];

        Grade() {
        }

        Grade(double[] p, int[] f, double lado) {
            montar(p, f, lado);
        }

        Grade montar(double[] p, int[] f, double lado) {
            this.lado = lado;
            int nf = f.length / 3;
            Arrays.fill(min, Double.POSITIVE_INFINITY);
            Arrays.fill(max, Double.NEGATIVE_INFINITY);
            for (int v = 0; v < p.length / 3; v++) {
                for (int k = 0; k < 3; k++) {
                    min[k] = Math.min(min[k], p[3 * v + k]);
                    max[k] = Math.max(max[k], p[3 * v + k]);
                }
            }
            for (int k = 0; k < 3; k++) {
                tam[k] = Math.max(1, (int) Math.ceil((max[k] - min[k]) / lado) + 1);
            }
            int total = tam[0] * tam[1] * tam[2];
            if (inicio.length < total + 1) {
                inicio = new int[Math.max(total + 1, 2 * inicio.length)];
            }
            Arrays.fill(inicio, 0, total + 1, 0);
            if (caixa.length < 6 * nf) {
                caixa = new int[Math.max(6 * nf, 2 * caixa.length)];
            }
            for (int t = 0; t < nf; t++) {
                caixaDoTri(p, f, t, caixa, 6 * t);
                for (int x = caixa[6 * t]; x <= caixa[6 * t + 3]; x++) {
                    for (int y = caixa[6 * t + 1]; y <= caixa[6 * t + 4]; y++) {
                        for (int z = caixa[6 * t + 2]; z <= caixa[6 * t + 5]; z++) {
                            inicio[(x * tam[1] + y) * tam[2] + z + 1]++;
                        }
                    }
                }
            }
            for (int c = 0; c < total; c++) {
                inicio[c + 1] += inicio[c];
            }
            int n = inicio[total];
            if (lista.length < n) {
                lista = new int[Math.max(n, 2 * lista.length)];
            }
            for (int t = 0; t < nf; t++) {
                for (int x = caixa[6 * t]; x <= caixa[6 * t + 3]; x++) {
                    for (int y = caixa[6 * t + 1]; y <= caixa[6 * t + 4]; y++) {
                        for (int z = caixa[6 * t + 2]; z <= caixa[6 * t + 5]; z++) {
                            lista[inicio[(x * tam[1] + y) * tam[2] + z]++] = t;
                        }
                    }
                }
            }
            for (int c = total; c > 0; c--) {
                inicio[c] = inicio[c - 1];
            }
            inicio[0] = 0;
            return this;
        }

        int celula(double v, int k) {
            int c = (int) Math.floor((v - min[k]) / lado);
            return Math.max(0, Math.min(tam[k] - 1, c));
        }

        boolean fora(double ax, double ay, double az, double bx, double by, double bz) {
            double e = 1e-6;
            return Math.max(ax, bx) < min[0] - e || Math.min(ax, bx) > max[0] + e || Math.max(ay, by) < min[1] - e
                    || Math.min(ay, by) > max[1] + e || Math.max(az, bz) < min[2] - e || Math.min(az, bz) > max[2] + e;
        }

        private void caixaDoTri(double[] p, int[] f, int t, int[] c, int o) {
            for (int k = 0; k < 3; k++) {
                double lo = Double.POSITIVE_INFINITY;
                double hi = Double.NEGATIVE_INFINITY;
                for (int q = 0; q < 3; q++) {
                    double v = p[3 * f[3 * t + q] + k];
                    lo = Math.min(lo, v);
                    hi = Math.max(hi, v);
                }
                c[o + k] = celula(lo, k);
                c[o + 3 + k] = celula(hi, k);
            }
        }
    }

    static final class Rascunho {
        final Grade grade = new Grade();
        int[] marca = new int[64];
        int selo;

        int[] marcas(int n) {
            if (marca.length < n) {
                marca = new int[Math.max(n, 2 * marca.length)];
                selo = 0;
            }
            return marca;
        }

        int selo() {
            if (++selo == Integer.MAX_VALUE) {
                Arrays.fill(marca, 0);
                selo = 1;
            }
            return selo;
        }
    }

    static final ThreadLocal<Rascunho> RASCUNHO = ThreadLocal.withInitial(Rascunho::new);

    static final class Raios {
        final int n;
        final double[] ox;
        final double[] oy;
        final double[] oz;
        final double[] dx;
        final double[] dy;
        final double[] dz;
        final double comp;
        final double lado;
        final double[] min = new double[3];
        final double[] max = new double[3];
        final int[] tam = new int[3];
        final int[] inicio;
        int[] lista;

        Raios(double[] pw, double[] nw, int[] pontos, double dentro, double fora, double lado) {
            n = pontos.length;
            ox = new double[n];
            oy = new double[n];
            oz = new double[n];
            dx = new double[n];
            dy = new double[n];
            dz = new double[n];
            comp = dentro + fora;
            this.lado = lado;
            Arrays.fill(min, Double.POSITIVE_INFINITY);
            Arrays.fill(max, Double.NEGATIVE_INFINITY);
            double passo = lado / 4.0;
            double meia = passo / 2.0 + FOLGA_CAIXA;
            int amostras = (int) Math.ceil(comp / passo);
            for (int i = 0; i < n; i++) {
                int w = pontos[i];
                dx[i] = nw[3 * w];
                dy[i] = nw[3 * w + 1];
                dz[i] = nw[3 * w + 2];
                ox[i] = pw[3 * w] - dentro * dx[i];
                oy[i] = pw[3 * w + 1] - dentro * dy[i];
                oz[i] = pw[3 * w + 2] - dentro * dz[i];
                double ex = ox[i] + comp * dx[i];
                double ey = oy[i] + comp * dy[i];
                double ez = oz[i] + comp * dz[i];
                min[0] = Math.min(min[0], Math.min(ox[i], ex) - meia - FOLGA_CAIXA);
                max[0] = Math.max(max[0], Math.max(ox[i], ex) + meia + FOLGA_CAIXA);
                min[1] = Math.min(min[1], Math.min(oy[i], ey) - meia - FOLGA_CAIXA);
                max[1] = Math.max(max[1], Math.max(oy[i], ey) + meia + FOLGA_CAIXA);
                min[2] = Math.min(min[2], Math.min(oz[i], ez) - meia - FOLGA_CAIXA);
                max[2] = Math.max(max[2], Math.max(oz[i], ez) + meia + FOLGA_CAIXA);
            }
            for (int k = 0; k < 3; k++) {
                if (n == 0) {
                    min[k] = 0.0;
                    max[k] = 0.0;
                }
                tam[k] = Math.max(1, (int) Math.ceil((max[k] - min[k]) / lado) + 1);
            }
            int total = tam[0] * tam[1] * tam[2];
            inicio = new int[total + 1];
            int[] carimbo = new int[total];
            Arrays.fill(carimbo, -1);
            int[] celulas = new int[Math.max(64, 8 * n)];
            int[] doRaio = new int[n + 1];
            int usadas = 0;
            for (int i = 0; i < n; i++) {
                doRaio[i] = usadas;
                for (int q = 0; q <= amostras; q++) {
                    double tt = Math.min(q * passo, comp);
                    double px = ox[i] + tt * dx[i];
                    double py = oy[i] + tt * dy[i];
                    double pz = oz[i] + tt * dz[i];
                    int x0 = celula(px - meia, 0);
                    int x1 = celula(px + meia, 0);
                    int y0 = celula(py - meia, 1);
                    int y1 = celula(py + meia, 1);
                    int z0 = celula(pz - meia, 2);
                    int z1 = celula(pz + meia, 2);
                    for (int x = x0; x <= x1; x++) {
                        for (int y = y0; y <= y1; y++) {
                            for (int z = z0; z <= z1; z++) {
                                int cel = (x * tam[1] + y) * tam[2] + z;
                                if (carimbo[cel] == i) {
                                    continue;
                                }
                                carimbo[cel] = i;
                                inicio[cel + 1]++;
                                if (usadas == celulas.length) {
                                    celulas = Arrays.copyOf(celulas, 2 * celulas.length);
                                }
                                celulas[usadas++] = cel;
                            }
                        }
                    }
                }
            }
            doRaio[n] = usadas;
            for (int q = 0; q < total; q++) {
                inicio[q + 1] += inicio[q];
            }
            int[] pos = Arrays.copyOf(inicio, total);
            int[] lst = new int[inicio[total]];
            for (int i = 0; i < n; i++) {
                for (int a = doRaio[i]; a < doRaio[i + 1]; a++) {
                    lst[pos[celulas[a]]++] = i;
                }
            }
            lista = lst;
        }

        int celula(double v, int k) {
            int c = (int) Math.floor((v - min[k]) / lado);
            return Math.max(0, Math.min(tam[k] - 1, c));
        }

        long bytes() {
            return 8L * 6 * n + 4L * (inicio.length + lista.length) + 64;
        }
    }

    static final double FOLGA_CAIXA = 1e-6;

    static final class Busca {
        double[] melhor = new double[0];
        double[] melhorQ = new double[0];
        int[] face = new int[0];
        int[] marca = new int[0];
        int selo;

        void preparar(int n) {
            if (melhor.length < n) {
                melhor = new double[n];
                melhorQ = new double[n];
                face = new int[n];
                marca = new int[n];
                selo = 0;
            }
            Arrays.fill(melhor, 0, n, -1.0);
            Arrays.fill(melhorQ, 0, n, -1.0);
            Arrays.fill(face, 0, n, -1);
        }

        int selo() {
            if (++selo == Integer.MAX_VALUE) {
                Arrays.fill(marca, 0);
                selo = 1;
            }
            return selo;
        }
    }

    static final ThreadLocal<Busca> BUSCA = ThreadLocal.withInitial(Busca::new);

    static Busca percorrer(Raios r, double[] pc, int[] fc, boolean quantizar) {
        return percorrerLista(r, pc, fc, null, fc.length / 3, BUSCA.get(), quantizar);
    }

    static final ThreadLocal<Busca> BUSCA_MOVIDAS = ThreadLocal.withInitial(Busca::new);
    static final int LIMITE_RAIOS_REFEITOS = 32;
    static final long LIMITE_PARES_REFEITOS = 150000L;
    static final java.util.concurrent.atomic.AtomicLongArray INCREMENTAL = new java.util.concurrent.atomic.AtomicLongArray(5);

    static Busca percorrerLista(Raios r, double[] pc, int[] fc, int[] tris, int ntris, Busca b) {
        return percorrerLista(r, pc, fc, tris, ntris, b, true);
    }

    static Busca percorrerLista(Raios r, double[] pc, int[] fc, int[] tris, int ntris, Busca b, boolean quantizar) {
        b.preparar(r.n);
        double e = FOLGA_CAIXA;
        double meiaDiag = r.lado * Math.sqrt(3.0) / 2.0 + e;
        for (int k = 0; k < ntris; k++) {
            int t = tris == null ? k : tris[k];
            int ia = 3 * fc[3 * t];
            int ib = 3 * fc[3 * t + 1];
            int ic = 3 * fc[3 * t + 2];
            double x0 = Math.min(pc[ia], Math.min(pc[ib], pc[ic])) - e;
            double x1 = Math.max(pc[ia], Math.max(pc[ib], pc[ic])) + e;
            double y0 = Math.min(pc[ia + 1], Math.min(pc[ib + 1], pc[ic + 1])) - e;
            double y1 = Math.max(pc[ia + 1], Math.max(pc[ib + 1], pc[ic + 1])) + e;
            double z0 = Math.min(pc[ia + 2], Math.min(pc[ib + 2], pc[ic + 2])) - e;
            double z1 = Math.max(pc[ia + 2], Math.max(pc[ib + 2], pc[ic + 2])) + e;
            if (x1 < r.min[0] || x0 > r.max[0] || y1 < r.min[1] || y0 > r.max[1] || z1 < r.min[2] || z0 > r.max[2]) {
                continue;
            }
            int cx0 = r.celula(x0, 0);
            int cx1 = r.celula(x1, 0);
            int cy0 = r.celula(y0, 1);
            int cy1 = r.celula(y1, 1);
            int cz0 = r.celula(z0, 2);
            int cz1 = r.celula(z1, 2);
            int selo = b.selo();
            double ax = pc[ia];
            double ay = pc[ia + 1];
            double az = pc[ia + 2];
            double e1x = pc[ib] - ax;
            double e1y = pc[ib + 1] - ay;
            double e1z = pc[ib + 2] - az;
            double e2x = pc[ic] - ax;
            double e2y = pc[ic + 1] - ay;
            double e2z = pc[ic + 2] - az;
            double nx = e1y * e2z - e1z * e2y;
            double ny = e1z * e2x - e1x * e2z;
            double nz = e1x * e2y - e1y * e2x;
            double nn = Math.sqrt(nx * nx + ny * ny + nz * nz);
            boolean laje = nn > 1e-9 && (cx1 > cx0 || cy1 > cy0 || cz1 > cz0);
            double corte = nn > 1e-9 ? 1e-6 * nn : Double.POSITIVE_INFINITY;
            double lim = laje ? meiaDiag * nn : 0.0;
            for (int x = cx0; x <= cx1; x++) {
                double px = r.min[0] + (x + 0.5) * r.lado - ax;
                for (int y = cy0; y <= cy1; y++) {
                    double py = r.min[1] + (y + 0.5) * r.lado - ay;
                    for (int z = cz0; z <= cz1; z++) {
                        if (laje) {
                            double pz = r.min[2] + (z + 0.5) * r.lado - az;
                            if (Math.abs(nx * px + ny * py + nz * pz) > lim) {
                                continue;
                            }
                        }
                        int cel = (x * r.tam[1] + y) * r.tam[2] + z;
                        for (int a = r.inicio[cel]; a < r.inicio[cel + 1]; a++) {
                            int i = r.lista[a];
                            if (b.marca[i] == selo) {
                                continue;
                            }
                            b.marca[i] = selo;
                            double s0 = nx * (r.ox[i] - ax) + ny * (r.oy[i] - ay) + nz * (r.oz[i] - az);
                            double s1 = s0 + r.comp * (nx * r.dx[i] + ny * r.dy[i] + nz * r.dz[i]);
                            if (s0 > corte && s1 > corte || s0 < -corte && s1 < -corte) {
                                continue;
                            }
                            double tt = raioPre(r.ox[i], r.oy[i], r.oz[i], r.dx[i], r.dy[i], r.dz[i], ax, ay, az, e1x, e1y, e1z, e2x, e2y, e2z, r.comp);
                            if (!(tt >= 0)) {
                                continue;
                            }
                            if (!quantizar) {
                                if (tt > b.melhor[i]) {
                                    b.melhor[i] = tt;
                                    b.face[i] = t;
                                }
                                continue;
                            }
                            double tq = Math.rint(tt * QUANTO);
                            if (tq > b.melhorQ[i] || tq == b.melhorQ[i] && t < b.face[i]) {
                                b.melhor[i] = tt;
                                b.melhorQ[i] = tq;
                                b.face[i] = t;
                            }
                        }
                    }
                }
            }
        }
        return b;
    }

    static void raioInteiro(Raios r, double[] pc, int[] fc, int i, double[] melhor) {
        raioInteiro(r, pc, fc, i, melhor, true);
    }

    static void raioInteiro(Raios r, double[] pc, int[] fc, int i, double[] melhor, boolean quantizar) {
        int nf = fc.length / 3;
        double bm = -1.0;
        double bq = -1.0;
        int bf = -1;
        double ox = r.ox[i];
        double oy = r.oy[i];
        double oz = r.oz[i];
        double ex = ox + r.comp * r.dx[i];
        double ey = oy + r.comp * r.dy[i];
        double ez = oz + r.comp * r.dz[i];
        double lx = Math.min(ox, ex) - FOLGA_CAIXA;
        double hx = Math.max(ox, ex) + FOLGA_CAIXA;
        double ly = Math.min(oy, ey) - FOLGA_CAIXA;
        double hy = Math.max(oy, ey) + FOLGA_CAIXA;
        double lz = Math.min(oz, ez) - FOLGA_CAIXA;
        double hz = Math.max(oz, ez) + FOLGA_CAIXA;
        for (int t = 0; t < nf; t++) {
            int ia = 3 * fc[3 * t];
            int ib = 3 * fc[3 * t + 1];
            int ic = 3 * fc[3 * t + 2];
            if (Math.max(pc[ia], Math.max(pc[ib], pc[ic])) < lx || Math.min(pc[ia], Math.min(pc[ib], pc[ic])) > hx
                    || Math.max(pc[ia + 1], Math.max(pc[ib + 1], pc[ic + 1])) < ly || Math.min(pc[ia + 1], Math.min(pc[ib + 1], pc[ic + 1])) > hy
                    || Math.max(pc[ia + 2], Math.max(pc[ib + 2], pc[ic + 2])) < lz || Math.min(pc[ia + 2], Math.min(pc[ib + 2], pc[ic + 2])) > hz) {
                continue;
            }
            double tt = raio(ox, oy, oz, r.dx[i], r.dy[i], r.dz[i], pc, fc, t, r.comp);
            if (!(tt >= 0)) {
                continue;
            }
            if (!quantizar) {
                if (tt > bm) {
                    bm = tt;
                    bf = t;
                }
                continue;
            }
            double tq = Math.rint(tt * QUANTO);
            if (tq > bq || tq == bq && t < bf) {
                bm = tt;
                bq = tq;
                bf = t;
            }
        }
        melhor[0] = bm;
        melhor[1] = bq;
        melhor[2] = bf;
    }

    static Prova provaIncremental(Peca pc, Nivel nv, Prova base, double[] cand, Folgas[] ref, double[][][] afins, Prova saida, double acima,
                                  double ateh) {
        return provaIncremental(pc, nv, base, cand, ref, afins, saida, acima, ateh, null);
    }

    static Prova provaIncremental(Peca pc, Nivel nv, Prova base, double[] cand, Folgas[] ref, double[][][] afins, Prova saida, double acima,
                                  double ateh, int[] poses) {
        Prova out = saida != null ? saida : new Prova(nv.nivel.length);
        out.cortada = false;
        Corpo c = nv.corpo;
        int[] f = pc.malha.f;
        int nt = f.length / 3;
        int n = pc.malha.n;
        double[] v1 = comDw(pc, cand, out.v);
        boolean[] movido = new boolean[n];
        for (int v = 0; v < n; v++) {
            movido[v] = v1[3 * v] != base.v[3 * v] || v1[3 * v + 1] != base.v[3 * v + 1] || v1[3 * v + 2] != base.v[3 * v + 2];
        }
        boolean[] triMov = new boolean[nt];
        int[] tris = new int[nt];
        int ntris = 0;
        for (int t = 0; t < nt; t++) {
            if (movido[f[3 * t]] || movido[f[3 * t + 1]] || movido[f[3 * t + 2]]) {
                triMov[t] = true;
                tris[ntris++] = t;
            }
        }
        INCREMENTAL.incrementAndGet(0);
        INCREMENTAL.addAndGet(4, ntris);
        out.v = v1;
        out.mv = afins;
        out.nota = 0.0;
        int nz = c.zona.length;
        double[] p = new double[v1.length];
        int[] refazer = new int[nz];
        double[] um = new double[3];
        int npi = poses == null ? nv.nivel.length : poses.length;
        for (int qp = 0; qp < npi; qp++) {
            int pose = poses == null ? qp : poses[qp];
            posar(afins[pose], v1, pc.sem, p);
            Folgas fb = base.f[pose];
            Folgas fo = out.f[pose] != null ? out.f[pose] : new Folgas(new double[nz], new int[nz]);
            Raios me = nv.nivel[pose].raios();
            Busca bm = percorrerLista(me, p, f, tris, ntris, BUSCA_MOVIDAS.get(), true);
            int nr = 0;
            for (int i = 0; i < nz; i++) {
                int bf = fb.face[i];
                double bq = fb.q[i];
                if (bf >= 0 && triMov[bf]) {
                    if (bm.face[i] >= 0 && bm.melhorQ[i] > bq) {
                        fo.t[i] = bm.melhor[i];
                        fo.q[i] = bm.melhorQ[i];
                        fo.face[i] = bm.face[i];
                    } else {
                        refazer[nr++] = i;
                    }
                } else if (bm.face[i] >= 0 && (bf < 0 || bm.melhorQ[i] > bq || bm.melhorQ[i] == bq && bm.face[i] < bf)) {
                    fo.t[i] = bm.melhor[i];
                    fo.q[i] = bm.melhorQ[i];
                    fo.face[i] = bm.face[i];
                } else {
                    fo.t[i] = fb.t[i];
                    fo.q[i] = fb.q[i];
                    fo.face[i] = bf;
                }
            }
            if ((long) nr * nt > LIMITE_PARES_REFEITOS) {
                Busca bt = percorrer(me, p, f, true);
                for (int k = 0; k < nr; k++) {
                    int i = refazer[k];
                    fo.t[i] = bt.melhor[i];
                    fo.q[i] = bt.melhorQ[i];
                    fo.face[i] = bt.face[i];
                }
            } else {
                for (int k = 0; k < nr; k++) {
                    int i = refazer[k];
                    raioInteiro(me, p, f, i, um, true);
                    fo.t[i] = um[0];
                    fo.q[i] = um[1];
                    fo.face[i] = (int) um[2];
                }
            }
            INCREMENTAL.addAndGet(3, nr);
            for (int i = 0; i < nz; i++) {
                fo.g[i] = fo.face[i] >= 0 ? fo.t[i] - DENTRO : Double.NaN;
                if (pior(fo.g[i], ref[pose].g[i])) {
                    out.nota += c.area[c.zona[i]];
                }
            }
            out.f[pose] = fo;
            if (out.nota > acima || out.nota >= ateh) {
                out.cortada = true;
                return out;
            }
        }
        return out;
    }

    static Folgas folgasPorRaios(Corpo c, Pose pose, double[] pc, int[] fc, Folgas saida) {
        int nz = c.zona.length;
        Folgas out = saida != null ? saida : new Folgas(new double[nz], new int[nz]);
        Busca b = percorrer(pose.raios(), pc, fc, true);
        for (int i = 0; i < nz; i++) {
            out.g[i] = b.melhor[i] >= 0 ? b.melhor[i] - DENTRO : Double.NaN;
            out.face[i] = b.face[i];
            out.t[i] = b.melhor[i];
            out.q[i] = b.melhorQ[i];
        }
        return out;
    }

    static Folgas folgas(Corpo c, Pose pose, double[] pc, int[] fc) {
        return folgas(c, pose, pc, fc, null);
    }

    static Folgas folgas(Corpo c, Pose pose, double[] pc, int[] fc, Folgas saida) {
        int nz = c.zona.length;
        if (pose.temRaios()) {
            return folgasPorRaios(c, pose, pc, fc, saida);
        }
        Folgas out = saida != null ? saida : new Folgas(new double[nz], new int[nz]);
        double[] g = out.g;
        int[] face = out.face;
        double comp = DENTRO + FORA;
        Rascunho r = RASCUNHO.get();
        Grade grade = r.grade.montar(pc, fc, 4.0);
        int[] marca = r.marcas(fc.length / 3);
        for (int i = 0; i < nz; i++) {
            int w = c.zona[i];
            double nx = pose.nw[3 * w];
            double ny = pose.nw[3 * w + 1];
            double nz2 = pose.nw[3 * w + 2];
            double ox = pose.pw[3 * w] - DENTRO * nx;
            double oy = pose.pw[3 * w + 1] - DENTRO * ny;
            double oz = pose.pw[3 * w + 2] - DENTRO * nz2;
            double ex = ox + comp * nx;
            double ey = oy + comp * ny;
            double ez = oz + comp * nz2;
            if (grade.fora(ox, oy, oz, ex, ey, ez)) {
                g[i] = Double.NaN;
                face[i] = -1;
                out.t[i] = -1.0;
                out.q[i] = -1.0;
                continue;
            }
            int x0 = grade.celula(Math.min(ox, ex), 0);
            int x1 = grade.celula(Math.max(ox, ex), 0);
            int y0 = grade.celula(Math.min(oy, ey), 1);
            int y1 = grade.celula(Math.max(oy, ey), 1);
            int z0 = grade.celula(Math.min(oz, ez), 2);
            int z1 = grade.celula(Math.max(oz, ez), 2);
            int selo = r.selo();
            double melhor = -1.0;
            double melhorQ = -1.0;
            int mf = -1;
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) {
                        int cel = (x * grade.tam[1] + y) * grade.tam[2] + z;
                        for (int j = grade.inicio[cel]; j < grade.inicio[cel + 1]; j++) {
                            int t = grade.lista[j];
                            if (marca[t] == selo) {
                                continue;
                            }
                            marca[t] = selo;
                            double tt = raio(ox, oy, oz, nx, ny, nz2, pc, fc, t, comp);
                            double tq = Math.rint(tt * QUANTO);
                            if (tt >= 0 && (tq > melhorQ || tq == melhorQ && t < mf)) {
                                melhor = tt;
                                melhorQ = tq;
                                mf = t;
                            }
                        }
                    }
                }
            }
            g[i] = melhor >= 0 ? melhor - DENTRO : Double.NaN;
            face[i] = mf;
            out.t[i] = melhor;
            out.q[i] = melhorQ;
        }
        return out;
    }

    static double raioPre(double ox, double oy, double oz, double dx, double dy, double dz, double ax, double ay, double az, double e1x,
                          double e1y, double e1z, double e2x, double e2y, double e2z, double comp) {
        double px = dy * e2z - dz * e2y;
        double py = dz * e2x - dx * e2z;
        double pz = dx * e2y - dy * e2x;
        double det = px * e1x + py * e1y + pz * e1z;
        if (!(Math.abs(det) > 1e-9)) {
            return -1.0;
        }
        double inv = 1.0 / det;
        double sx = ox - ax;
        double sy = oy - ay;
        double sz = oz - az;
        double u = (sx * px + sy * py + sz * pz) * inv;
        double qx = sy * e1z - sz * e1y;
        double qy = sz * e1x - sx * e1z;
        double qz = sx * e1y - sy * e1x;
        double v = (dx * qx + dy * qy + dz * qz) * inv;
        double tt = (qx * e2x + qy * e2y + qz * e2z) * inv;
        if (u >= 0 && v >= 0 && u + v <= 1 && tt >= 0 && tt <= comp) {
            return tt;
        }
        return -1.0;
    }

    static double raio(double ox, double oy, double oz, double dx, double dy, double dz, double[] p, int[] f, int t, double comp) {
        int ia = f[3 * t];
        int ib = f[3 * t + 1];
        int ic = f[3 * t + 2];
        double ax = p[3 * ia];
        double ay = p[3 * ia + 1];
        double az = p[3 * ia + 2];
        double e1x = p[3 * ib] - ax;
        double e1y = p[3 * ib + 1] - ay;
        double e1z = p[3 * ib + 2] - az;
        double e2x = p[3 * ic] - ax;
        double e2y = p[3 * ic + 1] - ay;
        double e2z = p[3 * ic + 2] - az;
        double px = dy * e2z - dz * e2y;
        double py = dz * e2x - dx * e2z;
        double pz = dx * e2y - dy * e2x;
        double det = px * e1x + py * e1y + pz * e1z;
        if (!(Math.abs(det) > 1e-9)) {
            return -1.0;
        }
        double inv = 1.0 / det;
        double sx = ox - ax;
        double sy = oy - ay;
        double sz = oz - az;
        double u = (sx * px + sy * py + sz * pz) * inv;
        double qx = sy * e1z - sz * e1y;
        double qy = sz * e1x - sx * e1z;
        double qz = sx * e1y - sy * e1x;
        double v = (dx * qx + dy * qy + dz * qz) * inv;
        double tt = (qx * e2x + qy * e2y + qz * e2z) * inv;
        if (u >= 0 && v >= 0 && u + v <= 1 && tt >= 0 && tt <= comp) {
            return tt;
        }
        return -1.0;
    }

    static boolean pior(double g, double g0) {
        if (Double.isNaN(g)) {
            return false;
        }
        if (Double.isNaN(g0)) {
            return g < FURA && g >= -REGUA;
        }
        return g < FURA && !(g0 < FURA && g >= g0 + FURA);
    }

    static double alvo(double g, double g0) {
        if (Double.isNaN(g0)) {
            return !Double.isNaN(g) && g >= -REGUA ? MARGEM : Double.NaN;
        }
        return g0 < FURA ? g0 : Math.min(g0 + MARGEM, ALVO);
    }

    static final class Prova {
        double nota;
        boolean cortada;
        final Folgas[] f;
        double[][][] mv;
        double[] v;

        Prova(int poses) {
            f = new Folgas[poses];
            mv = new double[poses][][];
        }
    }

    static java.util.List<double[][]> sinteticas(Esqueleto e, double kg, double forca, boolean mulher) {
        java.util.List<double[][]> out = new java.util.ArrayList<>();
        for (int pose = 0; pose < POSES; pose++) {
            out.add(matrizes(e, pose, kg, forca, mulher));
        }
        return out;
    }

    static double[][] afimPeca(Peca pc, Esqueleto e, double[][] s) {
        return afimPeca(pc, e, s, null);
    }

    static double[][] afimPeca(Peca pc, Esqueleto e, double[][] s, double[][] saida) {
        Malha m = pc.malha;
        double[][] pilha = new double[m.ossos.length][];
        for (int b = 0; b < m.ossos.length; b++) {
            pilha[b] = matrizDoOsso(e, s, m.ossos[b]);
        }
        double[][] mv = saida != null ? saida : new double[m.n][12];
        for (int v = 0; v < m.n; v++) {
            double[] a = mv[v];
            if (saida != null) {
                Arrays.fill(a, 0.0);
            }
            for (int q = 0; q < m.osso[v].length; q++) {
                double w = m.peso[v][q];
                double[] M = pilha[m.osso[v][q]];
                for (int k = 0; k < 12; k++) {
                    a[k] += w * M[k];
                }
            }
        }
        return mv;
    }

    static double[] comDw(Peca pc, double[] dw) {
        return comDw(pc, dw, null);
    }

    static double[] comDw(Peca pc, double[] dw, double[] saida) {
        double[] v = saida != null && saida.length == pc.malha.p.length ? saida : new double[pc.malha.p.length];
        System.arraycopy(pc.malha.p, 0, v, 0, v.length);
        for (int i = 0; i < pc.malha.n; i++) {
            int w = pc.solda.de[i];
            v[3 * i] += dw[3 * w];
            v[3 * i + 1] += dw[3 * w + 1];
            v[3 * i + 2] += dw[3 * w + 2];
        }
        return v;
    }

    static Prova prova(Peca pc, Nivel nv, double[] dw, Folgas[] ref) {
        return prova(pc, nv, dw, ref, afins(pc, nv), null);
    }

    static double[][][] afins(Peca pc, Nivel nv) {
        return afins(pc, nv, null);
    }

    static double[][][] afins(Peca pc, Nivel nv, int[] poses) {
        double[][][] mv = new double[nv.nivel.length][][];
        int npa = poses == null ? mv.length : poses.length;
        for (int qp = 0; qp < npa; qp++) {
            int pose = poses == null ? qp : poses[qp];
            mv[pose] = afimPeca(pc, nv.corpo.esq, nv.nivel[pose].s);
        }
        return mv;
    }

    static Prova prova(Peca pc, Nivel nv, double[] dw, Folgas[] ref, double[][][] afins, Prova saida) {
        return prova(pc, nv, dw, ref, afins, saida, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);
    }

    static Prova prova(Peca pc, Nivel nv, double[] dw, Folgas[] ref, double[][][] afins, Prova saida, double acima, double ateh) {
        return prova(pc, nv, dw, ref, afins, saida, acima, ateh, null);
    }

    static Prova prova(Peca pc, Nivel nv, double[] dw, Folgas[] ref, double[][][] afins, Prova saida, double acima, double ateh, int[] poses) {
        Prova out = saida != null ? saida : new Prova(nv.nivel.length);
        out.nota = 0.0;
        out.cortada = false;
        out.mv = afins;
        out.v = comDw(pc, dw, out.v);
        double[] v = out.v;
        Corpo c = nv.corpo;
        double[] p = new double[v.length];
        int npp = poses == null ? nv.nivel.length : poses.length;
        for (int qp = 0; qp < npp; qp++) {
            int pose = poses == null ? qp : poses[qp];
            posar(afins[pose], v, pc.sem, p);
            Folgas f = folgas(c, nv.nivel[pose], p, pc.malha.f, out.f[pose]);
            for (int i = 0; i < c.zona.length; i++) {
                if (pior(f.g[i], ref[pose].g[i])) {
                    out.nota += c.area[c.zona[i]];
                }
            }
            out.f[pose] = f;
            if (out.nota > acima || out.nota >= ateh) {
                out.cortada = true;
                return out;
            }
        }
        return out;
    }

    static Folgas[] referencia(Peca pc, Nivel nv) {
        return referencia(pc, nv, null);
    }

    static Folgas[] referencia(Peca pc, Nivel nv, int[] poses) {
        Folgas[] ref = new Folgas[nv.normal.length];
        Corpo c = nv.corpo;
        double[][] mv = new double[pc.malha.n][12];
        double[] p = new double[pc.malha.p.length];
        int npr = poses == null ? nv.normal.length : poses.length;
        for (int qp = 0; qp < npr; qp++) {
            int pose = poses == null ? qp : poses[qp];
            afimPeca(pc, c.esq, nv.normal[pose].s, mv);
            posar(mv, pc.malha.p, pc.sem, p);
            ref[pose] = folgas(c, nv.normal[pose], p, pc.malha.f);
        }
        return ref;
    }

    static double[] inversa3(double[] m, boolean sem) {
        double a = m[0];
        double b = m[1];
        double c = m[2];
        double d = m[4];
        double e = m[5];
        double f = m[6];
        double g = m[8];
        double h = m[9];
        double i = m[10];
        double det = a * (e * i - f * h) - b * (d * i - f * g) + c * (d * h - e * g);
        if (sem || Math.abs(det) < 1e-6) {
            return new double[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
        }
        double inv = 1.0 / det;
        return new double[]{(e * i - f * h) * inv, (c * h - b * i) * inv, (b * f - c * e) * inv,
                (f * g - d * i) * inv, (a * i - c * g) * inv, (c * d - a * f) * inv,
                (d * h - e * g) * inv, (b * g - a * h) * inv, (a * e - b * d) * inv};
    }

    static double[] empurroes(Peca pc, Nivel nv, Prova pr, Folgas[] ref) {
        return empurroes(pc, nv, pr, ref, null, null);
    }

    static double[] empurroes(Peca pc, Nivel nv, Prova pr, Folgas[] ref, int[] poses, int[] quem) {
        Corpo c = nv.corpo;
        int ns = pc.solda.n;
        double[] emp = new double[3 * ns];
        double[] tam = new double[ns];
        Arrays.fill(tam, -1.0);
        boolean algum = false;
        int[] f = pc.malha.f;
        double[][] cache = new double[pc.malha.n][];
        int[] sel = new int[c.zona.length];
        double[] falta = new double[c.zona.length];
        if (quem != null) {
            Arrays.fill(quem, -1);
        }
        int npe = poses == null ? pr.f.length : poses.length;
        for (int qp = 0; qp < npe; qp++) {
            int pose = poses == null ? qp : poses[qp];
            Folgas fo = pr.f[pose];
            double[] nw = nv.nivel[pose].nw;
            Arrays.fill(cache, null);
            int nsel = 0;
            for (int i = 0; i < c.zona.length; i++) {
                double g = fo.g[i];
                double a = alvo(g, ref[pose].g[i]);
                double x = Double.isNaN(a) || Double.isNaN(g) ? 0.0 : a - g;
                if (x > 1e-6) {
                    sel[nsel++] = i;
                    falta[i] = x;
                }
            }
            for (int k = 0; k < 3; k++) {
                for (int q = 0; q < nsel; q++) {
                    int i = sel[q];
                    int w = c.zona[i];
                    double dx = falta[i] * nw[3 * w];
                    double dy = falta[i] * nw[3 * w + 1];
                    double dz = falta[i] * nw[3 * w + 2];
                    int v = f[3 * fo.face[i] + k];
                    if (cache[v] == null) {
                        double[] M = pr.mv[pose][v];
                        cache[v] = inversa3(new double[]{M[0], M[1], M[2], 0, M[4], M[5], M[6], 0, M[8], M[9], M[10]}, pc.sem[v]);
                    }
                    double[] A = cache[v];
                    double rx = A[0] * dx + A[1] * dy + A[2] * dz;
                    double ry = A[3] * dx + A[4] * dy + A[5] * dz;
                    double rz = A[6] * dx + A[7] * dy + A[8] * dz;
                    double L = Math.rint(Math.sqrt(rx * rx + ry * ry + rz * rz) * QUANTO);
                    int sw = pc.solda.de[v];
                    if (L > tam[sw]) {
                        tam[sw] = L;
                        emp[3 * sw] = rx;
                        emp[3 * sw + 1] = ry;
                        emp[3 * sw + 2] = rz;
                        if (quem != null) {
                            quem[sw] = pose;
                        }
                    }
                    algum = true;
                }
            }
        }
        return algum ? emp : null;
    }

    static int viradas(Peca pc, double[] dw, boolean[] marca) {
        int[] fw = pc.solda.fw;
        double[] x = pc.xw;
        int nv = 0;
        for (int t = 0; t < fw.length / 3; t++) {
            int a = fw[3 * t];
            int b = fw[3 * t + 1];
            int c = fw[3 * t + 2];
            double[] n0 = cruz(x[3 * b] - x[3 * a], x[3 * b + 1] - x[3 * a + 1], x[3 * b + 2] - x[3 * a + 2],
                    x[3 * c] - x[3 * a], x[3 * c + 1] - x[3 * a + 1], x[3 * c + 2] - x[3 * a + 2]);
            double ax = x[3 * a] + dw[3 * a];
            double ay = x[3 * a + 1] + dw[3 * a + 1];
            double az = x[3 * a + 2] + dw[3 * a + 2];
            double[] n1 = cruz(x[3 * b] + dw[3 * b] - ax, x[3 * b + 1] + dw[3 * b + 1] - ay, x[3 * b + 2] + dw[3 * b + 2] - az,
                    x[3 * c] + dw[3 * c] - ax, x[3 * c + 1] + dw[3 * c + 1] - ay, x[3 * c + 2] + dw[3 * c + 2] - az);
            if (n0[0] * n1[0] + n0[1] * n1[1] + n0[2] * n1[2] < 0) {
                nv++;
                if (marca != null) {
                    marca[a] = true;
                    marca[b] = true;
                    marca[c] = true;
                }
            }
        }
        return nv;
    }

    static double[] desembaracar(Peca pc, double[] dw) {
        int ns = pc.solda.n;
        int[] ar = pc.solda.arestas;
        double[] grau = new double[ns];
        for (int k = 0; k < ar.length; k++) {
            grau[ar[k]] += 1.0;
        }
        for (int w = 0; w < ns; w++) {
            grau[w] = Math.max(grau[w], 1.0);
        }
        for (int volta = 0; volta < 18; volta++) {
            boolean[] marca = new boolean[ns];
            if (viradas(pc, dw, marca) == 0) {
                return dw;
            }
            double[] novo = dw.clone();
            if (volta < 10) {
                double[] soma = new double[3 * ns];
                for (int k = 0; k < ar.length / 2; k++) {
                    int i = ar[2 * k];
                    int j = ar[2 * k + 1];
                    soma[3 * i] += dw[3 * j];
                    soma[3 * i + 1] += dw[3 * j + 1];
                    soma[3 * i + 2] += dw[3 * j + 2];
                }
                for (int k = 0; k < ar.length / 2; k++) {
                    int i = ar[2 * k];
                    int j = ar[2 * k + 1];
                    soma[3 * j] += dw[3 * i];
                    soma[3 * j + 1] += dw[3 * i + 1];
                    soma[3 * j + 2] += dw[3 * i + 2];
                }
                for (int w = 0; w < ns; w++) {
                    if (marca[w]) {
                        for (int q = 0; q < 3; q++) {
                            novo[3 * w + q] = 0.5 * (dw[3 * w + q] + soma[3 * w + q] / grau[w]);
                        }
                    }
                }
            } else {
                for (int w = 0; w < ns; w++) {
                    if (marca[w]) {
                        for (int q = 0; q < 3; q++) {
                            novo[3 * w + q] = 0.5 * dw[3 * w + q];
                        }
                    }
                }
            }
            dw = novo;
        }
        return dw;
    }

    static double[] prender(Peca pc, double[] ant, double[] dw) {
        int ns = pc.solda.n;
        for (int volta = 0; volta < 8; volta++) {
            boolean[] marca = new boolean[ns];
            if (viradas(pc, dw, marca) == 0) {
                break;
            }
            double[] novo = dw.clone();
            for (int w = 0; w < ns; w++) {
                if (marca[w]) {
                    novo[3 * w] = ant[3 * w];
                    novo[3 * w + 1] = ant[3 * w + 1];
                    novo[3 * w + 2] = ant[3 * w + 2];
                }
            }
            dw = novo;
        }
        return dw;
    }

    static double[] campo(Peca pc, Nivel nv) {
        Corpo c = nv.corpo;
        Malha mn = c.normal;
        int ns = pc.solda.n;
        double[] xw = pc.xw;
        double[] nw = normais(xw, pc.solda.fw, ns);
        int nb = mn.ossos.length;
        boolean[][] ossos = new boolean[ns][nb];
        Map<String, Integer> col = new HashMap<>();
        for (int b = 0; b < nb; b++) {
            col.putIfAbsent(mn.ossos[b], b);
        }
        Malha m = pc.malha;
        for (int v = 0; v < m.n; v++) {
            for (int q = 0; q < m.osso[v].length; q++) {
                Integer b = col.get(m.ossos[m.osso[v][q]]);
                if (b != null && m.peso[v][q] > PESO_OSSO) {
                    ossos[pc.solda.de[v]][b] = true;
                }
            }
        }
        int ntri = mn.f.length / 3;
        int k = Math.min(K_TRI, ntri);
        double[] dw = new double[3 * ns];
        double[] dist = new double[ntri];
        Perto pt = new Perto();
        for (int w = 0; w < ns; w++) {
            double x = xw[3 * w];
            double y = xw[3 * w + 1];
            double z = xw[3 * w + 2];
            for (int t = 0; t < ntri; t++) {
                double ex = c.cen[3 * t] - x;
                double ey = c.cen[3 * t + 1] - y;
                double ez = c.cen[3 * t + 2] - z;
                dist[t] = ex * ex + ey * ey + ez * ez;
            }
            int[] cand = menores(dist, k);
            double[] bd = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
            int[] bt = new int[4];
            double[][] bu = new double[4][3];
            for (int j = 0; j < k; j++) {
                int t = cand[j];
                pertoTri(x, y, z, mn.p, mn.f[3 * t], mn.f[3 * t + 1], mn.f[3 * t + 2], pt);
                boolean lado = c.nf[3 * t] * nw[3 * w] + c.nf[3 * t + 1] * nw[3 * w + 1] + c.nf[3 * t + 2] * nw[3 * w + 2] > 0;
                boolean osso = false;
                for (int b = 0; b < nb && !osso; b++) {
                    osso = c.ossoTri[t][b] && ossos[w][b];
                }
                boolean[] ok = {osso && lado, osso, lado, true};
                for (int cl = 0; cl < 4; cl++) {
                    if (ok[cl] && pt.d2 < bd[cl]) {
                        bd[cl] = pt.d2;
                        bt[cl] = t;
                        bu[cl][0] = pt.u0;
                        bu[cl][1] = pt.u1;
                        bu[cl][2] = pt.u2;
                    }
                }
            }
            int cl = 0;
            while (cl < 3 && Double.isInfinite(bd[cl])) {
                cl++;
            }
            int t = bt[cl];
            for (int q = 0; q < 3; q++) {
                double s = 0.0;
                for (int kk = 0; kk < 3; kk++) {
                    s += bu[cl][kk] * nv.d[3 * mn.f[3 * t + kk] + q];
                }
                dw[3 * w + q] = s;
            }
        }
        return desembaracar(pc, dw);
    }

    private static int[] menores(double[] dist, int k) {
        int n = dist.length;
        int[] melhor = new int[k];
        double[] valor = new double[k];
        int cheio = 0;
        for (int t = 0; t < n; t++) {
            double d = dist[t];
            if (cheio < k) {
                int pos = cheio++;
                while (pos > 0 && (valor[pos - 1] > d || valor[pos - 1] == d && melhor[pos - 1] > t)) {
                    valor[pos] = valor[pos - 1];
                    melhor[pos] = melhor[pos - 1];
                    pos--;
                }
                valor[pos] = d;
                melhor[pos] = t;
            } else if (d < valor[k - 1]) {
                int pos = k - 1;
                while (pos > 0 && (valor[pos - 1] > d || valor[pos - 1] == d && melhor[pos - 1] > t)) {
                    valor[pos] = valor[pos - 1];
                    melhor[pos] = melhor[pos - 1];
                    pos--;
                }
                valor[pos] = d;
                melhor[pos] = t;
            }
        }
        int[] saida = Arrays.copyOf(melhor, cheio);
        Arrays.sort(saida);
        return saida;
    }

    static final class Conserto {
        final double[] dw;
        final double[] notas;
        final int[] fatores;
        final long poses;

        Conserto(double[] dw, double[] notas, int[] fatores, long poses) {
            this.dw = dw;
            this.notas = notas;
            this.fatores = fatores;
            this.poses = poses;
        }
    }

    static Conserto conserto(Peca pc, Nivel nv, double[] dw, Folgas[] ref) {
        return conserto(pc, nv, dw, ref, afins(pc, nv));
    }

    static Conserto conserto(Peca pc, Nivel nv, double[] dw, Folgas[] ref, double[][][] afins) {
        Prova[] buf = {new Prova(nv.nivel.length), new Prova(nv.nivel.length), new Prova(nv.nivel.length)};
        Prova pr = prova(pc, nv, dw, ref, afins, buf[0]);
        double nota = pr.nota;
        double[] notas = new double[VOLTAS + 1];
        int nn = 0;
        notas[nn++] = nota;
        int[] escolhidos = new int[VOLTAS];
        long vencedoras = 0L;
        int[] quem = new int[pc.solda.n];
        for (int volta = 0; volta < VOLTAS; volta++) {
            double[] emp = empurroes(pc, nv, pr, ref, null, quem);
            if (emp == null) {
                break;
            }
            double melhorNota = 0.0;
            double[] melhorDw = null;
            Prova melhorPr = null;
            int melhorFator = -1;
            for (int fi = 0; fi < FATORES.length; fi++) {
                double fator = FATORES[fi];
                double[] cand = new double[dw.length];
                for (int q = 0; q < dw.length; q++) {
                    cand[q] = dw[q] + fator * emp[q];
                }
                cand = prender(pc, dw, desembaracar(pc, cand));
                Prova livre = buf[0] != pr && buf[0] != melhorPr ? buf[0] : buf[1] != pr && buf[1] != melhorPr ? buf[1] : buf[2];
                Prova p2 = provaIncremental(pc, nv, pr, cand, ref, afins, livre, nota + 1e-9, melhorDw == null ? Double.POSITIVE_INFINITY
                        : melhorNota - 1e-9);
                if (!p2.cortada && p2.nota <= nota + 1e-9 && (melhorDw == null || p2.nota < melhorNota - 1e-9)) {
                    melhorNota = p2.nota;
                    melhorDw = cand;
                    melhorPr = p2;
                    melhorFator = fi;
                }
            }
            if (melhorDw == null) {
                break;
            }
            nota = melhorNota;
            dw = melhorDw;
            pr = melhorPr;
            escolhidos[nn - 1] = melhorFator;
            for (int qv : quem) {
                if (qv >= 0) {
                    vencedoras |= qv < 64 ? 1L << qv : -1L;
                }
            }
            notas[nn++] = nota;
        }
        return new Conserto(dw, Arrays.copyOf(notas, nn), Arrays.copyOf(escolhidos, nn - 1), vencedoras);
    }

    static int[] posesDaMascara(long mascara, int np) {
        if (np > 63 || mascara == -1L || (mascara >>> np) != 0L) {
            return null;
        }
        long m = mascara;
        int[] lista = new int[Long.bitCount(m)];
        int k = 0;
        for (int pose = 0; pose < np; pose++) {
            if ((m >>> pose & 1L) != 0L) {
                lista[k++] = pose;
            }
        }
        return lista;
    }

    static Resultado ajustarConhecida(Nivel nv, Malha malha, int degrau, int[] fatores, long poses) {
        double[] semRegua = {Double.NaN, Double.NaN, Double.NaN};
        if (nv.neutro()) {
            return new Resultado(malha.p.clone(), ORIGINAL, 0.0, 0.0, new double[0], new double[]{0.0, Double.NaN, Double.NaN});
        }
        if (degrau == 2) {
            return new Resultado(malha.p.clone(), ORIGINAL, Double.NaN, 0.0, new double[0], semRegua);
        }
        if (degrau != 0 && degrau != 1 || degrau == 1 && fatores.length > 0) {
            return null;
        }
        Peca pc = new Peca(malha, nv.corpo.esq);
        double[] dw = campo(pc, nv);
        if (degrau == 0 && fatores.length > 0) {
            int[] lista = posesDaMascara(poses, nv.nivel.length);
            if (lista == null || lista.length == 0) {
                return null;
            }
            Folgas[] ref = referencia(pc, nv, lista);
            double[][][] af = afins(pc, nv, lista);
            Prova pr = prova(pc, nv, dw, ref, af, null, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, lista);
            Prova livre = new Prova(nv.nivel.length);
            for (int s = 0; s < fatores.length; s++) {
                if (fatores[s] < 0 || fatores[s] >= FATORES.length) {
                    return null;
                }
                double[] emp = empurroes(pc, nv, pr, ref, lista, null);
                if (emp == null) {
                    return null;
                }
                double fator = FATORES[fatores[s]];
                double[] cand = new double[dw.length];
                for (int q = 0; q < dw.length; q++) {
                    cand[q] = dw[q] + fator * emp[q];
                }
                cand = prender(pc, dw, desembaracar(pc, cand));
                if (s + 1 < fatores.length) {
                    Prova p2 = provaIncremental(pc, nv, pr, cand, ref, af, livre, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, lista);
                    livre = pr;
                    pr = p2;
                }
                dw = cand;
            }
        }
        if (viradas(pc, dw, null) > 0 || maior(dw) > TETO) {
            return null;
        }
        return new Resultado(comDw(pc, dw), degrau == 0 ? CAMPO_E_CONSERTO : SO_O_CAMPO, Double.NaN, maior(dw), new double[0], semRegua);
    }

    static final class Resultado {
        final double[] p;
        final String degrau;
        final double nota;
        final double maior;
        final double[] notasConserto;
        final double[] notas;
        int indice = -1;
        int[] fatores;
        long posesVencedoras;

        Resultado(double[] p, String degrau, double nota, double maior, double[] notasConserto, double[] notas) {
            this.p = p;
            this.degrau = degrau;
            this.nota = nota;
            this.maior = maior;
            this.notasConserto = notasConserto;
            this.notas = notas;
        }

        boolean mexeu() {
            return !ORIGINAL.equals(degrau);
        }
    }

    static double maior(double[] dw) {
        double m = 0.0;
        for (int w = 0; w < dw.length / 3; w++) {
            m = Math.max(m, Math.sqrt(dw[3 * w] * dw[3 * w] + dw[3 * w + 1] * dw[3 * w + 1] + dw[3 * w + 2] * dw[3 * w + 2]));
        }
        return m;
    }

    static Resultado ajustar(Nivel nv, Malha malha) {
        return ajustar(nv, malha, null);
    }

    static Resultado ajustar(Nivel nv, Malha malha, java.util.List<PedRoupaRegua.Item> itens) {
        if (nv.neutro() || nv.regua == null) {
            return new Resultado(malha.p.clone(), ORIGINAL, 0.0, 0.0, new double[0], new double[]{0.0, Double.NaN, Double.NaN});
        }
        long t0 = System.nanoTime();
        Peca pc = new Peca(malha, nv.corpo.esq);
        long t1 = System.nanoTime();
        Folgas[] ref = referencia(pc, nv);
        long t2 = System.nanoTime();
        double[] zero = new double[3 * pc.solda.n];
        double[] dc = campo(pc, nv);
        long t3 = System.nanoTime();
        double[][][] af = afins(pc, nv);
        long t4 = System.nanoTime();
        Conserto ce = conserto(pc, nv, dc, ref, af);
        long t5 = System.nanoTime();
        FASES.addAndGet(0, t1 - t0);
        FASES.addAndGet(1, t2 - t1);
        FASES.addAndGet(2, t3 - t2);
        FASES.addAndGet(3, t4 - t3);
        FASES.addAndGet(4, t5 - t4);
        String[] rotulos = {CAMPO_E_CONSERTO, SO_O_CAMPO, ORIGINAL};
        double[][] cands = {ce.dw, dc, zero};
        double[] notas = new double[3];
        int melhor = -1;
        double melhorNota = 0.0;
        boolean[] oc = PedRoupaRegua.oculto(nv.regua, itens);
        boolean[] valido = new boolean[3];
        for (int k = 0; k < 3; k++) {
            double[] dw = cands[k];
            valido[k] = !(viradas(pc, dw, null) > 0 || maior(dw) > TETO);
            notas[k] = Double.NaN;
        }
        PedRoupaRegua.Rastro rastro = null;
        PedRoupaRegua.Posado[] rposes = nv.reguaPoses();
        Raios[] rraios = nv.reguaRaios();
        for (int k : new int[]{1, 0, 2}) {
            if (!valido[k]) {
                continue;
            }
            double corte = Double.POSITIVE_INFINITY;
            if (k == 2) {
                int mk = -1;
                for (int q = 0; q < 2; q++) {
                    if (valido[q] && (mk < 0 || notas[q] < notas[mk] - PedRoupaRegua.EMPATE)) {
                        mk = q;
                    }
                }
                corte = mk < 0 ? Double.POSITIVE_INFINITY : notas[mk] - PedRoupaRegua.EMPATE;
            }
            PedRoupaRegua.Rastro guardar = k == 1 ? new PedRoupaRegua.Rastro(rposes.length) : null;
            PedRoupaRegua.Medida md = PedRoupaRegua.medirComRastro(nv.regua, rposes, nv.reguaS, rraios, comDw(pc, cands[k]), malha.f,
                    malha.ossos, malha.osso, malha.peso, pc.sem, oc, k == 0 ? rastro : null, guardar, corte);
            notas[k] = md.cortada ? Double.POSITIVE_INFINITY : md.area;
            if (k == 1) {
                rastro = guardar;
            }
        }
        for (int k = 0; k < 3; k++) {
            if (!valido[k]) {
                continue;
            }
            if (melhor < 0 || notas[k] < melhorNota - PedRoupaRegua.EMPATE) {
                melhor = k;
                melhorNota = notas[k];
            }
        }
        double[] dw = cands[melhor];
        FASES.addAndGet(5, System.nanoTime() - t5);
        Resultado res = new Resultado(comDw(pc, dw), rotulos[melhor], melhorNota, maior(dw), ce.notas, notas);
        res.indice = melhor;
        res.fatores = melhor == 0 ? ce.fatores : new int[0];
        res.posesVencedoras = melhor == 0 ? ce.poses : 0L;
        return res;
    }

    static final java.util.concurrent.atomic.AtomicLongArray FASES = new java.util.concurrent.atomic.AtomicLongArray(6);
}
