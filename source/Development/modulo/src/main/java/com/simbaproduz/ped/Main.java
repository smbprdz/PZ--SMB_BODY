package com.simbaproduz.ped;

import com.simbaproduz.ped.hospedar.Hospedar;
import zombie.network.GameServer;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        if (!GameServer.server) {
            Hospedar.candidatar();
        }
        PedEntrada.iniciar();
    }
}
