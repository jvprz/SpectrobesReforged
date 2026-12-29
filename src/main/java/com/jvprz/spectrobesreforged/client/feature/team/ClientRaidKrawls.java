package com.jvprz.spectrobesreforged.client.feature.team;

import com.jvprz.spectrobesreforged.common.network.S2CRaidKrawls;

/** The Krawl of the vortex raid the player is in, as last sent by the server. */
public final class ClientRaidKrawls {

    private static S2CRaidKrawls state = S2CRaidKrawls.NONE;

    private ClientRaidKrawls() {}

    public static void apply(S2CRaidKrawls packet) {
        state = packet;
    }

    public static S2CRaidKrawls state() {
        return state;
    }

    public static void clear() {
        state = S2CRaidKrawls.NONE;
    }
}
