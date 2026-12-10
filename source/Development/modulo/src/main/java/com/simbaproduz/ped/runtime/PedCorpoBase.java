package com.simbaproduz.ped.runtime;

public final class PedCorpoBase {
    static final String METODO = "create";
    static final String HOMEM_DO_JOGO = "skinned/malebody";
    static final String MULHER_DO_JOGO = "skinned/femalebody";
    static final String HOMEM_DO_PED = "skinned/MaleBody.x";
    static final String MULHER_DO_PED = "skinned/FemaleBody.x";

    private PedCorpoBase() {
    }

    public static String malha(String nome) {
        if (HOMEM_DO_JOGO.equals(nome)) {
            return HOMEM_DO_PED;
        }
        if (MULHER_DO_JOGO.equals(nome)) {
            return MULHER_DO_PED;
        }
        return nome;
    }
}
