package com.simbaproduz.ped.runtime;

import java.util.Arrays;
import java.util.Locale;
import se.krka.kahlua.integration.annotations.LuaMethod;
import se.krka.kahlua.integration.expose.LuaJavaClassExposer;
import zombie.characters.IsoPlayer;
import zombie.core.skinnedmodel.visual.IHumanVisual;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class PedLua {
    private static final PedLua SUPERFICIE = new PedLua();
    private static final Object TRAVA = new Object();
    private static LuaJavaClassExposer instalado;

    private PedLua() {
    }

    static void instalar(Object exposer) {
        if (!(exposer instanceof LuaJavaClassExposer expositor)) {
            throw new IllegalArgumentException("SMB PED Lua exposer type mismatch: "
                    + (exposer == null ? "null" : exposer.getClass().getName()));
        }
        synchronized (TRAVA) {
            if (instalado == expositor) {
                return;
            }
            expositor.exposeGlobalFunctions(SUPERFICIE);
            instalado = expositor;
        }
    }

    private static Integer inteiro(Object valor) {
        if (valor instanceof Number numero && numero.doubleValue() == numero.intValue()) {
            return numero.intValue();
        }
        return null;
    }

    private static Object texto(PedFaixa.Faixa faixa, int semente) {
        return faixa == null ? null : faixa.texto() + ";semente=" + semente;
    }

    @LuaMethod(name = "smbPedLigado", global = true)
    public boolean ligado() {
        return PedFisico.ligado();
    }

    @LuaMethod(name = "smbPedAtualizar", global = true)
    public Object atualizar(Object jogador) {
        return atualizarAltura(jogador, null);
    }

    @LuaMethod(name = "smbPedAtualizarAltura", global = true)
    public Object atualizarAltura(Object jogador, Object altura) {
        if (GameClient.client || !(jogador instanceof IsoPlayer alvo)) {
            return null;
        }
        try {
            double escala = altura instanceof Number numero ? numero.doubleValue() : Double.NaN;
            Float alturaAceita = escala >= 0.94 && escala <= 1.06 ? (float) escala : null;
            int ficha = PedJogadores.atualizar(alvo, alturaAceita);
            return ficha == 0 ? null : Double.valueOf(ficha);
        } catch (RuntimeException erro) {
            return null;
        }
    }

    @LuaMethod(name = "smbPedFichaDe", global = true)
    public Object fichaDe(Object jogador) {
        if (!(jogador instanceof IsoPlayer alvo)) {
            return null;
        }
        int ficha = PedJogadores.ficha(alvo);
        return ficha == 0 ? null : Double.valueOf(ficha);
    }

    @LuaMethod(name = "smbPedReceber", global = true)
    public boolean receber(Object id, Object ficha) {
        Integer chave = inteiro(id);
        Integer valor = inteiro(ficha);
        if (GameServer.server || chave == null || valor == null || chave < 0) {
            return false;
        }
        return PedJogadores.receber(chave, valor);
    }

    @LuaMethod(name = "smbPedFaixa", global = true)
    public Object faixa(Object personagem) {
        try {
            int semente = PedFisico.semente(personagem);
            return texto(PedFisico.faixaDaSemente(semente), semente);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            return null;
        }
    }

    @LuaMethod(name = "smbPedFaixaDaSemente", global = true)
    public Object faixaDaSemente(Object semente) {
        int limpa = PedFisico.limparOuFicha(inteiro(semente));
        return texto(PedFisico.faixaDaSemente(limpa), limpa);
    }

    @LuaMethod(name = "smbPedAssinatura", global = true)
    public Object assinatura(Object personagem) {
        try {
            int semente = personagem instanceof Number ? PedFisico.limparOuFicha(inteiro(personagem))
                    : PedFisico.semente(personagem);
            return semente == 0 ? null : PedFisico.assinatura(semente);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            return null;
        }
    }

    @LuaMethod(name = "smbPedRegua", global = true)
    public String regua() {
        return String.format(Locale.ROOT,
                "kg_abaixo=%s;kg_acima=%s;forca_abaixo=%s;forca_acima=%s;histerese_kg=%.2f;passo_kg=%.2f;"
                        + "altura_zumbi=%.3f a %.3f;corpo_padrao=%d", Arrays.toString(PedRegua.KG_ABAIXO),
                Arrays.toString(PedRegua.KG_ACIMA), Arrays.toString(PedRegua.FORCA_ABAIXO),
                Arrays.toString(PedRegua.FORCA_ACIMA), PedRegua.HISTERESE_KG, PedRegua.PASSO_KG,
                PedRegua.ALTURA_ZUMBI_MIN, PedRegua.ALTURA_ZUMBI_MAX, PedRegua.CORPO_PADRAO);
    }

    @LuaMethod(name = "smbPedNivel", global = true)
    public Object nivel(Object personagem) {
        return PedNiveis.descrever(personagem);
    }

    @LuaMethod(name = "smbPedNiveis", global = true)
    public String niveis() {
        return PedNiveis.estado() + ";" + PedNiveis.contagem();
    }

    @LuaMethod(name = "smbPedRoupaEspera", global = true)
    public String roupaEspera() {
        return PedRoupaEspera.censo() + ";" + PedRoupaAquecer.estado();
    }

    @LuaMethod(name = "smbPedRoupas", global = true)
    public String roupas(Object personagem) {
        return PedRoupaNivel.doPersonagem(personagem);
    }

    private static int indiceDoTom(Object personagem) {
        if (personagem instanceof IHumanVisual humano && humano.getHumanVisual() != null) {
            return humano.getHumanVisual().getSkinTextureIndex();
        }
        return 0;
    }

    @LuaMethod(name = "smbPedPintura", global = true)
    public Object pintura(Object personagem) {
        return PedPintura.descrever(personagem, indiceDoTom(personagem));
    }

    @LuaMethod(name = "smbPedPinturaDaSemente", global = true)
    public Object pinturaDaSemente(Object semente) {
        return PedPintura.explicar(PedFisico.limparOuFicha(inteiro(semente)), 0);
    }

    @LuaMethod(name = "smbPedPinturaMontada", global = true)
    public Object pinturaMontada(Object personagem) {
        return PedPintura.montada(personagem);
    }

    @LuaMethod(name = "smbPedPinturaEstado", global = true)
    public String pinturaEstado() {
        return PedPintura.estado();
    }

    @LuaMethod(name = "smbPedRostoTocar", global = true)
    public boolean rostoTocar(Object jogador, Object codigo, Object decorrido) {
        Integer c = inteiro(codigo);
        double d = decorrido instanceof Number numero ? numero.doubleValue() : 0.0;
        if (GameServer.server || c == null) {
            return false;
        }
        return PedRosto.tocar(jogador, c, d);
    }

    @LuaMethod(name = "smbPedRostoCodigo", global = true)
    public Object rostoCodigo(Object nome) {
        int c = nome instanceof String texto ? PedRosto.codigo(texto) : -1;
        return c < 0 ? null : Double.valueOf(c);
    }

    @LuaMethod(name = "smbPedRostoNomes", global = true)
    public String rostoNomes() {
        return PedRosto.nomes();
    }

    @LuaMethod(name = "smbPedRostoEstado", global = true)
    public Object rostoEstado(Object jogador) {
        return PedRosto.descrever(jogador);
    }

    @LuaMethod(name = "smbPedRostoContagem", global = true)
    public String rostoContagem() {
        return PedRosto.contagem() + ";" + PedRostoTextura.estado();
    }

    @LuaMethod(name = "smbPedOmbro", global = true)
    public String ombro() {
        return (PedFisico.ombro() ? "ligado" : "desligado") + ";" + PedFisico.contagem();
    }

    @LuaMethod(name = "smbPedRostoLigar", global = true)
    public boolean rostoLigar(Object valor) {
        PedRosto.ligar(!Boolean.FALSE.equals(valor));
        return PedRosto.ligado();
    }

    @LuaMethod(name = "smbPedRostoPerto", global = true)
    public boolean rostoPerto(Object px) {
        if (!(px instanceof Number numero) || !(numero.doubleValue() > 0.0)) {
            return false;
        }
        PedRosto.cabecaPx(numero.doubleValue());
        return true;
    }

    @LuaMethod(name = "smbPedOssosDoRosto", global = true)
    public Object ossosDoRosto(Object personagem) {
        if (GameServer.server) {
            return null;
        }
        if (!(personagem instanceof zombie.characters.IsoZombie)) {
            return PedOssosDoRosto.medir(personagem);
        }
        double[] mandado = new double[3 * PedOssosDoRosto.OSSOS.length];
        Arrays.fill(mandado, Double.NaN);
        boolean aberta = PedZumbiBoca.mandado(personagem, mandado);
        String leitura = PedOssosDoRosto.medir(personagem, mandado);
        return leitura == null ? null : leitura + ";boca=" + (aberta ? "aberta" : "parada");
    }

    @LuaMethod(name = "smbPedOssosDoRostoRepouso", global = true)
    public boolean ossosDoRostoRepouso(Object valor) {
        PedOssosDoRosto.ligar(!Boolean.FALSE.equals(valor));
        return PedOssosDoRosto.ligado();
    }

    @LuaMethod(name = "smbPedBarba", global = true)
    public Object barba(Object personagem) {
        if (GameServer.server) {
            return null;
        }
        return PedBarba.medir(personagem);
    }

    @LuaMethod(name = "smbPedRostoPreparar", global = true)
    public Object rostoPreparar() {
        if (GameServer.server) {
            return null;
        }
        return PedRostoTextura.preparar();
    }

    @LuaMethod(name = "smbPedRostoInterpretar", global = true)
    public boolean rostoInterpretar(Object jogador, Object nome) {
        if (GameServer.server || !(nome instanceof String emocao)) {
            return false;
        }
        return PedRostoVivo.interpretar(jogador, emocao);
    }

    @LuaMethod(name = "smbPedRostoReagir", global = true)
    public boolean rostoReagir(Object jogador, Object nome) {
        if (GameServer.server || !(nome instanceof String reacao)) {
            return false;
        }
        return PedRostoVivo.reagir(jogador, reacao);
    }

    @LuaMethod(name = "smbPedRostoVigiar", global = true)
    public boolean rostoVigiar(Object jogador) {
        if (GameServer.server || !(jogador instanceof IsoPlayer alvo)) {
            return false;
        }
        return PedRostoVigia.vigiar(alvo);
    }

    @LuaMethod(name = "smbPedCabecaPrimeiraPessoa", global = true)
    public String cabecaPrimeiraPessoa(Object viewpointAtivo) {
        if (GameServer.server) {
            return null;
        }
        return PedCabecaPrimeiraPessoa.conferir(Boolean.TRUE.equals(viewpointAtivo));
    }

    @LuaMethod(name = "smbPedCabecaPrimeiraPessoaLigar", global = true)
    public boolean cabecaPrimeiraPessoaLigar(Object valor) {
        return PedCabecaPrimeiraPessoa.ligar(!Boolean.FALSE.equals(valor));
    }

    @LuaMethod(name = "smbPedPrevia", global = true)
    public Object previa() {
        if (GameServer.server) {
            return null;
        }
        return PedPrevia.descrever();
    }
}
