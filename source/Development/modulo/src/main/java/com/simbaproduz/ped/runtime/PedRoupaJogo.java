package com.simbaproduz.ped.runtime;

import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import org.lwjgl.util.vector.Matrix4f;
import org.lwjgl.util.vector.Quaternion;
import org.lwjgl.util.vector.Vector3f;
import zombie.ZomboidFileSystem;
import zombie.core.math.PZMath;
import zombie.core.skinnedmodel.HelperFunctions;
import zombie.core.skinnedmodel.ModelManager;
import zombie.core.skinnedmodel.animation.AnimationClip;
import zombie.core.skinnedmodel.animation.Keyframe;
import zombie.core.skinnedmodel.model.ModelMesh;
import zombie.core.skinnedmodel.model.SkinningData;
import zombie.core.skinnedmodel.population.ClothingItem;
import zombie.core.skinnedmodel.population.OutfitManager;

class PedRoupaJogo implements PedRoupaGancho.FonteDaRegua {
    static final String MASCARAS = "media/textures/Body/Masks";
    static final String[][] FILHAS = {{"torso", "chest", "waist"}, {"pelvis", "belt", "crotch"}};
    static final int ZONA_BOB = 986;
    static final int ZONA_KATE = 1277;
    static final Object[][] POSES = {
            {"repouso", "", 0.0}, {"parado", "@Idle", 0.0}, {"andar", "@Walk", 0.25}, {"rifle", "Bob_IdleAimRifle", 0.0},
            {"golpe", "Bob_AttackBat01_Hit", 0.25}, {"bracos erguidos", "Bob_EmoteSurrender", 0.5},
            {"sint_T", "#0", 0.0}, {"sint_caidos", "#1", 0.0}, {"sint_andar", "#2", 0.0}, {"sint_erguidos", "#3", 0.0},
            {"frente_real", "Bob_Attack1Hand03_CritHit", 0.4}, {"sint_torcer", "#5", 0.0},
            {"parado@0.25", "@Idle", 0.25}, {"parado@0.50", "@Idle", 0.5}, {"parado@0.75", "@Idle", 0.75},
            {"andar@0.00", "@Walk", 0.0}, {"andar@0.50", "@Walk", 0.5}, {"andar@0.75", "@Walk", 0.75},
            {"correr@0.00", "@Run", 0.0}, {"correr@0.25", "@Run", 0.25}, {"correr@0.50", "@Run", 0.5}, {"correr@0.75", "@Run", 0.75},
            {"sprint@0.00", "Bob_Sprint", 0.0}, {"sprint@0.25", "Bob_Sprint", 0.25}, {"sprint@0.50", "Bob_Sprint", 0.5},
            {"sprint@0.75", "Bob_Sprint", 0.75}, {"rifle@0.50", "Bob_IdleAimRifle", 0.5}, {"pistola@0.00", "Bob_IdleAimHandgun", 0.0},
            {"pistola@0.50", "Bob_IdleAimHandgun", 0.5}, {"golpe1m@0.00", "Bob_Attack1Hand01_Hit", 0.0},
            {"golpe1m@0.25", "Bob_Attack1Hand01_Hit", 0.25}, {"golpe1m@0.50", "Bob_Attack1Hand01_Hit", 0.5},
            {"golpe1m@0.75", "Bob_Attack1Hand01_Hit", 0.75}, {"golpe2m@0.00", "Bob_Attack2H_Heavy01_Hit", 0.0},
            {"golpe2m@0.25", "Bob_Attack2H_Heavy01_Hit", 0.25}, {"golpe2m@0.50", "Bob_Attack2H_Heavy01_Hit", 0.5},
            {"golpe2m@0.75", "Bob_Attack2H_Heavy01_Hit", 0.75}, {"agachado@0.00", "Bob_IdleLowSneak", 0.0},
            {"agachado@0.50", "Bob_IdleLowSneak", 0.5}, {"sentado@0.00", "Bob_SitGround_ActionIdle", 0.0},
            {"sentado@0.50", "Bob_SitGround_ActionIdle", 0.5}};
    private final Map<String, PedRoupaRegua.Alfa> alfas = new ConcurrentHashMap<>();
    private final Map<String, List<PedRoupaRegua.Item>> itens = new ConcurrentHashMap<>();
    private final Map<String, Map<String, double[]>> poses = new ConcurrentHashMap<>();
    volatile String motivo = "";

