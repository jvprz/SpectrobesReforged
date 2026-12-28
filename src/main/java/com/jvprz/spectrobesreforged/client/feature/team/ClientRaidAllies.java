package com.jvprz.spectrobesreforged.client.feature.team;

import com.jvprz.spectrobesreforged.common.network.S2CRaidAllies;
import java.util.List;

/** Fighters of the other players in the current vortex raid, as last sent by the server. */
public final class ClientRaidAllies {

    private static List<S2CRaidAllies.Ally> allies = List.of();

    private ClientRaidAllies() {}

    public static void apply(List<S2CRaidAllies.Ally> list) {
        allies = List.copyOf(list);
    }

    public static List<S2CRaidAllies.Ally> allies() {
        return allies;
    }

    public static void clear() {
        allies = List.of();
    }
}
