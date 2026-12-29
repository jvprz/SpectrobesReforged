package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodAccess;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.*;
import com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeManager;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeLevels;
import com.jvprz.spectrobesreforged.common.registry.*;
import java.util.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class TeamCombat {
    private static final String ACTIVE = "SpectrobesActiveSpikan";
    private static final String ID = "SpectrobeId";
    private int frame, cooldown, chargeTicks, orderTicks, nextScan;
    /** Ticks a charged ability may chase its target before the charge is given back. */
    static final int ORDER_TIMEOUT = 140;
    private boolean charged, charging, orderCharged;
    /** How long the ability charges before it strikes. */
    public static final int CHARGE_TICKS = 20;
    private KrawlEntity order;

    /** The move in progress, or null between moves. */
    private com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Strike strike;

    private static PrizmodData data(ServerPlayer p) {
        return p.getData(ModAttachments.PRIZMOD.get());
    }

    private static SpectrobeEntry active(ServerPlayer p) {
        var tag = p.getPersistentData();
        if (!tag.hasUUID(ACTIVE) || !p.isAlive() || p.isSpectator()) return null;
        UUID id = tag.getUUID(ACTIVE);
        for (var e : data(p).getTeamView())
            if (id.equals(e == null ? null : e.id()) && deployable(e)) return e;
        return null;
    }

    /** A team member that can be sent out: a living adult form with a playable species. */
    static boolean deployable(SpectrobeEntry e) {
        if (e == null || e.isChild() || e.isDead()) return false;
        var species = SpectrobeSpeciesRegistry.getByKey(e.species());
        return species != null && species.initialStage() == SpectrobeStage.ADULT;
    }

    /** Sends out the team member in this slot, or calls it back if it is already out. */
    public static void toggle(ServerPlayer p, int slot, UUID expected) {
        var e = data(p).getTeamSlot(slot).orElse(null);
        if (e == null || !e.id().equals(expected)) return;
        if (!PrizmodAccess.carries(p)) {
            p.displayClientMessage(Component.translatable("message.spectrobesreforged.prizmod.required"), true);
            return;
        }
        var tag = p.getPersistentData();
        var name = Component.translatable("spectrobesreforged.spectrobe." + e.species());
        if (tag.hasUUID(ACTIVE) && tag.getUUID(ACTIVE).equals(e.id())) {
            recall(p);
            p.displayClientMessage(Component.translatable("spectrobesreforged.team.recalled", name), true);
            return;
        }
        if (!deployable(e)) {
            p.displayClientMessage(Component.translatable(e.isDead() ? "spectrobesreforged.team.fainted" : "spectrobesreforged.team.cannot", name), true);
            return;
        }
        recall(p);
        markOut(p, e.id());
        p.displayClientMessage(Component.translatable("spectrobesreforged.team.deployed", name), true);
    }

    /**
     * Quick switch: sends out the next living team member that can fight, after the one that is out (wrapping
     * around the team), or the first one if none is out. Says so when nobody else can come out.
     */
    public static void switchNext(ServerPlayer p) {
        var team = data(p).getTeamView();
        var tag = p.getPersistentData();
        UUID out = tag.hasUUID(ACTIVE) ? tag.getUUID(ACTIVE) : null;
        int current = -1;
        for (int i = 0; i < team.size(); i++) if (team.get(i) != null && team.get(i).id().equals(out)) current = i;
        for (int step = 1; step <= team.size(); step++) {
            int slot = Math.floorMod(current + step, team.size());
            var e = team.get(slot);
            if (slot == current || !deployable(e)) continue;
            recall(p);
            markOut(p, e.id());
            p.displayClientMessage(Component.translatable("spectrobesreforged.team.deployed",
                Component.translatable("spectrobesreforged.spectrobe." + e.species())), true);
            return;
        }
        p.displayClientMessage(Component.translatable(current >= 0 ? "spectrobesreforged.team.no_other" : "spectrobesreforged.team.none_ready"), true);
    }

    /** Sends out this team member, calling back any other one; used when an evolution scene ends. */
    public static void sendOut(ServerPlayer p, UUID id) {
        if (!PrizmodAccess.carries(p)) return;
        for (var e : data(p).getTeamView()) {
            if (e == null || !e.id().equals(id) || !deployable(e)) continue;
            recall(p);
            markOut(p, id);
            return;
        }
    }

    /** Records which team member is out (null for none) and tells the player's client. */
    static void markOut(ServerPlayer p, UUID id) {
        var tag = p.getPersistentData();
        if (id == null) tag.remove(ACTIVE);
        else tag.putUUID(ACTIVE, id);
        if (p.connection != null)
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new com.jvprz.spectrobesreforged.common.network.S2CTeamOut(java.util.Optional.ofNullable(id)));
    }

    /** Calls the deployed team member back into the Prizmod. */
    static void recall(ServerPlayer p) {
        var tag = p.getPersistentData();
        markOut(p, null);
        if (tag.hasUUID("SpikanMob") && p.serverLevel().getEntity(tag.getUUID("SpikanMob")) instanceof SpectrobeEntity m) {
            refund(p, m.combat());
            // It returns to the Prizmod in a fading spark.
            p.serverLevel().sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + m.getBbHeight() * .5, m.getZ(), 12, .3, .5, .3, .03);
            p.serverLevel().playSound(null, m.blockPosition(), ModSounds.sfx("spectrobe.recall"), net.minecraft.sounds.SoundSource.NEUTRAL, .8F, 1F);
            m.discard();
        }
        tag.remove("SpikanMob");
    }

    /** When a vortex raid starts, the first team member able to fight comes out to help. */
    public static void deployLead(ServerPlayer p) {
        if (!PrizmodAccess.carries(p)) return;
        var tag = p.getPersistentData();
        for (var e : data(p).getTeamView()) {
            if (!deployable(e)) continue;
            if (tag.hasUUID(ACTIVE) && tag.getUUID(ACTIVE).equals(e.id())) return;
            recall(p);
            markOut(p, e.id());
            p.displayClientMessage(Component.translatable("spectrobesreforged.team.deployed", Component.translatable("spectrobesreforged.spectrobe." + e.species())), true);
            return;
        }
    }

    /** The team member out with the player, or null. */
    public static UUID outId(ServerPlayer p) {
        var tag = p.getPersistentData();
        return tag.hasUUID(ACTIVE) ? tag.getUUID(ACTIVE) : null;
    }

    /** Whether this team member is the one out with the player right now. */
    public static boolean isOut(ServerPlayer p, UUID id) {
        var tag = p.getPersistentData();
        return tag.hasUUID(ACTIVE) && tag.getUUID(ACTIVE).equals(id);
    }

    /*
     * There is no passive regeneration: the team recovers at a healing pod, after winning a raid, or with serums.
     */

    /** Whether any team member is hurt or fainted. */
    public static boolean needsHealing(ServerPlayer p) {
        return data(p).getTeamView().stream().anyMatch(m -> m != null && m.hpCur() < m.hp());
    }

    /** Heals the whole team and revives fainted members; returns whether anything changed. */
    public static boolean healTeam(ServerPlayer p) {
        var book = data(p);
        boolean healed = false;
        for (int i = 0; i < 6; i++) {
            var m = book.getTeamSlot(i).orElse(null);
            if (m == null || m.hpCur() >= m.hp()) continue;
            book.replaceEntry(m.id(), m.healFull());
            healed = true;
        }
        if (healed) PrizmodSync.sync(p, book);
        return healed;
    }

    /** Players whose team health changed in a fight; their Prizmod is synced at most twice a second. */
    private static final Set<UUID> HURT = new HashSet<>();

    /** The team's health changed: the Prizmod view catches up on the next half-second, or now if one fainted. */
    public static void syncSoon(ServerPlayer p, boolean now) {
        if (now) {
            HURT.remove(p.getUUID());
            PrizmodSync.sync(p, data(p));
        } else HURT.add(p.getUUID());
    }

    @SubscribeEvent
    public static void logout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        HURT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void deploy(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        if (HURT.remove(p.getUUID())) PrizmodSync.sync(p, data(p));
        var e = active(p);
        var tag = p.getPersistentData();
        // Without a Prizmod it goes back in; it stays saved in the team and can come out again later.
        if (!PrizmodAccess.carries(p)) {
            if (tag.hasUUID(ACTIVE)) {
                recall(p);
                if (e != null) p.displayClientMessage(Component.translatable("spectrobesreforged.team.recalled",
                    Component.translatable("spectrobesreforged.spectrobe." + e.species())), true);
            }
            return;
        }
        if (e == null) {
            // It fainted, left the team or its owner died: it is no longer out, and must not pop back later.
            if (tag.hasUUID(ACTIVE)) {
                UUID id = tag.getUUID(ACTIVE);
                var fainted = data(p).getTeamView().stream().filter(m -> m != null && m.id().equals(id) && m.isDead()).findFirst();
                recall(p);
                fainted.ifPresent(m -> p.displayClientMessage(Component.translatable("spectrobesreforged.team.fainted",
                    Component.translatable("spectrobesreforged.spectrobe." + m.species())), true));
            }
            return;
        }
        var level = p.serverLevel();
        if (tag.hasUUID("SpikanMob") && level.getEntity(tag.getUUID("SpikanMob")) instanceof SpectrobeEntity) return;
        var m = ModEntities.SPECTROBE.get().create(level);
        if (m == null) return;
        m.setSpeciesKey(e.species());
        m.setStage(SpectrobeStage.ADULT);
        m.setOwner(p);
        m.setTextureVariant(e.color());
        m.refreshGoalsForCurrentStage();
        m.refreshDimensions();
        m.getPersistentData().putUUID(ID, e.id());
        m.getPersistentData().putUUID("PrizmodOwner", p.getUUID());
        syncHealth(m, e);
        m.setPersistenceRequired();
        if (place(m, p, level) && level.addFreshEntity(m)) {
            tag.putUUID("SpikanMob", m.getUUID());
            // It comes out of the Prizmod in a burst of light.
            level.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + m.getBbHeight() * .5, m.getZ(), 18, .4, .6, .4, .06);
            level.playSound(null, m.blockPosition(), ModSounds.sfx("spectrobe.deploy"), net.minecraft.sounds.SoundSource.NEUTRAL, .9F, 1F);
        }
    }

    /** Moves it to free standing ground around its owner; returns whether there was any. */
    private static boolean place(SpectrobeEntity m, ServerPlayer p, ServerLevel level) {
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            m.moveTo(p.getX()+3.5*Math.cos(angle), p.getY(), p.getZ()+3.5*Math.sin(angle), p.getYRot(), 0);
            if (level.noCollision(m) && !level.noCollision(m, m.getBoundingBox().move(0,-.6,0))) return true;
        }
        return false;
    }

    /** A charged ability that never landed gives the charge back. */
    private static void refund(ServerPlayer p, TeamCombat combat) {
        if (combat != null && (combat.charging || combat.orderCharged)) {
            combat.charging = combat.orderCharged = false;
            combat.order = null;
            setCharge(p, CHARGE_MAX);
        }
    }

    void tick(SpectrobeEntity m, ServerLevel level) {
        if (!(m.getOwner().orElse(null) instanceof ServerPlayer p)) { m.discard(); return; }
        var e = active(p);
        var tag = p.getPersistentData();
        if (e == null || !e.id().equals(m.getPersistentData().getUUID(ID)) ||
            !tag.hasUUID("SpikanMob") || !m.getUUID().equals(tag.getUUID("SpikanMob"))) {
            refund(p, this);
            m.discard();
            return;
        }
        // Left behind (its owner rides or flies off): it catches up at once instead of popping out and back in.
        if (m.distanceToSqr(p) > 400) {
            var from = m.position();
            if (m.level() != p.level() || !place(m, p, level)) {
                refund(p, this);
                m.discard();
                return;
            }
            m.getNavigation().stop();
            focus = null;
            level.sendParticles(ParticleTypes.END_ROD, from.x, from.y + m.getBbHeight() * .5, from.z, 8, .3, .4, .3, .03);
        }
        // The worn custom part changes its model and its strength.
        m.getEntityData().set(SpectrobeEntity.PART, com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts.model(e.progress().part()));
        if (Math.abs(m.getHealth() - e.hpCur() / (float) com.jvprz.spectrobesreforged.common.feature.battle.Battle.HP_SCALE) > .01F) syncHealth(m, e);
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
                        setCharge(p, CHARGE_MAX);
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
            var moves = com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Movesets.of(m.getSpeciesKey());
            double reach = charged ? moves.abilityReach() : moves.basicReach();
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
            float power = power() * (m.part() == 1 ? 1 + com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts.ATTACK_BONUS : 1);
            var species = SpectrobeSpeciesRegistry.getByKey(e.species());
            strike = new com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Strike(m, level, power, e.atk(),
                species == null ? "" : species.type().name(), forward);
            if (charged) {
                order = null;
                orderCharged = false;
            }
            m.getEntityData().set(SpectrobeEntity.STRIKE, charged ? 2 : 1);
        }
        frame++;
        var moves = com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Movesets.of(m.getSpeciesKey());
        float yaw = (float) Math.toDegrees(Math.atan2(-strike.forward.x, strike.forward.z));
        m.setYRot(yaw);
        m.yBodyRot = m.yHeadRot = yaw;
        if (charged) moves.ability(strike, frame);
        else moves.basic(strike, frame);
        if (frame == (charged ? moves.abilityAnimationEnd() : moves.basicAnimationEnd())) m.getEntityData().set(SpectrobeEntity.STRIKE, 0);
        if (frame >= (charged ? moves.abilityTicks() : moves.basicTicks())) {
            m.getEntityData().set(SpectrobeEntity.STRIKE, 0);
            strike = null;
            cooldown = restBetweenMoves();
            frame = 0;
        }
    }

    /** Default power of a basic hit before battle math (Attack against Defense, element match-up). */
    public static final float POWER = 2.4F;
    /** Default ticks it waits after each move, so it cannot win a fight alone and its owner has to join in. */
    public static final int REST_BETWEEN_MOVES = 30;
    /** Default charge one player hit adds, and the extra per point of charge speed. */
    public static final int CHARGE_PER_HIT = 12, CHARGE_PER_SPEED = 3;

    /** Basic hit power from the server config ({@link #POWER} until it loads). */
    public static float power() {
        return com.jvprz.spectrobesreforged.common.config.Config.spectrobePower();
    }

    /** Rest between moves from the server config ({@link #REST_BETWEEN_MOVES} until it loads). */
    public static int restBetweenMoves() {
        return com.jvprz.spectrobesreforged.common.config.Config.restBetweenMoves();
    }

    /** In the world its health is its HP divided by Battle.HP_SCALE, so Krawl hits matter. */
    static void syncHealth(SpectrobeEntity m, SpectrobeEntry e) {
        float scale = com.jvprz.spectrobesreforged.common.feature.battle.Battle.HP_SCALE;
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(1, e.hp() / scale));
        m.setHealth(e.hpCur() / scale);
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
                (m.hasLineOfSight(k) || k.getTarget() == p || k.getTarget() == m || k.distanceToSqr(m) < 8 * 8))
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
        var bombRadius = com.jvprz.spectrobesreforged.common.content.entity.krawl.SludgeBomb.RADIUS + 1.5;
        for (var bomb : level.getEntitiesOfClass(com.jvprz.spectrobesreforged.common.content.entity.krawl.SludgeBomb.class,
            m.getBoundingBox().inflate(bombRadius), com.jvprz.spectrobesreforged.common.content.entity.krawl.SludgeBomb::armed)) {
            danger = bomb.position();
            safe = bombRadius;
            break;
        }
        if (danger == null) for (var k : level.getEntitiesOfClass(KrawlEntity.class, m.getBoundingBox().inflate(4), k -> k.isAlive() && k.isAttackingAnimation() &&
            (k.attack() == com.jvprz.spectrobesreforged.common.feature.krawl.ai.KrawlAttack.SLAM ||
                k.attack() == com.jvprz.spectrobesreforged.common.feature.krawl.ai.KrawlAttack.SPORES))) {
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

    /** Charging the hammerlash: sparks gather faster and a rising note plays until it is ready. */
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
        // Fully charged: it goes for its target with the hammerlash.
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
    boolean startCharge(SpectrobeEntity m, KrawlEntity target) {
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

    /** The Krawl its owner is looking at, or else the one nearest to the Spectrobe, within reach. */
    static KrawlEntity target(ServerPlayer p, SpectrobeEntity m) {
        var look = p.getLookAngle();
        var eye = p.getEyePosition();
        var krawl = p.serverLevel().getEntitiesOfClass(KrawlEntity.class, p.getBoundingBox().inflate(24), KrawlEntity::isAlive);
        var aimed = krawl.stream().filter(k -> {
            var to = k.position().add(0, k.getBbHeight() * .5, 0).subtract(eye);
            return to.lengthSqr() < 24 * 24 && to.normalize().dot(look) > .96;
        }).min(Comparator.comparingDouble(k -> k.distanceToSqr(p))).orElse(null);
        if (aimed != null) return aimed;
        return krawl.stream().filter(k -> k.distanceToSqr(m) < 14 * 14).min(Comparator.comparingDouble(k -> k.distanceToSqr(m))).orElse(null);
    }

    /**
     * The ability charges as its owner fights: every hit the player lands on a Krawl while a team member is out adds
     * to it, more for Spectrobes with a high charge speed. It is kept per player, so calling the Spectrobe back does
     * not reset it.
     */
    public static final int CHARGE_MAX = 100;
    private static final String ABILITY_CHARGE = "SpectrobeAbilityCharge";

    public static int abilityCharge(ServerPlayer p) {
        return Math.clamp(p.getPersistentData().getInt(ABILITY_CHARGE), 0, CHARGE_MAX);
    }

    /** Charge still missing; 0 when the ability can be used. */
    public static int abilityRemaining(ServerPlayer p) {
        return CHARGE_MAX - abilityCharge(p);
    }

    public static void setCharge(ServerPlayer p, int charge) {
        p.getPersistentData().putInt(ABILITY_CHARGE, Math.clamp(charge, 0, CHARGE_MAX));
        syncAbility(p);
    }

    /** Charge one player hit adds: 12, plus 3 per point of the fighter's charge speed (both configurable). */
    static int chargeGain(SpectrobeEntry e) {
        var species = SpectrobeSpeciesRegistry.getByKey(e.species());
        return com.jvprz.spectrobesreforged.common.config.Config.chargePerHit()
            + com.jvprz.spectrobesreforged.common.config.Config.chargePerSpeed() * (species == null ? 0 : species.stats().chargeSpeed());
    }

    /** The player's own hits on Krawl charge the ability of the team member that is out. */
    @SubscribeEvent
    public static void playerHit(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof KrawlEntity) || event.getNewDamage() <= 0) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        var e = active(p);
        var tag = p.getPersistentData();
        if (e == null || !tag.hasUUID("SpikanMob") || !(p.serverLevel().getEntity(tag.getUUID("SpikanMob")) instanceof SpectrobeEntity)) return;
        int before = abilityCharge(p);
        if (before >= CHARGE_MAX) return;
        setCharge(p, before + chargeGain(e));
        if (abilityCharge(p) >= CHARGE_MAX)
            p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), net.minecraft.sounds.SoundSource.NEUTRAL, .7F, 1.4F);
    }

    public static void syncAbility(ServerPlayer p) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,
            new com.jvprz.spectrobesreforged.common.network.S2CAbilityCooldown(abilityRemaining(p)));
    }

    /** The R key in combat: with the charge full, the deployed Spectrobe charges up and unleashes its ability. */
    public static void command(ServerPlayer p) {
        var tag = p.getPersistentData();
        if (!tag.hasUUID("SpikanMob") || !(p.serverLevel().getEntity(tag.getUUID("SpikanMob")) instanceof SpectrobeEntity m) || !m.isAlive()) return;
        var combat = m.combat();
        if (combat == null) return;
        int left = abilityRemaining(p);
        if (left > 0) {
            p.displayClientMessage(Component.translatable("spectrobesreforged.team.ability_wait", abilityCharge(p)), true);
            p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), net.minecraft.sounds.SoundSource.NEUTRAL, .6F, .7F);
            syncAbility(p);
            return;
        }
        var target = target(p, m);
        if (target == null) {
            p.displayClientMessage(Component.translatable("spectrobesreforged.team.no_target"), true);
            p.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), net.minecraft.sounds.SoundSource.NEUTRAL, .6F, .7F);
            return;
        }
        // Pressed again while the ability is still on its way: the charge is kept.
        if (combat.startCharge(m, target)) setCharge(p, 0);
    }

    /**
     * At the end of a vortex raid the team member that was out goes back into the Prizmod. Winning does not heal the
     * team: only a Healing Pod or serums do.
     */
    public static void returnAfterRaid(ServerPlayer p, boolean won) {
        var e = active(p);
        recall(p);
        if (e != null) p.displayClientMessage(Component.translatable("spectrobesreforged.team.recalled",
            Component.translatable("spectrobesreforged.spectrobe." + e.species())), true);
    }

    /** A player who logs in outside a raid does not bring a team member out with them. */
    @SubscribeEvent
    public static void login(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (p.getPersistentData().hasUUID(ACTIVE) && !com.jvprz.spectrobesreforged.common.feature.vortex.VortexEncounters.inActiveRaid(p)) recall(p);
        else markOut(p, p.getPersistentData().hasUUID(ACTIVE) ? p.getPersistentData().getUUID(ACTIVE) : null);
        syncAbility(p);
    }

}
