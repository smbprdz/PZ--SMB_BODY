package com.simbaproduz.ped.runtime;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLongArray;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.core.skinnedmodel.visual.IHumanVisual;
import zombie.core.textures.SmartTexture;
import zombie.core.textures.Texture;
import zombie.core.textures.TextureCombinerCommand;
import zombie.network.GameClient;
import zombie.network.GameServer;

public final class PedPintura {
    static final int PESO_VANILLA = 33;
    static final int CEM = 100;
    static final String PASTA = "media/textures/SMBPED/";
    static final String[] CORPOS = {"homem", "mulher"};
    static final String[] PELES = {"MaleBody", "FemaleBody"};
    static final String[] GORDURAS = {"magro", "normal", "gordo"};
    static final String[] MUSCULOS = {"fraco", "normal", "forte"};
    static final String[] ESTAGIOS = {"recente", "passado", "inchado", "ressecado"};
    static final String[] CARAS = {"vidrado", "faminto", "meiacara", "caveira"};
    static final String[] FERIDAS = {"mordida1", "mordida2", "mordida3", "mordida4", "mordida5", "rasgo1", "rasgo2", "rasgo3",
            "rasgo4", "rasgo5", "esfolado1", "esfolado2", "esfolado3", "esfolado4", "queimado1", "queimado2", "queimado3", "queimado4"};
    static final String[] ZONAS = {"ombro_e", "antebraco_d", "flanco_d", "perna_e_tras", "braco_e_tras", "peito", "costas", "coxa_e",
            "barriga", "braco_d", "flanco_d", "coxa_d", "ombro_e", "costas", "braco_d", "flanco_e", "perna_d", "costas"};
    static final String[][] VIZINHAS = {{"peito", "flanco_d"}, {"peito", "ombro_e"}, {"barriga", "flanco_d"},
            {"barriga", "flanco_e"}, {"braco_d", "antebraco_d"}, {"coxa_d", "perna_d"}, {"ombro_e", "braco_e_tras"}};
    static final int[][] PESO_ESTAGIO = {{30, 30, 8, 32}, {30, 30, 20, 20}, {30, 26, 36, 8}};
    static final int[][] PESO_CARA = {{45, 40, 15, 0}, {30, 30, 25, 15}, {30, 25, 25, 20}, {15, 15, 25, 45}};
    static final int[] PESO_N_FERIDAS = {25, 40, 25, 10};
    static final int TENTATIVAS = 12;
    static final int CAMPO_FONTE = 0;
    static final int CAMPO_ESTAGIO = 1;
    static final int CAMPO_PADRAO = 2;
    static final int CAMPO_CARA = 3;
    static final int CAMPO_QUANTAS = 5;
    static final int CAMPO_FERIDAS = 20;
    static final int TONS = 5;
    static final int NORMAL_NORMAL = 4;
    static final long ATIVO = 1L;
    static final long BASE = 1L << 1;
    static final long MULHER = 1L << 2;
    static final long JOGADOR = 1L << 32;
    static final long PELO = 1L << 33;
    static final int TOM = 3;
    static final int FISICO = 6;
    static final int ESTAGIO = 10;
    static final int PADRAO = 13;
    static final int CARA = 14;
    static final int FERIDA = 17;
    static final int FERIDA_PASSO = 5;
    static final int MAX_FERIDAS = 3;
    static final int ALFA_DA_CAMADA = 0;
    static final int ALFA_DA_PELE = 1;
    static final long VANILLA = -1L;
    static final long SEXO_DIFERENTE = -2L;
    static final int AUSENTE = 0;
    static final int CARREGANDO = 1;
    static final int PRONTA = 2;
    static final long BOCA = 1L << 34;
    static final int BOCA_TOM = 35;
    static final long BOCA_MULHER = 1L << 38;
    static final long BITS_DA_BOCA = BOCA | 0x7L << BOCA_TOM | BOCA_MULHER;
    static final int SEM_BOCA = -1;
    static final int PELE_DE_MULHER = 8;
    static final int COMPRIMIDA = 4;
    static final int PERTO_NA_REDUCAO = 1;
    static final int PERTO_NA_AMPLIACAO = 2;
    private static final int CASAS = 16384;
    private static final int POR_BALDE = 4;
    private static final int REFAZER_MAX = 64;
    private static final boolean[][] CONFLITO = new boolean[FERIDAS.length][FERIDAS.length];
    static final String[][] NOME_PELE = new String[2][TONS + 1];
    static final String[][][] NOME_PELE_JOGADOR = new String[2][TONS + 1][2];
    static final String[][] NOME_FISICO = new String[2][9];
    static final String[][] NOME_DECOMP = new String[2][16];
    static final String[][] NOME_CARA = new String[2][CARAS.length];
    static final String[][] NOME_BOCA = new String[2][TONS + 1];
    static final String[][] NOME_FERIDA = new String[2][FERIDAS.length];
    private static final long[] GRUPOS_DA_SEMENTE = new long[CASAS];
    private static final int[] REFAZER = new int[REFAZER_MAX];
    private static final Map<Object, Long> MONTADAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(10);
    private static final AtomicLongArray CONTAGEM_DA_BOCA = new AtomicLongArray(3);
    private static volatile Fonte fonte = new DoJogo();
    private static volatile boolean ligada = true;
    private static volatile boolean zumbi = true;
    private static volatile boolean fisico = true;
    private static volatile boolean contar;
    private static volatile long versao = 1L;
    private static long versaoVista = -1L;
    private static long fisicoVisto = -1L;
    private static int epoca = 1;
    private static int refazer;

