package com.simbaproduz.ped.runtime;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLongArray;
import javax.imageio.ImageIO;
import zombie.ZomboidFileSystem;
import zombie.characters.IsoGameCharacter;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.population.ClothingItem;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.skinnedmodel.visual.ItemVisuals;
import zombie.core.textures.Texture;
import zombie.core.textures.TextureID;

public final class PedMaquiagem {
    static final int LARGURA = PedMaquiagemTabela.LARGURA;
    static final int ALTURA = PedMaquiagemTabela.ALTURA;
    static final int LADO_CORPO = 256;
    static final int ESCALA_UV = 65534;
    static final int OPACO = 128;
    static final double LINHA_ESCURA = 0.5;
    static final long RELER_MS = 500L;
    static final int PASSOS_DA_PALPEBRA = 16;
    static final int PULO_DA_LINHA = 2;
    static final String PASTA = "body/makeup/";
    static final int COMPOSTAS = 0;
    static final int LIDAS = 1;
    static final int FALHAS = 2;
    static final int TROCAS = 3;
    static final int USADAS = 4;
    static final int DESTRUIDAS = 5;
    static final int AVATAR_POSTAS = 6;
    static final int AVATAR_INTELIGENTE = 7;
    static final String PASTA_DA_BASE = "media/textures/" + PASTA;
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(8);
    private static final char[][] TABELAS = new char[2][];
    private static final Map<String, int[]> PIXELS = new ConcurrentHashMap<>();
    private static final ConcurrentLinkedQueue<Texture> LIXO = new ConcurrentLinkedQueue<>();
    private static final ThreadLocal<ItemVisuals> VISUAIS = ThreadLocal.withInitial(ItemVisuals::new);
    private static final Estado VAZIO = new Estado("", Collections.emptyList());
    private static final List<Avatar> AVATARES = new CopyOnWriteArrayList<>();
    private static volatile boolean ligada = true;
    private static volatile Fonte fonte = new DoJogo();

    interface Fonte {
        int[] pixels(String caminho);

        Texture textura(int[] argb, int largura, int altura, String nome);
    }

    static final class Estado {
        final String assinatura;
        final List<String> caminhos;
        final Map<Integer, Texture> compostas = new ConcurrentHashMap<>();
        final Set<Integer> falhas = ConcurrentHashMap.newKeySet();

        Estado(String assinatura, List<String> caminhos) {
            this.assinatura = assinatura;
            this.caminhos = caminhos;
        }

        boolean vazio() {
            return caminhos.isEmpty();
        }
    }

    static final class Avatar {
        final WeakReference<Object> modelo;
        volatile Estado maquiagem = VAZIO;
        volatile ModelInstance peca;

        Avatar(Object modelo) {
            this.modelo = new WeakReference<>(modelo);
        }
    }

    private PedMaquiagem() {
    }

    public static void ligar(boolean valor) {
        ligada = valor;
    }

    public static boolean ligada() {
        return ligada;
    }

    static void fonte(Fonte outra) {
        fonte = outra == null ? new DoJogo() : outra;
    }

    static char[] tabela(int corpo) {
        int c = corpo == PedRosto.KATE ? 1 : 0;
        char[] t = TABELAS[c];
        if (t == null) {
            t = PedMaquiagemTabela.tabela(corpo);
            TABELAS[c] = t;
        }
        return t;
    }

    static int chave(int corpo, int tom, int k) {
        return (corpo * 8 + tom) * 128 + k;
    }

    static int luminancia(int c) {
        return (299 * (c >>> 16 & 0xFF) + 587 * (c >>> 8 & 0xFF) + 114 * (c & 0xFF)) / 1000;
    }

    static boolean opaco(int[] img, int x, int y) {
        return x >= 0 && y >= 0 && x < LARGURA && y < ALTURA && (img[y * LARGURA + x] >>> 24) >= OPACO;
    }

    static boolean buraco(int[] img, int x, int y) {
        return img != null && x >= 0 && y >= 0 && x < LARGURA && y < ALTURA && (img[y * LARGURA + x] >>> 24) < OPACO;
    }

    static int medianaDaPele(int[] exp) {
        int[] h = new int[256];
        int n = 0;
        for (int c : exp) {
            if ((c >>> 24) >= OPACO) {
                h[luminancia(c)]++;
                n++;
            }
        }
        int meio = n / 2;
        int soma = 0;
        for (int i = 0; i < 256; i++) {
            soma += h[i];
            if (soma > meio) {
                return i;
            }
        }
        return 255;
    }

