package com.simbaproduz.ped.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLongArray;
import zombie.ai.states.PlayerEmoteState;
import zombie.ai.states.SwipeStatePlayer;
import zombie.characters.CharacterStat;
import zombie.characters.IsoPlayer;
import zombie.characters.Moodles.Moodles;
import zombie.characters.Stats;
import zombie.inventory.types.HandWeapon;
import zombie.network.GameClient;
import zombie.network.packets.VariableSyncPacket;
import zombie.scripting.objects.MoodleType;

public final class PedRostoVivo {
    public static final String CHAVE = "SMBPedRosto";
    public static final String CHAVE_LEITURA = "SMBPedRostoVivo";
    public static final String CHAVE_SO_PISCAR = "SMBPedRostoSoPiscar";
    public static final String CHAVE_REACAO = "SMBPedReacao";
    static final String VERSAO = "rosto-vivo-v1;decisor-2;emocoes-1";
    static final int A_NEUTRO = 0;
    static final int A_DOR = 1;
    static final int A_PANICO = 2;
    static final int A_CANSACO = 3;
    static final int A_MIRA = 4;
    static final int A_SONO = 5;
    static final int A_GRITO = 6;
    static final int A_ALEGRIA = 7;
    static final int A_TRISTEZA = 8;
    static final int A_RAIVA = 9;
    static final int A_MEDO = 10;
    static final int A_NOJO = 11;
    static final int A_SURPRESA = 12;
    static final int A_ALIVIO = 13;
    static final int A_DESCONFIANCA = 14;
    static final int H_NEUTRO = 0;
    static final int H_DOR_LEVE = 1;
    static final int H_DOR = 2;
    static final int H_PANICO_LEVE = 3;
    static final int H_PANICO = 4;
    static final int H_CANSACO = 5;
    static final int H_SONOLENTO = 6;
    static final int H_TRISTE = 7;
    static final int H_CHORO = 8;
    static final String[] HUMORES = {"neutro", "dor_leve", "dor", "panico_leve", "panico", "cansaco", "sonolento", "triste", "choro"};
    static final int[] ATUACAO_DO_HUMOR = {A_NEUTRO, A_DOR, A_DOR, A_MEDO, A_PANICO, A_CANSACO, A_CANSACO, A_TRISTEZA, A_TRISTEZA};
    static final boolean[] FORTE = {false, false, true, false, true, false, true, false, true};
    static final double[] INICIO_HUMOR = {0.0, 4.4, 1.05, 0.75, 1.5, 0.0, 0.0, 0.9, 0.9};
    static final double[] RETOMA_HUMOR = {0.0, 4.4, 4.4, 1.3, 2.4, 0.0, 0.0, 2.45, 6.2};
    static final double[] LACO_DE = {-1.0, 4.4, -1.0, -1.0, -1.0, -1.0, -1.0, 2.45, -1.0};
    static final double[] LACO_ATE = {-1.0, 7.7, -1.0, -1.0, -1.0, -1.0, -1.0, 3.2, -1.0};
    static final int C_HUMOR = 0;
    static final int C_MIRA = 1;
    static final int C_ATAQUE = 2;
    static final int C_GRITO = 3;
    static final int C_GOLPE = 4;
    static final int C_SONO = 5;
    static final int C_MORTE = 6;
    static final int C_REACAO = 7;
    static final int C_MENU = 8;
    static final String[] CAMADAS = {"humor", "mira", "ataque", "grito", "golpe", "sono", "morte", "reacao", "menu"};
    static final int[] ATUACAO_DA_CAMADA = {-1, A_MIRA, A_GRITO, A_GRITO, A_DOR, A_SONO, A_DOR};
    static final double[] INICIO_CAMADA = {-1.0, 1.15, 1.5, 1.5, 1.3, 0.0, 1.3};
    static final double[] FIM_CAMADA = {-1.0, -1.0, 3.0, 3.6, 2.0, -1.0, -1.0};
    static final double MIRA_LACO_DE = 1.3;
    static final double MIRA_LACO_ATE = 4.4;
    static final double TIRO_T = 4.6;
    static final double TIRO_FIM = 5.9;
    static final double TIRO_VALE_S = 0.3;
    static final double MORTE_DE = 1.9;
    static final double MORTE_ATE = 3.25;
    static final double COCHILO_LIMITE = 2.3;
    static final double COCHILO_COMECA = 3.35;
    static final double TRANCO_T = 5.4;
    static final double ONDA_T = 1.05;
    static final double CALMA_DE = 4.4;
    static final double CALMA_ATE = 7.7;
    static final double ONDA_MIN_S = 4.0;
    static final double ONDA_MAX_S = 8.0;
    static final double ONDA_DURA_S = 3.4;
    static final double CHORO_T = 3.45;
    static final double CHORO_MIN_S = 6.0;
    static final double CHORO_MAX_S = 12.0;
    static final double MEDO_DEPOIS_DO_PANICO_T = 4.45;
    static final double AMOSTRA_S = 0.05;
    static final double HUMOR_S = 0.25;
    static final double MIRA_ENTRA_S = 0.2;
    static final double MIRA_SAI_S = 0.3;
    static final double ATAQUE_FOLGA_S = 6.0;
    static final double UNICO_MAX_S = 4.0;
    static final double SOBE_S = 0.5;
    static final double DESCE_S = 4.0;
    static final double MIN_HUMOR_S = 3.0;
    static final double REENVIO_S = 10.0;
    static final double PAUSA_COMANDO_S = 20.0;
    static final int NIVEL_MIN = 2;
    static final int NIVEL_FORTE = 3;
    static final int NIVEL_CHORO = 4;
    static final int OCULTO = 1 << 15;
    static final int MORTO = 1;
    static final int DORMINDO = 2;
    static final int GOLPE = 4;
    static final int GRITO_Q = 8;
    static final int ATAQUE = 16;
    static final int TIRO = 32;
    static final int MIRANDO = 64;
    static final int MOVENDO = 128;
    static final int DONO = 256;
    static final int SO_PISCAR = 512;
    static final int ATACADO = 1024;
    static final int SEM_PUBLICAR = -1;
    static final int BYTES_DO_PEDIDO = 2 + 2 + CHAVE.length() + 1 + 4;
    static final int BYTES_DA_REACAO = 2 + 2 + CHAVE_REACAO.length() + 1 + 4;
    static final int EMOCOES = 8;
    static final String[] EMOCOES_NOMES = {"alegria", "tristeza", "raiva", "medo_contido", "nojo", "surpresa", "alivio", "desconfianca"};
    static final int R_NADA = 0;
    static final int R_SORRISO = 9;
    static final int R_RAIVA = 10;
    static final int R_NOJO = 11;
    static final int R_SURPRESA = 12;
    static final int R_ALIVIO = 13;
    static final int R_DESCONFIANCA = 14;
    static final String[] REACOES = {"nenhuma", "alegria", "tristeza", "raiva", "medo_contido", "nojo", "surpresa", "alivio", "desconfianca",
            "sorriso", "raiva", "nojo", "surpresa", "alivio", "desconfianca"};
    static final int[] REACAO_ATUACAO = {-1, A_ALEGRIA, A_TRISTEZA, A_RAIVA, A_MEDO, A_NOJO, A_SURPRESA, A_ALIVIO, A_DESCONFIANCA, A_ALEGRIA, A_RAIVA,
            A_NOJO, A_SURPRESA, A_ALIVIO, A_DESCONFIANCA};
    static final int[] REACAO_PESO = {0, 9, 9, 9, 9, 9, 9, 9, 9, 1, 6, 4, 3, 2, 5};
    static final int SEQ = 16;
    static final double REACAO_FOLGA_S = 20.0;
    static final double REACAO_ESPERA_S = 4.0;
    static final double REACAO_FIM_S = 0.1;
    static final double SORRISO_PULO_DE = 1.95;
    static final double SORRISO_PULO_PARA = 5.6;
    static final double SORRISO_QUEDA = 5.0;
    static final double SORRISO_JANELA_S = 10.0;
    static final String[][] LEITURAS = new String[CAMADAS.length][HUMORES.length];
    static final String[][] LEITURAS_REACAO = new String[REACOES.length][HUMORES.length];
    private static final Object TRAVA = new Object();
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(6);
    private static volatile Mente[] mentes = new Mente[0];
    private static volatile boolean ligado = true;
    private static volatile boolean falhaAvisada;