    @Override
    public PedRoupaRegua.Base base(boolean mulher, PedRoupa.Esqueleto esq) {
        List<String[]> hier = new ArrayList<>();
        for (int b = 0; b < esq.nomes.length; b++) {
            hier.add(new String[]{esq.nomes[b], esq.pai[b] >= 0 ? esq.nomes[esq.pai[b]] : null});
        }
        return new PedRoupaRegua.Base(esq, hier, mulher, mulher ? PedRoupaRegua.ombroDoEsqueleto(esq) : null, false);
    }

    @Override
    public List<Map<String, double[]>> poses(PedRoupaRegua.Base bs, double kg, double forca) {
        List<Map<String, double[]>> out = new ArrayList<>();
        for (Object[] p : POSES) {
            String c = (String) p[1];
            double fase = (Double) p[2];
            if (c.isEmpty()) {
                out.add(PedRoupaRegua.sRepouso(bs, kg, forca));
            } else if (c.startsWith("#")) {
                out.add(PedRoupaRegua.porNome(bs.esq, PedRoupa.matrizes(bs.esq, Integer.parseInt(c.substring(1)), kg, forca, false)));
            } else {
                String nome = c.startsWith("@") ? (bs.mulher ? "Kate_" : "Bob_") + c.substring(1) : c;
                Map<String, double[]> A = pose(nome, fase);
                if (A == null) {
                    motivo = "clipe " + nome + " indisponivel" + (PedRoupaClipes.motivo.isEmpty() ? "" : " (" + PedRoupaClipes.motivo + ")");
                    return null;
                }
                Map<String, double[]> copia = new HashMap<>();
                for (Map.Entry<String, double[]> e : A.entrySet()) {
                    copia.put(e.getKey(), e.getValue().clone());
                }
                out.add(PedRoupaRegua.sDaPose(bs, copia, pais(), kg, forca));
            }
        }
        return out;
    }

    volatile Map<String, String> pais;

    private Map<String, String> pais() {
        return pais;
    }

    Map<String, double[]> pose(String clipe, double fase) {
        String chave = clipe + "@" + fase;
        Map<String, double[]> m = poses.get(chave);
        if (m != null) {
            return m;
        }
        try {
            AnimationClip ac = ModelManager.instance.getAnimationClip(clipe);
            Field f = ModelManager.class.getDeclaredField("animModel");
            f.setAccessible(true);
            ModelMesh mm = (ModelMesh) f.get(ModelManager.instance);
            if (ac == null && mm != null && mm.skinningData != null) {
                ac = PedRoupaClipes.carregar(clipe, mm);
                if (ac == null) {
                    motivo = PedRoupaClipes.motivo;
                }
            }
            if (ac == null || mm == null || mm.skinningData == null) {
                return null;
            }
            Map<String, String> ps = new HashMap<>();
            Map<String, double[]> out = poseDoClipe(ac, mm.skinningData, fase, ps);
            pais = ps;
            poses.put(chave, out);
            return out;
        } catch (Throwable e) {
            motivo = "clipe " + clipe + ": " + e;
            return null;
        }
    }

