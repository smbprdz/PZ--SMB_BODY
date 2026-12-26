package com.simbaproduz.ped;

import com.simbaproduz.comum.CamadasDaPeleV1;
import com.simbaproduz.ped.runtime.PedBarba;
import com.simbaproduz.ped.runtime.PedCabecaPrimeiraPessoa;
import com.simbaproduz.ped.runtime.PedFisico;
import com.simbaproduz.ped.runtime.PedLua;
import com.simbaproduz.ped.runtime.PedRostoNaPlaca;
import com.simbaproduz.ped.runtime.PedRoupaAquecer;
import com.simbaproduz.ped.runtime.PedRoupaGancho;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import me.zed_0xff.zombie_buddy.Exposer;
import se.krka.kahlua.integration.annotations.LuaMethod;
import zombie.network.GameServer;

public final class PedEntrada {
    static final String ZOMBIEBUDDY = "me.zed_0xff.zombie_buddy.ZombieBuddy";
    static final String PREFIXO = "[SMB BODY] ";
    static final String JOGADOR = "zombie.core.skinnedmodel.animation.AnimationPlayer";
    static final String MATRIZ = "org.lwjgl.util.vector.Matrix4f";
    static final String PELE_FEITA = JOGADOR + "$SkinTransformData";
    static final String ANIMADO = "zombie.core.skinnedmodel.advancedanimation.AnimatedModel";
    static final String TIRO = "zombie.core.physics.BallisticsTarget";
    static final String GERENTE = "zombie.core.skinnedmodel.ModelManager";
    static final String VISUAL = "zombie.core.skinnedmodel.visual.HumanVisual";
    static final String CRIADOR = "zombie.core.skinnedmodel.model.ModelInstanceTextureCreator";
    static final String DADOS = CRIADOR + "$CharacterData";
    static final String TEXTURA = "zombie.core.textures.SmartTexture";
    static final String CARGA = "zombie.core.skinnedmodel.model.FileTask_LoadMesh";
    static final String VOZ = "zombie.core.raknet.VoiceManager";
    static final String FMOD = "fmod.javafmod";
    static final String CONEXAO = "zombie.core.raknet.UdpConnection";
    static final String CAPTURA = "viewpoint.models.ModelCapture";
    static final String POSES = "viewpoint.models.LivePoses";
    static final String PLACA = "viewpoint.render.LivePoseGpu";
    static final String DESENHOS = "viewpoint.render.ModelDraws";
    static final String HOSPEDAR = "zombie.network.CoopMaster";
    static final String[] ALVOS_CLIENTE = {JOGADOR, ANIMADO, TIRO, GERENTE, VISUAL, CRIADOR, TEXTURA, CARGA, VOZ, FMOD, CONEXAO,
        HOSPEDAR};
    static final String[] ALVOS_SERVIDOR = {JOGADOR, TIRO, GERENTE, VISUAL, CARGA};
    static final String[] ALVOS_VIEWPOINT = {CAPTURA, POSES, PLACA};
    static final String[] CABECA_DO_VIEWPOINT = {"Bip01_Head", "Bip01_HeadNub"};
    private static final int AVISOS_POR_NOME = 4;
    private static final Map<String, AtomicInteger> AVISOS = new ConcurrentHashMap<>();
    private static boolean iniciada;
    private static volatile boolean ativo;
    private static volatile boolean recusado;
    private static volatile boolean cliente = true;
    private static volatile String motivo = "nao_iniciada";
    private static volatile String carga = "";
    private static volatile String viewpoint = "sem_viewpoint";
    private static final Object TRAVA_DO_VIEWPOINT = new Object();
    private static boolean viewpointPendente;
    private static int decisoesTardias;

    private PedEntrada() {
    }

    static synchronized void iniciar() {
        if (iniciada) {
            return;
        }
        iniciada = true;
        try {
            iniciarAgora();
        } catch (Throwable erro) {
            parar("entrada_" + erro.getClass().getSimpleName(), String.valueOf(erro));
        }
    }

