package com.jvprz.spectrobesreforged.client.render;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.PlasovaScreen;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public final class PlasovaScreenRenderer extends EntityRenderer<PlasovaScreen> {
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(
        "spectrobesreforged", "textures/entity/krawl/plasova.png");

    public PlasovaScreenRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(PlasovaScreen shot) {
        return ATLAS;
    }

    @Override
    public void render(PlasovaScreen shot, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        stack.pushPose();
        stack.mulPose(entityRenderDispatcher.cameraOrientation());
        var buffer = buffers.getBuffer(RenderType.entityTranslucent(ATLAS));
        vertex(buffer, stack.last(), -0.3F, 0.4F, 14, 40);
        vertex(buffer, stack.last(), -0.3F, 0, 14, 48);
        vertex(buffer, stack.last(), 0.3F, 0, 26, 48);
        vertex(buffer, stack.last(), 0.3F, 0.4F, 26, 40);
        stack.popPose();
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, int u, int v) {
        buffer.addVertex(pose, x, y, 0).setColor(255, 255, 255, 235).setUv(u / 128F, v / 128F)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    }
}
