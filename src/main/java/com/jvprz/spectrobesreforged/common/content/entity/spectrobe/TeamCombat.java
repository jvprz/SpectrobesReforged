package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.PlayerState;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.SludgeBomb;
import com.jvprz.spectrobesreforged.common.feature.battle.Battle;
import com.jvprz.spectrobesreforged.common.feature.krawl.ai.KrawlAttack;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Attacks;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Moves;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Strike;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.team.AbilityCharge;
import com.jvprz.spectrobesreforged.common.feature.team.TeamDeploy;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * How the team member out with its owner fights: it picks a Krawl, chases it, dodges danger, runs its attacks and
 * charges its ability when ordered. One instance per deployed Spectrobe. Who is out, and the ability charge itself,
 * live in {@link TeamDeploy} and {@link AbilityCharge}.
 */
public final class TeamCombat {
    private int frame, cooldown, chargeTicks, orderTicks, nextScan;
    /** Ticks a charged ability may chase its target before the charge is given back. */
    static final int ORDER_TIMEOUT = 140;
    private boolean charged, charging, orderCharged;
    /** How long the ability charges before it strikes. */
    public static final int CHARGE_TICKS = 20;
    private KrawlEntity order;

    /** The move in progress, or null between moves. */
    private Strike strike;

    /** A charged ability that never landed gives the charge back. */
    public static void refund(ServerPlayer p, TeamCombat combat) {
        if (combat != null && (combat.charging || combat.orderCharged)) {
            combat.charging = combat.orderCharged = false;
            combat.order = null;
            AbilityCharge.set(p, AbilityCharge.CHARGE_MAX);
        }
    }

