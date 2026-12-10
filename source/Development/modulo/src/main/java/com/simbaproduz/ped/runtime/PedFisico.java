package com.simbaproduz.ped.runtime;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;
import java.util.zip.CRC32;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.function.Consumer;
import org.lwjgl.util.vector.Matrix4f;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.characters.SurvivorDesc;
import zombie.core.skinnedmodel.advancedanimation.AnimatedModel;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.SkeletonBone;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.iso.objects.IsoDeadBody;
import zombie.network.GameServer;

public final class PedFisico {
    public static final int BIT_MULHER = Integer.MIN_VALUE;
    public static final int BIT_SEM_CHAPEU = 32768;
    static final double KG_NORMAL = 80.0;
    static final double KG_MAGRO = 50.0;
    static final double KG_GORDO = 105.0;
    static final double FORCA_NORMAL = 5.0;
    static final double TETO = 1.45;
    static final double PISO = 0.70;
    static final double KG_MEDIANA = 80.0;
    static final double KG_SIGMA = 0.18;
    static final double KG_MIN = 45.0;
    static final double KG_MAX = 140.0;
    static final double FORCA_DESVIO = 2.0;
    static final long SAL = 0x534D425045444649L;
    private static final long PASSO = 0x9E3779B97F4A7C15L;
    private static final float METRO_DO_TIRO = 1.5f;
    private static final int LIMITE_FORMAS = 4096;
    private static final int LIMITE_FISICOS = 65536;
    private static final int LIMITE_DIARIO = 600;
    private static final float[] SEM_CENTRO = {0f, 0f, 0f};
    private static final Map<String, float[]> GORDO = new HashMap<>();
    private static final Map<String, float[]> MAGRO = new HashMap<>();
    private static final Map<String, float[]> FORTE = new HashMap<>();
    private static final Map<String, float[]> FRACO = new HashMap<>();
    private static final Map<String, float[]> CENTROS = new HashMap<>();
    private static final Map<String, float[]> GORDA = new HashMap<>();
    private static final Map<String, float[]> MAGRA = new HashMap<>();
    private static final Map<String, float[]> FORTE_MULHER = new HashMap<>();
    private static final Map<String, float[]> FRACA = new HashMap<>();
    private static final Map<String, float[]> CENTROS_MULHER = new HashMap<>();
    private static final ThreadLocal<Object> DONO_ANIMADO = new ThreadLocal<>();
    private static final ThreadLocal<Matrix4f> MEIO = ThreadLocal.withInitial(Matrix4f::new);
    private static final Map<Integer, Fisico> FISICOS = new ConcurrentHashMap<>();
    private static final Map<SkinningData, Map<Integer, Matrix4f[]>> FORMAS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SkinningData, String[]> NOMES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<AnimationPlayer, AnimatedModel> MODELOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean ligado;
    private static volatile Consumer<String> diario;
    private static volatile Consumer<String> falhas;
    private static volatile Field roupaCadaver;
    private static volatile boolean falhaAvisada;
    private static int registrados;
    private static volatile double abertura = 1.0;
    private static volatile long versao;
    private static final ThreadLocal<Memoria> MEMORIA = ThreadLocal.withInitial(Memoria::new);
    private static volatile boolean contar;
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(11);
    private static final AtomicLong INESPERADAS = new AtomicLong();
    private static final Set<Integer> INESPERADAS_AVISADAS = ConcurrentHashMap.newKeySet();
    static final double TOLERANCIA_DA_RAIZ = 0.005;
    static final float BRACO_GRAUS_GORDO = 3f;
    static final float BRACO_GRAUS_FORTE = 3f;
    static final float BRACO_GRAUS_MISTO = 1.5f;
    static final float BRACO_GRAUS_TETO = 10f;
    static final float BRACO_CAIDO_INICIO = 0.5f;
    static final float BRACO_CAIDO_FIM = 0.9f;
    static final float BRACO_COTOVELO_INICIO = (float) StrictMath.cos(StrictMath.toRadians(50.0));
    static final float BRACO_COTOVELO_FIM = (float) StrictMath.cos(StrictMath.toRadians(100.0));
    static final float BRACO_QUADRIL_INICIO = (float) StrictMath.cos(StrictMath.toRadians(30.0));
    static final float BRACO_QUADRIL_FIM = (float) StrictMath.cos(StrictMath.toRadians(80.0));
    static final float BRACO_QUADRIL_APAGA = 1f;
    static final float BRACO_PROP_PERTO = 25f / 182f;
    private static final float BRACO_CORTE = 1e-4f;
    private static final float GRAU = (float) (StrictMath.PI / 180.0);
    private static final Map<SkinningData, Braco> BRACOS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean bracoLigado = true;
    private static volatile boolean rostoQuebrado;
    private static volatile boolean ossosQuebrados;
    private static volatile boolean clipesQuebrados;
    private static volatile boolean bocaQuebrada;
    static final float OMBRO_CM = 182f;
    static final float OMBRO_JUSTO = 0.05f / OMBRO_CM;
    static final float OMBRO_PADRAO_BRACO = 15.85f / OMBRO_CM;
    static final float OMBRO_PADRAO_ANTEBRACO = 24.945f / OMBRO_CM;
    static final float OMBRO_PADRAO_MAO = 24.945f / OMBRO_CM;
    static final float OMBRO_RETO_INICIO = 0.993f;
    static final float OMBRO_RETO_FIM = 1f;
    static final float OMBRO_DESVIO_INICIO = 5f / OMBRO_CM;
    static final float OMBRO_DESVIO_FIM = 6f / OMBRO_CM;
    static final float OMBRO_COLAPSO = 0.5f;
    static final float OMBRO_PLANO = 1e-6f;
    static final float OMBRO_NADA = -1f;
    private static final Map<SkinningData, Ombro> OMBROS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile boolean ombroLigado = true;
    private static volatile boolean ombroQuebrado;
    private static volatile float ombroDesvio;

    static {
        elenco(GORDO, MAGRO, FORTE, FRACO, CENTROS);
        elenco(GORDA, MAGRA, FORTE_MULHER, FRACA, CENTROS_MULHER);
    }

    private PedFisico() {
    }

    public record Fisico(double kg, double forca, float altura) {
    }

    static float escala(int semente, Fisico fisico) {
        float s = fisico.altura();
        return PedFaixa.mulher(semente) ? s * PedRegua.ALTURA_KATE : s;
    }

    private static final class Memoria {
        private long versao = -1L;
        private int semente;
        private Fisico fisico;
        private float graus;
        private SkinningData dados;
        private Matrix4f[] formas;
        private SkinningData dadosDoBraco;
        private Braco braco;
        private Matrix4f[] ossos = new Matrix4f[0];
        private final float[] pesos = new float[2];
        private SkinningData dadosDoOmbro;
        private Ombro ombro;
        private Matrix4f[] ossosDoOmbro = new Matrix4f[0];
        private final float[] fatores = new float[2];
    }

    private static Memoria lembrar(int semente) {
        Memoria m = MEMORIA.get();
        long atual = versao;
        if (m.versao != atual || m.semente != semente || m.fisico == null) {
            m.versao = atual;
            m.semente = semente;
            m.fisico = fisico(semente);
            m.graus = grausDoBraco(m.fisico);
            m.dados = null;
            m.formas = null;
        }
        return m;
    }

    private static Matrix4f[] formasLembradas(SkinningData dados, int semente) {
        Memoria m = lembrar(semente);
        if (m.dados != dados || m.formas == null) {
            m.formas = formas(dados, semente);
            m.dados = dados;
        }
        return m.formas;
    }