    static {
        for (int c = 0; c < CAMADAS.length; c++) {
            for (int h = 0; h < HUMORES.length; h++) {
                LEITURAS[c][h] = "camada=" + CAMADAS[c] + ";humor=" + HUMORES[h] + ";" + VERSAO;
            }
        }
        for (int e = 1; e < REACOES.length; e++) {
            for (int h = 0; h < HUMORES.length; h++) {
                LEITURAS_REACAO[e][h] = "camada=" + CAMADAS[e <= EMOCOES ? C_MENU : C_REACAO] + ";humor=" + HUMORES[h] + ";emocao=" + REACOES[e] + ";"
                        + VERSAO;
            }
        }
        for (int e = 0; e < EMOCOES; e++) {
            if (!EMOCOES_NOMES[e].equals(PedRostoDados.NOMES[A_ALEGRIA + e]) || REACAO_ATUACAO[e + 1] != A_ALEGRIA + e) {
                throw new IllegalStateException("SMB PED rosto vivo: emocao " + EMOCOES_NOMES[e] + " fora da ordem do PedRostoDados");
            }
        }
    }

    private PedRostoVivo() {
    }

    static final class Mente {
        final PedRosto.Rosto rosto;
        long sorteio;
        double proxima = -1e9;
        double proximoHumor = -1e9;
        double proximaOpcao = -1e9;
        int antes;
        int humor = H_NEUTRO;
        int nivelHumor;
        double humorDesde = -1e9;
        int alvoVisto = -1;
        double alvoDesde;
        int publicado = -1;
        double publicadoEm = -1e9;
        boolean soPiscar;
        int camada = -1;
        int humorMostrado = -1;
        int unico = -1;
        boolean unicoPedido;
        double unicoEm;
        double ataqueEm = -1e9;
        boolean mira;
        double miraDesde = -1.0;
        double semMiraDesde = -1.0;
        boolean tiroPendente;
        double tiroEm;
        boolean depoisDoTiro;
        double proximaOnda = -1.0;
        double proximoChoro = -1.0;
        long esperado;
        boolean conhecido;
        double pausaAte = -1e9;
        long pedidos;
        long publicacoes;
        long trocasDeCamada;
        int leituraCamada = -1;
        int leituraHumor = -1;
        int leituraReacao = -1;
        int reacao = R_NADA;
        boolean reacaoEntrou;
        double reacaoEm;
        int reacaoSeq;
        long reacoes;
        final double[] folgaAte = new double[REACOES.length];
        int reacaoPublicada = -1;
        long reacoesPublicadas;
        int reacaoVista = -1;
        int chegouReacao = -1;
        volatile int foraCodigo;
        volatile long foraPedidos;
        long foraAtendidos;
        volatile boolean oculto;
        boolean teveForte;
        int cheiroAntes = -1;
        double infelicidade = -1.0;
        double infeliz = -1.0;
        double infelizEm = -1.0;

