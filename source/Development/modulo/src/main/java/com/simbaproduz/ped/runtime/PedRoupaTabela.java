package com.simbaproduz.ped.runtime;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import zombie.core.skinnedmodel.model.VertexBufferObject;

final class PedRoupaTabela {
    static final String MAGICA = "SMBPED-ROUPA-TABELA";
    static final int FORMATO = 1;
    static final int NIVEIS = PedNiveis.TOTAL;
    static final int SINAIS = 5;
    static final int SEM_DECISAO = 0;

    final String versao;
    final String conta;
    final int poses;
    final long[][][] sinais;
    final long[] k1;
    final long[] k2;
    final int[] vertices;
    final byte[] sexo;
    final byte[] codigos;
    final long[] mascaras;

    private PedRoupaTabela(String versao, String conta, int poses, long[][][] sinais, long[] k1, long[] k2, int[] vertices, byte[] sexo,
                           byte[] codigos, long[] mascaras) {
        this.versao = versao;
        this.conta = conta;
        this.poses = poses;
        this.sinais = sinais;
        this.k1 = k1;
        this.k2 = k2;
        this.vertices = vertices;
        this.sexo = sexo;
        this.codigos = codigos;
        this.mascaras = mascaras;
    }

    private static volatile PedRoupaTabela carregada;
    private static volatile boolean tentou;
    static volatile String motivo = "";

    static PedRoupaTabela doPacote() {
        if (tentou) {
            return carregada;
        }
        synchronized (PedRoupaTabela.class) {
            if (!tentou) {
                try {
                    carregada = ler(PedRoupaTabelaDados.bytes());
                    motivo = carregada.conta.equals(PedRoupa.VERSAO) ? "" : "tabela de outra conta (" + carregada.conta + ")";
                    if (!motivo.isEmpty()) {
                        carregada = null;
                    }
                } catch (IOException | RuntimeException e) {
                    carregada = null;
                    motivo = "tabela ilegivel: " + e;
                }
                tentou = true;
            }
            return carregada;
        }
    }

    static void trocarParaProva(PedRoupaTabela t) {
        synchronized (PedRoupaTabela.class) {
            carregada = t;
            tentou = true;
        }
    }

    static int codigo(int indice, int passos, int[] fatores) {
        int c = indice + 1 | passos << 2;
        for (int s = 0; s < passos; s++) {
            c |= (fatores[s] & 1) << 4 + s;
        }
        return c;
    }

    static int degrau(int codigo) {
        return (codigo & 3) - 1;
    }

    static int[] fatores(int codigo) {
        int passos = codigo >>> 2 & 3;
        int[] f = new int[passos];
        for (int s = 0; s < passos; s++) {
            f[s] = codigo >>> 4 + s & 1;
        }
        return f;
    }

    int procurar(long a, long b, int n, boolean mulher) {
        long[] k = chaveDaEntrada(new long[]{a, b}, n, mulher);
        int i = Arrays.binarySearch(k1, k[0]);
        if (i < 0 || k2[i] != k[1] || vertices[i] != n || sexo[i] != (mulher ? 1 : 0)) {
            return -1;
        }
        return i;
    }

    int codigoDe(int entrada, int nivel) {
        return codigos[entrada * NIVEIS + nivel] & 0xFF;
    }

    long mascaraDe(int entrada, int nivel) {
        return mascaras[entrada * NIVEIS + nivel];
    }

    boolean confere(boolean mulher, int nivel, long[] sinalDoNivel, int posesDoNivel) {
        if (posesDoNivel != poses) {
            return false;
        }
        return Arrays.equals(sinais[mulher ? 1 : 0][nivel], sinalDoNivel);
    }

    static long[] chave(VertexBufferObject.VertexArray va, int[] elementos) {
        PedRoupaHash h = new PedRoupaHash();
        chave(h, va, elementos);
        return h.valor();
    }

    static void chave(PedRoupaHash h, VertexBufferObject.VertexArray va, int[] elementos) {
        int pos = va.format.indexOf(VertexBufferObject.VertexType.VertexArray);
        int n = va.numVertices;
        h.texto("roupa-chave-1");
        h.inteiro(n);
        for (int v = 0; v < n; v++) {
            for (int k = 0; k < 3; k++) {
                h.inteiro(Float.floatToRawIntBits(va.getElementFloat(v, pos, k)));
            }
        }
        h.ints(elementos);
    }

