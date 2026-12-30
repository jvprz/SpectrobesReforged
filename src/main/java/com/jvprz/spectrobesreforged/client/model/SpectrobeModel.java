package com.jvprz.spectrobesreforged.client.model;

import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class SpectrobeModel extends GeoModel<SpectrobeEntity> {

    private GeoBone carryingMouth;
    private float originalMouthRotation;
    private GeoBone correctedHead;
    private AnimatedHeadLook.Pose originalHead;

    /** Custom look offsets must never become the next frame's animation input. */
    public void restoreAnimatedHead() {
        if (carryingMouth != null) {
            carryingMouth.setRotX(originalMouthRotation);
            carryingMouth = null;
        }
        if (correctedHead == null) return;
        var bone = correctedHead;
        var pose = originalHead;
        bone.setPosX(pose.x());
        bone.setPosY(pose.y());
        bone.setPosZ(pose.z());
        bone.setRotX(pose.rx());
        bone.setRotY(pose.ry());
        bone.setRotZ(pose.rz());
        correctedHead = null;
        originalHead = null;
    }

    /** The form of the worn upgrade, or null without one. */
    private static String form(SpectrobeEntity entity) {
        return entity.part() == 0 ? null : CustomParts.forModel(entity.getSpeciesKey(), entity.part());
    }

    @Override
    public ResourceLocation getModelResource(SpectrobeEntity entity) {
        // A worn upgrade swaps in the model of its form, "<species>_<form>".
        String form = form(entity);
        if (form != null) return ModelResources.spectrobeModel(entity.getSpeciesKey() + "_" + form);
        return ModelResources.spectrobeModel(entity.getSpeciesKey());
    }

    @Override
    public ResourceLocation getTextureResource(SpectrobeEntity entity) {
        // Some bundled species only have their base color painted so far, and most forms share the species'
        // texture; ModelResources falls back in both cases.
        return ModelResources.spectrobeTexture(entity.getSpeciesKey(), form(entity), entity.getTextureVariant());
    }

    @Override
    public ResourceLocation getAnimationResource(SpectrobeEntity entity) {
        return ModelResources.spectrobeAnimation(entity.getSpeciesKey());
    }

    @Override
    public void setCustomAnimations(
        SpectrobeEntity animatable,
        long instanceId,
        AnimationState<SpectrobeEntity> animationState
    ) {
        super.setCustomAnimations(animatable, instanceId, animationState);
        // Keep attack planes out of the bind pose, previews and interrupted attacks.
        GeoBone effects = getAnimationProcessor().getBone("strike_fx");
        if (effects != null) {
            effects.setChildrenHidden(animatable.isPrizmodPreview() || animatable.strike() == 0 || animatable.strike() == SpectrobeEntity.CHARGING);
        }
        if (animatable.isPrizmodPreview()) return;

        // Species with companion.carry.mouth_angle hold their mouth open while carrying (Spiko: half its cry).
        // Apply after animation sampling, then restore after rendering to avoid pose accumulation.
        Float carryMouthAngle = animatable.companionProfile().carryMouthAngle();
        if (carryMouthAngle != null && animatable.hasCarriedMineral()) {
            GeoBone mouth = getAnimationProcessor().getBone("mouth");
            if (mouth != null) {
                carryingMouth = mouth;
                originalMouthRotation = mouth.getRotX();
                mouth.setRotX(Math.min(originalMouthRotation, carryMouthAngle * Mth.DEG_TO_RAD));
            }
        }

        if (
            animatable.isRangePaused() ||
            animatable.getLifeGesture() == 1 ||
            (animatable.hasDetailedCompanionRig() && animatable.getLifeGesture() >= 2) ||
            animatable.getReaction() != 0 ||
            animatable.isPreviewAnimationFrozen()
        ) {
            return;
        }

        GeoBone head = this.getAnimationProcessor().getBone("head");
        if (head == null) return;

        EntityModelData modelData = animationState.getData(DataTickets.ENTITY_MODEL_DATA);
        if (modelData == null) return;

        boolean life = Config.livingCompanions();
        float weight = life ? .65F : .25F;
        float yaw = Mth.clamp(modelData.netHeadYaw(), -24, 24) * Mth.DEG_TO_RAD * weight;
        float pitch = Mth.clamp(modelData.headPitch(), -12, 12) * Mth.DEG_TO_RAD * weight;
        float roll = 0;
        if (
            life &&
            !animationState.isMoving() &&
            !ClientConfig.reducedMotion()
        ) {
            double time = animationState.getAnimationTick() + animatable.getId() * 13.7;
            roll = (float) Math.sin(time * .045) * .012F;
            if (animatable.getLifeGesture() == 2) roll += .035F;
            pitch += (float) Math.sin(time * .08) * .008F;
        }
        // Keep every animated rotation and translation; never restore the bind pose here.
        var animated = new AnimatedHeadLook.Pose(
            head.getPosX(),
            head.getPosY(),
            head.getPosZ(),
            head.getRotX(),
            head.getRotY(),
            head.getRotZ()
        );
        // Legacy rigs pivot at the origin rather than the neck. Compensate in model space,
        // without modifying the artist's geometry, pivots, keyframes or child bones.
        float[] headAnchor = animatable.companionProfile().headAnchor();
        org.joml.Vector3f anchor = headAnchor == null
            ? new org.joml.Vector3f(head.getPivotX(), head.getPivotY(), head.getPivotZ())
            : new org.joml.Vector3f(headAnchor[0], headAnchor[1], headAnchor[2]);
        anchor.sub(head.getPivotX(), head.getPivotY(), head.getPivotZ());
        if (animatable.hasDetailedCompanionRig()) {
            correctedHead = head;
            originalHead = animated;
        }
        var pose = AnimatedHeadLook.compose(
            animated,
            anchor,
            new org.joml.Vector3f(head.getScaleX(), head.getScaleY(), head.getScaleZ()),
            yaw,
            pitch,
            roll
        );
        head.setRotX(pose.rx());
        head.setRotY(pose.ry());
        head.setRotZ(pose.rz());
        head.setPosX(pose.x());
        head.setPosY(pose.y());
        head.setPosZ(pose.z());
    }
}