    static {
        for (int a = 0; a < FERIDAS.length; a++) {
            for (int b = 0; b < FERIDAS.length; b++) {
                CONFLITO[a][b] = conflita(a, b);
            }
        }
        for (int s = 0; s < 2; s++) {
            String corpo = PASTA + "zumbi/SMBPED_" + CORPOS[s] + "_";
            for (int t = 1; t <= TONS; t++) {
                NOME_PELE[s][t] = PASTA + "pele/SMBPED_" + PELES[s] + "0" + t + "_nua.png";
                NOME_PELE_JOGADOR[s][t][0] = PASTA + "jogador/SMBPED_" + PELES[s] + "0" + t + "_nua.png";
                NOME_PELE_JOGADOR[s][t][1] = s == 0 ? PASTA + "jogador/SMBPED_" + PELES[s] + "0" + t + "a_nua.png" : null;
                NOME_BOCA[s][t] = PASTA + "boca/SMBPED_boca_" + PELES[s] + "0" + t + ".png";
            }
            for (int g = 0; g < 3; g++) {
                for (int m = 0; m < 3; m++) {
                    NOME_FISICO[s][g * 3 + m] = PASTA + "fisico/SMBPED_" + CORPOS[s] + "_fisico_" + GORDURAS[g] + "_" + MUSCULOS[m] + ".png";
                }
            }
            for (int e = 1; e <= 4; e++) {
                for (int p = 0; p < 2; p++) {
                    for (int faixa = 0; faixa < 2; faixa++) {
                        NOME_DECOMP[s][indiceDecomp(e, p, faixa)] = corpo + "decomp_e" + e + (p == 0 ? "a" : "b") + "_"
                                + (faixa == 0 ? "claro" : "escuro") + ".png";
                    }
                }
            }
            for (int c = 0; c < CARAS.length; c++) {
                NOME_CARA[s][c] = corpo + "cara_" + CARAS[c] + ".png";
            }
            for (int f = 0; f < FERIDAS.length; f++) {
                NOME_FERIDA[s][f] = corpo + "ferida_" + FERIDAS[f] + ".png";
            }
        }
    }

    private PedPintura() {
    }

    interface Fonte {
        boolean desenha();

        Object dono(Object instancia);

        int semente(Object dono) throws ReflectiveOperationException;

        int sexoDoCorpo(Object instancia);

        int indiceDoTom(Object visual);

        default boolean peloNoPeito(Object visual) {
            return false;
        }

        default int peleDoJogador(Object visual) {
            return SEM_BOCA;
        }

        default int peleDoCorpoDoBody(Object visual) {
            return peleDoJogador(visual);
        }

        default Object texturaDaBoca(String nome) {
            return textura(nome);
        }

        Object textura(String nome);

        int estado(Object textura);

        void esperar(Object naoProntas, Object textura);

        boolean trocarBase(Object composta, Object pele);

        void por(Object composta, Object camada);

        void refazer(Object personagem);

        void refazerJogador(int chave);
    }

    @SuppressWarnings({"deprecation", "removal"})
    private static final class DoJogo implements Fonte {
        @Override
        public boolean desenha() {
            return !GameServer.server;
        }

        @Override
        public Object dono(Object instancia) {
            if (!(instancia instanceof ModelInstance modelo)) {
                return null;
            }
            if (modelo.character != null) {
                return modelo.character;
            }
            return modelo.animPlayer == null ? null : PedFisico.dono(modelo.animPlayer);
        }

        @Override
        public int semente(Object dono) throws ReflectiveOperationException {
            return PedNiveis.sementeDoNivel(dono);
        }

