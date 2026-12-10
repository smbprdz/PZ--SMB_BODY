package com.simbaproduz.ped.runtime;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLongArray;
import zombie.GameWindow;
import zombie.asset.AssetPath;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.model.AnimationAsset;
import zombie.core.skinnedmodel.model.AnimationAssetManager;
import zombie.core.skinnedmodel.model.FileTask_LoadAnimation;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.jassimp.ProcessedAiScene;

final class PedRoupaClipes {
    static final int PEDIDOS = 0;
    static final int ARQUIVOS = 1;
    static final int CLIPES = 2;
    static final int FALHAS = 3;
    private static final Map<String, AnimationClip> CARREGADOS = new ConcurrentHashMap<>();
    private static final Map<String, Object> TRAVAS = new ConcurrentHashMap<>();
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(4);
    static volatile String motivo = "";

    private PedRoupaClipes() {
    }

    static String nomeDoArquivo(String clipe) {
        int i = clipe.indexOf('_');
        String pasta = i > 0 ? clipe.substring(0, i) : clipe;
        return (pasta + "/" + clipe).toLowerCase(Locale.ENGLISH);
    }

    static AnimationClip carregar(String clipe, ModelMesh malhaDasAnimacoes) {
        AnimationClip ja = CARREGADOS.get(clipe);
        if (ja != null || clipe == null || malhaDasAnimacoes == null || malhaDasAnimacoes.skinningData == null) {
            return ja;
        }
        String arquivo = nomeDoArquivo(clipe);
        synchronized (TRAVAS.computeIfAbsent(arquivo, k -> new Object())) {
            ja = CARREGADOS.get(clipe);
            if (ja != null) {
                return ja;
            }
            CONTAGEM.incrementAndGet(PEDIDOS);
            try {
                AnimationAsset.AnimationAssetParams params = new AnimationAsset.AnimationAssetParams();
                params.animationsMesh = malhaDasAnimacoes;
                AnimationAsset copia = new AnimationAsset(new AssetPath(arquivo), AnimationAssetManager.instance, params);
                Object lido = new FileTask_LoadAnimation(copia, GameWindow.fileSystem, null).call();
                if (lido instanceof ProcessedAiScene cena) {
                    cena.applyToAnimation(copia);
                } else {
                    CONTAGEM.incrementAndGet(FALHAS);
                    motivo = "clipe " + clipe + " sem arquivo " + arquivo;
                    return null;
                }
                CONTAGEM.incrementAndGet(ARQUIVOS);
                if (copia.animationClips != null) {
                    for (Map.Entry<String, AnimationClip> e : copia.animationClips.entrySet()) {
                        if (CARREGADOS.putIfAbsent(e.getKey(), e.getValue()) == null) {
                            CONTAGEM.incrementAndGet(CLIPES);
                        }
                    }
                }
                AnimationClip achado = CARREGADOS.get(clipe);
                if (achado == null) {
                    CONTAGEM.incrementAndGet(FALHAS);
                    motivo = "clipe " + clipe + " fora do arquivo " + arquivo;
                }
                return achado;
            } catch (Throwable erro) {
                CONTAGEM.incrementAndGet(FALHAS);
                motivo = "clipe " + clipe + ": " + erro;
                return null;
            }
        }
    }

    static void zerar() {
        CARREGADOS.clear();
        TRAVAS.clear();
        for (int i = 0; i < CONTAGEM.length(); i++) {
            CONTAGEM.set(i, 0L);
        }
        motivo = "";
    }

    static String resumo() {
        return "clipes_pedidos:" + CONTAGEM.get(PEDIDOS) + ",clipes_arquivos:" + CONTAGEM.get(ARQUIVOS) + ",clipes_lidos:" + CONTAGEM.get(CLIPES)
                + ",clipes_falhas:" + CONTAGEM.get(FALHAS);
    }
}
