package com.jvprz.spectrobesreforged.common.feature.krawl.ai;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;

/**
 * Krawl that attack from a distance: walk closer until the target is in range and in sight, back away when it gets
 * too close, and attack once per {@code combat.attack_interval}.
 */
public final class KrawlRangedAttackGoal extends Goal {

    private final KrawlEntity mob;
    private int nextAttack;
    private int repath, waited;

    public KrawlRangedAttackGoal(KrawlEntity mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        var target = mob.getTarget();
        return !mob.attack().melee() && target != null && target.isAlive() && mob.canAttack(target);
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        var target = mob.getTarget();
        if (target == null) return;
        var style = mob.attack();
        mob.getLookControl().setLookAt(target, 30, 30);
        // The attack animation roots the Krawl in place until it ends.
        if (mob.isAttackingAnimation()) {
            mob.getNavigation().stop();
            return;
        }
        double distance = mob.distanceTo(target);
        boolean sees = mob.hasLineOfSight(target);
        if (repath > 0) repath--;
        if (distance > style.attackDistance || !sees) {
            if (repath == 0 || mob.getNavigation().isDone()) {
                mob.getNavigation().moveTo(target, 1.0);
                repath = 10;
            }
            return;
        }
        if (distance < style.retreatDistance) {
            if (repath == 0 || mob.getNavigation().isDone()) {
                var away = DefaultRandomPos.getPosAway(mob, 8, 4, target.position());
                if (away != null) mob.getNavigation().moveTo(away.x, away.y, away.z, 1.15);
                repath = 10;
            }
            // Still attacks while backing away if it is ready, so cornering it is not a free win.
            if (mob.tickCount < nextAttack) return;
        } else {
            mob.getNavigation().stop();
        }
        if (mob.tickCount >= nextAttack) {
            // Krawl take turns: wait a moment while another one is attacking the same target.
            if (waited < KrawlMeleeAttackGoal.MAX_WAIT && KrawlTargeting.othersAttacking(mob, target)) {
                waited++;
                return;
            }
            waited = 0;
            mob.getNavigation().stop();
            mob.startDelayedAttack(target);
            var definition = mob.getDefinition();
            nextAttack = mob.tickCount + (definition == null || definition.combat() == null ? 20 : definition.combat().attackInterval());
        }
    }
}
