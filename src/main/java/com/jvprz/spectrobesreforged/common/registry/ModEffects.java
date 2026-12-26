package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.cube.CubeBonuses;
import com.jvprz.spectrobesreforged.common.feature.cube.CubeEffect;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The single "Prism cubes" status effect; which bonuses it carries is tracked by {@link CubeBonuses}. */
public final class ModEffects {

    private ModEffects() {}

    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, SpectrobesReforged.MODID);

    public static final DeferredHolder<MobEffect, CubeEffect> PRISM_CUBES = EFFECTS.register("prism_cubes", CubeEffect::new);

    /** Whether a placed {@code cube} currently reaches {@code entity} (a player). */
    public static boolean has(LivingEntity entity, PrismCube cube) {
        return entity != null && CubeBonuses.active(entity, cube);
    }

    public static void register(IEventBus bus) {
        EFFECTS.register(bus);
    }
}