    static PedRoupaTabela ler(byte[] compactada) throws IOException {
        Inflater inf = new Inflater();
        ByteArrayOutputStream out = new ByteArrayOutputStream(1 << 16);
        try {
            inf.setInput(compactada);
            byte[] buf = new byte[1 << 15];
            while (!inf.finished()) {
                int k = inf.inflate(buf);
                if (k == 0 && (inf.needsInput() || inf.needsDictionary())) {
                    throw new IOException("tabela truncada");
                }
                out.write(buf, 0, k);
            }
        } catch (DataFormatException e) {
            throw new IOException(e);
        } finally {
            inf.end();
        }
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(out.toByteArray()));
        byte[] mg = new byte[MAGICA.length()];
        in.readFully(mg);
        if (!MAGICA.equals(new String(mg, StandardCharsets.US_ASCII)) || in.readInt() != FORMATO) {
            throw new IOException("nao e a tabela da roupa");
        }
        String versao = in.readUTF();
        String conta = in.readUTF();
        int poses = in.readInt();
        int niveis = in.readInt();
        if (niveis != NIVEIS || in.readInt() != SINAIS) {
            throw new IOException("tabela de outra grade de niveis");
        }
        long[][][] sinais = new long[2][NIVEIS][SINAIS];
        for (int s = 0; s < 2; s++) {
            for (int nv = 0; nv < NIVEIS; nv++) {
                for (int k = 0; k < SINAIS; k++) {
                    sinais[s][nv][k] = in.readLong();
                }
            }
        }
        int n = in.readInt();
        long[] k1 = new long[n];
        long[] k2 = new long[n];
        int[] vertices = new int[n];
        byte[] sexo = new byte[n];
        byte[] codigos = new byte[n * NIVEIS];
        long[] mascaras = new long[n * NIVEIS];
        for (int i = 0; i < n; i++) {
            k1[i] = in.readLong();
            k2[i] = in.readLong();
            vertices[i] = in.readInt();
            sexo[i] = in.readByte();
            for (int nv = 0; nv < NIVEIS; nv++) {
                int c = in.readUnsignedByte();
                codigos[i * NIVEIS + nv] = (byte) c;
                if (degrau(c) == 0 && (c >>> 2 & 3) > 0) {
                    mascaras[i * NIVEIS + nv] = in.readLong();
                }
            }
            if (i > 0 && k1[i] <= k1[i - 1]) {
                throw new IOException("tabela fora de ordem");
            }
        }
        if (in.read() != -1) {
            throw new IOException("sobra no fim da tabela");
        }
        return new PedRoupaTabela(versao, conta, poses, sinais, k1, k2, vertices, sexo, codigos, mascaras);
    }

    static long[] chaveDaEntrada(long[] chaveDaMalha, int n, boolean mulher) {
        PedRoupaHash h = new PedRoupaHash();
        h.longo(chaveDaMalha[0]);
        h.longo(chaveDaMalha[1]);
        h.inteiro(n);
        h.inteiro(mulher ? 1 : 0);
        return h.valor();
    }

    static final class Entrada {
        final long k1;
        final long k2;
        final int n;
        final int sexo;
        final int[] codigos = new int[NIVEIS];
        final long[] mascaras = new long[NIVEIS];

        Entrada(long[] chaveDaMalha, int n, boolean mulher) {
            long[] k = chaveDaEntrada(chaveDaMalha, n, mulher);
            this.k1 = k[0];
            this.k2 = k[1];
            this.n = n;
            this.sexo = mulher ? 1 : 0;
        }
    }

    static byte[] escrever(String versao, String conta, int poses, long[][][] sinais, java.util.List<Entrada> entradas) throws IOException {
        java.util.List<Entrada> ordem = new java.util.ArrayList<>(entradas);
        ordem.sort((x, y) -> Long.compare(x.k1, y.k1));
        ByteArrayOutputStream cru = new ByteArrayOutputStream(1 << 16);
        java.io.DataOutputStream out = new java.io.DataOutputStream(cru);
        out.write(MAGICA.getBytes(StandardCharsets.US_ASCII));
        out.writeInt(FORMATO);
        out.writeUTF(versao);
        out.writeUTF(conta);
        out.writeInt(poses);
        out.writeInt(NIVEIS);
        out.writeInt(SINAIS);
        for (int s = 0; s < 2; s++) {
            for (int nv = 0; nv < NIVEIS; nv++) {
                for (int k = 0; k < SINAIS; k++) {
                    out.writeLong(sinais[s][nv][k]);
                }
            }
        }
        out.writeInt(ordem.size());
        for (int i = 0; i < ordem.size(); i++) {
            Entrada e = ordem.get(i);
            if (i > 0 && e.k1 == ordem.get(i - 1).k1) {
                throw new IOException("duas pecas com a mesma chave");
            }
            out.writeLong(e.k1);
            out.writeLong(e.k2);
            out.writeInt(e.n);
            out.writeByte(e.sexo);
            for (int nv = 0; nv < NIVEIS; nv++) {
                int c = e.codigos[nv];
                if (c < 0 || c > 127) {
                    throw new IOException("codigo fora da faixa");
                }
                out.writeByte(c);
                if (degrau(c) == 0 && (c >>> 2 & 3) > 0) {
                    out.writeLong(e.mascaras[nv]);
                }
            }
        }
        out.flush();
        java.util.zip.Deflater def = new java.util.zip.Deflater(java.util.zip.Deflater.BEST_COMPRESSION, false);
        try {
            def.setInput(cru.toByteArray());
            def.finish();
            ByteArrayOutputStream z = new ByteArrayOutputStream(1 << 15);
            byte[] buf = new byte[1 << 15];
            while (!def.finished()) {
                int k = def.deflate(buf);
                z.write(buf, 0, k);
            }
            return z.toByteArray();
        } finally {
            def.end();
        }
    }

    static String fonteJava(String versao, byte[] compactada) {
        return fonteJava("PedRoupaTabelaDados", versao, compactada);
    }

    static String fonteJava(String classe, String versao, byte[] compactada) {
        final char nl = (char) 10;
        final char barra = (char) 92;
        final char aspas = (char) 34;
        StringBuilder sb = new StringBuilder();
        sb.append("package com.simbaproduz.ped.runtime;").append(nl).append(nl).append("final class ").append(classe).append(" {").append(nl);
        sb.append("    static final String VERSAO = ").append(aspas).append(versao).append(aspas).append(';').append(nl);
        sb.append("    private static final String[] PARTES = {").append(nl);
        int parte = 20000;
        for (int o = 0; o < compactada.length; o += parte) {
            sb.append("            ").append(aspas);
            for (int i = o; i < Math.min(compactada.length, o + parte); i++) {
                int b = compactada[i] & 0xFF;
                if (b >= 0x20 && b < 0x7F && b != aspas && b != barra && b != 0x2F && b != 0x2A) {
                    sb.append((char) b);
                } else {
                    sb.append(barra).append(String.format("%03o", b));
                }
            }
            sb.append(aspas).append(o + parte < compactada.length ? "," : "").append(nl);
        }
        sb.append("    };").append(nl).append(nl).append("    private ").append(classe).append("() {").append(nl).append("    }").append(nl).append(nl);
        sb.append("    static byte[] bytes() {").append(nl).append("        return PedRoupaTabela.latin1(PARTES);").append(nl).append("    }").append(nl).append(nl);
        sb.append("    static String[] partes() {").append(nl).append("        return PARTES.clone();").append(nl).append("    }").append(nl);
        sb.append('}').append(nl);
        return sb.toString();
    }

    static PedRoupaTabela deBytes(byte[] compactada) throws IOException {
        return ler(compactada);
    }

    static byte[] latin1(String[] partes) {
        int total = 0;
        for (String p : partes) {
            total += p.length();
        }
        byte[] b = new byte[total];
        int o = 0;
        for (String p : partes) {
            for (int i = 0; i < p.length(); i++) {
                b[o++] = (byte) p.charAt(i);
            }
        }
        return b;
    }
}
