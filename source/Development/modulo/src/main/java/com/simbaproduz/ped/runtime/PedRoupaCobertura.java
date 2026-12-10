package com.simbaproduz.ped.runtime;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLongArray;
import zombie.characterTextures.CharacterSmartTexture;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.visual.ItemVisual;
import zombie.core.textures.Texture;
import zombie.core.textures.TextureCombinerCommand;
import zombie.core.textures.TextureID;
import zombie.network.GameServer;

public final class PedRoupaCobertura {
    static final int LADO = 256;
    static final double DENTRO = 2.5;
    static final double FORA = 3.0;
    static final double LONGE_DENTRO = 60.0;
    static final int VOLUME = 2;
    static final int MAX_TEXTURAS = 64;
    static final int GL_ZERO = 0;
    static final int GL_ONE = 1;
    static final int GL_UM_MENOS_ALFA = 771;
    static final int GL_NEAREST = 9728;
    static final String DA_MULHER = "#F";
    static final String DO_HOMEM = "#M";
    private static final int CALCULADAS = 0;
    private static final int VAZIAS = 1;
    private static final int LONGE = 2;
    private static final int SEM_REGUA = 3;
    private static final int ERROS = 4;
    private static final int APAGADAS = 5;
    private static final int COM_BURACO = 6;
    private static final int SEM_COBERTURA = 7;
    private static final int TEXTURAS_FEITAS = 8;
    private static final int MICROS = 9;
    private static final int COPIAS = 10;
    private static final int CORPO_DO_JOGO = 11;
    private static final int COPIA_FURADA = 12;
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(13);
    private static final Map<String, Cobertura> MAPA = new ConcurrentHashMap<>();
    private static final LinkedHashMap<String, Texture> TEXTURAS = new LinkedHashMap<>(16, 0.75f, true);
    private static volatile boolean ligada = true;

    static final class Cobertura {
        final boolean mulher;
        final int g;
        final int m;
        final BitSet bits;
        final int texels;
        final int pontos;

        Cobertura(boolean mulher, int g, int m, BitSet bits, int pontos) {
            this.mulher = mulher;
            this.g = g;
            this.m = m;
            this.bits = bits;
            this.texels = bits.cardinality();
            this.pontos = pontos;
        }
    }

    private PedRoupaCobertura() {
    }

    public static void ligar(boolean valor) {
        ligada = valor;
    }

    public static boolean ligada() {
        return ligada;
    }

    static String resumo() {
        return "cobertura:" + CONTAGEM.get(CALCULADAS) + "/" + CONTAGEM.get(VAZIAS) + "/" + CONTAGEM.get(LONGE) + "/" + CONTAGEM.get(SEM_REGUA) + "/"
                + CONTAGEM.get(ERROS) + ",cobertura_apagadas:" + CONTAGEM.get(APAGADAS) + ",cobertura_com_buraco:" + CONTAGEM.get(COM_BURACO)
                + ",cobertura_sem:" + CONTAGEM.get(SEM_COBERTURA) + ",cobertura_ms:" + CONTAGEM.get(MICROS) / 1000L
                + ",cobertura_copias:" + CONTAGEM.get(COPIAS) + ",cobertura_copia_furada:" + CONTAGEM.get(COPIA_FURADA)
                + ",cobertura_corpo_do_jogo:" + CONTAGEM.get(CORPO_DO_JOGO);
    }

    static void zerar() {
        MAPA.clear();
        for (int i = 0; i < CONTAGEM.length(); i++) {
            CONTAGEM.set(i, 0L);
        }
    }

    static Cobertura cobertura(String chave) {
        return MAPA.get(chave);
    }