    private static void elenco(Map<String, float[]> gordo, Map<String, float[]> magro, Map<String, float[]> forte,
                               Map<String, float[]> fraco, Map<String, float[]> centros) {
        osso(gordo, "Bip01_Spine", 1.15f, 1.38f);
        osso(gordo, "Bip01_Pelvis", 1.0f, 1.15f);
        osso(gordo, "Bip01_Spine1", 1.0f, 1.05f);
        par(gordo, "Thigh", 1.04f, 1.04f);
        par(gordo, "UpperArm", 1.015f, 1.015f);
        osso(forte, "Bip01_Spine1", 1.0f, 1.03f);
        osso(forte, "Bip01_Neck", 1.05f, 1.05f);
        par(forte, "UpperArm", 1.10f, 1.10f);
        par(forte, "Forearm", 1.06f, 1.06f);
        par(forte, "Thigh", 1.07f, 1.07f);
        par(forte, "Calf", 1.06f, 1.06f);
        osso(magro, "Bip01_Spine", 0.96f, 0.90f);
        osso(magro, "Bip01_Pelvis", 1.0f, 0.95f);
        osso(magro, "Bip01_Neck", 0.95f, 0.95f);
        par(magro, "UpperArm", 0.93f, 0.93f);
        par(magro, "Forearm", 0.95f, 0.95f);
        par(magro, "Thigh", 0.92f, 0.92f);
        par(magro, "Calf", 0.95f, 0.95f);
        osso(fraco, "Bip01_Spine1", 1.0f, 0.98f);
        osso(fraco, "Bip01_Neck", 0.97f, 0.97f);
        par(fraco, "UpperArm", 0.95f, 0.95f);
        par(fraco, "Forearm", 0.97f, 0.97f);
        par(fraco, "Thigh", 0.96f, 0.96f);
        par(fraco, "Calf", 0.97f, 0.97f);
        centros.put("Bip01_Spine", new float[]{-0.0075f, 0f, 0f});
        centros.put("Bip01_Spine1", new float[]{-0.0785f, 0f, 0.275f});
        centros.put("Bip01_Pelvis", new float[]{-0.04f, 0f, 0f});
        centros.put("Bip01_L_UpperArm", new float[]{0f, -0.03f, 0f});
        centros.put("Bip01_R_UpperArm", new float[]{0f, 0.03f, 0f});
    }

    private static void osso(Map<String, float[]> ancora, String nome, float lado, float fundo) {
        ancora.put(nome, new float[]{lado, fundo});
    }

    private static void par(Map<String, float[]> ancora, String nome, float lado, float fundo) {
        osso(ancora, "Bip01_L_" + nome, lado, fundo);
        osso(ancora, "Bip01_R_" + nome, lado, fundo);
    }

    public static void ligar(boolean valor) {
        ligado = valor;
        versao++;
    }

    public static boolean ligado() {
        return ligado;
    }

    static long versao() {
        return versao;
    }

    static void avisar(Throwable erro) {
        avisarFalha(erro);
    }

    public static void diario(Consumer<String> destino) {
        diario = destino;
    }

    public static void falhas(Consumer<String> destino) {
        falhas = destino;
    }

    public static Matrix4f mul(Matrix4f encaixe, Matrix4f pose, Matrix4f destino, AnimationPlayer jogador, int osso) {
        try {
            pose = PedOssosDoRosto.coerente(jogador, osso, pose);
        } catch (Throwable erro) {
            avisarFalha(erro);
        }
        if (!ligado) {
            return Matrix4f.mul(encaixe, pose, destino);
        }
        try {
            Object dono = jogador.getIsoGameCharacter();
            boolean animado = dono == null;
            if (animado) {
                dono = donoSemPersonagem(jogador);
            }
            int semente = semente(dono);
            SkinningData dados = jogador.getSkinningData();
            if (semente == 0 || dados == null) {
                return Matrix4f.mul(encaixe, pose, destino);
            }
            if (contar && osso == 0) {
                CONTAGEM.incrementAndGet(animado ? 2 : dono instanceof IsoDeadBody ? 1 : 0);
                if (dono instanceof IsoPlayer) {
                    CONTAGEM.incrementAndGet(6);
                } else if (PedFaixa.mulher(semente)) {
                    CONTAGEM.incrementAndGet(7);
                }
            }
            Matrix4f[] formas = formasLembradas(dados, semente);
            Matrix4f forma = osso >= 0 && osso < formas.length ? formas[osso] : null;
            if (forma == null) {
                return Matrix4f.mul(encaixe, pose, destino);
            }
            Matrix4f meio = MEIO.get();
            Matrix4f.mul(encaixe, forma, meio);
            return Matrix4f.mul(meio, pose, destino);
        } catch (Throwable erro) {
            avisarFalha(erro);
            return Matrix4f.mul(encaixe, pose, destino);
        }
    }

    public static void clipe(AnimationPlayer jogador, AnimationClip clipe) {
        if (clipesQuebrados) {
            return;
        }
        try {
            PedOssosDoRosto.limpar(jogador, clipe);
        } catch (Throwable erro) {
            clipesQuebrados = true;
            avisarFalha(erro);
        }
    }

    static long inesperadas() {
        return INESPERADAS.get();
    }

    static double escalaDaRaiz(AnimationPlayer jogador) {
        if (jogador.getModelTransformsCount() <= 0) {
            return 1.0;
        }
        Matrix4f m = jogador.getModelTransformAt(0);
        return Math.sqrt(m.m00 * m.m00 + m.m01 * m.m01 + m.m02 * m.m02);
    }

    static void conferirRaiz(AnimationPlayer jogador, Object dono, int semente) {
        if (!(dono instanceof IsoPlayer jogadorDono)) {
            return;
        }
        double raiz = escalaDaRaiz(jogador);
        if (Math.abs(raiz - 1.0) <= TOLERANCIA_DA_RAIZ) {
            return;
        }
        long n = INESPERADAS.incrementAndGet();
        Consumer<String> destino = diario;
        if (destino == null || INESPERADAS_AVISADAS.size() >= LIMITE_DIARIO || !INESPERADAS_AVISADAS.add(semente)) {
            return;
        }
        Object estado = jogadorDono.getCurrentState();
        destino.accept(String.format(java.util.Locale.ROOT, "[SMB PED] escala inesperada antes da altura raiz=%.4f estado=%s faixas=%d total=%d",
                raiz, estado == null ? "-" : estado.getClass().getSimpleName(), jogador.getMultiTrack().getTrackCount(), n));
    }

    private static volatile boolean lembrarQuebrado;

    private static void lembrarRosto(AnimationPlayer jogador) {
        if (lembrarQuebrado) {
            return;
        }
        try {
            PedOssosDoRosto.lembrar(jogador);
        } catch (Throwable erro) {
            lembrarQuebrado = true;
            avisarFalha(erro);
        }
    }

