package com.jvprz.spectrobesreforged.client.render;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.SludgeBomb;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public final class SludgeBombRenderer extends EntityRenderer<SludgeBomb> {
    private final ModelPart model;

    public SludgeBombRenderer(EntityRendererProvider.Context context) {
        super(context);
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("bomb", CubeListBuilder.create().texOffs(0, 0)
            .addBox(-3, 0, -3, 6, 6, 6).texOffs(0, 12).addBox(-0.5F, 6, -0.5F, 1, 2, 1), PartPose.ZERO);
        model = LayerDefinition.create(mesh, 32, 32).bakeRoot();
    }

    @Override
    public ResourceLocation getTextureLocation(SludgeBomb entity) {
        return ResourceLocation.fromNamespaceAndPath("spectrobesreforged", "textures/entity/sludge_bomb.png");
    }

    @Override
    public void render(SludgeBomb entity, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        stack.pushPose();
        // Spin while flying; once it lands it sits still and blinks white, faster as the fuse runs out.
        if (!entity.armed()) stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees((entity.tickCount + partial) * 24));
        int overlay = OverlayTexture.NO_OVERLAY;
        if (entity.armed()) {
            int fuse = entity.fuse();
            int period = fuse > 20 ? 8 : fuse > 10 ? 4 : 2;
            if ((fuse / period) % 2 == 0) overlay = OverlayTexture.pack(OverlayTexture.u(1F), 10);
        }
        model.render(stack, buffers.getBuffer(RenderType.entityCutout(getTextureLocation(entity))), light, overlay);
        stack.popPose();
    }
}
