package com.simbaproduz.ped.runtime;

public final class PedRegua {
    public static final double[] KG_ABAIXO = {57.5, 72.5};
    public static final double[] KG_ACIMA = {86.25, 98.75};
    public static final double[] FORCA_ABAIXO = {1.25, 3.75};
    public static final double[] FORCA_ACIMA = {6.25, 8.75};
    public static final double HISTERESE_KG = 2.0;
    public static final double HISTERESE_FORCA = 0.0;
    public static final double PASSO_KG = 0.5;
    public static final double ALTURA_ZUMBI_MIN = 0.94;
    public static final double ALTURA_ZUMBI_MAX = 1.06;
    public static final double ALTURA_ZUMBI_DESVIO = 0.025;
    public static final boolean ALTURA_ZUMBI_ABRE = false;
    public static final float ALTURA_JOGADOR = 1.0f;
    public static final float ALTURA_KATE = 0.94f;
    public static final int CORPO_SMB = 0;
    public static final int CORPO_VANILLA = 1;
    public static final int CORPO_TERCEIRO = 2;
    public static final int CORPO_PADRAO = CORPO_SMB;
    public static final boolean MALHA_SO_ACIMA_DO_NORMAL = false;

    private PedRegua() {
    }
}
