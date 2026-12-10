package com.simbaproduz.ped.runtime;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLongArray;
import zombie.GameTime;
import zombie.characters.BodyDamage.BodyDamage;
import zombie.characters.BodyDamage.BodyPart;
import zombie.characters.IsoPlayer;
import zombie.characters.IsoZombie;
import zombie.characters.Stats;
import zombie.inventory.types.HandWeapon;
import zombie.iso.IsoCell;
import zombie.iso.IsoGridSquare;
import zombie.iso.objects.GridSquareEdge;
import zombie.iso.objects.IsoDoor;
import zombie.iso.objects.IsoThumpable;
import zombie.network.GameClient;

public final class PedRostoVigia {
    static final double INTERVALO_S = 0.25;
    static final float PERTO = 4.0f;
    static final float PORTA_PERTO = 2.5f;
    static final float ZUMBI_LONGE = 12.0f;
    static final int VISTO = 1;
    static final int PERTINHO = 2;
    static final int ARMADO = 4;
    static final int TODOS = VISTO | PERTINHO | ARMADO;
    static final int OUTROS = 16;
    static final int PORTAS = 8;
    static final String MAOS = "BareHands";
    private static final Olho[] OLHOS = {new Olho(), new Olho(), new Olho(), new Olho()};
    private static final AtomicLongArray CONTAGEM = new AtomicLongArray(4);
    static final String JOGADORES_DO_CLIENTE = "getPlayers";
    private static final MethodHandle JOGADORES = procurarJogadoresDoCliente();

    private PedRostoVigia() {
    }

    static final class Olho {
        Object dono;
        double proxima = -1e9;
        int curativos = -1;
        int nPortas;
        final Object[] portas = new Object[PORTAS];
        final boolean[] norte = new boolean[PORTAS];
        final int[] px = new int[PORTAS];
        final int[] py = new int[PORTAS];
        final int[] pz = new int[PORTAS];
        int nOutros;
        Object[] outros = new Object[OUTROS];
        int[] estado = new int[OUTROS];
        Object[] novos = new Object[OUTROS];
        int[] estadoNovo = new int[OUTROS];
    }

    static int maior(int a, int b) {
        return PedRostoVivo.REACAO_PESO[b] > PedRostoVivo.REACAO_PESO[a] ? b : a;
    }

    static int doOutro(int antes, int agora) {
        if ((agora & TODOS) == TODOS && (antes & TODOS) != TODOS) {
            return PedRostoVivo.R_DESCONFIANCA;
        }
        if ((agora & TODOS) == (VISTO | PERTINHO) && (antes & VISTO) == 0) {
            return PedRostoVivo.R_SURPRESA;
        }
        return PedRostoVivo.R_NADA;
    }

    static boolean curou(int antes, int agora) {
        return antes >= 0 && agora > antes;
    }

    static boolean ladosOpostos(boolean norte, int x, int y, float ax, float ay, float bx, float by) {
        return norte ? ay < y != by < y : ax < x != bx < x;
    }

    static boolean aberta(Object porta) {
        if (porta instanceof IsoDoor d) {
            return d.IsOpen();
        }
        return porta instanceof IsoThumpable t && t.isDoor() && t.IsOpen();
    }

    static int curativos(Olho o, IsoPlayer p) {
        BodyDamage corpo = p.getBodyDamage();
        if (corpo == null) {
            return PedRostoVivo.R_NADA;
        }
        List<BodyPart> partes = corpo.getBodyParts();
        int n = 0;
        for (int k = 0; k < partes.size(); k++) {
            n += partes.get(k).bandaged() ? 1 : 0;
        }
        int antes = o.curativos;
        o.curativos = n;
        return curou(antes, n) ? PedRostoVivo.R_ALIVIO : PedRostoVivo.R_NADA;
    }

    static boolean zumbisDoOutroLado(IsoPlayer p, IsoCell celula, boolean norte, int x, int y, int z) {
        List<IsoZombie> zumbis = celula.getZombieList();
        float cx = x + (norte ? 0.5f : 0.0f);
        float cy = y + (norte ? 0.0f : 0.5f);
        for (int k = 0; k < zumbis.size(); k++) {
            IsoZombie zumbi = zumbis.get(k);
            if (zumbi == null || zumbi.isDead() || Math.abs(zumbi.getZ() - z) >= 1.0f) {
                continue;
            }
            float dx = zumbi.getX() - cx;
            float dy = zumbi.getY() - cy;
            if (dx * dx + dy * dy <= ZUMBI_LONGE * ZUMBI_LONGE && ladosOpostos(norte, x, y, p.getX(), p.getY(), zumbi.getX(), zumbi.getY())) {
                return true;
            }
        }
        return false;
    }

    static void guardar(Olho o, Object porta, boolean norte, IsoGridSquare q) {
        if (o.nPortas >= PORTAS || !aberta(porta)) {
            return;
        }
        int k = o.nPortas++;
        o.portas[k] = porta;
        o.norte[k] = norte;
        o.px[k] = q.getX();
        o.py[k] = q.getY();
        o.pz[k] = q.getZ();
    }

