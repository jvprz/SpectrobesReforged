package com.jvprz.spectrobesreforged.common.feature.spectrobe.data;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.Nullable;

/**
 * What the mod remembers about a player outside the Prizmod: who is out with them, the ability charge, the scanner
 * recharge and the pause between vortex discoveries. Only the scanner recharge survives death or leaving the End;
 * everything else starts over, as before this was an attachment.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class PlayerState {

    public static final Codec<PlayerState> CODEC = RecordCodecBuilder.create(i -> i.group(
        UUIDUtil.CODEC.optionalFieldOf("active_companion").forGetter(s -> Optional.ofNullable(s.activeCompanion)),
        UUIDUtil.CODEC.optionalFieldOf("active_member").forGetter(s -> Optional.ofNullable(s.activeMember)),
        UUIDUtil.CODEC.optionalFieldOf("deployed_fighter").forGetter(s -> Optional.ofNullable(s.deployedFighter)),
        Codec.INT.optionalFieldOf("ability_charge", 0).forGetter(s -> s.abilityCharge),
        Codec.LONG.optionalFieldOf("scan_ready_at", 0L).forGetter(s -> s.scanReadyAt),
        Codec.INT.optionalFieldOf("scan_duration", 0).forGetter(s -> s.scanDuration),
        Codec.LONG.optionalFieldOf("next_vortex_discovery", 0L).forGetter(s -> s.nextVortexDiscovery)
    ).apply(i, (companion, member, fighter, charge, ready, duration, vortex) -> {
        var s = new PlayerState();
        s.activeCompanion = companion.orElse(null);
        s.activeMember = member.orElse(null);
        s.deployedFighter = fighter.orElse(null);
        s.abilityCharge = charge;
        s.scanReadyAt = ready;
        s.scanDuration = duration;
        s.nextVortexDiscovery = vortex;
        return s;
    }));

    /** The child following the player (entity UUID). */
    @Nullable
    private UUID activeCompanion;
    /** The team member out fighting (Prizmod entry id). */
    @Nullable
    private UUID activeMember;
    /** The entity of the team member out fighting. */
    @Nullable
    private UUID deployedFighter;
    private int abilityCharge;
    private long scanReadyAt;
    private int scanDuration;
    private long nextVortexDiscovery;

    public static PlayerState of(Player player) {
        return player.getData(ModAttachments.PLAYER.get());
    }

    @Nullable
    public UUID activeCompanion() {
        return activeCompanion;
    }

    public void setActiveCompanion(@Nullable UUID id) {
        activeCompanion = id;
    }

    @Nullable
    public UUID activeMember() {
        return activeMember;
    }

    public void setActiveMember(@Nullable UUID id) {
        activeMember = id;
    }

    @Nullable
    public UUID deployedFighter() {
        return deployedFighter;
    }

    public void setDeployedFighter(@Nullable UUID id) {
        deployedFighter = id;
    }

    public int abilityCharge() {
        return abilityCharge;
    }

    public void setAbilityCharge(int charge) {
        abilityCharge = charge;
    }

    public long scanReadyAt() {
        return scanReadyAt;
    }

    public int scanDuration() {
        return scanDuration;
    }

    public void setScan(long readyAt, int duration) {
        scanReadyAt = readyAt;
        scanDuration = duration;
    }

    public long nextVortexDiscovery() {
        return nextVortexDiscovery;
    }

    public void setNextVortexDiscovery(long gameTime) {
        nextVortexDiscovery = gameTime;
    }

    // ---------------------------------------------------------------------------------------------
    // Older versions kept these in the player's persistent data
    // ---------------------------------------------------------------------------------------------

    private static final String LEGACY_COMPANION = "PrizmodActiveCompanion", LEGACY_CHARGE = "SpectrobeAbilityCharge",
        LEGACY_SCAN_READY = "SpectrobesScanReadyAt", LEGACY_SCAN_DURATION = "SpectrobesScanRecharge",
        LEGACY_VORTEX = "SpectrobesNextVortexDiscovery";

    /** Moves the values an older version kept in persistent data into this state, and removes them there. */
    public void migrate(CompoundTag legacy) {
        if (legacy.hasUUID(LEGACY_COMPANION)) activeCompanion = legacy.getUUID(LEGACY_COMPANION);
        if (legacy.hasUUID(SaveKeys.ACTIVE_MEMBER)) activeMember = legacy.getUUID(SaveKeys.ACTIVE_MEMBER);
        if (legacy.hasUUID(SaveKeys.DEPLOYED_FIGHTER)) deployedFighter = legacy.getUUID(SaveKeys.DEPLOYED_FIGHTER);
        if (legacy.contains(LEGACY_CHARGE)) abilityCharge = legacy.getInt(LEGACY_CHARGE);
        if (legacy.contains(LEGACY_SCAN_READY)) setScan(legacy.getLong(LEGACY_SCAN_READY), legacy.getInt(LEGACY_SCAN_DURATION));
        if (legacy.contains(LEGACY_VORTEX)) nextVortexDiscovery = legacy.getLong(LEGACY_VORTEX);
        for (String key : new String[] {LEGACY_COMPANION, SaveKeys.ACTIVE_MEMBER, SaveKeys.DEPLOYED_FIGHTER,
            LEGACY_CHARGE, LEGACY_SCAN_READY, LEGACY_SCAN_DURATION, LEGACY_VORTEX}) legacy.remove(key);
    }

    /** Before anything else reads it on login. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        of(event.getEntity()).migrate(event.getEntity().getPersistentData());
    }

    /** After NeoForge has copied attachments: keep only the scanner recharge, as before. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void clone(PlayerEvent.Clone event) {
        var old = of(event.getOriginal());
        var fresh = new PlayerState();
        fresh.setScan(old.scanReadyAt, old.scanDuration);
        event.getEntity().setData(ModAttachments.PLAYER.get(), fresh);
    }
}
