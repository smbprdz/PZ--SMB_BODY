package com.simbaproduz.ped.runtime;

import java.util.Locale;

public final class PedFaixa {
    public static final int BIT_FICHA = 1 << 30;
    static final double KG_BASE = 30.0;
    static final double ALTURA_BASE = 0.80;
    static final double ALTURA_PASSO = 0.005;
    static final int FORCA_MAX = 10;
    private static final int KG_MASCARA = 0xFF;
    private static final int FORCA_CASA = 8;
    private static final int FORCA_MASCARA = 0xF;
    private static final int ALTURA_CASA = 12;
    private static final int ALTURA_MASCARA = 0x7F;
    private static final int MULHER_CASA = 19;
    private static final int GORDURA_CASA = 20;
    private static final int MUSCULO_CASA = 23;
    private static final int NIVEL_MASCARA = 0x7;
    private static final int CORPO_CASA = 26;
    private static final int CORPO_MASCARA = 0x3;
    private static final int RESERVA = 0x3 << 28;
    private static final String[] NOMES_DE_GORDURA = {"magro", "normal", "gordo"};
    private static final String[] NOMES_DE_MUSCULO = {"fraco", "normal", "forte"};

    private PedFaixa() {
    }

    public record Faixa(int gordura, int niveisDeGordura, int musculo, int niveisDeMusculo, double kg, double forca,
                        float altura, boolean mulher, int corpo, boolean jogador) {
        public double g() {
            double t = kg >= PedFisico.KG_NORMAL
                    ? (kg - PedFisico.KG_NORMAL) / (PedFisico.KG_GORDO - PedFisico.KG_NORMAL)
                    : (kg - PedFisico.KG_NORMAL) / (PedFisico.KG_NORMAL - PedFisico.KG_MAGRO);
            return limitar(t, -1.0, 1.0);
        }

        public double m() {
            return limitar((forca - PedFisico.FORCA_NORMAL) / 5.0, -1.0, 1.0);
        }

        public boolean malhaPorNivel() {
            return corpo == PedRegua.CORPO_SMB;
        }

        public String nome() {
            return nomeDoNivel(gordura, niveisDeGordura, NOMES_DE_GORDURA, "g") + "_"
                    + nomeDoNivel(musculo, niveisDeMusculo, NOMES_DE_MUSCULO, "m");
        }

        public String texto() {
            return String.format(Locale.ROOT,
                    "nome=%s;g=%d/%d;m=%d/%d;kg=%.1f;forca=%.1f;altura=%.3f;mulher=%d;corpo=%d;jogador=%d", nome(), gordura,
                    niveisDeGordura, musculo, niveisDeMusculo, kg, forca, altura, mulher ? 1 : 0, corpo, jogador ? 1 : 0);
        }
    }

    private static String nomeDoNivel(int nivel, int niveis, String[] nomes, String prefixo) {
        return niveis == nomes.length ? nomes[nivel] : prefixo + nivel;
    }

    static double limitar(double valor, double minimo, double maximo) {
        return Math.min(Math.max(valor, minimo), maximo);
    }

    public static int niveisDeGordura() {
        return PedRegua.KG_ABAIXO.length + PedRegua.KG_ACIMA.length + 1;
    }

    public static int niveisDeMusculo() {
        return PedRegua.FORCA_ABAIXO.length + PedRegua.FORCA_ACIMA.length + 1;
    }

    private static int abaixo(double valor, double[] cortes, double folga) {
        int total = 0;
        for (double corte : cortes) {
            if (valor <= corte + folga) {
                total++;
            }
        }
        return total;
    }

    private static int acima(double valor, double[] cortes, double folga) {
        int total = 0;
        for (double corte : cortes) {
            if (valor >= corte - folga) {
                total++;
            }
        }
        return total;
    }

    static int nivel(double valor, double[] cortesAbaixo, double[] cortesAcima, double histerese, int anterior) {
        int normal = cortesAbaixo.length;
        int total = cortesAbaixo.length + cortesAcima.length + 1;
        int direto = normal - abaixo(valor, cortesAbaixo, 0.0) + acima(valor, cortesAcima, 0.0);
        if (anterior < 0 || anterior >= total || anterior == direto || histerese <= 0.0) {
            return direto;
        }
        int grudado = normal - abaixo(valor, cortesAbaixo, histerese) + acima(valor, cortesAcima, histerese);
        int d = direto - normal;
        int g = grudado - normal;
        int a = anterior - normal;
        if (a > 0 && a > d && g > 0) {
            return normal + Math.max(d, Math.min(a, g));
        }
        if (a < 0 && a < d && g < 0) {
            return normal + Math.min(d, Math.max(a, g));
        }
        return direto;
    }

    public static int gorduraDoPeso(double kg, int anterior) {
        return nivel(kg, PedRegua.KG_ABAIXO, PedRegua.KG_ACIMA, PedRegua.HISTERESE_KG, anterior);
    }

