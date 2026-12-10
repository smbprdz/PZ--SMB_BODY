package com.simbaproduz.ped.runtime;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoZombie;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;

public final class PedRoupaEspera {
    static final int EM_VOO = 2;
    static final int TENTATIVAS = 3;
    static final long TETO_NS = 120_000_000_000L;
    static final int AUSENTE = 0;
    static final int CARREGANDO = 1;
    static final int PRONTO = 2;
    static final int FALHOU = 3;
    static final int VANILLA = 0;
    static final int PEDIDOS = 1;
    static final int PRONTOS = 2;
    static final int FALHAS = 3;
    static final int REFEITOS = 4;
    static final int MARCADA_PRONTA = 5;
    static final int VANILLA_POR_FALHA = 6;
    static final int MAIOR_FILA = 7;
    static final int RODADAS = 8;

    interface Modelos {
        int estado(String malha, String tex, String shader);

        void carregar(String malha, String tex, String shader);
    }

    static final class Pedido {
        final String marcado;
        final String tex;
        final String shader;
        final String chave;
        final Set<Object> quem = Collections.newSetFromMap(new WeakHashMap<>());
        long desde;
        int tentativas;

        Pedido(String marcado, String tex, String shader, String chave) {
            this.marcado = marcado;
            this.tex = tex;
            this.shader = shader;
            this.chave = chave;
        }
    }

    private static final class DoJogo implements Modelos {
        @Override
        public int estado(String malha, String tex, String shader) {
            Model m = ModelManager.instance.tryGetLoadedModel(malha, tex, false, shader, false);
            if (m == null) {
                return AUSENTE;
            }
            if (m.isReady()) {
                return PRONTO;
            }
            return m.isFailure() ? FALHOU : CARREGANDO;
        }

        @Override
        public void carregar(String malha, String tex, String shader) {
            ModelManager.instance.loadAdditionalModel(malha, tex, false, shader);
        }
    }

    static volatile boolean ligada = true;
    static volatile Modelos modelos = new DoJogo();
    static volatile Consumer<Object> refazer = PedFilaDeRefazer::pedir;
    static volatile LongSupplier relogio = System::nanoTime;
    static volatile Collection<?> montados;
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(9);
    private static final Map<String, Pedido> PEDIDO = new HashMap<>();
    private static final ArrayDeque<Pedido> FILA = new ArrayDeque<>();
    private static final List<Pedido> VOANDO = new ArrayList<>();
    private static final Map<Object, Set<Pedido>> ESPERANDO = new WeakHashMap<>();
    private static final Set<String> FALHARAM = new HashSet<>();
    private static long rodadaDesde;
    private static long ultimaPronta;
    private static long pedidosNaRodada;

    private PedRoupaEspera() {
    }

    public static void ligar(boolean valor) {
        ligada = valor;
    }

    public static String escolher(String atual, String tex, IsoGameCharacter personagem, String shader) {
        return seguro(atual, tex, personagem, shader, personagem instanceof IsoZombie);
    }

    static String seguro(String atual, String tex, Object personagem, String shader, boolean zumbi) {
        try {
            return decidir(atual, tex, personagem, shader, zumbi);
        } catch (Throwable erro) {
            PedRoupaGancho.avisar(erro);
            return atual;
        }
    }

    static String chave(String marcado, String tex, String shader) {
        return marcado + "&" + tex + "&" + shader;
    }

    static int marca(String nome) {
        return nome == null ? -1 : nome.indexOf("|" + PedRoupaGancho.MARCA);
    }

    static synchronized String decidir(String atual, String tex, Object personagem, String shader, boolean zumbi) {
        if (!ligada || !zumbi) {
            return atual;
        }
        int barra = marca(atual);
        if (barra <= 0) {
            return atual;
        }
        String vanilla = atual.substring(0, barra);
        String chave = chave(atual, tex, shader);
        if (FALHARAM.contains(chave)) {
            CONTAGEM.incrementAndGet(VANILLA_POR_FALHA);
            return vanilla;
        }
        int estado = modelos.estado(atual, tex, shader);
        if (estado == PRONTO) {
            CONTAGEM.incrementAndGet(MARCADA_PRONTA);
            return atual;
        }
        if (estado == FALHOU) {
            FALHARAM.add(chave);
            CONTAGEM.incrementAndGet(VANILLA_POR_FALHA);
            return vanilla;
        }
        Pedido pd = PEDIDO.get(chave);
        if (pd == null) {
            pd = new Pedido(atual, tex, shader, chave);
            PEDIDO.put(chave, pd);
            FILA.addLast(pd);
            CONTAGEM.incrementAndGet(PEDIDOS);
            if (pedidosNaRodada == 0L) {
                rodadaDesde = relogio.getAsLong();
                CONTAGEM.incrementAndGet(RODADAS);
            }
            pedidosNaRodada++;
            long fila = FILA.size() + VOANDO.size();
            CONTAGEM.accumulateAndGet(MAIOR_FILA, fila, Math::max);
        }
        if (personagem != null && pd.quem.add(personagem)) {
            ESPERANDO.computeIfAbsent(personagem, k -> new HashSet<>()).add(pd);
        }
        CONTAGEM.incrementAndGet(VANILLA);
        return vanilla;
    }

    static void quadro(Collection<?> vivos) {
        montados = vivos;
        quadro();
    }

