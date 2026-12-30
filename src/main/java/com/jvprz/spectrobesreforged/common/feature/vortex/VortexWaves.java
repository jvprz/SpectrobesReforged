package com.jvprz.spectrobesreforged.common.feature.vortex;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity;
import com.jvprz.spectrobesreforged.common.feature.krawl.KrawlRegistry;
import com.jvprz.spectrobesreforged.common.feature.krawl.ai.KrawlAttack;
import com.jvprz.spectrobesreforged.common.feature.krawl.factory.KrawlFactory;
import com.jvprz.spectrobesreforged.common.feature.team.TeamDeploy;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** The Krawl waves of a vortex raid: placing a wave around a player, its entrance, and clearing up afterwards. */
public final class VortexWaves {

    /** Krawl in each player's wave. */
    public static final int SIZE = 3;

    private VortexWaves() {}

    /**
     * A wave of {@link #SIZE} Krawl of one family for this player, placed on free ground around them and not yet
     * added to the level: a bigger leader and two followers, mixed differently every time. Empty if they do not fit.
     */
    public static List<KrawlEntity> prepare(ServerLevel level, ServerPlayer player, String krawlKey, UUID vortex) {
        if (KrawlRegistry.getByKey(krawlKey) == null) return List.of();
        var candidates = KrawlRegistry.all().stream()
            .filter(k -> k.ai().aggressive())
            .map(k -> new VortexRules.Candidate(k.key(), k.family(), k.element().name().toLowerCase(Locale.ROOT),
                !KrawlAttack.of(k.ai().type()).melee()))
            .toList();
        var keys = VortexRules.wave(krawlKey, candidates, level.random::nextInt).all();
        var wave = new ArrayList<KrawlEntity>();
        for (int attempt = 0; attempt < 24 && wave.size() < SIZE; attempt++) {
            double angle = (attempt * Math.PI * 2) / 8;
            // Far enough to see them coming, close enough to stay one fight.
            double radius = 5.5 + (attempt / 8) * 0.8;
            BlockPos column = BlockPos.containing(
                player.getX() + Math.cos(angle) * radius,
                player.getY(),
                player.getZ() + Math.sin(angle) * radius
            );
            if (!level.hasChunkAt(column)) continue;
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos feet = column.offset(0, dy, 0);
                var ground = level.getBlockState(feet.below()).getCollisionShape(level, feet.below());
                if (ground.isEmpty() || !level.getWorldBorder().isWithinBounds(feet)) continue;
                double surface = feet.below().getY() + ground.max(Direction.Axis.Y);
                var definition = KrawlRegistry.getByKey(keys.get(wave.size()));
                if (definition == null) continue;
                var mob = KrawlFactory.create(level, definition);
                mob.moveTo(feet.getX() + 0.5, surface, feet.getZ() + 0.5, 0, 0);
                if (
                    !level.getFluidState(BlockPos.containing(mob.position())).isEmpty() ||
                    !level.noCollision(mob) ||
                    level
                        .getEntitiesOfClass(KrawlEntity.class, mob.getBoundingBox().inflate(0.3))
                        .stream()
                        .anyMatch(other -> other.isAlive() && !other.isRemoved()) ||
                    wave
                        .stream()
                        .anyMatch(other -> other.getBoundingBox().inflate(0.3).intersects(mob.getBoundingBox()))
                ) continue;
                // The first Krawl placed is the wave's leader.
                if (wave.isEmpty()) mob.setLeader(true);
                if (!level.noCollision(mob)) continue;
                mob.setPersistenceRequired();
                mob.setTarget(player);
                mob.holdAttacks(KrawlEntity.EMERGE_TICKS);
                mob.setVortex(vortex);
                wave.add(mob);
                break;
            }
        }
        return wave.size() == SIZE ? wave : List.of();
    }

    /** The wave emerges in a burst of vortex gas and a ring in the vortex's colour. */
    public static void emerge(ServerLevel level, List<KrawlEntity> wave, DustParticleOptions trail) {
        for (var mob : wave) {
            level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + mob.getBbHeight() * .5, mob.getZ(), 40, .4, mob.getBbHeight() * .4, .4, .3);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + .2, mob.getZ(), 12, .35, .1, .35, .02);
            level.playSound(null, mob.blockPosition(), ModSounds.sfx("vortex.appear"), SoundSource.HOSTILE, .6F, 1.3F);
            for (int i = 0; i < 10; i++) {
                double angle = (i * Math.PI) / 5;
                level.sendParticles(trail, mob.getX() + .62 * Math.cos(angle), mob.getY() + .09, mob.getZ() + .62 * Math.sin(angle), 1, 0, 0, 0, 0);
            }
        }
    }

    /** However the raid ends: its Krawl go, and the team members that came out to help go back into the Prizmod. */
    public static void cleanup(ServerLevel level, VortexProgress progress) {
        for (var id : progress.members()) {
            var mob = level.getEntity(id);
            if (mob != null) mob.discard();
        }
        for (var participant : progress.participants()) {
            var player = level.getServer().getPlayerList().getPlayer(participant.id());
            if (player != null) TeamDeploy.returnAfterRaid(player);
        }
    }
}
