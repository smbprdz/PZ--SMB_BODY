package com.simbaproduz.ped.runtime;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;

public final class PedFilaDeRefazer {
    static final int LOTE = 3;

    interface Alvo {
        boolean local(Object personagem);

        void refazer(Object personagem);
    }

    static final class Fila {
        private final ArrayDeque<Object> ordem = new ArrayDeque<>();
        private final Set<Object> dentro = Collections.newSetFromMap(new IdentityHashMap<>());
        private final int lote;
        private final Alvo alvo;
        long imediatos;
        long enfileirados;
        long refeitos;
        long descartados;
        int maior;

        Fila(int lote, Alvo alvo) {
            this.lote = lote;
            this.alvo = alvo;
        }

        synchronized void pedir(Object personagem) {
            if (personagem == null) {
                return;
            }
            if (alvo.local(personagem)) {
                if (dentro.remove(personagem)) {
                    ordem.remove(personagem);
                }
                alvo.refazer(personagem);
                imediatos++;
                return;
            }
            if (dentro.add(personagem)) {
                ordem.addLast(personagem);
                enfileirados++;
                maior = Math.max(maior, ordem.size());
            }
        }

        synchronized int drenar(Collection<?> vivos) {
            int feitos = 0;
            while (feitos < lote && !ordem.isEmpty()) {
                Object personagem = ordem.pollFirst();
                dentro.remove(personagem);
                if (vivos != null && !vivos.contains(personagem)) {
                    descartados++;
                    continue;
                }
                alvo.refazer(personagem);
                refeitos++;
                feitos++;
            }
            return feitos;
        }

        synchronized int tamanho() {
            return ordem.size();
        }

        synchronized void zerar() {
            ordem.clear();
            dentro.clear();
            imediatos = 0L;
            enfileirados = 0L;
            refeitos = 0L;
            descartados = 0L;
            maior = 0;
        }

        synchronized String resumo() {
            return "refazer_fila=" + imediatos + "/" + enfileirados + "/" + refeitos + "/" + descartados + "/" + maior + "/" + ordem.size();
        }
    }

    private static final class DoJogo implements Alvo {
        @Override
        public boolean local(Object personagem) {
            return personagem instanceof IsoPlayer jogador && jogador.isLocalPlayer();
        }

        @Override
        public void refazer(Object personagem) {
            if (personagem instanceof IsoGameCharacter alguem) {
                alguem.resetModelNextFrame();
            }
        }
    }

    private static final Fila JOGO = new Fila(LOTE, new DoJogo());

    private PedFilaDeRefazer() {
    }

    public static void pedir(Object personagem) {
        JOGO.pedir(personagem);
    }

    public static int quadro(Collection<?> vivos) {
        PedTrocaSegura.quadro();
        return JOGO.drenar(vivos);
    }

    static String resumo() {
        return JOGO.resumo();
    }

    static void zerar() {
        JOGO.zerar();
    }
}
