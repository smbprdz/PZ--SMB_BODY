package com.simbaproduz.ped.runtime;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLongArray;
import org.lwjgl.util.vector.Matrix4f;
import zombie.audio.parameters.ParameterZombieState;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.network.GameServer;

public final class PedZumbiBoca {
    static final int CAIDA = 0;
    static final int FROUXA = 1;
    static final int ROSNADO = 2;
    static final int TORTA = 3;
    static final int TRINCADA = 4;
    static final String[] NOMES_DAS_POSES = {"z_caida", "z_frouxa", "z_rosnado", "z_torta", "z_trincada"};
    static final double[][] POSES = {
        {17.0, -0.18, 0.0, -0.32, -0.18, 0.0, -0.32, 0.0, 0.08, 0.0, -0.36},
        {7.0, -0.08, 0.0, -0.34, -0.08, 0.0, -0.34, 0.0, 0.0, 0.0, -0.36},
        {9.0, 0.52, -0.10, -0.42, 0.52, -0.10, -0.42, 0.0, 0.36, 0.0, -0.46},
        {12.0, 0.50, -0.10, -0.50, -0.16, 0.0, -0.10, 0.0, 0.22, 0.0, -0.38},
        {2.0, 0.52, -0.10, -0.20, 0.52, -0.10, -0.20, 0.0, 0.40, 0.0, -0.50}};
    static final double[] GRITO = {17.0, 0.30, -0.05, -0.40, 0.30, -0.05, -0.40, 0.0, 0.36, 0.0, -0.46};
    static final int[][] BOCAS = {{CAIDA, FROUXA}, {ROSNADO, TORTA}, {TORTA, CAIDA}, {TRINCADA, ROSNADO}};
    static final int CAMPO_BOCA = 4;
    static final int CAMPO_RITMO = 7;
    static final int CAMPO_FASE = 8;
    static final int PESO_DA_PRIMEIRA = 65;
    static final int GEMIDO = 0;
    static final int ROSNA = 1;
    static final int MORDE = 2;
    static final int MASTIGA = 3;
    static final int SOLTA = 4;
    static final int CALADA = 5;
    static final String[] NOMES_DOS_ESTADOS = {"gemido", "rosnado", "mordida", "mastiga", "solta", "calada"};
    static final double GEMIDO_MIN_S = 2.4;
    static final double GEMIDO_FAIXA_S = 1.6;
    static final double GEMIDO_PISO = 0.25;
    static final double GRITO_S = 0.6;
    static final double GRITO_SOBE_S = 0.12;
    static final double GRITO_DESCE_S = 0.15;
    static final double ROSNA_HZ = 6.0;
    static final double ROSNA_PISO = 0.8;
    static final double MORDIDA_S = 0.55;
    static final double MORDIDA_ABRE = 0.55;
    static final double MORDIDA_FECHA = 0.70;
    static final double MASTIGA_S = 0.45;
    static final double MASTIGA_PISO = 0.35;
    static final double SOLTA_ABRE = 0.8;
    static final double SUAVE_S = 0.05;
    static final double FECHADA = 0.05;
    static final double DT_MAX = 0.25;
    static final double PRIMEIRO_DT = 1.0 / 30.0;
    static final double MANDIBULA_MAX = 17.0;
    static final int MAXIMO = 24;
    private static final ParameterZombieState.State[] ESTADOS_DO_JOGO = ParameterZombieState.State.values();
    private static final Object TRAVA = new Object();
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(6);
    static final int[] DA_LEITURA = daLeitura();
    private static volatile Boca[] bocas = new Boca[0];
    private static volatile boolean ligada = true;
    private static volatile boolean quebrada;

    private PedZumbiBoca() {
    }

    static final class Boca {
        final WeakReference<Object> dono;
        final int semente;
        final int pose;
        final int corpo;
        final double fase;
        final double periodo;
        final PedRosto.Rosto r;
        final double[] alvo = new double[11];
        final double[] atual = new double[11];
        final Matrix4f[] matrizes = new Matrix4f[8];
        SkinningData dados;
        PedRosto.Esqueleto esqueleto;
        int estado = -1;
        double desde;
        double ultimo = -1.0;
        long quadros;

        Boca(Object dono, int semente) {
            this.dono = new WeakReference<>(dono);
            this.semente = semente;
            this.pose = pose(semente);
            this.corpo = PedRosto.corpoDe(PedFaixa.mulher(semente));
            this.fase = unidade(PedPintura.campo(semente, CAMPO_FASE));
            this.periodo = GEMIDO_MIN_S + GEMIDO_FAIXA_S * unidade(PedPintura.campo(semente, CAMPO_RITMO));
            this.r = new PedRosto.Rosto(dono, semente);
        }
    }

