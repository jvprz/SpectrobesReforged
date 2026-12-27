package com.jvprz.spectrobesreforged.common.feature.krawl.ai;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

public class KrawlMeleeAttackGoal extends MeleeAttackGoal {

    private final KrawlEntity krawl;
    private int nextStrike;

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
    protected void checkAndPerformAttack(LivingEntity target) {
        if (this.canPerformAttack(target) && !krawl.isAttackingAnimation() && krawl.tickCount >= nextStrike) {
            // Each species attacks at its own pace (combat.attack_interval).
            nextStrike = krawl.tickCount + krawl.getDefinition().combat().attackInterval();
            this.resetAttackCooldown();
            this.krawl.swing(InteractionHand.MAIN_HAND);
            this.krawl.startDelayedAttack(target);
        }
    }
}
