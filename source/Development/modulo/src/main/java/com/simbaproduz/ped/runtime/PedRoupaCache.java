package com.simbaproduz.ped.runtime;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.zip.CRC32;
import zombie.core.skinnedmodel.model.VertexBufferObject;

final class PedRoupaCache {
    static final String PASTA = "SMB_PED_RoupaCache";
    static final String ARQUIVO = "roupa.pack";
    static final String CHEIO_MARCA = "cheio";
    static final int FORMATO = 1;
    static final long TETO = 64L << 20;
    static final int MAGICA = 0x53525031;
    static final int CABECALHO = 48;
    static final int SEM_MUDANCA = 1;
    static final int COM_NORMAIS = 2;
    private static final long TRAVA = Long.MAX_VALUE - 16;
    static final int LIDOS = 0;
    static final int GRAVADOS = 1;
    static final int RECUSADOS = 2;
    static final int CHEIO = 3;
    static final int ERROS = 4;
    static final int LIMPOS = 5;
    static final int REPAROS = 6;
    static final int VERSAO_IGNORADA = 7;
    static final AtomicLongArray CONTAGEM = new AtomicLongArray(8);

    static volatile Path raiz;
    static volatile long teto = TETO;
    static volatile String versao = "";
    private static final Object TRAVA_LOCAL = new Object();
    private static Path pasta;
    private static FileChannel canal;
    private static boolean pronto;
    private static boolean desligado;
    private static long versaoHash;
    private static long fim;
    private static long[] i1 = new long[0];
    private static long[] i2 = new long[0];
    private static long[] io = new long[0];
    private static int usados;

    private static final class Folha {
        ByteBuffer buf = ByteBuffer.allocateDirect(1 << 18).order(ByteOrder.LITTLE_ENDIAN);
        final CRC32 crc = new CRC32();

        ByteBuffer buffer(int n) {
            if (buf.capacity() < n) {
                buf = ByteBuffer.allocateDirect(Math.max(n, 2 * buf.capacity())).order(ByteOrder.LITTLE_ENDIAN);
            }
            buf.clear();
            buf.limit(n);
            return buf;
        }
    }

    private static final ThreadLocal<Folha> FOLHA = ThreadLocal.withInitial(Folha::new);

    private PedRoupaCache() {
    }

    static String nomeDaPasta(String versaoTexto) {
        PedRoupaHash h = new PedRoupaHash();
        h.texto(versaoTexto);
        return String.format("f%d-%016x", FORMATO, h.primeiro());
    }

    static long hashDaVersao(String versaoTexto) {
        PedRoupaHash h = new PedRoupaHash();
        h.inteiro(FORMATO);
        h.texto(versaoTexto);
        return h.segundo();
    }

    static void zerar() {
        synchronized (TRAVA_LOCAL) {
            fechar();
            desligado = false;
            for (int i = 0; i < CONTAGEM.length(); i++) {
                CONTAGEM.set(i, 0L);
            }
        }
    }

    static void fechar() {
        synchronized (TRAVA_LOCAL) {
            if (canal != null) {
                try {
                    canal.close();
                } catch (IOException ignorado) {
                    CONTAGEM.incrementAndGet(ERROS);
                }
            }
            canal = null;
            pronto = false;
            pasta = null;
            i1 = new long[0];
            i2 = new long[0];
            io = new long[0];
            usados = 0;
            fim = 0L;
        }
    }

    static Path pastaAtual() {
        synchronized (TRAVA_LOCAL) {
            return pasta;
        }
    }

    static long tamanho() {
        synchronized (TRAVA_LOCAL) {
            return fim;
        }
    }

    static int entradas() {
        synchronized (TRAVA_LOCAL) {
            return usados;
        }
    }