    private static void iniciarAgora() throws Exception {
        cliente = !GameServer.server;
        PedEncaixe.lado(cliente);
        carga = preCarregar(cliente ? ALVOS_CLIENTE : ALVOS_SERVIDOR);
        StringBuilder falta = new StringBuilder();
        Field[] campos = conferir(falta, cliente);
        if (falta.length() > 0) {
            parar("encaixe", "a game method or field the BODY @Patch points use is missing (" + falta.toString().trim() + ")");
            return;
        }
        PedEncaixe.campos(campos[1], campos[2], campos[3], campos[4], campos[5], campos[6], campos[7], campos[8], campos[9],
                campos[10], campos[11], campos[12], campos[13], campos[14]);
        PedFisico.ligar(false);
        PedFisico.falhas(detalhe -> erro("ped.fisico", detalhe));
        PedBarba.avisos(detalhe -> evento("ped.barba", detalhe));
        PedRoupaGancho.diario(PedRoupaGancho::console);
        PedRoupaAquecer.ligar(true);
        if (cliente) {
            synchronized (TRAVA_DO_VIEWPOINT) {
                prepararViewpoint(ClassLoader.getSystemClassLoader(), false);
            }
            PedEncaixe.registrarCamada();
        }
        Exposer.addClassWithGlobalLuaMethod(PedLua.class);
        PedEncaixe.pronto();
        ativo = true;
        motivo = "pronta";
        avisar("ZombieBuddy " + versaoDoZombieBuddy() + ": ready on the " + (cliente ? "client" : "server")
                + "; game classes loaded before the @Patch " + carga + "; methods and fields checked; Viewpoint " + viewpoint);
    }

    static String preCarregar(String[] alvos) {
        ClassLoader carregador = ClassLoader.getSystemClassLoader();
        int ok = 0;
        StringBuilder faltou = new StringBuilder();
        for (String nome : alvos) {
            try {
                Class.forName(nome, false, carregador);
                ok++;
            } catch (ClassNotFoundException | LinkageError erro) {
                faltou.append(' ').append(curto(nome));
            }
        }
        return ok + "/" + alvos.length + faltou;
    }