    public static void crescer(AnimationPlayer jogador) {
        if (!ossosQuebrados) {
            try {
                PedOssosDoRosto.repousar(jogador);
            } catch (Throwable erro) {
                ossosQuebrados = true;
                avisarFalha(erro);
            }
        }
        if (!ligado) {
            lembrarRosto(jogador);
            return;
        }
        if (!rostoQuebrado) {
            try {
                PedRosto.posar(jogador);
            } catch (Throwable erro) {
                rostoQuebrado = true;
                avisarFalha(erro);
            }
        }
        if (!bocaQuebrada) {
            try {
                PedZumbiBoca.posar(jogador);
            } catch (Throwable erro) {
                bocaQuebrada = true;
                avisarFalha(erro);
            }
        }
        if (!ombroQuebrado) {
            try {
                ombroNoJogador(jogador);
            } catch (Throwable erro) {
                ombroQuebrado = true;
                avisarFalha(erro);
            }
        }
        lembrarRosto(jogador);
        try {
            Object dono = jogador.getIsoGameCharacter();
            if (dono == null) {
                dono = donoSemPersonagem(jogador);
            }
            int semente = semente(dono);
            if (semente == 0) {
                return;
            }
            conferirRaiz(jogador, dono, semente);
            Memoria memoria = lembrar(semente);
            float s = escala(semente, memoria.fisico);
            PedPrevia.aplicou(dono, semente, s);
            if (contar) {
                CONTAGEM.incrementAndGet(3);
            }
            if (deveAbrir(memoria.graus) && abrirNoJogador(jogador, memoria) && contar) {
                CONTAGEM.incrementAndGet(8);
            }
            if (s == 1f) {
                return;
            }
            int total = jogador.getModelTransformsCount();
            for (int i = 0; i < total; i++) {
                Matrix4f m = jogador.getModelTransformAt(i);
                m.m00 *= s;
                m.m01 *= s;
                m.m02 *= s;
                m.m03 *= s;
                m.m10 *= s;
                m.m11 *= s;
                m.m12 *= s;
                m.m13 *= s;
                m.m20 *= s;
                m.m21 *= s;
                m.m22 *= s;
                m.m23 *= s;
            }
        } catch (Throwable erro) {
            avisarFalha(erro);
        }
    }

    public static void ombro(boolean valor) {
        ombroLigado = valor;
    }

    public static boolean ombro() {
        return ombroLigado;
    }

    static void ombroNoJogador(AnimationPlayer jogador) {
        if (!ombroLigado || GameServer.server) {
            return;
        }
        SkinningData dados = jogador.getSkinningData();
        if (dados == null) {
            return;
        }
        Memoria m = MEMORIA.get();
        if (m.dadosDoOmbro != dados) {
            m.ombro = ombroDe(dados);
            m.dadosDoOmbro = dados;
        }
        Ombro o = m.ombro;
        if (o == null || o.maior >= jogador.getModelTransformsCount()) {
            return;
        }
        Matrix4f[] x = m.ossosDoOmbro;
        if (x.length <= o.maior) {
            x = new Matrix4f[o.maior + 1];
            m.ossosDoOmbro = x;
        }
        int[] usados = o.usados;
        for (int i = 0; i < usados.length; i++) {
            x[usados[i]] = jogador.getModelTransformAt(usados[i]);
        }
        ombroNasMatrizes(o, x, m.fatores);
    }

    static Ombro ombroDe(SkinningData dados) {
        Ombro o = OMBROS.get(dados);
        if (o == null) {
            o = Ombro.de(dados.boneIndices, dados.skeletonHierarchy, dados.boneOffset);
            OMBROS.put(dados, o);
        }
        return o.valido ? o : null;
    }

    static boolean ombroNasMatrizes(Ombro o, Matrix4f[] x, float[] fatores) {
        fatores[0] = OMBRO_NADA;
        fatores[1] = OMBRO_NADA;
        if (!ombroLigado || o == null || !o.valido) {
            return false;
        }
        boolean algum = false;
        for (int s = 0; s < 2; s++) {
            float w = corrigirLado(o, s, x[o.clavicula[s]], x[o.braco[s]], x[o.cotovelo[s]], x[o.mao[s]]);
            fatores[s] = w;
            if (w > 0f) {
                algum = true;
                if (contar) {
                    CONTAGEM.incrementAndGet(9);
                }
            }
        }
        return algum;
    }

    static float corrigirLado(Ombro o, int s, Matrix4f c, Matrix4f u, Matrix4f f, Matrix4f h) {
        double[] t = o.encaixe[s];
        double sx = c.m00 * t[0] + c.m01 * t[1] + c.m02 * t[2] + c.m03;
        double sy = c.m10 * t[0] + c.m11 * t[1] + c.m12 * t[2] + c.m13;
        double sz = c.m20 * t[0] + c.m21 * t[1] + c.m22 * t[2] + c.m23;
        double ux = u.m03;
        double uy = u.m13;
        double uz = u.m23;
        double fx = f.m03;
        double fy = f.m13;
        double fz = f.m23;
        double hx = h.m03;
        double hy = h.m13;
        double hz = h.m23;
        double dx = sx - ux;
        double dy = sy - uy;
        double dz = sz - uz;
        double desvio = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double a0 = Math.sqrt((fx - ux) * (fx - ux) + (fy - uy) * (fy - uy) + (fz - uz) * (fz - uz));
        double b0 = Math.sqrt((hx - fx) * (hx - fx) + (hy - fy) * (hy - fy) + (hz - fz) * (hz - fz));
        double aB = o.a[s];
        double bB = o.b[s];
        if (desvio < OMBRO_JUSTO && Math.abs(a0 - aB) < OMBRO_JUSTO && Math.abs(b0 - bB) < OMBRO_JUSTO) {
            return OMBRO_NADA;
        }
        if (a0 < OMBRO_COLAPSO * aB || b0 < OMBRO_COLAPSO * bB) {
            return OMBRO_NADA;
        }
        double l0 = Math.sqrt((hx - ux) * (hx - ux) + (hy - uy) * (hy - uy) + (hz - uz) * (hz - uz));
        double w = fator(l0 / (a0 + b0), desvio);
        if (contar) {
            ombroDesvio = (float) desvio;
        }
        boolean solto = w < 1.0;
        if (w <= 0.0) {
            if (contar) {
                CONTAGEM.incrementAndGet(10);
            }
            return 0f;
        }
        double px = ux + w * dx;
        double py = uy + w * dy;
        double pz = uz + w * dz;
        double a = a0 + w * (aB - a0);
        double b = b0 + w * (bB - b0);
        double lx = hx - px;
        double ly = hy - py;
        double lz = hz - pz;
        double l = Math.sqrt(lx * lx + ly * ly + lz * lz);
        double vx = lx / l;
        double vy = ly / l;
        double vz = lz / l;
        if (l > a + b) {
            double k = l / (a + b);
            a *= k;
            b *= k;
            solto = true;
        }
        double qx = vy * u.m21 - vz * u.m11;
        double qy = vz * u.m01 - vx * u.m21;
        double qz = vx * u.m11 - vy * u.m01;
        double nq = Math.sqrt(qx * qx + qy * qy + qz * qz);
        if (nq < OMBRO_PLANO) {
            return 0f;
        }
        qx /= nq;
        qy /= nq;
        qz /= nq;
        if (contar && solto) {
            CONTAGEM.incrementAndGet(10);
        }
        double x = (a * a - b * b + l * l) / (2.0 * l);
        double hh = Math.sqrt(Math.max(a * a - x * x, 0.0));
        double ex = px + vx * x + qx * hh;
        double ey = py + vy * x + qy * hh;
        double ez = pz + vz * x + qz * hh;
        girarPara(u, fx - ux, fy - uy, fz - uz, ex - px, ey - py, ez - pz);
        u.m03 = (float) px;
        u.m13 = (float) py;
        u.m23 = (float) pz;
        girarPara(f, hx - fx, hy - fy, hz - fz, hx - ex, hy - ey, hz - ez);
        f.m03 = (float) ex;
        f.m13 = (float) ey;
        f.m23 = (float) ez;
        return (float) w;
    }

    private static double suaveD(double t) {
        double v = t < 0.0 ? 0.0 : Math.min(t, 1.0);
        return v * v * (3.0 - 2.0 * v);
    }

