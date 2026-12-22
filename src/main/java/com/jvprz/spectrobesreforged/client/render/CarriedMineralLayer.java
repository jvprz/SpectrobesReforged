package com.jvprz.spectrobesreforged.client.render;

import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Render inside the already animated bone matrix; never apply its rotation a second time. */
public final class CarriedMineralLayer extends GeoRenderLayer<SpectrobeEntity> {

    public CarriedMineralLayer(GeoRenderer<SpectrobeEntity> renderer) {
        super(renderer);
    }

    /** Carry bone and point come from the species JSON's {@code companion.carry} block. */
    static String boneFor(SpectrobeEntity mob) {
        return mob.companionProfile().carryBone();
    }

    static Vector3f mouthFor(SpectrobeEntity mob,GeoBone bone) {
        var profile = mob.companionProfile();
        float[] point = profile.carryPoint();
        Vector3f mouth = point == null
            ? new Vector3f(bone.getPivotX(), bone.getPivotY(), bone.getPivotZ())
            : new Vector3f(point[0], point[1], point[2]);
        mouth.y += profile.carryLift();
        return mouth;
    }

    @Override
    public void renderForBone(
        PoseStack pose,
        SpectrobeEntity mob,
        GeoBone bone,
        RenderType renderType,
        MultiBufferSource buffers,
        VertexConsumer buffer,
        float partialTick,
        int light,
        int overlay
    ) {
        if (!mob.hasCarriedMineral() || !bone.getName().equals(boneFor(mob))) return;
        Vector3f mouth=mouthFor(mob,bone);
        pose.pushPose();
        pose.translate(mouth.x / 16f, mouth.y / 16f, mouth.z / 16f);
        if (mob.hasDetailedCompanionRig()) {
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
        }
        pose.scale(.32F, .32F, .32F);
        Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(
                mob,
                mob.getMainHandItem(),
                ItemDisplayContext.FIXED,
                false,
                pose,
                buffers,
                mob.level(),
                light,
                overlay,
                mob.getId()
            );
        pose.popPose();
        buffers.getBuffer(renderType);
    }
}
