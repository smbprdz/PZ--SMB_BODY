package com.simbaproduz.ped;

import com.simbaproduz.comum.CamadasDaPeleV1;
import com.simbaproduz.ped.runtime.PedBarba;
import com.simbaproduz.ped.runtime.PedCabecaPrimeiraPessoa;
import com.simbaproduz.ped.runtime.PedCorpoBase;
import com.simbaproduz.ped.runtime.PedFalaGancho;
import com.simbaproduz.ped.runtime.PedFisico;
import com.simbaproduz.ped.runtime.PedNiveis;
import com.simbaproduz.ped.runtime.PedPintura;
import com.simbaproduz.ped.runtime.PedRostoNaPlaca;
import com.simbaproduz.ped.runtime.PedRostoTextura;
import com.simbaproduz.ped.runtime.PedRoupaCobertura;
import com.simbaproduz.ped.runtime.PedRoupaEspera;
import com.simbaproduz.ped.runtime.PedRoupaGancho;
import com.simbaproduz.ped.runtime.PedRoupaMascara;
import com.simbaproduz.ped.runtime.PedZumbiVisual;
import fmod.FMODSoundData;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Vector3f;
import zombie.characterTextures.CharacterSmartTexture;
import zombie.characters.IsoGameCharacter;
import zombie.characters.IsoPlayer;
import zombie.core.physics.BallisticsTarget;
import zombie.core.raknet.VoiceManagerData;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.AnimationPlayer;
import zombie.core.skinnedmodel.model.CharacterMask;
import zombie.core.skinnedmodel.model.Model;
import zombie.core.skinnedmodel.model.ModelInstance;
import zombie.core.skinnedmodel.model.ModelInstanceTextureCreator;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.SkeletonBone;
import zombie.core.skinnedmodel.model.SkinningBone;
import zombie.core.skinnedmodel.model.SkinningBoneHierarchy;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.visual.HumanVisual;
import zombie.iso.IsoCamera;

public final class PedEncaixe {
    static final int PRIORIDADE_DO_CORPO = 100;
    static final int QUADROS_PARA_CONFERIR = 600;
    static final float METRO_DO_JOGO = 1.5f;

    static final int PELE = 0;
    static final int MATRIZ = 1;
    static final int ESQUELETO = 2;
    static final int COMPARTILHADO = 3;
    static final int SOLTURA = 4;
    static final int CLIPE = 5;
    static final int PREVIA = 6;
    static final int VINCULO = 7;
    static final int DADOS_DO_MODELO = 8;
    static final int TIRO = 9;
    static final int OSSOS_DO_TIRO = 10;
    static final int CRIACAO = 11;
    static final int CORPO_BASE = 12;
    static final int CORPO = 13;
    static final int QUADRO = 14;
    static final int ROUPA = 15;
    static final int VISUAL_MODELO = 16;
    static final int VISUAL_NORMALIZADO = 17;
    static final int CRIADOR_HUMANO = 18;
    static final int CRIADOR_ANIMAL = 19;
    static final int MASCARA = 20;
    static final int COMPOSICAO = 21;
    static final int PELE_BASE = 22;
    static final int CAMADA = 23;
    static final int DESENHO = 24;
    static final int ROSTO = 25;
    static final int CALCULO = 26;
    static final int NOME_DA_MALHA = 27;
    static final int CARGA = 28;
    static final int VOZ = 29;
    static final int MICROFONE = 30;
    static final int ENVIO = 31;
    static final int RECEBIDO = 32;
    static final int PUXADA = 33;
    static final int CABECA = 34;
    static final int PLACA = 35;
    static final int FALHAS = 36;
    static final String[] NOMES = {"pele", "matriz", "esqueleto", "compartilhado", "soltura", "clipe", "previa", "vinculo",
        "dadosDoModelo", "tiro", "ossosDoTiro", "criacao", "corpoBase", "corpo", "quadro", "roupa", "visualModelo",
        "visualNormalizado", "criadorHumano", "criadorAnimal", "mascara", "composicao", "peleBase", "camada", "desenho",
        "rosto", "calculo", "nomeDaMalha", "carga", "voz", "microfone", "envio", "recebido", "puxada", "cabeca", "placa",
        "falhas"};
    static final int[] EXIGIDOS_CLIENTE = {PELE, MATRIZ, ESQUELETO, CLIPE, CRIACAO, CORPO_BASE, CORPO, QUADRO, ROUPA,
        VISUAL_MODELO, CRIADOR_HUMANO, COMPOSICAO, PELE_BASE, CAMADA, DESENHO, ROSTO, CALCULO, NOME_DA_MALHA, CARGA};