    public static void ligar(boolean valor) {
        ligada = valor;
    }

    public static boolean ligada() {
        return ligada;
    }

    static double unidade(int h) {
        return Integer.toUnsignedLong(h) * 0x1.0p-32;
    }

    static int caraDaSemente(int semente) {
        PedFisico.Fisico f = PedFisico.fisico(semente);
        int celula = PedPintura.celula(PedFaixa.gorduraDoPeso(f.kg(), -1), PedFaixa.musculoDaForca(f.forca(), -1));
        return PedPintura.cara(PedPintura.sorteio(semente, celula / 3));
    }

    static int pose(int semente) {
        int cara = caraDaSemente(semente);
        return BOCAS[cara][Integer.remainderUnsigned(PedPintura.campo(semente, CAMPO_BOCA), PedPintura.CEM) < PESO_DA_PRIMEIRA ? 0 : 1];
    }

    static boolean fala(int semente) {
        return semente != 0 && !PedFaixa.explicita(semente) && !PedPintura.vanilla(semente) && PedPintura.zumbiLigado();
    }

    static int estadoDoIndice(int indice) {
        return switch (indice) {
            case 1 -> MASTIGA;
            case 3 -> ROSNA;
            case 4, 5, 6, 12 -> MORDE;
            case 7, 8, 9, 10, 11, 13 -> SOLTA;
            default -> GEMIDO;
        };
    }

    static int estadoDoJogo(ParameterZombieState p) {
        for (ParameterZombieState.State s : ESTADOS_DO_JOGO) {
            if (p.isState(s)) {
                return estadoDoIndice(s.ordinal());
            }
        }
        return GEMIDO;
    }

    static double fracao(double x) {
        return x - Math.floor(x);
    }

    static double onda(double fase) {
        return 0.5 - 0.5 * PedRosto.cosseno(2.0 * Math.PI * fase);
    }

    static void vezes(double[] saida, double[] pose, double k) {
        for (int i = 0; i < 11; i++) {
            saida[i] = pose[i] * k;
        }
    }

    static void entre(double[] saida, double[] a, double[] b, double t) {
        for (int i = 0; i < 11; i++) {
            saida[i] = a[i] + (b[i] - a[i]) * t;
        }
    }

    static void alvo(double[] saida, int pose, int estado, double t, double agora, double fase, double periodo) {
        double[] base = POSES[pose];
        switch (estado) {
            case GEMIDO -> {
                double o = onda(fracao(agora / periodo + fase));
                vezes(saida, base, GEMIDO_PISO + (1.0 - GEMIDO_PISO) * o * o);
            }
            case ROSNA -> {
                double tremor = ROSNA_PISO + (1.0 - ROSNA_PISO) * onda(fracao(agora * ROSNA_HZ + fase));
                vezes(saida, POSES[ROSNADO], tremor);
                if (t < GRITO_S) {
                    double sobe = Math.min(t / GRITO_SOBE_S, 1.0);
                    double desce = Math.min(Math.max((GRITO_S - t) / GRITO_DESCE_S, 0.0), 1.0);
                    entre(saida, saida, GRITO, PedRosto.ease(3, Math.min(sobe, desce)));
                }
            }
            case MORDE -> {
                double c = fracao(t / MORDIDA_S);
                if (c < MORDIDA_ABRE) {
                    vezes(saida, GRITO, PedRosto.ease(3, c / MORDIDA_ABRE));
                } else if (c < MORDIDA_FECHA) {
                    entre(saida, GRITO, POSES[TRINCADA], PedRosto.ease(2, (c - MORDIDA_ABRE) / (MORDIDA_FECHA - MORDIDA_ABRE)));
                } else {
                    vezes(saida, POSES[TRINCADA], 1.0);
                }
            }
            case MASTIGA -> vezes(saida, POSES[FROUXA], MASTIGA_PISO + (1.0 - MASTIGA_PISO) * onda(fracao(agora / MASTIGA_S + fase)));
            case SOLTA -> vezes(saida, POSES[FROUXA], SOLTA_ABRE);
            default -> vezes(saida, base, 0.0);
        }
        saida[0] = Math.min(Math.max(saida[0], 0.0), MANDIBULA_MAX);
    }