    static int portas(Olho o, IsoPlayer p) {
        IsoGridSquare aqui = p.getCurrentSquare();
        IsoCell celula = p.getCell();
        int evento = PedRostoVivo.R_NADA;
        for (int k = 0; k < o.nPortas; k++) {
            float dx = p.getX() - o.px[k];
            float dy = p.getY() - o.py[k];
            if (!aberta(o.portas[k]) && dx * dx + dy * dy <= PORTA_PERTO * PORTA_PERTO && celula != null
                    && zumbisDoOutroLado(p, celula, o.norte[k], o.px[k], o.py[k], o.pz[k])) {
                evento = PedRostoVivo.R_ALIVIO;
            }
            o.portas[k] = null;
        }
        o.nPortas = 0;
        if (aqui == null || celula == null) {
            return evento;
        }
        int x = aqui.getX();
        int y = aqui.getY();
        int z = aqui.getZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                IsoGridSquare q = celula.getGridSquare(x + dx, y + dy, z);
                if (q != null) {
                    guardar(o, q.getDoor(GridSquareEdge.NORTH), true, q);
                    guardar(o, q.getDoor(GridSquareEdge.WEST), false, q);
                }
            }
        }
        return evento;
    }

    static boolean armado(IsoPlayer outro) {
        return outro.getPrimaryHandItem() instanceof HandWeapon arma && !MAOS.equals(arma.getType());
    }

    static int estado(boolean visivel, float d2, float dz, float vista, boolean armado) {
        int e = visivel && d2 <= vista * vista ? VISTO : 0;
        if (d2 <= PERTO * PERTO && Math.abs(dz) < 1.0f) {
            e |= PERTINHO;
        }
        return armado ? e | ARMADO : e;
    }

    static int estadoDe(IsoPlayer p, IsoPlayer outro, int indice) {
        float dx = outro.getX() - p.getX();
        float dy = outro.getY() - p.getY();
        boolean visivel = indice >= 0 && indice < outro.isVisibleToPlayer.length && outro.isVisibleToPlayer[indice];
        return estado(visivel, dx * dx + dy * dy, outro.getZ() - p.getZ(), GameTime.getInstance().getViewDist(), armado(outro));
    }

    static int antes(Olho o, Object outro) {
        for (int k = 0; k < o.nOutros; k++) {
            if (o.outros[k] == outro) {
                return o.estado[k];
            }
        }
        return 0;
    }

    static MethodHandle procurarJogadoresDoCliente() {
        try {
            return MethodHandles.publicLookup().unreflect(GameClient.class.getMethod(JOGADORES_DO_CLIENTE))
                    .asType(MethodType.methodType(List.class, GameClient.class));
        } catch (ReflectiveOperationException | RuntimeException erro) {
            System.out.println("[SMB PED] rosto: GameClient." + JOGADORES_DO_CLIENTE + " ausente (" + erro + "); o rosto nao reage a outros jogadores");
            return null;
        }
    }

    static List<?> jogadoresDoCliente(GameClient cliente) {
        MethodHandle chamada = JOGADORES;
        if (chamada == null || cliente == null) {
            return List.of();
        }
        try {
            return (List<?>) chamada.invokeExact(cliente);
        } catch (RuntimeException | Error erro) {
            throw erro;
        } catch (Throwable erro) {
            throw new IllegalStateException(erro);
        }
    }

    static int outros(Olho o, IsoPlayer p) {
        int evento = PedRostoVivo.R_NADA;
        int n = 0;
        if (GameClient.client) {
            List<?> lista = jogadoresDoCliente(GameClient.instance);
            int indice = p.getIndex();
            for (int k = 0; k < lista.size() && n < OUTROS; k++) {
                IsoPlayer outro = (IsoPlayer) lista.get(k);
                if (outro == null || outro == p || outro.isDead()) {
                    continue;
                }
                int e = estadoDe(p, outro, indice);
                evento = maior(evento, doOutro(antes(o, outro), e));
                o.novos[n] = outro;
                o.estadoNovo[n] = e;
                n++;
            }
        }
        Object[] velhos = o.outros;
        int[] estados = o.estado;
        o.outros = o.novos;
        o.estado = o.estadoNovo;
        o.novos = velhos;
        o.estadoNovo = estados;
        for (int k = 0; k < o.nOutros; k++) {
            o.novos[k] = null;
        }
        o.nOutros = n;
        return evento;
    }

    public static boolean vigiar(IsoPlayer p) {
        if (p == null || !PedRostoVivo.ligado() || p.isDead()) {
            return false;
        }
        int i = p.getIndex();
        if (i < 0 || i >= OLHOS.length) {
            return false;
        }
        Olho o = OLHOS[i];
        double agora = PedRosto.relogio();
        if (o.dono != p) {
            o.dono = p;
            o.curativos = -1;
            o.nPortas = 0;
            o.nOutros = 0;
            o.proxima = -1e9;
        }
        if (agora < o.proxima) {
            return false;
        }
        o.proxima = agora + INTERVALO_S;
        try {
            int evento = maior(curativos(o, p), maior(portas(o, p), outros(o, p)));
            Stats s = p.getStats();
            PedRostoVivo.oculto(p, s != null && s.getNumChasingZombies() > 0 && s.getNumVisibleZombies() == 0);
            if (evento != PedRostoVivo.R_NADA) {
                PedRostoVivo.pedirDeFora(p, evento);
                CONTAGEM.incrementAndGet(1);
            }
            CONTAGEM.incrementAndGet(0);
            return true;
        } catch (RuntimeException erro) {
            CONTAGEM.incrementAndGet(2);
            return false;
        }
    }

    static String contagem() {
        return String.format(Locale.ROOT, "vigias=%d;vigia_eventos=%d;vigia_falhas=%d", CONTAGEM.get(0), CONTAGEM.get(1), CONTAGEM.get(2));
    }
}
