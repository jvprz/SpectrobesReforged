package com.jvprz.spectrobesreforged.common.feature.cube;

import com.jvprz.spectrobesreforged.client.feature.cube.ClientCubeEffect;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeManager;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * The single "Prism cubes" effect. It lasts while any placed cube reaches the player; which bonuses it carries
 * is tracked by {@link CubeBonuses}. Every half second it refreshes that list and runs the bonuses that act over
 * time (Nu, Omicron, Epsilon).
 */
public final class CubeEffect extends MobEffect {

    public CubeEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xB98CFF);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 10 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) return true;
        CubeBonuses.update(player);
        int tick = player.tickCount;
        if (tick % 80 < 10 && CubeBonuses.active(player, PrismCube.NU)) healCompanion(player);
        // Omicron: Regeneration I pace, one heart-half every 50 ticks.
        if (tick % 50 < 10 && CubeBonuses.active(player, PrismCube.OMICRON) && player.getHealth() < player.getMaxHealth())
            player.heal(1);
        if (tick % 40 < 10 && CubeBonuses.active(player, PrismCube.EPSILON)) {
            var companion = SpectrobeManager.findActiveBaby(level, player);
            var at = companion != null ? companion.position() : player.position();
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + .6, at.z, 3, .35, .3, .35, .01);
            level.sendParticles(ParticleTypes.GLOW, at.x, at.y + .5, at.z, 2, .3, .25, .3, .01);
        }
        return true;
    }

    /** Nu: the companion slot regains 2% of its HP every four seconds (never revives a fainted one). */
    private static void healCompanion(ServerPlayer player) {
        var data = player.getData(ModAttachments.PRIZMOD.get());
        var entry = data.getBabySlot().orElse(null);
        if (entry == null || entry.isDead() || entry.hpCur() >= entry.hp()) return;
        int healed = Math.min(entry.hp(), entry.hpCur() + Math.max(1, entry.hp() / 50));
        if (data.replaceEntry(entry.id(), entry.withHpCur(healed))) PrizmodSync.sync(player, data);
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions> consumer) {
        consumer.accept(ClientCubeEffect.EXTENSIONS);
    }
}
