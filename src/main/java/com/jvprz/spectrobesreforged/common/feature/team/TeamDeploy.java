package com.jvprz.spectrobesreforged.common.feature.team;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.PlayerState;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat;
import com.jvprz.spectrobesreforged.common.feature.battle.Battle;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodAccess;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexEncounters;
import com.jvprz.spectrobesreforged.common.network.S2CTeamOut;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The player's side of the team: which member is out, sending it out and calling it back, switching, healing,
 * and keeping the Spectrobe in the world in step with the Prizmod. How the member fights is {@link TeamCombat}.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class TeamDeploy {

    private TeamDeploy() {}

    private static PrizmodData data(ServerPlayer p) {
        return p.getData(ModAttachments.PRIZMOD.get());
    }

    /** The team member out with this living player, if it can still fight; otherwise null. */
    public static SpectrobeEntry active(ServerPlayer p) {
        UUID id = PlayerState.of(p).activeMember();
        if (id == null || !p.isAlive() || p.isSpectator()) return null;
        for (var e : data(p).getTeamView())
            if (id.equals(e == null ? null : e.id()) && deployable(e)) return e;
        return null;
    }

    /** The Spectrobe out fighting for this player in the world, or null. */
    public static SpectrobeEntity fighter(ServerPlayer p) {
        UUID id = PlayerState.of(p).deployedFighter();
        return id != null && p.serverLevel().getEntity(id) instanceof SpectrobeEntity m ? m : null;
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
        var name = Component.translatable("spectrobesreforged.spectrobe." + e.species());
        if (isOut(p, e.id())) {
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
        UUID out = outId(p);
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
        PlayerState.of(p).setActiveMember(id);
        if (p.connection != null) PacketDistributor.sendToPlayer(p, new S2CTeamOut(Optional.ofNullable(id)));
    }

    /** Calls the deployed team member back into the Prizmod. */
    static void recall(ServerPlayer p) {
        markOut(p, null);
        var m = fighter(p);
        if (m != null) {
            TeamCombat.refund(p, m.combat());
            // It returns to the Prizmod in a fading spark.
            p.serverLevel().sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + m.getBbHeight() * .5, m.getZ(), 12, .3, .5, .3, .03);
            p.serverLevel().playSound(null, m.blockPosition(), ModSounds.sfx("spectrobe.recall"), SoundSource.NEUTRAL, .8F, 1F);
            m.discard();
        }
        PlayerState.of(p).setDeployedFighter(null);
    }

    /** When a vortex raid starts, the first team member able to fight comes out to help. */
    public static void deployLead(ServerPlayer p) {
        if (!PrizmodAccess.carries(p)) return;
        for (var e : data(p).getTeamView()) {
            if (!deployable(e)) continue;
            if (isOut(p, e.id())) return;
            recall(p);
            markOut(p, e.id());
            p.displayClientMessage(Component.translatable("spectrobesreforged.team.deployed", Component.translatable("spectrobesreforged.spectrobe." + e.species())), true);
            return;
        }
    }

    /** The team member out with the player, or null. */
    public static UUID outId(ServerPlayer p) {
        return PlayerState.of(p).activeMember();
    }

    /** Whether this team member is the one out with the player right now. */
    public static boolean isOut(ServerPlayer p, UUID id) {
        return id != null && id.equals(PlayerState.of(p).activeMember());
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
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        HURT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void deploy(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || p.tickCount % 10 != 0) return;
        if (HURT.remove(p.getUUID())) PrizmodSync.sync(p, data(p));
        var e = active(p);
        UUID out = outId(p);
        // Without a Prizmod it goes back in; it stays saved in the team and can come out again later.
        if (!PrizmodAccess.carries(p)) {
            if (out != null) {
                recall(p);
                if (e != null) p.displayClientMessage(Component.translatable("spectrobesreforged.team.recalled",
                    Component.translatable("spectrobesreforged.spectrobe." + e.species())), true);
            }
            return;
        }
        if (e == null) {
            // It fainted, left the team or its owner died: it is no longer out, and must not pop back later.
            if (out != null) {
                var fainted = data(p).getTeamView().stream().filter(m -> m != null && m.id().equals(out) && m.isDead()).findFirst();
                recall(p);
                fainted.ifPresent(m -> p.displayClientMessage(Component.translatable("spectrobesreforged.team.fainted",
                    Component.translatable("spectrobesreforged.spectrobe." + m.species())), true));
            }
            return;
        }
        var level = p.serverLevel();
        if (fighter(p) != null) return;
        var m = ModEntities.SPECTROBE.get().create(level);
        if (m == null) return;
        m.setSpeciesKey(e.species());
        m.setStage(SpectrobeStage.ADULT);
        m.setOwner(p);
        m.setTextureVariant(e.color());
        m.refreshGoalsForCurrentStage();
        m.refreshDimensions();
        m.linkToPrizmod(e.id(), p.getUUID(), false);
        syncHealth(m, e);
        m.setPersistenceRequired();
        if (place(m, p, level) && level.addFreshEntity(m)) {
            PlayerState.of(p).setDeployedFighter(m.getUUID());
            // It comes out of the Prizmod in a burst of light.
            level.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + m.getBbHeight() * .5, m.getZ(), 18, .4, .6, .4, .06);
            level.playSound(null, m.blockPosition(), ModSounds.sfx("spectrobe.deploy"), SoundSource.NEUTRAL, .9F, 1F);
        }
    }

    /** Moves it to free standing ground around its owner; returns whether there was any. */
    public static boolean place(SpectrobeEntity m, ServerPlayer p, ServerLevel level) {
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            m.moveTo(p.getX() + 3.5 * Math.cos(angle), p.getY(), p.getZ() + 3.5 * Math.sin(angle), p.getYRot(), 0);
            if (level.noCollision(m) && !level.noCollision(m, m.getBoundingBox().move(0, -.6, 0))) return true;
        }
        return false;
    }

    /** In the world its health is its HP divided by Battle.HP_SCALE, so Krawl hits matter. */
    public static void syncHealth(SpectrobeEntity m, SpectrobeEntry e) {
        float scale = Battle.HP_SCALE;
        m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(1, e.hp() / scale));
        m.setHealth(e.hpCur() / scale);
    }

    /**
     * At the end of a vortex raid the team member that was out goes back into the Prizmod. Winning does not heal the
     * team: only a Healing Pod or serums do.
     */
    public static void returnAfterRaid(ServerPlayer p) {
        var e = active(p);
        recall(p);
        if (e != null) p.displayClientMessage(Component.translatable("spectrobesreforged.team.recalled",
            Component.translatable("spectrobesreforged.spectrobe." + e.species())), true);
    }

    /** A player who logs in outside a raid does not bring a team member out with them. */
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (outId(p) != null && !VortexEncounters.inActiveRaid(p)) recall(p);
        else markOut(p, outId(p));
        AbilityCharge.sync(p);
    }
}
