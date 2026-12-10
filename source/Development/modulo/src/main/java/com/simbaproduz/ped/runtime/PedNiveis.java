package com.simbaproduz.ped.runtime;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLongArray;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.characters.animals.IsoAnimal;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.network.GameClient;
import zombie.network.GameServer;
import zombie.scripting.ScriptManager;

public final class PedNiveis {
    static final int POR_EIXO = 5;
    static final int NORMAL = 2;
    static final int TOTAL = POR_EIXO * POR_EIXO;
    static final int CORPOS = 2;
    static final int TODOS = CORPOS * TOTAL;
    static final int DA_MULHER = TOTAL;
    static final int SEM_NIVEL = -1;
    static final int CARREGANDO = 0;
    static final int PRONTO = 1;
    static final int FALHOU = 2;
    static final int CONFERENCIA = 30;
    static final long MUNDO_VIVO_NS = 1_000_000_000L;
    private static final int CASAS = 32768;
    private static final int POR_BALDE = 4;
    private static final int TROCAS_MAX = 64;
    private static final int SENTINELA = NORMAL * POR_EIXO + NORMAL;
    private static final String[] NOMES = new String[TODOS];
    private static final long[] NIVEL_DA_SEMENTE = new long[CASAS];
    private static final Object[] PRONTOS = new Object[TODOS];
    private static final Object[] PEDIDOS = new Object[TODOS];
    private static final Object[] SENTINELAS = new Object[CORPOS];
    private static final int[] TROCAS = new int[TROCAS_MAX];
    private static final Map<Integer, Integer> MONTADAS = new ConcurrentHashMap<>();
    private static final Map<Object, Object> DOS_BONECOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final List<Object> DA_PREVIA = new ArrayList<>();
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(8);
    private static volatile Fonte fonte = new DoJogo();
    private static volatile boolean pedido = true;
    private static volatile boolean todosPedido = !PedRegua.MALHA_SO_ACIMA_DO_NORMAL;
    private static volatile boolean contar;
    private static volatile boolean ativo;
    private static volatile boolean todos = !PedRegua.MALHA_SO_ACIMA_DO_NORMAL;
    private static volatile Object macho;
    private static volatile Object femea;
    private static volatile int epoca = 1;
    private static volatile boolean mundoVisto;
    private static volatile long mundoEm;
    private static long versaoVista = -1L;
    private static int pendentes;
    private static int achados;
    private static int espera;
    private static int trocas;

    static {
        for (int g = 0; g < POR_EIXO; g++) {
            for (int m = 0; m < POR_EIXO; m++) {
                NOMES[g * POR_EIXO + m] = "SMB_Bob_g" + g + "m" + m;
                NOMES[DA_MULHER + g * POR_EIXO + m] = "SMB_Kate_g" + g + "m" + m;
            }
        }
    }

    private PedNiveis() {
    }

    interface Fonte {
        boolean temModelos();

        Object macho();

        Object femea();

        Object script(String nome);

        Object pedir(String nome);

        int estado(Object modelo);

        int semente(Object dono) throws ReflectiveOperationException;

        void refazer(Object personagem);

        void refazerJogador(int chave);
    }

    @SuppressWarnings({"deprecation", "removal"})
    private static final class DoJogo implements Fonte {
        @Override
        public boolean temModelos() {
            return !GameServer.server;
        }

        @Override
        public Object macho() {
            return ModelManager.instance.maleModel;
        }

        @Override
        public Object femea() {
            return ModelManager.instance.femaleModel;
        }

        @Override
        public Object script(String nome) {
            return ScriptManager.instance.getModelScript(nome);
        }

        @Override
        public Object pedir(String nome) {
            return ModelManager.instance.getLoadedModel(nome);
        }

        @Override
        public int estado(Object modelo) {
            if (!(modelo instanceof Model m) || m.isFailure() || m.mesh == null || m.mesh.isFailure()) {
                return FALHOU;
            }
            return m.isReady() && m.mesh.isReady() && m.mesh.skinningData != null ? PRONTO : CARREGANDO;
        }

        @Override
        public int semente(Object dono) throws ReflectiveOperationException {
            return sementeDoNivel(dono);
        }