        Mente(PedRosto.Rosto rosto, long semente) {
            this.rosto = rosto;
            this.sorteio = semente == 0 ? 0x2545F4914F6CDD1DL : semente;
        }

        double sortear() {
            long x = sorteio;
            x ^= x << 13;
            x ^= x >>> 7;
            x ^= x << 17;
            sorteio = x;
            return (x >>> 11) * 0x1.0p-53;
        }
    }

    public static void ligar(boolean valor) {
        ligado = valor;
    }

    public static boolean ligado() {
        return ligado;
    }

    static Mente mente(PedRosto.Rosto r) {
        Mente[] lista = mentes;
        for (Mente m : lista) {
            if (m.rosto == r) {
                return m;
            }
        }
        synchronized (TRAVA) {
            for (Mente m : mentes) {
                if (m.rosto == r) {
                    return m;
                }
            }
            List<Mente> vivas = new ArrayList<>();
            for (Mente m : mentes) {
                if (m.rosto.dono.get() != null) {
                    vivas.add(m);
                }
            }
            Mente nova = new Mente(r, PedRosto.semente(r.dono.get()) ^ 0x5649564F524F5354L);
            vivas.add(nova);
            mentes = vivas.toArray(new Mente[0]);
            return nova;
        }
    }

    static int nivel(int n) {
        return Math.max(0, Math.min(4, n));
    }

    static int niveis(int dor, int panico, int sono, int folego) {
        return nivel(dor) | nivel(panico) << 3 | nivel(sono) << 6 | nivel(folego) << 9;
    }

    static int panicoDe(int niveis) {
        return Math.max(niveis >> 3 & 7, (niveis & OCULTO) != 0 ? NIVEL_MIN : 0);
    }

    static int humorAlvo(int niveis) {
        int dor = niveis & 7;
        int panico = panicoDe(niveis);
        int sono = niveis >> 6 & 7;
        int folego = niveis >> 9 & 7;
        int triste = niveis >> 12 & 7;
        int cansaco = Math.max(sono, folego);
        int maior = Math.max(Math.max(dor, triste), Math.max(panico, cansaco));
        if (maior < NIVEL_MIN) {
            return panico > 0 ? H_PANICO_LEVE : H_NEUTRO;
        }
        if (panico == maior) {
            return panico >= NIVEL_FORTE ? H_PANICO : H_PANICO_LEVE;
        }
        if (dor == maior) {
            return dor >= NIVEL_FORTE ? H_DOR : H_DOR_LEVE;
        }
        if (triste == maior) {
            return triste >= NIVEL_CHORO ? H_CHORO : H_TRISTE;
        }
        return sono >= NIVEL_FORTE ? H_SONOLENTO : H_CANSACO;
    }

    static int nivelDoAlvo(int niveis) {
        int dor = niveis & 7;
        int panico = panicoDe(niveis);
        int cansaco = Math.max(niveis >> 6 & 7, niveis >> 9 & 7);
        return Math.max(Math.max(dor, niveis >> 12 & 7), Math.max(panico, cansaco));
    }