    private static final long[] CONTAS = new long[NOMES.length];
    private static final Map<Object, Long> PINTURAS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final AtomicInteger COMPARTILHADOS_ABERTOS = new AtomicInteger();
    private static final AtomicInteger CRIACOES_ABERTAS = new AtomicInteger();
    private static final AtomicInteger INICIOS_ABERTOS = new AtomicInteger();
    private static final AtomicInteger COMPOSICOES_ABERTAS = new AtomicInteger();
    private static final AtomicInteger DESENHOS_ABERTOS = new AtomicInteger();
    private static final AtomicInteger VOZES_ABERTAS = new AtomicInteger();
    private static final AtomicInteger PLACAS_ABERTAS = new AtomicInteger();
    private static final ThreadLocal<Marca> COMPARTILHADO_DA_THREAD = ThreadLocal.withInitial(Marca::new);
    private static final ThreadLocal<Marca> CRIACAO_DA_THREAD = ThreadLocal.withInitial(Marca::new);
    private static final ThreadLocal<Marca> INICIO_DA_THREAD = ThreadLocal.withInitial(Marca::new);
    private static final ThreadLocal<Pilha> COMPOSICAO_DA_THREAD = ThreadLocal.withInitial(Pilha::new);
    private static final ThreadLocal<Pilha> DESENHO_DA_THREAD = ThreadLocal.withInitial(Pilha::new);
    private static final ThreadLocal<Voz> VOZ_DA_THREAD = ThreadLocal.withInitial(Voz::new);
    private static final ThreadLocal<Marca> PLACA_DA_THREAD = ThreadLocal.withInitial(Marca::new);
    private static final AtomicInteger AVISOS = new AtomicInteger();
    private static volatile boolean pronto;
    private static volatile boolean cliente = true;
    private static volatile boolean viewpoint;
    private static volatile boolean viewpointPendente;
    private static volatile String[] ossosDaCabeca;
    private static volatile Field jogadorDoModelo;
    private static volatile Field personagemDoAlvo;
    private static volatile Field ossosDoAlvo;
    private static volatile Field montados;
    private static volatile Field donoDoVisual;
    private static volatile Field peleDoVisual;
    private static volatile Field dadosDoCriador;
    private static volatile Field naoProntas;
    private static volatile Field itensDoDesenho;
    private static volatile Field corpoDosDados;
    private static volatile Field mascaraDosDados;
    private static volatile Field pastaDosDados;
    private static volatile Field malhaDaTarefa;
    private static volatile Field tempoDaVoz;
    private static int quadroInicial = -1;
    private static boolean pendente = true;
    private static volatile String conferencia = "esperando";

    private PedEncaixe() {
    }

    static void lado(boolean ladoCliente) {
        cliente = ladoCliente;
    }

    static boolean cliente() {
        return cliente;
    }

    static void pronto() {
        pronto = true;
    }

    static void campos(Field animado, Field alvo, Field ossos, Field contem, Field dono, Field pele, Field dados,
            Field faltam, Field itens, Field corpo, Field mascara, Field pasta, Field malha, Field tempo) {
        jogadorDoModelo = animado;
        personagemDoAlvo = alvo;
        ossosDoAlvo = ossos;
        montados = contem;
        donoDoVisual = dono;
        peleDoVisual = pele;
        dadosDoCriador = dados;
        naoProntas = faltam;
        itensDoDesenho = itens;
        corpoDosDados = corpo;
        mascaraDosDados = mascara;
        pastaDosDados = pasta;
        malhaDaTarefa = malha;
        tempoDaVoz = tempo;
    }

    static void viewpoint(String[] cabeca) {
        ossosDaCabeca = cabeca;
        viewpoint = cabeca != null;
    }

    static void viewpointPendente(boolean valor) {
        viewpointPendente = valor;
    }

    static boolean viewpointLigado() {
        return viewpoint;
    }

    private static boolean viewpointAgora(Object daCamera) {
        if (viewpoint) {
            return true;
        }
        if (!viewpointPendente || daCamera == null) {
            return false;
        }
        return PedEntrada.viewpointTarde(daCamera.getClass().getClassLoader());
    }

