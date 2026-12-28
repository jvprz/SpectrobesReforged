package com.jvprz.spectrobesreforged.common.feature.krawl.ai;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.phys.Vec3;

public class KrawlMeleeAttackGoal extends MeleeAttackGoal {

    private final KrawlEntity krawl;
    private int nextStrike;
    /** Ticks spent waiting for another Krawl to finish its attack; past MAX_WAIT it attacks anyway. */
    private int waited, repath;
    static final int MAX_WAIT = 30;
    static final double FLANK_DISTANCE = 2.8;

    public KrawlMeleeAttackGoal(KrawlEntity krawl, double speedModifier, boolean followingTargetEvenIfNotSeen) {
        super(krawl, speedModifier, followingTargetEvenIfNotSeen);
        this.krawl = krawl;
    }

    /** Ranged styles use {@link KrawlRangedAttackGoal} instead. */
    @Override
    public boolean canUse() {
        return krawl.attack().melee() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return krawl.attack().melee() && super.canContinueToUse();
    }

    @Override
    public void stop() {
        super.stop();
        waited = 0;
    }

    /**
     * Krawl take turns: while another is attacking the same target, one that is already close circles to the
     * target's side instead of piling in, and strikes once the other has finished.
     */
    @Override
    public void tick() {
        var target = krawl.getTarget();
        if (target != null && !krawl.isAttackingAnimation() && krawl.distanceTo(target) < 4.5 && waitingTurn(target)) {
            krawl.getLookControl().setLookAt(target, 30, 30);
            if (repath-- <= 0 || krawl.getNavigation().isDone()) {
                flank(target);
                repath = 10;
            }
            return;
        }
        super.tick();
    }

    private boolean waitingTurn(LivingEntity target) {
        boolean others = others(target);
        if (waited >= MAX_WAIT || !others) {
            if (!others) waited = 0;
            return false;
        }
        waited++;
        return true;
    }

    private int othersTick = -1;
    private boolean othersCached;

    /** Whether another Krawl is attacking this target, looked up once per tick. */
    private boolean others(LivingEntity target) {
        if (othersTick != krawl.tickCount) {
            othersTick = krawl.tickCount;
            othersCached = KrawlTargeting.othersAttacking(krawl, target);
        }
        return othersCached;
    }

    /** A spot beside the target, to the side this Krawl is already on, rotated away from the one attacking. */
    private void flank(LivingEntity target) {
        var from = krawl.position().subtract(target.position()).multiply(1, 0, 1);
        if (from.lengthSqr() < 1e-4) from = new Vec3(1, 0, 0);
        double turn = Math.toRadians(krawl.getId() % 2 == 0 ? 55 : -55);
        var dir = from.normalize();
        var side = new Vec3(dir.x * Math.cos(turn) - dir.z * Math.sin(turn), 0, dir.x * Math.sin(turn) + dir.z * Math.cos(turn));
        var spot = target.position().add(side.scale(FLANK_DISTANCE));
        krawl.getNavigation().moveTo(spot.x, spot.y, spot.z, 0.9);
    }

    @Override
    protected void checkAndPerformAttack(LivingEntity target) {
        if (this.canPerformAttack(target) && !krawl.isAttackingAnimation() && krawl.tickCount >= nextStrike
            && (waited >= MAX_WAIT || !others(target))) {
            waited = 0;
            // Each species attacks at its own pace (combat.attack_interval).
            var definition = krawl.getDefinition();
            nextStrike = krawl.tickCount + (definition == null || definition.combat() == null ? 20 : definition.combat().attackInterval());
            this.resetAttackCooldown();
            this.krawl.swing(InteractionHand.MAIN_HAND);
            this.krawl.startDelayedAttack(target);
        }
    }
}