    static int humorDoDono(Mente m, int niveis, double agora) {
        int alvo = humorAlvo(niveis);
        int nivelAlvo = nivelDoAlvo(niveis);
        if (alvo == m.humor) {
            m.alvoVisto = -1;
            m.nivelHumor = nivelAlvo;
        } else {
            if (alvo != m.alvoVisto) {
                m.alvoVisto = alvo;
                m.alvoDesde = agora;
            }
            boolean sobe = m.humor == H_NEUTRO || nivelAlvo > m.nivelHumor;
            double firme = agora - m.alvoDesde;
            double segurado = agora - m.humorDesde;
            boolean muda = sobe ? firme >= SOBE_S && (m.humor == H_NEUTRO || segurado >= MIN_HUMOR_S)
                    : firme >= DESCE_S && segurado >= MIN_HUMOR_S;
            if (muda) {
                m.humor = alvo;
                m.nivelHumor = nivelAlvo;
                m.humorDesde = agora;
                m.alvoVisto = -1;
            }
        }
        if (m.humor != m.publicado || agora - m.publicadoEm >= REENVIO_S) {
            m.publicado = m.humor;
            m.publicadoEm = agora;
            m.publicacoes++;
            return m.humor;
        }
        return SEM_PUBLICAR;
    }

    static boolean pedirReacao(Mente m, int codigo, double agora) {
        if (agora < m.folgaAte[codigo] || m.reacao != R_NADA && REACAO_PESO[m.reacao] >= REACAO_PESO[codigo]) {
            return false;
        }
        m.folgaAte[codigo] = agora + REACAO_FOLGA_S;
        iniciarReacao(m, codigo, agora);
        return true;
    }

    static void iniciarReacao(Mente m, int codigo, double agora) {
        m.reacao = codigo;
        m.reacaoEntrou = false;
        m.reacaoEm = agora;
        m.reacaoSeq = (m.reacaoSeq + 1) % SEQ;
        m.reacoes++;
    }

    static void fimDaReacao(Mente m) {
        m.reacao = R_NADA;
        m.reacaoEntrou = false;
    }

    static void gatilhos(Mente m, int niveis, double agora) {
        int panico = niveis >> 3 & 7;
        if (panico >= NIVEL_FORTE) {
            m.teveForte = true;
        } else if (panico == 0 && m.teveForte) {
            m.teveForte = false;
            pedirReacao(m, R_ALIVIO, agora);
        }
        int cheiro = niveis >> 16 & 7;
        if (cheiro > 0 && m.cheiroAntes == 0) {
            pedirReacao(m, R_NOJO, agora);
        }
        m.cheiroAntes = cheiro;
        double infeliz = m.infelicidade;
        if (infeliz < 0.0) {
            return;
        }
        if (m.infelizEm < 0.0 || infeliz > m.infeliz || agora - m.infelizEm > SORRISO_JANELA_S) {
            m.infeliz = infeliz;
            m.infelizEm = agora;
        } else if (m.infeliz - infeliz >= SORRISO_QUEDA) {
            m.infeliz = infeliz;
            m.infelizEm = agora;
            pedirReacao(m, R_SORRISO, agora);
        }
    }

    static void deFora(Mente m, double agora) {
        if (m.foraPedidos == m.foraAtendidos) {
            return;
        }
        m.foraAtendidos = m.foraPedidos;
        int codigo = m.foraCodigo;
        if (codigo > R_NADA && codigo <= EMOCOES) {
            iniciarReacao(m, codigo, agora);
        } else if (codigo > EMOCOES && codigo < REACOES.length) {
            pedirReacao(m, codigo, agora);
        }
    }

    static void receberReacao(Mente m, double agora) {
        int v = m.chegouReacao;
        if (v < 0 || v == m.reacaoVista) {
            return;
        }
        m.reacaoVista = v;
        int codigo = v % SEQ;
        if (codigo > R_NADA && codigo < REACOES.length) {
            iniciarReacao(m, codigo, agora);
        }
    }

    static double efetivo(PedRosto.Rosto r, int a, double agora) {
        PedRosto.Atuacao at = PedRosto.ATUACOES[a];
        double t = PedRosto.tempo(r, a, r.inicio, agora);
        if (at.lacoDe >= 0 && t >= at.dur) {
            t = at.lacoDe + (t - at.lacoDe) % (at.lacoAte - at.lacoDe);
        }
        return t;
    }

    static void pedir(Mente m, PedRosto.Rosto r, int a, double t) {
        r.pedidoCodigo = a;
        r.pedidoDecorrido = Math.max(0.0, t - PedRosto.ATUACOES[a].entrada);
        r.pedidos++;
        m.esperado = r.pedidos;
        m.pedidos++;
        PedRosto.contar(1);
    }

    static void iniciar(Mente m, int camada, double agora) {
        m.unico = camada;
        m.unicoEm = agora;
        m.unicoPedido = false;
    }

    static void proximaOnda(Mente m, double agora, boolean agoraMesmo) {
        double intervalo = ONDA_MIN_S + (ONDA_MAX_S - ONDA_MIN_S) * m.sortear();
        m.proximaOnda = agora + intervalo - (agoraMesmo ? 0.0 : ONDA_DURA_S);
    }

    static void proximoChoro(Mente m, double agora, double t) {
        m.proximoChoro = agora + Math.max(0.0, RETOMA_HUMOR[H_CHORO] - t) + CHORO_MIN_S + (CHORO_MAX_S - CHORO_MIN_S) * m.sortear();
    }

