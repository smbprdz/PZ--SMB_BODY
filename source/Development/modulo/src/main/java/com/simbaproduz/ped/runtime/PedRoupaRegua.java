package com.simbaproduz.ped.runtime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class PedRoupaRegua {
    static final double CM = PedRoupa.CM;
    static final double DENTRO = 1.5;
    static final double FORA = 6.0;
    static final double FURA = -0.3;
    static final double EMPATE = 1e-9;
    static final String[] PARTES = {"head", "torso", "pelvis", "leftarm", "lefthand", "rightarm", "righthand", "leftleg", "leftfoot",
            "rightleg", "rightfoot", "dress", "chest", "waist", "belt", "crotch"};
    static final double[] ROT = {1, 0, 0, 0, 0, 0, -1, 0, 0, 1, 0, 0, 0, 0, 0, 1};
    static final double[] ROTI = {1, 0, 0, 0, 0, 0, 1, 0, 0, -1, 0, 0, 0, 0, 0, 1};
    static final double[] FRENTE = {0.0, 0.0, -1.0};
    static final double[] BAIXO = {0.0, -1.0, 0.0};
    static final double GRAUS_G = 3.0;
    static final double GRAUS_M = 3.0;
    static final double GRAUS_MISTO = 1.5;
    static final double CAIDO_INI = 0.5;
    static final double CAIDO_FIM = 0.9;
    static final double COT_INI = 50.0;
    static final double COT_FIM = 100.0;
    static final double FLEX_INI = 30.0;
    static final double FLEX_FIM = 80.0;
    static final double PROP_PERTO = 25.0 / CM;
    static final double JUSTO = 0.05 / CM;
    static final double COLAPSO = 0.5;
    static final double R_INI = 0.993;
    static final double R_FIM = 1.0;
    static final double D_INI = 5.0 / CM;
    static final double D_FIM = 6.0 / CM;
    static final double PLANO = 1e-6;
    static final double KG_NORMAL = 80.0;
    static final double KG_MAGRO = 50.0;
    static final double KG_GORDO = 105.0;
    static final double PISO = 0.70;
    static final double TETO = 1.45;

    private PedRoupaRegua() {
    }

    static final class Alfa {
        final int w;
        final int h;
        final boolean[] opaco;

        Alfa(int w, int h, boolean[] opaco) {
            this.w = w;
            this.h = h;
            this.opaco = opaco;
        }

        boolean em(double u, double v) {
            int x = Math.min(Math.max((int) (u * w), 0), w - 1);
            int y = Math.min(Math.max((int) (v * h), 0), h - 1);
            return opaco[y * w + x];
        }
    }

    static final class Item {
        final Alfa[] partes;

        Item(Alfa[] partes) {
            this.partes = partes;
        }
    }

    static final class Corpo {
        final PedRoupa.Esqueleto esq;
        final String[] ossos;
        final int[][] osso;
        final double[][] peso;
        final boolean[] sem;
        final double[] v;
        final int n;
        final int ns;
        final int[] solda;
        final int[] cont;
        final int[] fw;
        final int[] idx;
        final double[] area;
        final double[] uv;
        final int[] reg;
        final float[] fuvw;

        Corpo(PedRoupa.Esqueleto esq, double[] vUnidade, int[] f, double[] fuv, String[] ossos, int[][] osso, double[][] peso, Alfa pele) {
            this.esq = esq;
            this.v = vUnidade;
            this.ossos = ossos;
            this.osso = osso;
            this.peso = peso;
            n = vUnidade.length / 3;
            sem = new boolean[n];
            double[] cabeca = new double[n];
            double[] ponta = new double[n];
            for (int i = 0; i < n; i++) {
                double s = 0.0;
                for (int k = 0; k < osso[i].length; k++) {
                    String nm = ossos[osso[i][k]];
                    double w = peso[i][k];
                    s += w;
                    if (nm.contains("Head") || nm.contains("SMB_")) {
                        cabeca[i] += w;
                    }
                    if (nm.contains("Hand") || nm.contains("Finger") || nm.contains("Foot") || nm.contains("Toe")) {
                        ponta[i] += w;
                    }
                }
                sem[i] = s <= 1e-9;
            }
            solda = soldar(vUnidade);
            int m = 0;
            for (int s : solda) {
                m = Math.max(m, s + 1);
            }
            ns = m;
            cont = new int[ns];
            for (int s : solda) {
                cont[s]++;
            }
            int nf = f.length / 3;
            double[] uvv = new double[2 * n];
            int[] cnt = new int[n];
            for (int t = 0; t < nf; t++) {
                for (int k = 0; k < 3; k++) {
                    int i = f[3 * t + k];
                    uvv[2 * i] += fuv[6 * t + 2 * k];
                    uvv[2 * i + 1] += fuv[6 * t + 2 * k + 1];
                    cnt[i]++;
                }
            }
            for (int i = 0; i < n; i++) {
                int c = Math.max(cnt[i], 1);
                uvv[2 * i] /= c;
                uvv[2 * i + 1] /= c;
            }
            boolean[] zw = new boolean[ns];
            boolean[] ruim = new boolean[ns];
            uv = new double[2 * ns];
            reg = new int[ns];
            for (int i = 0; i < n; i++) {
                int dom = 0;
                double maior = 0.0;
                boolean algum = false;
                for (int k = 0; k < osso[i].length; k++) {
                    if (!algum || peso[i][k] > maior) {
                        if (!algum || peso[i][k] > maior) {
                            maior = peso[i][k];
                            dom = osso[i][k];
                            algum = true;
                        }
                    }
                }
                if (algum && maior <= 0.0) {
                    dom = 0;
                }
                reg[solda[i]] = regiao(ossos[dom]);
            }
            for (int i = 0; i < n; i++) {
                boolean ok = cabeca[i] < 0.5 && ponta[i] < 0.5 && pele.em(uvv[2 * i], uvv[2 * i + 1]);
                if (ok) {
                    zw[solda[i]] = true;
                } else {
                    ruim[solda[i]] = true;
                }
                uv[2 * solda[i]] = uvv[2 * i];
                uv[2 * solda[i] + 1] = uvv[2 * i + 1];
            }
            int nz = 0;
            for (int w = 0; w < ns; w++) {
                if (zw[w] && !ruim[w]) {
                    nz++;
                }
            }
            idx = new int[nz];
            nz = 0;
            for (int w = 0; w < ns; w++) {
                if (zw[w] && !ruim[w]) {
                    idx[nz++] = w;
                }
            }
            int nok = 0;
            for (int t = 0; t < nf; t++) {
                int a = solda[f[3 * t]];
                int b = solda[f[3 * t + 1]];
                int c = solda[f[3 * t + 2]];
                if (a != b && b != c && c != a) {
                    nok++;
                }
            }
            fw = new int[3 * nok];
            fuvw = new float[6 * nok];
            double[] vw = media(this, escalar(vUnidade, CM));
            area = new double[ns];
            nok = 0;
            for (int t = 0; t < nf; t++) {
                int a = solda[f[3 * t]];
                int b = solda[f[3 * t + 1]];
                int c = solda[f[3 * t + 2]];
                if (a == b || b == c || c == a) {
                    continue;
                }
                fw[3 * nok] = a;
                fw[3 * nok + 1] = b;
                fw[3 * nok + 2] = c;
                for (int k = 0; k < 6; k++) {
                    fuvw[6 * nok + k] = (float) fuv[6 * t + k];
                }
                nok++;
                double fu = (fuv[6 * t] + fuv[6 * t + 2] + fuv[6 * t + 4]) / 3.0;
                double fv = (fuv[6 * t + 1] + fuv[6 * t + 3] + fuv[6 * t + 5]) / 3.0;
                if (!pele.em(fu, fv)) {
                    continue;
                }
                double[] x = cruz(vw, a, b, c);
                double ar = 0.5 * Math.sqrt(x[0] * x[0] + x[1] * x[1] + x[2] * x[2]);
                area[a] += ar / 3.0;
                area[b] += ar / 3.0;
                area[c] += ar / 3.0;
            }
        }

        long bytes() {
            return 8L * (v.length + area.length + uv.length) + 4L * (solda.length + cont.length + fw.length + idx.length + fuvw.length) + 16L * n;
        }

        void assinar(PedRoupaHash h) {
            h.doubles(v);
            h.doubles(area);
            h.doubles(uv);
            h.ints(solda);
            h.ints(fw);
            h.ints(idx);
            h.ints(reg);
            for (String nome : ossos) {
                h.texto(nome);
            }
            for (int i = 0; i < n; i++) {
                h.ints(osso[i]);
                h.doubles(peso[i]);
            }
        }
    }

    static void assinarItens(PedRoupaHash h, List<Item> itens) {
        h.inteiro(itens == null ? -1 : itens.size());
        if (itens == null) {
            return;
        }
        for (Item it : itens) {
            h.inteiro(it.partes.length);
            for (Alfa a : it.partes) {
                h.inteiro(a == null ? -1 : a.w);
                if (a != null) {
                    h.inteiro(a.h);
                    h.booleanos(a.opaco);
                }
            }
        }
    }

    static final String[] REGIOES = {"quadril, gluteo e coxa", "perna", "tronco e busto", "ombro, braco e pescoco", "antebraco", "outros"};

    static int regiao(String n) {
        if (n.contains("Pelvis") || n.contains("Thigh") || n.contains("Dress")) {
            return 0;
        }
        if (n.contains("Calf")) {
            return 1;
        }
        if (n.endsWith("Spine") || n.endsWith("Spine1")) {
            return 2;
        }
        if (n.contains("Clavicle") || n.contains("UpperArm") || n.contains("Neck")) {
            return 3;
        }
        if (n.contains("Forearm")) {
            return 4;
        }
        return 5;
    }

    static double[] escalar(double[] p, double k) {
        double[] o = new double[p.length];
        for (int i = 0; i < p.length; i++) {
            o[i] = p[i] * k;
        }
        return o;
    }

    static int[] soldar(double[] vUnidade) {
        int n = vUnidade.length / 3;
        long[][] chave = new long[n][3];
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < 3; k++) {
                chave[i][k] = (long) Math.rint(vUnidade[3 * i + k] / 1e-6);
            }
        }
        Integer[] ordem = new Integer[n];
        for (int i = 0; i < n; i++) {
            ordem[i] = i;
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
        int[] out = new int[n];
        int w = -1;
        long[] ant = null;
        for (int r = 0; r < n; r++) {
            long[] c = chave[ordem[r]];
            if (ant == null || c[0] != ant[0] || c[1] != ant[1] || c[2] != ant[2]) {
                w++;
                ant = c;
            }
            out[ordem[r]] = w;
        }
        return out;
    }

    static double[] media(Corpo c, double[] p) {
        double[] o = new double[3 * c.ns];
        for (int i = 0; i < c.n; i++) {
            int w = c.solda[i];
            o[3 * w] += p[3 * i];
            o[3 * w + 1] += p[3 * i + 1];
            o[3 * w + 2] += p[3 * i + 2];
        }
        for (int w = 0; w < c.ns; w++) {
            o[3 * w] /= c.cont[w];
            o[3 * w + 1] /= c.cont[w];
            o[3 * w + 2] /= c.cont[w];
        }
        return o;
    }

    static double[] cruz(double[] p, int a, int b, int c) {
        double e1x = p[3 * b] - p[3 * a];
        double e1y = p[3 * b + 1] - p[3 * a + 1];
        double e1z = p[3 * b + 2] - p[3 * a + 2];
        double e2x = p[3 * c] - p[3 * a];
        double e2y = p[3 * c + 1] - p[3 * a + 1];
        double e2z = p[3 * c + 2] - p[3 * a + 2];
        return new double[]{e1y * e2z - e1z * e2y, e1z * e2x - e1x * e2z, e1x * e2y - e1y * e2x};
    }

    static double[] matriz(PedRoupa.Esqueleto e, Map<String, double[]> s, String nome) {
        double[] m = s.get(nome);
        if (m != null) {
            return m;
        }
        if (nome.startsWith("SMB_")) {
            double[] h = s.get("Bip01_Head");
            return h != null ? h : identidade();
        }
        String p = e.paiDeFora.get(nome);
        if (p == null) {
            int o = e.osso(nome);
            p = o >= 0 && e.pai[o] >= 0 ? e.nomes[e.pai[o]] : null;
        }
        double[] mp = p == null ? null : s.get(p);
        return mp != null ? mp : identidade();
    }

    static double[] identidade() {
        double[] id = new double[16];
        id[0] = 1.0;
        id[5] = 1.0;
        id[10] = 1.0;
        id[15] = 1.0;
        return id;
    }

    static double[] posar(PedRoupa.Esqueleto e, Map<String, double[]> s, double[] vUnidade, String[] ossos, int[][] osso, double[][] peso,
                          boolean[] sem) {
        double[][] pilha = new double[ossos.length][];
        for (int b = 0; b < ossos.length; b++) {
            pilha[b] = matriz(e, s, ossos[b]);
        }
        int n = vUnidade.length / 3;
        double[] out = new double[3 * n];
        double[] M = new double[12];
        for (int i = 0; i < n; i++) {
            double x = vUnidade[3 * i];
            double y = vUnidade[3 * i + 1];
            double z = vUnidade[3 * i + 2];
            if (sem[i]) {
                out[3 * i] = x * CM;
                out[3 * i + 1] = y * CM;
                out[3 * i + 2] = z * CM;
                continue;
            }
            Arrays.fill(M, 0.0);
            for (int q = 0; q < osso[i].length; q++) {
                double w = peso[i][q];
                double[] B = pilha[osso[i][q]];
                for (int k = 0; k < 12; k++) {
                    M[k] += w * B[k];
                }
            }
            for (int r = 0; r < 3; r++) {
                out[3 * i + r] = (M[4 * r] * x + M[4 * r + 1] * y + M[4 * r + 2] * z + M[4 * r + 3]) * CM;
            }
        }
        return out;
    }

    static final class Posado {
        final double[] p;
        final double[] nrm;

        Posado(double[] p, double[] nrm) {
            this.p = p;
            this.nrm = nrm;
        }
    }

    static Posado posarCorpo(Corpo c, Map<String, double[]> s) {
        double[] pw = media(c, posar(c.esq, s, c.v, c.ossos, c.osso, c.peso, c.sem));
        double[] nv = new double[3 * c.ns];
        int nf = c.fw.length / 3;
        for (int t = 0; t < nf; t++) {
            int a = c.fw[3 * t];
            int b = c.fw[3 * t + 1];
            int d = c.fw[3 * t + 2];
            double[] x = cruz(pw, a, b, d);
            for (int k = 0; k < 3; k++) {
                nv[3 * a + k] += x[k];
            }
            for (int k = 0; k < 3; k++) {
                nv[3 * b + k] += x[k];
            }
            for (int k = 0; k < 3; k++) {
                nv[3 * d + k] += x[k];
            }
        }
        double[] mc = new double[3];
        for (int w = 0; w < c.ns; w++) {
            double L = Math.max(Math.sqrt(nv[3 * w] * nv[3 * w] + nv[3 * w + 1] * nv[3 * w + 1] + nv[3 * w + 2] * nv[3 * w + 2]), 1e-12);
            nv[3 * w] /= L;
            nv[3 * w + 1] /= L;
            nv[3 * w + 2] /= L;
            mc[0] += pw[3 * w];
            mc[1] += pw[3 * w + 1];
            mc[2] += pw[3 * w + 2];
        }
        for (int k = 0; k < 3; k++) {
            mc[k] /= c.ns;
        }
        double s2 = 0.0;
        for (int w = 0; w < c.ns; w++) {
            s2 += nv[3 * w] * (pw[3 * w] - mc[0]) + nv[3 * w + 1] * (pw[3 * w + 1] - mc[1]) + nv[3 * w + 2] * (pw[3 * w + 2] - mc[2]);
        }
        if (s2 / c.ns < 0) {
            for (int k = 0; k < nv.length; k++) {
                nv[k] = -nv[k];
            }
        }
        return new Posado(pw, nv);
    }

    static boolean[] oculto(Corpo c, List<Item> itens) {
        boolean[] out = new boolean[c.idx.length];
        if (itens == null || itens.isEmpty()) {
            return out;
        }
        Arrays.fill(out, true);
        for (Item it : itens) {
            for (int j = 0; j < c.idx.length; j++) {
                if (!out[j]) {
                    continue;
                }
                boolean oc = false;
                double u = c.uv[2 * c.idx[j]];
                double v = c.uv[2 * c.idx[j] + 1];
                for (Alfa a : it.partes) {
                    if (a != null && a.em(u, v)) {
                        oc = true;
                        break;
                    }
                }
                out[j] = oc;
            }
        }
        return out;
    }

    static final class Medida {
        double area;
        int pontos;
        final double[] porPose;
        final double[] porRegiao = new double[REGIOES.length];
        boolean cortada;

        Medida(int poses) {
            porPose = new double[poses];
        }
    }

    static Medida medir(Corpo c, Posado[] poses, List<Map<String, double[]>> s, double[] vCm, int[] f, String[] ossos, int[][] osso,
                        double[][] peso, boolean[] sem, boolean[] oculto) {
        return medir(c, poses, s, vCm, f, ossos, osso, peso, sem, oculto, DENTRO);
    }

    static final class Rascunho {
        final PedRoupa.Grade grade = new PedRoupa.Grade();
        int[] marca = new int[64];
        int selo;
        double[] vu = new double[0];
        double[] pr = new double[0];
        final double[] M = new double[12];
        double[][] pilha = new double[0][];
    }

    static final ThreadLocal<Rascunho> RASCUNHO = ThreadLocal.withInitial(Rascunho::new);

    static Medida medir(Corpo c, Posado[] poses, List<Map<String, double[]>> s, double[] vCm, int[] f, String[] ossos, int[][] osso,
                        double[][] peso, boolean[] sem, boolean[] oculto, double dentro) {
        Rascunho r = RASCUNHO.get();
        int n = vCm.length / 3;
        if (r.vu.length != vCm.length) {
            r.vu = new double[vCm.length];
            r.pr = new double[vCm.length];
        }
        double[] vu = r.vu;
        double[] pr = r.pr;
        for (int k = 0; k < vCm.length; k++) {
            vu[k] = vCm[k] / CM;
        }
        int nt = f.length / 3;
        if (r.marca.length < nt) {
            r.marca = new int[Math.max(nt, 2 * r.marca.length)];
            r.selo = 0;
        }
        if (r.pilha.length < ossos.length) {
            r.pilha = new double[ossos.length][];
        }
        int[] marca = r.marca;
        Medida out = new Medida(poses.length);
        double comp = dentro + FORA;
        double[] lo = new double[3];
        double[] hi = new double[3];
        for (int q = 0; q < poses.length; q++) {
            posarEm(c.esq, s.get(q), vu, ossos, osso, peso, sem, r.pilha, r.M, pr, n);
            Arrays.fill(lo, Double.POSITIVE_INFINITY);
            Arrays.fill(hi, Double.NEGATIVE_INFINITY);
            for (int i = 0; i < n; i++) {
                for (int k = 0; k < 3; k++) {
                    lo[k] = Math.min(lo[k], pr[3 * i + k]);
                    hi[k] = Math.max(hi[k], pr[3 * i + k]);
                }
            }
            for (int k = 0; k < 3; k++) {
                lo[k] -= FORA + 1.0;
                hi[k] += FORA + 1.0;
            }
            PedRoupa.Grade gr = null;
            Posado ps = poses[q];
            double soma = 0.0;
            for (int j = 0; j < c.idx.length; j++) {
                int w = c.idx[j];
                double px = ps.p[3 * w];
                double py = ps.p[3 * w + 1];
                double pz = ps.p[3 * w + 2];
                if (!(px > lo[0] && px < hi[0] && py > lo[1] && py < hi[1] && pz > lo[2] && pz < hi[2])) {
                    continue;
                }
                if (gr == null) {
                    gr = r.grade.montar(pr, f, 4.0);
                }
                double dx = ps.nrm[3 * w];
                double dy = ps.nrm[3 * w + 1];
                double dz = ps.nrm[3 * w + 2];
                double ox = px - dentro * dx;
                double oy = py - dentro * dy;
                double oz = pz - dentro * dz;
                double ex = ox + comp * dx;
                double ey = oy + comp * dy;
                double ez = oz + comp * dz;
                if (gr.fora(ox, oy, oz, ex, ey, ez)) {
                    continue;
                }
                double e6 = 1e-6;
                int x0 = gr.celula(Math.min(ox, ex) - e6, 0);
                int x1 = gr.celula(Math.max(ox, ex) + e6, 0);
                int y0 = gr.celula(Math.min(oy, ey) - e6, 1);
                int y1 = gr.celula(Math.max(oy, ey) + e6, 1);
                int z0 = gr.celula(Math.min(oz, ez) - e6, 2);
                int z1 = gr.celula(Math.max(oz, ez) + e6, 2);
                if (++r.selo == Integer.MAX_VALUE) {
                    Arrays.fill(marca, 0);
                    r.selo = 1;
                }
                int selo = r.selo;
                double tm = -1.0;
                for (int x = x0; x <= x1; x++) {
                    for (int y = y0; y <= y1; y++) {
                        for (int z = z0; z <= z1; z++) {
                            int cel = (x * gr.tam[1] + y) * gr.tam[2] + z;
                            for (int a = gr.inicio[cel]; a < gr.inicio[cel + 1]; a++) {
                                int t = gr.lista[a];
                                if (marca[t] == selo) {
                                    continue;
                                }
                                marca[t] = selo;
                                double tt = raioTri(pr, f, t, ox, oy, oz, dx, dy, dz, comp);
                                if (tt > tm) {
                                    tm = tt;
                                }
                            }
                        }
                    }
                }
                if (tm < 0) {
                    continue;
                }
                if (tm - dentro < FURA && !oculto[j]) {
                    soma += c.area[w];
                    out.porRegiao[c.reg[w]] += c.area[w];
                    out.pontos++;
                }
            }
            out.porPose[q] = soma;
            out.area += soma;
        }
        return out;
    }

    static Medida medir(Corpo c, Posado[] poses, List<Map<String, double[]>> s, PedRoupa.Raios[] raios, double[] vCm, int[] f, String[] ossos,
                        int[][] osso, double[][] peso, boolean[] sem, boolean[] oculto) {
        if (raios == null) {
            return medir(c, poses, s, vCm, f, ossos, osso, peso, sem, oculto, DENTRO);
        }
        Rascunho r = RASCUNHO.get();
        int n = vCm.length / 3;
        if (r.vu.length != vCm.length) {
            r.vu = new double[vCm.length];
            r.pr = new double[vCm.length];
        }
        if (r.pilha.length < ossos.length) {
            r.pilha = new double[ossos.length][];
        }
        double[] vu = r.vu;
        double[] pr = r.pr;
        for (int k = 0; k < vCm.length; k++) {
            vu[k] = vCm[k] / CM;
        }
        Medida out = new Medida(poses.length);
        double[] lo = new double[3];
        double[] hi = new double[3];
        for (int q = 0; q < poses.length; q++) {
            posarEm(c.esq, s.get(q), vu, ossos, osso, peso, sem, r.pilha, r.M, pr, n);
            Arrays.fill(lo, Double.POSITIVE_INFINITY);
            Arrays.fill(hi, Double.NEGATIVE_INFINITY);
            for (int i = 0; i < n; i++) {
                for (int k = 0; k < 3; k++) {
                    lo[k] = Math.min(lo[k], pr[3 * i + k]);
                    hi[k] = Math.max(hi[k], pr[3 * i + k]);
                }
            }
            for (int k = 0; k < 3; k++) {
                lo[k] -= FORA + 1.0;
                hi[k] += FORA + 1.0;
            }
            PedRoupa.Busca b = PedRoupa.percorrer(raios[q], pr, f, false);
            Posado ps = poses[q];
            double soma = 0.0;
            for (int j = 0; j < c.idx.length; j++) {
                double tm = b.melhor[j];
                if (tm < 0) {
                    continue;
                }
                int w = c.idx[j];
                double px = ps.p[3 * w];
                double py = ps.p[3 * w + 1];
                double pz = ps.p[3 * w + 2];
                if (!(px > lo[0] && px < hi[0] && py > lo[1] && py < hi[1] && pz > lo[2] && pz < hi[2])) {
                    continue;
                }
                if (tm - DENTRO < FURA && !oculto[j]) {
                    soma += c.area[w];
                    out.porRegiao[c.reg[w]] += c.area[w];
                    out.pontos++;
                }
            }
            out.porPose[q] = soma;
            out.area += soma;
        }
        return out;
    }

    static final class Rastro {
        final double[][] t;
        final int[][] face;
        double[] v;

        Rastro(int poses) {
            t = new double[poses][];
            face = new int[poses][];
        }
    }

    static final ThreadLocal<PedRoupa.Busca> BUSCA_REGUA = ThreadLocal.withInitial(PedRoupa.Busca::new);

    static Medida medirComRastro(Corpo c, Posado[] poses, List<Map<String, double[]>> s, PedRoupa.Raios[] meios, double[] vCm, int[] f,
                                 String[] ossos, int[][] osso, double[][] peso, boolean[] sem, boolean[] oculto, Rastro base, Rastro guardar) {
        return medirComRastro(c, poses, s, meios, vCm, f, ossos, osso, peso, sem, oculto, base, guardar, Double.POSITIVE_INFINITY);
    }

    static Medida medirComRastro(Corpo c, Posado[] poses, List<Map<String, double[]>> s, PedRoupa.Raios[] meios, double[] vCm, int[] f,
                                 String[] ossos, int[][] osso, double[][] peso, boolean[] sem, boolean[] oculto, Rastro base, Rastro guardar,
                                 double corte) {
        Rascunho r = RASCUNHO.get();
        int n = vCm.length / 3;
        if (r.vu.length != vCm.length) {
            r.vu = new double[vCm.length];
            r.pr = new double[vCm.length];
        }
        if (r.pilha.length < ossos.length) {
            r.pilha = new double[ossos.length][];
        }
        double[] vu = r.vu;
        double[] pr = r.pr;
        for (int k = 0; k < vCm.length; k++) {
            vu[k] = vCm[k] / CM;
        }
        int nt = f.length / 3;
        boolean[] triMov = null;
        int[] tris = null;
        int ntris = 0;
        if (base != null) {
            boolean[] movido = new boolean[n];
            for (int v = 0; v < n; v++) {
                movido[v] = vCm[3 * v] != base.v[3 * v] || vCm[3 * v + 1] != base.v[3 * v + 1] || vCm[3 * v + 2] != base.v[3 * v + 2];
            }
            triMov = new boolean[nt];
            tris = new int[nt];
            for (int t = 0; t < nt; t++) {
                if (movido[f[3 * t]] || movido[f[3 * t + 1]] || movido[f[3 * t + 2]]) {
                    triMov[t] = true;
                    tris[ntris++] = t;
                }
            }
            if (2 * ntris > nt) {
                base = null;
            }
        }
        if (guardar != null) {
            guardar.v = vCm.clone();
        }
        Medida out = new Medida(poses.length);
        double[] lo = new double[3];
        double[] hi = new double[3];
        double[] um = new double[3];
        int[] refazer = new int[c.idx.length];
        for (int q = 0; q < poses.length; q++) {
            posarEm(c.esq, s.get(q), vu, ossos, osso, peso, sem, r.pilha, r.M, pr, n);
            Arrays.fill(lo, Double.POSITIVE_INFINITY);
            Arrays.fill(hi, Double.NEGATIVE_INFINITY);
            for (int i = 0; i < n; i++) {
                for (int k = 0; k < 3; k++) {
                    lo[k] = Math.min(lo[k], pr[3 * i + k]);
                    hi[k] = Math.max(hi[k], pr[3 * i + k]);
                }
            }
            for (int k = 0; k < 3; k++) {
                lo[k] -= FORA + 1.0;
                hi[k] += FORA + 1.0;
            }
            int nr = c.idx.length;
            double[] melhor;
            int[] face;
            melhor = new double[nr];
            face = new int[nr];
            if (base == null) {
                PedRoupa.Busca b = PedRoupa.percorrer(meios[q], pr, f, false);
                System.arraycopy(b.melhor, 0, melhor, 0, nr);
                System.arraycopy(b.face, 0, face, 0, nr);
            } else {
                PedRoupa.Busca bm = PedRoupa.percorrerLista(meios[q], pr, f, tris, ntris, PedRoupa.BUSCA_MOVIDAS.get(), false);
                double[] bt0 = base.t[q];
                int[] bf = base.face[q];
                int nref = 0;
                for (int j = 0; j < nr; j++) {
                    if (bf[j] >= 0 && triMov[bf[j]]) {
                        if (bm.face[j] >= 0 && bm.melhor[j] > bt0[j]) {
                            melhor[j] = bm.melhor[j];
                            face[j] = bm.face[j];
                        } else {
                            refazer[nref++] = j;
                        }
                    } else if (bm.face[j] >= 0 && (bf[j] < 0 || bm.melhor[j] > bt0[j])) {
                        melhor[j] = bm.melhor[j];
                        face[j] = bm.face[j];
                    } else {
                        melhor[j] = bt0[j];
                        face[j] = bf[j];
                    }
                }
                if ((long) nref * nt > PedRoupa.LIMITE_PARES_REFEITOS) {
                    PedRoupa.Busca bt = PedRoupa.percorrer(meios[q], pr, f, false);
                    for (int k = 0; k < nref; k++) {
                        melhor[refazer[k]] = bt.melhor[refazer[k]];
                        face[refazer[k]] = bt.face[refazer[k]];
                    }
                } else {
                    for (int k = 0; k < nref; k++) {
                        PedRoupa.raioInteiro(meios[q], pr, f, refazer[k], um, false);
                        melhor[refazer[k]] = um[0];
                        face[refazer[k]] = (int) um[2];
                    }
                }
            }
            if (guardar != null) {
                guardar.t[q] = Arrays.copyOf(melhor, nr);
                guardar.face[q] = Arrays.copyOf(face, nr);
            }
            Posado ps = poses[q];
            double soma = 0.0;
            for (int j = 0; j < nr; j++) {
                double tm = melhor[j];
                if (tm < 0) {
                    continue;
                }
                int w = c.idx[j];
                double px = ps.p[3 * w];
                double py = ps.p[3 * w + 1];
                double pz = ps.p[3 * w + 2];
                if (!(px > lo[0] && px < hi[0] && py > lo[1] && py < hi[1] && pz > lo[2] && pz < hi[2])) {
                    continue;
                }
                if (tm - DENTRO < FURA && !oculto[j]) {
                    soma += c.area[w];
                    out.porRegiao[c.reg[w]] += c.area[w];
                    out.pontos++;
                }
            }
            out.porPose[q] = soma;
            out.area += soma;
            if (out.area >= corte) {
                out.cortada = true;
                return out;
            }
        }
        return out;
    }

    static double raioTri(double[] p, int[] f, int t, double ox, double oy, double oz, double dx, double dy, double dz, double comp) {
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
        return u >= 0 && v >= 0 && u + v <= 1 && tt >= 0 && tt <= comp ? tt : -1.0;
    }

    static void posarEm(PedRoupa.Esqueleto e, Map<String, double[]> s, double[] vUnidade, String[] ossos, int[][] osso, double[][] peso,
                        boolean[] sem, double[][] pilha, double[] M, double[] out, int n) {
        for (int b = 0; b < ossos.length; b++) {
            pilha[b] = matriz(e, s, ossos[b]);
        }
        for (int i = 0; i < n; i++) {
            double x = vUnidade[3 * i];
            double y = vUnidade[3 * i + 1];
            double z = vUnidade[3 * i + 2];
            if (sem[i]) {
                out[3 * i] = x * CM;
                out[3 * i + 1] = y * CM;
                out[3 * i + 2] = z * CM;
                continue;
            }
            Arrays.fill(M, 0.0);
            for (int q = 0; q < osso[i].length; q++) {
                double w = peso[i][q];
                double[] B = pilha[osso[i][q]];
                for (int k = 0; k < 12; k++) {
                    M[k] += w * B[k];
                }
            }
            for (int r = 0; r < 3; r++) {
                out[3 * i + r] = (M[4 * r] * x + M[4 * r + 1] * y + M[4 * r + 2] * z + M[4 * r + 3]) * CM;
            }
        }
    }

    static double[] mul(double[] a, double[] b) {
        return PedRoupa.mul(a, b);
    }

    static double[] inv(double[] m) {
        return PedRoupa.inversa4(m);
    }

    static double[] fatores64(String osso, double kg, double forca) {
        float[][] t = PedFisico.ancorasDoHomem(osso);
        float[] ga;
        double tp;
        if (kg >= KG_NORMAL) {
            ga = t[0];
            tp = Math.min((kg - KG_NORMAL) / (KG_GORDO - KG_NORMAL), 1.0);
        } else {
            ga = t[1];
            tp = Math.min((KG_NORMAL - kg) / (KG_NORMAL - KG_MAGRO), 1.0);
        }
        double tf = (forca - 5.0) / 5.0;
        float[] fb = tf >= 0 ? t[2] : t[3];
        tf = Math.min(Math.abs(tf), 1.0);
        if (ga == null && fb == null) {
            return null;
        }
        double sy = (ga == null ? 1.0 : Math.pow(dec(ga[0]), tp)) * (fb == null ? 1.0 : Math.pow(dec(fb[0]), tf));
        double sz = (ga == null ? 1.0 : Math.pow(dec(ga[1]), tp)) * (fb == null ? 1.0 : Math.pow(dec(fb[1]), tf));
        float[] c = t[4];
        return new double[]{Math.min(Math.max(sy, PISO), TETO), Math.min(Math.max(sz, PISO), TETO), c == null ? 0.0 : dec(c[0]),
                c == null ? 0.0 : dec(c[1]), c == null ? 0.0 : dec(c[2])};
    }

    static double dec(float f) {
        return Double.parseDouble(Float.toString(f));
    }

    static Map<String, double[]> osso(PedRoupa.Esqueleto e, double kg, double forca) {
        Map<String, double[]> s = new HashMap<>();
        for (int b = 0; b < e.nomes.length; b++) {
            double[] f = fatores64(e.nomes[b], kg, forca);
            if (f == null) {
                continue;
            }
            double[] M = identidade();
            M[5] = f[0];
            M[7] = (1 - f[0]) * f[3];
            M[10] = f[1];
            M[11] = (1 - f[1]) * f[2];
            M[8] = (1 - f[1]) * f[4];
            s.put(e.nomes[b], mul(mul(e.mundo[b], M), inv(e.mundo[b])));
        }
        return s;
    }

    static final class Clipe {
        final String[] nomes;
        final int[] pai;
        final double[][] bind;
        final double[][] rt;
        final double[][] rq;
        final double[][] tt;
        final double[][] tv;
        final double tps;
        final double ultimo;
        final boolean[] trilha;

        Clipe(String[] nomes, int[] pai, double[][] bind, double[][] rt, double[][] rq, double[][] tt, double[][] tv, double tps, double ultimo,
              boolean[] trilha) {
            this.nomes = nomes;
            this.pai = pai;
            this.bind = bind;
            this.rt = rt;
            this.rq = rq;
            this.tt = tt;
            this.tv = tv;
            this.tps = tps;
            this.ultimo = ultimo;
            this.trilha = trilha;
        }

        double duracao() {
            return ultimo / tps;
        }
    }

    static int antes(double[] tempos, double tick) {
        int lo = 0;
        int hi = tempos.length;
        while (lo < hi) {
            int m = (lo + hi) >>> 1;
            if (tempos[m] <= tick) {
                lo = m + 1;
            } else {
                hi = m;
            }
        }
        return Math.max(0, Math.min(lo - 1, tempos.length - 1));
    }

    static double[] slerp(double[] q0, double[] q1, double t) {
        double d = q0[0] * q1[0] + q0[1] * q1[1] + q0[2] * q1[2] + q0[3] * q1[3];
        double[] b = q1;
        if (d < 0) {
            b = new double[]{-q1[0], -q1[1], -q1[2], -q1[3]};
            d = -d;
        }
        if (d > 0.9995) {
            double[] r = new double[4];
            double L = 0.0;
            for (int k = 0; k < 4; k++) {
                r[k] = q0[k] + t * (b[k] - q0[k]);
                L += r[k] * r[k];
            }
            L = Math.sqrt(L);
            for (int k = 0; k < 4; k++) {
                r[k] /= L;
            }
            return r;
        }
        double th = Math.acos(d);
        double s = Math.sin(th);
        double a0 = Math.sin((1 - t) * th);
        double a1 = Math.sin(t * th);
        double[] r = new double[4];
        for (int k = 0; k < 4; k++) {
            r[k] = (a0 * q0[k] + a1 * b[k]) / s;
        }
        return r;
    }

    static double[] local(Clipe c, int b, double tsec) {
        if (!c.trilha[b]) {
            return c.bind[b].clone();
        }
        double tick = Math.min(Math.max(tsec * c.tps, 0.0), c.ultimo);
        double[] m = identidade();
        if (c.rt[b] != null && c.rt[b].length > 0) {
            double[] tm = c.rt[b];
            int i = antes(tm, tick);
            double[] q;
            if (i < tm.length - 1 && tm[i + 1] > tm[i]) {
                double f = (tick - tm[i]) / (tm[i + 1] - tm[i]);
                q = slerp(Arrays.copyOfRange(c.rq[b], 4 * i, 4 * i + 4), Arrays.copyOfRange(c.rq[b], 4 * i + 4, 4 * i + 8), f);
            } else {
                q = Arrays.copyOfRange(c.rq[b], 4 * i, 4 * i + 4);
            }
            double w = q[0];
            double x = -q[1];
            double y = -q[2];
            double z = -q[3];
            double nn = Math.sqrt(w * w + x * x + y * y + z * z);
            w /= nn;
            x /= nn;
            y /= nn;
            z /= nn;
            m[0] = 1 - 2 * (y * y + z * z);
            m[1] = 2 * (x * y - z * w);
            m[2] = 2 * (x * z + y * w);
            m[4] = 2 * (x * y + z * w);
            m[5] = 1 - 2 * (x * x + z * z);
            m[6] = 2 * (y * z - x * w);
            m[8] = 2 * (x * z - y * w);
            m[9] = 2 * (y * z + x * w);
            m[10] = 1 - 2 * (x * x + y * y);
        }
        if (c.tt[b] != null && c.tt[b].length > 0) {
            double[] tm = c.tt[b];
            int i = antes(tm, tick);
            for (int k = 0; k < 3; k++) {
                double val;
                if (i < tm.length - 1 && tm[i + 1] > tm[i]) {
                    double f = (tick - tm[i]) / (tm[i + 1] - tm[i]);
                    val = c.tv[b][3 * i + k] * (1 - f) + c.tv[b][3 * i + 3 + k] * f;
                } else {
                    val = c.tv[b][3 * i + k];
                }
                m[4 * k + 3] = val;
            }
        }
        return m;
    }

    static Map<String, double[]> pose(Clipe c, double fase) {
        double ts = fase * c.duracao();
        Map<String, double[]> out = new HashMap<>();
        double[][] mundo = new double[c.nomes.length][];
        for (int b = 0; b < c.nomes.length; b++) {
            double[] loc = local(c, b, ts);
            mundo[b] = c.pai[b] >= 0 ? mul(mundo[c.pai[b]], loc) : loc;
            out.put(c.nomes[b], mundo[b]);
        }
        return out;
    }

    static double suave(double t) {
        double u = Math.min(Math.max(t, 0.0), 1.0);
        return u * u * (3.0 - 2.0 * u);
    }

    static double amplitude(double kg, double forca) {
        double g = Math.min(Math.max((kg - 80.0) / 25.0, 0.0), 1.0);
        double m = Math.min(Math.max((forca - 5.0) / 5.0, 0.0), 1.0);
        return Math.max(GRAUS_G * g, GRAUS_M * m) + GRAUS_MISTO * Math.min(g, m);
    }

    static double[] rot(double[] m) {
        return new double[]{m[0], m[1], m[2], m[4], m[5], m[6], m[8], m[9], m[10]};
    }

    static double[] mv3(double[] R, double[] v) {
        return new double[]{R[0] * v[0] + R[1] * v[1] + R[2] * v[2], R[3] * v[0] + R[4] * v[1] + R[5] * v[2], R[6] * v[0] + R[7] * v[1] + R[8] * v[2]};
    }

    static double[] mtv3(double[] R, double[] v) {
        return new double[]{R[0] * v[0] + R[3] * v[1] + R[6] * v[2], R[1] * v[0] + R[4] * v[1] + R[7] * v[2], R[2] * v[0] + R[5] * v[1] + R[8] * v[2]};
    }

    static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    static double norma(double[] a) {
        return Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
    }

    static double[] t3(double[] m) {
        return new double[]{m[3], m[7], m[11]};
    }

    static double[] sub(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    static double[] unit(double[] a) {
        double n = norma(a);
        return new double[]{a[0] / n, a[1] / n, a[2] / n};
    }

    static final class Repouso {
        final double[] frente;
        final double[] baixo;
        final double[] frenteBacia;
        final Map<String, double[][]> lados = new HashMap<>();
        final Map<String, Double> sinal = new HashMap<>();

        Repouso(Map<String, double[]> bind) {
            frente = mtv3(rot(bind.get("Bip01_Spine1")), FRENTE);
            baixo = mtv3(rot(bind.get("Bip01_Spine1")), BAIXO);
            frenteBacia = mtv3(rot(bind.get("Bip01_Pelvis")), FRENTE);
            double[] lat = cross(FRENTE, BAIXO);
            for (String s : new String[]{"L", "R"}) {
                String up = "Bip01_" + s + "_UpperArm";
                String fa = "Bip01_" + s + "_Forearm";
                String ha = "Bip01_" + s + "_Hand";
                String th = "Bip01_" + s + "_Thigh";
                String ca = "Bip01_" + s + "_Calf";
                double sg = Math.signum(dot(lat, sub(t3(bind.get(up)), t3(bind.get("Bip01_Spine1")))));
                double[] coxaDir = unit(sub(t3(bind.get(ca)), t3(bind.get(th))));
                lados.put(s, new double[][]{mtv3(rot(bind.get(up)), unit(sub(t3(bind.get(fa)), t3(bind.get(up))))),
                        mtv3(rot(bind.get(fa)), unit(sub(t3(bind.get(ha)), t3(bind.get(fa))))), mtv3(rot(bind.get(th)), coxaDir),
                        mtv3(rot(bind.get("Bip01_Pelvis")), coxaDir)});
                sinal.put(s, sg);
            }
        }
    }

    static double[] pesos(Map<String, double[]> A, Repouso rep) {
        double[] baixo = mv3(rot(A.get("Bip01_Spine1")), rep.baixo);
        double[] Rp = rot(A.get("Bip01_Pelvis"));
        double[] fb = mv3(Rp, rep.frenteBacia);
        double cfIni = Math.cos(Math.toRadians(FLEX_INI));
        double cfFim = Math.cos(Math.toRadians(FLEX_FIM));
        double ccIni = Math.cos(Math.toRadians(COT_INI));
        double ccFim = Math.cos(Math.toRadians(COT_FIM));
        double[] flex = new double[2];
        String[] ls = {"L", "R"};
        for (int k = 0; k < 2; k++) {
            double[][] L = rep.lados.get(ls[k]);
            double[] d = mv3(rot(A.get("Bip01_" + ls[k] + "_Thigh")), L[2]);
            double[] q = mv3(Rp, L[3]);
            double c = dot(d, q);
            flex[k] = dot(d, fb) < 0.0 ? 0.0 : suave((cfIni - c) / (cfIni - cfFim));
        }
        double menos = 1.0 - 1.0 * 0.5 * (flex[0] + flex[1]);
        double[] out = new double[2];
        for (int k = 0; k < 2; k++) {
            double[][] L = rep.lados.get(ls[k]);
            double[] d = mv3(rot(A.get("Bip01_" + ls[k] + "_UpperArm")), L[0]);
            double w = suave((dot(d, baixo) - CAIDO_INI) / (CAIDO_FIM - CAIDO_INI));
            double[] e = mv3(rot(A.get("Bip01_" + ls[k] + "_Forearm")), L[1]);
            w *= 1.0 - suave((ccIni - dot(d, e)) / (ccIni - ccFim));
            out[k] = w * menos;
        }
        return out;
    }

    static Map<String, double[]> corrigirBraco(Map<String, double[]> A, Repouso rep, double graus, Map<String, String> pais) {
        if (graus <= 0.0) {
            return A;
        }
        double[] w = pesos(A, rep);
        double[] fr = unit(mv3(rot(A.get("Bip01_Spine1")), rep.frente));
        Map<String, double[]> B = new HashMap<>(A);
        Map<String, String> ladoDoProp = new HashMap<>();
        for (String prop : new String[]{"Bip01_Prop1", "Bip01_Prop2"}) {
            if (A.containsKey(prop)) {
                double dl = norma(sub(t3(A.get(prop)), t3(A.get("Bip01_L_Hand"))));
                double dr = norma(sub(t3(A.get(prop)), t3(A.get("Bip01_R_Hand"))));
                String s = dr < dl ? "R" : "L";
                if (Math.min(dl, dr) < PROP_PERTO) {
                    ladoDoProp.put(prop, s);
                }
            }
        }
        String[] ls = {"L", "R"};
        for (int k = 0; k < 2; k++) {
            if (w[k] <= 1e-4) {
                continue;
            }
            double a = Math.toRadians(rep.sinal.get(ls[k]) * graus * w[k]);
            double a2 = a * a;
            double sn = a * (1.0 - a2 / 6.0 * (1.0 - a2 / 20.0));
            double cs = 1.0 - a2 / 2.0 * (1.0 - a2 / 12.0);
            double x = fr[0];
            double y = fr[1];
            double z = fr[2];
            double t = 1.0 - cs;
            double[] R = {t * x * x + cs, t * x * y - sn * z, t * x * z + sn * y, t * x * y + sn * z, t * y * y + cs, t * y * z - sn * x,
                    t * x * z - sn * y, t * y * z + sn * x, t * z * z + cs};
            double[] piv = t3(A.get("Bip01_" + ls[k] + "_UpperArm"));
            double[] rp = mv3(R, piv);
            double[] M = {R[0], R[1], R[2], piv[0] - rp[0], R[3], R[4], R[5], piv[1] - rp[1], R[6], R[7], R[8], piv[2] - rp[2], 0, 0, 0, 1};
            List<String> ossos = new ArrayList<>();
            for (String o : subarvore(pais, "Bip01_" + ls[k] + "_UpperArm")) {
                if (!o.endsWith("Nub")) {
                    ossos.add(o);
                }
            }
            for (Map.Entry<String, String> en : ladoDoProp.entrySet()) {
                if (en.getValue().equals(ls[k])) {
                    ossos.add(en.getKey());
                }
            }
            for (String b : ossos) {
                if (B.containsKey(b)) {
                    B.put(b, mul(M, A.get(b)));
                }
            }
        }
        return B;
    }

    static List<String> subarvore(Map<String, String> pais, String raiz) {
        Map<String, List<String>> filhos = new HashMap<>();
        for (Map.Entry<String, String> e : pais.entrySet()) {
            filhos.computeIfAbsent(e.getValue(), k -> new ArrayList<>()).add(e.getKey());
        }
        List<String> out = new ArrayList<>();
        List<String> pilha = new ArrayList<>();
        pilha.add(raiz);
        while (!pilha.isEmpty()) {
            String b = pilha.remove(0);
            out.add(b);
            List<String> f = filhos.get(b);
            if (f != null) {
                pilha.addAll(f);
            }
        }
        return out;
    }

    static final class Ombro {
        final boolean valido;
        final double[][] tU;
        final double[] aB;
        final double[] bB;

        Ombro(boolean valido, double[][] tU, double[] aB, double[] bB) {
            this.valido = valido;
            this.tU = tU;
            this.aB = aB;
            this.bB = bB;
        }
    }

    static double[] rotPara(double[] x0, double[] y0) {
        double[] x = unit(x0);
        double[] y = unit(y0);
        double[] k = cross(x, y);
        double sn = norma(k);
        if (sn < 1e-7) {
            return new double[]{1, 0, 0, 0, 1, 0, 0, 0, 1};
        }
        k = new double[]{k[0] / sn, k[1] / sn, k[2] / sn};
        double cs = dot(x, y);
        double[] K = {0, -k[2], k[1], k[2], 0, -k[0], -k[1], k[0], 0};
        double[] R = new double[9];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                R[3 * i + j] = (i == j ? 1.0 : 0.0) * cs + sn * K[3 * i + j] + (1 - cs) * k[i] * k[j];
            }
        }
        return R;
    }

    static double[] comRot(double[] m, double[] R, double[] t) {
        double[] Rm = rot(m);
        double[] o = m.clone();
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                o[4 * i + j] = R[3 * i] * Rm[j] + R[3 * i + 1] * Rm[3 + j] + R[3 * i + 2] * Rm[6 + j];
            }
            o[4 * i + 3] = t[i];
        }
        return o;
    }

    static void corrigirOmbro(Ombro o, Map<String, double[]> A) {
        if (o == null || !o.valido) {
            return;
        }
        String[] ls = {"L", "R"};
        for (int k = 0; k < 2; k++) {
            String s = ls[k];
            double[] C = A.get("Bip01_" + s + "_Clavicle");
            double[] U = A.get("Bip01_" + s + "_UpperArm");
            double[] F = A.get("Bip01_" + s + "_Forearm");
            double[] H = A.get("Bip01_" + s + "_Hand");
            if (C == null || U == null || F == null || H == null) {
                continue;
            }
            double[] u0 = t3(U);
            double[] f0 = t3(F);
            double[] hp = t3(H);
            double[] ct = mv3(rot(C), o.tU[k]);
            double[] s1 = {ct[0] + C[3], ct[1] + C[7], ct[2] + C[11]};
            double[] d = sub(s1, u0);
            double desvio = norma(d);
            double a0 = norma(sub(f0, u0));
            double b0 = norma(sub(hp, f0));
            double aB = o.aB[k];
            double bB = o.bB[k];
            if (desvio < JUSTO && Math.abs(a0 - aB) < JUSTO && Math.abs(b0 - bB) < JUSTO) {
                continue;
            }
            if (a0 < COLAPSO * aB || b0 < COLAPSO * bB) {
                continue;
            }
            double L0 = norma(sub(hp, u0));
            double r = L0 / (a0 + b0);
            double W = (1.0 - suave((r - R_INI) / (R_FIM - R_INI))) * (1.0 - suave((desvio - D_INI) / (D_FIM - D_INI)));
            if (W <= 0.0) {
                continue;
            }
            double[] sp = {u0[0] + W * d[0], u0[1] + W * d[1], u0[2] + W * d[2]};
            double a = a0 + W * (aB - a0);
            double b = b0 + W * (bB - b0);
            double[] lv = sub(hp, sp);
            double L = norma(lv);
            double[] uu = {lv[0] / L, lv[1] / L, lv[2] / L};
            if (L > a + b) {
                double kk = L / (a + b);
                a = a * kk;
                b = b * kk;
            }
            double[] w = cross(uu, new double[]{U[1], U[5], U[9]});
            double nw = norma(w);
            if (nw < PLANO) {
                continue;
            }
            double Lc = L;
            w = new double[]{w[0] / nw, w[1] / nw, w[2] / nw};
            double x = (a * a - b * b + Lc * Lc) / (2.0 * Lc);
            double hh = Math.sqrt(Math.max(a * a - x * x, 0.0));
            double[] e = {sp[0] + uu[0] * x + w[0] * hh, sp[1] + uu[1] * x + w[1] * hh, sp[2] + uu[2] * x + w[2] * hh};
            double[] Ru = rotPara(sub(f0, u0), sub(e, sp));
            double[] Rf = rotPara(sub(hp, f0), sub(hp, e));
            A.put("Bip01_" + s + "_UpperArm", comRot(U, Ru, sp));
            A.put("Bip01_" + s + "_Forearm", comRot(F, Rf, e));
        }
    }

    static final class Base {
        final PedRoupa.Esqueleto esq;
        final List<String[]> hier;
        final Map<String, double[]> bindJogo = new HashMap<>();
        final Repouso rep;
        final Ombro ombro;
        final boolean mulher;
        final boolean banca;

        Base(PedRoupa.Esqueleto esq, List<String[]> hier, boolean mulher, Ombro ombro) {
            this(esq, hier, mulher, ombro, true);
        }

        Base(PedRoupa.Esqueleto esq, List<String[]> hier, boolean mulher, Ombro ombro, boolean banca) {
            this.esq = esq;
            this.hier = hier;
            this.mulher = mulher;
            this.ombro = ombro;
            this.banca = banca;
            for (int b = 0; b < esq.nomes.length; b++) {
                bindJogo.put(esq.nomes[b], banca ? mul(ROTI, esq.mundo[b]) : esq.mundo[b].clone());
            }
            rep = new Repouso(bindJogo);
        }
    }

    static Map<String, double[]> sPose(Base bs, Map<String, double[]> A) {
        Map<String, double[]> S = new HashMap<>();
        for (String[] h : bs.hier) {
            String nm = h[0];
            String pai = h[1];
            if (A.containsKey(nm) && bs.bindJogo.containsKey(nm)) {
                S.put(nm, bs.banca ? mul(mul(mul(ROT, A.get(nm)), inv(bs.bindJogo.get(nm))), ROTI) : mul(A.get(nm), inv(bs.bindJogo.get(nm))));
            } else {
                double[] sp = pai == null ? null : S.get(pai);
                S.put(nm, sp != null ? sp : identidade());
            }
        }
        return S;
    }

    static Map<String, double[]> compor(Map<String, double[]> a, Map<String, double[]> b) {
        Map<String, double[]> out = new HashMap<>();
        java.util.Set<String> nomes = new java.util.HashSet<>(a.keySet());
        nomes.addAll(b.keySet());
        for (String n : nomes) {
            double[] x = a.get(n);
            double[] y = b.get(n);
            out.put(n, mul(x != null ? x : identidade(), y != null ? y : identidade()));
        }
        return out;
    }

    static Map<String, double[]> sDoClipe(Base bs, Clipe c, double fase, double kg, double forca) {
        Map<String, String> pais = new HashMap<>();
        for (int b = 0; b < c.nomes.length; b++) {
            pais.put(c.nomes[b], c.pai[b] >= 0 ? c.nomes[c.pai[b]] : null);
        }
        return sDaPose(bs, pose(c, fase), pais, kg, forca);
    }

    static Map<String, double[]> sDaPose(Base bs, Map<String, double[]> A, Map<String, String> pais, double kg, double forca) {
        if (bs.mulher) {
            corrigirOmbro(bs.ombro, A);
        }
        double graus = amplitude(kg, forca);
        if (graus > 0) {
            A = corrigirBraco(A, bs.rep, graus, pais);
        }
        return compor(sPose(bs, A), osso(bs.esq, kg, forca));
    }

    static Map<String, double[]> sRepouso(Base bs, double kg, double forca) {
        Map<String, double[]> s0 = osso(bs.esq, kg, forca);
        Map<String, double[]> out = new HashMap<>();
        for (int b = 0; b < bs.esq.nomes.length; b++) {
            double[] m = s0.get(bs.esq.nomes[b]);
            out.put(bs.esq.nomes[b], m != null ? m : identidade());
        }
        return out;
    }

    static Map<String, double[]> porNome(PedRoupa.Esqueleto e, double[][] s) {
        Map<String, double[]> out = new HashMap<>();
        for (int b = 0; b < e.nomes.length; b++) {
            out.put(e.nomes[b], s[b]);
        }
        return out;
    }

    static double[][] porIndice(PedRoupa.Esqueleto e, Map<String, double[]> s) {
        double[][] out = new double[e.nomes.length][];
        for (int b = 0; b < e.nomes.length; b++) {
            out[b] = matriz(e, s, e.nomes[b]);
        }
        return out;
    }

    static final double[] PADRAO_OMBRO = {15.85 / CM, 24.945 / CM, 24.945 / CM};

    static Ombro ombroDoEsqueleto(PedRoupa.Esqueleto e) {
        if (e.osso("SMB_Mandibula") < 0) {
            return new Ombro(false, null, null, null);
        }
        double[][] tU = new double[2][];
        double[] aB = new double[2];
        double[] bB = new double[2];
        boolean igual = true;
        String[] ls = {"L", "R"};
        for (int s = 0; s < 2; s++) {
            int c = e.osso("Bip01_" + ls[s] + "_Clavicle");
            int u = e.osso("Bip01_" + ls[s] + "_UpperArm");
            int f = e.osso("Bip01_" + ls[s] + "_Forearm");
            int h = e.osso("Bip01_" + ls[s] + "_Hand");
            if (c < 0 || u < 0 || f < 0 || h < 0 || e.pai[u] != c || e.pai[f] != u || e.pai[h] != f) {
                return new Ombro(false, null, null, null);
            }
            double[] ic = inv(e.mundo[c]);
            double[] iu = inv(e.mundo[u]);
            double[] iff = inv(e.mundo[f]);
            tU[s] = mv3(rot(ic), sub(t3(e.mundo[u]), t3(e.mundo[c])));
            aB[s] = norma(mv3(rot(iu), sub(t3(e.mundo[f]), t3(e.mundo[u]))));
            bB[s] = norma(mv3(rot(iff), sub(t3(e.mundo[h]), t3(e.mundo[f]))));
            igual &= Math.abs(norma(tU[s]) - PADRAO_OMBRO[0]) < JUSTO && Math.abs(aB[s] - PADRAO_OMBRO[1]) < JUSTO
                    && Math.abs(bB[s] - PADRAO_OMBRO[2]) < JUSTO;
        }
        return new Ombro(!igual, tU, aB, bB);
    }
}
