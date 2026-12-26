package com.jvprz.spectrobesreforged.common.feature.prizmod;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.network.S2CPrizmodDelta;
import com.jvprz.spectrobesreforged.common.network.S2CPrizmodIndex;
import com.jvprz.spectrobesreforged.common.network.S2CPrizmodSnapshot;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class PrizmodSync {

    private PrizmodSync() {}

    public static void sync(ServerPlayer player) {
        sync(player, player.getData(ModAttachments.PRIZMOD.get()));
    }

    public static void sync(ServerPlayer player, PrizmodData data) {
        data.restoreProtectedChildren();
        data.recordDiscoveries();
        com.jvprz.spectrobesreforged.common.feature.progression.ModProgression.collections(player, data.discovered());

        var legacy = player.getData(ModAttachments.EXCAVATION.get());
        var all = new java.util.ArrayList<SpectrobeEntry>(data.getBox());
        data.getTeamView().stream().filter(java.util.Objects::nonNull).forEach(all::add);
        data.getBabySlot().ifPresent(all::add);
        for (var entry : all)
            if (!entry.crowned() && legacy.hasCrown(entry.id())) data.replaceEntry(
                entry.id(),
                entry.withProgress(entry.progress().withCrown())
            );

        if (
            all.stream().anyMatch(entry -> entry.crowned() || legacy.hasCrown(entry.id()))
        ) com.jvprz.spectrobesreforged.common.feature.progression.ModProgression.award(player, "crowned_awakening");
        List<S2CPrizmodSnapshot.Entry> box = data.getBox().stream().map(PrizmodSync::toSnapshotEntry).toList();

        List<S2CPrizmodSnapshot.Entry> team = new ArrayList<>(6);

        for (int slot = 0; slot < 6; slot++) {
            S2CPrizmodSnapshot.Entry entry = data.getTeamSlot(slot).map(PrizmodSync::toSnapshotEntry).orElse(null);

            team.add(entry);
        }

        S2CPrizmodSnapshot.Entry baby = data.getBabySlot().map(PrizmodSync::toSnapshotEntry).orElse(null);

        send(player, box, team, baby, data.layout().copy());
        sendIndex(player, data.discovered());
    }

    /** The species index last sent to each player; it only travels when it changed. */
    private static final Map<UUID, Map<String, Integer>> SENT_INDEX = new HashMap<>();

    private static void sendIndex(ServerPlayer player, Map<String, Integer> discovered) {
        if (discovered.equals(SENT_INDEX.get(player.getUUID()))) return;
        var copy = Map.copyOf(discovered);
        SENT_INDEX.put(player.getUUID(), copy);
        PacketDistributor.sendToPlayer(player, new S2CPrizmodIndex(copy));
    }

    /** What this server last sent each connected player; deltas are computed against it. */
    private static final Map<UUID, Sent> SENT = new HashMap<>();

    private record Sent(
        List<UUID> order,
        Map<UUID, S2CPrizmodSnapshot.Entry> entries,
        List<S2CPrizmodSnapshot.Entry> team,
        S2CPrizmodSnapshot.Entry baby,
        PrizmodLayout layout
    ) {
        static Sent of(List<S2CPrizmodSnapshot.Entry> box, List<S2CPrizmodSnapshot.Entry> team,
                S2CPrizmodSnapshot.Entry baby, PrizmodLayout layout) {
            var entries = new HashMap<UUID, S2CPrizmodSnapshot.Entry>(box.size() * 2);
            var order = new ArrayList<UUID>(box.size());
            for (var entry : box) {
                entries.put(entry.id(), entry);
                order.add(entry.id());
            }
            return new Sent(order, entries, new ArrayList<>(team), baby, layout);
        }
    }

    /**
     * Sends a full snapshot the first time (or when most of the box changed) and otherwise only
     * the changes since the previous send. Nothing is sent when nothing changed.
     */
    private static void send(ServerPlayer player, List<S2CPrizmodSnapshot.Entry> box,
            List<S2CPrizmodSnapshot.Entry> team, S2CPrizmodSnapshot.Entry baby, PrizmodLayout layout) {
        var next = Sent.of(box, team, baby, layout);
        var previous = SENT.put(player.getUUID(), next);
        if (previous == null) {
            PacketDistributor.sendToPlayer(player, new S2CPrizmodSnapshot(box, team, baby, layout));
            return;
        }
        var upserts = new ArrayList<S2CPrizmodSnapshot.Entry>();
        for (var entry : box) if (!entry.equals(previous.entries().get(entry.id()))) upserts.add(entry);
        boolean orderChanged = !next.order().equals(previous.order());
        boolean layoutChanged = !layout.equals(previous.layout());
        if (
            upserts.isEmpty() && !orderChanged && !layoutChanged &&
            next.team().equals(previous.team()) && Objects.equals(baby, previous.baby())
        ) return;
        if (upserts.size() * 2 > box.size() && box.size() > 8) {
            PacketDistributor.sendToPlayer(player, new S2CPrizmodSnapshot(box, team, baby, layout));
            return;
        }
        PacketDistributor.sendToPlayer(player, new S2CPrizmodDelta(
            orderChanged ? next.order() : null,
            upserts,
            team,
            baby,
            layoutChanged ? layout : null
        ));
    }

    /** The next sync after a reconnect must be a full snapshot: the client cleared its state. */
    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
        SENT_INDEX.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) {
        SENT.clear();
        SENT_INDEX.clear();
    }

    public static S2CPrizmodSnapshot.Entry toSnapshotEntry(SpectrobeEntry entry) {
        return new S2CPrizmodSnapshot.Entry(
            entry.id(),
            entry.species(),
            entry.color(),
            entry.stage(),
            entry.level(),
            entry.hp(),
            entry.hpCur(),
            entry.atk(),
            entry.def(),
            entry.mineralsFed(),
            entry.mineralHpBonus(),
            entry.mineralAtkBonus(),
            entry.mineralDefBonus(),
            entry.progress(),
            com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry.getByKey(
                entry.species()
            ) == null
                ? "unknown"
                : com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry.getByKey(
                      entry.species()
                  )
                      .type()
                      .name()
                      .toLowerCase(java.util.Locale.ROOT)
        );
    }
}