        @Override
        public int sexoDoCorpo(Object instancia) {
            if (!(instancia instanceof ModelInstance modelo) || modelo.model == null) {
                return -1;
            }
            ModelManager gerente = ModelManager.instance;
            return sexoDoModelo(modelo.model, gerente.maleModel, gerente.femaleModel);
        }

        @Override
        public int indiceDoTom(Object visual) {
            return visual instanceof HumanVisual humano ? humano.getSkinTextureIndex() : -1;
        }

        @Override
        public boolean peloNoPeito(Object visual) {
            return visual instanceof HumanVisual humano && humano.getBodyHairIndex() >= 0;
        }

        @Override
        public int peleDoJogador(Object visual) {
            if (!(visual instanceof HumanVisual humano) || humano.isZombie() || NomeDaPele.proprio(humano)) {
                return SEM_BOCA;
            }
            return peleDoIndice(humano);
        }

        @Override
        public int peleDoCorpoDoBody(Object visual) {
            if (!(visual instanceof HumanVisual humano) || humano.isZombie()) {
                return SEM_BOCA;
            }
            return peleDoIndice(humano);
        }

        private int peleDoIndice(HumanVisual humano) {
            int indice = humano.getSkinTextureIndex();
            if (indice < 0 || indice >= TONS) {
                return SEM_BOCA;
            }
            return (humano.isFemale() ? PELE_DE_MULHER : 0) | indice;
        }

        @Override
        public Object textura(String nome) {
            return Texture.getSharedTexture(nome, ModelManager.instance.getTextureFlags());
        }

        @Override
        public Object texturaDaBoca(String nome) {
            return Texture.getSharedTexture(nome, bandeirasDaBoca(ModelManager.instance.getTextureFlags()));
        }

        @Override
        public int estado(Object textura) {
            if (!(textura instanceof Texture t) || t.isFailure()) {
                return AUSENTE;
            }
            return t.isReady() ? PRONTA : CARREGANDO;
        }

        @Override
        @SuppressWarnings("unchecked")
        public void esperar(Object naoProntas, Object textura) {
            if (naoProntas instanceof ArrayList<?> lista && textura instanceof Texture t) {
                ((ArrayList<Texture>) lista).add(t);
            }
        }

        @Override
        public boolean trocarBase(Object composta, Object pele) {
            if (!(composta instanceof SmartTexture alvo) || !(pele instanceof Texture nova)) {
                return false;
            }
            ArrayList<TextureCombinerCommand> comandos = alvo.commands;
            if (comandos.isEmpty()) {
                return false;
            }
            TextureCombinerCommand base = comandos.get(0);
            if (base == null || base.tex == null) {
                return false;
            }
            base.tex = nova;
            return true;
        }

        @Override
        public void por(Object composta, Object camada) {
            SmartTexture alvo = (SmartTexture) composta;
            alvo.add((Texture) camada);
            manterAlfaDaPele(alvo.commands.get(alvo.commands.size() - 1));
        }

        @Override
        public void refazer(Object personagem) {
            if (personagem instanceof IsoGameCharacter alguem) {
                alguem.postUpdateModelTextures();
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
                jogador.postUpdateModelTextures();
            }
        }
    }

    private static final class NomeDaPele {
        private static final Field CAMPO = campo();

        private NomeDaPele() {
        }

        private static Field campo() {
            try {
                Field campo = HumanVisual.class.getDeclaredField("skinTextureName");
                campo.setAccessible(true);
                return campo;
            } catch (ReflectiveOperationException | RuntimeException erro) {
                return null;
            }
        }

        static boolean proprio(HumanVisual humano) {
            try {
                return CAMPO == null || CAMPO.get(humano) != null;
            } catch (ReflectiveOperationException | RuntimeException erro) {
                return true;
            }
        }
    }

    static int bandeirasDaBoca(int doJogo) {
        return doJogo & ~COMPRIMIDA | PERTO_NA_REDUCAO | PERTO_NA_AMPLIACAO;
    }

    static void manterAlfaDaPele(TextureCombinerCommand comando) {
        comando.blendSrcA = ALFA_DA_CAMADA;
        comando.blendDestA = ALFA_DA_PELE;
    }

    static void fonte(Fonte outra) {
        fonte = outra == null ? new DoJogo() : outra;
    }

    public static void ligar(boolean valor) {
        if (ligada != valor) {
            ligada = valor;
            versao++;
        }
    }

    public static void zumbi(boolean valor) {
        if (zumbi != valor) {
            zumbi = valor;
            versao++;
        }
    }

