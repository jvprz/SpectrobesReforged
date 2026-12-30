package com.jvprz.spectrobesreforged.common.feature.spectrobe.combat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/**
 * Particle names used by attack files: any simple particle by id ({@code flame}, {@code minecraft:poof}), plus
 * {@code block}, the block under the Spectrobe's feet.
 */
public final class Particles {

    public static final String BLOCK = "block";
    private static final Map<String, SimpleParticleType> CACHE = new ConcurrentHashMap<>();

    private Particles() {}

    public static boolean known(String name) {
        return BLOCK.equals(name) || simple(name) != null;
    }

    /** The particle to send for this strike, or null when there is nothing to show (air under its feet). */
    static ParticleOptions get(String name, Strike strike) {
        if (BLOCK.equals(name)) {
            var ground = strike.level.getBlockState(BlockPos.containing(strike.mob.position()).below());
            return ground.isAir() ? null : new BlockParticleOption(ParticleTypes.BLOCK, ground);
        }
        return simple(name);
    }

    private static SimpleParticleType simple(String name) {
        if (name == null) return null;
        var cached = CACHE.get(name);
        if (cached != null) return cached;
        var id = ResourceLocation.tryParse(name);
        if (id == null) return null;
        var type = BuiltInRegistries.PARTICLE_TYPE.get(id);
        if (!(type instanceof SimpleParticleType simple)) return null;
        CACHE.put(name, simple);
        return simple;
    }
}