    /** One tick of the team member out fighting: catch up, pick a Krawl, chase it and run its moves. */
    void tick(SpectrobeEntity m, ServerLevel level) {
        if (!(m.getOwner().orElse(null) instanceof ServerPlayer p)) { m.discard(); return; }
        var e = TeamDeploy.active(p);
        if (e == null || !e.id().equals(m.entryId()) || !m.getUUID().equals(PlayerState.of(p).deployedFighter())) {
            refund(p, this);
            m.discard();
            return;
        }
        // Left behind (its owner rides or flies off): it catches up at once instead of popping out and back in.
        if (m.distanceToSqr(p) > 400) {
            var from = m.position();
            if (m.level() != p.level() || !TeamDeploy.place(m, p, level)) {
                refund(p, this);
                m.discard();
                return;
            }
            m.getNavigation().stop();
            focus = null;
            level.sendParticles(ParticleTypes.END_ROD, from.x, from.y + m.getBbHeight() * .5, from.z, 8, .3, .4, .3, .03);
        }
        // The worn custom part changes its model and its strength.
        m.getEntityData().set(SpectrobeEntity.PART, CustomParts.model(e.progress().part()));
        if (Math.abs(m.getHealth() - e.hpCur() / (float) Battle.HP_SCALE) > .01F) TeamDeploy.syncHealth(m, e);
        if (cooldown > 0) cooldown--;
        if (frame == 0) {
            if (charging) {
                charge(m, level);
                return;
            }
            // Its ability, ordered with R and charged up, goes first; if it cannot reach the target in time it gives up.
            if (orderCharged && ++orderTicks > ORDER_TIMEOUT) {
                refund(p, this);
                return;
            }
            if (order != null && (!order.isAlive() || order.distanceToSqr(m) > 400)) {
                order = null;
                if (orderCharged) {
                    // The ability's target is gone: aim at the nearest Krawl instead, or give the recharge back.
                    order = level.getEntitiesOfClass(KrawlEntity.class, m.getBoundingBox().inflate(14), KrawlEntity::isAlive).stream()
                        .min(Comparator.comparingDouble(k -> m.distanceToSqr(k))).orElse(null);
                    if (order == null) {
                        orderCharged = false;
                        AbilityCharge.set(p, AbilityCharge.CHARGE_MAX);
                    }
                }
            }
            // The ability's target comes first; otherwise it steps out of danger, then fights its chosen Krawl.
            KrawlEntity target = order;
            if (target == null) {
                if (avoid(m, level, p)) return;
                target = focus(m, p, level);
                if (target == null) {
                    if (m.tickCount % 5 == 0) follow(m, p);
                    return;
                }
            }
            charged = orderCharged && target == order;
            double reach = Attacks.profile(m.getSpeciesKey()).attack(charged).reach();
            if (m.distanceToSqr(target) > reach * reach) {
                // Badly hurt, it stays by its owner and only fights what comes to it.
                if (!charged && weak(m)) {
                    focus = null;
                    if (m.tickCount % 5 == 0) follow(m, p);
                    return;
                }
                // It keeps one path to its target and refreshes it now and then, so it runs smoothly.
                if (m.tickCount % 6 == 0 || m.getNavigation().isDone()) m.getNavigation().moveTo(target, 1.45);
                if (m.tickCount % 3 == 0)
                    level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + .1, m.getZ(), 2, .3, .05, .3, .01);
                return;
            }
            m.getNavigation().stop();
            if (cooldown > 0) return;
            var forward = target.position().subtract(m.position()).multiply(1, 0, 1);
            forward = forward.lengthSqr() < 1e-6 ? m.getLookAngle().multiply(1, 0, 1).normalize() : forward.normalize();
            float power = power() * (m.part() == 1 ? 1 + CustomParts.ATTACK_BONUS : 1);
            var species = SpectrobeSpeciesRegistry.getByKey(e.species());
            strike = new Strike(m, level, power, e.atk(),
                species == null ? "" : species.type().name(), forward);
            if (charged) {
                order = null;
                orderCharged = false;
            }
            m.getEntityData().set(SpectrobeEntity.STRIKE, charged ? 2 : 1);
        }
        frame++;
        var attack = Attacks.profile(m.getSpeciesKey()).attack(charged);
        float yaw = (float) Math.toDegrees(Math.atan2(-strike.forward.x, strike.forward.z));
        m.setYRot(yaw);
        m.yBodyRot = m.yHeadRot = yaw;
        Moves.tick(strike, attack, frame);
        if (frame == attack.animationEnd()) m.getEntityData().set(SpectrobeEntity.STRIKE, 0);
        if (frame >= attack.ticks()) {
            m.getEntityData().set(SpectrobeEntity.STRIKE, 0);
            strike = null;
            cooldown = restBetweenMoves();
            frame = 0;
        }
    }

    /** Power of a basic hit before battle math (Attack against Defense, element match-up), from the server config. */
    public static float power() {
        return Config.spectrobePower();
    }

    /** Ticks it waits after each move, so it cannot win a fight alone and its owner has to join in (server config). */
    public static int restBetweenMoves() {
        return Config.restBetweenMoves();
    }

    /** The Krawl it is fighting on its own, kept until it falls or a more urgent one shows up. */
    private KrawlEntity focus;

    /** Below this share of its health it stops chasing and stays by its owner. */
    static final float WEAK = .3F;

    static boolean weak(SpectrobeEntity m) {
        return m.getHealth() < m.getMaxHealth() * WEAK;
    }

    /**
     * Which Krawl it fights: one attacking its owner first, then one attacking it, then the most hurt and the
     * nearest. It looks around its owner, and goes for Krawl behind a nearby obstacle or shooting from afar when they
     * are attacking either of them. It sticks to its choice and only reconsiders every second.
     */
    private KrawlEntity focus(SpectrobeEntity m, ServerPlayer p, ServerLevel level) {
        if (focus != null && (!focus.isAlive() || focus.distanceToSqr(p) > 24 * 24 || focus.level() != level)) focus = null;
        if (focus != null && m.tickCount % 20 != 0) return focus;
        // With nothing around it looks again a few times a second, not every tick.
        if (focus == null && m.tickCount < nextScan) return null;
        var current = focus;
        focus = level.getEntitiesOfClass(KrawlEntity.class, p.getBoundingBox().inflate(16), k -> k.isAlive() && k.distanceToSqr(m) < 18 * 18 &&
                // The line-of-sight raycast last: only for Krawl not already known to be a threat.
                (k.getTarget() == p || k.getTarget() == m || k.distanceToSqr(m) < 8 * 8 || m.hasLineOfSight(k)))
            .stream().min(Comparator.comparingDouble(k -> threat(m, p, k, current))).orElse(null);
        if (focus == null) nextScan = m.tickCount + 5;
        return focus;
    }

    /** Lower is more urgent: distance, minus bonuses for threatening its owner or itself, being hurt, being its choice. */
    static double threat(SpectrobeEntity m, ServerPlayer p, KrawlEntity k, KrawlEntity current) {
        double score = Math.sqrt(m.distanceToSqr(k));
        if (k.getTarget() == p) score -= 8;
        if (k.getTarget() == m || m.getLastHurtByMob() == k) score -= 5;
        score -= (1 - k.getHealth() / k.getMaxHealth()) * 4;
        if (k == current) score -= 3;
        return score;
    }

    /**
     * Steps out of danger: away from a sludge bomb about to blow, or from a Krawl winding up a slam or a spore cloud
     * right next to it, leaning towards its owner. Returns whether it is dodging.
     */
    private boolean avoid(SpectrobeEntity m, ServerLevel level, ServerPlayer p) {
        Vec3 danger = null;
        double safe = 0;
        var bombRadius = SludgeBomb.RADIUS + 1.5;
        for (var bomb : level.getEntitiesOfClass(SludgeBomb.class,
            m.getBoundingBox().inflate(bombRadius), SludgeBomb::armed)) {
            danger = bomb.position();
            safe = bombRadius;
            break;
        }
        if (danger == null) for (var k : level.getEntitiesOfClass(KrawlEntity.class, m.getBoundingBox().inflate(4), k -> k.isAlive() && k.isAttackingAnimation() &&
            (k.attack() == KrawlAttack.SLAM ||
                k.attack() == KrawlAttack.SPORES))) {
            danger = k.position();
            safe = 4.5;
            break;
        }
        if (danger == null) return false;
        var away = m.position().subtract(danger).multiply(1, 0, 1);
        if (away.lengthSqr() < 1e-4) away = new Vec3(side(m), 0, 0);
        away = away.normalize();
        var toOwner = p.position().subtract(m.position()).multiply(1, 0, 1);
        if (toOwner.lengthSqr() > 1e-4) away = away.add(toOwner.normalize().scale(.4)).normalize();
        var spot = danger.add(away.scale(safe + .5));
        m.getNavigation().moveTo(spot.x, m.getY(), spot.z, 1.6);
        return true;
    }

    /** It keeps out of the way: it walks once its owner is more than 7 blocks off, and only to this distance. */
    static final double FOLLOW_START = 7, FOLLOW_REST = 4.5, PERSONAL_SPACE = 3;

    /**
     * Big Adults would crowd the player if they followed at a Child's distance: it heads for a spot behind and to
     * one side of its owner, stops a few blocks away, and steps back when the player walks into it.
     */
    private void follow(SpectrobeEntity m, ServerPlayer p) {
        double distance = Math.sqrt(m.distanceToSqr(p));
        boolean moving = !m.getNavigation().isDone();
        if (distance > FOLLOW_START || (moving && distance > FOLLOW_REST) || distance < PERSONAL_SPACE) {
            var look = p.getLookAngle().multiply(1, 0, 1);
            if (look.lengthSqr() < 1e-4) look = new Vec3(0, 0, 1);
            look = look.normalize();
            var side = new Vec3(-look.z, 0, look.x).scale(side(m) * 2.5);
            var spot = p.position().subtract(look.scale(FOLLOW_REST - 1)).add(side);
            m.getNavigation().moveTo(spot.x, spot.y, spot.z, distance > 12 ? 1.4 : 1.1);
        } else m.getNavigation().stop();
    }

    /** Which side of its owner it keeps to, picked once so it does not keep crossing in front of them. */
    private int side(SpectrobeEntity m) {
        if (sideSign == 0) sideSign = m.getRandom().nextBoolean() ? 1 : -1;
        return sideSign;
    }

    private int sideSign;

    /** Charging its ability: sparks gather faster and a rising note plays until it is ready. */
    private void charge(SpectrobeEntity m, ServerLevel level) {
        m.getNavigation().stop();
        chargeTicks++;
        if (order != null && order.isAlive()) {
            var to = order.position().subtract(m.position());
            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            m.setYRot(yaw);
            m.yBodyRot = m.yHeadRot = yaw;
        }
        float progress = Math.min(1F, chargeTicks / (float) CHARGE_TICKS);
        if (chargeTicks % 2 == 0) {
            for (int i = 0; i < 2 + (int) (progress * 4); i++) {
                double a = chargeTicks * .4 + i * Math.PI * 2 / 3, r = 1.2 - progress * .5;
                level.sendParticles(progress >= 1 ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
                    m.getX() + Math.cos(a) * r, m.getY() + .3 + (chargeTicks % 20) * .08, m.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
        }
        if (chargeTicks == 1)
            level.playSound(null, m.blockPosition(), ModSounds.sfx("spectrobe.charge"), net.minecraft.sounds.SoundSource.NEUTRAL, .9F, 1F);
        if (chargeTicks == CHARGE_TICKS) {
            level.playSound(null, m.blockPosition(), ModSounds.sfx("spectrobe.charged"), net.minecraft.sounds.SoundSource.NEUTRAL, 1F, 1F);
            level.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + m.getBbHeight() * .6, m.getZ(), 20, .4, .5, .4, .08);
        }
        // Fully charged: it goes for its target with its ability.
        if (chargeTicks >= CHARGE_TICKS) {
            charging = false;
            m.getEntityData().set(SpectrobeEntity.STRIKE, 0);
            orderCharged = true;
            orderTicks = 0;
            if (level.getServer() != null)
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, m.getX(), m.getY() + m.getBbHeight() + .2, m.getZ(), 6, .2, .1, .2, .05);
        }
    }

    /** The ability was used on this target: it charges up first, then strikes. */
    public boolean startCharge(SpectrobeEntity m, KrawlEntity target) {
        if (charging || orderCharged) return false;
        frame = 0;
        strike = null;
        m.getEntityData().set(SpectrobeEntity.STRIKE, SpectrobeEntity.CHARGING);
        order = target;
        charging = true;
        chargeTicks = 0;
        m.companionCry(.8F);
        return true;
    }
}