    static void registrarCamada() {
        CamadasDaPeleV1.registrar(PRIORIDADE_DO_CORPO, PedEncaixe::camada);
    }

    private static void contar(int ponto) {
        CONTAS[ponto]++;
    }

    static String erroDaPele() {
        return PeleDoJogo.ERRO;
    }

    public static void pele(Object jogador, SkinningData dados) {
        if (!pronto || dados == null || PeleDoJogo.ERRO != null || !(jogador instanceof AnimationPlayer animador)) {
            return;
        }
        contar(PELE);
        try {
            Object feita = (Object) PeleDoJogo.DADOS.invokeExact(animador, dados);
            if (!(boolean) PeleDoJogo.SUJA.invokeExact(feita)) {
                return;
            }
            PeleDoJogo.CONFERIR_MAPA.invokeExact(feita, animador.getSkinningData());
            Matrix4f[] saida = (Matrix4f[]) PeleDoJogo.SAIDA.invokeExact(feita);
            int[] mapa = (int[]) PeleDoJogo.MAPA.invokeExact(feita);
            Matrix4f[] ossos = (Matrix4f[]) PeleDoJogo.OSSOS.invokeExact(animador);
            List<Matrix4f> encaixes = dados.boneOffset;
            for (int osso = 0; osso < ossos.length; osso++) {
                int alvo = mapa[osso];
                if (alvo == -1) {
                    continue;
                }
                Matrix4f encaixe = encaixes == null ? null : encaixes.get(alvo);
                if (encaixe == null) {
                    saida[alvo].setIdentity();
                } else {
                    PedFisico.mul(encaixe, ossos[osso], saida[alvo], animador, osso);
                    contar(MATRIZ);
                }
            }
            PeleDoJogo.LIMPAR.invokeExact(feita, false);
        } catch (Throwable erro) {
            falhar("pele", erro);
        }
    }

    public static void esqueleto(Object jogador) {
        if (!pronto || !(jogador instanceof AnimationPlayer animador)) {
            return;
        }
        contar(ESQUELETO);
        PedFisico.crescer(animador);
    }

    public static void compartilhadoEntra(Object jogador) {
        if (!pronto) {
            return;
        }
        Marca m = COMPARTILHADO_DA_THREAD.get();
        if (m.profundidade++ == 0) {
            COMPARTILHADOS_ABERTOS.incrementAndGet();
        }
        m.objeto = jogador;
    }

    public static void compartilhadoSai() {
        Marca m = COMPARTILHADO_DA_THREAD.get();
        if (m.profundidade > 0 && --m.profundidade == 0) {
            m.objeto = null;
            COMPARTILHADOS_ABERTOS.decrementAndGet();
        }
    }

    public static void peleRefeita(Object jogador) {
        if (COMPARTILHADOS_ABERTOS.get() == 0) {
            return;
        }
        Marca m = COMPARTILHADO_DA_THREAD.get();
        if (m.profundidade == 0 || m.objeto != jogador || !(jogador instanceof AnimationPlayer animador)) {
            return;
        }
        m.objeto = null;
        contar(COMPARTILHADO);
        PedFisico.crescer(animador);
    }

    public static void soltura(Object jogador) {
        if (!pronto || !(jogador instanceof AnimationPlayer animador)) {
            return;
        }
        contar(SOLTURA);
        PedFisico.soltar(animador);
    }

    public static void clipe(Object jogador, Object clipe) {
        if (!pronto || !(jogador instanceof AnimationPlayer animador)) {
            return;
        }
        contar(CLIPE);
        PedFisico.clipe(animador, (AnimationClip) clipe);
    }

    public static void previaEntra(Object modelo) {
        if (!pronto || !cliente) {
            return;
        }
        contar(PREVIA);
        PedFisico.entrar(modelo);
    }

    public static void previaSai() {
        if (!pronto || !cliente) {
            return;
        }
        PedFisico.sair();
    }

    public static Object jogadorDoModelo(Object modelo) {
        if (!pronto || !cliente || modelo == null) {
            return null;
        }
        try {
            return jogadorDoModelo.get(modelo);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("vinculo", erro);
            return null;
        }
    }

    public static void vinculo(Object modelo, Object antes, Object agora) {
        if (!pronto || !cliente || agora == antes || !(agora instanceof AnimationPlayer jogador)) {
            return;
        }
        contar(VINCULO);
        PedFisico.vincular(modelo, jogador);
    }

