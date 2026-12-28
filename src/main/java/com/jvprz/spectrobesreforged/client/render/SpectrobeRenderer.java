package com.jvprz.spectrobesreforged.client.render;

import com.jvprz.spectrobesreforged.client.model.PrizmodSpectrobeModel;
import com.jvprz.spectrobesreforged.client.model.SpectrobeModel;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.EvolutionShow;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class SpectrobeRenderer extends GeoEntityRenderer<SpectrobeEntity> {

    private final EntityRendererProvider.Context context;
    private final boolean previewOnly;
    private SpectrobeRenderer previewRenderer;
    private int lastPreviewId;

    public SpectrobeRenderer(EntityRendererProvider.Context context) {
        this(context, false);
    }

    private SpectrobeRenderer(EntityRendererProvider.Context context, boolean previewOnly) {
        super(context, previewOnly ? new PrizmodSpectrobeModel() : new SpectrobeModel());
        this.context = context;
        this.previewOnly = previewOnly;
        this.shadowRadius = previewOnly ? 0F : .25F;
        if (!previewOnly) {
            addRenderLayer(new CarriedMineralLayer(this));
        }
    }

    /** The evolution scene turns the Spectrobe white, as the creeper flash does. */
    @Override
    public int getPackedOverlay(SpectrobeEntity animatable, float u, float partialTick) {
        float glow = EvolutionShow.glow(animatable.evolutionTicks(), partialTick);
        if (glow > 0) return net.minecraft.client.renderer.texture.OverlayTexture.pack(
            net.minecraft.client.renderer.texture.OverlayTexture.u(glow), net.minecraft.client.renderer.texture.OverlayTexture.v(false));
        return super.getPackedOverlay(animatable, u, partialTick);
    }

    @Override
    public void render(
        SpectrobeEntity entity,
        float entityYaw,
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource bufferSource,
        int packedLight
    ) {
        if (!previewOnly && entity.isPrizmodPreview()) {
            // One preview renderer is reused; a new preview entity only gets a fresh rig.
            if (previewRenderer == null) previewRenderer = new SpectrobeRenderer(context, true);
            if (lastPreviewId != entity.getId()) {
                lastPreviewId = entity.getId();
                ((PrizmodSpectrobeModel) previewRenderer.getGeoModel()).resetRig();
            }
            previewRenderer.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
            return;
        }
        // While evolving it glows: full brightness, whatever the light around it.
        if (EvolutionShow.glow(entity.evolutionTicks(), partialTicks) > 0) packedLight = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
        // Si luego el scale depende del stage: entity.getStage() => 0.75/1.0/1.15 etc.
        float scale = entity.isFighter() ? com.jvprz.spectrobesreforged.common.feature.spectrobe.combat.Movesets.of(entity.getSpeciesKey()).renderScale() : 0.75f;
        poseStack.scale(scale, scale, scale);
        try {
            super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
        } finally {
            ((SpectrobeModel) getGeoModel()).restoreAnimatedHead();
        }
    }
}
