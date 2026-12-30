package com.jvprz.spectrobesreforged.client.render;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.feature.team.ClientRaidKrawls;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

/**
 * The vortex raid's atmosphere, seen only by its participants: while the server feeds this player the raid HUD
 * (alive, taking part and near the vortex) the sky turns black overhead and vortex purple at the horizon, and a
 * Nether-like purple fog closes in a few blocks away. It fades in and out over two seconds and changes nothing
 * but the view: players outside the raid keep their normal sky. Purple motes and ash float in the air meanwhile.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT)
public final class RaidAtmosphere {

    private RaidAtmosphere() {}

    private static final int FADE_TICKS = 40;
    private static final float FOG_START = 10, FOG_END = 40, DOME = 100;
    /** The fog and the sky's horizon share it, so terrain melts into the sky. */
    private static final float[] FOG = rgb(0x220c36), TOP = rgb(0x06030c);
    private static final int RINGS = 12, SEGMENTS = 24;

    private static float amount, previous;

    private static float[] rgb(int color) {
        return new float[] { (color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F };
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        previous = amount;
        boolean active = Minecraft.getInstance().level != null && ClientRaidKrawls.state().players() > 0;
        amount = Mth.clamp(amount + (active ? 1F : -1F) / FADE_TICKS, 0, 1);
        if (amount > 0) motes(Minecraft.getInstance());
    }

    /**
     * Floating motes: purple specks rising and dark ash drifting in the air around the player while the raid lasts,
     * thinning out as the atmosphere fades. The game's particle setting still applies; reduced motion halves them.
     */
    private static void motes(Minecraft mc) {
        var level = mc.level;
        var player = mc.player;
        if (level == null || player == null || mc.isPaused()) return;
        var random = level.random;
        float rate = amount * (ClientConfig.reducedMotion() ? 1.5F : 3F);
        int count = (int) rate + (random.nextFloat() < rate % 1 ? 1 : 0);
        for (int i = 0; i < count; i++) {
            double x = player.getX() + (random.nextDouble() - .5) * 28;
            double y = player.getY() - 1 + random.nextDouble() * 9;
            double z = player.getZ() + (random.nextDouble() - .5) * 28;
            if (random.nextInt(3) == 0) level.addParticle(net.minecraft.core.particles.ParticleTypes.ASH, x, y, z, 0, 0, 0);
            else level.addParticle(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, x, y, z,
                (random.nextDouble() - .5) * .01, .015 + random.nextDouble() * .025, (random.nextDouble() - .5) * .01);
        }
    }

    /** How far the atmosphere has faded in, eased so it starts and ends gently. */
    static float strength(double partialTick) {
        float t = Mth.lerp((float) partialTick, previous, amount);
        return t * t * (3 - 2 * t);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float a = strength(event.getPartialTick());
        if (a <= 0) return;
        event.setRed(Mth.lerp(a, event.getRed(), FOG[0]));
        event.setGreen(Mth.lerp(a, event.getGreen(), FOG[1]));
        event.setBlue(Mth.lerp(a, event.getBlue(), FOG[2]));
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        float a = strength(event.getPartialTick());
        if (a <= 0) return;
        // Never push fog farther than vanilla wants it (water, lava, blindness keep theirs).
        float near = event.getNearPlaneDistance(), far = event.getFarPlaneDistance();
        event.setNearPlaneDistance(Mth.lerp(a, near, Math.min(near, FOG_START)));
        event.setFarPlaneDistance(Mth.lerp(a, far, Math.min(far, FOG_END)));
        event.setCanceled(true);
    }

    /** A dome over the vanilla sky: fog purple at and below the horizon, darkening to black overhead. */
    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        float a = strength(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (a <= 0) return;
        Matrix4f pose = new Matrix4f(event.getModelViewMatrix());
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        // Rings from straight down to straight up; everything below the horizon stays fog coloured.
        for (int ring = 0; ring < RINGS; ring++) {
            float low = elevation(ring), high = elevation(ring + 1);
            for (int segment = 0; segment < SEGMENTS; segment++) {
                float from = segment * Mth.TWO_PI / SEGMENTS, to = (segment + 1) * Mth.TWO_PI / SEGMENTS;
                vertex(buffer, pose, low, from, a);
                vertex(buffer, pose, high, from, a);
                vertex(buffer, pose, high, to, a);
                vertex(buffer, pose, low, to, a);
            }
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static float elevation(int ring) {
        return -Mth.HALF_PI + ring * Mth.PI / RINGS;
    }

    private static void vertex(BufferBuilder buffer, Matrix4f pose, float elevation, float azimuth, float alpha) {
        float up = Math.max(0, elevation / Mth.HALF_PI);
        float t = (float) Math.pow(up, .55);
        float flat = Mth.cos(elevation) * DOME;
        buffer
            .addVertex(pose, Mth.cos(azimuth) * flat, Mth.sin(elevation) * DOME, Mth.sin(azimuth) * flat)
            .setColor(Mth.lerp(t, FOG[0], TOP[0]), Mth.lerp(t, FOG[1], TOP[1]), Mth.lerp(t, FOG[2], TOP[2]), alpha);
    }
}
