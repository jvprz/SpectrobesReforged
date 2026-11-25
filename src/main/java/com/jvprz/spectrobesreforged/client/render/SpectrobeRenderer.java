package com.jvprz.spectrobesreforged.client.render;

import com.jvprz.spectrobesreforged.client.model.SpectrobeModel;
import com.jvprz.spectrobesreforged.client.model.PrizmodSpectrobeModel;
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
        if (!previewOnly) addRenderLayer(new CarriedMineralLayer(this));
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
            if (previewRenderer == null || lastPreviewId != entity.getId()) {
                lastPreviewId = entity.getId();
                previewRenderer = new SpectrobeRenderer(context, true);
            }
            previewRenderer.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
            return;
        }
        // Si luego el scale depende del stage: entity.getStage() => 0.75/1.0/1.15 etc.
        float scale = 0.75f;
        poseStack.scale(scale, scale, scale);
        try {
            super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
        } finally {
            ((SpectrobeModel)getGeoModel()).restoreAnimatedHead();
        }
    }
}