    private static boolean abrir() {
        if (pronto) {
            return true;
        }
        if (desligado) {
            return false;
        }
        Path r = raiz;
        String v = versao;
        if (r == null || v == null || v.isEmpty()) {
            return false;
        }
        try {
            Files.createDirectories(r);
            String nome = nomeDaPasta(v);
            limparVelhas(r, nome);
            pasta = r.resolve(nome);
            Files.createDirectories(pasta);
            canal = FileChannel.open(pasta.resolve(ARQUIVO), StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE);
            versaoHash = hashDaVersao(v);
            FileLock trava = canal.lock(TRAVA, 1, false);
            try {
                Path marca = pasta.resolve(CHEIO_MARCA);
                if (canal.size() >= teto || Files.exists(marca)) {
                    canal.truncate(0L);
                    Files.deleteIfExists(marca);
                    CONTAGEM.incrementAndGet(LIMPOS);
                }
                long valido = varrer();
                if (valido < canal.size()) {
                    canal.truncate(valido);
                    CONTAGEM.incrementAndGet(REPAROS);
                }
                fim = valido;
            } finally {
                trava.release();
            }
            pronto = true;
            return true;
        } catch (IOException | RuntimeException e) {
            CONTAGEM.incrementAndGet(ERROS);
            desligado = true;
            PedRoupaGancho.registrar("[SMB PED] roupa: cache em disco desligado nesta sessao: " + e);
            return false;
        }
    }