    static boolean pertoDoOlho(int[] exp, int[] neutro, int x, int y) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (buraco(neutro, x + dx, y + dy) && opaco(neutro, x, y - 2 * dy) || buraco(exp, x + dx, y + dy)
                        && opaco(exp, x, y - 2 * dy)) {
                    return true;
                }
            }
        }
        return buraco(neutro, x, y);
    }

    static int linhaNoCorpo(char[] tabela, int x, int y) {
        int v = tabela[2 * (y * LARGURA + x) + 1];
        return v == PedMaquiagemTabela.SEM_MAPA ? -1 : v * LADO_CORPO / (ESCALA_UV + 1);
    }

    static int fonteDaPalpebra(int[] neutro, char[] tabela, int x, int y) {
        if (!buraco(neutro, x, y)) {
            return y * LARGURA + x;
        }
        int cima = y;
        while (buraco(neutro, x, cima - 1)) {
            cima--;
        }
        int baixo = y;
        while (buraco(neutro, x, baixo + 1)) {
            baixo++;
        }
        int passo = y - cima <= baixo - y ? -1 : 1;
        int linha = passo < 0 ? cima - 1 : baixo + 1;
        if (linha < 0 || linha >= ALTURA) {
            passo = -passo;
            linha = passo < 0 ? cima - 1 : baixo + 1;
        }
        if (linha < 0 || linha >= ALTURA || linhaNoCorpo(tabela, x, linha) < 0) {
            return y * LARGURA + x;
        }
        int borda = linhaNoCorpo(tabela, x, linha);
        int escolhida = linha;
        for (int n = 0; n < PASSOS_DA_PALPEBRA; n++) {
            int proxima = escolhida + passo;
            if (proxima < 0 || proxima >= ALTURA || buraco(neutro, x, proxima) || linhaNoCorpo(tabela, x, proxima) < 0) {
                break;
            }
            escolhida = proxima;
            if (Math.abs(linhaNoCorpo(tabela, x, escolhida) - borda) >= PULO_DA_LINHA) {
                break;
            }
        }
        return escolhida * LARGURA + x;
    }

    static int[] compor(int[] exp, int[] neutro, char[] tabela, List<int[]> camadas) {
        int[] saida = exp.clone();
        if (camadas.isEmpty()) {
            return saida;
        }
        int limite = (int) Math.round(medianaDaPele(exp) * LINHA_ESCURA);
        for (int y = 0; y < ALTURA; y++) {
            for (int x = 0; x < LARGURA; x++) {
                int i = y * LARGURA + x;
                int c = exp[i];
                if ((c >>> 24) < OPACO) {
                    continue;
                }
                if (luminancia(c) < limite && pertoDoOlho(exp, neutro, x, y)) {
                    continue;
                }
                int f = fonteDaPalpebra(neutro, tabela, x, y);
                int u = tabela[2 * f];
                int v = tabela[2 * f + 1];
                if (u == PedMaquiagemTabela.SEM_MAPA || v == PedMaquiagemTabela.SEM_MAPA) {
                    continue;
                }
                int tx = Math.min(LADO_CORPO - 1, u * LADO_CORPO / (ESCALA_UV + 1));
                int ty = Math.min(LADO_CORPO - 1, v * LADO_CORPO / (ESCALA_UV + 1));
                int r = c >>> 16 & 0xFF;
                int g = c >>> 8 & 0xFF;
                int b = c & 0xFF;
                for (int[] camada : camadas) {
                    int m = camada[ty * LADO_CORPO + tx];
                    int a = m >>> 24;
                    if (a == 0) {
                        continue;
                    }
                    r = ((m >>> 16 & 0xFF) * a + r * (255 - a) + 127) / 255;
                    g = ((m >>> 8 & 0xFF) * a + g * (255 - a) + 127) / 255;
                    b = ((m & 0xFF) * a + b * (255 - a) + 127) / 255;
                }
                saida[i] = c & 0xFF000000 | r << 16 | g << 8 | b;
            }
        }
        return saida;
    }

    static String caminhoDaMaquiagem(String base) {
        if (base == null) {
            return null;
        }
        String normal = base.replace('\\', '/').toLowerCase(Locale.ROOT);
        return normal.startsWith(PASTA) ? "media/textures/" + normal + ".png" : null;
    }

    static String caminhoDaBase(String base) {
        if (base == null) {
            return null;
        }
        String normal = base.replace('\\', '/').toLowerCase(Locale.ROOT);
        return normal.startsWith(PASTA_DA_BASE) && normal.endsWith(".png") ? normal : null;
    }

    static Avatar achar(Object modelo) {
        for (Avatar a : AVATARES) {
            if (a.modelo.get() == modelo) {
                return a;
            }
        }
        return null;
    }

    static Avatar avatar(Object modelo, List<String> caminhos) {
        Avatar a = achar(modelo);
        if (a == null) {
            a = new Avatar(modelo);
            AVATARES.add(a);
        }
        List<String> lista = ligada ? caminhos : Collections.<String>emptyList();
        Estado atual = a.maquiagem;
        if (!atual.assinatura.equals(String.join("|", lista))) {
            for (String c : lista) {
                pixels(c);
            }
            a.maquiagem = estadoDe(lista);
            CONTAGEM.incrementAndGet(TROCAS);
            if (atual != VAZIO) {
                LIXO.addAll(atual.compostas.values());
            }
        }
        return a;
    }

    static void semPeca(Object modelo) {
        Avatar a = achar(modelo);
        if (a != null) {
            a.peca = null;
        }
    }

    static void contarAvatar(int i) {
        CONTAGEM.incrementAndGet(i);
    }

    static List<String> caminhos(IsoGameCharacter personagem) {
        ItemVisuals visuais = VISUAIS.get();
        visuais.clear();
        personagem.getItemVisuals(visuais);
        boolean mulher = personagem.isFemale();
        List<String> saida = new ArrayList<>(4);
        for (int i = 0; i < visuais.size(); i++) {
            ItemVisual visual = visuais.get(i);
            ClothingItem roupa = visual == null ? null : visual.getClothingItem();
            if (roupa == null) {
                continue;
            }
            String malha = roupa.getModel(mulher);
            if (malha != null && !malha.isBlank()) {
                continue;
            }
            String caminho = caminhoDaMaquiagem(visual.getBaseTexture(roupa));
            if (caminho != null) {
                saida.add(caminho);
            }
        }
        visuais.clear();
        return saida;
    }

    static void atualizar(Object dono, PedRosto.Rosto r, long agora) {
        if (!(dono instanceof IsoGameCharacter personagem)) {
            return;
        }
        if (agora - r.maquiagemMs < RELER_MS && r.maquiagem != null) {
            return;
        }
        r.maquiagemMs = agora;
        List<String> lista = ligada ? caminhos(personagem) : Collections.emptyList();
        String assinatura = String.join("|", lista);
        Estado atual = r.maquiagem;
        if (atual != null && atual.assinatura.equals(assinatura)) {
            return;
        }
        for (String c : lista) {
            pixels(c);
        }
        r.maquiagem = estadoDe(lista);
        CONTAGEM.incrementAndGet(TROCAS);
        if (atual != null && atual != VAZIO) {
            LIXO.addAll(atual.compostas.values());
        }
    }

    static Estado estadoDe(List<String> caminhos) {
        return caminhos.isEmpty() ? VAZIO : new Estado(String.join("|", caminhos), List.copyOf(caminhos));
    }

    static int[] argbDe(Estado e, int corpo, int tom, int k) {
        int[] exp = pixels(PedRostoTextura.caminho(corpo, tom, k));
        int[] neutro = pixels(PedRostoTextura.caminho(corpo, tom, 0));
        List<int[]> camadas = new ArrayList<>(e.caminhos.size());
        for (String c : e.caminhos) {
            int[] p = pixels(c);
            if (p != null && p.length == LADO_CORPO * LADO_CORPO) {
                camadas.add(p);
            }
        }
        if (exp == null || exp.length != LARGURA * ALTURA || camadas.isEmpty()) {
            return null;
        }
        return compor(exp, neutro != null && neutro.length == exp.length ? neutro : null, tabela(corpo), camadas);
    }

    static int[] pixels(String caminho) {
        int[] p = PIXELS.get(caminho);
        if (p == null) {
            p = fonte.pixels(caminho);
            if (p == null) {
                CONTAGEM.incrementAndGet(FALHAS);
                p = new int[0];
            } else {
                CONTAGEM.incrementAndGet(LIDAS);
            }
            PIXELS.put(caminho, p);
        }
        return p.length == 0 ? null : p;
    }

    static boolean jaPosta(PedRosto.Rosto r, Texture agora, Texture base, int corpo, int tom, int k) {
        Estado e = r.maquiagem;
        if (e == null || e.vazio()) {
            return agora == base;
        }
        int ch = chave(corpo, tom, k);
        if (e.falhas.contains(ch)) {
            return agora == base;
        }
        Texture composta = e.compostas.get(ch);
        return composta != null && agora == composta;
    }

    static Texture naPeca(PedRosto.Rosto r, int corpo, int tom, int k, Texture base, boolean podeCriar) {
        return naPeca(r.maquiagem, corpo, tom, k, base, podeCriar);
    }

    static Texture naPeca(Estado e, int corpo, int tom, int k, Texture base, boolean podeCriar) {
        if (podeCriar) {
            limpar();
        }
        if (e == null || e.vazio() || base == null) {
            return base;
        }
        int ch = chave(corpo, tom, k);
        Texture pronta = e.compostas.get(ch);
        if (pronta != null) {
            CONTAGEM.incrementAndGet(USADAS);
            return pronta;
        }
        if (!podeCriar || e.falhas.contains(ch)) {
            return base;
        }
        try {
            int[] argb = argbDe(e, corpo, tom, k);
            if (argb == null) {
                e.falhas.add(ch);
                return base;
            }
            Texture t = fonte.textura(argb, LARGURA, ALTURA, "smbped_maquiagem_" + Integer.toHexString(ch) + "_"
                    + Integer.toHexString(e.assinatura.hashCode()));
            if (t == null) {
                CONTAGEM.incrementAndGet(FALHAS);
                e.falhas.add(ch);
                return base;
            }
            e.compostas.put(ch, t);
            CONTAGEM.incrementAndGet(COMPOSTAS);
            return t;
        } catch (RuntimeException erro) {
            CONTAGEM.incrementAndGet(FALHAS);
            e.falhas.add(ch);
            return base;
        }
    }

    static void descartar(PedRosto.Rosto r) {
        Estado e = r.maquiagem;
        r.maquiagem = null;
        if (e != null && e != VAZIO) {
            LIXO.addAll(e.compostas.values());
            e.compostas.clear();
        }
    }

    static boolean emUso(Texture velha) {
        for (PedRosto.Rosto r : PedRosto.todos()) {
            if (r.pecaAplicada instanceof ModelInstance peca && peca.tex == velha) {
                return true;
            }
        }
        for (Avatar a : AVATARES) {
            ModelInstance peca = a.peca;
            if (peca != null && peca.tex == velha) {
                return true;
            }
        }
        return false;
    }

    static void soltarAvatares() {
        for (Avatar a : AVATARES) {
            if (a.modelo.get() != null) {
                continue;
            }
            AVATARES.remove(a);
            Estado e = a.maquiagem;
            a.maquiagem = VAZIO;
            a.peca = null;
            if (e != VAZIO) {
                LIXO.addAll(e.compostas.values());
                e.compostas.clear();
            }
        }
    }

    static void limpar() {
        soltarAvatares();
        Iterator<Texture> it = LIXO.iterator();
        while (it.hasNext()) {
            Texture velha = it.next();
            if (emUso(velha)) {
                continue;
            }
            it.remove();
            if (!velha.isDestroyed()) {
                velha.destroy();
                CONTAGEM.incrementAndGet(DESTRUIDAS);
            }
        }
    }

    static String estado() {
        return String.format(Locale.ROOT, "maquiagem=%s;compostas=%d;usadas=%d;lidas=%d;falhas=%d;trocas=%d;destruidas=%d;"
                        + "avatar_postas=%d;avatar_inteligente=%d;avatares=%d", ligada,
                CONTAGEM.get(COMPOSTAS), CONTAGEM.get(USADAS), CONTAGEM.get(LIDAS), CONTAGEM.get(FALHAS), CONTAGEM.get(TROCAS),
                CONTAGEM.get(DESTRUIDAS), CONTAGEM.get(AVATAR_POSTAS), CONTAGEM.get(AVATAR_INTELIGENTE), AVATARES.size());
    }

    static final class DoJogo implements Fonte {
        @Override
        public int[] pixels(String caminho) {
            String absoluto = ZomboidFileSystem.instance.getAbsolutePath(caminho);
            if (absoluto == null && caminho.endsWith(".png")) {
                absoluto = ZomboidFileSystem.instance.getAbsolutePath(caminho.substring(0, caminho.length() - 4) + " .png");
            }
            if (absoluto == null) {
                return null;
            }
            try {
                BufferedImage img = ImageIO.read(new File(absoluto));
                if (img == null) {
                    return null;
                }
                return img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth());
            } catch (IOException erro) {
                return null;
            }
        }

        @Override
        public Texture textura(int[] argb, int largura, int altura, String nome) {
            ByteBuffer bytes = ByteBuffer.allocate(largura * altura * 4);
            for (int c : argb) {
                bytes.put((byte) (c >>> 16)).put((byte) (c >>> 8)).put((byte) c).put((byte) (c >>> 24));
            }
            bytes.flip();
            return new Texture(new TextureID(largura, altura, bytes), nome);
        }
    }
}
