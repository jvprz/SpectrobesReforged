package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.KomainuMotion;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Attacks;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * GeckoLib controllers for a Spectrobe: the main pose ({@code main}), eye blinks ({@code blink}) and
 * the triggered cry ({@code voice}). Which clips play depends on the species rig in its companion profile.
 */
final class SpectrobeAnimator {

    /** One-shot clips by name, for the fighters' moves. */
    private static final java.util.Map<String, RawAnimation> CLIPS = new java.util.concurrent.ConcurrentHashMap<>();

    private static RawAnimation clip(String name) {
        return CLIPS.computeIfAbsent(name, n -> RawAnimation.begin().thenPlay(n));
    }
    static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"),
        WALK = RawAnimation.begin().thenLoop("walk"),
        RUN = RawAnimation.begin().thenLoop("run"),
        SNIFF = RawAnimation.begin().thenLoop("sniff"),
        CURIOUS = RawAnimation.begin().thenLoop("curious"),
        INTERESTED = RawAnimation.begin().thenLoop("interested"),
        CARRY = RawAnimation.begin().thenLoop("carry"),
        HAPPY = RawAnimation.begin().thenLoop("happy"),
        EAT = RawAnimation.begin().thenLoop("eat"),
        BLINK = RawAnimation.begin().thenPlay("blink"),
        DETAILED_INTEREST = RawAnimation.begin().thenPlayAndHold("interested"),
        DETAILED_JUMP = RawAnimation.begin().thenPlay("jump"),
        DETAILED_CRY = RawAnimation.begin().thenPlay("cry");

    private final SpectrobeEntity mob;
    private boolean companionRunning, blinkPlaying, lastSniffingState;
    private double nextBlinkAt = Double.NaN, blinkUntil;

    SpectrobeAnimator(SpectrobeEntity mob) {
        this.mob = mob;
    }