    static double fator(double reto, double desvio) {
        return (1.0 - suaveD((reto - OMBRO_RETO_INICIO) / (OMBRO_RETO_FIM - OMBRO_RETO_INICIO)))
                * (1.0 - suaveD((desvio - OMBRO_DESVIO_INICIO) / (OMBRO_DESVIO_FIM - OMBRO_DESVIO_INICIO)));
    }

    static float fatorDoOmbro(float reto, float desvio) {
        return (float) fator(reto, desvio);
    }

    static void girarPara(Matrix4f x, double ax, double ay, double az, double bx, double by, double bz) {
        double na = Math.sqrt(ax * ax + ay * ay + az * az);
        double nb = Math.sqrt(bx * bx + by * by + bz * bz);
        ax /= na;
        ay /= na;
        az /= na;
        bx /= nb;
        by /= nb;
        bz /= nb;
        double kx = ay * bz - az * by;
        double ky = az * bx - ax * bz;
        double kz = ax * by - ay * bx;
        double sn = Math.sqrt(kx * kx + ky * ky + kz * kz);
        if (sn < 1e-7) {
            return;
        }
        kx /= sn;
        ky /= sn;
        kz /= sn;
        double cs = ax * bx + ay * by + az * bz;
        double c1 = 1.0 - cs;
        girar(x, (float) (c1 * kx * kx + cs), (float) (c1 * kx * ky - sn * kz), (float) (c1 * kx * kz + sn * ky),
                (float) (c1 * kx * ky + sn * kz), (float) (c1 * ky * ky + cs), (float) (c1 * ky * kz - sn * kx),
                (float) (c1 * kx * kz - sn * ky), (float) (c1 * ky * kz + sn * kx), (float) (c1 * kz * kz + cs), x.m03, x.m13, x.m23);
    }

    static final class Ombro {
        private static final String[] LADOS = {"Bip01_L_", "Bip01_R_"};
        final boolean valido;
        final String motivo;
        final int[] clavicula = new int[2];
        final int[] braco = new int[2];
        final int[] cotovelo = new int[2];
        final int[] mao = new int[2];
        final double[][] encaixe = new double[2][3];
        final double[] a = new double[2];
        final double[] b = new double[2];
        final int[] usados;
        final int maior;

        private Ombro(String motivo) {
            valido = false;
            this.motivo = motivo;
            usados = new int[0];
            maior = -1;
        }

        private Ombro(Map<String, Integer> indices, List<Integer> pais, List<Matrix4f> encaixes) {
            boolean igual = true;
            TreeSet<Integer> todos = new TreeSet<>();
            for (int s = 0; s < 2; s++) {
                clavicula[s] = indices.get(LADOS[s] + "Clavicle");
                braco[s] = indices.get(LADOS[s] + "UpperArm");
                cotovelo[s] = indices.get(LADOS[s] + "Forearm");
                mao[s] = indices.get(LADOS[s] + "Hand");
                if (pais.get(braco[s]) != clavicula[s] || pais.get(cotovelo[s]) != braco[s] || pais.get(mao[s]) != cotovelo[s]) {
                    throw new IllegalStateException("cadeia do braco fora do padrao");
                }
                Matrix4f ec = encaixes.get(clavicula[s]);
                Matrix4f eu = encaixes.get(braco[s]);
                Matrix4f ef = encaixes.get(cotovelo[s]);
                Matrix4f eh = encaixes.get(mao[s]);
                if (identidade(ec) || identidade(eu) || identidade(ef) || identidade(eh)) {
                    throw new IllegalStateException("osso do braco sem peso na malha");
                }
                double[] pc = posicao(ec);
                double[] pu = posicao(eu);
                double[] pf = posicao(ef);
                double[] ph = posicao(eh);
                local(ec, pu[0] - pc[0], pu[1] - pc[1], pu[2] - pc[2], encaixe[s]);
                double[] v = new double[3];
                local(eu, pf[0] - pu[0], pf[1] - pu[1], pf[2] - pu[2], v);
                a[s] = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
                local(ef, ph[0] - pf[0], ph[1] - pf[1], ph[2] - pf[2], v);
                b[s] = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
                double[] e = encaixe[s];
                double t = Math.sqrt(e[0] * e[0] + e[1] * e[1] + e[2] * e[2]);
                igual &= Math.abs(t - OMBRO_PADRAO_BRACO) < OMBRO_JUSTO && Math.abs(a[s] - OMBRO_PADRAO_ANTEBRACO) < OMBRO_JUSTO
                        && Math.abs(b[s] - OMBRO_PADRAO_MAO) < OMBRO_JUSTO;
                todos.add(clavicula[s]);
                todos.add(braco[s]);
                todos.add(cotovelo[s]);
                todos.add(mao[s]);
            }
            usados = new int[todos.size()];
            int k = 0;
            for (int i : todos) {
                usados[k++] = i;
            }
            maior = usados[usados.length - 1];
            valido = !igual;
            motivo = igual ? "repouso_igual_ao_do_clipe" : "ok";
        }

        static Ombro de(Map<String, Integer> indices, List<Integer> pais, List<Matrix4f> encaixes) {
            if (indices == null || !indices.containsKey("SMB_Mandibula")) {
                return new Ombro("sem_SMB_Mandibula");
            }
            try {
                return new Ombro(indices, pais, encaixes);
            } catch (RuntimeException erro) {
                return new Ombro("cadeia_invalida");
            }
        }

        private static boolean identidade(Matrix4f e) {
            return e.m00 == 1f && e.m11 == 1f && e.m22 == 1f && e.m01 == 0f && e.m02 == 0f && e.m10 == 0f && e.m12 == 0f
                    && e.m20 == 0f && e.m21 == 0f && e.m03 == 0f && e.m13 == 0f && e.m23 == 0f;
        }

        private static double[] posicao(Matrix4f e) {
            double c00 = (double) e.m11 * e.m22 - (double) e.m12 * e.m21;
            double c01 = (double) e.m02 * e.m21 - (double) e.m01 * e.m22;
            double c02 = (double) e.m01 * e.m12 - (double) e.m02 * e.m11;
            double c10 = (double) e.m12 * e.m20 - (double) e.m10 * e.m22;
            double c11 = (double) e.m00 * e.m22 - (double) e.m02 * e.m20;
            double c12 = (double) e.m02 * e.m10 - (double) e.m00 * e.m12;
            double c20 = (double) e.m10 * e.m21 - (double) e.m11 * e.m20;
            double c21 = (double) e.m01 * e.m20 - (double) e.m00 * e.m21;
            double c22 = (double) e.m00 * e.m11 - (double) e.m01 * e.m10;
            double det = e.m00 * c00 + e.m01 * c10 + e.m02 * c20;
            return new double[]{-(c00 * e.m03 + c01 * e.m13 + c02 * e.m23) / det, -(c10 * e.m03 + c11 * e.m13 + c12 * e.m23) / det,
                -(c20 * e.m03 + c21 * e.m13 + c22 * e.m23) / det};
        }

        private static void local(Matrix4f e, double x, double y, double z, double[] saida) {
            saida[0] = e.m00 * x + e.m01 * y + e.m02 * z;
            saida[1] = e.m10 * x + e.m11 * y + e.m12 * z;
            saida[2] = e.m20 * x + e.m21 * y + e.m22 * z;
        }
    }

    public static void braco(boolean valor) {
        bracoLigado = valor;
    }

    public static boolean braco() {
        return bracoLigado;
    }

    static boolean deveAbrir(float graus) {
        return graus > 0f && bracoLigado;
    }