    static boolean passo(Boca b, int estado, double agora) {
        double dt = b.ultimo < 0.0 ? PRIMEIRO_DT : Math.min(Math.max(agora - b.ultimo, 0.0), DT_MAX);
        b.ultimo = agora;
        if (estado != b.estado) {
            b.estado = estado;
            b.desde = agora;
        }
        alvo(b.alvo, b.pose, estado, agora - b.desde, agora, b.fase, b.periodo);
        double k = 1.0 - Math.exp(-dt / SUAVE_S);
        double maior = 0.0;
        for (int i = 0; i < 11; i++) {
            b.atual[i] += (b.alvo[i] - b.atual[i]) * k;
            maior = Math.max(maior, Math.abs(b.atual[i]));
        }
        b.quadros++;
        return maior > FECHADA;
    }

    static void escrever(Matrix4f[] alvo, PedRosto.Esqueleto e, PedRosto.Rosto r) {
        double[] m = r.locais;
        PedRosto.ler(alvo[0], r.velha);
        for (int k = 0; k < 4; k++) {
            PedRosto.mul3x4(r.velha, 0, m, 12 * k, r.tmp, 0);
            PedRosto.gravar(r.tmp, 0, alvo[1 + k]);
            if (k == 0) {
                System.arraycopy(r.tmp, 0, r.tmp2, 0, 12);
            }
        }
        if (e.labioNaMandibula) {
            PedRosto.mul3x4(r.tmp2, 0, m, 48, r.tmp, 0);
        } else {
            PedRosto.mul3x4(m, 0, m, 48, r.tmp2, 0);
            PedRosto.mul3x4(r.velha, 0, r.tmp2, 0, r.tmp, 0);
        }
        PedRosto.gravar(r.tmp, 0, alvo[5]);
    }

    static void locaisDaBoca(double[] boca, double[] m) {
        double[] ex = PedRosto.EX;
        double[] ey = PedRosto.EY;
        double[] ez = PedRosto.EZ;
        double g = boca[0];
        double fator = (1.0 - PedRosto.CURVA) + PedRosto.CURVA * g / 13.0;
        double fr = PedRosto.FRENTE * g * fator;
        double bx = PedRosto.BAIXO * g * fator;
        PedRosto.girar(ex, -g, m, 0);
        PedRosto.pivo(m, 0, PedRosto.ATM, 0.01 * (fr * ey[0] - bx * ez[0]), 0.01 * (fr * ey[1] - bx * ez[1]), 0.01 * (fr * ey[2] - bx * ez[2]));
        PedRosto.translacao(m, 12, 0.01 * (boca[1] * ex[0] + boca[2] * ey[0] + boca[3] * ez[0]),
                0.01 * (boca[1] * ex[1] + boca[2] * ey[1] + boca[3] * ez[1]), 0.01 * (boca[1] * ex[2] + boca[2] * ey[2] + boca[3] * ez[2]));
        PedRosto.translacao(m, 24, 0.01 * (-boca[4] * ex[0] + boca[5] * ey[0] + boca[6] * ez[0]),
                0.01 * (-boca[4] * ex[1] + boca[5] * ey[1] + boca[6] * ez[1]), 0.01 * (-boca[4] * ex[2] + boca[5] * ey[2] + boca[6] * ez[2]));
        PedRosto.translacao(m, 36, 0.01 * (boca[7] * ey[0] + boca[8] * ez[0]), 0.01 * (boca[7] * ey[1] + boca[8] * ez[1]),
                0.01 * (boca[7] * ey[2] + boca[8] * ez[2]));
        double lx = 0.01 * (boca[9] * ey[0] + boca[10] * ez[0]);
        double ly = 0.01 * (boca[9] * ey[1] + boca[10] * ez[1]);
        double lz = 0.01 * (boca[9] * ey[2] + boca[10] * ez[2]);
        PedRosto.translacao(m, 48, m[0] * lx + m[4] * ly + m[8] * lz, m[1] * lx + m[5] * ly + m[9] * lz, m[2] * lx + m[6] * ly + m[10] * lz);
    }

    static int[] daLeitura() {
        int[] d = new int[PedOssosDoRosto.OSSOS.length];
        for (int k = 0; k < d.length; k++) {
            d[k] = -1;
            for (int i = 0; i < 5; i++) {
                if (PedRosto.OSSOS[i].equals(PedOssosDoRosto.OSSOS[k])) {
                    d[k] = i;
                }
            }
        }
        return d;
    }

    public static boolean mandado(Object zumbi, double[] saida) {
        Boca b = achar(zumbi);
        if (b == null) {
            return false;
        }
        mandadoDa(b.r.locais, saida);
        return true;
    }

    static void mandadoDa(double[] m, double[] saida) {
        double[] composto = new double[12];
        PedRosto.mul3x4(m, 0, m, 48, composto, 0);
        for (int k = 0; k < DA_LEITURA.length; k++) {
            int i = DA_LEITURA[k];
            double[] fonte = i == 4 ? composto : m;
            int o = i == 4 ? 0 : 12 * i;
            for (int x = 0; x < 3; x++) {
                saida[3 * k + x] = i < 0 ? Double.NaN : fonte[o + 4 * x + 3];
            }
        }
    }