    public static void fisico(boolean valor) {
        if (fisico != valor) {
            fisico = valor;
            versao++;
        }
    }

    public static boolean ligada() {
        return ligada;
    }

    public static boolean zumbiLigado() {
        return ligada && zumbi;
    }

    public static void contar(boolean valor) {
        contar = valor;
    }

    static void zerar() {
        ligada = true;
        zumbi = true;
        fisico = true;
        versao++;
        versaoVista = -1L;
        fisicoVisto = -1L;
        refazer = 0;
        epoca = epoca + 1 & 0x7FFFFF;
        MONTADAS.clear();
        for (int i = 0; i < CONTAGEM.length(); i++) {
            CONTAGEM.set(i, 0L);
        }
        for (int i = 0; i < CONTAGEM_DA_BOCA.length(); i++) {
            CONTAGEM_DA_BOCA.set(i, 0L);
        }
    }

    static int h32(int valor) {
        int x = valor;
        x ^= x >>> 16;
        x *= 0x7FEB352D;
        x ^= x >>> 15;
        x *= 0x846CA68B;
        x ^= x >>> 16;
        return x;
    }

    static int campo(int numero, int k) {
        return h32(numero * 0x9E3779B1 + k * 0x85EBCA77);
    }

    static int escolher(int h, int[] pesos) {
        int total = 0;
        for (int peso : pesos) {
            total += peso;
        }
        int resto = Integer.remainderUnsigned(h, total);
        for (int i = 0; i < pesos.length; i++) {
            if (resto < pesos[i]) {
                return i;
            }
            resto -= pesos[i];
        }
        return pesos.length - 1;
    }

    private static boolean conflita(int a, int b) {
        String za = ZONAS[a];
        String zb = ZONAS[b];
        if (za.equals(zb)) {
            return true;
        }
        boolean queimadoA = FERIDAS[a].startsWith("queimado");
        boolean queimadoB = FERIDAS[b].startsWith("queimado");
        if (queimadoA && queimadoB) {
            return true;
        }
        if (!queimadoA && !queimadoB) {
            return false;
        }
        for (String[] par : VIZINHAS) {
            if (par[0].equals(za) && par[1].equals(zb) || par[0].equals(zb) && par[1].equals(za)) {
                return true;
            }
        }
        return false;
    }

    static int indiceDecomp(int estagio, int padrao, int faixa) {
        return ((estagio - 1) * 2 + padrao) * 2 + faixa;
    }

    static boolean vanilla(int numero) {
        return Integer.remainderUnsigned(campo(numero, CAMPO_FONTE), CEM) < PESO_VANILLA;
    }

    static long sorteio(int numero, int grupoDeGordura) {
        int estagio = 1 + escolher(campo(numero, CAMPO_ESTAGIO), PESO_ESTAGIO[grupoDeGordura]);
        int padrao = Integer.remainderUnsigned(campo(numero, CAMPO_PADRAO), 2);
        int cara = escolher(campo(numero, CAMPO_CARA), PESO_CARA[estagio - 1]);
        int quantas = escolher(campo(numero, CAMPO_QUANTAS), PESO_N_FERIDAS);
        long codigo = (long) estagio << ESTAGIO | (long) padrao << PADRAO | (long) (cara + 1) << CARA;
        int achadas = 0;
        int primeira = -1;
        int segunda = -1;
        for (int k = 0; achadas < quantas && k < TENTATIVAS; k++) {
            int f = Integer.remainderUnsigned(campo(numero, CAMPO_FERIDAS + k), FERIDAS.length);
            if (f == primeira || f == segunda || primeira >= 0 && CONFLITO[f][primeira] || segunda >= 0 && CONFLITO[f][segunda]) {
                continue;
            }
            codigo |= (long) (f + 1) << FERIDA + achadas * FERIDA_PASSO;
            if (achadas == 0) {
                primeira = f;
            } else {
                segunda = f;
            }
            achadas++;
        }
        return codigo;
    }

    static int grupo(int nivel, int normal) {
        return Integer.compare(nivel, normal) + 1;
    }

    static int celula(int gordura, int musculo) {
        return grupo(gordura, PedRegua.KG_ABAIXO.length) * 3 + grupo(musculo, PedRegua.FORCA_ABAIXO.length);
    }

    static int sexoDoModelo(Object corpo, Object doHomem, Object daMulher) {
        if (corpo == null) {
            return -1;
        }
        if (corpo == doHomem) {
            return 0;
        }
        if (corpo == daMulher) {
            return 1;
        }
        return PedNiveis.sexoDoNivel(corpo);
    }