    static float grausDoBraco(Fisico fisico) {
        float g = (float) limitar((fisico.kg() - KG_NORMAL) / (KG_GORDO - KG_NORMAL), 0.0, 1.0);
        float m = (float) limitar((fisico.forca() - FORCA_NORMAL) / 5.0, 0.0, 1.0);
        return Math.min(Math.max(BRACO_GRAUS_GORDO * g, BRACO_GRAUS_FORTE * m) + BRACO_GRAUS_MISTO * Math.min(g, m), BRACO_GRAUS_TETO);
    }

    private static boolean abrirNoJogador(AnimationPlayer jogador, Memoria m) {
        SkinningData dados = jogador.getSkinningData();
        if (dados == null) {
            return false;
        }
        if (m.dadosDoBraco != dados) {
            m.braco = bracoDe(dados);
            m.dadosDoBraco = dados;
        }
        Braco b = m.braco;
        if (b == null || b.maior >= jogador.getModelTransformsCount()) {
            return false;
        }
        Matrix4f[] o = m.ossos;
        if (o.length <= b.maior) {
            o = new Matrix4f[b.maior + 1];
            m.ossos = o;
        }
        int[] usados = b.usados;
        for (int i = 0; i < usados.length; i++) {
            o[usados[i]] = jogador.getModelTransformAt(usados[i]);
        }
        return abrirBraco(b, o, m.graus, m.pesos);
    }

    static Braco bracoDe(SkinningData dados) {
        Braco b = BRACOS.get(dados);
        if (b == null) {
            b = Braco.de(dados.boneIndices, dados.skeletonHierarchy, dados.boneOffset);
            BRACOS.put(dados, b);
        }
        return b.valido ? b : null;
    }

    static final class Braco {
        private static final String[] LADOS = {"Bip01_L_", "Bip01_R_"};
        private static final float[] FRENTE = {0f, 0f, -1f};
        private static final float[] BAIXO = {0f, -1f, 0f};
        final boolean valido;
        final int tronco;
        final int bacia;
        final int[] ombro = new int[2];
        final int[] cotovelo = new int[2];
        final int[] mao = new int[2];
        final int[] coxa = new int[2];
        final int[][] ramo = new int[2][];
        final int[] props;
        final int[] usados;
        final int maior;
        final float[] frente = new float[3];
        final float[] baixo = new float[3];
        final float[] frenteBacia = new float[3];
        final float[][] dirBraco = new float[2][3];
        final float[][] dirAnte = new float[2][3];
        final float[][] dirCoxa = new float[2][3];
        final float[][] coxaNaBacia = new float[2][3];
        final float[] sinal = new float[2];

        private Braco() {
            valido = false;
            tronco = -1;
            bacia = -1;
            props = new int[0];
            usados = new int[0];
            maior = -1;
        }

        private Braco(Map<String, Integer> indices, List<Integer> pais, List<Matrix4f> encaixes) {
            tronco = indices.get("Bip01_Spine1");
            bacia = indices.get("Bip01_Pelvis");
            String[] nomes = new String[pais.size()];
            for (Map.Entry<String, Integer> entrada : indices.entrySet()) {
                int i = entrada.getValue();
                if (i >= 0 && i < nomes.length) {
                    nomes[i] = entrada.getKey();
                }
            }
            int[] calf = new int[2];
            for (int s = 0; s < 2; s++) {
                ombro[s] = indices.get(LADOS[s] + "UpperArm");
                cotovelo[s] = indices.get(LADOS[s] + "Forearm");
                mao[s] = indices.get(LADOS[s] + "Hand");
                coxa[s] = indices.get(LADOS[s] + "Thigh");
                calf[s] = indices.get(LADOS[s] + "Calf");
                ramo[s] = ramo(pais, nomes, ombro[s]);
            }
            int[] achados = new int[2];
            int quantos = 0;
            for (String nome : new String[]{"Bip01_Prop1", "Bip01_Prop2"}) {
                Integer i = indices.get(nome);
                if (i != null && i >= 0 && i < encaixes.size()) {
                    achados[quantos++] = i;
                }
            }
            props = java.util.Arrays.copyOf(achados, quantos);
            TreeSet<Integer> todos = new TreeSet<>();
            todos.add(tronco);
            todos.add(bacia);
            for (int s = 0; s < 2; s++) {
                todos.add(coxa[s]);
                todos.add(mao[s]);
                for (int i : ramo[s]) {
                    todos.add(i);
                }
            }
            for (int i : props) {
                todos.add(i);
            }
            usados = new int[todos.size()];
            int k = 0;
            for (int i : todos) {
                usados[k++] = i;
            }
            maior = usados[usados.length - 1];
            float[][] mundo = new float[encaixes.size()][];
            local(encaixes.get(tronco), FRENTE, frente);
            local(encaixes.get(tronco), BAIXO, baixo);
            local(encaixes.get(bacia), FRENTE, frenteBacia);
            float[] d = new float[3];
            float[] lateral = {FRENTE[1] * BAIXO[2] - FRENTE[2] * BAIXO[1], FRENTE[2] * BAIXO[0] - FRENTE[0] * BAIXO[2],
                FRENTE[0] * BAIXO[1] - FRENTE[1] * BAIXO[0]};
            for (int s = 0; s < 2; s++) {
                direcao(encaixes, mundo, ombro[s], cotovelo[s], d);
                local(encaixes.get(ombro[s]), d, dirBraco[s]);
                direcao(encaixes, mundo, cotovelo[s], mao[s], d);
                local(encaixes.get(cotovelo[s]), d, dirAnte[s]);
                direcao(encaixes, mundo, coxa[s], calf[s], d);
                local(encaixes.get(coxa[s]), d, dirCoxa[s]);
                local(encaixes.get(bacia), d, coxaNaBacia[s]);
                float[] o = posicao(encaixes, mundo, ombro[s]);
                float[] t = posicao(encaixes, mundo, tronco);
                float lado = lateral[0] * (o[0] - t[0]) + lateral[1] * (o[1] - t[1]) + lateral[2] * (o[2] - t[2]);
                sinal[s] = Math.signum(lado);
            }
            valido = sinal[0] != 0f && sinal[1] != 0f && sinal[0] != sinal[1];
        }

        static Braco de(Map<String, Integer> indices, List<Integer> pais, List<Matrix4f> encaixes) {
            try {
                return new Braco(indices, pais, encaixes);
            } catch (RuntimeException erro) {
                return new Braco();
            }
        }

        private static int[] ramo(List<Integer> pais, String[] nomes, int raiz) {
            java.util.ArrayList<Integer> fila = new java.util.ArrayList<>();
            fila.add(raiz);
            for (int k = 0; k < fila.size(); k++) {
                int pai = fila.get(k);
                for (int i = 0; i < pais.size(); i++) {
                    if (pais.get(i) == pai && i != pai) {
                        fila.add(i);
                    }
                }
            }
            fila.removeIf(i -> nomes[i] != null && nomes[i].endsWith("Nub"));
            int[] saida = new int[fila.size()];
            for (int k = 0; k < saida.length; k++) {
                saida[k] = fila.get(k);
            }
            return saida;
        }

        private static float[] posicao(List<Matrix4f> encaixes, float[][] mundo, int osso) {
            if (mundo[osso] == null) {
                Matrix4f inversa = Matrix4f.invert(encaixes.get(osso), new Matrix4f());
                mundo[osso] = new float[]{inversa.m03, inversa.m13, inversa.m23};
            }
            return mundo[osso];
        }

