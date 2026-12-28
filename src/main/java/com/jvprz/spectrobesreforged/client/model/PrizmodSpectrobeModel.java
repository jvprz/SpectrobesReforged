package com.jvprz.spectrobesreforged.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtil;

/** Inventory animation mutates a private rig, never the cached world bones. */
public final class PrizmodSpectrobeModel extends SpectrobeModel {

    private BakedGeoModel source;
    private BakedGeoModel preview;

    /** Drops the private rig so the next preview entity starts from the bind pose. */
    public void resetRig() {
        source = null;
        preview = null;
    }

    @Override
    public BakedGeoModel getBakedModel(ResourceLocation location) {
        var cached = GeckoLibCache.getBakedModels().get(location);
        if (cached == null) return super.getBakedModel(location);
        if (source != cached) {
            source = cached;
            preview = new BakedGeoModel(
                cached
                    .topLevelBones()
                    .stream()
                    .map(bone -> copyBone(bone, null))
                    .toList(),
                cached.properties()
            );
            getAnimationProcessor().setActiveModel(preview);
        }
        return preview;
    }

    public record Framing(float width, float height, float centerY) {
        public static Framing measure(ResourceLocation location) {
            var model = GeckoLibCache.getBakedModels().get(location);
            if (model == null) return new Framing(1, 1, .5F);
            var bounds = new Bounds();
            for (int angle : new int[] { 18, 30, 42 }) {
                var pose = new PoseStack();
                pose.mulPose(Axis.YP.rotationDegrees(-angle));
                for (var root : model.topLevelBones()) bounds.include(pose, copyBone(root, null));
            }
            if (!Float.isFinite(bounds.minY)) return new Framing(1, 1, .5F);
            return new Framing(
                Math.max(.15F, 2 * bounds.horizontal),
                Math.max(.15F, bounds.maxY - bounds.minY),
                (bounds.minY + bounds.maxY) * .5F
            );
        }
    }

    private static final class Bounds {

        float minY = Float.POSITIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float horizontal;
        final Vector3f point = new Vector3f();

        void include(PoseStack pose, GeoBone bone) {
            pose.pushPose();
            RenderUtil.prepMatrixForBone(pose, bone);
            if (!bone.isHidden()) for (var cube : bone.getCubes()) {
                pose.pushPose();
                RenderUtil.translateToPivotPoint(pose, cube);
                RenderUtil.rotateMatrixAroundCube(pose, cube);
                RenderUtil.translateAwayFromPivotPoint(pose, cube);
                for (var quad : cube.quads())
                    if (quad != null) for (var vertex : quad.vertices()) {
                        pose.last().pose().transformPosition(point.set(vertex.position()));
                        minY = Math.min(minY, point.y);
                        maxY = Math.max(maxY, point.y);
                        horizontal = Math.max(horizontal, Math.abs(point.x));
                    }
                pose.popPose();
            }
            if (!bone.isHidingChildren()) for (var child : bone.getChildBones()) include(pose, child);
            pose.popPose();
        }
    }

    private static GeoBone copyBone(GeoBone source, GeoBone parent) {
        var copy = new GeoBone(
            parent,
            source.getName(),
            source.getMirror(),
            source.getInflate(),
            source.shouldNeverRender(),
            source.getReset()
        );
        var bind = source.getInitialSnapshot();
        if (bind == null) bind = source.saveSnapshot();
        copy.updatePivot(source.getPivotX(), source.getPivotY(), source.getPivotZ());
        copy.updatePosition(bind.getOffsetX(), bind.getOffsetY(), bind.getOffsetZ());
        copy.updateRotation(bind.getRotX(), bind.getRotY(), bind.getRotZ());
        copy.updateScale(bind.getScaleX(), bind.getScaleY(), bind.getScaleZ());
        copy.resetStateChanges();
        copy.getCubes().addAll(source.getCubes());
        for (var child : source.getChildBones()) copy.getChildBones().add(copyBone(child, copy));
        return copy;
    }
}
