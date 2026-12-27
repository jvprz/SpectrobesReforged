package com.jvprz.spectrobesreforged.client.render;

import com.jvprz.spectrobesreforged.client.model.KrawlModel;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class KrawlRenderer extends GeoEntityRenderer<KrawlEntity> {

    public KrawlRenderer(EntityRendererProvider.Context context) {
        super(context, new KrawlModel());
    }

    /** Wave leaders are drawn bigger than their followers. */
    @Override
    public void render(KrawlEntity entity, float yaw, float partialTick, com.mojang.blaze3d.vertex.PoseStack poseStack,
                       net.minecraft.client.renderer.MultiBufferSource buffers, int packedLight) {
        float scale = entity.sizeScale();
        poseStack.pushPose();
        poseStack.scale(scale, scale, scale);
        super.render(entity, yaw, partialTick, poseStack, buffers, packedLight);
        poseStack.popPose();
    }
}