    static double inicio(int humor, int antes) {
        if (humor == H_CHORO && antes == H_TRISTE) {
            return CHORO_T;
        }
        if (humor == H_PANICO_LEVE && antes == H_PANICO) {
            return MEDO_DEPOIS_DO_PANICO_T;
        }
        return INICIO_HUMOR[humor];
    }

    static void compor(Mente m, PedRosto.Rosto r, int sinais, int humor, double agora) {
        int sobe = sinais & ~m.antes;
        m.antes = sinais;
        if (m.conhecido && r.pedidos != m.esperado) {
            m.pausaAte = agora + PAUSA_COMANDO_S;
            m.camada = -1;
            m.unico = -1;
            fimDaReacao(m);
        }
        m.esperado = r.pedidos;
        m.conhecido = true;
        boolean mirando = (sinais & MIRANDO) != 0;
        if (mirando) {
            if (m.miraDesde < 0) {
                m.miraDesde = agora;
            }
            m.semMiraDesde = -1.0;
        } else {
            m.miraDesde = -1.0;
            if (m.semMiraDesde < 0) {
                m.semMiraDesde = agora;
            }
        }
        if (!m.mira && mirando && agora - m.miraDesde >= MIRA_ENTRA_S) {
            m.mira = true;
        }
        if (m.mira && !mirando && agora - m.semMiraDesde >= MIRA_SAI_S) {
            m.mira = false;
        }
        if ((sobe & TIRO) != 0) {
            m.mira = true;
            m.tiroPendente = true;
            m.tiroEm = agora;
        }
        if (m.tiroPendente && agora - m.tiroEm > TIRO_VALE_S) {
            m.tiroPendente = false;
        }
        boolean menu = m.reacao > R_NADA && m.reacao <= EMOCOES;
        if ((sobe & GOLPE) != 0) {
            iniciar(m, C_GOLPE, agora);
        } else if ((sobe & GRITO_Q) != 0 && m.unico != C_GOLPE) {
            iniciar(m, C_GRITO, agora);
        } else if ((sobe & ATAQUE) != 0 && m.unico < 0 && !menu && agora - m.ataqueEm >= ATAQUE_FOLGA_S) {
            iniciar(m, C_ATAQUE, agora);
            m.ataqueEm = agora;
        }
        if ((sobe & ATACADO) != 0 && (sinais & DONO) != 0) {
            pedirReacao(m, R_RAIVA, agora);
        }
        if (m.unico >= 0 && agora - m.unicoEm > UNICO_MAX_S) {
            m.unico = -1;
        }
        if (m.reacao != R_NADA && !m.reacaoEntrou && agora - m.reacaoEm > REACAO_ESPERA_S) {
            fimDaReacao(m);
        }
        menu = m.reacao > R_NADA && m.reacao <= EMOCOES;
        int alvo;
        int h = humor;
        if ((sinais & SO_PISCAR) != 0) {
            alvo = C_HUMOR;
            h = H_NEUTRO;
            m.unico = -1;
        } else if ((sinais & MORTO) != 0) {
            alvo = C_MORTE;
        } else if ((sinais & DORMINDO) != 0) {
            alvo = C_SONO;
            m.unico = -1;
        } else if (m.unico == C_GOLPE || m.unico == C_GRITO) {
            alvo = m.unico;
        } else if (menu) {
            alvo = C_MENU;
        } else if (m.unico >= 0) {
            alvo = m.unico;
        } else if (m.reacao != R_NADA) {
            alvo = C_REACAO;
        } else if (m.mira) {
            alvo = C_MIRA;
        } else {
            alvo = C_HUMOR;
        }
        if (m.reacaoEntrou && alvo != C_REACAO && alvo != C_MENU) {
            fimDaReacao(m);
        }
        if (agora < m.pausaAte || r.pedidos != r.atendidos) {
            return;
        }
        boolean emocao = alvo == C_REACAO || alvo == C_MENU;
        boolean muda = alvo != m.camada || alvo == C_HUMOR && h != m.humorMostrado || alvo == m.unico && !m.unicoPedido
                || emocao && !m.reacaoEntrou;
        if (muda) {
            entrar(m, r, alvo, h, (sinais & MOVENDO) != 0, agora);
        } else {
            manter(m, r, alvo, h, (sinais & MOVENDO) != 0, agora);
        }
    }

