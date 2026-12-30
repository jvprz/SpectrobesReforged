package com.jvprz.spectrobesreforged.common.feature.vortex;

import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity;
import com.jvprz.spectrobesreforged.common.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.RenderShape;
import org.joml.Vector3f;

/**
 * The vortex's own particles on the client: the swirling gas, the intake around it, the dust it raises as it moves
 * and its ring in the colour of its element. One per vortex, since the swirl keeps turning from tick to tick.
 */
public final class VortexParticles {

    private static final DustParticleOptions VIOLET_MOTE = new DustParticleOptions(new Vector3f(0.42F, 0.16F, 0.62F), 0.5F);
    private static final DustParticleOptions CORONA_TRAIL = new DustParticleOptions(new Vector3f(.96F, .36F, .18F), .8F);
    private static final DustParticleOptions AURORA_TRAIL = new DustParticleOptions(new Vector3f(.29F, .85F, .47F), .8F);
    private static final DustParticleOptions FLASH_TRAIL = new DustParticleOptions(new Vector3f(.32F, .69F, 1F), .8F);

    private double phase;

    /** Dust in the colour of this element's vortex (violet when it has none yet). */
    public static DustParticleOptions trail(String element) {
        return switch (element) {
            case "corona" -> CORONA_TRAIL;
            case "aurora" -> AURORA_TRAIL;
            case "flash" -> FLASH_TRAIL;
            default -> VIOLET_MOTE;
        };
    }

    /** One client tick: gas while it is whole or still dissolving, dust and its ring while it roams. */
    public void tick(KrawlVortexEntity v, boolean active, boolean dissolving, DustParticleOptions trail) {
        if (!active || dissolving) surfaceMotes(v, active);
        if (active) return;
        groundDust(v);
        if (v.tickCount % 2 == 0)
            v.level().addParticle(trail, v.getX() + Math.cos(phase) * .66, v.getY() + .28, v.getZ() + Math.sin(phase) * .66, 0, .025, 0);
    }

    private void surfaceMotes(KrawlVortexEntity v, boolean active) {
        phase = (phase + v.particleTurn()) % (2 * Math.PI);
        var viewer = v.level().getNearestPlayer(v, 48);
        if (viewer == null || active) return;
        boolean nearby = viewer.distanceToSqr(v) < 24 * 24;
        int count = ClientConfig.particles(nearby ? 6 : 2);
        var random = v.getRandom();
        for (int i = 0; i < count; i++) {
            double height = (i + random.nextDouble()) / count;
            double angle = phase + 2 * Math.PI * ((v.tickCount + i) % 3 / 3.0 + height * .74);
            double radius = .09 + Math.pow(height, 1.4) * .98;
            v.level().addParticle(
                (v.tickCount + i) % 3 == 0 ? ModParticles.VORTEX_SHADOW_GAS.get() : ModParticles.VORTEX_GAS.get(),
                v.getX() + Math.cos(angle) * radius,
                v.getY() + height * 2.62,
                v.getZ() + Math.sin(angle) * radius,
                v.getId(), height, angle
            );
        }
        if (nearby || v.tickCount % 4 == 0) suction(v);
    }

    private void suction(KrawlVortexEntity v) {
        boolean chase = v.isChasing();
        if (!chase && v.tickCount % 2 != 0) return;
        int count = ClientConfig.particles(3);
        var random = v.getRandom();
        for (int i = 0; i < count; i++) {
            double angle = phase + (v.tickCount + i) % 3 * (2 * Math.PI / 3) + random.nextDouble() * .32;
            double radius = (chase ? 3.0 : 2.25) + random.nextDouble() * .85;
            double x = v.getX() + Math.cos(angle) * radius;
            double z = v.getZ() + Math.sin(angle) * radius;
            double y = v.getY() + .12 + random.nextDouble() * .32;
            if (!v.level().getBlockState(BlockPos.containing(x, y, z)).isAir()) continue;
            // Local provider parameters: negative height selects intake and carries the launch radius.
            v.level().addParticle(ModParticles.VORTEX_GAS.get(), x, y, z, v.getId(), -radius, angle);
        }
    }

    private static void groundDust(KrawlVortexEntity v) {
        double dx = v.getX() - v.xo;
        double dz = v.getZ() - v.zo;
        if (dx * dx + dz * dz < 0.00001 || v.tickCount % 2 != 0) return;
        BlockPos ground = BlockPos.containing(v.getX(), v.getY() - 0.15, v.getZ());
        var state = v.level().getBlockState(ground);
        if (
            state.getRenderShape() == RenderShape.INVISIBLE ||
            state.getCollisionShape(v.level(), ground).isEmpty() ||
            state.getCollisionShape(v.level(), ground).max(Direction.Axis.Y) + ground.getY() < v.getY() - 0.2
        ) return;
        var random = v.getRandom();
        for (int i = 0; i < ClientConfig.particles(3); i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            v.level().addParticle(
                new BlockParticleOption(ParticleTypes.BLOCK, state),
                v.getX() + Math.cos(angle) * 0.22,
                v.getY() + 0.06,
                v.getZ() + Math.sin(angle) * 0.22,
                -dx * 2 + Math.cos(angle) * 0.05,
                0.06 + random.nextDouble() * 0.04,
                -dz * 2 + Math.sin(angle) * 0.05
            );
        }
    }
}
