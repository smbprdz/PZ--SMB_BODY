package com.simbaproduz.ped.runtime;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLongArray;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.core.opengl.RenderContextQueueItem;
import zombie.core.opengl.RenderThread;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.textures.SmartTexture;
import zombie.core.textures.Texture;
import zombie.iso.sprite.IsoSprite;

public final class PedRostoTextura {
    static final String[] ITENS = {"Base.SMB_PED_Expressao", "Base.SMB_PED_KateExpressao"};
    static final String[] CAMINHOS = {"media/textures/smb_ped/rosto/exp_t%d_%02d.png", "media/textures/smb_ped/rosto_kate/exp_t%d_%02d.png"};
    static final String ITEM_DA_MONTAGEM = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator$ItemData";
    static final int TONS = 5;
    static final int TEXTURAS = 61;
    static final int POSTAS = 0;
    static final int SEM_PECA = 1;
    static final int NAO_PRONTAS = 2;
    static final int DO_JOGO = 3;
    static final int DEVOLVIDAS = 4;
    static final int PEDIDAS = 5;
    static final int FILAS = 6;
    static final int RECUSADAS = 7;
    static final int FORA_DA_THREAD = 8;
    static final int COMPOSTA_INTELIGENTE = 9;
    static final int FALHAS_NO_DESENHO = 10;
    private static final Texture[][][] CARREGADAS = new Texture[2][TONS][TEXTURAS];
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(11);
    private static final AtomicBoolean NA_FILA = new AtomicBoolean();
    private static volatile boolean preparado;
    private static volatile int prontas;
    private static volatile Desenho desenho = new DoJogo();
    private static volatile Field campoDoItem;
    private static volatile boolean campoProcurado;
    private static volatile Field campoDaBase;
    private static volatile boolean baseProcurada;

    interface Desenho {
        void pedir();

        boolean nestaThread();
    }

    static final class DoJogo implements Desenho {
        private RenderContextQueueItem item;

        @Override
        public void pedir() {
            RenderContextQueueItem pedido = item;
            if (pedido == null) {
                pedido = RenderContextQueueItem.alloc(PedRostoTextura::naThreadDeDesenho);
                item = pedido;
            }
            RenderThread.queueInvokeOnRenderContext(pedido);
        }

        @Override
        public boolean nestaThread() {
            return Thread.currentThread() == RenderThread.renderThread;
        }
    }

    private PedRostoTextura() {
    }

    static void desenho(Desenho outro) {
        desenho = outro;
    }

    static void zerar() {
        for (int i = 0; i < CONTAGEM.length(); i++) {
            CONTAGEM.set(i, 0);
        }
        NA_FILA.set(false);
    }

    static long contagem(int i) {
        return CONTAGEM.get(i);
    }

    static void contar(int i) {
        CONTAGEM.incrementAndGet(i);
    }

    static String caminho(int corpo, int tom, int k) {
        return String.format(Locale.ROOT, CAMINHOS[corpo], tom, k);
    }

    public static synchronized Object preparar() {
        if (!preparado) {
            try {
                for (int c = 0; c < CAMINHOS.length; c++) {
                    for (int t = 0; t < TONS; t++) {
                        for (int k = 0; k < TEXTURAS; k++) {
                            if (k >= 21 || PedRostoTextura.usada(k)) {
                                CARREGADAS[c][t][k] = Texture.getSharedTexture(caminho(c, t, k));
                            }
                        }
                    }
                }
                preparado = true;
            } catch (Throwable erro) {
                return estado() + ";erro=" + erro.getClass().getSimpleName();
            }
        }
        return estado();
    }

    static boolean usada(int k) {
        for (double[] p : PedRosto.PECAS) {
            if ((int) p[0] == k || (int) p[1] == k || (int) p[2] == k) {
                return true;
            }
        }
        return false;
    }

    static int tomDoItem(String tipo, int corpo) {
        String item = ITENS[corpo];
        int n = tipo.length();
        if (n != item.length() + 1 || !tipo.startsWith(item)) {
            return -1;
        }
        int tom = tipo.charAt(n - 1) - '0';
        return tom >= 0 && tom < TONS ? tom : -1;
    }

    static int tomDa(Object objeto, int corpo) {
        if (!(objeto instanceof ModelInstance peca)) {
            return -1;
        }
        ItemVisual visual = peca.getItemVisual();
        String tipo = visual == null ? null : visual.getItemType();
        return tipo == null ? -1 : tomDoItem(tipo, corpo);
    }

