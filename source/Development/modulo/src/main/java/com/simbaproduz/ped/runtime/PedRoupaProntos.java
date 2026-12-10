package com.simbaproduz.ped.runtime;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import zombie.core.skinnedmodel.model.VertexBufferObject;

final class PedRoupaProntos {
    static final String MAGICA = "SMBPED-ROUPA-PRONTOS";
    static final int FORMATO = 1;

    final String versao;
    final String tabela;
    final long[] k1;
    final long[] k2;
    final int[] vertices;
    final byte[] sexo;
    final byte[] nivel;
    final int[] inicio;
    final int[] tamanho;
    final int[] cru;
    final byte[] dados;

    private PedRoupaProntos(String versao, String tabela, long[] k1, long[] k2, int[] vertices, byte[] sexo, byte[] nivel, int[] inicio, int[] tamanho,
                            int[] cru, byte[] dados) {
        this.versao = versao;
        this.tabela = tabela;
        this.k1 = k1;
        this.k2 = k2;
        this.vertices = vertices;
        this.sexo = sexo;
        this.nivel = nivel;
        this.inicio = inicio;
        this.tamanho = tamanho;
        this.cru = cru;
        this.dados = dados;
    }

    private static volatile PedRoupaProntos carregados;
    private static volatile boolean tentou;
    static volatile String motivo = "";

    static PedRoupaProntos doPacote() {
        if (tentou) {
            return carregados;
        }
        synchronized (PedRoupaProntos.class) {
            if (!tentou) {
                try {
                    carregados = ler(PedRoupaProntosDados.bytes());
                    motivo = carregados.tabela.equals(PedRoupaTabelaDados.VERSAO) ? "" : "prontos de outra tabela (" + carregados.tabela + ")";
                    if (!motivo.isEmpty()) {
                        carregados = null;
                    }
                } catch (IOException | RuntimeException e) {
                    carregados = null;
                    motivo = "prontos ilegiveis: " + e;
                }
                tentou = true;
            }
            return carregados;
        }
    }

    static void trocarParaProva(PedRoupaProntos p) {
        synchronized (PedRoupaProntos.class) {
            carregados = p;
            tentou = true;
        }
    }

    static long[] chave(long[] chaveDaMalha, int n, boolean mulher, int nivel) {
        PedRoupaHash h = new PedRoupaHash();
        h.texto("roupa-pronto-1");
        h.longo(chaveDaMalha[0]);
        h.longo(chaveDaMalha[1]);
        h.inteiro(n);
        h.inteiro(mulher ? 1 : 0);
        h.inteiro(nivel);
        return h.valor();
    }

    int procurar(long[] chaveDaMalha, int n, boolean mulher, int nivelDoCorpo) {
        long[] k = chave(chaveDaMalha, n, mulher, nivelDoCorpo);
        int i = Arrays.binarySearch(k1, k[0]);
        if (i < 0 || k2[i] != k[1] || vertices[i] != n || sexo[i] != (mulher ? 1 : 0) || nivel[i] != nivelDoCorpo) {
            return -1;
        }
        return i;
    }

    static int[] componentes(VertexBufferObject.VertexArray va) {
        int p = va.format.indexOf(VertexBufferObject.VertexType.VertexArray);
        int pn = va.format.indexOf(VertexBufferObject.VertexType.NormalArray);
        return pn >= 0 ? new int[]{p, pn} : new int[]{p};
    }

    static float[] floats(VertexBufferObject.VertexArray va) {
        int[] c = componentes(va);
        int n = va.numVertices;
        float[] out = new float[3 * c.length * n];
        int o = 0;
        for (int e : c) {
            for (int v = 0; v < n; v++) {
                for (int k = 0; k < 3; k++) {
                    out[o++] = va.getElementFloat(v, e, k);
                }
            }
        }
        return out;
    }

    static byte[] codificar(float[] antes, float[] depois) {
        ByteArrayOutputStream b = new ByteArrayOutputStream(antes.length * 2);
        for (int i = 0; i < antes.length; i++) {
            int d = Float.floatToRawIntBits(depois[i]) - Float.floatToRawIntBits(antes[i]);
            int z = d << 1 ^ d >> 31;
            while ((z & ~0x7F) != 0) {
                b.write(z & 0x7F | 0x80);
                z >>>= 7;
            }
            b.write(z);
        }
        return b.toByteArray();
    }