    public static int musculoDaForca(double forca, int anterior) {
        return nivel(forca, PedRegua.FORCA_ABAIXO, PedRegua.FORCA_ACIMA, PedRegua.HISTERESE_FORCA, anterior);
    }

    public static boolean explicita(int semente) {
        return semente > 0 && (semente & BIT_FICHA) != 0;
    }

    public static boolean valida(int ficha) {
        return explicita(ficha) && (ficha & RESERVA) == 0 && forcaDaFicha(ficha) <= FORCA_MAX
                && gordura(ficha) < niveisDeGordura() && musculo(ficha) < niveisDeMusculo()
                && corpo(ficha) <= PedRegua.CORPO_TERCEIRO;
    }

    public static int ficha(double kg, int forca, float altura, boolean mulher, int gordura, int musculo, int corpo) {
        int q = (int) Math.round((limitar(kg, KG_BASE, KG_BASE + KG_MASCARA * PedRegua.PASSO_KG) - KG_BASE)
                / PedRegua.PASSO_KG);
        int a = (int) Math.round((limitar(altura, ALTURA_BASE, ALTURA_BASE + ALTURA_MASCARA * ALTURA_PASSO)
                - ALTURA_BASE) / ALTURA_PASSO);
        int f = (int) limitar(forca, 0, FORCA_MAX);
        return BIT_FICHA | (q & KG_MASCARA) | (f & FORCA_MASCARA) << FORCA_CASA | (a & ALTURA_MASCARA) << ALTURA_CASA
                | (mulher ? 1 : 0) << MULHER_CASA | (gordura & NIVEL_MASCARA) << GORDURA_CASA
                | (musculo & NIVEL_MASCARA) << MUSCULO_CASA | (corpo & CORPO_MASCARA) << CORPO_CASA;
    }

    public static double kg(int ficha) {
        return KG_BASE + (ficha & KG_MASCARA) * PedRegua.PASSO_KG;
    }

    private static int forcaDaFicha(int ficha) {
        return ficha >>> FORCA_CASA & FORCA_MASCARA;
    }

    public static double forca(int ficha) {
        return forcaDaFicha(ficha);
    }

    public static float altura(int ficha) {
        return (float) (ALTURA_BASE + (ficha >>> ALTURA_CASA & ALTURA_MASCARA) * ALTURA_PASSO);
    }

    public static boolean mulher(int semente) {
        return explicita(semente) ? (semente >>> MULHER_CASA & 1) != 0 : semente < 0;
    }

    public static int gordura(int ficha) {
        return ficha >>> GORDURA_CASA & NIVEL_MASCARA;
    }

    public static int musculo(int ficha) {
        return ficha >>> MUSCULO_CASA & NIVEL_MASCARA;
    }

    public static int corpo(int ficha) {
        return ficha >>> CORPO_CASA & CORPO_MASCARA;
    }

    public static int comCorpo(int ficha, int corpo) {
        return ficha & ~(CORPO_MASCARA << CORPO_CASA) | (corpo & CORPO_MASCARA) << CORPO_CASA;
    }

    public static int comAltura(int ficha, float altura) {
        return ficha(kg(ficha), forcaDaFicha(ficha), altura, mulher(ficha), gordura(ficha), musculo(ficha), corpo(ficha));
    }

    static int atualizar(int anterior, double kgReal, int forcaReal, boolean mulher) {
        boolean tem = valida(anterior);
        double kg = limitar(kgReal, KG_BASE, KG_BASE + KG_MASCARA * PedRegua.PASSO_KG);
        int forca = (int) limitar(forcaReal, 0, FORCA_MAX);
        double publicado = tem ? kg(anterior) : kg;
        double novoKg = tem && Math.abs(kg - publicado) < PedRegua.PASSO_KG ? publicado : kg;
        int gordura = gorduraDoPeso(kg, tem ? gordura(anterior) : -1);
        int musculo = musculoDaForca(forca, tem ? musculo(anterior) : -1);
        float altura = tem ? altura(anterior) : PedRegua.ALTURA_JOGADOR;
        int corpo = tem ? corpo(anterior) : PedRegua.CORPO_PADRAO;
        return ficha(novoKg, forca, altura, mulher, gordura, musculo, corpo);
    }

    public static Faixa daFicha(int ficha) {
        if (!valida(ficha)) {
            return null;
        }
        return new Faixa(gordura(ficha), niveisDeGordura(), musculo(ficha), niveisDeMusculo(), kg(ficha), forca(ficha),
                altura(ficha), mulher(ficha), corpo(ficha), true);
    }

    public static Faixa doSorteio(double kg, double forca, float altura, boolean mulher) {
        return new Faixa(gorduraDoPeso(kg, -1), niveisDeGordura(), musculoDaForca(forca, -1), niveisDeMusculo(), kg,
                forca, altura, mulher, PedRegua.CORPO_PADRAO, false);
    }
}