    public static void dadosDoModelo(Object modelo, Object visual) {
        if (!pronto || !cliente) {
            return;
        }
        contar(DADOS_DO_MODELO);
        PedNiveis.dados(modelo, visual);
    }

    public static void tiro(Object alvo) {
        if (!pronto || alvo == null) {
            return;
        }
        try {
            Object dono = personagemDoAlvo.get(alvo);
            if (!(dono instanceof IsoGameCharacter personagem)) {
                return;
            }
            float metro = PedFisico.metroDoTiro(personagem);
            if (Float.floatToRawIntBits(metro) == Float.floatToRawIntBits(METRO_DO_JOGO)) {
                return;
            }
            AnimationPlayer jogador = personagem.getAnimationPlayer();
            SkinningBoneHierarchy hierarquia = jogador == null ? null : jogador.getSkeletonBoneHierarchy();
            if (hierarquia == null) {
                return;
            }
            float[] dados = BallisticsTarget.boneTransformData;
            Vector3f posicao = new Vector3f();
            int k = 0;
            for (SkeletonBone osso : SkeletonBone.all()) {
                SkinningBone b = hierarquia.getBone(osso);
                if (b != null) {
                    jogador.getBoneTransformAt(b.index).getPosition(posicao);
                } else {
                    posicao.set(0.0F, 0.0F, 0.0F);
                }
                dados[k] = -posicao.x * metro;
                dados[k + 1] = -posicao.y * metro;
                dados[k + 2] = -posicao.z * metro;
                k += 7;
            }
            contar(TIRO);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            falhar("tiro", erro);
        }
    }