    static boolean doCorpo(String caminho) {
        String c = caminho.replace('\\', '/').toLowerCase(Locale.ROOT);
        String nome = c.substring(c.lastIndexOf('/') + 1);
        if (nome.endsWith(".x")) {
            nome = nome.substring(0, nome.length() - 2);
        }
        return nome.equals("malebody") || nome.equals("femalebody") || c.contains("/smb_ped/") || c.startsWith("smb_ped/")
                || PedRoupaGancho.excluida(caminho);
    }

    static boolean corpoDoJogo(String caminho) {
        if (caminho == null) {
            return false;
        }
        String c = PedRoupaGancho.semMarca(caminho).replace('\\', '/').toLowerCase(Locale.ROOT);
        String nome = c.substring(c.lastIndexOf('/') + 1);
        int ponto = nome.lastIndexOf('.');
        if (ponto > 0) {
            nome = nome.substring(0, ponto);
        }
        return nome.equals("malebody") || nome.equals("femalebody");
    }

    static void naCargaMarcada(Object cena, String caminho, boolean mulher, int g, int m) {
        if (corpoDoJogo(caminho)) {
            CONTAGEM.incrementAndGet(CORPO_DO_JOGO);
            return;
        }
        naCarga(cena, caminho, mulher, g, m);
    }

    static void naCargaDoNormal(Object cena, String caminho) {
        if (!ligada || GameServer.server || caminho == null || caminho.indexOf('|') >= 0 || doCorpo(caminho)) {
            return;
        }
        naCarga(cena, caminho + DA_MULHER, true, PedRoupa.NORMAL, PedRoupa.NORMAL);
        naCarga(cena, caminho + DO_HOMEM, false, PedRoupa.NORMAL, PedRoupa.NORMAL);
    }

    static void naCarga(Object cena, String chave, boolean mulher, int g, int m) {
        if (!ligada || GameServer.server || chave == null) {
            return;
        }
        long t0 = System.nanoTime();
        try {
            PedRoupa.Nivel nv = PedRoupaGancho.nivel(mulher, g, m);
            if (nv == null || nv.regua == null) {
                CONTAGEM.incrementAndGet(SEM_REGUA);
                return;
            }
            PedRoupaGancho.Lida l = PedRoupaGancho.ler(cena);
            if (l == null) {
                return;
            }
            Cobertura c = calcular(l, nv, mulher, g, m);
            if (c != null) {
                MAPA.put(chave, c);
            }
        } catch (Throwable erro) {
            CONTAGEM.incrementAndGet(ERROS);
            PedRoupaGancho.avisar(erro);
        } finally {
            CONTAGEM.addAndGet(MICROS, (System.nanoTime() - t0) / 1000L);
        }
    }

    static Cobertura calcular(PedRoupaGancho.Lida l, PedRoupa.Nivel nv, boolean mulher, int g, int m) {
        PedRoupa.Esqueleto esq = nv.corpo.esq;
        int n = l.p.length / 3;
        double[] noCorpo = new double[3 * n];
        double[][] enc = new double[l.ossos.length][];
        for (int b = 0; b < l.ossos.length; b++) {
            enc[b] = PedRoupaGancho.encaixe(l.encaixe[b]);
        }
        PedRoupaGancho.aoRepouso(esq, l.p, l.ossos, l.osso, l.peso, enc, noCorpo);
        if (PedRoupaGancho.longe(nv.corpo, noCorpo)) {
            CONTAGEM.incrementAndGet(LONGE);
            return null;
        }
        boolean[] sem = new boolean[n];
        for (int v = 0; v < n; v++) {
            double s = 0.0;
            for (double w : l.peso[v]) {
                s += w;
            }
            sem[v] = s <= 1e-9;
        }
        PedRoupaRegua.Corpo c = nv.regua;
        boolean[] coberto = cobertos(c, nv.reguaPoses(), nv.reguaS, noCorpo, l.f, l.ossos, l.osso, l.peso, sem);
        boolean[] firme = coberto;
        BitSet bits = rasterizar(c, firme);
        int pontos = 0;
        for (boolean b : firme) {
            pontos += b ? 1 : 0;
        }
        CONTAGEM.incrementAndGet(bits.isEmpty() ? VAZIAS : CALCULADAS);
        return new Cobertura(mulher, g, m, bits, pontos);
    }

