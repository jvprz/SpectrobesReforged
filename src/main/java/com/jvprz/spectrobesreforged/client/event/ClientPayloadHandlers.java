package com.jvprz.spectrobesreforged.client.event;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMenu;
import com.jvprz.spectrobesreforged.common.network.S2CExcavationBoard;
import com.jvprz.spectrobesreforged.common.network.S2CExcavationCoop;
import com.jvprz.spectrobesreforged.common.network.S2CGameData;
import com.jvprz.spectrobesreforged.common.network.S2CPrizmodDelta;
import com.jvprz.spectrobesreforged.common.network.S2CPrizmodSnapshot;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import net.minecraft.client.Minecraft;

public final class ClientPayloadHandlers {

    private ClientPayloadHandlers() {}

    private static ClientPrizmodState.Entry client(S2CPrizmodSnapshot.Entry e) {
        return e == null
            ? null
            : new ClientPrizmodState.Entry(
                  e.id(),
                  e.species(),
                  e.color(),
                  e.stage(),
                  e.level(),
                  e.hp(),
                  e.hpCur(),
                  e.atk(),
                  e.def(),
                  e.mineralsFed(),
                  e.mineralHpBonus(),
                  e.mineralAtkBonus(),
                  e.mineralDefBonus(),
                  e.progress(),
                  e.element()
              );
    }

    public static void prizmod(S2CPrizmodSnapshot packet) {
        ClientPrizmodState.setSnapshot(
            packet.box().stream().map(ClientPayloadHandlers::client).toList(),
            packet.team().stream().map(ClientPayloadHandlers::client).toList(),
            client(packet.baby()),
            packet.layout()
        );
    }

    public static void prizmodDelta(S2CPrizmodDelta packet) {
        ClientPrizmodState.applyDelta(
            packet.boxOrder(),
            packet.upserts().stream().map(ClientPayloadHandlers::client).toList(),
            packet.team().stream().map(ClientPayloadHandlers::client).toList(),
            client(packet.baby()),
            packet.layout()
        );
    }

    public static void definitions(S2CGameData packet) {
        SyncedGameData.apply(packet.snapshot());
        var level = Minecraft.getInstance().level;
        if (level != null) for (var entity : level.entitiesForRendering())
            if (entity instanceof KrawlEntity || entity instanceof SpectrobeEntity)
                entity.refreshDimensions();
    }

    public static void excavation(S2CExcavationCoop packet) {
        var player = Minecraft.getInstance().player;
        if (
            player != null &&
            player.containerMenu instanceof
                ExcavationMenu menu &&
            menu.containerId == packet.container()
        ) menu.setCoop(packet.cursors());
    }

    public static void excavationBoard(S2CExcavationBoard packet) {
        var player = Minecraft.getInstance().player;
        if (
            player != null &&
            player.containerMenu instanceof
                ExcavationMenu menu &&
            menu.containerId == packet.container()
        ) menu.applyBoard(packet);
    }
}