    static Field[] conferir(StringBuilder falta, boolean ladoCliente) {
        Field[] campos = new Field[15];
        Class<?> jogador = classe(falta, JOGADOR);
        Class<?> matriz = classe(falta, MATRIZ);
        Class<?> tiro = classe(falta, TIRO);
        Class<?> gerente = classe(falta, GERENTE);
        Class<?> visual = classe(falta, VISUAL);
        Class<?> carga = classe(falta, CARGA);
        Class<?> personagem = classe(falta, "zombie.characters.IsoGameCharacter");
        Class<?> modelo = classe(falta, "zombie.core.skinnedmodel.model.Model");
        Class<?> malha = classe(falta, "zombie.core.skinnedmodel.model.ModelMesh");
        Class<?> esqueleto = classe(falta, "zombie.core.skinnedmodel.model.SkinningData");
        Class<?> instancia = classe(falta, "zombie.core.skinnedmodel.model.ModelInstance");
        Class<?> cena = classe(falta, "zombie.core.skinnedmodel.model.jassimp.ProcessedAiScene");
        Class<?> base = classe(falta, "zombie.core.skinnedmodel.visual.BaseVisual");
        Class<?> itens = classe(falta, "zombie.core.skinnedmodel.visual.ItemVisuals");
        Class<?> nada = void.class;
        metodo(falta, JOGADOR, "getSkinTransforms", MethodType.methodType(matriz.arrayType(), esqueleto));
        metodo(falta, JOGADOR, "updateModelTransformsInternal", MethodType.methodType(nada));
        metodo(falta, JOGADOR, "updateAnimation_SharedSkeleTrack", MethodType.methodType(nada,
                classe(falta, "zombie.core.skinnedmodel.animation.sharedskele.SharedSkeleAnimationTrack"), float.class, float.class));
        metodo(falta, JOGADOR, "UpdateSkinTransforms", MethodType.methodType(nada));
        metodo(falta, JOGADOR, "onReleased", MethodType.methodType(nada));
        metodo(falta, JOGADOR, "startClip", MethodType.methodType(classe(falta, "zombie.core.skinnedmodel.animation.AnimationTrack"),
                classe(falta, "zombie.core.skinnedmodel.animation.AnimationClip"), boolean.class, float.class));
        Class<?> feita = classe(falta, PELE_FEITA);
        metodo(falta, JOGADOR, "getSkinTransformData", MethodType.methodType(feita, esqueleto));
        metodo(falta, PELE_FEITA, "checkBoneMap", MethodType.methodType(nada, esqueleto));
        campo(falta, feita, "transforms", matriz.arrayType());
        campo(falta, feita, "dirty", boolean.class);
        campo(falta, feita, "boneMap", int[].class);
        campo(falta, esqueleto, "boneOffset", java.util.List.class);
        if (falta.length() == 0 && PedEncaixe.erroDaPele() != null) {
            falta.append("pele_").append(PedEncaixe.erroDaPele().replace(' ', '_')).append(' ');
        }
        metodo(falta, TIRO, "getBoneTransforms", MethodType.methodType(nada));
        metodo(falta, TIRO, "initialize", MethodType.methodType(boolean.class));
        metodo(falta, GERENTE, "create", MethodType.methodType(nada));
        metodo(falta, GERENTE, "loadModel", MethodType.methodType(modelo, String.class, String.class, malha));
        metodo(falta, GERENTE, "getBodyModel", MethodType.methodType(modelo, personagem));
        metodo(falta, GERENTE, "update", MethodType.methodType(nada));
        metodo(falta, GERENTE, "newAdditionalModelInstance", MethodType.methodType(instancia, String.class, String.class, personagem,
                jogador, String.class));
        metodo(falta, VISUAL, "getModel", MethodType.methodType(modelo));
        metodo(falta, VISUAL, "copyFrom", MethodType.methodType(nada, base));
        metodo(falta, VISUAL, "load", MethodType.methodType(nada, java.nio.ByteBuffer.class, int.class));
        metodo(falta, CARGA, "getMeshName", MethodType.methodType(String.class));
        for (String nome : new String[] {"loadX", "loadFBX", "loadGLTF"}) {
            metodo(falta, CARGA, nome, MethodType.methodType(cena));
        }
        campos[0] = campo(falta, jogador, "modelTransforms", matriz.arrayType());
        campos[2] = campo(falta, tiro, "isoGameCharacter", personagem);
        campos[3] = campo(falta, tiro, "numberOfBones", int.class);
        campos[4] = campo(falta, gerente, "contains", java.util.HashSet.class);
        campos[5] = campo(falta, visual, "owner", classe(falta, "zombie.core.skinnedmodel.visual.IHumanVisual"));
        campos[6] = campo(falta, visual, "skinTextureName", String.class);
        campos[13] = campo(falta, carga, "mesh", malha);
        if (!ladoCliente) {
            return campos;
        }
        Class<?> animado = classe(falta, ANIMADO);
        Class<?> criador = classe(falta, CRIADOR);
        Class<?> dados = classe(falta, DADOS);
        Class<?> mascara = classe(falta, "zombie.core.skinnedmodel.model.CharacterMask");
        Class<?> som = classe(falta, "fmod.FMODSoundData");
        metodo(falta, ANIMADO, "renderMain", MethodType.methodType(int.class));
        metodo(falta, ANIMADO, "getAnimationPlayer", MethodType.methodType(jogador));
        metodo(falta, ANIMADO, "setModelData", MethodType.methodType(nada, base, itens,
                classe(falta, "zombie.characters.animals.IsoAnimal")));
        metodo(falta, CRIADOR, "init", MethodType.methodType(nada, visual, itens, instancia));
        metodo(falta, CRIADOR, "init", MethodType.methodType(nada, classe(falta, "zombie.core.skinnedmodel.visual.AnimalVisual"),
                instancia));
        metodo(falta, CRIADOR, "addClothingItem", MethodType.methodType(nada, instancia,
                classe(falta, "zombie.core.skinnedmodel.visual.ItemVisual"),
                classe(falta, "zombie.core.skinnedmodel.population.ClothingItem"), mascara, String.class));
        metodo(falta, CRIADOR, "createFullCharacterTexture", MethodType.methodType(
                classe(falta, "zombie.characterTextures.CharacterSmartTexture")));
        metodo(falta, CRIADOR, "render", MethodType.methodType(nada));
        metodo(falta, TEXTURA, "addTexture", MethodType.methodType(nada, String.class, int.class,
                classe(falta, "zombie.core.ImmutableColor"), float.class));
        metodo(falta, TEXTURA, "calculate", MethodType.methodType(nada));
        metodo(falta, VOZ, "UpdateVMClient", MethodType.methodType(nada));
        metodo(falta, VOZ, "getUserPlaySound", MethodType.methodType(long.class, short.class));
        metodo(falta, CONEXAO, "getConnectedGUID", MethodType.methodType(long.class));
        estatico(falta, FMOD, "FMOD_Sound_GetData", MethodType.methodType(int.class, long.class, byte[].class, som));
        estatico(falta, FMOD, "FMOD_System_RAWPlayData", MethodType.methodType(int.class, long.class, byte[].class, long.class));
        campos[1] = campo(falta, animado, "animPlayer", jogador);
        campos[7] = campo(falta, criador, "chrData", dados);
        campos[8] = campo(falta, criador, "texturesNotReady", java.util.ArrayList.class);
        campos[9] = campo(falta, criador, "localItemData", java.util.ArrayList.class);
        campos[10] = campo(falta, dados, "modelInstance", instancia);
        campos[11] = campo(falta, dados, "mask", mascara);
        campos[12] = campo(falta, dados, "maskFolder", String.class);
        campos[14] = campo(falta, classe(falta, VOZ), "timeLast", long.class);
        return campos;
    }