    static boolean temFisico(int mulher, int celula) {
        return celula >= 0 && celula < 9 && !(mulher == 1 && celula == NORMAL_NORMAL);
    }

    private static int calcularGrupos(int semente) {
        PedFisico.Fisico f = PedFisico.fisico(semente);
        return celula(PedFaixa.gorduraDoPeso(f.kg(), -1), PedFaixa.musculoDaForca(f.forca(), -1));
    }

    static int grupos(int semente) {
        long versaoDoFisico = PedFisico.versao();
        if (versaoDoFisico != fisicoVisto) {
            fisicoVisto = versaoDoFisico;
            epoca = epoca + 1 & 0x7FFFFF;
        }
        long chave = ((long) epoca << 32 | semente & 0xFFFFFFFFL) << 8;
        int casa = semente * 0x9E3779B1 >>> 18 & CASAS - POR_BALDE;
        for (int i = 0; i < POR_BALDE; i++) {
            long guardado = GRUPOS_DA_SEMENTE[casa + i];
            if ((guardado & ~0xFFL) == chave) {
                return (int) (guardado & 0xFFL) - 1;
            }
        }
        int celula = calcularGrupos(semente);
        for (int i = POR_BALDE - 1; i > 0; i--) {
            GRUPOS_DA_SEMENTE[casa + i] = GRUPOS_DA_SEMENTE[casa + i - 1];
        }
        GRUPOS_DA_SEMENTE[casa] = chave | celula + 1;
        if (contar) {
            CONTAGEM.incrementAndGet(9);
        }
        return celula;
    }

    static long decidir(int semente, int sexoDoCorpo, int indiceDoTom) {
        return decidir(semente, sexoDoCorpo, indiceDoTom, false);
    }

    static long jogador(int ficha, int sexoDoCorpo, int indiceDoTom, boolean peloNoPeito, boolean comFisico) {
        if (!PedFaixa.valida(ficha) || PedFaixa.corpo(ficha) == PedRegua.CORPO_TERCEIRO) {
            return 0L;
        }
        int mulher = PedFaixa.mulher(ficha) ? 1 : 0;
        if (mulher != sexoDoCorpo) {
            return 0L;
        }
        int celula = celula(PedFaixa.gordura(ficha), PedFaixa.musculo(ficha));
        long codigo = ATIVO | (mulher == 1 ? MULHER : 0L);
        if (comFisico && temFisico(mulher, celula)) {
            codigo |= (long) (celula + 1) << FISICO;
        }
        if (PedFaixa.corpo(ficha) == PedRegua.CORPO_SMB) {
            int tom = Math.max(0, Math.min(TONS - 1, indiceDoTom)) + 1;
            return codigo | BASE | JOGADOR | (long) tom << TOM | (mulher == 0 && peloNoPeito ? PELO : 0L);
        }
        return celulaDoCodigo(codigo) < 0 ? 0L : codigo;
    }

    static long decidir(int semente, int sexoDoCorpo, int indiceDoTom, boolean peloNoPeito) {
        if (!ligada || semente == 0 || sexoDoCorpo < 0) {
            return 0L;
        }
        boolean comFisico = fisico && PedFisico.ligado();
        if (PedFaixa.explicita(semente)) {
            return jogador(semente, sexoDoCorpo, indiceDoTom, peloNoPeito, comFisico);
        }
        int mulher = semente < 0 ? 1 : 0;
        if (!zumbi || mulher != sexoDoCorpo || vanilla(semente)) {
            return 0L;
        }
        int celula = grupos(semente);
        int tom = Math.max(0, Math.min(TONS - 1, indiceDoTom)) + 1;
        long codigo = ATIVO | BASE | (mulher == 1 ? MULHER : 0L) | (long) tom << TOM | sorteio(semente, celula / 3);
        if (comFisico && temFisico(mulher, celula)) {
            codigo |= (long) (celula + 1) << FISICO;
        }
        return codigo;
    }

    static int sexo(long codigo) {
        return (codigo & MULHER) != 0 ? 1 : 0;
    }

    static int tom(long codigo) {
        return (int) (codigo >>> TOM & 0x7);
    }

    static int celulaDoCodigo(long codigo) {
        return (int) (codigo >>> FISICO & 0xF) - 1;
    }

    static int estagio(long codigo) {
        return (int) (codigo >>> ESTAGIO & 0x7);
    }

    static int padrao(long codigo) {
        return (int) (codigo >>> PADRAO & 0x1);
    }

    static int cara(long codigo) {
        return (int) (codigo >>> CARA & 0x7) - 1;
    }

    static int ferida(long codigo, int ordem) {
        return (int) (codigo >>> FERIDA + ordem * FERIDA_PASSO & 0x1F) - 1;
    }