    static void posarNasMatrizes(Boca b, PedRosto.Esqueleto e, Matrix4f[] alvo) {
        locaisDaBoca(b.atual, b.r.locais);
        escrever(alvo, e, b.r);
    }

    static Boca achar(Object dono) {
        Boca[] lista = bocas;
        for (Boca b : lista) {
            if (b.dono.get() == dono) {
                return b;
            }
        }
        return null;
    }

    static Boca registrar(Object dono, int semente) {
        synchronized (TRAVA) {
            Boca b = achar(dono);
            if (b != null) {
                return b;
            }
            List<Boca> vivas = new ArrayList<>();
            for (Boca x : bocas) {
                if (x.dono.get() != null) {
                    vivas.add(x);
                }
            }
            if (vivas.size() >= MAXIMO) {
                CONTAGEM.incrementAndGet(4);
                bocas = vivas.toArray(new Boca[0]);
                return null;
            }
            b = new Boca(dono, semente);
            vivas.add(b);
            bocas = vivas.toArray(new Boca[0]);
            CONTAGEM.incrementAndGet(1);
            return b;
        }
    }

    static void soltar(Boca b) {
        synchronized (TRAVA) {
            List<Boca> ficam = new ArrayList<>();
            for (Boca x : bocas) {
                if (x != b && x.dono.get() != null) {
                    ficam.add(x);
                }
            }
            bocas = ficam.toArray(new Boca[0]);
            CONTAGEM.incrementAndGet(2);
        }
    }

    static void limpar() {
        synchronized (TRAVA) {
            bocas = new Boca[0];
        }
        ligada = true;
        quebrada = false;
        for (int i = 0; i < CONTAGEM.length(); i++) {
            CONTAGEM.set(i, 0L);
        }
    }

    static int abertas() {
        return bocas.length;
    }

    public static void posar(AnimationPlayer jogador) {
        if (!ligada || quebrada || jogador == null || GameServer.server) {
            return;
        }
        if (!(jogador.getIsoGameCharacter() instanceof IsoZombie zumbi)) {
            return;
        }
        try {
            boolean voz = zumbi.vocalEvent != 0L;
            Boca b = achar(zumbi);
            if (b == null) {
                if (!voz) {
                    return;
                }
                int semente = PedFisico.semente(zumbi);
                if (!fala(semente) || (b = registrar(zumbi, semente)) == null) {
                    return;
                }
            }
            SkinningData dados = jogador.getSkinningData();
            if (dados == null) {
                return;
            }
            if (b.dados != dados) {
                b.esqueleto = PedRosto.esqueleto(dados);
                b.dados = dados;
            }
            PedRosto.Esqueleto e = b.esqueleto;
            if (e == null || e.maior >= jogador.getModelTransformsCount()) {
                return;
            }
            boolean aberta = passo(b, voz ? estadoDoJogo(zumbi.parameterZombieState) : CALADA, PedRosto.relogio());
            if (!aberta && !voz) {
                soltar(b);
                return;
            }
            Matrix4f[] alvo = b.matrizes;
            alvo[0] = jogador.getModelTransformAt(e.cabeca);
            for (int k = 0; k < 7; k++) {
                alvo[1 + k] = jogador.getModelTransformAt(e.ossos[k]);
            }
            posarNasMatrizes(b, e, alvo);
            CONTAGEM.incrementAndGet(0);
        } catch (Throwable erro) {
            quebrada = true;
            CONTAGEM.incrementAndGet(3);
            PedFisico.avisar(erro);
        }
    }

    public static String descrever(Object zumbi) {
        Boca b = achar(zumbi);
        if (b == null) {
            return null;
        }
        return String.format(Locale.ROOT, "pose=%s;estado=%s;mandibula=%.2f;quadros=%d;periodo=%.2f", NOMES_DAS_POSES[b.pose],
                b.estado < 0 ? "nenhum" : NOMES_DOS_ESTADOS[b.estado], b.atual[0], b.quadros, b.periodo);
    }

    public static String contagem() {
        return "boca_quadros=" + CONTAGEM.get(0) + ";boca_abertas=" + CONTAGEM.get(1) + ";boca_soltas=" + CONTAGEM.get(2) + ";boca_falhas="
                + CONTAGEM.get(3) + ";boca_cheia=" + CONTAGEM.get(4) + ";bocas=" + bocas.length + ";ligada=" + ligada;
    }
}
