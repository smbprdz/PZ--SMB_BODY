package com.simbaproduz.ped.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import zombie.network.GameServer;

public final class PedRoupaAquecer {
    static final int[][] NIVEIS = {{4, 4}, {0, 1}, {3, 2}};
    static final int VOLTAS = 2;
    static final double FOLGA_CM = 0.8;
    static final long ESPERA_MS = 2_000L;
    static final long ESPERA_MAX_MS = 180_000L;
    static final long TETO_MS = 90_000L;
    static final int NADA = 0;
    static final int RODANDO = 1;
    static final int FEITO = 2;
    static final int DESISTIU = 3;
    private static final AtomicInteger ESTADO = new AtomicInteger(NADA);
    static volatile boolean ligado;
    static volatile String motivo = "";
    static volatile double ms;
    static volatile int voltas;

    private PedRoupaAquecer() {
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    public static void talvez() {
        if (!ligado || GameServer.server || !PedRoupaGancho.ligada() || ESTADO.get() != NADA) {
            return;
        }
        if (!ESTADO.compareAndSet(NADA, RODANDO)) {
            return;
        }
        Thread t = new Thread(PedRoupaAquecer::rodar, "SMB PED aquecer roupa");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    static void rodar() {
        ESTADO.set(RODANDO);
        long t0 = System.nanoTime();
        int feitas = 0;
        try {
            long ate = System.currentTimeMillis() + ESPERA_MAX_MS;
            long teto = Long.MAX_VALUE;
            while (true) {
                for (int v = 0; v < VOLTAS && System.nanoTime() < teto; v++) {
                    for (int[] gm : NIVEIS) {
                        for (boolean mulher : new boolean[]{false, true}) {
                            if (System.nanoTime() >= teto) {
                                motivo = "parou no teto de tempo";
                                break;
                            }
                            PedRoupa.Nivel nv = montar(mulher, gm[0], gm[1]);
                            if (nv == null || nv.regua == null || nv.neutro()) {
                                continue;
                            }
                            if (teto == Long.MAX_VALUE) {
                                teto = System.nanoTime() + TETO_MS * 1_000_000L;
                            }
                            aquecer(nv);
                            feitas++;
                        }
                    }
                }
                if (feitas > 0 || System.currentTimeMillis() > ate) {
                    break;
                }
                Thread.sleep(ESPERA_MS);
            }
            if (feitas == 0) {
                motivo = "sem corpo ou regua dos niveis";
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            motivo = "interrompido";
        } catch (Throwable erro) {
            motivo = "falhou: " + erro.getClass().getSimpleName();
        }
        voltas = feitas;
        ms = (System.nanoTime() - t0) / 1e6;
        ESTADO.set(feitas > 0 ? FEITO : DESISTIU);
        PedRoupaGancho.registrar(String.format(Locale.ROOT, "[SMB PED] roupa: conta aquecida em segundo plano, %d pecas de ensaio em %.0f ms%s", feitas, ms,
                motivo.isEmpty() ? "" : "; " + motivo));
    }

    static PedRoupa.Nivel montar(boolean mulher, int g, int m) {
        PedRoupa.Corpo c = PedRoupaGancho.corpo(mulher);
        PedRoupaGancho.Captura cap = PedRoupaGancho.captura(mulher, g, m);
        PedRoupaGancho.Captura normal = PedRoupaGancho.captura(mulher, PedRoupa.NORMAL, PedRoupa.NORMAL);
        PedRoupaGancho.FonteDaRegua fr = PedRoupaGancho.fonte;
        if (c == null || cap == null || normal == null || fr == null || cap.u.length != c.normal.p.length) {
            return null;
        }
        double[] p = cap.cm();
        double[] d = new double[p.length];
        for (int q = 0; q < d.length; q++) {
            d[q] = p[q] - c.normal.p[q];
        }
        try {
            PedRoupaRegua.Base bs = fr.base(mulher, c.esq);
            List<Map<String, double[]>> sn = bs == null ? null : fr.poses(bs, PedRoupa.KG[PedRoupa.NORMAL], PedRoupa.FORCA[PedRoupa.NORMAL]);
            List<Map<String, double[]>> sl = sn == null ? null : fr.poses(bs, PedRoupa.KG[g], PedRoupa.FORCA[m]);
            PedRoupaRegua.Corpo rc = sl == null ? null : fr.corpo(bs, mulher, normal, d);
            if (rc == null) {
                return null;
            }
            List<double[][]> in = new ArrayList<>();
            List<double[][]> il = new ArrayList<>();
            for (int q = 0; q < sl.size(); q++) {
                in.add(PedRoupaRegua.porIndice(c.esq, sn.get(q)));
                il.add(PedRoupaRegua.porIndice(c.esq, sl.get(q)));
            }
            return new PedRoupa.Nivel(c, g, m, d, in, il, rc, sl);
        } catch (RuntimeException e) {
            return null;
        }
    }

    static PedRoupa.Malha casca(PedRoupa.Malha corpo, double folga) {
        double[] nrm = new double[corpo.p.length];
        int[] f = corpo.f;
        double[] p = corpo.p;
        for (int t = 0; t + 2 < f.length; t += 3) {
            int a = 3 * f[t];
            int b = 3 * f[t + 1];
            int c = 3 * f[t + 2];
            double ux = p[b] - p[a];
            double uy = p[b + 1] - p[a + 1];
            double uz = p[b + 2] - p[a + 2];
            double vx = p[c] - p[a];
            double vy = p[c + 1] - p[a + 1];
            double vz = p[c + 2] - p[a + 2];
            double nx = uy * vz - uz * vy;
            double ny = uz * vx - ux * vz;
            double nz = ux * vy - uy * vx;
            for (int w : new int[]{a, b, c}) {
                nrm[w] += nx;
                nrm[w + 1] += ny;
                nrm[w + 2] += nz;
            }
        }
        double[] q = new double[p.length];
        for (int v = 0; v < p.length; v += 3) {
            double l = Math.sqrt(nrm[v] * nrm[v] + nrm[v + 1] * nrm[v + 1] + nrm[v + 2] * nrm[v + 2]);
            double s = l > 1e-12 ? folga / l : 0.0;
            q[v] = p[v] + nrm[v] * s;
            q[v + 1] = p[v + 1] + nrm[v + 1] * s;
            q[v + 2] = p[v + 2] + nrm[v + 2] * s;
        }
        return new PedRoupa.Malha(q, f, corpo.ossos, corpo.osso, corpo.peso);
    }

    static void aquecer(PedRoupa.Nivel nv) {
        PedRoupa.Malha roupa = casca(nv.corpo.normal, FOLGA_CM);
        PedRoupa.ajustar(nv, roupa, null);
        boolean[] sem = new boolean[roupa.n];
        for (int v = 0; v < roupa.n; v++) {
            double s = 0.0;
            for (double w : roupa.peso[v]) {
                s += w;
            }
            sem[v] = s <= 1e-9;
        }
        boolean[] coberto = PedRoupaCobertura.cobertos(nv.regua, nv.reguaPoses(), nv.reguaS, roupa.p, roupa.f, roupa.ossos, roupa.osso, roupa.peso, sem);
        PedRoupaCobertura.rasterizar(nv.regua, coberto);
    }

    static String estado() {
        int e = ESTADO.get();
        return "aquecer=" + (e == NADA ? "nada" : e == RODANDO ? "rodando" : e == FEITO ? "feito" : "desistiu") + ",aquecer_ms=" + Math.round(ms)
                + ",aquecer_pecas=" + voltas + (motivo.isEmpty() ? "" : ",aquecer_motivo=" + motivo.replace(',', ' ').replace(';', ' '));
    }

    static void zerar() {
        ESTADO.set(NADA);
        motivo = "";
        ms = 0.0;
        voltas = 0;
        ligado = false;
    }
}