    static void entrar(Mente m, PedRosto.Rosto r, int alvo, int humor, boolean movendo, double agora) {
        int antes = m.camada;
        int humorAntes = m.humorMostrado;
        m.camada = alvo;
        m.trocasDeCamada++;
        if (alvo == C_HUMOR) {
            m.humorMostrado = humor;
            int a = ATUACAO_DO_HUMOR[humor];
            if (antes == C_HUMOR && humorAntes >= 0) {
                boolean mesma = a == ATUACAO_DO_HUMOR[humorAntes];
                if (mesma && !(FORTE[humor] && !FORTE[humorAntes]) && r.atual == a) {
                    manter(m, r, alvo, humor, movendo, agora);
                    return;
                }
                if (a == A_NEUTRO && r.atual == A_NEUTRO) {
                    return;
                }
                double t0 = inicio(humor, humorAntes);
                pedir(m, r, a, t0);
                if (humor == H_DOR) {
                    proximaOnda(m, agora, true);
                }
                if (humor == H_CHORO) {
                    proximoChoro(m, agora, t0);
                }
                return;
            }
            if (a == A_NEUTRO && r.atual == A_NEUTRO) {
                return;
            }
            pedir(m, r, a, RETOMA_HUMOR[humor]);
            if (humor == H_DOR) {
                proximaOnda(m, agora, false);
            }
            if (humor == H_CHORO) {
                proximoChoro(m, agora, RETOMA_HUMOR[humor]);
            }
            return;
        }
        if (alvo == C_REACAO || alvo == C_MENU) {
            int a = REACAO_ATUACAO[m.reacao];
            m.reacaoEntrou = true;
            pedir(m, r, a, PedRosto.ATUACOES[a].entrada);
            return;
        }
        if (alvo == C_MIRA) {
            m.depoisDoTiro = false;
            if (m.tiroPendente) {
                m.tiroPendente = false;
                m.depoisDoTiro = true;
                pedir(m, r, A_MIRA, TIRO_T);
            } else {
                pedir(m, r, A_MIRA, antes == C_HUMOR || antes < 0 ? INICIO_CAMADA[C_MIRA] : MIRA_LACO_DE);
            }
            return;
        }
        pedir(m, r, ATUACAO_DA_CAMADA[alvo], INICIO_CAMADA[alvo]);
        if (alvo == m.unico) {
            m.unicoPedido = true;
        }
    }

    static void manter(Mente m, PedRosto.Rosto r, int alvo, int humor, boolean movendo, double agora) {
        if (alvo == C_HUMOR) {
            int a = ATUACAO_DO_HUMOR[humor];
            if (r.atual != a) {
                pedir(m, r, a, RETOMA_HUMOR[humor]);
                if (humor == H_DOR) {
                    proximaOnda(m, agora, false);
                }
                if (humor == H_CHORO) {
                    proximoChoro(m, agora, RETOMA_HUMOR[humor]);
                }
                return;
            }
            if (a == A_NEUTRO) {
                return;
            }
            double t = efetivo(r, a, agora);
            if (humor == H_DOR) {
                if (t >= CALMA_DE) {
                    if (agora >= m.proximaOnda) {
                        pedir(m, r, A_DOR, ONDA_T);
                        proximaOnda(m, agora, true);
                    } else if (t >= CALMA_ATE) {
                        pedir(m, r, A_DOR, CALMA_DE);
                    }
                }
                return;
            }
            if (humor == H_CHORO) {
                if (t >= RETOMA_HUMOR[H_CHORO] && agora >= m.proximoChoro) {
                    pedir(m, r, A_TRISTEZA, CHORO_T);
                    proximoChoro(m, agora, CHORO_T);
                }
                return;
            }
            if (a == A_CANSACO) {
                if (humor == H_SONOLENTO && !movendo) {
                    return;
                }
                if (t >= COCHILO_LIMITE && t < COCHILO_COMECA) {
                    pedir(m, r, A_CANSACO, 0.0);
                } else if (t >= COCHILO_COMECA && t < TRANCO_T) {
                    pedir(m, r, A_CANSACO, TRANCO_T);
                }
                return;
            }
            if (LACO_DE[humor] >= 0) {
                if (t >= LACO_ATE[humor]) {
                    pedir(m, r, a, LACO_DE[humor]);
                } else if (t < INICIO_HUMOR[humor] - 1e-6) {
                    pedir(m, r, a, INICIO_HUMOR[humor]);
                }
            }
            return;
        }
        if (alvo == C_REACAO || alvo == C_MENU) {
            int a = REACAO_ATUACAO[m.reacao];
            double t = PedRosto.tempo(r, a, r.inicio, agora);
            if (r.atual != a || t >= PedRosto.ATUACOES[a].dur - REACAO_FIM_S) {
                fimDaReacao(m);
            } else if (m.reacao == R_SORRISO && t >= SORRISO_PULO_DE && t < SORRISO_PULO_PARA) {
                pedir(m, r, a, SORRISO_PULO_PARA);
            }
            return;
        }
        if (alvo == C_MIRA) {
            if (r.atual != A_MIRA) {
                pedir(m, r, A_MIRA, MIRA_LACO_DE);
                return;
            }
            double t = efetivo(r, A_MIRA, agora);
            if (m.tiroPendente) {
                m.tiroPendente = false;
                m.depoisDoTiro = true;
                pedir(m, r, A_MIRA, TIRO_T);
                return;
            }
            if (m.depoisDoTiro) {
                if (t >= TIRO_FIM) {
                    m.depoisDoTiro = false;
                    pedir(m, r, A_MIRA, MIRA_LACO_DE);
                }
                return;
            }
            if (t >= MIRA_LACO_ATE || t < INICIO_CAMADA[C_MIRA] - 1e-6) {
                pedir(m, r, A_MIRA, MIRA_LACO_DE);
            }
            return;
        }
        int a = ATUACAO_DA_CAMADA[alvo];
        if (alvo == C_SONO) {
            if (r.atual != A_SONO) {
                pedir(m, r, A_SONO, 0.0);
            }
            return;
        }
        if (alvo == C_MORTE) {
            if (r.atual != A_DOR) {
                pedir(m, r, A_DOR, INICIO_CAMADA[C_MORTE]);
                return;
            }
            if (efetivo(r, A_DOR, agora) >= MORTE_ATE) {
                pedir(m, r, A_DOR, MORTE_DE);
            }
            return;
        }
        if (r.atual != a || efetivo(r, a, agora) >= FIM_CAMADA[alvo]) {
            m.unico = -1;
        }
    }