    static float[] decodificar(float[] antes, byte[] cru) {
        float[] out = new float[antes.length];
        int o = 0;
        for (int i = 0; i < antes.length; i++) {
            int z = 0;
            int s = 0;
            int x;
            do {
                if (o >= cru.length) {
                    return null;
                }
                x = cru[o++];
                z |= (x & 0x7F) << s;
                s += 7;
            } while ((x & 0x80) != 0 && s < 35);
            int d = z >>> 1 ^ -(z & 1);
            out[i] = Float.intBitsToFloat(Float.floatToRawIntBits(antes[i]) + d);
        }
        return o == cru.length ? out : null;
    }

    static int aplicar(PedRoupa.Nivel nv, VertexBufferObject.VertexArray va, int[] f, boolean mulher) {
        PedRoupaProntos pr = doPacote();
        PedRoupaTabela tb = PedRoupaTabela.doPacote();
        if (pr == null || tb == null) {
            return -1;
        }
        int indiceDoNivel = nv.g * PedNiveis.POR_EIXO + nv.m;
        if (!tb.confere(mulher, indiceDoNivel, nv.sinal, nv.nivel.length)) {
            return -1;
        }
        int e = pr.procurar(PedRoupaTabela.chave(va, f), va.numVertices, mulher, indiceDoNivel);
        if (e < 0) {
            return -1;
        }
        byte[] registro = pr.registro(e);
        float[] antes = floats(va);
        float[] depois = registro == null ? null : decodificar(antes, registro);
        if (depois == null) {
            return -1;
        }
        int[] c = componentes(va);
        int n = va.numVertices;
        int o = 0;
        for (int el : c) {
            for (int v = 0; v < n; v++) {
                va.setElement(v, el, depois[o], depois[o + 1], depois[o + 2]);
                o += 3;
            }
        }
        return 1;
    }

    byte[] registro(int e) {
        return inflar(dados, inicio[e], tamanho[e], cru[e]);
    }

    static byte[] inflar(byte[] dados, int inicio, int tamanho, int cru) {
        Inflater inf = new Inflater();
        try {
            inf.setInput(dados, inicio, tamanho);
            byte[] out = new byte[cru];
            int k = 0;
            while (k < out.length && !inf.finished()) {
                int r = inf.inflate(out, k, out.length - k);
                if (r == 0 && (inf.needsInput() || inf.needsDictionary())) {
                    return null;
                }
                k += r;
            }
            return k == out.length && inf.finished() ? out : null;
        } catch (DataFormatException | RuntimeException ex) {
            return null;
        } finally {
            inf.end();
        }
    }

    static final int PARTE = 65532;

    static byte[] base64(String[] partes, int tamanho) {
        Base64.Decoder dec = Base64.getUrlDecoder();
        byte[] out = new byte[tamanho];
        int o = 0;
        for (String p : partes) {
            byte[] d = dec.decode(p);
            System.arraycopy(d, 0, out, o, d.length);
            o += d.length;
        }
        if (o != out.length) {
            throw new IllegalArgumentException("prontos com " + o + " bytes, esperados " + out.length);
        }
        return out;
    }

    static String fonteJava(String classe, String versao, byte[] pacote) {
        final char nl = (char) 10;
        final char aspas = (char) 34;
        String b64 = Base64.getUrlEncoder().encodeToString(pacote);
        StringBuilder sb = new StringBuilder(b64.length() + 4096);
        sb.append("package com.simbaproduz.ped.runtime;").append(nl).append(nl).append("final class ").append(classe).append(" {").append(nl);
        sb.append("    static final String VERSAO = ").append(aspas).append(versao).append(aspas).append(';').append(nl);
        sb.append("    static final int TAMANHO = ").append(pacote.length).append(';').append(nl);
        sb.append("    private static final String[] PARTES = {").append(nl);
        for (int o = 0; o < b64.length(); o += PARTE) {
            sb.append("            ").append(aspas).append(b64, o, Math.min(b64.length(), o + PARTE)).append(aspas)
                    .append(o + PARTE < b64.length() ? "," : "").append(nl);
        }
        sb.append("    };").append(nl).append(nl).append("    private ").append(classe).append("() {").append(nl).append("    }").append(nl).append(nl);
        sb.append("    static byte[] bytes() {").append(nl).append("        return PedRoupaProntos.base64(PARTES, TAMANHO);").append(nl).append("    }").append(nl).append(nl);
        sb.append("    static String[] partes() {").append(nl).append("        return PARTES.clone();").append(nl).append("    }").append(nl);
        sb.append('}').append(nl);
        return sb.toString();
    }

