package com.jvprz.spectrobesreforged.common.feature.team;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.PlayerState;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.network.S2CAbilityCooldown;
import java.util.Comparator;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The ability charges as its owner fights: every hit the player lands on a Krawl while a team member is out adds
 * to it, more for Spectrobes with a high charge speed. It is kept per player, so calling the Spectrobe back does
 * not reset it. Once full, the R key makes the team member out charge up and unleash its ability.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class AbilityCharge {

    public static final int CHARGE_MAX = 100;

    private AbilityCharge() {}

    public static int charge(ServerPlayer p) {
        return Math.clamp(PlayerState.of(p).abilityCharge(), 0, CHARGE_MAX);
    }

    /** Charge still missing; 0 when the ability can be used. */
    public static int remaining(ServerPlayer p) {
        return CHARGE_MAX - charge(p);
    }

    public static void set(ServerPlayer p, int charge) {
        PlayerState.of(p).setAbilityCharge(Math.clamp(charge, 0, CHARGE_MAX));
        sync(p);
    }

    /** Charge one player hit adds: 12, plus 3 per point of the fighter's charge speed (both configurable). */
    static int gain(SpectrobeEntry e) {
        var species = SpectrobeSpeciesRegistry.getByKey(e.species());
        return Config.chargePerHit() + Config.chargePerSpeed() * (species == null ? 0 : species.stats().chargeSpeed());
    }

    /** The player's own hits on Krawl charge the ability of the team member that is out. */
    @SubscribeEvent
    public static void playerHit(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof KrawlEntity) || event.getNewDamage() <= 0) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer p)) return;
        var e = TeamDeploy.active(p);
        if (e == null || TeamDeploy.fighter(p) == null) return;
        int before = charge(p);
        if (before >= CHARGE_MAX) return;
        set(p, before + gain(e));
        if (charge(p) >= CHARGE_MAX) p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, .7F, 1.4F);
    }

    public static void sync(ServerPlayer p) {
        PacketDistributor.sendToPlayer(p, new S2CAbilityCooldown(remaining(p)));
    }

    /** The R key in combat: with the charge full, the deployed Spectrobe charges up and unleashes its ability. */
    public static void command(ServerPlayer p) {
        var m = TeamDeploy.fighter(p);
        if (m == null || !m.isAlive()) return;
        var combat = m.combat();
        if (combat == null) return;
        if (remaining(p) > 0) {
            p.displayClientMessage(Component.translatable("spectrobesreforged.team.ability_wait", charge(p)), true);
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.NEUTRAL, .6F, .7F);
            sync(p);
            return;
        }
        var target = target(p, m);
        if (target == null) {
            p.displayClientMessage(Component.translatable("spectrobesreforged.team.no_target"), true);
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.NEUTRAL, .6F, .7F);
            return;
        }
        // Pressed again while the ability is still on its way: the charge is kept.
        if (combat.startCharge(m, target)) set(p, 0);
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
}