    static int tique(Mente m, PedRosto.Rosto r, int sinais, int niveis, int recebido, double agora) {
        if (agora < m.proxima) {
            return SEM_PUBLICAR;
        }
        m.proxima = agora + AMOSTRA_S;
        int publicar = SEM_PUBLICAR;
        int humor;
        if ((sinais & DONO) != 0) {
            if (agora >= m.proximoHumor) {
                m.proximoHumor = agora + HUMOR_S;
                publicar = humorDoDono(m, niveis, agora);
                gatilhos(m, niveis, agora);
            }
            deFora(m, agora);
            humor = m.humor;
        } else {
            humor = recebido >= 0 && recebido < HUMORES.length ? recebido : H_NEUTRO;
            receberReacao(m, agora);
        }
        compor(m, r, sinais, humor, agora);
        CONTAGEM.incrementAndGet(0);
        return publicar;
    }

    static int ler(IsoPlayer p) {
        int s = 0;
        if (p.isDead()) {
            s |= MORTO;
        }
        if (p.isAsleep()) {
            s |= DORMINDO;
        }
        if (p.hasHitReaction() || p.isKnockedDown()) {
            s |= GOLPE;
        }
        if (p.isCurrentState(PlayerEmoteState.instance()) && "shout".equals(p.getVariableString("emote"))) {
            s |= GRITO_Q;
        }
        if (p.isCurrentState(SwipeStatePlayer.instance()) && !p.isDoGrapple() && !p.isGrappling()) {
            boolean fogo = p.getPrimaryHandItem() instanceof HandWeapon arma && arma.isRanged() && !p.isDoShove();
            s |= fogo ? TIRO : ATAQUE;
        }
        if (p.isAiming()) {
            s |= MIRANDO;
        }
        if (p.isPlayerMoving()) {
            s |= MOVENDO;
        }
        return s;
    }

    static boolean jogadorAtacou(Object atacante, Object vitima) {
        return atacante instanceof IsoPlayer && atacante != vitima;
    }

    static boolean atacadoPorJogador(IsoPlayer p) {
        return jogadorAtacou(p.getAttackedBy(), p);
    }

    static int lerNiveis(IsoPlayer p) {
        Moodles md = p.getMoodles();
        if (md == null) {
            return 0;
        }
        return niveis(md.getMoodleLevel(MoodleType.PAIN), md.getMoodleLevel(MoodleType.PANIC), md.getMoodleLevel(MoodleType.TIRED),
                md.getMoodleLevel(MoodleType.ENDURANCE)) | nivel(md.getMoodleLevel(MoodleType.UNHAPPY)) << 12
                | nivel(md.getMoodleLevel(MoodleType.NOXIOUS_SMELL)) << 16;
    }

    static double lerInfelicidade(IsoPlayer p) {
        Stats s = p.getStats();
        return s == null ? -1.0 : s.get(CharacterStat.UNHAPPINESS);
    }

    static int recebido(IsoPlayer p) {
        float v = p.getVariableFloat(CHAVE, 0.0f);
        int h = (int) v;
        return h == v && h >= 0 && h < HUMORES.length ? h : H_NEUTRO;
    }

    static int reacaoDoValor(float v) {
        int c = (int) v;
        return c == v && c >= 0 && c < SEQ * SEQ ? c : -1;
    }

    static int recebidaReacao(IsoPlayer p) {
        return reacaoDoValor(p.getVariableFloat(CHAVE_REACAO, -1.0f));
    }

    static boolean soPiscar() {
        IsoPlayer local = IsoPlayer.getInstance();
        return local != null && local.getVariableBoolean(CHAVE_SO_PISCAR, false);
    }

    static void publicar(IsoPlayer p, int humor) {
        if (!VariableSyncPacket.syncedVariables.contains(CHAVE)) {
            VariableSyncPacket.syncedVariables.add(CHAVE);
        }
        p.setVariable(CHAVE, (float) humor);
        CONTAGEM.incrementAndGet(1);
    }

