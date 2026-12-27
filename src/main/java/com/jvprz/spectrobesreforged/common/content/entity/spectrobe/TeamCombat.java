package com.jvprz.spectrobesreforged.common.content.entity.spectrobe;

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
    private int frame, cooldown, chargeTicks;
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

    /** Sends out this team member, calling back any other one; used when an evolution scene ends. */
    public static void sendOut(ServerPlayer p, UUID id) {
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
            // It returns to the Prizmod in a fading spark.
            p.serverLevel().sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + m.getBbHeight() * .5, m.getZ(), 12, .3, .5, .3, .03);
            p.serverLevel().playSound(null, m.blockPosition(), ModSounds.sfx("spectrobe.recall"), net.minecraft.sounds.SoundSource.NEUTRAL, .8F, 1F);
            m.discard();
        }
        tag.remove("SpikanMob");
    }

    /** When a vortex raid starts, the first team member able to fight comes out to help. */
    public static void deployLead(ServerPlayer p) {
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

    /** Whether this team member is the one out with the player right now. */
    public static boolean isOut(ServerPlayer p, UUID id) {
        var tag = p.getPersistentData();
        return tag.hasUUID(ACTIVE) && tag.getUUID(ACTIVE).equals(id);
    }

    /** Out of combat, living team members recover a twenty-fifth of their health every two seconds. */
    static final int REST_TICKS = 40;

    private static void rest(ServerPlayer p) {
        if (com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.PartEquipment.inCombat(p)) return;
        var book = data(p);
        boolean healed = false;
        for (var m : book.getTeamView()) {
            if (m == null || m.isDead() || m.hpCur() >= m.hp()) continue;
            book.replaceEntry(m.id(), m.withHpCur(Math.min(m.hp(), m.hpCur() + Math.max(1, m.hp() / 25))));
            healed = true;
        }
        if (healed) PrizmodSync.sync(p, book);
    }

    @SubscribeEvent
    public static void deploy(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        if (p.tickCount % REST_TICKS == 0) rest(p);
        var e = active(p);
        var tag = p.getPersistentData();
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
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(e.hp());
        m.setHealth(e.hpCur());
        m.setPersistenceRequired();
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            m.moveTo(p.getX()+3.5*Math.cos(angle), p.getY(), p.getZ()+3.5*Math.sin(angle), p.getYRot(), 0);
            if (level.noCollision(m) && !level.noCollision(m, m.getBoundingBox().move(0,-.6,0))) {
                if (level.addFreshEntity(m)) {
                    tag.putUUID("SpikanMob", m.getUUID());
                    // It comes out of the Prizmod in a burst of light.
                    level.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + m.getBbHeight() * .5, m.getZ(), 18, .4, .6, .4, .06);
                    level.playSound(null, m.blockPosition(), ModSounds.sfx("spectrobe.deploy"), net.minecraft.sounds.SoundSource.NEUTRAL, .9F, 1F);
                }
                return;
            }
        }
    }

    void tick(SpectrobeEntity m, ServerLevel level) {
        if (!(m.getOwner().orElse(null) instanceof ServerPlayer p)) { m.discard(); return; }
        var e = active(p);
        var tag = p.getPersistentData();
        if (e == null || !e.id().equals(m.getPersistentData().getUUID(ID)) || m.distanceToSqr(p)>400 ||
            !tag.hasUUID("SpikanMob") || !m.getUUID().equals(tag.getUUID("SpikanMob"))) {
            m.discard();
            return;
        }
        // The worn custom part changes its model and its strength.
        m.getEntityData().set(SpectrobeEntity.PART, com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts.model(e.progress().part()));
        if (m.getHealth() != e.hpCur()) {
            m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(e.hp());
            m.setHealth(e.hpCur());
        }
        if (cooldown > 0) cooldown--;
        if (frame == 0) {
            if (charging) {
                charge(m, level);
                return;
            }
            // Its ability, ordered with R and charged up, goes first; otherwise it fights the nearest Krawl itself.
            if (order != null && (!order.isAlive() || order.distanceToSqr(m) > 400)) {
                order = null;
                if (orderCharged) {
                    // The ability's target is gone: aim at the nearest Krawl instead, or give the recharge back.
                    order = level.getEntitiesOfClass(KrawlEntity.class, m.getBoundingBox().inflate(14), KrawlEntity::isAlive).stream()
                        .min(Comparator.comparingDouble(k -> m.distanceToSqr(k))).orElse(null);
                    if (order == null) {
                        orderCharged = false;
                        p.getPersistentData().remove(ABILITY_READY);
                        syncAbility(p);
                    }
                }
            }
            if (order == null) {
                order = m.tickCount % 5 != 0 || m.distanceToSqr(p) > 144 ? null : level.getEntitiesOfClass(KrawlEntity.class,
                    m.getBoundingBox().inflate(10), k -> k.isAlive() && m.hasLineOfSight(k)).stream()
                    .min(Comparator.comparingDouble(k -> m.distanceToSqr(k))).orElse(null);
                if (order == null) {
                    if (m.tickCount % 5 == 0) follow(m, p);
                    return;
                }
            }
            charged = orderCharged;
            var moves = com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Movesets.of(m.getSpeciesKey());
            double reach = charged ? moves.abilityReach() : moves.basicReach();
            if (m.distanceToSqr(order) > reach * reach) {
                if (!charged || m.tickCount % 4 == 0) m.getNavigation().moveTo(order, 1.45);
                if (m.tickCount % 3 == 0)
                    level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + .1, m.getZ(), 2, .3, .05, .3, .01);
                if (!charged) order = null;
                return;
            }
            m.getNavigation().stop();
            if (cooldown > 0) return;
            var forward = order.position().subtract(m.position()).multiply(1, 0, 1);
            forward = forward.lengthSqr() < 1e-6 ? m.getLookAngle().multiply(1, 0, 1).normalize() : forward.normalize();
            float power = e.atk() / 25f * (m.part() == 1 ? 1 + com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts.ATTACK_BONUS : 1);
            strike = new com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Strike(m, level, power, forward);
            order = null;
            orderCharged = false;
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
            cooldown = 14;
            frame = 0;
        }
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
            orderCharged = true;
            if (level.getServer() != null)
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, m.getX(), m.getY() + m.getBbHeight() + .2, m.getZ(), 6, .2, .1, .2, .05);
        }
    }

    /** The ability was used on this target: it charges up first, then strikes. */
    void startCharge(SpectrobeEntity m, KrawlEntity target) {
        if (charging || orderCharged) return;
        frame = 0;
        strike = null;
        m.getEntityData().set(SpectrobeEntity.STRIKE, 0);
        order = target;
        charging = true;
        chargeTicks = 0;
        m.companionCry(.8F);
    }

    /** The Krawl its owner is looking at, or else the one nearest to the Spectrobe, within reach. */
    static KrawlEntity target(ServerPlayer p, SpectrobeEntity m) {
        var look = p.getLookAngle();
        var eye = p.getEyePosition();
        var krawl = p.serverLevel().getEntitiesOfClass(KrawlEntity.class, m.getBoundingBox().inflate(16), KrawlEntity::isAlive);
        var aimed = krawl.stream().filter(k -> {
            var to = k.position().add(0, k.getBbHeight() * .5, 0).subtract(eye);
            return to.lengthSqr() < 24 * 24 && to.normalize().dot(look) > .96;
        }).min(Comparator.comparingDouble(k -> k.distanceToSqr(p))).orElse(null);
        if (aimed != null) return aimed;
        return krawl.stream().filter(k -> k.distanceToSqr(m) < 14 * 14).min(Comparator.comparingDouble(k -> k.distanceToSqr(m))).orElse(null);
    }

    /** Ticks the ability needs to recharge, kept per player so calling the Spectrobe back does not reset it. */
    public static final int ABILITY_COOLDOWN = 200;
    private static final String ABILITY_READY = "SpectrobeAbilityReady";

    public static int abilityRemaining(ServerPlayer p) {
        long left = p.getPersistentData().getLong(ABILITY_READY) - p.serverLevel().getGameTime();
        return (int) Math.clamp(left, 0, ABILITY_COOLDOWN);
    }

    public static void syncAbility(ServerPlayer p) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,
            new com.jvprz.spectrobesreforged.common.network.S2CAbilityCooldown(abilityRemaining(p)));
    }

    /** The R key in combat: the deployed Spectrobe charges and unleashes its ability, then it recharges. */
    public static void command(ServerPlayer p) {
        var tag = p.getPersistentData();
        if (!tag.hasUUID("SpikanMob") || !(p.serverLevel().getEntity(tag.getUUID("SpikanMob")) instanceof SpectrobeEntity m) || !m.isAlive()) return;
        var combat = m.combat();
        if (combat == null) return;
        int left = abilityRemaining(p);
        if (left > 0) {
            p.displayClientMessage(Component.translatable("spectrobesreforged.team.ability_wait", (left + 19) / 20), true);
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
        combat.startCharge(m, target);
        tag.putLong(ABILITY_READY, p.serverLevel().getGameTime() + ABILITY_COOLDOWN);
        syncAbility(p);
    }

    /**
     * At the end of a vortex raid the team member that was out goes back into the Prizmod, and the team recovers:
     * fainted members are revived and everyone is healed, ready for the next raid.
     */
    public static void returnAfterRaid(ServerPlayer p) {
        var e = active(p);
        boolean wasOut = p.getPersistentData().hasUUID(ACTIVE);
        recall(p);
        var book = data(p);
        boolean hurt = book.getTeamView().stream().anyMatch(m -> m != null && m.hpCur() < m.hp());
        if (hurt) {
            for (int i = 0; i < 6; i++) book.getTeamSlot(i).ifPresent(m -> book.replaceEntry(m.id(), m.healFull()));
            PrizmodSync.sync(p, book);
        }
        if (e != null) p.displayClientMessage(Component.translatable("spectrobesreforged.team.recalled",
            Component.translatable("spectrobesreforged.spectrobe." + e.species())), true);
        else if (wasOut && hurt) p.displayClientMessage(Component.translatable("spectrobesreforged.team.recovered"), true);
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