    void register(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(mob, "main", 5, this::main));
        controllers.add(new AnimationController<>(mob, "blink", 0, this::blink));
        var voice = new AnimationController<>(mob, "voice", 0, state -> PlayState.STOP).triggerableAnim("cry", DETAILED_CRY);
        // Evaluated every frame: the species can change after the controllers register (previews, evolution).
        voice.setAnimationSpeedHandler(entity -> entity.companionProfile().voiceSpeed());
        controllers.add(voice);
    }

    private boolean sniffing() {
        return mob.isRangePaused() && mob.isClientScanDetecting();
    }

    /** Restarts the clip when sniffing starts or stops, so the switch is never blended mid-loop. */
    private boolean updateSniffing(AnimationState<SpectrobeEntity> state) {
        boolean sniffing = sniffing();
        if (sniffing != lastSniffingState) {
            state.getController().forceAnimationReset();
            lastSniffingState = sniffing;
        }
        return sniffing;
    }

    private PlayState main(AnimationState<SpectrobeEntity> state) {
        if (mob.isPreviewAnimationFrozen()) return PlayState.STOP;
        if (mob.isPrizmodPreview()) return state.setAndContinue(IDLE);
        if (mob.isFighter()) {
            var profile = Attacks.of(mob);
            if (mob.strike() == 1) return state.setAndContinue(clip(profile.basic().animation()));
            if (mob.strike() == 2) return state.setAndContinue(clip(profile.ability().animation()));
            if (mob.strike() == SpectrobeEntity.CHARGING && profile.ability().chargeAnimation() != null)
                return state.setAndContinue(clip(profile.ability().chargeAnimation()));
            if (mob.hurtTime > 0) return state.setAndContinue(clip("hurt"));
            return state.setAndContinue(state.isMoving() ? (mob.getDeltaMovement().horizontalDistanceSqr() > .04 ? RUN : WALK) : IDLE);
        }
        if (mob.hasExtendedMovement()) return extended(state);
        boolean sniffing = updateSniffing(state);

        if (mob.isRangePaused()) {
            state.getController().setAnimationSpeed(1);
            state.setAnimation(sniffing ? SNIFF : IDLE);
            return PlayState.CONTINUE;
        }

        boolean life = Config.livingCompanions();
        boolean expressive = life && mob.companionProfile().rig().expressive();
        state.getController().setAnimationSpeed(1);
        if (life && mob.getReaction() == 2 && !mob.hasCarriedMineral() && !"unknown".equals(mob.getSpeciesKey()))
            state.setAnimation(EAT);
        else if (state.isMoving()) {
            state.getController().setAnimationSpeed(life ? Mth.clamp(state.getLimbSwingAmount() * 2 + .7, .75, 1.5) : 1);
            state.setAnimation(WALK);
        } else if (expressive && mob.getReaction() == 1) state.setAnimation(HAPPY);
        else if (life && mob.getLifeGesture() == 1) state.setAnimation(expressive ? CURIOUS : SNIFF);
        else if (expressive && mob.hasCarriedMineral()) state.setAnimation(CARRY);
        else if (expressive && mob.getLifeGesture() == 2) state.setAnimation(INTERESTED);
        else state.setAnimation(IDLE);

        return PlayState.CONTINUE;
    }

    /** Extended and detailed rigs: run, jump and held interest on top of the shared clips. */
    private PlayState extended(AnimationState<SpectrobeEntity> state) {
        boolean sniffing = updateSniffing(state);
        state.getController().setAnimationSpeed(1);
        if (mob.isRangePaused()) {
            companionRunning = false;
            state.setAnimation(sniffing ? SNIFF : IDLE);
            return PlayState.CONTINUE;
        }
        boolean life = Config.livingCompanions();
        if (life && mob.getReaction() == 2 && !mob.hasCarriedMineral()) {
            state.setAnimation(EAT);
            return PlayState.CONTINUE;
        }
        if (life && mob.getLifeGesture() == 3 && !mob.hasCarriedMineral()) {
            companionRunning = false;
            state.setAnimation(DETAILED_JUMP);
            return PlayState.CONTINUE;
        }
        if (state.isMoving()) {
            companionRunning = KomainuMotion.running(companionRunning, state.getLimbSwingAmount());
            state.getController().setAnimationSpeed(
                companionRunning
                    ? Mth.clamp(.8 + state.getLimbSwingAmount() * .25, .85, 1.15)
                    : Mth.clamp(.75 + state.getLimbSwingAmount() * .5, .75, 1.15)
            );
            state.setAnimation(companionRunning ? RUN : WALK);
            return PlayState.CONTINUE;
        }
        companionRunning = false;
        if (mob.hasCarriedMineral()) state.setAnimation(life && !mob.hasDetailedCompanionRig() ? CARRY : IDLE);
        else if (life && mob.getReaction() == 1) state.setAnimation(HAPPY);
        else if (life && mob.getLifeGesture() == 1) state.setAnimation(CURIOUS);
        else if (life && mob.getLifeGesture() == 2) state.setAnimation(
            mob.companionProfile().holdInterest() ? DETAILED_INTEREST : INTERESTED
        );
        else state.setAnimation(IDLE); // Carrying is normal locomotion/idle with the item attached, never a missing clip.
        return PlayState.CONTINUE;
    }

    private PlayState blink(AnimationState<SpectrobeEntity> state) {
        if (mob.isPreviewAnimationFrozen() || "unknown".equals(mob.getSpeciesKey())) return PlayState.STOP;
        double now = (mob.isPrizmodPreview() ? mob.getTick(mob) : mob.level().getGameTime()) + state.getPartialTick();
        if (mob.getReaction() == 1) {
            blinkPlaying = false;
            nextBlinkAt = now + 60;
            return PlayState.STOP;
        }
        var random = mob.getRandom();
        if (Double.isNaN(nextBlinkAt)) nextBlinkAt = now + 40 + random.nextInt(80);
        if (!blinkPlaying && now >= nextBlinkAt) {
            blinkPlaying = true;
            blinkUntil = now + 4;
            state.getController().forceAnimationReset();
        }
        if (blinkPlaying && now < blinkUntil) {
            state.setAnimation(BLINK);
            return PlayState.CONTINUE;
        }
        if (blinkPlaying) {
            blinkPlaying = false;
            nextBlinkAt = now + (random.nextInt(9) == 0 ? 9 : 60 + random.nextInt(90));
        }
        return PlayState.STOP;
    }
}