        @Override
        public void refazer(Object personagem) {
            if (personagem instanceof IsoGameCharacter alguem) {
                PedFilaDeRefazer.pedir(alguem);
            } else if (personagem instanceof AnimatedModel boneco) {
                boneco.clothingItemChanged(null);
            }
        }

        @Override
        public void refazerJogador(int chave) {
            IsoPlayer jogador = null;
            if (chave >= 0) {
                jogador = GameClient.IDToPlayerMap.get(Short.valueOf((short) chave));
                for (int i = 0; jogador == null && i < IsoPlayer.players.length; i++) {
                    IsoPlayer local = IsoPlayer.players[i];
                    if (local != null && local.getOnlineID() == chave) {
                        jogador = local;
                    }
                }
            } else if (chave != PedJogadores.SEM_CHAVE && -1 - chave < IsoPlayer.players.length) {
                jogador = IsoPlayer.players[-1 - chave];
            }
            if (jogador != null) {
                PedFilaDeRefazer.pedir(jogador);
            }
        }
    }

    public static void ligar(boolean valor) {
        pedido = valor;
    }

    public static void todos(boolean valor) {
        todosPedido = valor;
    }

    public static void contar(boolean valor) {
        contar = valor;
    }

    public static boolean ativo() {
        return ativo;
    }

    static void fonte(Fonte outra) {
        fonte = outra == null ? new DoJogo() : outra;
    }

    static void zerar() {
        ativo = false;
        macho = null;
        femea = null;
        mundoVisto = false;
        mundoEm = 0L;
        SENTINELAS[0] = null;
        SENTINELAS[1] = null;
        versaoVista = -1L;
        pendentes = 0;
        achados = 0;
        espera = 0;
        trocas = 0;
        pedido = true;
        todosPedido = !PedRegua.MALHA_SO_ACIMA_DO_NORMAL;
        todos = todosPedido;
        for (int i = 0; i < TODOS; i++) {
            PRONTOS[i] = null;
            PEDIDOS[i] = null;
        }
        MONTADAS.clear();
        DOS_BONECOS.clear();
        novaEpoca();
    }

    public static String nome(int indice) {
        return indice >= 0 && indice < TODOS ? NOMES[indice] : null;
    }

    static boolean reguaServe(int niveisDeGordura, int niveisDeMusculo) {
        return niveisDeGordura == POR_EIXO && niveisDeMusculo == POR_EIXO;
    }

    static boolean usado(int indice, boolean todosOsNiveis) {
        int noCorpo = indice % TOTAL;
        return todosOsNiveis || noCorpo / POR_EIXO >= NORMAL && noCorpo % POR_EIXO >= NORMAL;
    }

    static boolean daMulher(int indice) {
        return indice >= DA_MULHER;
    }

    static int eixo(int nivel, boolean todosOsNiveis) {
        int piso = todosOsNiveis ? 0 : NORMAL;
        return Math.max(piso, Math.min(POR_EIXO - 1, nivel));
    }

    static int indice(PedFaixa.Faixa faixa, boolean todosOsNiveis) {
        if (faixa == null || !faixa.malhaPorNivel()
                || !reguaServe(faixa.niveisDeGordura(), faixa.niveisDeMusculo())) {
            return SEM_NIVEL;
        }
        return (faixa.mulher() ? DA_MULHER : 0) + eixo(faixa.gordura(), todosOsNiveis) * POR_EIXO
                + eixo(faixa.musculo(), todosOsNiveis);
    }

    private static void novaEpoca() {
        int proxima = epoca + 1 & 0x7FFFFF;
        epoca = proxima == 0 ? 1 : proxima;
    }

    private static long chaveDaCasa(int semente, int daEpoca) {
        return ((long) daEpoca << 32 | semente & 0xFFFFFFFFL) << 8;
    }

    private static int casaDa(int semente) {
        return semente * 0x9E3779B1 >>> 17 & CASAS - POR_BALDE;
    }

    static int indiceDaSemente(int semente) {
        if (semente == 0) {
            return SEM_NIVEL;
        }
        long chave = chaveDaCasa(semente, epoca);
        int casa = casaDa(semente);
        for (int i = 0; i < POR_BALDE; i++) {
            long guardado = NIVEL_DA_SEMENTE[casa + i];
            if ((guardado & ~0xFFL) == chave) {
                return (int) (guardado & 0xFFL) - 2;
            }
        }
        return calcular(semente, chave, casa);
    }