    static void prepararViewpoint(ClassLoader carregador, boolean tarde) {
        Class<?> captura;
        try {
            captura = Class.forName(CAPTURA, false, carregador);
        } catch (ClassNotFoundException | LinkageError erro) {
            marcarViewpoint("sem_viewpoint");
            if (!tarde) {
                viewpointPendente = true;
                PedEncaixe.viewpointPendente(true);
            }
            return;
        }
        if (!tarde) {
            preCarregar(ALVOS_VIEWPOINT);
        }
        StringBuilder falta = new StringBuilder();
        Class<?> esqueleto = classe(falta, "zombie.core.skinnedmodel.model.SkinningData", carregador);
        Class<?> jogador = classe(falta, JOGADOR, carregador);
        Class<?> desenhos = classe(falta, DESENHOS, carregador);
        estatico(falta, CAPTURA, "collapse", MethodType.methodType(void.class, desenhos, int.class, int.class, esqueleto, jogador),
                carregador);
        estatico(falta, POSES, "record", MethodType.methodType(void.class, classe(falta, POSES + "$Slot", carregador), jogador,
                int.class, long.class), carregador);
        estatico(falta, PLACA, "record", MethodType.methodType(void.class, int.class, float[].class, int.class), carregador);
        try {
            MethodHandles.publicLookup().findVirtual(desenhos, "collapse",
                    MethodType.methodType(void.class, int.class, float.class, float.class, float.class));
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falta.append("metodo_ModelDraws.collapse ");
        }
        String[] cabeca = null;
        try {
            Field f = captura.getDeclaredField("HEAD_BONES");
            if (!Modifier.isStatic(f.getModifiers()) || f.getType() != String[].class) {
                throw new NoSuchFieldException("HEAD_BONES");
            }
            f.setAccessible(true);
            cabeca = (String[]) f.get(null);
        } catch (ReflectiveOperationException | RuntimeException erro) {
            falta.append("campo_ModelCapture.HEAD_BONES ");
        }
        if (cabeca != null && !Arrays.equals(cabeca, CABECA_DO_VIEWPOINT)) {
            falta.append("cabeca_diferente ");
        }
        if (falta.length() > 0) {
            marcarViewpoint("versao_diferente:" + falta.toString().trim().replace(' ', ','));
            avisar("the installed Viewpoint does not have the expected methods (" + falta.toString().trim()
                    + "); first person keeps the Viewpoint default face");
            return;
        }
        PedEncaixe.viewpoint(cabeca);
        marcarViewpoint("aplicado");
    }