    private static void limparVelhas(Path r, String atual) throws IOException {
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(r)) {
            for (Path d : ds) {
                String n = d.getFileName().toString();
                if (n.equals(atual) || !n.matches("f\\d+-[0-9a-f]{16}") || !Files.isDirectory(d)) {
                    continue;
                }
                try {
                    Files.deleteIfExists(d.resolve(ARQUIVO));
                    Files.deleteIfExists(d.resolve(CHEIO_MARCA));
                    Files.deleteIfExists(d);
                    CONTAGEM.incrementAndGet(LIMPOS);
                } catch (IOException emUso) {
                    CONTAGEM.incrementAndGet(ERROS);
                }
            }
        }
    }

    private static long varrer() throws IOException {
        long tam = canal.size();
        long pos = 0L;
        Folha fo = FOLHA.get();
        while (pos + CABECALHO <= tam) {
            ByteBuffer b = fo.buffer(CABECALHO);
            if (!lerTudo(b, pos)) {
                break;
            }
            b.flip();
            int magica = b.getInt(0);
            int dados = b.getInt(4);
            long k1 = b.getLong(8);
            long k2 = b.getLong(16);
            long vh = b.getLong(24);
            int crcDados = b.getInt(40);
            int crcCabecalho = b.getInt(44);
            if (magica != MAGICA || dados < 0 || dados > (1 << 28)) {
                break;
            }
            fo.crc.reset();
            b.limit(44);
            b.position(0);
            fo.crc.update(b);
            if ((int) fo.crc.getValue() != crcCabecalho) {
                break;
            }
            if (pos + CABECALHO + dados > tam) {
                break;
            }
            if (vh != versaoHash) {
                CONTAGEM.incrementAndGet(VERSAO_IGNORADA);
            } else {
                int j = procurarSem(k1, k2);
                if (j < 0) {
                    inserir(k1, k2, pos);
                } else {
                    io[j] = pos + 1;
                }
            }
            pos += CABECALHO + dados;
        }
        return pos;
    }

    private static boolean lerTudo(ByteBuffer b, long pos) throws IOException {
        long p = pos;
        while (b.hasRemaining()) {
            int k = canal.read(b, p);
            if (k < 0) {
                return false;
            }
            p += k;
        }
        return true;
    }

    private static int lugar(long k1, int cap) {
        long x = k1 ^ k1 >>> 31;
        return (int) (x & cap - 1);
    }

    private static int procurarSem(long k1, long k2) {
        int cap = i1.length;
        if (cap == 0) {
            return -1;
        }
        int j = lugar(k1, cap);
        while (io[j] != 0L) {
            if (io[j] > 0L && i1[j] == k1 && i2[j] == k2) {
                return j;
            }
            j = j + 1 & cap - 1;
        }
        return -1;
    }

    private static void inserir(long k1, long k2, long pos) {
        if (2 * (usados + 1) > i1.length) {
            long[] a1 = i1;
            long[] a2 = i2;
            long[] ao = io;
            int cap = Math.max(256, 2 * a1.length);
            i1 = new long[cap];
            i2 = new long[cap];
            io = new long[cap];
            usados = 0;
            for (int j = 0; j < a1.length; j++) {
                if (ao[j] > 0L) {
                    colocar(a1[j], a2[j], ao[j]);
                }
            }
        }
        colocar(k1, k2, pos + 1);
    }

    private static void colocar(long k1, long k2, long posMaisUm) {
        int cap = i1.length;
        int j = lugar(k1, cap);
        while (io[j] != 0L) {
            j = j + 1 & cap - 1;
        }
        i1[j] = k1;
        i2[j] = k2;
        io[j] = posMaisUm;
        usados++;
    }

    static int ler(long k1, long k2, VertexBufferObject.VertexArray va) {
        long pos;
        synchronized (TRAVA_LOCAL) {
            if (!abrir()) {
                return -1;
            }
            int j = procurarSem(k1, k2);
            if (j < 0) {
                return -1;
            }
            pos = io[j] - 1;
        }
        try {
            Folha fo = FOLHA.get();
            ByteBuffer b = fo.buffer(CABECALHO);
            if (!lerCanal(b, pos)) {
                return recusar();
            }
            int dados = b.getInt(4);
            int n = b.getInt(32);
            int marcas = b.getInt(36);
            int crcDados = b.getInt(40);
            if (b.getInt(0) != MAGICA || b.getLong(8) != k1 || b.getLong(16) != k2 || n != va.numVertices) {
                return esquecer(k1, k2);
            }
            int pn = va.format.indexOf(VertexBufferObject.VertexType.NormalArray);
            boolean semMudanca = (marcas & SEM_MUDANCA) != 0;
            boolean normais = (marcas & COM_NORMAIS) != 0;
            if (!semMudanca && (normais != pn >= 0 || dados != 4 * n * (normais ? 6 : 3)) || semMudanca && dados != 0) {
                return esquecer(k1, k2);
            }
            ByteBuffer d = fo.buffer(dados);
            if (!lerCanal(d, pos + CABECALHO)) {
                return esquecer(k1, k2);
            }
            fo.crc.reset();
            d.position(0);
            d.limit(dados);
            fo.crc.update(d);
            if ((int) fo.crc.getValue() != crcDados) {
                return esquecer(k1, k2);
            }
            if (semMudanca) {
                CONTAGEM.incrementAndGet(LIDOS);
                return 0;
            }
            int p = va.format.indexOf(VertexBufferObject.VertexType.VertexArray);
            int o = 0;
            for (int v = 0; v < n; v++) {
                va.setElement(v, p, d.getFloat(o), d.getFloat(o + 4), d.getFloat(o + 8));
                o += 12;
            }
            if (normais) {
                for (int v = 0; v < n; v++) {
                    va.setElement(v, pn, d.getFloat(o), d.getFloat(o + 4), d.getFloat(o + 8));
                    o += 12;
                }
            }
            CONTAGEM.incrementAndGet(LIDOS);
            return 1;
        } catch (IOException | RuntimeException e) {
            CONTAGEM.incrementAndGet(ERROS);
            return -1;
        }
    }

    private static int recusar() {
        CONTAGEM.incrementAndGet(RECUSADOS);
        return -1;
    }

    private static int esquecer(long k1, long k2) {
        synchronized (TRAVA_LOCAL) {
            int j = procurarSem(k1, k2);
            if (j >= 0) {
                i1[j] = 0L;
                i2[j] = 0L;
                io[j] = -1L;
            }
        }
        return recusar();
    }

    private static boolean lerCanal(ByteBuffer b, long pos) throws IOException {
        FileChannel c;
        synchronized (TRAVA_LOCAL) {
            c = canal;
        }
        if (c == null) {
            return false;
        }
        long p = pos;
        while (b.hasRemaining()) {
            int k = c.read(b, p);
            if (k < 0) {
                return false;
            }
            p += k;
        }
        return true;
    }

    static boolean gravar(long k1, long k2, VertexBufferObject.VertexArray va, boolean semMudanca) {
        int n = va.numVertices;
        int p = va.format.indexOf(VertexBufferObject.VertexType.VertexArray);
        int pn = va.format.indexOf(VertexBufferObject.VertexType.NormalArray);
        int dados = semMudanca ? 0 : 4 * n * (pn >= 0 ? 6 : 3);
        int marcas = (semMudanca ? SEM_MUDANCA : 0) | (!semMudanca && pn >= 0 ? COM_NORMAIS : 0);
        ByteBuffer b = ByteBuffer.allocate(CABECALHO + dados).order(ByteOrder.LITTLE_ENDIAN);
        if (!semMudanca) {
            int o = CABECALHO;
            for (int v = 0; v < n; v++) {
                for (int k = 0; k < 3; k++) {
                    b.putFloat(o, va.getElementFloat(v, p, k));
                    o += 4;
                }
            }
            if (pn >= 0) {
                for (int v = 0; v < n; v++) {
                    for (int k = 0; k < 3; k++) {
                        b.putFloat(o, va.getElementFloat(v, pn, k));
                        o += 4;
                    }
                }
            }
        }
        CRC32 crc = new CRC32();
        crc.update(b.array(), CABECALHO, dados);
        synchronized (TRAVA_LOCAL) {
            if (!abrir()) {
                return false;
            }
            if (procurarSem(k1, k2) >= 0) {
                return true;
            }
            b.putInt(0, MAGICA);
            b.putInt(4, dados);
            b.putLong(8, k1);
            b.putLong(16, k2);
            b.putLong(24, versaoHash);
            b.putInt(32, n);
            b.putInt(36, marcas);
            b.putInt(40, (int) crc.getValue());
            CRC32 ch = new CRC32();
            ch.update(b.array(), 0, 44);
            b.putInt(44, (int) ch.getValue());
            try {
                FileLock trava = canal.lock(TRAVA, 1, false);
                try {
                    long tam = canal.size();
                    if (tam + CABECALHO + dados > teto) {
                        CONTAGEM.incrementAndGet(CHEIO);
                        Path marca = pasta.resolve(CHEIO_MARCA);
                        if (!Files.exists(marca)) {
                            Files.write(marca, new byte[0]);
                        }
                        return false;
                    }
                    b.position(0);
                    b.limit(CABECALHO + dados);
                    long q = tam;
                    while (b.hasRemaining()) {
                        q += canal.write(b, q);
                    }
                    inserir(k1, k2, tam);
                    fim = tam + CABECALHO + dados;
                } finally {
                    trava.release();
                }
            } catch (IOException e) {
                CONTAGEM.incrementAndGet(ERROS);
                return false;
            }
            CONTAGEM.incrementAndGet(GRAVADOS);
            return true;
        }
    }

    static String contagem() {
        return String.format(java.util.Locale.ROOT, "cache lidos=%d gravados=%d recusados=%d cheio=%d erros=%d limpos=%d reparos=%d outra_versao=%d entradas=%d kb=%d",
                CONTAGEM.get(LIDOS), CONTAGEM.get(GRAVADOS), CONTAGEM.get(RECUSADOS), CONTAGEM.get(CHEIO), CONTAGEM.get(ERROS), CONTAGEM.get(LIMPOS),
                CONTAGEM.get(REPAROS), CONTAGEM.get(VERSAO_IGNORADA), entradas(), tamanho() / 1024);
    }
}
