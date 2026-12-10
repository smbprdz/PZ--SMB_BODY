package com.simbaproduz.ped.runtime;

import java.util.Locale;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.visual.ItemVisual;

public final class PedRoupaNivel {
    static final String JOGO = "jogo";
    static final String AJUSTADA = "ajustada";
    static final String SEM_AJUSTE = "sem_ajuste";
    static final String NIVEL_ERRADO = "nivel_errado";
    static final String ESTATICA = "estatica";
    static final String SEM_MALHA = "sem_malha";

    private PedRoupaNivel() {
    }

    interface Peca {
        String tipo();

        boolean estatica();

        String caminho();
    }

    static final class Resumo {
        final String esperada;
        final String corpo;
        int pecas;
        int ajustadas;
        int doJogo;
        int estaticas;
        int semAjuste;
        int erradas;
        final StringBuilder lista = new StringBuilder();
        final StringBuilder chave = new StringBuilder();

        Resumo(String esperada, String corpo) {
            this.esperada = esperada;
            this.corpo = corpo;
        }

        String texto() {
            return ";roupa_esperada=" + (esperada.isEmpty() ? "-" : esperada) + ";roupa_corpo=" + corpo + ";roupa_pecas=" + (lista.length() == 0 ? "-" : lista)
                    + ";roupa_ajustadas=" + ajustadas + ";roupa_do_jogo=" + doJogo + ";roupa_sem_ajuste=" + semAjuste + ";roupa_nivel_errado=" + erradas;
        }
    }

    static String marcaDe(String caminho) {
        int i = caminho == null ? -1 : caminho.lastIndexOf("|" + PedRoupaGancho.MARCA);
        return i < 0 ? "" : caminho.substring(i + 1);
    }

    static String base(String caminho) {
        int i = caminho == null ? -1 : caminho.lastIndexOf("|" + PedRoupaGancho.MARCA);
        return i < 0 ? caminho : caminho.substring(0, i);
    }

    static boolean corpoDeNivel(String nomeDoCorpo) {
        int[] n = PedRoupaGancho.nivelDoCorpo(nomeDoCorpo);
        return n != null && !(n[1] == PedRoupa.NORMAL && n[2] == PedRoupa.NORMAL);
    }

    static void conferirPeca(Resumo r, Peca p) {
        r.pecas++;
        String estado;
        String marca = "";
        if (p.estatica()) {
            r.estaticas++;
            estado = ESTATICA;
        } else if (p.caminho() == null) {
            estado = SEM_MALHA;
        } else {
            String caminho = p.caminho();
            String b = base(caminho);
            marca = marcaDe(caminho);
            boolean nuncaMarcada = PedRoupaGancho.excluida(b) || b.indexOf('|') >= 0;
            String daPeca = nuncaMarcada ? "" : r.esperada;
            if (!marca.equalsIgnoreCase(daPeca)) {
                r.erradas++;
                estado = NIVEL_ERRADO;
                r.chave.append(caminho).append(';');
            } else if (!marca.isEmpty() && PedRoupaGancho.semAjuste(caminho)) {
                r.semAjuste++;
                estado = SEM_AJUSTE;
            } else if (marca.isEmpty() && !nuncaMarcada && corpoDeNivel(r.corpo)) {
                r.semAjuste++;
                estado = SEM_AJUSTE;
            } else if (marca.isEmpty()) {
                r.doJogo++;
                estado = JOGO;
            } else {
                r.ajustadas++;
                estado = AJUSTADA;
            }
        }
        if (r.lista.length() > 0) {
            r.lista.append(',');
        }
        r.lista.append(p.tipo()).append('>').append(marca.isEmpty() ? "-" : marca).append('>').append(estado);
    }

    static Resumo conferir(ModelInstance corpo, int semente) {
        String nome = corpo == null ? "nenhum" : PedNiveis.nomeDoModelo(corpo.model);
        Resumo r = new Resumo(PedRoupaGancho.marcaEsperada(semente), nome);
        if (corpo == null) {
            return r;
        }
        for (int i = 0; i < corpo.sub.size(); i++) {
            ModelInstance peca = corpo.sub.get(i);
            ItemVisual item = peca == null ? null : peca.getItemVisual();
            String tipo = item == null ? null : item.getItemType();
            if (tipo == null || tipo.startsWith(PedPrevia.PREFIXO_DO_PED) || peca.model == null) {
                continue;
            }
            boolean estatica = peca.model.isStatic;
            String caminho = peca.model.mesh == null || peca.model.mesh.getPath() == null ? null : peca.model.mesh.getPath().getPath();
            conferirPeca(r, new Peca() {
                @Override
                public String tipo() {
                    return tipo;
                }

                @Override
                public boolean estatica() {
                    return estatica;
                }

                @Override
                public String caminho() {
                    return caminho;
                }
            });
        }
        return r;
    }

    public static String doPersonagem(Object personagem) {
        try {
            if (!(personagem instanceof IsoGameCharacter alguem)) {
                return "roupa=sem_personagem";
            }
            Resumo r = conferir(alguem.getModelInstance(), PedNiveis.sementeDoNivel(alguem));
            return "roupa=ok" + r.texto() + ";roupa_gancho=" + PedRoupaGancho.resumo();
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
            return "roupa=erro;" + erro.getClass().getSimpleName().toLowerCase(Locale.ROOT);
        }
    }
}
