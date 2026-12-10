package com.simbaproduz.ped.runtime;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLongArray;
import zombie.ai.State;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.Model;

public final class PedTrocaSegura {
    static final Set<String> PERMITIDOS = Set.of("IdleState", "PlayerMovementState");
    static final int ADIADAS = 0;
    static final int LIBERADAS = 1;
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(2);
    private static final Set<IsoPlayer> PENDENTES = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));
    private static volatile Field campoDoAnimador;
    private static volatile boolean campoProcurado;

    private PedTrocaSegura() {
    }

    static boolean podeTrocar(String estado, boolean caindo, boolean atacando) {
        return estado != null && PERMITIDOS.contains(estado) && !caindo && !atacando;
    }

    static String estadoDe(IsoGameCharacter personagem) {
        State estado = personagem.getCurrentState();
        return estado == null ? null : estado.getClass().getSimpleName();
    }

    static boolean podeTrocarAgora(IsoPlayer jogador) {
        return podeTrocar(estadoDe(jogador), jogador.isbFalling(), jogador.isAttackStarted());
    }

    static Field campoDoAnimador() {
        if (!campoProcurado) {
            try {
                Field f = IsoGameCharacter.class.getDeclaredField("animPlayer");
                f.setAccessible(true);
                campoDoAnimador = f;
            } catch (ReflectiveOperationException | RuntimeException erro) {
                campoDoAnimador = null;
            }
            campoProcurado = true;
        }
        return campoDoAnimador;
    }

    static Model modeloAtual(IsoGameCharacter personagem) {
        Field f = campoDoAnimador();
        if (f == null) {
            return null;
        }
        try {
            return f.get(personagem) instanceof AnimationPlayer animador ? animador.getModel() : null;
        } catch (IllegalAccessException | IllegalArgumentException erro) {
            return null;
        }
    }

    public static Model escolher(Model escolhido, IsoGameCharacter personagem) {
        if (!(personagem instanceof IsoPlayer jogador)) {
            return escolhido;
        }
        Model atual = modeloAtual(jogador);
        if (atual == null || atual == escolhido || podeTrocarAgora(jogador)) {
            return escolhido;
        }
        PENDENTES.add(jogador);
        CONTAGEM.incrementAndGet(ADIADAS);
        return atual;
    }

    static int quadro() {
        if (PENDENTES.isEmpty()) {
            return 0;
        }
        List<IsoPlayer> prontos = new ArrayList<>();
        synchronized (PENDENTES) {
            for (IsoPlayer jogador : PENDENTES) {
                if (jogador.isDead() || podeTrocarAgora(jogador)) {
                    prontos.add(jogador);
                }
            }
            prontos.forEach(PENDENTES::remove);
        }
        for (IsoPlayer jogador : prontos) {
            if (!jogador.isDead()) {
                jogador.resetModelNextFrame();
                CONTAGEM.incrementAndGet(LIBERADAS);
            }
        }
        return prontos.size();
    }

    static String resumo() {
        return "troca_adiada=" + CONTAGEM.get(ADIADAS) + "/" + CONTAGEM.get(LIBERADAS) + "/" + PENDENTES.size();
    }
}
