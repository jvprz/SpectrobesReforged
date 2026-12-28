package com.jvprz.spectrobesreforged.common.feature.vortex;

import java.util.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/** Persistent participant identities and terminal claim markers prevent re-entry duplication. */
public final class VortexEncounters extends SavedData {

    private static final Factory<VortexEncounters> FACTORY = new Factory<>(
        VortexEncounters::new,
        VortexEncounters::load,
        null
    );
    private final Map<UUID, VortexProgress> encounters = new HashMap<>();

    public static VortexEncounters get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "spectrobesreforged_vortices");
    }

    public VortexProgress find(UUID id) {
        return encounters.get(id);
    }

    public boolean hasActiveEnemies(UUID player) {
        return encounters
            .values()
            .stream()
            .anyMatch(p -> p.containsPlayer(player) && p.status() == VortexProgress.Status.ACTIVE && p.remaining() > 0);
    }

    public boolean hasActiveRaid(UUID player) {
        return encounters
            .values()
            .stream()
            .anyMatch(p -> p.containsPlayer(player) && p.status() == VortexProgress.Status.ACTIVE);
    }

    public static boolean companionSuppressed(ServerPlayer player) {
        for (var level : player.server.getAllLevels()) if (get(level).hasActiveEnemies(player.getUUID())) return true;
        return false;
    }

    public static boolean inActiveRaid(ServerPlayer player) {
        for (var level : player.server.getAllLevels()) if (get(level).hasActiveRaid(player.getUUID())) return true;
        return false;
    }

    public boolean begin(UUID id, VortexProgress progress) {
        if (encounters.putIfAbsent(id, progress) != null) return false;
        setDirty();
        return true;
    }

    public void defeated(UUID id, UUID mob) {
        var p = find(id);
        if (p != null && p.defeated(mob)) setDirty();
    }

    public void playerDied(ServerPlayer player, ServerLevel level) {
        for (var entry : encounters.entrySet())
            if (entry.getValue().died(player.getUUID())) {
                setDirty();
                if (
                    entry.getValue().status() == VortexProgress.Status.CANCELLED &&
                    level.getEntity(entry.getKey()) instanceof
                        com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity vortex
                ) vortex.finishEncounter(entry.getValue());
            }
    }

    public static void payPending(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        for (var level : player.server.getAllLevels()) {
            var data = get(level);
            for (var raid : data.encounters.values())
                if (raid.claim(player.getUUID())) {
                    data.setDirty();
                    VortexRewards.give(player, raid);
                }
        }
    }

    /**
     * Raids whose vortex is not loaded (its owner went far away) still run their clock, so an abandoned raid is
     * cancelled after the usual absence limit instead of staying active forever. Finished raids with nothing left to
     * claim are forgotten. Called every {@code step} ticks.
     */
    public void tickUnloaded(ServerLevel level, int step) {
        boolean changed = false;
        for (var it = encounters.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            var progress = entry.getValue();
            if (level.getEntity(entry.getKey()) != null) continue;
            if (progress.status() == VortexProgress.Status.ACTIVE) {
                progress.advance(step, Set.of());
                changed = true;
                if (progress.status() != VortexProgress.Status.ACTIVE) abandoned(level, progress);
                continue;
            }
            boolean unclaimed = progress.status() == VortexProgress.Status.COMPLETED &&
                progress.participants().stream().anyMatch(p -> !p.claimed());
            if (!unclaimed) {
                it.remove();
                changed = true;
            }
        }
        if (changed) setDirty();
    }

    /** An active raid seen from an admin command: where its ledger lives, its vortex's id and its progress. */
    public record ActiveRaid(ServerLevel level, UUID vortex, VortexProgress progress) {}

    /** Every active raid across all levels. */
    public static List<ActiveRaid> activeRaids(net.minecraft.server.MinecraftServer server) {
        var result = new ArrayList<ActiveRaid>();
        for (var level : server.getAllLevels())
            get(level).encounters.forEach((id, progress) -> {
                if (progress.status() == VortexProgress.Status.ACTIVE) result.add(new ActiveRaid(level, id, progress));
            });
        return result;
    }

    /**
     * Cancels a raid as if it failed: Krawl and vortex go away (when loaded), its players are told, rest and get their
     * team member back. Returns false when it was not active.
     */
    public static boolean cancel(ActiveRaid raid) {
        var progress = raid.progress();
        if (progress.status() != VortexProgress.Status.ACTIVE) return false;
        progress.cancel();
        get(raid.level()).setDirty();
        if (raid.level().getEntity(raid.vortex()) instanceof
            com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity vortex) vortex.finishEncounter(progress);
        else abandoned(raid.level(), progress);
        return true;
    }

    /** Cancels every active raid the player takes part in; returns how many. */
    public static int cancelFor(net.minecraft.server.MinecraftServer server, UUID player) {
        int count = 0;
        for (var raid : activeRaids(server)) if (raid.progress().containsPlayer(player) && cancel(raid)) count++;
        return count;
    }

    /** An abandoned raid ends like a failed one: its Krawl go away and its players are told. */
    private static void abandoned(ServerLevel level, VortexProgress progress) {
        for (var id : progress.members()) {
            var mob = level.getEntity(id);
            if (mob != null) mob.discard();
        }
        for (var participant : progress.participants()) {
            var player = level.getServer().getPlayerList().getPlayer(participant.id());
            if (player == null) continue;
            VortexEvents.restAfterEncounter(player);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.spectrobesreforged.vortex.cancelled"), false);
            com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat.returnAfterRaid(player, false);
        }
    }

    static VortexEncounters load(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new VortexEncounters();
        var entries = tag.getList("Encounters", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) try {
            var e = entries.getCompound(i);
            var mobs = e.getList("Members", Tag.TAG_COMPOUND);
            var members = new ArrayList<UUID>();
            var defeated = new ArrayList<UUID>();
            for (int j = 0; j < mobs.size(); j++) {
                var m = mobs.getCompound(j);
                var id = m.getUUID("Id");
                members.add(id);
                if (m.getBoolean("Defeated")) defeated.add(id);
            }
            UUID owner = e.getUUID("Owner");
            var status = VortexProgress.Status.valueOf(e.getString("Status"));
            var players = new ArrayList<VortexProgress.Participant>();
            if (e.contains("Participants", Tag.TAG_LIST)) {
                var list = e.getList("Participants", Tag.TAG_COMPOUND);
                for (int j = 0; j < list.size(); j++) {
                    var p = list.getCompound(j);
                    players.add(
                        new VortexProgress.Participant(
                            p.getUUID("Id"),
                            p.getInt("Deaths"),
                            p.getBoolean("Fallen"),
                            p.getBoolean("Claimed")
                        )
                    );
                }
            } else players.add(
                new VortexProgress.Participant(owner, 0, false, status == VortexProgress.Status.COMPLETED)
            );
            var progress = VortexProgress.restored(
                owner,
                members,
                defeated,
                players,
                status,
                e.getInt("Elapsed"),
                e.getInt("Absent")
            );
            data.encounters.put(e.getUUID("Id"), progress);
        } catch (IllegalArgumentException ignored) {
            /* Malformed entries never authorize rewards. */
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var entries = new ListTag();
        encounters.forEach((id, p) -> {
            var e = new CompoundTag();
            e.putUUID("Id", id);
            e.putUUID("Owner", p.owner());
            e.putString("Status", p.status().name());
            e.putInt("Elapsed", p.elapsed());
            e.putInt("Absent", p.absent());
            // Copy the defeated snapshot once per raid, not once per enemy.
            var defeated = p.defeated();
            var members = new ListTag();
            for (UUID mob : p.members()) {
                var member = new CompoundTag();
                member.putUUID("Id", mob);
                member.putBoolean("Defeated", defeated.contains(mob));
                members.add(member);
            }
            e.put("Members", members);
            var players = new ListTag();
            for (var member : p.participants()) {
                var a = new CompoundTag();
                a.putUUID("Id", member.id());
                a.putInt("Deaths", member.deaths());
                a.putBoolean("Fallen", member.fallen());
                a.putBoolean("Claimed", member.claimed());
                players.add(a);
            }
            e.put("Participants", players);
            entries.add(e);
        });
        tag.put("Encounters", entries);
        return tag;
    }
}