    static void publicarReacao(IsoPlayer p, int valor) {
        if (!VariableSyncPacket.syncedVariables.contains(CHAVE_REACAO)) {
            VariableSyncPacket.syncedVariables.add(CHAVE_REACAO);
        }
        p.setVariable(CHAVE_REACAO, (float) valor);
        CONTAGEM.incrementAndGet(3);
    }

    static int valorDaReacao(Mente m) {
        return m.reacao + SEQ * m.reacaoSeq;
    }

    static boolean reacaoAPublicar(Mente m) {
        int v = valorDaReacao(m);
        if (v == m.reacaoPublicada) {
            return false;
        }
        m.reacaoPublicada = v;
        m.reacoesPublicadas++;
        return true;
    }

    static boolean pedirDeFora(Mente m, int codigo) {
        if (codigo <= R_NADA || codigo >= REACOES.length) {
            return false;
        }
        m.foraCodigo = codigo;
        m.foraPedidos++;
        CONTAGEM.incrementAndGet(4);
        return true;
    }

    static boolean pedirDeFora(Object personagem, int codigo) {
        return personagem instanceof IsoPlayer && pedirDeFora(mente(PedRosto.rosto(personagem)), codigo);
    }

    static int codigoDaEmocao(String nome) {
        for (int e = 0; e < EMOCOES; e++) {
            if (EMOCOES_NOMES[e].equals(nome)) {
                return e + 1;
            }
        }
        return R_NADA;
    }

    static int codigoDaReacao(String nome) {
        for (int c = EMOCOES + 1; c < REACOES.length; c++) {
            if (REACOES[c].equals(nome)) {
                return c;
            }
        }
        return R_NADA;
    }

    public static boolean interpretar(Object personagem, String nome) {
        return pedirDeFora(personagem, codigoDaEmocao(nome));
    }

    public static boolean reagir(Object personagem, String nome) {
        return pedirDeFora(personagem, codigoDaReacao(nome));
    }

    static void oculto(Object personagem, boolean valor) {
        if (personagem instanceof IsoPlayer) {
            mente(PedRosto.rosto(personagem)).oculto = valor;
        }
    }

    public static void decidir(IsoPlayer p, PedRosto.Rosto r, double agora) {
        if (!ligado || p == null || r == null) {
            return;
        }
        try {
            Mente m = mente(r);
            if (agora < m.proxima) {
                return;
            }
            boolean dono = !GameClient.client || p.isLocalPlayer();
            if (agora >= m.proximaOpcao) {
                m.proximaOpcao = agora + HUMOR_S;
                m.soPiscar = soPiscar();
            }
            int sinais = ler(p) | (dono ? DONO : 0) | (m.soPiscar ? SO_PISCAR : 0);
            if (dono && (sinais & GOLPE) != 0 && atacadoPorJogador(p)) {
                sinais |= ATACADO;
            }
            boolean amostra = dono && agora >= m.proximoHumor;
            int niveis = amostra ? lerNiveis(p) | (m.oculto ? OCULTO : 0) : 0;
            if (amostra) {
                m.infelicidade = lerInfelicidade(p);
            }
            int chegou = dono ? -1 : recebido(p);
            m.chegouReacao = dono ? -1 : recebidaReacao(p);
            int publicar = tique(m, r, sinais, niveis, chegou, agora);
            if (publicar >= 0 && GameClient.client && p.isLocalPlayer()) {
                publicar(p, publicar);
            }
            if (dono && GameClient.client && p.isLocalPlayer() && reacaoAPublicar(m)) {
                publicarReacao(p, m.reacaoPublicada);
            }
            int humor = m.camada == C_HUMOR ? m.humorMostrado : dono ? m.humor : chegou;
            int reacao = m.camada == C_REACAO || m.camada == C_MENU ? m.reacao : R_NADA;
            if (m.camada >= 0 && humor >= 0 && (m.camada != m.leituraCamada || humor != m.leituraHumor || reacao != m.leituraReacao)) {
                m.leituraCamada = m.camada;
                m.leituraHumor = humor;
                m.leituraReacao = reacao;
                p.setVariable(CHAVE_LEITURA, reacao > R_NADA ? LEITURAS_REACAO[reacao][humor] : LEITURAS[m.camada][humor]);
            }
        } catch (Throwable erro) {
            CONTAGEM.incrementAndGet(2);
            if (!falhaAvisada) {
                falhaAvisada = true;
                PedFisico.avisar(erro);
            }
        }
    }

    static String contagem() {
        return String.format(Locale.ROOT, "vivo_tiques=%d;vivo_publicacoes=%d;vivo_falhas=%d;mentes=%d;ligado=%s;reacoes_publicadas=%d;pedidos_de_fora=%d",
                CONTAGEM.get(0), CONTAGEM.get(1), CONTAGEM.get(2), mentes.length, ligado, CONTAGEM.get(3), CONTAGEM.get(4));
    }
}
