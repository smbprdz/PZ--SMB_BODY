package com.simbaproduz.comum;

import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Contrato pequeno e congelado entre mods que pintam por cima da pele base na composicao da textura do personagem.
 * Vai identico dentro do jar de cada mod; no carregador do sistema vale a primeira copia, e todos veem o mesmo estado.
 * Cada mod registra o proprio passo com uma prioridade; o primeiro mod a chegar ao ponto roda todos, na ordem da
 * prioridade, uma vez por composicao. Assim o resultado nao depende da ordem da lista de mods.
 */
public final class CamadasDaPeleV1 {
    private static final Map<Integer, Passo> PASSOS = new ConcurrentSkipListMap<>();
    private static final ThreadLocal<int[]> FASE = ThreadLocal.withInitial(() -> new int[2]);
    private static volatile String ultima = "";

    public interface Passo {
        void pintar(Object criador, Object textura);
    }

    private CamadasDaPeleV1() {
    }

    public static void registrar(int prioridade, Passo passo) {
        PASSOS.put(prioridade, passo);
    }

    public static void entrar() {
        int[] f = FASE.get();
        f[0]++;
        if (f[0] == 1) {
            f[1] = 0;
        }
    }

    public static void sair() {
        int[] f = FASE.get();
        if (f[0] > 0) {
            f[0]--;
        }
    }

    public static boolean depoisDaTextura(Object criador, Object textura) {
        int[] f = FASE.get();
        if (f[0] == 0 || f[1] != 0) {
            return false;
        }
        f[1] = 1;
        StringBuilder s = new StringBuilder("pele");
        for (Map.Entry<Integer, Passo> e : PASSOS.entrySet()) {
            s.append('>').append(e.getKey());
            try {
                e.getValue().pintar(criador, textura);
            } catch (Throwable t) {
                s.append("(erro)");
            }
        }
        ultima = s.toString();
        return true;
    }

    public static String ultimaSequencia() {
        return ultima;
    }
}