    private static int calcular(int semente, long chave, int casa) {
        int indice = indice(PedFisico.faixaDaSemente(semente), todos);
        for (int i = POR_BALDE - 1; i > 0; i--) {
            NIVEL_DA_SEMENTE[casa + i] = NIVEL_DA_SEMENTE[casa + i - 1];
        }
        NIVEL_DA_SEMENTE[casa] = chave | indice + 2;
        if (contar) {
            CONTAGEM.incrementAndGet(5);
        }
        return indice;
    }

    static int fichaMontada(int chave) {
        Integer ficha = MONTADAS.get(chave);
        return ficha == null ? 0 : ficha;
    }

    static int sementeDoNivel(Object dono) throws ReflectiveOperationException {
        if (dono instanceof IsoPlayer jogador) {
            return jogador instanceof IsoAnimal ? 0 : fichaMontada(PedJogadores.chave(jogador));
        }
        return PedFisico.semente(dono);
    }

    static void aoMudarDeFicha(int chave, int antiga, int nova) {
        try {
            boolean muda = ativo && indice(PedFisico.faixaDaSemente(fichaMontada(chave)), todos)
                    != indice(PedFisico.faixaDaSemente(nova), todos);
            if (!muda || trocas >= TROCAS_MAX) {
                MONTADAS.put(chave, nova);
                return;
            }
            TROCAS[trocas] = chave;
            trocas++;
            fonte.refazerJogador(chave);
        } catch (Throwable erro) {
            MONTADAS.put(chave, nova);
            PedFisico.avisar(erro);
        }
    }

    private static void soltarTrocas() {
        int total = trocas;
        trocas = 0;
        for (int k = 0; k < total; k++) {
            MONTADAS.put(TROCAS[k], PedJogadores.fichaDaChave(TROCAS[k]));
        }
    }

    private static void abrir(Fonte f, Object doHomem, Object daMulher) {
        SENTINELAS[0] = doHomem;
        SENTINELAS[1] = daMulher;
        pendentes = 0;
        achados = 0;
        for (int i = 0; i < TODOS; i++) {
            PRONTOS[i] = null;
            PEDIDOS[i] = null;
            if (SENTINELAS[i / TOTAL] == null || !usado(i, todos) || f.script(NOMES[i]) == null) {
                continue;
            }
            achados++;
            Object modelo = f.pedir(NOMES[i]);
            if (modelo != null) {
                PEDIDOS[i] = modelo;
                pendentes++;
            }
        }
    }

    private static void fechar() {
        ativo = false;
        soltarTrocas();
        novaEpoca();
    }

    private static void refazerTodos(Fonte f, Collection<?> montados) {
        for (Object personagem : montados) {
            f.refazer(personagem);
        }
    }

    private static long publicar(Fonte f) {
        long novos = 0L;
        for (int i = 0; i < TODOS; i++) {
            Object modelo = PEDIDOS[i];
            if (modelo == null) {
                continue;
            }
            int estado = f.estado(modelo);
            if (estado == CARREGANDO) {
                continue;
            }
            PEDIDOS[i] = null;
            pendentes--;
            if (estado == PRONTO) {
                PRONTOS[i] = modelo;
                novos |= 1L << i;
            }
        }
        return novos;
    }

    static long passo(Collection<?> montados) throws ReflectiveOperationException {
        Fonte f = fonte;
        boolean quer = pedido && PedFisico.ligado() && f.temModelos()
                && reguaServe(PedFaixa.niveisDeGordura(), PedFaixa.niveisDeMusculo());
        if (!quer) {
            if (ativo) {
                fechar();
                refazerTodos(f, montados);
            }
            return 0L;
        }
        boolean refazer = !ativo;
        boolean querTodos = todosPedido;
        long versao = PedFisico.versao();
        if (querTodos != todos) {
            todos = querTodos;
            SENTINELAS[0] = null;
            SENTINELAS[1] = null;
            espera = 0;
            novaEpoca();
            refazer = true;
        }
        if (versao != versaoVista) {
            versaoVista = versao;
            novaEpoca();
            refazer = true;
        }
        if (--espera <= 0 || montados.isEmpty()) {
            espera = CONFERENCIA;
            Object doHomem = f.script(NOMES[SENTINELA]);
            Object daMulher = f.script(NOMES[DA_MULHER + SENTINELA]);
            if (doHomem != SENTINELAS[0] || daMulher != SENTINELAS[1]) {
                abrir(f, doHomem, daMulher);
                refazer = true;
            }
        }
        macho = f.macho();
        femea = f.femea();
        PedRoupaGancho.tentarPendentes();
        long novos = (pendentes > 0 ? publicar(f) : 0L) | PedRoupaGancho.renovados();
        if (trocas > 0) {
            soltarTrocas();
        }
        ativo = true;
        if (refazer) {
            refazerTodos(f, montados);
        } else if (novos != 0L) {
            for (Object personagem : montados) {
                int indice = indiceDaSemente(f.semente(personagem));
                if (indice >= 0 && (novos >> indice & 1L) != 0L) {
                    f.refazer(personagem);
                }
            }
        }
        return refazer ? 0L : novos;
    }