    static ModelInstance achar(List<ModelInstance> sub, PedRosto.Rosto r) {
        Object guardada = r.instancia;
        int n = sub.size();
        for (int i = 0; i < n; i++) {
            if (sub.get(i) == guardada && guardada != null) {
                ModelInstance peca = (ModelInstance) guardada;
                if (tomDa(peca, r.corpo) >= 0) {
                    return peca;
                }
            }
        }
        for (int i = 0; i < n; i++) {
            ModelInstance peca = sub.get(i);
            if (tomDa(peca, r.corpo) >= 0) {
                r.instancia = peca;
                return peca;
            }
        }
        r.instancia = null;
        return null;
    }

    static Object escolher(Object alvo, boolean alvoPronta, Object ultima, boolean ultimaPronta) {
        if (alvoPronta) {
            return alvo;
        }
        return ultimaPronta ? ultima : null;
    }

    static boolean doJogoNaPeca(Object peca, Object posta, Object agora, Object usar, Object instanciaPosta) {
        return peca == instanciaPosta && usar == posta && agora != usar;
    }

    static Texture carregada(int corpo, int tom, int k) {
        return k >= 0 && k < TEXTURAS && tom >= 0 && tom < TONS && corpo >= 0 && corpo < CAMINHOS.length ? CARREGADAS[corpo][tom][k] : null;
    }

    static Texture textura(PedRosto.Rosto r, int tom) {
        Texture alvo = carregada(r.corpo, tom, r.textura);
        Texture ultima = carregada(r.corpo, tom, r.texturaPostaIndice);
        return (Texture) escolher(alvo, alvo != null && alvo.isReady(), ultima, ultima != null && ultima.isReady());
    }

    static int indiceDe(PedRosto.Rosto r, int tom, Texture usar) {
        if (usar == carregada(r.corpo, tom, r.textura)) {
            return r.textura;
        }
        return usar == carregada(r.corpo, tom, r.texturaPostaIndice) ? r.texturaPostaIndice : -1;
    }

    static ModelInstance pecaDe(Object dono, PedRosto.Rosto r) {
        if (!(dono instanceof IsoGameCharacter personagem)) {
            return null;
        }
        IsoSprite sprite = personagem.legsSprite;
        ModelManager.ModelSlot slot = sprite == null ? null : sprite.modelSlot;
        return slot == null || slot.sub == null ? null : achar(slot.sub, r);
    }

    static void aplicar(Object dono, PedRosto.Rosto r) {
        if (!preparado || !(dono instanceof IsoGameCharacter personagem) || personagem.legsSprite == null || personagem.legsSprite.modelSlot == null) {
            return;
        }
        PedMaquiagem.atualizar(dono, r, System.currentTimeMillis());
        ModelInstance peca = pecaDe(dono, r);
        int tom = tomDa(peca, r.corpo);
        if (tom < 0 || r.textura < 0 || r.textura >= TEXTURAS) {
            contar(SEM_PECA);
            PedRosto.contar(3);
            return;
        }
        Texture alvo = CARREGADAS[r.corpo][tom][r.textura];
        Texture usar = textura(r, tom);
        if (usar != alvo) {
            contar(NAO_PRONTAS);
        }
        if (usar == null) {
            return;
        }
        pedir(r, peca, tom, indiceDe(r, tom, usar), usar);
        if (usar == alvo) {
            r.texturaPosta = alvo;
            r.texturaPostaIndice = r.textura;
            r.instanciaPosta = peca;
        }
    }

    static boolean pedir(PedRosto.Rosto r, ModelInstance peca, int tom, int indice, Texture usar) {
        if (indice < 0) {
            return false;
        }
        if (r.indicePedido != indice || r.pecaPedida != peca) {
            r.indicePedido = indice;
            r.pecaPedida = peca;
            contar(PEDIDAS);
        }
        Texture agora = peca.tex;
        if (PedMaquiagem.jaPosta(r, agora, usar, r.corpo, tom, indice) || !NA_FILA.compareAndSet(false, true)) {
            return false;
        }
        if (doJogoNaPeca(peca, carregada(r.corpo, tom, r.indiceAplicado), agora, usar, r.pecaAplicada)) {
            contar(DO_JOGO);
        }
        contar(FILAS);
        try {
            desenho.pedir();
        } catch (RuntimeException erro) {
            NA_FILA.set(false);
            contar(FALHAS_NO_DESENHO);
            return false;
        }
        return true;
    }