        private static void direcao(List<Matrix4f> encaixes, float[][] mundo, int de, int para, float[] saida) {
            float[] a = posicao(encaixes, mundo, de);
            float[] b = posicao(encaixes, mundo, para);
            saida[0] = b[0] - a[0];
            saida[1] = b[1] - a[1];
            saida[2] = b[2] - a[2];
        }

        private static void local(Matrix4f e, float[] v, float[] saida) {
            float x = e.m00 * v[0] + e.m01 * v[1] + e.m02 * v[2];
            float y = e.m10 * v[0] + e.m11 * v[1] + e.m12 * v[2];
            float z = e.m20 * v[0] + e.m21 * v[1] + e.m22 * v[2];
            float n = (float) Math.sqrt(x * x + y * y + z * z);
            saida[0] = x / n;
            saida[1] = y / n;
            saida[2] = z / n;
        }
    }

    static boolean abrirBraco(Braco b, Matrix4f[] o, float graus, float[] pesos) {
        pesos[0] = 0f;
        pesos[1] = 0f;
        if (graus <= 0f) {
            return false;
        }
        Matrix4f t = o[b.tronco];
        float[] v = b.baixo;
        float bx = t.m00 * v[0] + t.m01 * v[1] + t.m02 * v[2];
        float by = t.m10 * v[0] + t.m11 * v[1] + t.m12 * v[2];
        float bz = t.m20 * v[0] + t.m21 * v[1] + t.m22 * v[2];
        boolean algum = false;
        for (int s = 0; s < 2; s++) {
            Matrix4f u = o[b.ombro[s]];
            v = b.dirBraco[s];
            float dx = u.m00 * v[0] + u.m01 * v[1] + u.m02 * v[2];
            float dy = u.m10 * v[0] + u.m11 * v[1] + u.m12 * v[2];
            float dz = u.m20 * v[0] + u.m21 * v[1] + u.m22 * v[2];
            float p = suave((dx * bx + dy * by + dz * bz - BRACO_CAIDO_INICIO) / (BRACO_CAIDO_FIM - BRACO_CAIDO_INICIO));
            if (p <= 0f) {
                continue;
            }
            Matrix4f a = o[b.cotovelo[s]];
            v = b.dirAnte[s];
            float ex = a.m00 * v[0] + a.m01 * v[1] + a.m02 * v[2];
            float ey = a.m10 * v[0] + a.m11 * v[1] + a.m12 * v[2];
            float ez = a.m20 * v[0] + a.m21 * v[1] + a.m22 * v[2];
            p *= 1f - suave((BRACO_COTOVELO_INICIO - (dx * ex + dy * ey + dz * ez)) / (BRACO_COTOVELO_INICIO - BRACO_COTOVELO_FIM));
            pesos[s] = p;
            algum |= p > 0f;
        }
        if (!algum) {
            return false;
        }
        float menos = 1f - BRACO_QUADRIL_APAGA * 0.5f * (flexao(b, o, 0) + flexao(b, o, 1));
        pesos[0] *= menos;
        pesos[1] *= menos;
        if (pesos[0] <= BRACO_CORTE && pesos[1] <= BRACO_CORTE) {
            return false;
        }
        v = b.frente;
        float fx = t.m00 * v[0] + t.m01 * v[1] + t.m02 * v[2];
        float fy = t.m10 * v[0] + t.m11 * v[1] + t.m12 * v[2];
        float fz = t.m20 * v[0] + t.m21 * v[1] + t.m22 * v[2];
        float n = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        fx /= n;
        fy /= n;
        fz /= n;
        int[] props = b.props;
        int ladoProp0 = props.length > 0 ? ladoDoProp(b, o, props[0]) : -1;
        int ladoProp1 = props.length > 1 ? ladoDoProp(b, o, props[1]) : -1;
        for (int s = 0; s < 2; s++) {
            if (pesos[s] <= BRACO_CORTE) {
                continue;
            }
            float ang = b.sinal[s] * graus * pesos[s] * GRAU;
            float a2 = ang * ang;
            float sn = ang * (1f - a2 / 6f * (1f - a2 / 20f));
            float cs = 1f - a2 / 2f * (1f - a2 / 12f);
            float c1 = 1f - cs;
            float r00 = c1 * fx * fx + cs;
            float r01 = c1 * fx * fy - sn * fz;
            float r02 = c1 * fx * fz + sn * fy;
            float r10 = c1 * fx * fy + sn * fz;
            float r11 = c1 * fy * fy + cs;
            float r12 = c1 * fy * fz - sn * fx;
            float r20 = c1 * fx * fz - sn * fy;
            float r21 = c1 * fy * fz + sn * fx;
            float r22 = c1 * fz * fz + cs;
            Matrix4f u = o[b.ombro[s]];
            float px = u.m03;
            float py = u.m13;
            float pz = u.m23;
            int[] ramo = b.ramo[s];
            for (int k = 0; k < ramo.length; k++) {
                girar(o[ramo[k]], r00, r01, r02, r10, r11, r12, r20, r21, r22, px, py, pz);
            }
            if (ladoProp0 == s) {
                girar(o[props[0]], r00, r01, r02, r10, r11, r12, r20, r21, r22, px, py, pz);
            }
            if (ladoProp1 == s) {
                girar(o[props[1]], r00, r01, r02, r10, r11, r12, r20, r21, r22, px, py, pz);
            }
        }
        return true;
    }

    private static int ladoDoProp(Braco b, Matrix4f[] o, int prop) {
        Matrix4f p = o[prop];
        int lado = -1;
        float perto = BRACO_PROP_PERTO * BRACO_PROP_PERTO;
        for (int s = 0; s < 2; s++) {
            Matrix4f h = o[b.mao[s]];
            float x = p.m03 - h.m03;
            float y = p.m13 - h.m13;
            float z = p.m23 - h.m23;
            float d = x * x + y * y + z * z;
            if (d < perto) {
                perto = d;
                lado = s;
            }
        }
        return lado;
    }

    private static float flexao(Braco b, Matrix4f[] o, int s) {
        Matrix4f p = o[b.bacia];
        Matrix4f c = o[b.coxa[s]];
        float[] v = b.dirCoxa[s];
        float dx = c.m00 * v[0] + c.m01 * v[1] + c.m02 * v[2];
        float dy = c.m10 * v[0] + c.m11 * v[1] + c.m12 * v[2];
        float dz = c.m20 * v[0] + c.m21 * v[1] + c.m22 * v[2];
        v = b.frenteBacia;
        float fx = p.m00 * v[0] + p.m01 * v[1] + p.m02 * v[2];
        float fy = p.m10 * v[0] + p.m11 * v[1] + p.m12 * v[2];
        float fz = p.m20 * v[0] + p.m21 * v[1] + p.m22 * v[2];
        if (dx * fx + dy * fy + dz * fz < 0f) {
            return 0f;
        }
        v = b.coxaNaBacia[s];
        float qx = p.m00 * v[0] + p.m01 * v[1] + p.m02 * v[2];
        float qy = p.m10 * v[0] + p.m11 * v[1] + p.m12 * v[2];
        float qz = p.m20 * v[0] + p.m21 * v[1] + p.m22 * v[2];
        return suave((BRACO_QUADRIL_INICIO - (dx * qx + dy * qy + dz * qz)) / (BRACO_QUADRIL_INICIO - BRACO_QUADRIL_FIM));
    }

