package com.jvprz.spectrobesreforged.common.content.entity.krawl;

import com.jvprz.spectrobesreforged.common.feature.battle.Battle;
import com.jvprz.spectrobesreforged.common.feature.krawl.*;
import com.jvprz.spectrobesreforged.common.feature.krawl.ai.KrawlAttack;
import com.jvprz.spectrobesreforged.common.feature.krawl.ai.KrawlMeleeAttackGoal;
import com.jvprz.spectrobesreforged.common.feature.krawl.ai.KrawlRangedAttackGoal;
import com.jvprz.spectrobesreforged.common.feature.krawl.ai.KrawlTargeting;
import com.jvprz.spectrobesreforged.common.feature.krawl.data.KrawlDefinition;
import com.jvprz.spectrobesreforged.common.feature.krawl.data.KrawlStats;
import com.jvprz.spectrobesreforged.common.feature.krawl.sound.KrawlSoundHelper;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import java.util.Objects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class KrawlEntity extends PathfinderMob implements GeoEntity {

    public static final int ATTACK_ANIMATION_TICKS = 20;
    public static final int ATTACK_DAMAGE_TICK = 10;

    private static final byte DEATH_PARTICLES_EVENT = 60;

    /**
     * Clients only need to know whether the attack animation plays. The countdown itself stays on
     * the server, so it no longer sends an entity-data packet to every tracking player each tick.
     */
    private static final EntityDataAccessor<Boolean> ATTACKING = SynchedEntityData.defineId(
        KrawlEntity.class,
        EntityDataSerializers.BOOLEAN
    );

    private static final EntityDataAccessor<Float> VOICE_PITCH = SynchedEntityData.defineId(
        KrawlEntity.class,
        EntityDataSerializers.FLOAT
    );

    private static final EntityDataAccessor<String> KRAWL_KEY = SynchedEntityData.defineId(
        KrawlEntity.class,
        EntityDataSerializers.STRING
    );

    /** Vortex wave leaders are bigger and stronger than their two followers. */
    private static final EntityDataAccessor<Boolean> LEADER = SynchedEntityData.defineId(
        KrawlEntity.class,
        EntityDataSerializers.BOOLEAN
    );

    public static final float LEADER_SCALE = 1.35F;
    /** Vortex Krawl hold their attacks this long after emerging, so players can get ready. */
    public static final int EMERGE_TICKS = 60;
    public static final float LEADER_HEALTH = 1.75F;
    public static final float LEADER_DAMAGE = 1.25F;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private String krawlKey;
    private KrawlDefinition definition;
    /** True when this Krawl came from a save, so joining the level must not refill its health. */
    private boolean loadedFromSave;
    private int attackTicks;

    private int delayedAttackTicks = 0;
    private PetrovaSlam slam;
    private boolean delayedAttackDamageDone = false;
    private LivingEntity delayedAttackTarget = null;
    private int holdTicks;
    private int idleSoundCooldown = 100 + random.nextInt(200);

    public KrawlEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ATTACKING, false);
        builder.define(VOICE_PITCH, 1.0F);
        builder.define(KRAWL_KEY, "");
        builder.define(LEADER, false);
    }

    /** Server: remaining attack ticks. Client: 1 while the attack animation plays, otherwise 0. */
    public int getAttackTicks() {
        if (level().isClientSide) return this.entityData.get(ATTACKING) ? 1 : 0;
        return attackTicks;
    }

    public float getVoicePitch() {
        return this.entityData.get(VOICE_PITCH);
    }

    private void setVoicePitch(float pitch) {
        this.entityData.set(VOICE_PITCH, pitch);
    }

    /** Each Krawl sounds a little different from the others of its species, around the species' own voice. */
    private float generateVoicePitch() {
        float pitch = KrawlSoundHelper.speciesPitch(getDefinition()) * (float) (1.0D + random.nextGaussian() * 0.05D);
        // A bigger leader sounds deeper than its followers.
        if (isLeader()) pitch *= 0.85F;
        return Math.max(0.65F, Math.min(1.5F, pitch));
    }

    private void setAttackTicks(int ticks) {
        attackTicks = Math.max(0, ticks);
        this.entityData.set(ATTACKING, attackTicks > 0);
    }

    public boolean isLeader() {
        return entityData.get(LEADER);
    }

    /** Makes this Krawl a wave leader: bigger, more health and damage, harder to push. Call before it joins the level. */
    public void setLeader(boolean leader) {
        entityData.set(LEADER, leader);
        applyDefinitionStats(true);
        refreshDimensions();
    }

    /** Model and hitbox size relative to the species. */
    public float sizeScale() {
        return isLeader() ? LEADER_SCALE : 1.0F;
    }

    /** Damage of this Krawl's attacks (projectiles, bombs, slams), including the leader bonus. */
    public float attackDamage() {
        var current = getDefinition();
        return current == null ? 0 : current.combat().damage() * (isLeader() ? LEADER_DAMAGE : 1.0F);
    }

    /** Armor against player weapons, the same for every species. */
    static final double ARMOR = 2;

    /** Attack in battle math, on the Spectrobes' scale. A leader's bonus is already in the damage of its hits. */
    public int battleAttack() {
        var current = getDefinition();
        return current == null ? 100 : current.stats().attack();
    }

    /** Defense in battle math, on the Spectrobes' scale. */
    public int battleDefense() {
        var current = getDefinition();
        return current == null ? 90 : Math.round(current.stats().defense() * (isLeader() ? LEADER_DAMAGE : 1.0F));
    }

    /** Its element's name, such as FLASH, for the type match-up. */
    public String element() {
        var current = getDefinition();
        return current == null ? "" : current.element().name();
    }

    public boolean isAttackingAnimation() {
        return getAttackTicks() > 0;
    }

    /** Holds every attack for a number of ticks; they may still move and look at their target. */
    public void holdAttacks(int ticks) {
        holdTicks = Math.max(holdTicks, ticks);
    }

    public boolean holdingAttacks() {
        return holdTicks > 0;
    }

    public void startDelayedAttack(LivingEntity target) {
        if (level().isClientSide || target == null || isAttackingAnimation() || holdTicks > 0) {
            return;
        }

        this.delayedAttackTarget = target;
        this.delayedAttackTicks = ATTACK_ANIMATION_TICKS;
        this.delayedAttackDamageDone = false;

        KrawlSoundHelper.playAttack(this);

        setAttackTicks(ATTACK_ANIMATION_TICKS);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0D)
            .add(Attributes.ATTACK_DAMAGE, 1.0D)
            .add(Attributes.ARMOR, 0.0D)
            .add(Attributes.MOVEMENT_SPEED, 0.20D)
            .add(Attributes.FOLLOW_RANGE, 16.0D)
            .add(Attributes.KNOCKBACK_RESISTANCE, 0.0D);
    }

    public KrawlDefinition getDefinition() {
        if (level().isClientSide) return SyncedGameData.krawl(
            this.entityData.get(KRAWL_KEY)
        );

        String syncedKey = this.entityData.get(KRAWL_KEY);

        if (!syncedKey.isBlank() && !syncedKey.equals(krawlKey)) {
            krawlKey = syncedKey;
            definition = null;
        }

        if (definition == null && krawlKey != null) {
            definition = KrawlRegistry.getByKey(krawlKey);
        }

        if (definition == null) {
            // No species yet (spawned without one): the plain Blova. A saved species that no longer exists keeps
            // its key so the first tick can discard it instead of turning it into another species.
            definition = KrawlRegistry.getByKey("blova");
            if (definition == null) definition = KrawlRegistry.all().stream().findFirst().orElse(null);
            if (definition != null && (krawlKey == null || krawlKey.isBlank())) krawlKey = definition.key();
        }

        return definition;
    }

    /** Whether the species it was saved with still exists; checked once, on its first tick. */
    private boolean speciesChecked;

    private boolean unknownSpecies() {
        if (speciesChecked) return false;
        speciesChecked = true;
        if (krawlKey == null || krawlKey.isBlank() || KrawlRegistry.all().isEmpty() || KrawlRegistry.getByKey(krawlKey) != null) return false;
        com.jvprz.spectrobesreforged.SpectrobesReforged.LOGGER.warn("Removing Krawl {} at {}: species '{}' no longer exists", getUUID(), blockPosition(), krawlKey);
        return true;
    }

    /** idle, walk and attack per Krawl species, built once instead of on every animation frame. */
    private static final java.util.Map<String, RawAnimation[]> ANIMATIONS = new java.util.concurrent.ConcurrentHashMap<>();

    private RawAnimation[] animations() {
        var current = getDefinition();
        return ANIMATIONS.computeIfAbsent(current == null ? "blova" : current.key(), key -> new RawAnimation[] {
            RawAnimation.begin().thenLoop("animation." + key + ".idle"),
            RawAnimation.begin().thenLoop("animation." + key + ".walk"),
            RawAnimation.begin().thenPlay("animation." + key + ".attack"),
        });
    }

    /** How this Krawl attacks, from {@code ai.type} in its data file. */
    public KrawlAttack attack() {
        var current = getDefinition();
        return current == null ? KrawlAttack.MELEE : KrawlAttack.of(current.ai().type());
    }

    public String getKrawlKey() {
        return krawlKey;
    }

    public void setDefinition(KrawlDefinition definition) {
        if (definition == null) {
            return;
        }

        this.definition = definition;
        this.krawlKey = definition.key();
        this.entityData.set(KRAWL_KEY, definition.key());

        applyDefinitionStats(true);
        refreshDimensions();
    }

    public void refreshDefinitionFromRegistry() {
        if (level().isClientSide) return;
        var updated = KrawlRegistry.getByKey(this.entityData.get(KRAWL_KEY));
        if (updated != null) {
            float previousHealth = getHealth();
            setDefinition(updated);
            setHealth(Math.min(previousHealth, getMaxHealth()));
        }
    }

    /**
     * Applies the definition's attributes. Fresh Krawls start at full health; Krawls loaded from a
     * save keep their stored health (clamped to the new maximum) instead of healing on every chunk load.
     */
    private void applyDefinitionStats(boolean fillHealth) {
        if (level().isClientSide) return;
        KrawlDefinition currentDefinition = getDefinition();

        if (currentDefinition == null) {
            return;
        }

        KrawlStats stats = currentDefinition.stats();

        boolean leader = isLeader();
        // Its HP, Attack and Defense share the Spectrobes' scale; in the world its health is HP / HP_SCALE, and its own
        // hits deal the damage of its combat data (Battle math adjusts them against Spectrobes).
        Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH))
            .setBaseValue(Math.round(stats.hp() / (float) Battle.HP_SCALE * (leader ? LEADER_HEALTH : 1.0F)));
        Objects.requireNonNull(getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(currentDefinition.combat().damage() * (leader ? LEADER_DAMAGE : 1.0F));
        Objects.requireNonNull(getAttribute(Attributes.ARMOR)).setBaseValue(ARMOR);
        Objects.requireNonNull(getAttribute(Attributes.MOVEMENT_SPEED)).setBaseValue(stats.moveSpeed());
        Objects.requireNonNull(getAttribute(Attributes.FOLLOW_RANGE)).setBaseValue(stats.followRange());
        Objects.requireNonNull(getAttribute(Attributes.KNOCKBACK_RESISTANCE))
            .setBaseValue(Math.min(1.0, stats.knockbackResistance() + (leader ? 0.4 : 0)));

        setHealth(fillHealth ? getMaxHealth() : Math.min(getHealth(), getMaxHealth()));
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();

        if (!level().isClientSide && getVoicePitch() == 1.0F) {
            setVoicePitch(generateVoicePitch());
        }

        applyDefinitionStats(!loadedFromSave);
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);

        // Clients only learn the species through KRAWL_KEY; resize the hitbox when it arrives.
        if (KRAWL_KEY.equals(key) || LEADER.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!level().isClientSide) {
            KrawlSoundHelper.playDeath(this);
            level().broadcastEntityEvent(this, DEATH_PARTICLES_EVENT);
        }

        super.die(damageSource);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean damaged = super.hurt(source, amount);

        if (damaged && !level().isClientSide && isAlive()) {
            if (source.getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker) targeting.hurtBy(attacker, amount);
            // Hitting a bomber before it throws interrupts the throw.
            if (attack() == KrawlAttack.BOMBER && delayedAttackTicks > ATTACK_DAMAGE_TICK) {
                delayedAttackTicks = 0;
                delayedAttackTarget = null;
                setAttackTicks(0);
            }
            KrawlSoundHelper.playHurt(this);
        }

        return damaged;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == DEATH_PARTICLES_EVENT) {
            spawnKrawlDeathParticles();
            return;
        }

        super.handleEntityEvent(id);
    }

    private void spawnKrawlDeathParticles() {
        double centerX = getX();
        double centerY = getY() + getBbHeight() * 0.45D;
        double centerZ = getZ();

        double width = Math.max(0.6D, getBbWidth());
        double height = Math.max(1.0D, getBbHeight());

        DustParticleOptions blackDust = new DustParticleOptions(new Vector3f(0.02F, 0.0F, 0.03F), 1.8F);

        DustParticleOptions purpleDust = new DustParticleOptions(new Vector3f(0.45F, 0.05F, 0.85F), 1.5F);

        for (int i = 0; i < 80; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = random.nextDouble() * width * 0.45D;

            double x = centerX + Math.cos(angle) * distance;
            double y = getY() + random.nextDouble() * height;
            double z = centerZ + Math.sin(angle) * distance;

            double dx = Math.cos(angle) * (0.025D + random.nextDouble() * 0.045D);
            double dy = 0.035D + random.nextDouble() * 0.08D;
            double dz = Math.sin(angle) * (0.025D + random.nextDouble() * 0.045D);

            level().addParticle(random.nextBoolean() ? blackDust : purpleDust, x, y, z, dx, dy, dz);
        }

        for (int i = 0; i < 45; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = random.nextDouble() * width * 0.35D;

            double x = centerX + Math.cos(angle) * distance;
            double y = centerY + (random.nextDouble() - 0.5D) * height * 0.5D;
            double z = centerZ + Math.sin(angle) * distance;

            double dx = Math.cos(angle) * 0.035D;
            double dy = 0.06D + random.nextDouble() * 0.10D;
            double dz = Math.sin(angle) * 0.035D;

            level().addParticle(ParticleTypes.PORTAL, x, y, z, dx, dy, dz);
        }

        for (int i = 0; i < 25; i++) {
            double x = centerX + (random.nextDouble() - 0.5D) * width;
            double y = centerY + (random.nextDouble() - 0.5D) * height * 0.4D;
            double z = centerZ + (random.nextDouble() - 0.5D) * width;

            double dx = (random.nextDouble() - 0.5D) * 0.08D;
            double dy = 0.04D + random.nextDouble() * 0.08D;
            double dz = (random.nextDouble() - 0.5D) * 0.08D;

            level().addParticle(ParticleTypes.LARGE_SMOKE, x, y, z, dx, dy, dz);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);

        if (krawlKey != null) {
            tag.putString("KrawlKey", krawlKey);
        }

        tag.putFloat("VoicePitch", getVoicePitch());
        if (isLeader()) tag.putBoolean("Leader", true);
        if (vortex != null) tag.putUUID(KrawlVortexEntity.ENCOUNTER_TAG, vortex);
    }

    /** The vortex whose raid this Krawl belongs to, or null for a wild one. Saved with it. */
    @org.jetbrains.annotations.Nullable
    private java.util.UUID vortex;

    @org.jetbrains.annotations.Nullable
    public java.util.UUID vortex() {
        return vortex;
    }

    public boolean isFromVortex() {
        return vortex != null;
    }

    public void setVortex(@org.jetbrains.annotations.Nullable java.util.UUID id) {
        vortex = id;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);

        loadedFromSave = true;
        // Older saves kept the vortex in the persistent data.
        var legacy = getPersistentData();
        var source = tag.hasUUID(KrawlVortexEntity.ENCOUNTER_TAG) ? tag : legacy;
        vortex = source.hasUUID(KrawlVortexEntity.ENCOUNTER_TAG) ? source.getUUID(KrawlVortexEntity.ENCOUNTER_TAG) : null;
        legacy.remove(KrawlVortexEntity.ENCOUNTER_TAG);

        if (tag.contains("KrawlKey")) {
            this.krawlKey = tag.getString("KrawlKey");
            this.definition = KrawlRegistry.getByKey(krawlKey);
            // Restore the synced key too, otherwise clients fall back to the default species after a reload.
            this.entityData.set(KRAWL_KEY, krawlKey);
        }

        entityData.set(LEADER, tag.getBoolean("Leader"));

        if (tag.contains("VoicePitch")) {
            setVoicePitch(tag.getFloat("VoicePitch"));
        }

        applyDefinitionStats(false);
        refreshDimensions();
    }

    /** Who it goes for: the nearest, spread out among the wave, preferring whoever hurts it most. */
    private final KrawlTargeting targeting =
        new KrawlTargeting();

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new KrawlRangedAttackGoal(this));
        goalSelector.addGoal(2, new KrawlMeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 0.8D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        // Targets are picked by KrawlTargeting each tick instead of target goals: see tick().
    }

    @Override
    public void tick() {
        if (!level().isClientSide && unknownSpecies()) {
            discard();
            return;
        }
        super.tick();

        if (!level().isClientSide) {
            if (isAlive()) targeting.tick(this);
            tickIdleSound();
            if (holdTicks > 0) holdTicks--;

            if (getAttackTicks() > 0) {
                setAttackTicks(getAttackTicks() - 1);
            }

            if (delayedAttackTicks > 0) {
                delayedAttackTicks--;

                var style = attack();
                int elapsed = ATTACK_ANIMATION_TICKS - delayedAttackTicks;
                if (style == KrawlAttack.COMBO) {
                    if ((elapsed == 5 || elapsed == 10 || elapsed == 16) && isAlive() && delayedAttackTarget != null
                        && delayedAttackTarget.isAlive() && canAttack(delayedAttackTarget)
                        && isWithinMeleeAttackRange(delayedAttackTarget) && hasLineOfSight(delayedAttackTarget)) {
                        var claw = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE,
                            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("spectrobesreforged", "swatwig_claw"));
                        var source = new DamageSource(level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                            .getHolderOrThrow(claw), this);
                        delayedAttackTarget.hurt(source, attackDamage() * (elapsed == 16 ? 1F : 0.5F));
                    }
                } else if (style == KrawlAttack.SPORES) {
                    getNavigation().stop();
                    if (delayedAttackTicks == ATTACK_DAMAGE_TICK && isAlive()) KrawlHazard.release(this);
                } else if (style == KrawlAttack.BOMBER) {
                    getNavigation().stop();
                    if (delayedAttackTicks == ATTACK_DAMAGE_TICK && isAlive() && delayedAttackTarget != null
                        && delayedAttackTarget.isAlive() && delayedAttackTarget.level() == level() && canAttack(delayedAttackTarget)) {
                        SludgeBomb.lob(this, delayedAttackTarget);
                    }
                } else if (style == KrawlAttack.RANGED) {
                    if ((elapsed == 9 || elapsed == 11) && isAlive() && delayedAttackTarget != null
                        && delayedAttackTarget.isAlive() && delayedAttackTarget.level() == level()
                        && canAttack(delayedAttackTarget) && hasLineOfSight(delayedAttackTarget)) {
                        PlasovaScreen.fire(this, delayedAttackTarget, elapsed == 9 ? -1 : 1);
                    }
                } else if (style == KrawlAttack.SLAM) {
                    int step = elapsed - ATTACK_DAMAGE_TICK;
                    if (step == 0 && isAlive() && onGround()) slam = new PetrovaSlam(this);
                    if (slam != null) {
                        if (isAlive() && step >= 0 && step <= 3) slam.advance(this, step);
                        if (!isAlive() || step >= 3) slam = null;
                    }
                } else if (!delayedAttackDamageDone && delayedAttackTicks == ATTACK_DAMAGE_TICK) {
                    if (
                        delayedAttackTarget != null &&
                        delayedAttackTarget.isAlive() &&
                        this.isWithinMeleeAttackRange(delayedAttackTarget) &&
                        this.getSensing().hasLineOfSight(delayedAttackTarget)
                    ) {
                        super.doHurtTarget(delayedAttackTarget);
                    }

                    delayedAttackDamageDone = true;
                }

                if (delayedAttackTicks <= 0) {
                    delayedAttackTarget = null;
                    delayedAttackDamageDone = false;
                }
            }
        }
    }

    private void tickIdleSound() {
        if (!isAlive() || isAttackingAnimation()) {
            return;
        }

        if (getTarget() != null) {
            return;
        }

        idleSoundCooldown--;

        if (idleSoundCooldown <= 0) {
            KrawlSoundHelper.playIdle(this);
            idleSoundCooldown = 160 + random.nextInt(240);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
            new AnimationController<>(this, "main_controller", 5, state -> {
                if (isAttackingAnimation()) {
                    state.setAnimation(animations()[2]);
                    return PlayState.CONTINUE;
                }

                if (state.isMoving()) {
                    state.setAnimation(animations()[1]);
                } else {
                    state.setAnimation(animations()[0]);
                }

                return PlayState.CONTINUE;
            })
        );
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