    static String nomeDaPele(long codigo) {
        if ((codigo & JOGADOR) != 0) {
            return NOME_PELE_JOGADOR[sexo(codigo)][tom(codigo)][(codigo & PELO) != 0 ? 1 : 0];
        }
        return NOME_PELE[sexo(codigo)][tom(codigo)];
    }

    static String nomeDoFisico(long codigo) {
        int celula = celulaDoCodigo(codigo);
        return celula < 0 ? null : NOME_FISICO[sexo(codigo)][celula];
    }

    static String nomeDaDecomposicao(long codigo) {
        int estagio = estagio(codigo);
        return estagio == 0 ? null : NOME_DECOMP[sexo(codigo)][indiceDecomp(estagio, padrao(codigo), tom(codigo) >= 4 ? 1 : 0)];
    }

    static String nomeDaCara(long codigo) {
        int cara = cara(codigo);
        return cara < 0 ? null : NOME_CARA[sexo(codigo)][cara];
    }

    static String nomeDaFerida(long codigo, int ordem) {
        int f = ferida(codigo, ordem);
        return f < 0 ? null : NOME_FERIDA[sexo(codigo)][f];
    }

    static long semFisico(long codigo) {
        return codigo & ~(0xFL << FISICO);
    }

    static long semDecomposicao(long codigo) {
        return codigo & ~(0x7L << ESTAGIO) & ~(1L << PADRAO);
    }

    static long semCara(long codigo) {
        return codigo & ~(0x7L << CARA);
    }

    static long semFerida(long codigo, int ordem) {
        return codigo & ~(0x1FL << FERIDA + ordem * FERIDA_PASSO);
    }

    private static int olhar(Fonte f, String nome, Object naoProntas) {
        Object t = f.textura(nome);
        int estado = f.estado(t);
        if (estado == CARREGANDO) {
            f.esperar(naoProntas, t);
            if (contar) {
                CONTAGEM.incrementAndGet(4);
            }
        } else if (estado == AUSENTE && contar) {
            CONTAGEM.incrementAndGet(3);
        }
        return estado;
    }

    static long conferirTexturas(Fonte f, long codigo, Object naoProntas) {
        long saida = codigo;
        if ((saida & BASE) != 0 && olhar(f, nomeDaPele(saida), naoProntas) == AUSENTE) {
            return 0L;
        }
        String nome = nomeDoFisico(saida);
        if (nome != null && olhar(f, nome, naoProntas) == AUSENTE) {
            saida = semFisico(saida);
        }
        nome = nomeDaDecomposicao(saida);
        if (nome != null && olhar(f, nome, naoProntas) == AUSENTE) {
            saida = semDecomposicao(saida);
        }
        nome = nomeDaCara(saida);
        if (nome != null && olhar(f, nome, naoProntas) == AUSENTE) {
            saida = semCara(saida);
        }
        for (int i = 0; i < MAX_FERIDAS; i++) {
            nome = nomeDaFerida(saida, i);
            if (nome != null && olhar(f, nome, naoProntas) == AUSENTE) {
                saida = semFerida(saida, i);
            }
        }
        if ((saida & BASE) == 0 && nomeDoFisico(saida) == null) {
            return 0L;
        }
        return saida;
    }

    public static long iniciar(Object visual, Object instancia, Object naoProntas) {
        try {
            Fonte f = fonte;
            if (!f.desenha()) {
                return 0L;
            }
            Object dono = f.dono(instancia);
            int semente = dono == null ? 0 : f.semente(dono);
            if (semente == 0) {
                return boca(f, visual, instancia, naoProntas);
            }
            int sexoDoCorpo = f.sexoDoCorpo(instancia);
            boolean pelo = PedFaixa.explicita(semente) && f.peloNoPeito(visual);
            long codigo = decidir(semente, sexoDoCorpo, f.indiceDoTom(visual), pelo);
            if (codigo != 0L) {
                codigo = conferirTexturas(f, codigo, naoProntas);
            }
            if (contar) {
                registrar(dono, semente, sexoDoCorpo, codigo);
            }
            return codigo | boca(f, visual, instancia, naoProntas, PedFaixa.explicita(semente));
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
            return 0L;
        }
    }

    static long boca(Fonte f, Object visual, Object instancia, Object naoProntas) {
        return boca(f, visual, instancia, naoProntas, false);
    }

