package com.jvprz.spectrobesreforged.common.feature.vortex;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.PlayerState;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class VortexEvents {

    private VortexEvents() {}

    private static final TagKey<Block> NATURAL_GROUND = TagKey.create(
        Registries.BLOCK,
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "vortex_ground")
    );

    /** Whether the config lets vortices appear naturally in this dimension. */
    public static boolean naturalDimension(Level level) {
        String id = level.dimension().location().toString();
        return Config.vortexDimensions().stream().anyMatch(id::equals);
    }

    /** Whether the config keeps natural vortices out of the biome at this position (ids or #tags). */
    public static boolean blacklistedBiome(Level level, BlockPos pos) {
        var blacklist = Config.vortexBiomeBlacklist();
        if (blacklist.isEmpty()) return false;
        var biome = level.getBiome(pos);
        for (String entry : blacklist) {
            boolean tag = entry.startsWith("#");
            var id = ResourceLocation.tryParse(tag ? entry.substring(1) : entry);
            if (id == null) continue;
            if (tag ? biome.is(TagKey.create(Registries.BIOME, id)) : biome.is(id)) return true;
        }
        return false;
    }

    public static void restAfterEncounter(ServerPlayer player) {
        PlayerState.of(player).setNextVortexDiscovery(player.serverLevel().getGameTime() + Config.cooldownTicks());
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) for (var dimension : player.server.getAllLevels())
            VortexEncounters.get(dimension).playerDied(player, dimension);
        if (
            event.getEntity() instanceof KrawlEntity mob &&
            mob.level() instanceof ServerLevel level &&
            mob.isFromVortex()
        ) {
            VortexEncounters.get(level).defeated(
                mob.vortex(),
                mob.getUUID()
            );
        }
    }

    /** Raids left behind in unloaded chunks still time out. */
    @SubscribeEvent
    public static void unloadedRaids(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % 20 == 0) VortexEncounters.get(level).tickUnloaded(level, 20);
    }

    @SubscribeEvent
    public static void guardEncounterMob(EntityTickEvent.Post event) {
        if (
            !(event.getEntity() instanceof KrawlEntity mob) ||
            mob.tickCount % 20 != 0 ||
            !(mob.level() instanceof ServerLevel level) ||
            !mob.isFromVortex()
        ) return;
        var encounter = VortexEncounters.get(level).find(
            mob.vortex()
        );
        // A raid whose vortex is unloaded times out in unloadedRaids, which also tells its players.
        if (
            encounter == null ||
            encounter.status() != VortexProgress.Status.ACTIVE ||
            !encounter.members().contains(mob.getUUID())
        ) mob.discard();
    }

    @SubscribeEvent
    public static void pendingRewards(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) VortexEncounters.payPending(
            player
        );
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void raidDrops(net.neoforged.neoforge.event.entity.living.LivingDropsEvent event) {
        if (
            event.getEntity() instanceof KrawlEntity mob &&
            mob.isFromVortex()
        ) event.getDrops().clear();
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void raidExperience(net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent event) {
        if (
            event.getEntity() instanceof KrawlEntity mob &&
            mob.isFromVortex()
        ) event.setDroppedExperience(0);
    }

    @SubscribeEvent
    public static void discover(PlayerTickEvent.Post event) {
        if (
            !(event.getEntity() instanceof ServerPlayer player) ||
            player.tickCount % Config.discoveryTicks() != 0 ||
            player.isCreative() ||
            player.isSpectator() ||
            !player.isAlive()
        ) return;
        ServerLevel level = player.serverLevel();
        // The cheap checks first; the campfire search walks the block entities of the nearby chunks.
        if (
            !Config.naturalVortices() ||
            !naturalDimension(level) ||
            level.getDifficulty() == Difficulty.PEACEFUL ||
            !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
        ) return;
        long pause = PlayerState.of(player).nextVortexDiscovery();
        long soulCut = Config.cooldownTicks() * 2L / 3;
        // Even a soul campfire cannot end the pause yet: no need to look for fires.
        if (level.getGameTime() < pause - soulCut) return;
        if (VortexSafety.afk(player) || VortexSafety.enclosed(player)) return;
        var fires = VortexSafety.fires(level, player.blockPosition());
        // A lit soul campfire shortens the personal pause to a third.
        if (fires.attracting()) pause -= soulCut;
        if (
            level.getGameTime() < pause ||
            VortexEncounters.companionSuppressed(player) ||
            !level.canSeeSky(player.blockPosition()) ||
            blacklistedBiome(level, player.blockPosition()) ||
            VortexSafety.inSafeZone(player, player.blockPosition()) ||
            level.random.nextDouble() >= VortexSafety.discoveryChance(level, player, fires)
        ) return;
        if (
            !level
                .getEntitiesOfClass(
                    KrawlVortexEntity.class,
                    player.getBoundingBox().inflate(VortexRules.NEARBY_VORTEX_RADIUS)
                )
                .isEmpty()
        ) return;
        int loadedVortices = 0;
        for (var entity : level.getAllEntities()) {
            if (entity instanceof KrawlVortexEntity && ++loadedVortices >= Config.maxVortices()) return;
        }
        for (int attempt = 0; attempt < VortexRules.SITE_ATTEMPTS; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2;
            double distance =
                VortexRules.MIN_SPAWN_DISTANCE +
                level.random.nextInt(VortexRules.MAX_SPAWN_DISTANCE - VortexRules.MIN_SPAWN_DISTANCE + 1);
            BlockPos column = BlockPos.containing(
                player.getX() + Math.cos(angle) * distance,
                player.getY(),
                player.getZ() + Math.sin(angle) * distance
            );
            if (!level.hasChunkAt(column)) continue;
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (
                !level.getBlockState(pos.below()).is(NATURAL_GROUND) ||
                !level.getFluidState(pos).isEmpty() ||
                !level.canSeeSky(pos) ||
                blacklistedBiome(level, pos) ||
                VortexSafety.inAnySafeZone(level, pos)
            ) continue;
            boolean clear = true;
            for (int y = 0; y < 3; y++) if (!level.getBlockState(pos.above(y)).isAir()) clear = false;
            if (!clear) continue;
            var vortex = ModEntities.KRAWL_VORTEX.get().create(level);
            if (vortex == null) return;
            vortex.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
            if (
                level.getWorldBorder().isWithinBounds(pos) &&
                level.noCollision(vortex) &&
                level
                    .players()
                    .stream()
                    .noneMatch(
                        p ->
                            !p.isSpectator() &&
                            p.distanceToSqr(vortex) <
                                VortexRules.PLAYER_EXCLUSION_RADIUS * VortexRules.PLAYER_EXCLUSION_RADIUS
                    ) &&
                level.addFreshEntity(vortex)
            ) {
                level.playSound(
                    null, pos, ModSounds.sfx("vortex.appear"),
                    net.minecraft.sounds.SoundSource.HOSTILE, 1F, 1F
                );
                player.displayClientMessage(Component.translatable("message.spectrobesreforged.vortex.appeared"), true);
                restAfterEncounter(player);
                return;
            }
        }
    }
}
