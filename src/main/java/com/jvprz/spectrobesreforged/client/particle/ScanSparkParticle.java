package com.jvprz.spectrobesreforged.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;

/** Short overlapping motes form a compact rising light instead of a fountain. */
public final class ScanSparkParticle extends TextureSheetParticle {

    private final double phase;
    private final float initialSize;

    private ScanSparkParticle(
        ClientLevel level,
        double x,
        double y,
        double z,
        double vx,
        double vy,
        double vz,
        SpriteSet sprites
    ) {
        super(level, x, y, z);
        pickSprite(sprites);
        hasPhysics = false;
        gravity = 0;
        friction = .94F;
        xd = vx;
        yd = vy;
        zd = vz;
        phase = random.nextDouble() * Math.PI * 2;
        lifetime = 12 + random.nextInt(6);
        initialSize = .125F + random.nextFloat() * .044F;
        quadSize = initialSize;
    }

    @Override
    public void tick() {
        super.tick();
        double turn = phase + age * .25;
        xd *= .75;
        zd *= .75;
        float progress = (float) age / lifetime;
        alpha = .8F * Math.min(1F, age / 2F) * Math.min(1F, (1 - progress) * 2F);
        quadSize = initialSize * (1F - .85F * progress) * (1F + .12F * (float) Math.sin(turn));
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(
            SimpleParticleType type,
            ClientLevel level,
            double x,
            double y,
            double z,
            double vx,
            double vy,
            double vz
        ) {
            return new ScanSparkParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
