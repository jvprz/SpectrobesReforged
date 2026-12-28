// src/main/java/com/jvprz/spectrobesreforged/common/event/SpectrobeCombatEvents.java
package com.jvprz.spectrobesreforged.common.event;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class SpectrobeCombatEvents {

    private SpectrobeCombatEvents() {}

    /** Default for how hard Krawl hit Spectrobes compared to players, before Attack against Defense and the element match-up. */
    public static final float KRAWL_POWER = 0.6F;

    /** Krawl power from the server config ({@link #KRAWL_POWER} until it loads). */
    public static float krawlPower() {
        return com.jvprz.spectrobesreforged.common.config.Config.krawlPower();
    }

    /** A Krawl's hit on a team member goes through battle math: its Attack against the Spectrobe's Defense, and the element match-up. */
    @SubscribeEvent
    public static void onKrawlHit(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof SpectrobeEntity spectrobe) || spectrobe.level().isClientSide || !spectrobe.isFighter()) return;
        if (!(event.getSource().getEntity() instanceof com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity krawl)) return;
        if (!spectrobe.getPersistentData().hasUUID("SpectrobeId") || !(spectrobe.getOwner().orElse(null) instanceof ServerPlayer sp)) return;
        var entry = sp.getData(ModAttachments.PRIZMOD.get()).findAnywhere(spectrobe.getPersistentData().getUUID("SpectrobeId")).orElse(null);
        if (entry == null) return;
        var species = com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry.getByKey(entry.species());
        event.setAmount(com.jvprz.spectrobesreforged.common.feature.battle.Battle.damage(event.getAmount() * krawlPower(), krawl.battleAttack(),
            entry.def(), krawl.element(), species == null ? "" : species.type().name(), spectrobe.getRandom()));
    }

    /** Teamwork: a player's hit right after their Spectrobe's is not swallowed by the Krawl's hurt cooldown. */
    @SubscribeEvent
    public static void onPlayerHitsKrawl(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity krawl &&
            event.getSource().getEntity() instanceof ServerPlayer && krawl.getLastHurtByMob() instanceof SpectrobeEntity)
            krawl.invulnerableTime = 0;
    }

    @SubscribeEvent
    public static void onSpectrobeDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof SpectrobeEntity spectrobe)) return;
        if (
            spectrobe.getStage() == com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage.CHILD
        ) return;
        if (spectrobe.level().isClientSide) return;

        // Solo spectrobes “del Prizmod”
        if (!spectrobe.getPersistentData().hasUUID("SpectrobeId")) return;

        UUID sid = spectrobe.getPersistentData().getUUID("SpectrobeId");

        var owner = spectrobe.getOwner().orElse(null);
        if (!(owner instanceof ServerPlayer sp)) return;

        float amount = event.getNewDamage(); // daño FINAL ya aplicado (post)
        if (amount <= 0) return;

        // Its health in the world is its HP divided by HP_SCALE, so the damage taken there counts that many times more.
        int dmg = Math.max(1, (int) Math.ceil(amount * com.jvprz.spectrobesreforged.common.feature.battle.Battle.HP_SCALE - 1e-3));

        PrizmodData data = sp.getData(ModAttachments.PRIZMOD.get());

        // Baja HP en tus entries
        boolean ok = data.applyDamage(sid, dmg);
        if (!ok) return;

        // Hits come several times a second: the Prizmod view is batched, except when it faints.
        boolean fainted = data.findAnywhere(sid).map(e -> e.isDead()).orElse(true);
        com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat.syncSoon(sp, fainted);
    }
}