    static void naThreadDeDesenho() {
        NA_FILA.set(false);
        try {
            for (PedRosto.Rosto r : PedRosto.todos()) {
                escrever(r, r.pecaPedida, POSTAS);
            }
        } catch (Throwable erro) {
            contar(FALHAS_NO_DESENHO);
        }
    }

    static boolean escrever(PedRosto.Rosto r, Object alvo, int contador) {
        Object dono = r.dono.get();
        int k = r.indicePedido;
        if (!(alvo instanceof ModelInstance peca) || dono == null || k < 0) {
            return false;
        }
        int tom = tomDa(peca, r.corpo);
        Texture t = tom < 0 ? null : carregada(r.corpo, tom, k);
        if (peca.character != dono || t == null || !t.isReady()) {
            contar(RECUSADAS);
            return false;
        }
        boolean naThread = desenho.nestaThread();
        if (!naThread) {
            contar(FORA_DA_THREAD);
        }
        t = PedMaquiagem.naPeca(r, r.corpo, tom, k, t, naThread);
        if (peca.tex != t) {
            peca.tex = t;
            contar(contador);
            PedRosto.contar(2);
        }
        r.pecaAplicada = peca;
        r.indiceAplicado = k;
        return true;
    }

    static Field campoDoItem() {
        if (!campoProcurado) {
            try {
                Field f = Class.forName(ITEM_DA_MONTAGEM, false, ModelInstance.class.getClassLoader()).getDeclaredField("modelInstance");
                f.setAccessible(true);
                campoDoItem = f;
            } catch (ReflectiveOperationException | RuntimeException erro) {
                campoDoItem = null;
            }
            campoProcurado = true;
        }
        return campoDoItem;
    }

    static Object pecaDoItem(Object item) {
        Field f = campoDoItem();
        if (f == null || item == null) {
            return null;
        }
        try {
            return f.get(item);
        } catch (IllegalAccessException | IllegalArgumentException erro) {
            return null;
        }
    }

    static Field campoDaBase() {
        if (!baseProcurada) {
            try {
                Field f = Class.forName(ITEM_DA_MONTAGEM, false, ModelInstance.class.getClassLoader()).getDeclaredField("baseTexture");
                f.setAccessible(true);
                campoDaBase = f;
            } catch (ReflectiveOperationException | RuntimeException erro) {
                campoDaBase = null;
            }
            baseProcurada = true;
        }
        return campoDaBase;
    }

    static String baseDoItem(Object item) {
        Field f = campoDaBase();
        if (f == null || item == null) {
            return null;
        }
        try {
            return f.get(item) instanceof String base ? base : null;
        } catch (IllegalAccessException | IllegalArgumentException erro) {
            return null;
        }
    }

    static int indiceDaBase(String base, int tom) {
        if (base == null) {
            return -1;
        }
        String normal = base.replace('\\', '/').toLowerCase(Locale.ROOT);
        int i = normal.lastIndexOf("/exp_t");
        if (i < 0 || normal.length() < i + 10 || normal.charAt(i + 6) - '0' != tom || normal.charAt(i + 7) != '_') {
            return -1;
        }
        int a = normal.charAt(i + 8) - '0';
        int b = normal.charAt(i + 9) - '0';
        if (a < 0 || a > 9 || b < 0 || b > 9) {
            return -1;
        }
        int k = a * 10 + b;
        return k < TEXTURAS ? k : -1;
    }