    static long boca(Fonte f, Object visual, Object instancia, Object naoProntas, boolean corpoDoBody) {
        try {
            int pele = corpoDoBody ? f.peleDoCorpoDoBody(visual) : f.peleDoJogador(visual);
            if (pele == SEM_BOCA || f.sexoDoCorpo(instancia) < 0) {
                return 0L;
            }
            int mulher = (pele & PELE_DE_MULHER) != 0 ? 1 : 0;
            int tom = (pele & 0x7) + 1;
            if (tom > TONS) {
                return 0L;
            }
            Object t = f.texturaDaBoca(NOME_BOCA[mulher][tom]);
            int estado = f.estado(t);
            if (estado == AUSENTE) {
                if (contar) {
                    CONTAGEM_DA_BOCA.incrementAndGet(1);
                }
                return 0L;
            }
            if (estado == CARREGANDO) {
                f.esperar(naoProntas, t);
                if (contar) {
                    CONTAGEM_DA_BOCA.incrementAndGet(2);
                }
            }
            return BOCA | (long) tom << BOCA_TOM | (mulher == 1 ? BOCA_MULHER : 0L);
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
            return 0L;
        }
    }

    static String nomeDaBoca(long codigo) {
        int tom = (int) (codigo >>> BOCA_TOM & 0x7);
        return (codigo & BOCA) == 0 || tom < 1 || tom > TONS ? null : NOME_BOCA[(codigo & BOCA_MULHER) != 0 ? 1 : 0][tom];
    }

    private static void porBoca(Fonte f, Object composta, long codigo) {
        String nome = nomeDaBoca(codigo);
        if (nome == null) {
            return;
        }
        Object camada = f.texturaDaBoca(nome);
        if (f.estado(camada) != PRONTA) {
            return;
        }
        f.por(composta, camada);
        if (contar) {
            CONTAGEM_DA_BOCA.incrementAndGet(0);
        }
    }

    private static void registrar(Object dono, int semente, int sexoDoCorpo, long codigo) {
        long marca = codigo;
        if (codigo != 0L) {
            CONTAGEM.incrementAndGet(0);
        } else if (ligada && !PedFaixa.explicita(semente)) {
            if (sexoDoCorpo >= 0 && (semente < 0 ? 1 : 0) != sexoDoCorpo) {
                CONTAGEM.incrementAndGet(2);
                marca = SEXO_DIFERENTE;
            } else if (zumbi && vanilla(semente)) {
                CONTAGEM.incrementAndGet(1);
                marca = VANILLA;
            }
        }
        MONTADAS.put(dono, marca);
    }

    private static boolean por(Fonte f, Object composta, String nome) {
        if (nome == null) {
            return false;
        }
        Object camada = f.textura(nome);
        if (f.estado(camada) != PRONTA) {
            return false;
        }
        f.por(composta, camada);
        return true;
    }

    public static void camadas(long codigo, Object composta) {
        if (codigo == 0L || composta == null) {
            return;
        }
        try {
            Fonte f = fonte;
            long pintura = codigo & ~BITS_DA_BOCA;
            if ((pintura & BASE) != 0) {
                Object pele = f.textura(nomeDaPele(pintura));
                if (f.estado(pele) != PRONTA || !f.trocarBase(composta, pele)) {
                    return;
                }
                if (contar) {
                    CONTAGEM.incrementAndGet(7);
                }
            }
            porBoca(f, composta, codigo);
            if (pintura == 0L) {
                return;
            }
            int postas = 0;
            postas += por(f, composta, nomeDoFisico(pintura)) ? 1 : 0;
            postas += por(f, composta, nomeDaDecomposicao(pintura)) ? 1 : 0;
            postas += por(f, composta, nomeDaCara(pintura)) ? 1 : 0;
            for (int i = 0; i < MAX_FERIDAS; i++) {
                postas += por(f, composta, nomeDaFerida(pintura, i)) ? 1 : 0;
            }
            if (contar) {
                CONTAGEM.incrementAndGet(5);
                CONTAGEM.addAndGet(6, postas);
            }
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        }
    }

    static void aoMudarDeFicha(int chave, int antiga, int nova) {
        if (!ligada || chave == PedJogadores.SEM_CHAVE || !fonte.desenha() || mesmaPintura(antiga, nova) || refazer >= REFAZER_MAX) {
            return;
        }
        for (int i = 0; i < refazer; i++) {
            if (REFAZER[i] == chave) {
                return;
            }
        }
        REFAZER[refazer] = chave;
        refazer++;
    }

    static boolean mesmaPintura(int antiga, int nova) {
        return decidir(antiga, PedFaixa.mulher(antiga) ? 1 : 0, 0) == decidir(nova, PedFaixa.mulher(nova) ? 1 : 0, 0);
    }