    public static void ossosDoTiro(Object alvo) {
        if (!pronto || alvo == null) {
            return;
        }
        try {
            int ossos = ossosDoAlvo.getInt(alvo);
            int limite = PedFisico.ossosDoTiro(ossos);
            if (limite != ossos) {
                ossosDoAlvo.setInt(alvo, limite);
                contar(OSSOS_DO_TIRO);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            falhar("ossosDoTiro", erro);
        }
    }

    public static void criacaoEntra() {
        if (!pronto) {
            return;
        }
        contar(CRIACAO);
        if (CRIACAO_DA_THREAD.get().profundidade++ == 0) {
            CRIACOES_ABERTAS.incrementAndGet();
        }
    }

    public static void criacaoSai() {
        Marca m = CRIACAO_DA_THREAD.get();
        if (m.profundidade > 0 && --m.profundidade == 0) {
            CRIACOES_ABERTAS.decrementAndGet();
        }
    }

    public static String corpoBase(String nome) {
        if (CRIACOES_ABERTAS.get() == 0 || CRIACAO_DA_THREAD.get().profundidade == 0) {
            return nome;
        }
        String trocado = PedCorpoBase.malha(nome);
        if (!trocado.equals(nome)) {
            contar(CORPO_BASE);
        }
        return trocado;
    }

    public static Object corpo(Object modelo, Object personagem) {
        if (!pronto) {
            return modelo;
        }
        contar(CORPO);
        return PedNiveis.corpo((Model) modelo, (IsoGameCharacter) personagem);
    }

    public static void quadro(Object gerente) {
        if (!pronto) {
            return;
        }
        try {
            HashSet<?> vivos = (HashSet<?>) montados.get(gerente);
            contar(QUADRO);
            PedNiveis.quadro(vivos);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("quadro", erro);
        }
    }

    public static String roupa(String malha, String textura, Object personagem, Object jogador, String sombreador) {
        if (!pronto) {
            return malha;
        }
        contar(ROUPA);
        IsoGameCharacter quem = (IsoGameCharacter) personagem;
        AnimationPlayer animador = (AnimationPlayer) jogador;
        String nome = PedRoupaGancho.nome(malha, quem, animador);
        nome = PedBarba.nome(nome, animador);
        return PedRoupaEspera.escolher(nome, textura, quem, sombreador);
    }

    public static Object visualModelo(Object visual, Object modelo) {
        if (!pronto) {
            return modelo;
        }
        try {
            Object dono = donoDoVisual.get(visual);
            contar(VISUAL_MODELO);
            return PedNiveis.corpoDoVisual((Model) modelo, dono);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("visualModelo", erro);
            return modelo;
        }
    }

    public static void visualNormalizar(Object visual) {
        if (!pronto || !(visual instanceof HumanVisual humano)) {
            return;
        }
        try {
            String pele = (String) peleDoVisual.get(humano);
            contar(VISUAL_NORMALIZADO);
            PedZumbiVisual.normalizar(humano, pele);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("visualNormalizado", erro);
        }
    }

    public static void criadorHumanoEntra(Object criador, Object visual) {
        if (!pronto || !cliente) {
            return;
        }
        contar(CRIADOR_HUMANO);
        PINTURAS.remove(criador);
        Marca m = INICIO_DA_THREAD.get();
        if (m.profundidade++ == 0) {
            INICIOS_ABERTOS.incrementAndGet();
        }
        m.objeto = criador;
        m.outro = visual;
    }

    public static void criadorHumanoSai(Object criador, Object visual, Object modelo, Throwable erroDoJogo) {
        if (!pronto || !cliente) {
            return;
        }
        Marca m = INICIO_DA_THREAD.get();
        if (m.profundidade > 0 && --m.profundidade == 0) {
            m.objeto = null;
            m.outro = null;
            INICIOS_ABERTOS.decrementAndGet();
        }
        if (erroDoJogo != null) {
            return;
        }
        try {
            long pintura = PedPintura.iniciar(visual, modelo, naoProntas.get(criador));
            if (pintura == 0L) {
                PINTURAS.remove(criador);
            } else {
                PINTURAS.put(criador, pintura);
            }
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("criadorHumano", erro);
        }
    }

    public static void criadorAnimal(Object criador) {
        if (!pronto || !cliente) {
            return;
        }
        contar(CRIADOR_ANIMAL);
        PINTURAS.remove(criador);
    }

    public static boolean visualDoCorpo(Object criador, Object instancia, Object item) {
        if (INICIOS_ABERTOS.get() == 0 || instancia != null || item == null) {
            return false;
        }
        Marca m = INICIO_DA_THREAD.get();
        if (m.profundidade == 0 || m.objeto != criador || !(m.outro instanceof HumanVisual visual)) {
            return false;
        }
        List<?> visuais = visual.getBodyVisuals();
        for (int i = 0; i < visuais.size(); i++) {
            if (visuais.get(i) == item) {
                return true;
            }
        }
        return false;
    }

    public static Object mascaraDoCorpo(Object criador, Object mascara) {
        try {
            Object dados = dadosDoCriador.get(criador);
            Object daRoupa = PedRoupaMascara.mascara((CharacterMask) mascara, null, (CharacterMask) mascaraDosDados.get(dados));
            if (daRoupa != mascara) {
                contar(MASCARA);
            }
            return daRoupa;
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("mascara", erro);
            return mascara;
        }
    }

    public static String pastaDoCorpo(Object criador, String pasta) {
        try {
            Object dados = dadosDoCriador.get(criador);
            return PedRoupaMascara.pasta(pasta, null, (String) pastaDosDados.get(dados));
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("pasta", erro);
            return pasta;
        }
    }

    public static void composicaoEntra(Object criador) {
        if (!pronto || !cliente) {
            return;
        }
        contar(COMPOSICAO);
        COMPOSICAO_DA_THREAD.get().empilhar(criador);
        COMPOSICOES_ABERTAS.incrementAndGet();
        CamadasDaPeleV1.entrar();
    }

    public static void composicaoSai() {
        if (!pronto || !cliente) {
            return;
        }
        Pilha p = COMPOSICAO_DA_THREAD.get();
        if (p.vazia()) {
            return;
        }
        CamadasDaPeleV1.sair();
        COMPOSICOES_ABERTAS.decrementAndGet();
        p.desempilhar();
    }

    public static void depoisDaPele(Object textura) {
        if (COMPOSICOES_ABERTAS.get() == 0 || !pronto || !cliente) {
            return;
        }
        Object criador = COMPOSICAO_DA_THREAD.get().topo();
        if (criador == null) {
            return;
        }
        contar(PELE_BASE);
        CamadasDaPeleV1.depoisDaTextura(criador, textura);
    }

    private static void camada(Object criador, Object textura) {
        contar(CAMADA);
        Long pintura = PINTURAS.get(criador);
        try {
            PedPintura.camadas(pintura == null ? 0L : pintura, textura);
        } catch (RuntimeException | LinkageError erro) {
            falhar("camada", erro);
        }
    }

    public static boolean desenhoEntra(Object criador) {
        if (!pronto || !cliente || !(criador instanceof ModelInstanceTextureCreator c)) {
            return true;
        }
        contar(DESENHO);
        DESENHO_DA_THREAD.get().empilhar(criador);
        DESENHOS_ABERTOS.incrementAndGet();
        return c.isRendered();
    }

    public static void desenhoSai(Object criador, boolean antes, Throwable erroDoJogo) {
        if (!pronto || !cliente || !(criador instanceof ModelInstanceTextureCreator c)) {
            return;
        }
        Pilha p = DESENHO_DA_THREAD.get();
        if (!p.vazia()) {
            p.desempilhar();
            DESENHOS_ABERTOS.decrementAndGet();
        }
        if (erroDoJogo != null || antes || !c.isRendered()) {
            return;
        }
        try {
            Object dados = dadosDoCriador.get(c);
            contar(ROSTO);
            PedRostoTextura.depoisDaComposicao(corpoDosDados.get(dados), itensDoDesenho.get(c));
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("rosto", erro);
        }
    }

    public static void calculo(Object textura) {
        if (DESENHOS_ABERTOS.get() == 0 || !(textura instanceof CharacterSmartTexture alvo)) {
            return;
        }
        Object criador = DESENHO_DA_THREAD.get().topo();
        if (criador == null) {
            return;
        }
        try {
            Object dados = dadosDoCriador.get(criador);
            Object corpo = corpoDosDados.get(dados);
            if (!(corpo instanceof ModelInstance instancia) || instancia.tex != alvo) {
                return;
            }
            contar(CALCULO);
            PedRoupaCobertura.apagar(alvo, instancia);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("calculo", erro);
        }
    }

    public static String nomeDaMalha(String nome) {
        if (!pronto) {
            return nome;
        }
        contar(NOME_DA_MALHA);
        return PedRoupaGancho.nomeDaMalha(nome);
    }

    public static Object carga(Object tarefa, Object cena) {
        if (!pronto) {
            return cena;
        }
        try {
            Object malha = malhaDaTarefa.get(tarefa);
            contar(CARGA);
            return PedRoupaGancho.carregada(cena, (ModelMesh) malha);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("carga", erro);
            return cena;
        }
    }

    public static long vozEntra(Object gerente) {
        if (!pronto || !cliente) {
            return Long.MIN_VALUE;
        }
        Voz v = VOZ_DA_THREAD.get();
        if (v.profundidade++ == 0) {
            v.envios = 0;
            v.iteracao = false;
            v.temIndice = false;
            VOZES_ABERTAS.incrementAndGet();
        }
        try {
            return tempoDaVoz.getLong(gerente);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("voz", erro);
            return Long.MIN_VALUE;
        }
    }

    public static void vozSai(Object gerente, long antes) {
        if (!pronto || !cliente) {
            return;
        }
        Voz v = VOZ_DA_THREAD.get();
        if (v.profundidade == 0) {
            return;
        }
        try {
            enviarPendentes(v, null, null);
            if (antes != Long.MIN_VALUE && tempoDaVoz.getLong(gerente) != antes) {
                contar(VOZ);
                IsoPlayer eu = IsoPlayer.getInstance();
                List<VoiceManagerData> dados = VoiceManagerData.data;
                for (int i = 0; eu != null && dados != null && i < dados.size(); i++) {
                    VoiceManagerData d = dados.get(i);
                    if (d != null && d.online && d.player != eu) {
                        contar(PUXADA);
                        PedFalaGancho.fimDaPuxada(d.index);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falhar("voz", erro);
        } finally {
            if (--v.profundidade == 0) {
                v.envios = 0;
                v.iteracao = false;
                v.temIndice = false;
                v.buffer = null;
                v.dados = null;
                VOZES_ABERTAS.decrementAndGet();
            }
        }
    }

    public static void microfoneEntra(Object buffer, Object dados) {
        if (VOZES_ABERTAS.get() == 0) {
            return;
        }
        Voz v = VOZ_DA_THREAD.get();
        if (v.profundidade == 0) {
            return;
        }
        enviarPendentes(v, buffer, dados);
        v.iteracao = false;
        v.buffer = buffer;
        v.dados = dados;
    }

    public static void microfoneSai(int resultado) {
        if (VOZES_ABERTAS.get() == 0) {
            return;
        }
        Voz v = VOZ_DA_THREAD.get();
        if (v.profundidade == 0) {
            return;
        }
        if (resultado != 0) {
            contar(MICROFONE);
            PedFalaGancho.microfoneParou();
            v.iteracao = false;
        } else {
            v.iteracao = true;
        }
    }

    public static void envio() {
        if (VOZES_ABERTAS.get() == 0) {
            return;
        }
        Voz v = VOZ_DA_THREAD.get();
        if (v.profundidade > 0 && v.iteracao) {
            v.envios++;
        }
    }

    private static void enviarPendentes(Voz v, Object buffer, Object dados) {
        int envios = v.envios;
        v.envios = 0;
        if (envios == 0) {
            return;
        }
        Object b = buffer != null ? buffer : v.buffer;
        Object d = dados != null ? dados : v.dados;
        IsoPlayer eu = IsoPlayer.getInstance();
        if (!(b instanceof byte[] quadro) || !(d instanceof FMODSoundData som) || eu == null) {
            return;
        }
        for (int i = 0; i < envios; i++) {
            contar(ENVIO);
            PedFalaGancho.enviado(eu.getOnlineID(), quadro, som.size);
        }
    }

    public static void ouvinte(short indice) {
        if (VOZES_ABERTAS.get() == 0) {
            return;
        }
        Voz v = VOZ_DA_THREAD.get();
        if (v.profundidade > 0) {
            v.indice = indice;
            v.temIndice = true;
        }
    }

    public static void ouvido(Object buffer, long tamanho) {
        if (VOZES_ABERTAS.get() == 0) {
            return;
        }
        Voz v = VOZ_DA_THREAD.get();
        if (v.profundidade == 0 || !v.temIndice || !(buffer instanceof byte[] quadro)) {
            return;
        }
        v.temIndice = false;
        contar(RECEBIDO);
        PedFalaGancho.recebido(v.indice, quadro, (int) tamanho);
    }

    public static void cabeca(Object desenhos, int primeiro, int limite, Object dados, Object jogador) {
        if (!pronto || !viewpointAgora(desenhos) || !(dados instanceof SkinningData esqueleto)
                || !(jogador instanceof AnimationPlayer animador)) {
            return;
        }
        contar(CABECA);
        PedCabecaPrimeiraPessoa.esconderExtras(desenhos, primeiro, limite, esqueleto, animador, ossosDaCabeca);
    }

    public static void placaEntra(Object vaga, Object jogador, int ossos) {
        if (!pronto || !viewpointAgora(vaga)) {
            return;
        }
        Marca m = PLACA_DA_THREAD.get();
        if (m.profundidade++ == 0) {
            PLACAS_ABERTAS.incrementAndGet();
        }
        m.objeto = jogador;
        m.numero = ossos;
    }

    public static void placaSai() {
        Marca m = PLACA_DA_THREAD.get();
        if (m.profundidade > 0 && --m.profundidade == 0) {
            m.objeto = null;
            PLACAS_ABERTAS.decrementAndGet();
        }
    }

    public static void placa(Object linhas) {
        if (PLACAS_ABERTAS.get() == 0) {
            return;
        }
        Marca m = PLACA_DA_THREAD.get();
        if (m.profundidade == 0 || !(m.objeto instanceof AnimationPlayer jogador) || !(linhas instanceof float[] l)) {
            return;
        }
        contar(PLACA);
        PedRostoNaPlaca.copia(jogador, l, m.numero);
    }

    static synchronized String conferirAgindo() {
        if (!pendente || !pronto || !cliente) {
            return conferencia;
        }
        int quadro = IsoCamera.frameState.frameCount;
        if (quadroInicial < 0) {
            quadroInicial = quadro;
            return conferencia;
        }
        if (quadro - quadroInicial < QUADROS_PARA_CONFERIR) {
            return conferencia;
        }
        pendente = false;
        StringBuilder falta = new StringBuilder();
        for (int i : EXIGIDOS_CLIENTE) {
            if (CONTAS[i] == 0L) {
                if (falta.length() > 0) {
                    falta.append(',');
                }
                falta.append(NOMES[i]);
            }
        }
        terminar(falta, quadro - quadroInicial + " frames");
        return conferencia;
    }

    static synchronized String conferirServidor() {
        if (!pendente || !pronto || cliente) {
            return conferencia;
        }
        if (CONTAS[CRIACAO] == 0L) {
            return conferencia;
        }
        pendente = false;
        StringBuilder falta = new StringBuilder();
        if (CONTAS[CORPO_BASE] == 0L) {
            falta.append(NOMES[CORPO_BASE]);
        }
        terminar(falta, "the model setup");
        return conferencia;
    }

    private static void terminar(StringBuilder falta, String janela) {
        if (falta.length() == 0) {
            conferencia = "ok";
            PedEntrada.avisar("ZombieBuddy: the @Patch points acted in " + janela + "; " + contas());
        } else {
            conferencia = "sem_efeito:" + falta;
            PedEntrada.avisar("ZombieBuddy: @Patch points without effect in " + janela + " (" + falta + "); " + contas());
            PedEntrada.recusar("encaixe_sem_efeito:" + falta);
        }
    }

    static String conferencia() {
        return conferencia;
    }

    static String contas() {
        StringBuilder s = new StringBuilder(480);
        for (int i = 0; i < NOMES.length; i++) {
            if (i > 0) {
                s.append(' ');
            }
            s.append(NOMES[i]).append(':').append(CONTAS[i]);
        }
        return s.toString();
    }

    private static void falhar(String ponto, Throwable erro) {
        contar(FALHAS);
        if (AVISOS.incrementAndGet() <= 8) {
            PedEntrada.avisar("point " + ponto + " skipped: " + erro);
        }
    }

    private static final class PeleDoJogo {
        static final MethodHandle DADOS;
        static final MethodHandle SUJA;
        static final MethodHandle LIMPAR;
        static final MethodHandle CONFERIR_MAPA;
        static final MethodHandle MAPA;
        static final MethodHandle SAIDA;
        static final MethodHandle OSSOS;
        static final String ERRO;

        static {
            MethodHandle[] h = new MethodHandle[7];
            String erro = null;
            try {
                MethodHandles.Lookup aqui = MethodHandles.lookup();
                Class<?> feita = Class.forName("zombie.core.skinnedmodel.animation.AnimationPlayer$SkinTransformData", false,
                        AnimationPlayer.class.getClassLoader());
                Method dados = AnimationPlayer.class.getDeclaredMethod("getSkinTransformData", SkinningData.class);
                Method conferir = feita.getDeclaredMethod("checkBoneMap", SkinningData.class);
                Field suja = feita.getDeclaredField("dirty");
                Field mapa = feita.getDeclaredField("boneMap");
                Field saida = feita.getDeclaredField("transforms");
                Field ossos = AnimationPlayer.class.getDeclaredField("modelTransforms");
                for (AccessibleObject a : new AccessibleObject[] {dados, conferir, suja, mapa, saida, ossos}) {
                    a.setAccessible(true);
                }
                h[0] = aqui.unreflect(dados).asType(MethodType.methodType(Object.class, AnimationPlayer.class, SkinningData.class));
                h[1] = aqui.unreflectGetter(suja).asType(MethodType.methodType(boolean.class, Object.class));
                h[2] = aqui.unreflectSetter(suja).asType(MethodType.methodType(void.class, Object.class, boolean.class));
                h[3] = aqui.unreflect(conferir).asType(MethodType.methodType(void.class, Object.class, SkinningData.class));
                h[4] = aqui.unreflectGetter(mapa).asType(MethodType.methodType(int[].class, Object.class));
                h[5] = aqui.unreflectGetter(saida).asType(MethodType.methodType(Matrix4f[].class, Object.class));
                h[6] = aqui.unreflectGetter(ossos).asType(MethodType.methodType(Matrix4f[].class, AnimationPlayer.class));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                erro = e.getClass().getSimpleName() + ":" + e.getMessage();
            }
            DADOS = h[0];
            SUJA = h[1];
            LIMPAR = h[2];
            CONFERIR_MAPA = h[3];
            MAPA = h[4];
            SAIDA = h[5];
            OSSOS = h[6];
            ERRO = erro;
        }
    }

    private static final class Marca {
        int profundidade;
        Object objeto;
        Object outro;
        int numero;
    }

    private static final class Voz {
        int profundidade;
        boolean iteracao;
        int envios;
        boolean temIndice;
        short indice;
        Object buffer;
        Object dados;
    }

    private static final class Pilha {
        private final Object[] itens = new Object[8];
        private int topo;

        void empilhar(Object criador) {
            if (topo < itens.length) {
                itens[topo] = criador;
            }
            topo++;
        }

        void desempilhar() {
            if (topo > 0) {
                topo--;
                if (topo < itens.length) {
                    itens[topo] = null;
                }
            }
        }

        boolean vazia() {
            return topo == 0;
        }

        Object topo() {
            return topo > 0 && topo <= itens.length ? itens[topo - 1] : null;
        }
    }
}