    static synchronized void quadro() {
        if (VOANDO.isEmpty() && FILA.isEmpty()) {
            return;
        }
        long agora = relogio.getAsLong();
        for (Iterator<Pedido> it = VOANDO.iterator(); it.hasNext(); ) {
            Pedido pd = it.next();
            int estado = modelos.estado(pd.marcado, pd.tex, pd.shader);
            if (estado == AUSENTE && pd.tentativas < TENTATIVAS) {
                pd.tentativas++;
                modelos.carregar(pd.marcado, pd.tex, pd.shader);
            } else if (estado == PRONTO || estado == FALHOU || estado == AUSENTE || agora - pd.desde > TETO_NS) {
                it.remove();
                concluir(pd, estado == PRONTO ? PRONTO : FALHOU);
            }
        }
        while (VOANDO.size() < EM_VOO && !FILA.isEmpty()) {
            Pedido pd = FILA.pollFirst();
            int estado = modelos.estado(pd.marcado, pd.tex, pd.shader);
            if (estado == PRONTO || estado == FALHOU) {
                concluir(pd, estado);
                continue;
            }
            if (estado == AUSENTE) {
                pd.tentativas++;
                modelos.carregar(pd.marcado, pd.tex, pd.shader);
            }
            pd.desde = agora;
            VOANDO.add(pd);
        }
        if (VOANDO.isEmpty() && FILA.isEmpty() && pedidosNaRodada > 0L) {
            PedRoupaGancho.registrar(String.format(Locale.ROOT, "[SMB PED] roupa espera: %d pecas vestidas na vanilla enquanto ajustavam, a ultima ficou pronta"
                            + " %.1f s depois da primeira; %s", pedidosNaRodada, (ultimaPronta - rodadaDesde) / 1e9, resumo()));
            pedidosNaRodada = 0L;
        }
    }

    private static void concluir(Pedido pd, int estado) {
        PEDIDO.remove(pd.chave);
        if (estado == FALHOU) {
            FALHARAM.add(pd.chave);
            CONTAGEM.incrementAndGet(FALHAS);
        } else {
            CONTAGEM.incrementAndGet(PRONTOS);
        }
        ultimaPronta = relogio.getAsLong();
        for (Object personagem : new ArrayList<>(pd.quem)) {
            Set<Pedido> falta = ESPERANDO.get(personagem);
            if (falta == null) {
                continue;
            }
            falta.remove(pd);
            if (falta.isEmpty()) {
                ESPERANDO.remove(personagem);
                refazer.accept(personagem);
                CONTAGEM.incrementAndGet(REFEITOS);
            }
        }
        pd.quem.clear();
    }

    static synchronized String resumo() {
        return "espera vanilla=" + CONTAGEM.get(VANILLA) + " pedidas=" + CONTAGEM.get(PEDIDOS) + " prontas=" + CONTAGEM.get(PRONTOS) + " falhas="
                + CONTAGEM.get(FALHAS) + " refeitos=" + CONTAGEM.get(REFEITOS) + " marcada_pronta=" + CONTAGEM.get(MARCADA_PRONTA) + " vanilla_por_falha="
                + CONTAGEM.get(VANILLA_POR_FALHA) + " maior_fila=" + CONTAGEM.get(MAIOR_FILA) + " fila=" + FILA.size() + " voando=" + VOANDO.size()
                + " esperando=" + ESPERANDO.size() + " rodadas=" + CONTAGEM.get(RODADAS);
    }

    public static String censo() {
        int zumbis = 0;
        int comFalta = 0;
        int semCabelo = 0;
        int pecas = 0;
        int esperando = 0;
        try {
            Collection<?> vivos = montados;
            if (vivos != null) {
                for (Object o : vivos.toArray()) {
                    if (!(o instanceof IsoZombie z)) {
                        continue;
                    }
                    zumbis++;
                    ModelInstance mi = z.getModelInstance();
                    int[] falta = new int[2];
                    if (mi != null) {
                        faltando(mi, falta);
                    }
                    pecas += falta[0];
                    comFalta += falta[0] > 0 ? 1 : 0;
                    semCabelo += falta[1] > 0 ? 1 : 0;
                    synchronized (PedRoupaEspera.class) {
                        esperando += ESPERANDO.containsKey(z) ? 1 : 0;
                    }
                }
            }
        } catch (Throwable erro) {
            return "censo=erro " + erro.getClass().getSimpleName() + ";" + resumo();
        }
        return "zumbis=" + zumbis + ";com_peca_faltando=" + comFalta + ";sem_cabelo_pronto=" + semCabelo + ";pecas_faltando=" + pecas
                + ";vestidos_na_vanilla=" + esperando + ";" + resumo();
    }

    private static void faltando(ModelInstance mi, int[] falta) {
        for (int k = 0; k < mi.sub.size(); k++) {
            ModelInstance s = mi.sub.get(k);
            if (s == null || s.model == null) {
                continue;
            }
            if (!s.model.isReady()) {
                falta[0]++;
                String nome = s.model.name;
                if (nome != null && nome.toLowerCase(Locale.ROOT).contains("hair/")) {
                    falta[1]++;
                }
            }
            faltando(s, falta);
        }
    }

    static synchronized void zerar() {
        PEDIDO.clear();
        FILA.clear();
        VOANDO.clear();
        ESPERANDO.clear();
        FALHARAM.clear();
        for (int i = 0; i < CONTAGEM.length(); i++) {
            CONTAGEM.set(i, 0L);
        }
        rodadaDesde = 0L;
        ultimaPronta = 0L;
        pedidosNaRodada = 0L;
        ligada = true;
        modelos = new DoJogo();
        refazer = PedFilaDeRefazer::pedir;
        relogio = System::nanoTime;
        montados = null;
    }
}