    public static void quadro(HashSet<?> montados) {
        mundoEm = System.nanoTime();
        mundoVisto = true;
        try {
            passo(montados);
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        }
        try {
            PedRoupaEspera.quadro(montados);
            PedRoupaAquecer.talvez();
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        }
        try {
            PedFilaDeRefazer.quadro(montados);
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        }
        PedPintura.quadro(montados);
    }

    static boolean mundoVivo() {
        return mundoVisto && System.nanoTime() - mundoEm < MUNDO_VIVO_NS;
    }

    static int sentinela(int indice) {
        return (daMulher(indice) ? DA_MULHER : 0) + SENTINELA;
    }

    public static void previa() {
        if (mundoVivo()) {
            return;
        }
        try {
            PedPrevia.bonecos(DA_PREVIA);
            if (DA_PREVIA.isEmpty()) {
                return;
            }
            Fonte f = fonte;
            long novos = passo(DA_PREVIA);
            if (contar) {
                CONTAGEM.incrementAndGet(6);
            }
            if (novos == 0L) {
                return;
            }
            for (Object boneco : DA_PREVIA) {
                int indice = indiceDaSemente(f.semente(boneco));
                if (indice >= 0 && (novos >> indice & 1L) == 0L && (novos >> sentinela(indice) & 1L) != 0L) {
                    f.refazer(boneco);
                    if (contar) {
                        CONTAGEM.incrementAndGet(7);
                    }
                }
            }
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        } finally {
            DA_PREVIA.clear();
        }
    }

    static Object corpoDoJogo(boolean mulher) {
        return mulher ? femea : macho;
    }

    private static boolean ehOCorpoDoJogo(Object original) {
        return original != null && (original == macho || original == femea);
    }

    private static int sexoDoCorpoDoJogo(Object original) {
        if (original == null) {
            return -1;
        }
        return original == macho ? 0 : original == femea ? 1 : -1;
    }

    private static Object escolher(Object original, int semente) {
        int indice = indiceDaSemente(semente);
        if (indice < 0 || (daMulher(indice) ? femea : macho) != original) {
            return original;
        }
        Object nivel = PRONTOS[indice];
        return nivel != null ? nivel : original;
    }

    static Object decidir(Object original, int semente) {
        if (!ativo || !ehOCorpoDoJogo(original)) {
            return original;
        }
        return escolher(original, semente);
    }

    public static Model corpo(Model original, IsoGameCharacter personagem) {
        if (!ativo || !ehOCorpoDoJogo(original)) {
            return original;
        }
        try {
            Model escolhido = PedTrocaSegura.escolher((Model) escolher(original, sementeDoNivel(personagem)), personagem);
            if (contar) {
                CONTAGEM.incrementAndGet(escolhido != original ? 0 : 1);
            }
            return escolhido;
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
            return original;
        }
    }

    public static Model corpoDoVisual(Model original, Object dono) {
        try {
            if (dono instanceof AnimatedModel) {
                int daPrevia = PedPrevia.semente(dono);
                Object guardado = daPrevia != 0 ? decidir(original, daPrevia) : doBoneco(original, dono);
                if (contar && guardado != original) {
                    CONTAGEM.incrementAndGet(3);
                }
                return (Model) guardado;
            }
            if (!ativo || !ehOCorpoDoJogo(original)) {
                return original;
            }
            Model escolhido = (Model) escolher(original, sementeDoNivel(dono));
            if (dono instanceof IsoGameCharacter personagem) {
                escolhido = PedTrocaSegura.escolher(escolhido, personagem);
            }
            if (contar && escolhido != original) {
                CONTAGEM.incrementAndGet(2);
            }
            return escolhido;
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
            return original;
        }
    }