    static Map<String, double[]> poseDoClipe(AnimationClip ac, SkinningData sd, double fase, Map<String, String> ps) {
        {
            int n = sd.skeletonHierarchy.size();
            String[] nomes = new String[n];
            for (Map.Entry<String, Integer> e : sd.boneIndices.entrySet()) {
                if (e.getValue() >= 0 && e.getValue() < n) {
                    nomes[e.getValue()] = e.getKey();
                }
            }
            float t = (float) (fase * ac.getDuration());
            Matrix4f[] mundo = new Matrix4f[n];
            Map<String, double[]> out = new HashMap<>();
            for (int i = 0; i < n; i++) {
                Keyframe[] kf = ac.getKeyframesForBone(i, null);
                Matrix4f local;
                if (kf == null || kf.length == 0) {
                    local = new Matrix4f(sd.bindPose.get(i));
                } else {
                    int a = 0;
                    for (int k = 0; k < kf.length; k++) {
                        if (kf[k].time <= t) {
                            a = k;
                        }
                    }
                    int b = Math.min(a + 1, kf.length - 1);
                    float s = kf[b].time > kf[a].time ? (t - kf[a].time) / (kf[b].time - kf[a].time) : 0f;
                    s = Math.max(0f, Math.min(1f, s));
                    Quaternion q = PZMath.slerp(new Quaternion(), kf[a].rotation, kf[b].rotation, s);
                    Vector3f pos = PZMath.lerp(new Vector3f(), kf[a].position, kf[b].position, s);
                    Vector3f esc = kf[a].scale != null && kf[b].scale != null ? PZMath.lerp(new Vector3f(), kf[a].scale, kf[b].scale, s)
                            : new Vector3f(1f, 1f, 1f);
                    local = HelperFunctions.CreateFromQuaternionPositionScale(pos, q, esc, new Matrix4f());
                }
                int pai = sd.skeletonHierarchy.get(i);
                mundo[i] = pai >= 0 && pai < i ? Matrix4f.mul(local, mundo[pai], new Matrix4f()) : local;
                if (nomes[i] != null) {
                    Matrix4f w = mundo[i];
                    out.put(nomes[i], new double[]{w.m00, w.m01, w.m02, w.m03, w.m10, w.m11, w.m12, w.m13, w.m20, w.m21, w.m22, w.m23, w.m30,
                            w.m31, w.m32, w.m33});
                    ps.put(nomes[i], pai >= 0 && pai < n ? nomes[pai] : null);
                }
            }
            return out;
        }
    }

    @Override
    public PedRoupaRegua.Corpo corpo(PedRoupaRegua.Base bs, boolean mulher, PedRoupaGancho.Captura normal, double[] dCm) {
        if (normal == null || normal.uv == null) {
            motivo = "corpo sem UV";
            return null;
        }
        PedRoupaRegua.Alfa pele = alfa("media/textures/Body/" + (mulher ? "FemaleBody03" : "MaleBody03") + ".png");
        if (pele == null) {
            motivo = "textura da pele indisponivel";
            return null;
        }
        double[] v = new double[normal.u.length];
        for (int k = 0; k < v.length; k++) {
            v[k] = normal.u[k] + dCm[k] / PedRoupa.CM;
        }
        int esperada = mulher ? ZONA_KATE : ZONA_BOB;
        for (int vira = 0; vira < 2; vira++) {
            int nf = normal.f.length / 3;
            double[] fuv = new double[6 * nf];
            for (int t = 0; t < nf; t++) {
                for (int k = 0; k < 3; k++) {
                    int i = normal.f[3 * t + k];
                    fuv[6 * t + 2 * k] = normal.uv[2 * i];
                    fuv[6 * t + 2 * k + 1] = vira == 0 ? normal.uv[2 * i + 1] : 1.0 - normal.uv[2 * i + 1];
                }
            }
            PedRoupaRegua.Corpo c = new PedRoupaRegua.Corpo(bs.esq, v, normal.f, fuv, normal.ossos, normal.osso, normal.peso, pele);
            if (Math.abs(c.idx.length - esperada) <= esperada / 50) {
                return c;
            }
        }
        motivo = "zona da regua fora do esperado (" + esperada + ")";
        return null;
    }