    private static void girar(Matrix4f x, float r00, float r01, float r02, float r10, float r11, float r12, float r20, float r21,
                              float r22, float px, float py, float pz) {
        float a = x.m00;
        float b = x.m10;
        float c = x.m20;
        x.m00 = r00 * a + r01 * b + r02 * c;
        x.m10 = r10 * a + r11 * b + r12 * c;
        x.m20 = r20 * a + r21 * b + r22 * c;
        a = x.m01;
        b = x.m11;
        c = x.m21;
        x.m01 = r00 * a + r01 * b + r02 * c;
        x.m11 = r10 * a + r11 * b + r12 * c;
        x.m21 = r20 * a + r21 * b + r22 * c;
        a = x.m02;
        b = x.m12;
        c = x.m22;
        x.m02 = r00 * a + r01 * b + r02 * c;
        x.m12 = r10 * a + r11 * b + r12 * c;
        x.m22 = r20 * a + r21 * b + r22 * c;
        a = x.m03 - px;
        b = x.m13 - py;
        c = x.m23 - pz;
        x.m03 = r00 * a + r01 * b + r02 * c + px;
        x.m13 = r10 * a + r11 * b + r12 * c + py;
        x.m23 = r20 * a + r21 * b + r22 * c + pz;
    }

    private static float suave(float t) {
        float u = t < 0f ? 0f : Math.min(t, 1f);
        return u * u * (3f - 2f * u);
    }

    public static int ossosDoTiro(int ossosDoCorpo) {
        return Math.min(ossosDoCorpo, SkeletonBone.count());
    }

    public static float metroDoTiro(Object personagem) {
        if (contar) {
            CONTAGEM.incrementAndGet(5);
        }
        if (!ligado) {
            return METRO_DO_TIRO;
        }
        try {
            int semente = semente(personagem);
            if (semente == 0) {
                return METRO_DO_TIRO;
            }
            if (contar) {
                CONTAGEM.incrementAndGet(4);
            }
            return METRO_DO_TIRO * escala(semente, lembrar(semente).fisico);
        } catch (Throwable erro) {
            avisarFalha(erro);
            return METRO_DO_TIRO;
        }
    }

    public static void entrar(Object modelo) {
        try {
            DONO_ANIMADO.set(modelo instanceof AnimatedModel animado ? donoDoModelo(animado) : null);
        } catch (Throwable erro) {
            DONO_ANIMADO.remove();
            avisarFalha(erro);
        }
        if (ligado && modelo instanceof AnimatedModel animado && PedPrevia.tem(animado)) {
            PedPrevia.desenhou(animado);
            PedPreviaRoupa.vestir(animado);
            PedPreviaRoupa.alinhar(animado);
            PedNiveis.previa();
        }
    }

    public static void sair() {
        DONO_ANIMADO.remove();
    }

    public static void vincular(Object modelo, AnimationPlayer jogador) {
        if (jogador != null && modelo instanceof AnimatedModel animado) {
            MODELOS.put(jogador, animado);
        }
    }

    public static void soltar(AnimationPlayer jogador) {
        MODELOS.remove(jogador);
    }

    static Object dono(AnimationPlayer jogador) {
        Object dono = jogador.getIsoGameCharacter();
        return dono != null ? dono : donoSemPersonagem(jogador);
    }

    private static Object donoSemPersonagem(AnimationPlayer jogador) {
        AnimatedModel animado = MODELOS.get(jogador);
        if (animado != null) {
            return donoDoModelo(animado);
        }
        return DONO_ANIMADO.get();
    }

    private static Object donoDoModelo(AnimatedModel animado) {
        Object agarravel = animado.getGrappleable();
        if (agarravel != null) {
            return agarravel;
        }
        Object personagem = animado.getCharacter();
        return personagem != null ? personagem : PedPrevia.dono(animado);
    }

    public static int semente(Object dono) throws ReflectiveOperationException {
        if (dono instanceof IsoZombie zumbi) {
            if (zumbi.isSkeleton()) {
                return 0;
            }
            int semente = limpar(zumbi.getPersistentOutfitID());
            if (semente == 0 && zumbi.isReanimatedPlayer()) {
                return PedZumbiVisual.semente(zumbi.getHumanVisual(), zumbi.isFemale());
            }
            return semente;
        }
        if (dono instanceof IsoPlayer jogador) {
            return PedJogadores.ficha(jogador);
        }
        if (dono instanceof IsoDeadBody cadaver) {
            if (!cadaver.isZombie() || cadaver.isSkeleton()) {
                return 0;
            }
            return limpar(roupaDoCadaver(cadaver));
        }
        if (dono instanceof AnimatedModel animado) {
            return PedPrevia.semente(animado);
        }
        if (dono instanceof SurvivorDesc desc) {
            return PedPrevia.semente(desc);
        }
        return 0;
    }

    static int limpar(int roupa) {
        if (roupa == 0 || PedFaixa.explicita(roupa)) {
            return 0;
        }
        return roupa & ~BIT_SEM_CHAPEU;
    }

    static int limparOuFicha(Integer valor) {
        if (valor == null) {
            return 0;
        }
        return PedFaixa.explicita(valor) ? valor : limpar(valor);
    }

    public static PedFaixa.Faixa faixa(Object dono) {
        try {
            return faixaDaSemente(semente(dono));
        } catch (ReflectiveOperationException | RuntimeException erro) {
            avisarFalha(erro);
            return null;
        }
    }

    public static PedFaixa.Faixa faixaDaSemente(int semente) {
        if (semente == 0) {
            return null;
        }
        if (PedFaixa.explicita(semente)) {
            return PedFaixa.daFicha(semente);
        }
        Fisico fisico = fisico(semente);
        return PedFaixa.doSorteio(fisico.kg(), fisico.forca(), fisico.altura(), PedFaixa.mulher(semente));
    }

    private static int roupaDoCadaver(IsoDeadBody cadaver) throws ReflectiveOperationException {
        Field campo = roupaCadaver;
        if (campo == null) {
            campo = IsoDeadBody.class.getDeclaredField("persistentOutfitId");
            campo.setAccessible(true);
            roupaCadaver = campo;
        }
        return campo.getInt(cadaver);
    }

    public static Fisico fisico(int semente) {
        Fisico fisico = FISICOS.get(semente);
        if (fisico == null) {
            if (FISICOS.size() > LIMITE_FISICOS) {
                FISICOS.clear();
            }
            fisico = PedFaixa.explicita(semente)
                    ? new Fisico(PedFaixa.kg(semente), PedFaixa.forca(semente), PedFaixa.altura(semente))
                    : sortear(semente);
            if (FISICOS.putIfAbsent(semente, fisico) == null) {
                registrar(semente, fisico);
            }
        }
        return fisico;
    }

    static Fisico sortear(int semente) {
        long[] estado = {semente * PASSO ^ SAL};
        double a = abertura;
        double kg = limitar(KG_MEDIANA * StrictMath.exp(KG_SIGMA * a * normal(estado)), KG_MIN, KG_MAX);
        double forca = limitar(FORCA_NORMAL + FORCA_DESVIO * a * normal(estado), 0.0, 10.0);
        double b = PedRegua.ALTURA_ZUMBI_ABRE ? a : 1.0;
        double alturaMin = 1.0 - (1.0 - PedRegua.ALTURA_ZUMBI_MIN) * b;
        double alturaMax = 1.0 + (PedRegua.ALTURA_ZUMBI_MAX - 1.0) * b;
        float altura = (float) limitar(1.0 + PedRegua.ALTURA_ZUMBI_DESVIO * b * normal(estado), alturaMin, alturaMax);
        return new Fisico(kg, forca, altura);
    }

    private static double uniforme(long[] estado) {
        estado[0] += PASSO;
        long z = estado[0];
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return ((z >>> 11) + 0.5) * 0x1.0p-53;
    }