    static Object doBoneco(Object original, Object boneco) {
        int sexo = sexoDoCorpoDoJogo(original);
        if (sexo < 0) {
            return original;
        }
        Object guardado = DOS_BONECOS.get(boneco);
        return guardado != null && sexoDoNivel(guardado) == sexo ? guardado : original;
    }

    static int sexoDoNivel(Object modelo) {
        if (modelo == null) {
            return -1;
        }
        for (int i = 0; i < TODOS; i++) {
            if (PRONTOS[i] == modelo) {
                return daMulher(i) ? 1 : 0;
            }
        }
        return -1;
    }

    static boolean ehNivel(Object modelo) {
        return sexoDoNivel(modelo) >= 0;
    }

    static void registrar(Object boneco, Object modelo) {
        if (modelo != null && ehNivel(modelo)) {
            DOS_BONECOS.put(boneco, modelo);
            if (contar) {
                CONTAGEM.incrementAndGet(4);
            }
        } else if (!DOS_BONECOS.isEmpty()) {
            DOS_BONECOS.remove(boneco);
        }
    }

    public static void dados(Object boneco, Object visual) {
        try {
            PedPrevia.registrar(boneco, visual);
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        }
        try {
            registrar(boneco, visual instanceof HumanVisual humano ? humano.getModel() : null);
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        }
    }

    static String nomeDoModelo(Object modelo) {
        if (modelo == null) {
            return "nenhum";
        }
        for (int i = 0; i < TODOS; i++) {
            if (PRONTOS[i] == modelo) {
                return NOMES[i];
            }
        }
        return modelo == macho || modelo == femea ? "jogo" : "outro";
    }

    public static String estado() {
        int prontos = 0;
        StringBuilder quais = new StringBuilder();
        StringBuilder dela = new StringBuilder();
        for (int i = 0; i < TODOS; i++) {
            if (PRONTOS[i] != null) {
                prontos++;
                StringBuilder lista = daMulher(i) ? dela : quais;
                int noCorpo = i % TOTAL;
                lista.append(lista.length() == 0 ? "" : ",").append("g").append(noCorpo / POR_EIXO).append("m").append(noCorpo % POR_EIXO);
            }
        }
        return "ativo=" + ativo + ";todos=" + todos + ";scripts=" + achados + ";prontos=" + prontos + ";carregando=" + pendentes
                + ";bonecos=" + DOS_BONECOS.size() + ";quais=" + quais + ";quais_mulher=" + dela;
    }

    public static String contagem() {
        return "corpo_trocado=" + CONTAGEM.get(0) + " corpo_do_jogo=" + CONTAGEM.get(1) + " visual_trocado=" + CONTAGEM.get(2)
                + " boneco_trocado=" + CONTAGEM.get(3) + " boneco_registrado=" + CONTAGEM.get(4) + " nivel_calculado="
                + CONTAGEM.get(5) + " passos_da_previa=" + CONTAGEM.get(6) + " previa_refeita_pela_regua=" + CONTAGEM.get(7) + " "
                + PedFilaDeRefazer.resumo() + ";" + PedTrocaSegura.resumo();
    }

    static int[] nivelDoModelo(Object modelo) {
        if (modelo == null) {
            return null;
        }
        for (int i = 0; i < TODOS; i++) {
            if (PRONTOS[i] == modelo) {
                int noCorpo = i % TOTAL;
                return new int[]{daMulher(i) ? 1 : 0, noCorpo / POR_EIXO, noCorpo % POR_EIXO};
            }
        }
        return null;
    }

    public static String descrever(Object dono) {
        try {
            int semente = sementeDoNivel(dono);
            int indice = indiceDaSemente(semente);
            if (indice < 0) {
                return "nivel=nenhum;usado=false;semente=" + semente;
            }
            return "nivel=" + NOMES[indice] + ";usado=" + (ativo && PRONTOS[indice] != null) + ";semente=" + semente;
        } catch (ReflectiveOperationException | RuntimeException erro) {
            return null;
        }
    }
}