    private static void marcarViewpoint(String estado) {
        viewpoint = estado;
        PedCabecaPrimeiraPessoa.situacao(estado);
        PedRostoNaPlaca.situacao(estado);
    }

    static boolean viewpointTarde(ClassLoader daCamera) {
        synchronized (TRAVA_DO_VIEWPOINT) {
            if (viewpointPendente) {
                viewpointPendente = false;
                decisoesTardias++;
                try {
                    prepararViewpoint(daCamera == null ? ClassLoader.getSystemClassLoader() : daCamera, true);
                } catch (VirtualMachineError erro) {
                    throw erro;
                } catch (Throwable erro) {
                    marcarViewpoint("versao_diferente:falha_" + erro.getClass().getSimpleName());
                } finally {
                    PedEncaixe.viewpointPendente(false);
                }
                avisar("Viewpoint loaded after the BODY Java; decided on its first call: Viewpoint " + viewpoint);
            }
            return PedEncaixe.viewpointLigado();
        }
    }

    static int viewpointTardes() {
        synchronized (TRAVA_DO_VIEWPOINT) {
            return decisoesTardias;
        }
    }

    static String viewpoint() {
        return viewpoint;
    }

    static Class<?> classe(StringBuilder falta, String nome) {
        return classe(falta, nome, ClassLoader.getSystemClassLoader());
    }

    static Class<?> classe(StringBuilder falta, String nome, ClassLoader carregador) {
        try {
            return Class.forName(nome, false, carregador);
        } catch (ClassNotFoundException | LinkageError erro) {
            falta.append("classe_").append(curto(nome)).append(' ');
            return Void.class;
        }
    }

    static void metodo(StringBuilder falta, String classe, String nome, MethodType tipo) {
        String dono;
        try {
            Class<?> c = Class.forName(classe, false, ClassLoader.getSystemClassLoader());
            MethodHandles.Lookup acesso = MethodHandles.privateLookupIn(c, MethodHandles.lookup());
            dono = acesso.revealDirect(acesso.findVirtual(c, nome, tipo)).getDeclaringClass().getName();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            dono = "ausente";
        }
        if (!classe.equals(dono)) {
            falta.append("metodo_").append(curto(classe)).append('.').append(nome).append(':').append(dono).append(' ');
        }
    }

    static void estatico(StringBuilder falta, String classe, String nome, MethodType tipo) {
        estatico(falta, classe, nome, tipo, ClassLoader.getSystemClassLoader());
    }

    static void estatico(StringBuilder falta, String classe, String nome, MethodType tipo, ClassLoader carregador) {
        try {
            Class<?> c = Class.forName(classe, false, carregador);
            MethodHandles.privateLookupIn(c, MethodHandles.lookup()).findStatic(c, nome, tipo);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            falta.append("metodo_").append(curto(classe)).append('.').append(nome).append(":ausente ");
        }
    }

    static Field campo(StringBuilder falta, Class<?> classe, String nome, Class<?> tipo) {
        try {
            Field f = classe.getDeclaredField(nome);
            if (f.getType() != tipo || Modifier.isStatic(f.getModifiers())) {
                throw new NoSuchFieldException(nome + ":" + f.getType().getName());
            }
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            falta.append("campo_").append(curto(classe.getName())).append('.').append(nome).append(' ');
            return null;
        }
    }