    private static double normal(long[] estado) {
        double u1 = uniforme(estado);
        double u2 = uniforme(estado);
        return StrictMath.sqrt(-2.0 * StrictMath.log(u1)) * StrictMath.cos(2.0 * StrictMath.PI * u2);
    }

    private static double limitar(double valor, double minimo, double maximo) {
        return Math.min(Math.max(valor, minimo), maximo);
    }

    private static Matrix4f[] formas(SkinningData dados, int semente) {
        Map<Integer, Matrix4f[]> porSemente = FORMAS.computeIfAbsent(dados, chave -> new ConcurrentHashMap<>());
        Matrix4f[] formas = porSemente.get(semente);
        if (formas == null) {
            if (porSemente.size() > LIMITE_FORMAS) {
                porSemente.clear();
            }
            formas = montar(nomes(dados), fisico(semente), PedFaixa.mulher(semente));
            porSemente.put(semente, formas);
        }
        return formas;
    }

    private static String[] nomes(SkinningData dados) {
        return NOMES.computeIfAbsent(dados, chave -> {
            int maior = -1;
            for (Integer indice : chave.boneIndices.values()) {
                maior = Math.max(maior, indice);
            }
            String[] nomes = new String[maior + 1];
            for (Map.Entry<String, Integer> entrada : chave.boneIndices.entrySet()) {
                nomes[entrada.getValue()] = entrada.getKey();
            }
            return nomes;
        });
    }

    static Matrix4f[] montar(String[] nomes, Fisico fisico, boolean mulher) {
        Matrix4f[] formas = new Matrix4f[nomes.length];
        for (int i = 0; i < nomes.length; i++) {
            float[] f = nomes[i] == null ? null : fatores(nomes[i], fisico.kg(), fisico.forca(), mulher);
            if (f == null || (f[0] == 1f && f[1] == 1f)) {
                continue;
            }
            Matrix4f forma = new Matrix4f();
            forma.m11 = f[0];
            forma.m13 = (1f - f[0]) * f[3];
            forma.m22 = f[1];
            forma.m23 = (1f - f[1]) * f[2];
            forma.m20 = (1f - f[1]) * f[4];
            formas[i] = forma;
        }
        return formas;
    }

    static float[][] ancorasDoHomem(String osso) {
        return new float[][]{GORDO.get(osso), MAGRO.get(osso), FORTE.get(osso), FRACO.get(osso), CENTROS.get(osso)};
    }

    static float[] fatores(String osso, double kg, double forca, boolean mulher) {
        double[] peso = escalaDoPeso(osso, kg, mulher);
        double[] musculo = escalaDaForca(osso, forca, mulher);
        if (peso == null && musculo == null) {
            return null;
        }
        double sy = (peso == null ? 1.0 : peso[0]) * (musculo == null ? 1.0 : musculo[0]);
        double sz = (peso == null ? 1.0 : peso[1]) * (musculo == null ? 1.0 : musculo[1]);
        float[] centro = (mulher ? CENTROS_MULHER : CENTROS).getOrDefault(osso, SEM_CENTRO);
        return new float[]{(float) limitar(sy, PISO, TETO), (float) limitar(sz, PISO, TETO), centro[0], centro[1],
                centro[2]};
    }

    private static double[] escalaDoPeso(String osso, double kg, boolean mulher) {
        float[] ancora;
        double t;
        if (kg >= KG_NORMAL) {
            ancora = (mulher ? GORDA : GORDO).get(osso);
            t = Math.min((kg - KG_NORMAL) / (KG_GORDO - KG_NORMAL), 1.0);
        } else {
            ancora = (mulher ? MAGRA : MAGRO).get(osso);
            t = Math.min((KG_NORMAL - kg) / (KG_NORMAL - KG_MAGRO), 1.0);
        }
        return ancora == null ? null : new double[]{StrictMath.pow(ancora[0], t), StrictMath.pow(ancora[1], t)};
    }

    private static double[] escalaDaForca(String osso, double forca, boolean mulher) {
        double t = (forca - FORCA_NORMAL) / 5.0;
        float[] ancora = t >= 0.0 ? (mulher ? FORTE_MULHER : FORTE).get(osso) : (mulher ? FRACA : FRACO).get(osso);
        t = Math.min(Math.abs(t), 1.0);
        return ancora == null ? null : new double[]{StrictMath.pow(ancora[0], t), StrictMath.pow(ancora[1], t)};
    }

    public static void abrir(double valor) {
        abertura = valor;
        FISICOS.clear();
        FORMAS.clear();
        versao++;
    }

    public static void contar(boolean valor) {
        contar = valor;
    }

    public static String contagem() {
        return "vivo=" + CONTAGEM.get(0) + " cadaver=" + CONTAGEM.get(1) + " animado=" + CONTAGEM.get(2) + " esqueleto="
                + CONTAGEM.get(3) + " tiro=" + CONTAGEM.get(4) + " tiro_chamado=" + CONTAGEM.get(5) + " jogador="
                + CONTAGEM.get(6) + " zumbi_mulher=" + CONTAGEM.get(7) + " braco=" + CONTAGEM.get(8) + " ombro=" + CONTAGEM.get(9)
                + " ombro_solto=" + CONTAGEM.get(10) + String.format(java.util.Locale.ROOT, " ombro_desvio_cm=%.2f", ombroDesvio * OMBRO_CM)
                + " escala_inesperada=" + INESPERADAS.get();
    }

    static String[] ossosComAncora() {
        TreeSet<String> ossos = new TreeSet<>();
        for (Map<String, float[]> ancora : List.of(GORDO, MAGRO, FORTE, FRACO, GORDA, MAGRA, FORTE_MULHER, FRACA)) {
            ossos.addAll(ancora.keySet());
        }
        return ossos.toArray(new String[0]);
    }

    public static String assinatura(int semente) {
        if (semente == 0) {
            return "";
        }
        Fisico fisico = fisico(semente);
        CRC32 soma = new CRC32();
        ByteBuffer bytes = ByteBuffer.allocate(4);
        for (Matrix4f forma : montar(ossosComAncora(), fisico, PedFaixa.mulher(semente))) {
            float[] campos = forma == null ? SEM_CENTRO : new float[]{forma.m11, forma.m13, forma.m22, forma.m23, forma.m20};
            for (float campo : campos) {
                soma.update(bytes.putInt(0, Float.floatToIntBits(campo)).array());
            }
        }
        soma.update(bytes.putInt(0, Float.floatToIntBits(fisico.altura())).array());
        return String.format(java.util.Locale.ROOT, "%08x", soma.getValue());
    }

    public static String descrever(int semente) {
        Fisico f = fisico(semente);
        return String.format(java.util.Locale.ROOT, "semente=%d kg=%.1f forca=%.1f altura=%.3f", semente, f.kg(),
                f.forca(), f.altura());
    }

    private static void registrar(int semente, Fisico fisico) {
        Consumer<String> destino = diario;
        if (destino == null) {
            return;
        }
        synchronized (PedFisico.class) {
            if (registrados >= LIMITE_DIARIO) {
                return;
            }
            registrados++;
        }
        destino.accept(String.format(java.util.Locale.ROOT, "[SMB PED] fisico semente=%d kg=%.1f forca=%.1f altura=%.3f",
                semente, fisico.kg(), fisico.forca(), fisico.altura()));
    }

    private static void avisarFalha(Throwable erro) {
        if (falhaAvisada) {
            return;
        }
        falhaAvisada = true;
        Consumer<String> destino = falhas;
        if (destino != null) {
            destino.accept(erro.getClass().getName() + ": " + erro.getMessage());
        }
    }
}