    static void passo(Collection<?> montados) {
        Fonte f = fonte;
        long agora = versao + PedFisico.versao();
        if (agora != versaoVista) {
            boolean primeira = versaoVista < 0;
            versaoVista = agora;
            if (!primeira) {
                for (Object personagem : montados) {
                    f.refazer(personagem);
                }
                if (contar) {
                    CONTAGEM.addAndGet(8, montados.size());
                }
            }
        }
        int total = refazer;
        refazer = 0;
        for (int k = 0; k < total; k++) {
            f.refazerJogador(REFAZER[k]);
        }
        if (contar) {
            CONTAGEM.addAndGet(8, total);
        }
    }

    public static void quadro(Collection<?> montados) {
        try {
            passo(montados);
        } catch (Throwable erro) {
            PedFisico.avisar(erro);
        }
    }

    static String texto(long codigo) {
        if (codigo == 0L) {
            return "fonte=nenhuma";
        }
        StringBuilder s = new StringBuilder();
        s.append((codigo & BASE) != 0 ? "fonte=smb" : "fonte=fisico").append(";mulher=").append(sexo(codigo));
        int celula = celulaDoCodigo(codigo);
        s.append(";fisico=").append(celula < 0 ? "nenhum" : GORDURAS[celula / 3] + "_" + MUSCULOS[celula % 3]);
        int estagio = estagio(codigo);
        s.append(";estagio=").append(estagio).append(";padrao=").append(estagio == 0 ? "" : padrao(codigo) == 0 ? "a" : "b");
        int cara = cara(codigo);
        s.append(";cara=").append(cara < 0 ? "nenhuma" : CARAS[cara]).append(";feridas=");
        for (int i = 0; i < MAX_FERIDAS; i++) {
            int f = ferida(codigo, i);
            if (f >= 0) {
                s.append(i == 0 ? "" : ",").append(FERIDAS[f]);
            }
        }
        s.append(";tom=").append(tom(codigo));
        if ((codigo & JOGADOR) != 0) {
            s.append(";pele=jogador").append((codigo & PELO) != 0 ? "_pelo" : "");
        }
        return s.toString();
    }

    static String explicar(int semente, int indiceDoTom) {
        return explicar(semente, indiceDoTom, false);
    }

    static String explicar(int semente, int indiceDoTom, boolean peloNoPeito) {
        if (semente == 0) {
            return null;
        }
        int sexo = PedFaixa.explicita(semente) ? PedFaixa.mulher(semente) ? 1 : 0 : semente < 0 ? 1 : 0;
        long codigo = decidir(semente, sexo, indiceDoTom, peloNoPeito);
        String texto = codigo == 0L && !PedFaixa.explicita(semente) && vanilla(semente) ? "fonte=vanilla;mulher=" + sexo
                : texto(codigo);
        return texto + ";semente=" + semente;
    }

    public static String descrever(Object dono, int indiceDoTom) {
        try {
            Object visual = dono instanceof IHumanVisual humano ? humano.getHumanVisual() : null;
            return explicar(dono == null ? 0 : PedNiveis.sementeDoNivel(dono), indiceDoTom, fonte.peloNoPeito(visual));
        } catch (ReflectiveOperationException | RuntimeException erro) {
            return null;
        }
    }

    public static String montada(Object dono) {
        Long codigo = dono == null ? null : MONTADAS.get(dono);
        if (codigo == null) {
            return null;
        }
        if (codigo == VANILLA) {
            return "fonte=vanilla";
        }
        return codigo == SEXO_DIFERENTE ? "fonte=nenhuma;motivo=sexo_da_malha" : texto(codigo);
    }

    public static String estado() {
        return "ligada=" + ligada + ";zumbi=" + zumbi + ";fisico=" + fisico + ";fisico_do_osso=" + PedFisico.ligado()
                + ";decididas=" + CONTAGEM.get(0) + ";vanilla=" + CONTAGEM.get(1) + ";sexo_diferente=" + CONTAGEM.get(2)
                + ";faltando=" + CONTAGEM.get(3) + ";esperas=" + CONTAGEM.get(4) + ";montadas=" + CONTAGEM.get(5) + ";camadas="
                + CONTAGEM.get(6) + ";bases=" + CONTAGEM.get(7) + ";refeitos=" + CONTAGEM.get(8) + ";grupos_calculados="
                + CONTAGEM.get(9) + ";bocas=" + CONTAGEM_DA_BOCA.get(0) + ";bocas_faltando=" + CONTAGEM_DA_BOCA.get(1)
                + ";bocas_esperando=" + CONTAGEM_DA_BOCA.get(2);
    }
}