    @Override
    public List<PedRoupaRegua.Item> itens(String caminho, boolean mulher) {
        String base = basename(caminho);
        String chave = (mulher ? "F:" : "M:") + base;
        List<PedRoupaRegua.Item> l = itens.get(chave);
        if (l != null) {
            return l;
        }
        l = new ArrayList<>();
        try {
            Field f = OutfitManager.class.getDeclaredField("cachedClothingItems");
            f.setAccessible(true);
            Map<?, ?> tab = (Map<?, ?>) f.get(OutfitManager.instance);
            List<Object> entradas = new ArrayList<>(tab.values());
            for (Object en : entradas) {
                Field fi = en.getClass().getDeclaredField("item");
                fi.setAccessible(true);
                ClothingItem it = (ClothingItem) fi.get(en);
                if (it == null) {
                    continue;
                }
                String mod = mulher ? it.femaleModel : it.maleModel;
                if (mod == null || mod.trim().isEmpty() || "null".equalsIgnoreCase(mod.trim()) || !basename(mod).equals(base)) {
                    continue;
                }
                List<String> partes = new ArrayList<>();
                if (it.masks != null) {
                    for (Integer m : it.masks) {
                        if (m == null || m < 0 || m >= PedRoupaRegua.PARTES.length) {
                            continue;
                        }
                        String pt = PedRoupaRegua.PARTES[m];
                        boolean filha = false;
                        for (String[] fl : FILHAS) {
                            if (fl[0].equals(pt)) {
                                for (int k = 1; k < fl.length; k++) {
                                    if (!partes.contains(fl[k])) {
                                        partes.add(fl[k]);
                                    }
                                }
                                filha = true;
                            }
                        }
                        if (!filha && !partes.contains(pt)) {
                            partes.add(pt);
                        }
                    }
                }
                String pasta = it.masksFolder != null && !it.masksFolder.trim().isEmpty() ? it.masksFolder.trim() : MASCARAS;
                PedRoupaRegua.Alfa[] imgs = new PedRoupaRegua.Alfa[partes.size()];
                for (int k = 0; k < imgs.length; k++) {
                    imgs[k] = alfa(pasta + "/" + partes.get(k) + ".png");
                    if (imgs[k] == null) {
                        imgs[k] = alfa(MASCARAS + "/" + partes.get(k) + ".png");
                    }
                }
                l.add(new PedRoupaRegua.Item(imgs));
            }
        } catch (Throwable e) {
            motivo = "itens: " + e;
            return null;
        }
        itens.put(chave, l);
        return l;
    }

    @Override
    public long[] assinaturaDasMascaras(boolean mulher) {
        try {
            Field f = OutfitManager.class.getDeclaredField("cachedClothingItems");
            f.setAccessible(true);
            Map<?, ?> tab = (Map<?, ?>) f.get(OutfitManager.instance);
            List<String> linhas = new ArrayList<>();
            for (Object en : new ArrayList<>(tab.values())) {
                Field fi = en.getClass().getDeclaredField("item");
                fi.setAccessible(true);
                ClothingItem it = (ClothingItem) fi.get(en);
                if (it == null) {
                    continue;
                }
                String mod = mulher ? it.femaleModel : it.maleModel;
                if (mod == null || mod.trim().isEmpty()) {
                    continue;
                }
                linhas.add(basename(mod) + "|" + it.masks + "|" + it.masksFolder);
            }
            java.util.Collections.sort(linhas);
            PedRoupaHash h = new PedRoupaHash();
            h.inteiro(linhas.size());
            for (String s : linhas) {
                h.texto(s);
            }
            return h.valor();
        } catch (Throwable e) {
            motivo = "assinatura das mascaras: " + e;
            return null;
        }
    }

    static String basename(String c) {
        if (c == null) {
            return "";
        }
        String s = c.trim().toLowerCase(Locale.ROOT);
        int bar = s.indexOf('|');
        if (bar >= 0) {
            s = s.substring(0, bar);
        }
        s = s.replace('\\', '/');
        s = s.substring(s.lastIndexOf('/') + 1);
        return s.endsWith(".x") ? s.substring(0, s.length() - 2) : s;
    }

    String arquivoDe(String relativo) {
        return ZomboidFileSystem.instance.getString(relativo);
    }

    PedRoupaRegua.Alfa alfa(String relativo) {
        PedRoupaRegua.Alfa a = alfas.get(relativo);
        if (a != null) {
            return a;
        }
        try {
            String abs = arquivoDe(relativo);
            File arq = new File(abs);
            if (!arq.isFile()) {
                return null;
            }
            BufferedImage im = ImageIO.read(arq);
            if (im == null) {
                return null;
            }
            int w = im.getWidth();
            int h = im.getHeight();
            boolean[] op = new boolean[w * h];
            boolean temAlfa = im.getColorModel().hasAlpha();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    op[y * w + x] = !temAlfa || ((im.getRGB(x, y) >>> 24) & 0xFF) > 128;
                }
            }
            a = new PedRoupaRegua.Alfa(w, h, op);
            alfas.put(relativo, a);
            return a;
        } catch (Throwable e) {
            return null;
        }
    }
}
