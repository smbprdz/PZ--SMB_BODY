package com.simbaproduz.ped.runtime;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import se.krka.kahlua.vm.KahluaTable;
import zombie.characters.IsoPlayer;
import zombie.characters.animals.IsoAnimal;
import zombie.characters.skills.PerkFactory;

public final class PedJogadores {
    public static final String CHAVE_GUARDADA = "SMBPedFicha";
    static final int SEM_CHAVE = Integer.MIN_VALUE;
    private static final Map<Integer, Integer> FICHAS = new ConcurrentHashMap<>();

    private PedJogadores() {
    }

    public record Decisao(int ficha, boolean anunciar, boolean guardar) {
    }

    static Decisao decidir(Integer anunciada, int guardada, double kg, int forca, boolean mulher) {
        return decidir(anunciada, guardada, kg, forca, mulher, null);
    }

    static Decisao decidir(Integer anunciada, int guardada, double kg, int forca, boolean mulher, Float altura) {
        int nova = PedFaixa.atualizar(guardada, kg, forca, mulher);
        if (altura != null) {
            nova = PedFaixa.comAltura(nova, altura);
        }
        return new Decisao(nova, anunciada == null || anunciada != nova, nova != guardada);
    }

    static int chave(int idDeRede, int numeroLocal) {
        if (idDeRede >= 0) {
            return idDeRede;
        }
        return numeroLocal >= 0 ? -1 - numeroLocal : SEM_CHAVE;
    }

    static int chave(IsoPlayer jogador) {
        return chave(jogador.getOnlineID(), jogador.getIndex());
    }

    public static int ficha(IsoPlayer jogador) {
        if (jogador instanceof IsoAnimal) {
            return 0;
        }
        return fichaDaChave(chave(jogador));
    }

    static int fichaDaChave(int chave) {
        Integer ficha = FICHAS.get(chave);
        return ficha == null ? 0 : ficha;
    }

    public static int atualizar(IsoPlayer jogador) {
        return atualizar(jogador, null);
    }

    static int atualizar(IsoPlayer jogador, Float altura) {
        if (jogador == null || jogador instanceof IsoAnimal || jogador.isDead()) {
            return 0;
        }
        int chave = chave(jogador);
        if (chave == SEM_CHAVE) {
            return 0;
        }
        KahluaTable dados = jogador.getModData();
        int guardada = dados.rawget(CHAVE_GUARDADA) instanceof Double valor ? valor.intValue() : 0;
        Decisao decisao = decidir(FICHAS.get(chave), guardada, jogador.getNutrition().getWeight(),
                jogador.getPerkLevel(PerkFactory.Perks.Strength), jogador.isFemale(), altura);
        if (decisao.guardar()) {
            dados.rawset(CHAVE_GUARDADA, Double.valueOf(decisao.ficha()));
        }
        if (!decisao.anunciar()) {
            return 0;
        }
        guardar(chave, decisao.ficha());
        return decisao.ficha();
    }

    public static boolean receber(int chave, int ficha) {
        if (chave == SEM_CHAVE || !PedFaixa.valida(ficha)) {
            return false;
        }
        guardar(chave, ficha);
        return true;
    }

    private static void guardar(int chave, int ficha) {
        int antiga = fichaDaChave(chave);
        PedNiveis.aoMudarDeFicha(chave, antiga, ficha);
        PedPintura.aoMudarDeFicha(chave, antiga, ficha);
        FICHAS.put(chave, ficha);
    }

    static void esquecer() {
        FICHAS.clear();
    }
}
