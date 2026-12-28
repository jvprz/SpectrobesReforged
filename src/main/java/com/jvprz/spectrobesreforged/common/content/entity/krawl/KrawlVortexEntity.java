package com.jvprz.spectrobesreforged.common.content.entity.krawl;

import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.feature.krawl.KrawlRegistry;
import com.jvprz.spectrobesreforged.common.feature.krawl.factory.KrawlFactory;
import com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeManager;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexClimate;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexEncounters;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexEvents;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexProgress;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexRules;
import com.jvprz.spectrobesreforged.common.registry.ModParticles;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class KrawlVortexEntity extends Entity implements GeoEntity {

    private final net.minecraft.server.level.ServerBossEvent raidBar;
    private final java.util.Map<java.util.UUID, Long> joinRetry = new java.util.HashMap<>();
    public static final String ENCOUNTER_TAG = "SpectrobesVortex";
    private static final EntityDataAccessor<Boolean> ACTIVE = SynchedEntityData.defineId(
        KrawlVortexEntity.class,
        EntityDataSerializers.BOOLEAN
    );
    private static final DustParticleOptions VIOLET_MOTE = new DustParticleOptions(
        new Vector3f(0.42F, 0.16F, 0.62F),
        0.5F
    );
    private static final EntityDataAccessor<Boolean> CHASING = SynchedEntityData.defineId(
        KrawlVortexEntity.class,
        EntityDataSerializers.BOOLEAN
    );
    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation CHASE_ANIMATION = RawAnimation.begin().thenLoop("chase");
    private static final RawAnimation CATCH_ANIMATION = RawAnimation.begin().thenPlayAndHold("catch");
    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
            new AnimationController<>(this, "vortex", 0, state ->
                state.setAndContinue(
                    entityData.get(ACTIVE)
                        ? CATCH_ANIMATION
                        : entityData.get(CHASING)
                          ? CHASE_ANIMATION
                          : IDLE_ANIMATION
                )
            )
        );
    }

    private int idleTicks;
    private int dissolveTicks;
    private int contactCooldown;
    private ServerPlayer chaseTarget;
    private static final EntityDataAccessor<String> TRAIL_ELEMENT = SynchedEntityData.defineId(
        KrawlVortexEntity.class,
        EntityDataSerializers.STRING
    );
    private static final DustParticleOptions CORONA_TRAIL = new DustParticleOptions(
        new Vector3f(.96F, .36F, .18F),
        .8F
    );
    private static final DustParticleOptions AURORA_TRAIL = new DustParticleOptions(
        new Vector3f(.29F, .85F, .47F),
        .8F
    );
    private static final DustParticleOptions FLASH_TRAIL = new DustParticleOptions(new Vector3f(.32F, .69F, 1F), .8F);
    private String krawlKey = "";

    /** Forces the Krawl this vortex releases (blovant, viblova or blova) instead of the one of its biome. */
    public void setKrawlKey(String key) {
        if (VortexRules.supported(key)) krawlKey = key;
    }
    private int warningCooldown;
    /** Ticks spent chasing, in total; past {@link VortexRules#CHASE_GIVE_UP_TICKS} the vortex gives up. */
    private int chaseTicks;
    private int interpolationSteps;
    private Vec3 interpolationTarget = Vec3.ZERO;

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        if (!level().isClientSide) {
            super.lerpTo(x, y, z, yaw, pitch, steps);
            return;
        }
        interpolationTarget = new Vec3(x, y, z);
        interpolationSteps = Math.max(1, steps);
    }

    public KrawlVortexEntity(EntityType<? extends KrawlVortexEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        raidBar = level.isClientSide
            ? null
            : new net.minecraft.server.level.ServerBossEvent(
                  Component.translatable("message.spectrobesreforged.vortex.raid_bar", 1),
                  net.minecraft.world.BossEvent.BossBarColor.RED,
                  net.minecraft.world.BossEvent.BossBarOverlay.NOTCHED_10
              );
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ACTIVE, false);
        builder.define(CHASING, false);
        builder.define(TRAIL_ELEMENT, "");
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return isAlive() && !entityData.get(ACTIVE);
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (
            !level().isClientSide &&
            !entityData.get(ACTIVE) &&
            source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow
        ) {
            level().playSound(
                null,
                blockPosition(),
                ModSounds.sfx("vortex.deflect"),
                SoundSource.HOSTILE,
                .85F,
                .9F + random.nextFloat() * .2F
            );
        }
        // AbstractArrow handles a rejected hit with vanilla shield reversal and 20% momentum.
        // Keeping this path also preserves piercing, pickup and client synchronization rules.
        return false;
    }

    public float dissolveProgress(float partialTick) {
        return entityData.get(ACTIVE) ? Math.min(1.0F, (dissolveTicks + partialTick) / 16.0F) : 0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        idleTicks = tag.getInt("IdleTicks");
        krawlKey = VortexRules.supported(tag.getString("KrawlKey")) ? tag.getString("KrawlKey") : "";
        chaseTicks = tag.getInt("ChaseTicks");
        entityData.set(ACTIVE, tag.getBoolean("EncounterStarted"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("IdleTicks", idleTicks);
        tag.putString("KrawlKey", krawlKey);
        tag.putInt("ChaseTicks", chaseTicks);
        tag.putBoolean("EncounterStarted", entityData.get(ACTIVE));
    }

    private void start(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        var ledger = VortexEncounters.get(level);
        if (ledger.find(getUUID()) != null) {
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.vortex.busy"), true);
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.vortex.peaceful"), true);
            return;
        }
        if (
            player.isCreative() || !player.isAlive() || player.isSpectator() || VortexEncounters.inActiveRaid(player)
        ) return;
        // The origin fixes the wave: luring the same vortex across a biome border cannot reroll it.
        if (krawlKey.isEmpty()) krawlKey = VortexClimate.krawl(level.getBiome(blockPosition()));
        var definition = KrawlRegistry.getByKey(krawlKey);
        if (definition == null) {
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.vortex.unavailable"), true);
            return;
        }
        var wave = prepareWave(level, player);
        if (wave.size() != 3) {
            blocked(player);
            return;
        }
        var progress = new VortexProgress(player.getUUID(), wave.stream().map(Entity::getUUID).toList());
        if (!ledger.begin(getUUID(), progress)) return;
        for (var mob : wave) {
            if (!level.addFreshEntity(mob)) {
                progress.cancel();
                ledger.setDirty();
                cleanup(level, progress);
                blocked(player);
                discard();
                return;
            }
        }
        markWave(level, wave);
        SpectrobeManager.despawnBabyEverywhere(player.server, player);
        // The first team member able to fight comes out to help.
        com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat.deployLead(player);
        moveTo(player.getX(), player.getY(), player.getZ(), 0, 0);
        setDeltaMovement(Vec3.ZERO);
        chaseTarget = null;
        entityData.set(ACTIVE, true);
        level.playSound(null, player.blockPosition(), ModSounds.sfx("vortex.raid_start"), SoundSource.HOSTILE, 0.9F, 1.0F);
        player.displayClientMessage(Component.translatable("message.spectrobesreforged.vortex.started"), false);
        joinNearby(level, progress);
        raidBar.addPlayer(player);
        raidBar.setProgress(1);
        raidBar.setName(Component.translatable("message.spectrobesreforged.vortex.raid_bar", progress.playerCount()));
    }

    private java.util.List<KrawlEntity> prepareWave(ServerLevel level, ServerPlayer player) {
        if (krawlKey.isEmpty()) krawlKey = VortexClimate.krawl(level.getBiome(blockPosition()));
        if (KrawlRegistry.getByKey(krawlKey) == null) return java.util.List.of();
        // One family per wave: a bigger leader and two followers, mixed differently every time.
        var candidates = KrawlRegistry.all().stream()
            .filter(k -> k.ai().aggressive())
            .map(k -> new VortexRules.Candidate(k.key(), k.family(), k.element().name().toLowerCase(java.util.Locale.ROOT),
                !com.jvprz.spectrobesreforged.common.feature.krawl.ai.KrawlAttack.of(k.ai().type()).melee()))
            .toList();
        var keys = VortexRules.wave(krawlKey, candidates, level.random::nextInt).all();
        var wave = new ArrayList<KrawlEntity>();
        for (int attempt = 0; attempt < 24 && wave.size() < 3; attempt++) {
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
                mob.getPersistentData().putUUID(ENCOUNTER_TAG, getUUID());
                wave.add(mob);
                break;
            }
        }
        return wave.size() == 3 ? wave : java.util.List.of();
    }

    private boolean eligible(ServerPlayer player) {
        return (
            player.isAlive() &&
            !player.isSpectator() &&
            !player.isCreative() &&
            player.level() == level() &&
            player.distanceToSqr(this) <= 32 * 32
        );
    }

    private void joinNearby(ServerLevel level, VortexProgress progress) {
        if (progress.remaining() == 0) return;
        for (var candidate : level.players()) tryJoinRaid(candidate);
    }

    public boolean tryJoinRaid(ServerPlayer candidate) {
        if (!(level() instanceof ServerLevel level)) return false;
        var progress = VortexEncounters.get(level).find(getUUID());
        if (
            progress == null ||
            progress.status() != VortexProgress.Status.ACTIVE ||
            progress.remaining() == 0 ||
            !eligible(candidate) ||
            progress.containsPlayer(candidate.getUUID()) ||
            progress.playerCount() >= VortexProgress.MAX_PARTICIPANTS ||
            VortexEncounters.inActiveRaid(candidate) ||
            joinRetry.getOrDefault(candidate.getUUID(), 0L) > level.getGameTime()
        ) return false;
        joinRetry.put(candidate.getUUID(), level.getGameTime() + 20);
        var wave = prepareWave(level, candidate);
        if (wave.size() != 3) return false;
        var added = new ArrayList<KrawlEntity>();
        for (var mob : wave) {
            if (!level.addFreshEntity(mob)) break;
            added.add(mob);
        }
        if (added.size() != 3 || !progress.join(candidate.getUUID(), wave.stream().map(Entity::getUUID).toList())) {
            added.forEach(Entity::discard);
            return false;
        }
        markWave(level, added);
        SpectrobeManager.despawnBabyEverywhere(candidate.server, candidate);
        com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat.deployLead(candidate);
        candidate.displayClientMessage(Component.translatable("message.spectrobesreforged.vortex.joined"), false);
        VortexEncounters.get(level).setDirty();
        return true;
    }

    private void updateRaid(ServerLevel level, VortexProgress progress) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) progress.cancel();
        if (progress.status() != VortexProgress.Status.ACTIVE) {
            finishEncounter(progress);
            return;
        }
        if (tickCount % 20 == 0) joinNearby(level, progress);
        var nearby = new java.util.HashSet<java.util.UUID>();
        for (var player : level.players())
            if (eligible(player) && progress.containsPlayer(player.getUUID())) nearby.add(player.getUUID());
        progress.advance(1, nearby);
        if (tickCount % 5 == 0) {
            var watchers = new java.util.HashSet<ServerPlayer>();
            for (var player : level.players())
                if (
                    player.isAlive() &&
                    !player.isSpectator() &&
                    progress.containsPlayer(player.getUUID()) &&
                    player.distanceToSqr(this) <= 64 * 64
                ) watchers.add(player);
            for (var previous : java.util.Set.copyOf(raidBar.getPlayers()))
                if (!watchers.contains(previous)) raidBar.removePlayer(previous);
            watchers.forEach(raidBar::addPlayer);
            raidBar.setName(
                Component.translatable("message.spectrobesreforged.vortex.raid_bar", progress.playerCount())
            );
            raidBar.setProgress(progress.remaining() / (float) progress.memberCount());
        }
        VortexEncounters.get(level).setDirty();
        if (progress.status() != VortexProgress.Status.ACTIVE) finishEncounter(progress);
    }

    public void finishEncounter(VortexProgress progress) {
        if (progress.status() == VortexProgress.Status.ACTIVE || !(level() instanceof ServerLevel level)) return;
        if (raidBar != null) raidBar.removeAllPlayers();
        for (var participant : progress.participants()) {
            var player = level.getServer().getPlayerList().getPlayer(participant.id());
            if (player == null) continue;
            VortexEvents.restAfterEncounter(player);
            if (progress.status() == VortexProgress.Status.COMPLETED) VortexEncounters.payPending(player);
            else {
                player.displayClientMessage(
                    Component.translatable("message.spectrobesreforged.vortex.cancelled"),
                    false
                );
                player.playNotifySound(ModSounds.sfx("vortex.failed"), SoundSource.HOSTILE, .8F, 1F);
            }
        }
        level.playSound(null, blockPosition(), ModSounds.sfx("vortex.vanish"), SoundSource.HOSTILE, .9F, 1F);
        if (progress.status() == VortexProgress.Status.COMPLETED) {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + .55, getZ(), 22, .65, .45, .65, .04);
            level.sendParticles(trailColor(), getX(), getY() + .3, getZ(), 18, .52, .25, .52, .025);
        }
        cleanup(level, progress);
        discard();
    }

    private void blocked(Player player) {
        contactCooldown = 60;
        player.displayClientMessage(Component.translatable("message.spectrobesreforged.vortex.blocked"), true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (interpolationSteps > 0) {
                Vec3 step = interpolationTarget.subtract(position()).scale(1.0 / interpolationSteps);
                setPos(position().add(step));
                interpolationSteps--;
            }
            if (entityData.get(ACTIVE)) {
                dissolveTicks = Math.min(16, dissolveTicks + 1);
            } else if (tickCount % 100 == 0) {
                level().playLocalSound(
                    getX(),
                    getY(),
                    getZ(),
                    ModSounds.sfx("vortex.hum"),
                    SoundSource.HOSTILE,
                    0.35F,
                    0.95F + random.nextFloat() * 0.1F,
                    false
                );
            }
            if (!entityData.get(ACTIVE) || dissolveTicks < 16) {
                spawnSurfaceMotes();
            }
            if (!entityData.get(ACTIVE)) {
                spawnGroundDust();
                if (tickCount % 2 == 0) {
                    double angle = particlePhase;
                    level().addParticle(
                        trailColor(),
                        getX() + Math.cos(angle) * .66,
                        getY() + .28,
                        getZ() + Math.sin(angle) * .66,
                        0,
                        .025,
                        0
                    );
                }
            }
            return;
        }
        if (!(level() instanceof ServerLevel level)) return;
        if (krawlKey.isEmpty()) krawlKey = VortexClimate.krawl(level.getBiome(blockPosition()));
        entityData.set(TRAIL_ELEMENT, VortexRules.element(krawlKey));
        var ledger = VortexEncounters.get(level);
        var progress = ledger.find(getUUID());
        if (progress == null) {
            // A vortex saved mid-encounter whose ledger entry is gone would otherwise stay invisible
            // (fully dissolved on clients) yet keep pursuing and triggering new encounters.
            if (entityData.get(ACTIVE)) {
                discard();
                return;
            }
            idleTicks++;
            if (idleTicks >= 24000) {
                level.playSound(null, blockPosition(), ModSounds.sfx("vortex.vanish"), SoundSource.HOSTILE, .9F, 1F);
                discard();
                return;
            }
            if (contactCooldown > 0) contactCooldown--;
            if (warningCooldown > 0) warningCooldown--;
            double beforeY = getY();
            pursue(level);
            // Do not undo a deliberate ledge climb with a downward settle on the same tick.
            if (!entityData.get(ACTIVE) && getY() <= beforeY + 0.0001) settleToGround(level);
            return;
        }
        entityData.set(ACTIVE, true);
        updateRaid(level, progress);
    }

    private DustParticleOptions trailColor() {
        return switch (entityData.get(TRAIL_ELEMENT)) {
            case "corona" -> CORONA_TRAIL;
            case "aurora" -> AURORA_TRAIL;
            case "flash" -> FLASH_TRAIL;
            default -> VIOLET_MOTE;
        };
    }

    private void markWave(ServerLevel level, java.util.List<KrawlEntity> wave) {
        for (var mob : wave) {
            // They emerge in a burst of vortex gas, then hold their attacks for a moment.
            level.sendParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + mob.getBbHeight() * .5, mob.getZ(), 40, .4, mob.getBbHeight() * .4, .4, .3);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + .2, mob.getZ(), 12, .35, .1, .35, .02);
            level.playSound(null, mob.blockPosition(), ModSounds.sfx("vortex.appear"), SoundSource.HOSTILE, .6F, 1.3F);
            for (int i = 0; i < 10; i++) {
                double angle = (i * Math.PI) / 5;
                level.sendParticles(
                    trailColor(),
                    mob.getX() + .62 * Math.cos(angle),
                    mob.getY() + .09,
                    mob.getZ() + .62 * Math.sin(angle),
                    1,
                    0,
                    0,
                    0,
                    0
                );
            }
        }
    }

    // The exported negative Y turn becomes a positive Y rotation in GeckoLib.
    // In the X/Z plane that means decreasing atan2(z, x).
    public double particleTurn() {
        return -2 * Math.PI / (entityData.get(ACTIVE) ? 16 : entityData.get(CHASING) ? 60 : 120);
    }

    private double particlePhase;

    private void spawnSurfaceMotes() {
        particlePhase = (particlePhase + particleTurn()) % (2 * Math.PI);
        var viewer = level().getNearestPlayer(this, 48);
        if (viewer == null || entityData.get(ACTIVE)) return;
        boolean nearby = viewer.distanceToSqr(this) < 24 * 24;
        int count = ClientConfig.particles(nearby ? 6 : 2);
        for (int i = 0; i < count; i++) {
            double height = (i + random.nextDouble()) / count;
            double angle = particlePhase + 2 * Math.PI * ((tickCount + i) % 3 / 3.0 + height * .74);
            double radius = .09 + Math.pow(height, 1.4) * .98;
            level().addParticle(
                (tickCount + i) % 3 == 0 ? ModParticles.VORTEX_SHADOW_GAS.get() : ModParticles.VORTEX_GAS.get(),
                getX() + Math.cos(angle) * radius,
                getY() + height * 2.62,
                getZ() + Math.sin(angle) * radius,
                getId(), height, angle
            );
        }
        if (nearby || tickCount % 4 == 0) spawnSuction();
    }

    private void spawnSuction() {
        boolean chase = entityData.get(CHASING);
        if (!chase && tickCount % 2 != 0) return;
        int count = ClientConfig.particles(3);
        for (int i = 0; i < count; i++) {
            double angle = particlePhase + (tickCount + i) % 3 * (2 * Math.PI / 3) + random.nextDouble() * .32;
            double radius = (chase ? 3.0 : 2.25) + random.nextDouble() * .85;
            double x = getX() + Math.cos(angle) * radius;
            double z = getZ() + Math.sin(angle) * radius;
            double y = getY() + .12 + random.nextDouble() * .32;
            if (!level().getBlockState(BlockPos.containing(x, y, z)).isAir()) continue;
            // Local provider parameters: negative height selects intake and carries the launch radius.
            level().addParticle(ModParticles.VORTEX_GAS.get(), x, y, z, getId(), -radius, angle);
        }
    }


    private void spawnGroundDust() {
        double dx = getX() - xo;
        double dz = getZ() - zo;
        if (dx * dx + dz * dz < 0.00001 || tickCount % 2 != 0) return;
        BlockPos ground = BlockPos.containing(getX(), getY() - 0.15, getZ());
        var state = level().getBlockState(ground);
        if (
            state.getRenderShape() == RenderShape.INVISIBLE ||
            state.getCollisionShape(level(), ground).isEmpty() ||
            state.getCollisionShape(level(), ground).max(Direction.Axis.Y) + ground.getY() < getY() - 0.2
        ) return;
        for (int i = 0; i < ClientConfig.particles(3); i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            level().addParticle(
                new BlockParticleOption(ParticleTypes.BLOCK, state),
                getX() + Math.cos(angle) * 0.22,
                getY() + 0.06,
                getZ() + Math.sin(angle) * 0.22,
                -dx * 2 + Math.cos(angle) * 0.05,
                0.06 + random.nextDouble() * 0.04,
                -dz * 2 + Math.sin(angle) * 0.05
            );
        }
    }

    private boolean settleToGround(ServerLevel level) {
        // Gravity is disabled for the floating visual, so settle independently of pursuit.
        if (getY() < level.getMinBuildHeight() - 4) {
            discard();
            return true;
        }
        AABB below = getBoundingBox().move(0, -0.03, 0);
        BlockPos min = BlockPos.containing(below.minX, below.minY, below.minZ);
        BlockPos max = BlockPos.containing(below.maxX, below.minY, below.maxZ);
        if (!level.hasChunkAt(min) || !level.hasChunkAt(max)) return true;
        if (!level.noCollision(this, below)) return false;
        // Entity movement clips the descent against actual collision shapes, including slabs.
        move(MoverType.SELF, new Vec3(0, -0.12, 0));
        return true;
    }

    private void pursue(ServerLevel level) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            entityData.set(CHASING, false);
            return;
        }
        if (
            tickCount % 10 == 0 ||
            chaseTarget == null ||
            !chaseTarget.isAlive() ||
            chaseTarget.level() != level ||
            chaseTarget.isSpectator()
        ) {
            var nearest = level
                .players()
                .stream()
                .filter(
                    p ->
                        p.isAlive() &&
                        !p.isCreative() &&
                        !p.isSpectator() &&
                        p.distanceToSqr(this) <= VortexRules.DETECTION_RADIUS * VortexRules.DETECTION_RADIUS &&
                        !com.jvprz.spectrobesreforged.common.feature.vortex.VortexSafety.enclosed(p) &&
                        !com.jvprz.spectrobesreforged.common.feature.vortex.VortexSafety.inSafeZone(p, p.blockPosition())
                )
                .min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(this)))
                .orElse(null);
            if (nearest != null) chaseTarget = nearest;
            else if (
                chaseTarget == null ||
                !chaseTarget.isAlive() ||
                chaseTarget.isSpectator() ||
                chaseTarget.level() != level ||
                chaseTarget.distanceToSqr(this) > VortexRules.RETENTION_RADIUS * VortexRules.RETENTION_RADIUS
            ) chaseTarget = null;
        }
        // A player who reaches home (their safe zone) or gets under a roof or into a cave is left alone.
        if (
            chaseTarget != null &&
            (com.jvprz.spectrobesreforged.common.feature.vortex.VortexSafety.inSafeZone(chaseTarget, chaseTarget.blockPosition()) ||
                com.jvprz.spectrobesreforged.common.feature.vortex.VortexSafety.enclosed(chaseTarget))
        ) chaseTarget = null;
        if (
            chaseTarget == null ||
            chaseTarget.distanceToSqr(this) > VortexRules.RETENTION_RADIUS * VortexRules.RETENTION_RADIUS
        ) {
            entityData.set(CHASING, false);
            return;
        }
        if (!entityData.get(CHASING) && warningCooldown == 0) {
            chaseTarget.displayClientMessage(
                Component.translatable(
                    "message.spectrobesreforged.vortex.approaching",
                    Component.translatable("spectrobe.type." + VortexRules.element(krawlKey))
                ),
                true
            );
            chaseTarget.playNotifySound(ModSounds.sfx("vortex.approach"), SoundSource.HOSTILE, .8F, 1F);
            warningCooldown = 200;
        }
        entityData.set(CHASING, true);
        if (++chaseTicks >= VortexRules.CHASE_GIVE_UP_TICKS) {
            // Outrun for long enough: the vortex gives up and dissipates.
            chaseTarget.displayClientMessage(Component.translatable("message.spectrobesreforged.vortex.gave_up"), true);
            level.playSound(null, blockPosition(), ModSounds.sfx("vortex.vanish"), SoundSource.HOSTILE, .9F, 1F);
            level.sendParticles(trailColor(), getX(), getY() + .3, getZ(), 18, .52, .25, .52, .025);
            discard();
            return;
        }
        if (contactCooldown == 0 && getBoundingBox().inflate(0.15).intersects(chaseTarget.getBoundingBox())) {
            start(chaseTarget);
            return;
        }
        Vec3 direction = new Vec3(chaseTarget.getX() - getX(), 0, chaseTarget.getZ() - getZ());
        if (direction.lengthSqr() < 0.001) return;
        Vec3 step = direction.normalize().scale(Math.min(Config.vortexSpeed(), direction.length()));
        if (!tryMove(level, step)) {
            if (!tryMove(level, new Vec3(step.x, 0, 0))) tryMove(level, new Vec3(0, 0, step.z));
        }
    }

    private boolean tryMove(ServerLevel level, Vec3 horizontal) {
        if (horizontal.horizontalDistanceSqr() < 0.00001) return false;
        double nextX = getX() + horizontal.x;
        double nextZ = getZ() + horizontal.z;
        double halfWidth = getBbWidth() / 2.0;
        AABB footprint = new AABB(
            nextX - halfWidth,
            getY() - 2.5,
            nextZ - halfWidth,
            nextX + halfWidth,
            getY() + 1.05,
            nextZ + halfWidth
        );
        BlockPos min = BlockPos.containing(footprint.minX, getY(), footprint.minZ);
        BlockPos max = BlockPos.containing(footprint.maxX, getY(), footprint.maxZ);
        if (
            !level.hasChunkAt(min) ||
            !level.hasChunkAt(max) ||
            !level.getWorldBorder().isWithinBounds(min) ||
            !level.getWorldBorder().isWithinBounds(max)
        ) return false;

        // Collision shapes provide real surface heights, including slabs and stairs.
        double surface = Double.NEGATIVE_INFINITY;
        for (var shape : level.getBlockCollisions(this, footprint)) {
            double top = shape.max(Direction.Axis.Y);
            if (top <= getY() + 1.05 && top >= getY() - 2.5) surface = Math.max(surface, top);
        }
        if (!Double.isFinite(surface)) return false;
        double targetY = surface + 0.025;
        AABB destination = getBoundingBox().move(horizontal.x, targetY - getY(), horizontal.z);
        if (
            !level.getFluidState(BlockPos.containing(nextX, targetY, nextZ)).isEmpty() ||
            !level.noCollision(this, destination)
        ) return false;

        // Lift first when approaching a ledge; otherwise a partial diagonal step intersects its face.
        double rise = Math.max(-0.16, Math.min(0.14, targetY - getY()));
        boolean movedVertically = false;
        if (Math.abs(rise) > 0.0001 && level.noCollision(this, getBoundingBox().move(0, rise, 0))) {
            move(MoverType.SELF, new Vec3(0, rise, 0));
            movedVertically = true;
        }
        if (level.noCollision(this, getBoundingBox().move(horizontal))) {
            move(MoverType.SELF, horizontal);
            return true;
        }
        return movedVertically;
    }

    private static void cleanup(ServerLevel level, VortexProgress progress) {
        for (var id : progress.members()) {
            var mob = level.getEntity(id);
            if (mob != null) mob.discard();
        }
        // However the raid ends, the team members that came out to help go back into the Prizmod.
        for (var participant : progress.participants()) {
            var player = level.getServer().getPlayerList().getPlayer(participant.id());
            if (player != null) com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat.returnAfterRaid(player, progress.status() == VortexProgress.Status.COMPLETED);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (raidBar != null) raidBar.removeAllPlayers();
        if (
            !level().isClientSide &&
            level() instanceof ServerLevel level &&
            (reason == RemovalReason.KILLED || reason == RemovalReason.DISCARDED)
        ) {
            var ledger = VortexEncounters.get(level);
            var progress = ledger.find(getUUID());
            if (progress != null && progress.status() == VortexProgress.Status.ACTIVE) {
                progress.cancel();
                ledger.setDirty();
                cleanup(level, progress);
            }
        }
        super.remove(reason);
    }
}