    static void noAvatar(ModelInstance instancia, Object itens) {
        Object modelo = instancia.getOwner();
        if (!(modelo instanceof AnimatedModel) || !(itens instanceof List<?> lista) || campoDoItem() == null || campoDaBase() == null) {
            return;
        }
        ModelInstance peca = null;
        int corpo = -1;
        int tom = -1;
        int k = -1;
        List<String> caminhos = new ArrayList<>(4);
        for (int i = lista.size() - 1; i >= 0; i--) {
            Object item = lista.get(i);
            Object doItem = pecaDoItem(item);
            String base = baseDoItem(item);
            if (doItem == null) {
                String c = PedMaquiagem.caminhoDaBase(base);
                if (c != null) {
                    caminhos.add(c);
                }
                continue;
            }
            for (int c = 0; c < ITENS.length && peca == null; c++) {
                int t = tomDa(doItem, c);
                int kk = t < 0 ? -1 : indiceDaBase(base, t);
                if (kk >= 0) {
                    peca = (ModelInstance) doItem;
                    corpo = c;
                    tom = t;
                    k = kk;
                }
            }
        }
        if (peca == null) {
            PedMaquiagem.semPeca(modelo);
            return;
        }
        PedMaquiagem.Avatar a = PedMaquiagem.avatar(modelo, caminhos);
        Texture base = peca.tex;
        if (base instanceof SmartTexture) {
            PedMaquiagem.contarAvatar(PedMaquiagem.AVATAR_INTELIGENTE);
            a.peca = null;
            return;
        }
        Texture t = PedMaquiagem.naPeca(a.maquiagem, corpo, tom, k, base, desenho.nestaThread());
        if (t != null && t != base) {
            peca.tex = t;
            PedMaquiagem.contarAvatar(PedMaquiagem.AVATAR_POSTAS);
        }
        a.peca = peca;
    }

    public static void depoisDaComposicao(Object corpo, Object itens) {
        try {
            if (!preparado || !(corpo instanceof ModelInstance instancia)) {
                return;
            }
            if (!(instancia.character instanceof IsoPlayer dono)) {
                if (instancia.character == null) {
                    noAvatar(instancia, itens);
                }
                return;
            }
            PedRosto.Rosto r = PedRosto.achar(dono);
            if (r == null) {
                return;
            }
            boolean achou = false;
            if (itens instanceof List<?> lista && campoDoItem() != null) {
                for (int i = 0; i < lista.size(); i++) {
                    Object peca = pecaDoItem(lista.get(i));
                    if (tomDa(peca, r.corpo) >= 0) {
                        achou = true;
                        if (((ModelInstance) peca).tex instanceof SmartTexture) {
                            contar(COMPOSTA_INTELIGENTE);
                        }
                        escrever(r, peca, DEVOLVIDAS);
                    }
                }
            }
            if (!achou) {
                escrever(r, r.pecaPedida, DEVOLVIDAS);
            }
        } catch (RuntimeException erro) {
            PedRosto.contar(4);
        }
    }

    static String descrever(PedRosto.Rosto r) {
        Object peca = r.instancia;
        String agora = "?";
        if (peca instanceof ModelInstance instancia) {
            agora = instancia.tex == r.texturaPosta ? "igual" : "outra";
        }
        return String.format(Locale.ROOT, "posta=%d,peca=%s,tex_agora=%s,pedida=%d,aplicada=%d", r.texturaPosta == null ? -1 : r.texturaPostaIndice,
                peca == null ? "nao" : "sim", agora, r.indicePedido, r.indiceAplicado);
    }

    public static String estado() {
        int n = 0;
        try {
            if (preparado) {
                for (Texture[][] corpo : CARREGADAS) {
                    for (Texture[] linha : corpo) {
                        for (Texture t : linha) {
                            n += t != null && t.isReady() ? 1 : 0;
                        }
                    }
                }
            }
        } catch (RuntimeException erro) {
            n = -1;
        }
        prontas = n;
        return String.format(Locale.ROOT, "texturas_preparadas=%s;texturas_prontas=%d;trocas_de_tex=%d;sem_peca=%d;nao_prontas=%d;do_jogo=%d;devolvidas=%d;"
                        + "pedidas=%d;filas=%d;na_fila=%s;recusadas=%d;fora_da_thread_de_desenho=%d;composta_inteligente=%d;falhas_no_desenho=%d",
                preparado, prontas, CONTAGEM.get(POSTAS), CONTAGEM.get(SEM_PECA), CONTAGEM.get(NAO_PRONTAS), CONTAGEM.get(DO_JOGO),
                CONTAGEM.get(DEVOLVIDAS), CONTAGEM.get(PEDIDAS), CONTAGEM.get(FILAS), NA_FILA.get(), CONTAGEM.get(RECUSADAS),
                CONTAGEM.get(FORA_DA_THREAD), CONTAGEM.get(COMPOSTA_INTELIGENTE), CONTAGEM.get(FALHAS_NO_DESENHO)) + ";" + PedMaquiagem.estado();
    }
}
