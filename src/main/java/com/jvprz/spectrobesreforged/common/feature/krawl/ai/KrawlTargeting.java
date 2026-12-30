package com.jvprz.spectrobesreforged.common.feature.krawl.ai;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Who a Krawl goes for. Every half second it weighs the players and fighting Spectrobes around it: the nearest is
 * preferred, but one that several Krawl are already on counts as farther, so a wave spreads out between a player and
 * their Spectrobe; whoever has been hurting it most counts as nearer. It keeps its current target unless another is
 * clearly better, so it does not flip back and forth. Krawl of a vortex raid search wider and need no line of sight,
 * so they never lose the fight behind a rock and wander off.
 */
public final class KrawlTargeting {

    /** Extra distance, in blocks, for each other Krawl already attacking a candidate. */
    static final double CROWD = 5;
    /** How much nearer the current target counts, so it only switches for a clearly better one. */
    static final double STICKY = 2.5;
    /** Search radius of a raid Krawl. */
    static final double RAID_RANGE = 32;

    /** Recent damage taken from each attacker; it fades over a few seconds. */
    private final Map<UUID, Float> damage = new HashMap<>();
    private int nextCheck;

    /** Remembers who hit it and how hard. */
    public void hurtBy(LivingEntity attacker, float amount) {
        if (attacker == null) return;
        damage.merge(attacker.getUUID(), amount, Float::sum);
        nextCheck = 0;
    }

    public void tick(KrawlEntity krawl) {
        if (krawl.tickCount % 20 == 0) damage.replaceAll((id, amount) -> amount * .75F);
        damage.values().removeIf(amount -> amount < .2F);
        var current = krawl.getTarget();
        if (current != null && lost(krawl, current, range(krawl) + 8)) {
            krawl.setTarget(null);
            current = null;
        }
        if (krawl.tickCount < nextCheck) return;
        nextCheck = krawl.tickCount + 10;
        boolean raid = raid(krawl);
        double range = range(krawl);
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        // Only players and fighting Spectrobes can be targets: look those up instead of every living thing around.
        var candidates = new java.util.ArrayList<LivingEntity>();
        for (var player : krawl.level().players()) if (valid(krawl, player, range)) candidates.add(player);
        candidates.addAll(krawl.level().getEntitiesOfClass(SpectrobeEntity.class, krawl.getBoundingBox().inflate(range),
            c -> valid(krawl, c, range)));
        if (candidates.isEmpty()) return;
        // The other Krawl that could be crowding any candidate (24 blocks around it, plus room for both boxes),
        // looked up once instead of once per candidate.
        var others = krawl.level().getEntitiesOfClass(KrawlEntity.class, krawl.getBoundingBox().inflate(range + 27),
            k -> k != krawl && k.isAlive() && k.getTarget() != null);
        for (var candidate : candidates) {
            boolean known = candidate == current || damage.containsKey(candidate.getUUID());
            if (!raid && !known && !krawl.hasLineOfSight(candidate)) continue;
            double score = score(krawl, candidate, current, crowd(others, candidate));
            if (score < bestScore) {
                bestScore = score;
                best = candidate;
            }
        }
        if (best != null && best != current) krawl.setTarget(best);
    }

    double score(KrawlEntity krawl, LivingEntity candidate, LivingEntity current) {
        return score(krawl, candidate, current, crowd(krawl, candidate));
    }

    double score(KrawlEntity krawl, LivingEntity candidate, LivingEntity current, int crowd) {
        double score = krawl.distanceTo(candidate) + CROWD * crowd;
        float hurt = damage.getOrDefault(candidate.getUUID(), 0F);
        if (hurt > 0) score -= 3 + Math.min(8, hurt / krawl.getMaxHealth() * 20);
        if (candidate == current) score -= STICKY;
        return score;
    }

    /** Other Krawl nearby already going for this candidate. */
    static int crowd(KrawlEntity krawl, LivingEntity candidate) {
        return krawl.level().getEntitiesOfClass(KrawlEntity.class, candidate.getBoundingBox().inflate(24),
            k -> k != krawl && k.isAlive() && k.getTarget() == candidate).size();
    }

    /** The same count from Krawl already looked up: those going for it within 24 blocks of it. */
    static int crowd(java.util.List<KrawlEntity> others, LivingEntity candidate) {
        var area = candidate.getBoundingBox().inflate(24);
        int count = 0;
        for (var k : others) if (k.getTarget() == candidate && k.getBoundingBox().intersects(area)) count++;
        return count;
    }

    /** Whether another Krawl is in the middle of attacking this target, so this one should wait its turn. */
    public static boolean othersAttacking(KrawlEntity krawl, LivingEntity target) {
        return !krawl.level().getEntitiesOfClass(KrawlEntity.class, krawl.getBoundingBox().inflate(16),
            k -> k != krawl && k.isAlive() && k.getTarget() == target && k.isAttackingAnimation()).isEmpty();
    }

    static boolean raid(KrawlEntity krawl) {
        return krawl.isFromVortex();
    }

    static double range(KrawlEntity krawl) {
        if (raid(krawl)) return RAID_RANGE;
        var follow = krawl.getAttribute(Attributes.FOLLOW_RANGE);
        return follow == null ? 16 : follow.getValue();
    }

    /** A target set by anything (a spawn, a test) is kept until it dies, leaves, becomes untouchable or gets far away. */
    static boolean lost(KrawlEntity krawl, LivingEntity target, double range) {
        return !target.isAlive() || target.isRemoved() || target.isSpectator() || target.level() != krawl.level() ||
            (target instanceof Player player && player.isCreative()) || krawl.distanceToSqr(target) > range * range;
    }

    /** Players in survival or adventure, and Spectrobes that are out fighting beside their owner. */
    static boolean valid(KrawlEntity krawl, LivingEntity target, double range) {
        if (!target.isAlive() || target.isSpectator() || target.level() != krawl.level() || !krawl.canAttack(target)) return false;
        if (krawl.distanceToSqr(target) > range * range) return false;
        if (target instanceof Player player) return !player.isCreative();
        return target instanceof SpectrobeEntity spectrobe && spectrobe.isFighter() && spectrobe.isFromPrizmod();
    }
}