    static boolean[] cobertos(PedRoupaRegua.Corpo c, PedRoupaRegua.Posado[] poses, List<Map<String, double[]>> s, double[] vCm, int[] f, String[] ossos,
                              int[][] osso, double[][] peso, boolean[] sem) {
        PedRoupaRegua.Rascunho r = PedRoupaRegua.RASCUNHO.get();
        int n = vCm.length / 3;
        if (r.vu.length != vCm.length) {
            r.vu = new double[vCm.length];
            r.pr = new double[vCm.length];
        }
        double[] vu = r.vu;
        double[] pr = r.pr;
        for (int k = 0; k < vCm.length; k++) {
            vu[k] = vCm[k] / PedRoupaRegua.CM;
        }
        int nt = f.length / 3;
        if (r.marca.length < nt) {
            r.marca = new int[Math.max(nt, 2 * r.marca.length)];
            r.selo = 0;
        }
        if (r.pilha.length < ossos.length) {
            r.pilha = new double[ossos.length][];
        }
        int[] marca = r.marca;
        boolean[] out = new boolean[c.ns];
        boolean[] vivo = new boolean[c.idx.length];
        Arrays.fill(vivo, true);
        double comp = DENTRO + FORA;
        for (int q = 0; q < poses.length; q++) {
            PedRoupaRegua.posarEm(c.esq, s.get(q), vu, ossos, osso, peso, sem, r.pilha, r.M, pr, n);
            PedRoupa.Grade gr = r.grade.montar(pr, f, 4.0);
            PedRoupaRegua.Posado ps = poses[q];
            for (int j = 0; j < c.idx.length; j++) {
                if (!vivo[j]) {
                    continue;
                }
                int w = c.idx[j];
                double dx = ps.nrm[3 * w];
                double dy = ps.nrm[3 * w + 1];
                double dz = ps.nrm[3 * w + 2];
                double ox = ps.p[3 * w] - DENTRO * dx;
                double oy = ps.p[3 * w + 1] - DENTRO * dy;
                double oz = ps.p[3 * w + 2] - DENTRO * dz;
                double ex = ox + comp * dx;
                double ey = oy + comp * dy;
                double ez = oz + comp * dz;
                if (gr.fora(ox, oy, oz, ex, ey, ez)) {
                    vivo[j] = false;
                    continue;
                }
                double e6 = 1e-6;
                int x0 = gr.celula(Math.min(ox, ex) - e6, 0);
                int x1 = gr.celula(Math.max(ox, ex) + e6, 0);
                int y0 = gr.celula(Math.min(oy, ey) - e6, 1);
                int y1 = gr.celula(Math.max(oy, ey) + e6, 1);
                int z0 = gr.celula(Math.min(oz, ez) - e6, 2);
                int z1 = gr.celula(Math.max(oz, ez) + e6, 2);
                if (++r.selo == Integer.MAX_VALUE) {
                    Arrays.fill(marca, 0);
                    r.selo = 1;
                }
                int selo = r.selo;
                boolean achou = false;
                for (int x = x0; x <= x1 && !achou; x++) {
                    for (int y = y0; y <= y1 && !achou; y++) {
                        for (int z = z0; z <= z1 && !achou; z++) {
                            int cel = (x * gr.tam[1] + y) * gr.tam[2] + z;
                            for (int a = gr.inicio[cel]; a < gr.inicio[cel + 1]; a++) {
                                int t = gr.lista[a];
                                if (marca[t] == selo) {
                                    continue;
                                }
                                marca[t] = selo;
                                if (PedRoupaRegua.raioTri(pr, f, t, ox, oy, oz, dx, dy, dz, comp) >= 0) {
                                    achou = true;
                                    break;
                                }
                            }
                        }
                    }
                }
                if (!achou) {
                    vivo[j] = false;
                }
            }
        }
        for (int q = 0; q < Math.min(VOLUME, poses.length); q++) {
            PedRoupaRegua.posarEm(c.esq, s.get(q), vu, ossos, osso, peso, sem, r.pilha, r.M, pr, n);
            PedRoupaRegua.Posado ps = poses[q];
            for (int j = 0; j < c.idx.length; j++) {
                if (!vivo[j]) {
                    continue;
                }
                int w = c.idx[j];
                double dx = -ps.nrm[3 * w];
                double dy = -ps.nrm[3 * w + 1];
                double dz = -ps.nrm[3 * w + 2];
                double ox = ps.p[3 * w] - 0.2 * dx;
                double oy = ps.p[3 * w + 1] - 0.2 * dy;
                double oz = ps.p[3 * w + 2] - 0.2 * dz;
                boolean achou = false;
                for (int t = 0; t < nt && !achou; t++) {
                    achou = PedRoupaRegua.raioTri(pr, f, t, ox, oy, oz, dx, dy, dz, LONGE_DENTRO) >= 0;
                }
                if (!achou) {
                    vivo[j] = false;
                }
            }
        }
        for (int j = 0; j < c.idx.length; j++) {
            out[c.idx[j]] = vivo[j];
        }
        return out;
    }