    static final class Entrada {
        final long[] chaveDaMalha;
        final int n;
        final boolean mulher;
        final int nivel;
        final byte[] cru;

        Entrada(long[] chaveDaMalha, int n, boolean mulher, int nivel, byte[] cru) {
            this.chaveDaMalha = chaveDaMalha;
            this.n = n;
            this.mulher = mulher;
            this.nivel = nivel;
            this.cru = cru;
        }
    }

    static byte[] escrever(String versao, String tabela, List<Entrada> entradas) throws IOException {
        int n = entradas.size();
        long[][] ks = new long[n][];
        Integer[] ordem = new Integer[n];
        for (int i = 0; i < n; i++) {
            Entrada e = entradas.get(i);
            ks[i] = chave(e.chaveDaMalha, e.n, e.mulher, e.nivel);
            ordem[i] = i;
        }
        Arrays.sort(ordem, (a, b) -> Long.compare(ks[a][0], ks[b][0]));
        ByteArrayOutputStream corpo = new ByteArrayOutputStream(1 << 20);
        ByteArrayOutputStream idx = new ByteArrayOutputStream(1 << 16);
        DataOutputStream out = new DataOutputStream(idx);
        out.write(MAGICA.getBytes(StandardCharsets.US_ASCII));
        out.writeInt(FORMATO);
        out.writeUTF(versao);
        out.writeUTF(tabela);
        out.writeInt(n);
        byte[] buf = new byte[1 << 16];
        for (int q = 0; q < n; q++) {
            int i = ordem[q];
            if (q > 0 && ks[i][0] == ks[ordem[q - 1]][0]) {
                throw new IOException("duas pecas prontas com a mesma chave");
            }
            Entrada e = entradas.get(i);
            Deflater def = new Deflater(Deflater.BEST_COMPRESSION, false);
            ByteArrayOutputStream z = new ByteArrayOutputStream(e.cru.length / 2 + 64);
            try {
                def.setInput(e.cru);
                def.finish();
                while (!def.finished()) {
                    int k = def.deflate(buf);
                    z.write(buf, 0, k);
                }
            } finally {
                def.end();
            }
            out.writeLong(ks[i][0]);
            out.writeLong(ks[i][1]);
            out.writeInt(e.n);
            out.writeByte(e.mulher ? 1 : 0);
            out.writeByte(e.nivel);
            out.writeInt(corpo.size());
            out.writeInt(z.size());
            out.writeInt(e.cru.length);
            corpo.write(z.toByteArray());
        }
        out.flush();
        ByteArrayOutputStream tudo = new ByteArrayOutputStream(idx.size() + corpo.size() + 8);
        DataOutputStream t = new DataOutputStream(tudo);
        t.writeInt(idx.size());
        t.write(idx.toByteArray());
        t.write(corpo.toByteArray());
        t.flush();
        return tudo.toByteArray();
    }

    static PedRoupaProntos ler(byte[] b) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(b));
        int tamIdx = in.readInt();
        byte[] mg = new byte[MAGICA.length()];
        in.readFully(mg);
        if (!MAGICA.equals(new String(mg, StandardCharsets.US_ASCII)) || in.readInt() != FORMATO) {
            throw new IOException("nao sao os prontos da roupa");
        }
        String versao = in.readUTF();
        String tabela = in.readUTF();
        int n = in.readInt();
        long[] k1 = new long[n];
        long[] k2 = new long[n];
        int[] vertices = new int[n];
        byte[] sexo = new byte[n];
        byte[] nivel = new byte[n];
        int[] inicio = new int[n];
        int[] tamanho = new int[n];
        int[] cru = new int[n];
        int base = 4 + tamIdx;
        for (int i = 0; i < n; i++) {
            k1[i] = in.readLong();
            k2[i] = in.readLong();
            vertices[i] = in.readInt();
            sexo[i] = in.readByte();
            nivel[i] = in.readByte();
            inicio[i] = base + in.readInt();
            tamanho[i] = in.readInt();
            cru[i] = in.readInt();
            if (i > 0 && k1[i] <= k1[i - 1] || inicio[i] < base || tamanho[i] < 0 || inicio[i] + tamanho[i] > b.length) {
                throw new IOException("indice dos prontos quebrado");
            }
        }
        return new PedRoupaProntos(versao, tabela, k1, k2, vertices, sexo, nivel, inicio, tamanho, cru, b);
    }
}
