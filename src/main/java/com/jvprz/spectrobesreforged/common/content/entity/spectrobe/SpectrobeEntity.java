package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.item.CustomPartItem;
import com.jvprz.spectrobesreforged.common.content.item.MineralItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeManager;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.ChildSocialGoal;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.CompanionBaseGoals;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.CompanionLifeGoals;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Attacks;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.CompanionProfile;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.PartEquipment;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SpectrobeEntity extends PathfinderMob implements GeoEntity {

    static final EntityDataAccessor<Integer> PART = SynchedEntityData.defineId(SpectrobeEntity.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> STRIKE = SynchedEntityData.defineId(SpectrobeEntity.class, EntityDataSerializers.INT);
    /** Ticks into the evolution scene, 0 outside it; drives the white glow on clients. */
    static final EntityDataAccessor<Integer> EVOLVING = SynchedEntityData.defineId(SpectrobeEntity.class, EntityDataSerializers.INT);
    private TeamCombat combat;

    /** The deployed fighter's combat state, created on first use (server side). */
    public TeamCombat combat() {
        if (combat == null && isFighter()) combat = new TeamCombat();
        return combat;
    }
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SPECIES_KEY.equals(key) || STAGE.equals(key)) refreshDimensions();
    }

    public int part() { return entityData.get(PART); }
    public void setPart(int model) { entityData.set(PART, model); }
    /** The attack it is playing: 0 none, 1 its basic attack, 2 its ability. */
    /** {@link #strike()} while it charges up its ability before striking. */
    public static final int CHARGING = 3;

    public int strike() { return entityData.get(STRIKE); }
    public int evolutionTicks() { return entityData.get(EVOLVING); }
    /** An Adult or Evolved form: it fights from the team with its species' moves. */
    public boolean isFighter() { return getStage() != SpectrobeStage.CHILD; }

    @Override
    public boolean shouldBeSaved() {
        return !(isFighter() && isFromPrizmod()) && !EvolutionShow.isShow(this) && super.shouldBeSaved();
    }

    @Override
    protected net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose pose) {
        if (!isFighter()) return super.getDefaultDimensions(pose);
        var profile = Attacks.of(this);
        return net.minecraft.world.entity.EntityDimensions.scalable(profile.width(), profile.height());
    }

    private static final EntityDataAccessor<String> SPECIES_KEY = SynchedEntityData.defineId(
        SpectrobeEntity.class,
        EntityDataSerializers.STRING
    );

    private static final EntityDataAccessor<Integer> TEXTURE_VARIANT = SynchedEntityData.defineId(
        SpectrobeEntity.class,
        EntityDataSerializers.INT
    );

    private static final EntityDataAccessor<String> STAGE = SynchedEntityData.defineId(
        SpectrobeEntity.class,
        EntityDataSerializers.STRING
    );

    private static final EntityDataAccessor<Boolean> RANGE_PAUSED = SynchedEntityData.defineId(
        SpectrobeEntity.class,
        EntityDataSerializers.BOOLEAN
    );

    // Behavior split out of this class; each part keeps a reference back to the entity.
    // They are created after Mob's constructor has registered goals, which only store the entity.
    private final SpectrobeAnimator animator = new SpectrobeAnimator(this);
    private final CompanionVoice voice = new CompanionVoice(this);
    private final CompanionCarry carry = new CompanionCarry(this);
    /** Remaining pause ticks live only on the server; clients read {@link #RANGE_PAUSED}. */
    private final RangePauseState rangePause = new RangePauseState(this);
    private final CompanionHover hover = new CompanionHover(this);

    private static final EntityDataAccessor<Integer> LIFE_GESTURE = SynchedEntityData.defineId(
        SpectrobeEntity.class,
        EntityDataSerializers.INT
    );

    public int getLifeGesture() {
        return entityData.get(LIFE_GESTURE);
    }

    public void setLifeGesture(int gesture) {
        int old = getLifeGesture();
        entityData.set(LIFE_GESTURE, Math.clamp(gesture, 0, 3));
        if (gesture == 2 && old != 2) companionCry(1.02F);
    }

    private static final EntityDataAccessor<Integer> REACTION = SynchedEntityData.defineId(
        SpectrobeEntity.class,
        EntityDataSerializers.INT
    );
    private int reactionTicks;

    /**
     * Species companion data from the {@code companion} block of its JSON: the server reads the
     * loaded registry, clients the copy the server synchronized.
     */
    public CompanionProfile companionProfile() {
        String key = getSpeciesKey();
        if (level().isClientSide) return SyncedGameData.companion(key);
        var species = SpectrobeSpeciesRegistry.getByKey(key);
        return species == null ? CompanionProfile.DEFAULT : species.companion();
    }

    public boolean hasDetailedCompanionRig() {
        return companionProfile().rig().detailed();
    }

    public boolean hasExtendedMovement() {
        return companionProfile().rig().extendedMovement();
    }


    public int getReaction() {
        return entityData.get(REACTION);
    }

    public void reactToCare(boolean eating) {
        reactToCare(eating,true);
    }
    public void reactToCare(boolean eating,boolean vocal) {
        entityData.set(REACTION, eating ? 2 : 1);
        if (eating && hasDetailedCompanionRig() && !level().isClientSide) stopTriggeredAnim("voice", "cry");
        // Include the main controller's five-tick transition before the clip plays.
        reactionTicks = companionProfile().reactionTicks(eating);
        if(vocal)companionCry(eating ? 1.04F : 1.14F);
    }

    public void companionCry(float pitch) {
        companionCry(pitch, .32F);
    }

    /** Its cry as a shout of effort when it starts an ability. */
    public void effortCry(float pitch) {
        voice.effort(pitch, .8F);
    }

    private void companionCry(float pitch, float volume) {
        voice.cry(pitch, volume);
    }

    @Override
    public void playAmbientSound() {
        if (!isRangePaused() && getReaction() == 0) companionCry(.96F, .22F);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return voice.ambientSound();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 600;
    }

    @Override
    protected float getSoundVolume() {
        return hasDetailedCompanionRig() ? .24F : super.getSoundVolume();
    }

    @Override
    public float getVoicePitch() {
        return hasDetailedCompanionRig() ? .94F + random.nextFloat() * .12F : super.getVoicePitch();
    }


    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(
        SpectrobeEntity.class,
        EntityDataSerializers.OPTIONAL_UUID
    );

    public static final int DEFAULT_RANGE_PAUSE_TICKS = 66;

    private boolean clientScanHasTarget = false;

    public SpectrobeEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    /** Children are exploration companions; only combat forms can take damage. */
    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        // A team member out with its owner fights beside players: their swings, sweeps and arrows never hurt it.
        if (isFromPrizmod() && source.getEntity() instanceof Player) return false;
        return getStage() != SpectrobeStage.CHILD && super.hurt(source, part() == 2 ? amount * (1 - CustomParts.DEFENSE_BONUS) : amount);
    }

    @Override
    public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
        return getStage() == SpectrobeStage.CHILD || super.isInvulnerableTo(source);
    }

    @Override
    public boolean fireImmune() {
        return getStage() == SpectrobeStage.CHILD || super.fireImmune();
    }

    @Override
    public boolean isOnFire() {
        return getStage() != SpectrobeStage.CHILD && super.isOnFire();
    }

    @Override
    public boolean causeFallDamage(
        float distance,
        float multiplier,
        net.minecraft.world.damagesource.DamageSource source
    ) {
        return getStage() != SpectrobeStage.CHILD && super.causeFallDamage(distance, multiplier, source);
    }

    /** Species and colour count before its data is known. */
    private static final String DEFAULT_SPECIES = "unknown";
    private static final int TEXTURE_VARIANTS = 3;

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 20.0)
            .add(Attributes.MOVEMENT_SPEED, 0.28)
            .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PART, 0);
        builder.define(STRIKE, 0);
        builder.define(EVOLVING, 0);
        builder.define(OWNER, Optional.empty());
        builder.define(SPECIES_KEY, safeKey(DEFAULT_SPECIES));
        builder.define(TEXTURE_VARIANT, 0);
        builder.define(STAGE, SpectrobeStage.CHILD.name());
        builder.define(RANGE_PAUSED, false);
        builder.define(LIFE_GESTURE, 0);
        builder.define(REACTION, 0);
    }

    public String getSpeciesKey() {
        return this.entityData.get(SPECIES_KEY);
    }

    public void setSpeciesKey(String key) {
        this.entityData.set(SPECIES_KEY, safeKey(key));
    }

    public int getTextureVariant() {
        return this.entityData.get(TEXTURE_VARIANT);
    }

    public void setTextureVariant(int variant) {
        int maxIdx = Math.max(0, TEXTURE_VARIANTS - 1);
        this.entityData.set(TEXTURE_VARIANT, Mth.clamp(variant, 0, maxIdx));
    }

    public SpectrobeStage getStage() {
        String raw = this.entityData.get(STAGE);
        try {
            return SpectrobeStage.valueOf(raw);
        } catch (IllegalArgumentException unknownStage) {
            return SpectrobeStage.CHILD;
        }
    }

    public void setStage(SpectrobeStage stage) {
        this.entityData.set(STAGE, (stage == null ? SpectrobeStage.CHILD : stage).name());
    }

    public boolean isRangePaused() {
        return this.entityData.get(RANGE_PAUSED);
    }

    public void setRangePaused(boolean paused) {
        this.entityData.set(RANGE_PAUSED, paused);
    }

    /** Server: remaining pause ticks. Client: 1 while paused, otherwise 0. */
    public int getRangePauseTicks() {
        if (level().isClientSide) return isRangePaused() ? 1 : 0;
        return rangePause.ticks();
    }

    public void setRangePauseTicks(int ticks) {
        rangePause.setTicks(ticks);
    }

    public boolean shouldRenderRangeCircle() {
        return isRangePaused() && getRangePauseTicks() > 0;
    }

    public Vec3 getPausedCenter() {
        return rangePause.center();
    }

    public void triggerRangePause() {
        triggerRangePause(DEFAULT_RANGE_PAUSE_TICKS);
    }

    /** Starts a scan. A hovering companion first glides down and begins the scan once it has landed. */
    public void triggerRangePause(int ticks) {
        setLifeGesture(0);
        getNavigation().stop();
        if (!level().isClientSide && hover.deferScan(ticks)) return;
        beginRangePause(ticks);
    }

    void beginRangePause(int ticks) {
        rangePause.start(ticks);
        setLifeGesture(0);
        setRangePaused(true);

        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
    }

    public void stopRangePause() {
        hover.cancelScan();
        setRangePaused(false);
        setRangePauseTicks(0);
    }

    /** Gliding down to start a requested scan; the scan itself has not begun yet. */
    public boolean isLandingForScan() {
        return hover != null && hover.landingForScan();
    }

    /** A flying species currently airborne under its own power. */
    public boolean isHovering() {
        return hover != null && hover.flying();
    }

    /** Height of the surface below a hovering companion (its own height otherwise). */
    public double hoverGroundY() {
        return hover == null ? getY() : hover.groundY();
    }

    @Override
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(Level level) {
        return new CompanionNavigation(this, level);
    }

    /**
     * In the air a hovering companion moves as if it were walking on stone: the same push as on the ground, and
     * {@link CompanionHover} adds the ground's grip, so it turns and stops like a walker instead of gliding on.
     */
    @Override
    protected float getFlyingSpeed() {
        return isHovering() ? getSpeed() : super.getFlyingSpeed();
    }

    public void setOwner(Player player) {
        entityData.set(OWNER, Optional.ofNullable(player).map(Player::getUUID));
    }

    public Optional<Player> getOwner() {
        return entityData.get(OWNER).map(level()::getPlayerByUUID);
    }

    public void setClientScanHasTarget(boolean hasTarget) {
        if (!level().isClientSide) {
            return;
        }
        this.clientScanHasTarget = hasTarget;
    }

    public boolean isClientScanDetecting() {
        return level().isClientSide && clientScanHasTarget;
    }

    private static String safeKey(String key) {
        if (key == null) return "unknown";
        String k = key.trim().toLowerCase(Locale.ROOT);
        return k.isEmpty() ? "unknown" : k;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        // Children live as companions; fighters are driven by TeamCombat instead of goals.
        if (!isFighter()) configureChildGoals();
    }

    private ChildSocialGoal socialGoal;
    public ChildSocialGoal socialGoal() {return socialGoal;}

    protected void configureChildGoals() {
        this.goalSelector.addGoal(2, new CompanionBaseGoals.HoldRangePause(this));
        this.goalSelector.addGoal(2, new CompanionLifeGoals.KomainuEatingPause(this));
        this.goalSelector.addGoal(
            2,
            new MineralFetch.FetchGoal(this)
        );
        this.goalSelector.addGoal(3, new CompanionLifeGoals.WatchMineral(this));
        this.goalSelector.addGoal(3, new CompanionBaseGoals.FollowOwnerSide(this, 1.2));
        socialGoal=new ChildSocialGoal(this);
        this.goalSelector.addGoal(4,socialGoal);
        this.goalSelector.addGoal(4, new CompanionLifeGoals.KomainuPlayfulJump(this));
        this.goalSelector.addGoal(4, new CompanionLifeGoals.CuriousPause(this));
        this.goalSelector.addGoal(5, new CompanionLifeGoals.NearbyStroll(this));
        this.goalSelector.addGoal(4, new CompanionBaseGoals.LookAtPlayer(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new CompanionBaseGoals.RandomLookAround(this));
    }

    public void refreshGoalsForCurrentStage() {
        // removeAllGoals stops running goals and releases their flags; clearing the set would not.
        this.goalSelector.removeAllGoals(goal -> true);
        this.targetSelector.removeAllGoals(goal -> true);
        registerGoals();
    }

    @Override
    public void tick() {
        if (EvolutionShow.isShow(this)) {
            super.tick();
            if (level() instanceof ServerLevel server) EvolutionShow.tick(this, server);
            return;
        }
        if (level() instanceof ServerLevel serverLevel && SpectrobeManager.isStaleBaby(this, serverLevel)) {
            discard();
            return;
        }
        if (getStage() == SpectrobeStage.CHILD) {
            clearFire();
            setAirSupply(getMaxAirSupply());
        }
        if (isFighter()) {
            super.tick();
            if (level() instanceof ServerLevel server && isAlive() && isFromPrizmod()) {
                if (combat == null) combat = new TeamCombat();
                combat.tick(this, server);
            }
            return;
        }
        if (!level().isClientSide) hover.tick();
        super.tick();
        if (!level().isClientSide) {
            // Sinking towards a lower cruising height is not a fall: clear what this tick's move added.
            if (hover.flying() || hover.landingForScan()) resetFallDistance();
            if (reactionTicks > 0 && --reactionTicks == 0) entityData.set(REACTION, 0);
            carry.tick();
        }

        if (level().isClientSide && !isRangePaused()) {
            clientScanHasTarget = false;
        }

        if (!level().isClientSide && isRangePaused() && rangePause.tick()) stopRangePause();
    }

    public boolean hasCarriedMineral() {
        return (
            !getMainHandItem().isEmpty() &&
            getMainHandItem().getItem() instanceof MineralItem
        );
    }

    public void resetCarriedWait() {
        carry.resetWait();
    }

    public boolean claimCarriedMineral(net.minecraft.server.level.ServerPlayer player) {
        return carry.claim(player);
    }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(
        Player player,
        net.minecraft.world.InteractionHand hand
    ) {
        // Right-clicking the team member that is out with a custom part puts it on.
        if (getStage() != SpectrobeStage.CHILD && hand == net.minecraft.world.InteractionHand.MAIN_HAND && isFromPrizmod()) {
            var held = player.getItemInHand(hand);
            boolean partClick = held.getItem() instanceof CustomPartItem || (held.isEmpty() && player.isShiftKeyDown());
            if (partClick) {
                if (player instanceof net.minecraft.server.level.ServerPlayer server)
                    PartEquipment.interact(server, this, held);
                return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
            }
        }
        if (hasCarriedMineral()) {
            if (
                !level().isClientSide && player instanceof net.minecraft.server.level.ServerPlayer server
            ) claimCarriedMineral(server);
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (
            Config.livingCompanions() &&
            hand == net.minecraft.world.InteractionHand.MAIN_HAND &&
            player.getItemInHand(hand).isEmpty() &&
            getOwner()
                .map(p -> p.getUUID().equals(player.getUUID()))
                .orElse(false)
        ) {
            if (!level().isClientSide && carry.affectionReady()) {
                MineralFetch.react(this, true);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void remove(net.minecraft.world.entity.Entity.RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) carry.dropForOwner(entityData.get(OWNER).orElse(null));
        super.remove(reason);
    }

    private boolean prizmodPreview;
    private long previewStartMillis;

    public boolean isPrizmodPreview() {
        return prizmodPreview;
    }

    public void markPrizmodPreview() {
        prizmodPreview = true;
        previewStartMillis = net.minecraft.Util.getMillis();
    }

    @Override
    public double getTick(Object entity) {
        return prizmodPreview ? (net.minecraft.Util.getMillis() - previewStartMillis) / 50.0 : tickCount;
    }

    @Override
    public boolean shouldPlayAnimsWhileGamePaused() {
        return prizmodPreview;
    }

    private boolean previewAnimationFrozen;

    public boolean isPreviewAnimationFrozen() {
        return previewAnimationFrozen;
    }

    public void setPreviewAnimationFrozen(boolean frozen) {
        previewAnimationFrozen = frozen;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        animator.register(controllers);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    // ---------------------------------------------------------------------------------------------
    // Link to the Prizmod (saved; older versions kept it in the entity's persistent data)
    // ---------------------------------------------------------------------------------------------

    /** The Prizmod entry this Spectrobe is, when it is a player's companion or team member. */
    @org.jetbrains.annotations.Nullable
    private java.util.UUID entryId;
    /** The player whose Prizmod it belongs to. */
    @org.jetbrains.annotations.Nullable
    private java.util.UUID prizmodOwner;
    /** Whether it is the Child following its owner (the Prizmod's baby slot). */
    private boolean prizmodBaby;
    /** The evolution scene this mob is playing, if any; never saved. */
    @org.jetbrains.annotations.Nullable
    EvolutionShow.Scene evolutionScene;

    /** The Prizmod entry this Spectrobe is, or null for a wild one. */
    @org.jetbrains.annotations.Nullable
    public java.util.UUID entryId() {
        return entryId;
    }

    /** Whether it is a Spectrobe from a player's Prizmod. */
    public boolean isFromPrizmod() {
        return entryId != null;
    }

    @org.jetbrains.annotations.Nullable
    public java.util.UUID prizmodOwner() {
        return prizmodOwner;
    }

    public boolean isPrizmodBaby() {
        return prizmodBaby;
    }

    /** Links it to this Prizmod entry of this player; {@code baby} for the Child that follows them. */
    public void linkToPrizmod(java.util.UUID entry, @org.jetbrains.annotations.Nullable java.util.UUID owner, boolean baby) {
        entryId = entry;
        prizmodOwner = owner;
        prizmodBaby = baby;
    }

    private static final String ENTRY_KEY = SaveKeys.SPECTROBE_ID, OWNER_KEY = SaveKeys.PRIZMOD_OWNER,
        BABY_KEY = SaveKeys.PRIZMOD_BABY;

    private void saveLink(CompoundTag tag) {
        if (entryId != null) tag.putUUID(ENTRY_KEY, entryId);
        if (prizmodOwner != null) tag.putUUID(OWNER_KEY, prizmodOwner);
        if (prizmodBaby) tag.putBoolean(BABY_KEY, true);
    }

    /** Reads the link, from the entity's own data or, for older saves, from its persistent data (then removed). */
    private void loadLink(CompoundTag tag) {
        var legacy = getPersistentData();
        var source = tag.hasUUID(ENTRY_KEY) || tag.hasUUID(OWNER_KEY) || tag.contains(BABY_KEY) ? tag : legacy;
        entryId = source.hasUUID(ENTRY_KEY) ? source.getUUID(ENTRY_KEY) : null;
        prizmodOwner = source.hasUUID(OWNER_KEY) ? source.getUUID(OWNER_KEY) : null;
        prizmodBaby = source.getBoolean(BABY_KEY);
        legacy.remove(ENTRY_KEY);
        legacy.remove(OWNER_KEY);
        legacy.remove(BABY_KEY);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);

        entityData.get(OWNER).ifPresent(owner -> tag.putUUID("Owner", owner));
        saveLink(tag);

        carry.save(tag);
        tag.putString("SpeciesKey", getSpeciesKey());
        tag.putInt("TextureVariant", getTextureVariant());
        tag.putString("Stage", getStage().name());

        tag.putBoolean("RangePaused", isRangePaused());
        rangePause.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loadLink(tag);
        carry.load(tag);
        setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0);

        entityData.set(OWNER, tag.hasUUID("Owner") ? Optional.of(tag.getUUID("Owner")) : Optional.empty());

        if (tag.contains("SpeciesKey")) {
            setSpeciesKey(tag.getString("SpeciesKey"));
        }

        if (tag.contains("TextureVariant")) {
            setTextureVariant(tag.getInt("TextureVariant"));
        }

        if (tag.contains("Stage")) {
            try {
                setStage(SpectrobeStage.valueOf(tag.getString("Stage")));
            } catch (IllegalArgumentException unknownStage) {
                setStage(SpectrobeStage.CHILD);
            }
        }

        if (tag.contains("RangePaused")) {
            setRangePaused(tag.getBoolean("RangePaused"));
        }

        rangePause.load(tag);
        var oldName = getCustomName();
        if (oldName != null && prizmodBaby) {
            var text = oldName.getString();
            if (text.contains("♛") || text.contains("⚒")) setCustomName(
                SpectrobeNames.name(
                    getSpeciesKey(),
                    text.contains("♛"),
                    text.contains("⚒")
                )
            );
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(
        ServerLevelAccessor level,
        DifficultyInstance difficulty,
        MobSpawnType reason,
        SpawnGroupData spawnData
    ) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData);

        if (!this.level().isClientSide) {
            if ("unknown".equals(getSpeciesKey())) {
                setSpeciesKey(DEFAULT_SPECIES);
            }

            if (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND) {
                int count = TEXTURE_VARIANTS;
                setTextureVariant(this.random.nextInt(count));
            }

            if (
                entityData.get(OWNER).isEmpty() && (reason == MobSpawnType.SPAWN_EGG || reason == MobSpawnType.COMMAND)
            ) {
                Player nearest = this.level().getNearestPlayer(this, 6.0);
                if (nearest != null) {
                    setOwner(nearest);
                }
            }
        }

        return data;
    }
}
