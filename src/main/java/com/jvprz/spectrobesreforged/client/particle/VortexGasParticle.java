package com.jvprz.spectrobesreforged.client.particle;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Vector3f;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;

/** Short-lived gas follows its owner while spiralling upward, never colliding with terrain. */
public final class VortexGasParticle extends TextureSheetParticle {

    private final KrawlVortexEntity owner;
    private final boolean inner;
    private final float initialSize;
    private final double initialHeight;
    private final boolean intake;
    private final boolean streak;
    private final double launchRadius;
    private double angle;

    private VortexGasParticle(
        ClientLevel level,
        double x,
        double y,
        double z,
        KrawlVortexEntity owner,
        double height,
        double angle,
        SpriteSet sprites,
        boolean inner
    ) {
        super(level, x, y, z, 0, 0, 0);
        this.owner = owner;
        this.inner = inner;
        intake = height < 0;
        launchRadius = intake ? -height : 0;
        initialHeight = intake ? y - owner.getY() : height;
        this.angle = angle;
        double drift = random.nextDouble();
        streak = intake && drift < .38;
        initialSize = intake ? (streak ? .19F : .085F) : (inner ? .19F : .13F) + random.nextFloat() * .09F;
        quadSize = initialSize;
        lifetime = intake ? 36 + random.nextInt(9) : 18 + random.nextInt(9);
        hasPhysics = false;
        int frame = !intake ? 0 : streak ? 1 : drift < .74 ? 2 : 3;
        setSprite(sprites.get(frame, 3));
        if (inner) setColor(.12F, .065F, .19F);
        else if (!intake) setColor(.50F, .22F, .76F);
        else if (frame == 2) setColor(.72F, .55F, .88F);
        alpha = 0;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        double dissolve = owner.dissolveProgress(0);
        if (++age >= lifetime || owner.isRemoved() || dissolve >= 1) {
            remove();
            return;
        }
        double t = age / (double) lifetime;
        double scale = 1 - dissolve;
        double radius;
        double height;
        if (intake) {
            // Fall inward first, then climb the narrow throat. The last quarter turns fastest.
            double remaining = Math.max(0, 1 - t / .84);
            radius = .09 + (launchRadius - .09) * remaining * remaining;
            height = initialHeight + .24 * t + 1.48 * t * t * t;
            angle += owner.particleTurn() * (.62 + 1.55 * t);
        } else {
            double h = Math.min(1.04, initialHeight + .12 * t);
            height = h * 2.62;
            radius = (.09 + Math.pow(h, 1.4) * .98) * (inner ? .86 : 1);
            // The cloud crown counter-rotates.
            angle += owner.particleTurn() * (initialHeight > .89 ? -1 : 1);
        }
        radius *= scale;
        setPos(
            owner.getX() + Math.cos(angle) * radius,
            owner.getY() + height * scale + dissolve * .68,
            owner.getZ() + Math.sin(angle) * radius
        );
        double fade = Math.min(1, Math.min(t * 7, (1 - t) * 5));
        alpha = (float) (fade * scale * (intake ? .94 : inner ? .52 : .38));
        quadSize = initialSize * (float) (scale * (intake ? 1 - .38 * t : .8 + .35 * t));
        if (!streak) {
            oRoll = roll;
            roll += (float) owner.particleTurn();
        }
    }

    @Override
    public int getLightColor(float partialTick) {
        return streak ? 0xF000F0 : super.getLightColor(partialTick);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        if (streak) {
            // Aim the bright end of the billboard along its projected velocity.
            Vector3f motion = new Vector3f((float) (x - xo), (float) (y - yo), (float) (z - zo));
            camera.rotation().transformInverse(motion);
            roll = oRoll = (float) Math.atan2(motion.y, motion.x);
        }
        super.render(buffer, camera, partialTick);
    }


    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites, boolean inner) implements ParticleProvider<SimpleParticleType> {
        public Provider(SpriteSet sprites) {
            this(sprites, false);
        }

        @Override
        public Particle createParticle(
            SimpleParticleType type,
            ClientLevel level,
            double x,
            double y,
            double z,
            double ownerId,
            double height,
            double angle
        ) {
            return level.getEntity((int) ownerId) instanceof KrawlVortexEntity owner
                ? new VortexGasParticle(level, x, y, z, owner, height, angle, sprites, inner)
                : null;
        }
    }
}