    private static String versaoDoZombieBuddy() {
        try {
            Method versao = Class.forName(ZOMBIEBUDDY, false, ClassLoader.getSystemClassLoader()).getMethod("getVersion");
            return String.valueOf(versao.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError erro) {
            return "unknown";
        }
    }

    private static void parar(String razao, String texto) {
        motivo = razao;
        ativo = false;
        recusado = true;
        avisar("stopped: " + texto + "; SMB BODY stays off");
    }

    static void recusar(String razao) {
        if (!recusado) {
            motivo = razao;
            recusado = true;
            avisar("stopped: the game no longer runs a BODY @Patch point (" + razao + "); SMB BODY turns off");
        }
        aplicarRecusa();
    }

    private static void aplicarRecusa() {
        if (recusado && PedFisico.ligado()) {
            PedFisico.ligar(false);
        }
    }

    static void avisar(String texto) {
        System.out.println(PREFIXO + texto);
    }

    private static void evento(String nome, String detalhe) {
        if (dentroDoLimite("evento:" + nome)) {
            avisar("event " + nome + " " + limpo(detalhe));
        }
    }

    private static void erro(String codigo, String detalhe) {
        if (dentroDoLimite("erro:" + codigo)) {
            avisar("error " + codigo + ": " + limpo(detalhe));
        }
    }

    private static boolean dentroDoLimite(String chave) {
        return AVISOS.computeIfAbsent(chave, ignorada -> new AtomicInteger()).incrementAndGet() <= AVISOS_POR_NOME;
    }

    private static String limpo(String texto) {
        if (texto == null || texto.isBlank()) {
            return "unspecified";
        }
        String r = texto.trim().replace('\t', ' ').replace('\r', ' ').replace('\n', ' ');
        return r.length() <= 160 ? r : r.substring(0, 160);
    }

    private static String curto(String nome) {
        return nome.substring(Math.max(nome.lastIndexOf('.'), nome.lastIndexOf('$')) + 1);
    }

    @LuaMethod(name = "smbPedJavaLigar", global = true)
    public static boolean smbPedJavaLigar(boolean ligado, String origem) {
        synchronized (PedEntrada.class) {
            aplicarRecusa();
            if (origem == null || origem.isBlank() || (ligado && (!ativo || recusado))) {
                return false;
            }
            PedFisico.ligar(ligado);
            evento("ped.enabled", "enabled=" + ligado + " source=" + origem);
            return true;
        }
    }

    @LuaMethod(name = "smbPedJavaEstado", global = true)
    public static String smbPedJavaEstado() {
        aplicarRecusa();
        String situacao = recusado ? "no_go" : (ativo ? "ready" : "stopped");
        Map<String, String> valores = new LinkedHashMap<>();
        valores.put("loader", "ZombieBuddy");
        valores.put("version", versaoDoZombieBuddy());
        valores.put("mode", cliente ? "client" : "server");
        valores.put("status", situacao);
        valores.put("enabled", Boolean.toString(PedFisico.ligado()));
        valores.put("noGo", Boolean.toString(recusado));
        valores.put("reason", motivo);
        valores.put("form", "patch");
        valores.put("preloaded", carga);
        valores.put("viewpoint", viewpoint);
        valores.put("patches", PedEncaixe.conferencia());
        valores.put("pieces", PedEncaixe.contas());
        valores.put("skinOrder", CamadasDaPeleV1.ultimaSequencia());
        StringBuilder json = new StringBuilder("{");
        for (Map.Entry<String, String> valor : valores.entrySet()) {
            if (json.length() > 1) {
                json.append(',');
            }
            json.append('"').append(valor.getKey()).append("\":\"").append(valor.getValue().replace('"', '\'')).append('"');
        }
        return json.append('}').toString();
    }

    @LuaMethod(name = "smbPedJavaConferir", global = true)
    public static String smbPedJavaConferir() {
        if (!ativo || recusado) {
            return "parado:" + motivo;
        }
        String resultado = PedEncaixe.cliente() ? PedEncaixe.conferirAgindo() : PedEncaixe.conferirServidor();
        aplicarRecusa();
        return resultado.startsWith("sem_efeito") ? "parado:" + motivo : resultado;
    }
}