    static BitSet rasterizar(PedRoupaRegua.Corpo c, boolean[] firme) {
        BitSet bits = new BitSet(LADO * LADO);
        BitSet livres = new BitSet(LADO * LADO);
        int nf = c.fw.length / 3;
        for (int t = 0; t < nf; t++) {
            boolean coberta = firme[c.fw[3 * t]] && firme[c.fw[3 * t + 1]] && firme[c.fw[3 * t + 2]];
            pintar(c, t, coberta ? bits : livres);
        }
        bits.andNot(livres);
        return bits;
    }

    private static void pintar(PedRoupaRegua.Corpo c, int t, BitSet bits) {
        double ax = c.fuvw[6 * t] * LADO;
        double ay = c.fuvw[6 * t + 1] * LADO;
        double bx = c.fuvw[6 * t + 2] * LADO;
        double by = c.fuvw[6 * t + 3] * LADO;
        double cx = c.fuvw[6 * t + 4] * LADO;
        double cy = c.fuvw[6 * t + 5] * LADO;
        double den = (by - cy) * (ax - cx) + (cx - bx) * (ay - cy);
        if (Math.abs(den) < 1e-9) {
            return;
        }
        int x0 = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx))));
        int x1 = Math.min(LADO - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int y0 = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy))));
        int y1 = Math.min(LADO - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                double px = x + 0.5;
                double py = y + 0.5;
                double l1 = ((by - cy) * (px - cx) + (cx - bx) * (py - cy)) / den;
                double l2 = ((cy - ay) * (px - cx) + (ax - cx) * (py - cy)) / den;
                double l3 = 1.0 - l1 - l2;
                if (l1 >= 0 && l2 >= 0 && l3 >= 0) {
                    bits.set(y * LADO + x);
                }
            }
        }
    }

    static String chave(String caminho, int[] nivelDoCorpo) {
        int[] marca = PedRoupaGancho.lerMarca(caminho);
        if (marca != null) {
            return marca[0] == nivelDoCorpo[0] && marca[1] == nivelDoCorpo[1] && marca[2] == nivelDoCorpo[2] ? caminho : null;
        }
        if (nivelDoCorpo[1] != PedRoupa.NORMAL || nivelDoCorpo[2] != PedRoupa.NORMAL) {
            return null;
        }
        return caminho + (nivelDoCorpo[0] == 1 ? DA_MULHER : DO_HOMEM);
    }

    public static void apagar(CharacterSmartTexture alvo, ModelInstance corpo) {
        if (!ligada || alvo == null || corpo == null || corpo.sub == null) {
            return;
        }
        try {
            int[] nivel = PedNiveis.nivelDoModelo(corpo.model);
            if (nivel == null) {
                return;
            }
            int total = corpo.sub.size();
            String[] chaves = new String[total];
            boolean[] comPeca = new boolean[total];
            boolean[] furada = new boolean[total];
            Set<String> furadas = new HashSet<>();
            for (int i = 0; i < total; i++) {
                ModelInstance peca = i < corpo.sub.size() ? corpo.sub.get(i) : null;
                if (peca == null || peca.model == null || peca.model.mesh == null || peca.model.mesh.getPath() == null) {
                    continue;
                }
                ItemVisual visual = peca.getItemVisual();
                if (visual == null) {
                    continue;
                }
                comPeca[i] = true;
                chaves[i] = chave(peca.model.mesh.getPath().getPath(), nivel);
                furada[i] = visual.getHolesNumber() > 0;
                if (chaves[i] != null && furada[i]) {
                    furadas.add(chaves[i]);
                }
            }
            Set<String> feitas = new HashSet<>();
            for (int i = 0; i < total; i++) {
                if (!comPeca[i]) {
                    continue;
                }
                String chave = chaves[i];
                Cobertura c = chave == null ? null : MAPA.get(chave);
                if (c == null || c.texels == 0) {
                    CONTAGEM.incrementAndGet(SEM_COBERTURA);
                    continue;
                }
                if (furadas.contains(chave)) {
                    CONTAGEM.incrementAndGet(furada[i] ? COM_BURACO : COPIA_FURADA);
                    continue;
                }
                if (!feitas.add(chave)) {
                    CONTAGEM.incrementAndGet(COPIAS);
                    continue;
                }
                Texture t = textura(chave, c);
                if (t == null) {
                    continue;
                }
                alvo.add(t);
                TextureCombinerCommand cmd = alvo.commands.get(alvo.commands.size() - 1);
                cmd.blendSrc = GL_ZERO;
                cmd.blendDest = GL_ONE;
                cmd.blendSrcA = GL_ZERO;
                cmd.blendDestA = GL_UM_MENOS_ALFA;
                CONTAGEM.incrementAndGet(APAGADAS);
            }
        } catch (Throwable erro) {
            CONTAGEM.incrementAndGet(ERROS);
            PedRoupaGancho.avisar(erro);
        }
    }

    static byte[] pixels(BitSet bits) {
        byte[] px = new byte[LADO * LADO * 4];
        for (int i = bits.nextSetBit(0); i >= 0; i = bits.nextSetBit(i + 1)) {
            px[4 * i] = (byte) 255;
            px[4 * i + 1] = (byte) 255;
            px[4 * i + 2] = (byte) 255;
            px[4 * i + 3] = (byte) 255;
        }
        return px;
    }

    private static Texture textura(String chave, Cobertura c) {
        Texture t = TEXTURAS.get(chave);
        if (t != null && !t.isDestroyed()) {
            return t;
        }
        while (TEXTURAS.size() >= MAX_TEXTURAS) {
            Iterator<Map.Entry<String, Texture>> it = TEXTURAS.entrySet().iterator();
            Texture velha = it.next().getValue();
            it.remove();
            if (velha != null && !velha.isDestroyed()) {
                velha.destroy();
            }
        }
        TextureID id = new TextureID(LADO, LADO, ByteBuffer.wrap(pixels(c.bits)));
        id.setMinFilter(GL_NEAREST);
        id.setMagFilter(GL_NEAREST);
        t = new Texture(id, "smbped_cobertura_" + Integer.toHexString(chave.hashCode()));
        TEXTURAS.put(chave, t);
        CONTAGEM.incrementAndGet(TEXTURAS_FEITAS);
        return t;
    }
}
