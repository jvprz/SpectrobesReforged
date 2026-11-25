package com.jvprz.spectrobesreforged.client.render;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.registry.ModVillagers;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.layers.VillagerProfessionLayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.Villager;

/** Native villager animation and biome clothes, with the artist's excavator skin and gear. */
public final class ExcavatorVillagerRenderer extends VillagerRenderer {

    private static final ResourceLocation BASE = ResourceLocation.fromNamespaceAndPath(
        SpectrobesReforged.MODID,
        "textures/entity/villager/excavator_base.png"
    );
    private static final ResourceLocation OUTFIT = ResourceLocation.fromNamespaceAndPath(
        SpectrobesReforged.MODID,
        "textures/entity/villager/profession/excavator.png"
    );

    public ExcavatorVillagerRenderer(EntityRendererProvider.Context context) {
        super(context);
        layers.removeIf(layer -> layer instanceof VillagerProfessionLayer);
        addLayer(new ExcavatorOutfit(this, context));
    }

    private static boolean excavator(Villager entity) {
        return entity.getVillagerData().getProfession() == ModVillagers.EXCAVATOR.get();
    }

    @Override
    public void render(
        Villager entity,
        float yaw,
        float partial,
        PoseStack pose,
        MultiBufferSource buffers,
        int light
    ) {
        var brim = getModel().root().getChild("head").getChild("hat").getChild("hat_rim");
        boolean wasVisible = brim.visible;
        try {
            // Blockbench's edited villager has no brim. Its vanilla UV island overlaps
            // the backpack/tools and would wrap those pixels into a wide plate on the head.
            if (excavator(entity)) brim.visible = false;
            super.render(entity, yaw, partial, pose, buffers, light);
        } finally {
            brim.visible = wasVisible;
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Villager entity) {
        return excavator(entity) ? BASE : super.getTextureLocation(entity);
    }

    private record Attachment(String bone, String material, ModelPart mesh) {}

    private static java.util.List<Attachment> accessories() {
        var result = new java.util.ArrayList<Attachment>();
        {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild(
                "mochila",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.8F, 2.0F, 3.1F, 7.6F, 8.5F, 3.2F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "solapa",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, 1.6F, 3.1F, 8.0F, 2.5F, 3.5F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "correa_izquierda",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, 0.6F, -3.42F, 0.9F, 10.5F, 0.4F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "correa_derecha",
                CubeListBuilder.create().texOffs(0, 0).addBox(2.6F, 0.6F, -3.42F, 0.9F, 10.5F, 0.4F),
                PartPose.ZERO
            );
            result.add(new Attachment("body", "brown_terracotta", LayerDefinition.create(mesh, 16, 16).bakeRoot()));
        }
        {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild(
                "cierre",
                CubeListBuilder.create().texOffs(0, 0).addBox(-0.9F, 4.5F, 6.34F, 1.8F, 2.4F, 0.35F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "cabeza_martillo",
                CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -3.4F, 4.2F, 3.4F, 1.8F, 1.4F),
                PartPose.ZERO
            );
            result.add(new Attachment("body", "gray_terracotta", LayerDefinition.create(mesh, 16, 16).bakeRoot()));
        }
        {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild(
                "hebilla",
                CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 5.1F, 6.68F, 1.0F, 1.2F, 0.18F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "broche_izquierdo",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.6F, 4.5F, -3.88F, 1.1F, 1.4F, 0.4F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "broche_derecho",
                CubeListBuilder.create().texOffs(0, 0).addBox(2.5F, 4.5F, -3.88F, 1.1F, 1.4F, 0.4F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "virola_cepillo",
                CubeListBuilder.create().texOffs(0, 0).addBox(3.5F, -3.7F, 4.35F, 1.7F, 1.2F, 1.3F),
                PartPose.ZERO
            );
            result.add(new Attachment("body", "yellow_terracotta", LayerDefinition.create(mesh, 16, 16).bakeRoot()));
        }
        {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild(
                "cerdas_cepillo",
                CubeListBuilder.create().texOffs(0, 0).addBox(3.5F, -5.7F, 4.35F, 1.7F, 2.0F, 1.3F),
                PartPose.ZERO
            );
            result.add(new Attachment("body", "white_terracotta", LayerDefinition.create(mesh, 16, 16).bakeRoot()));
        }
        {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild(
                "mango_martillo",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.7F, -2.5F, 4.6F, 0.65F, 12.0F, 0.65F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "mango_cepillo",
                CubeListBuilder.create().texOffs(0, 0).addBox(4.0F, -2.6F, 4.7F, 0.65F, 11.0F, 0.65F),
                PartPose.ZERO
            );
            result.add(new Attachment("body", "spruce_planks", LayerDefinition.create(mesh, 16, 16).bakeRoot()));
        }
        {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild(
                "gafa_izquierda",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.65F, -6.6F, -4.65F, 3.15F, 2.65F, 0.65F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "gafa_derecha",
                CubeListBuilder.create().texOffs(0, 0).addBox(0.5F, -6.6F, -4.65F, 3.15F, 2.65F, 0.65F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "puente_gafas",
                CubeListBuilder.create().texOffs(0, 0).addBox(-0.65F, -5.65F, -4.62F, 1.3F, 0.65F, 0.5F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "cinta_izquierda",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.12F, -5.9F, -3.95F, 0.22F, 1.1F, 8.1F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "cinta_derecha",
                CubeListBuilder.create().texOffs(0, 0).addBox(3.9F, -5.9F, -3.95F, 0.22F, 1.1F, 8.1F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "cinta_trasera",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.1F, -5.9F, 3.95F, 8.2F, 1.1F, 0.22F),
                PartPose.ZERO
            );
            result.add(new Attachment("head", "gray_terracotta", LayerDefinition.create(mesh, 16, 16).bakeRoot()));
        }
        {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild(
                "lente_izquierda",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.25F, -6.2F, -4.78F, 2.35F, 1.85F, 0.16F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "lente_derecha",
                CubeListBuilder.create().texOffs(0, 0).addBox(0.9F, -6.2F, -4.78F, 2.35F, 1.85F, 0.16F),
                PartPose.ZERO
            );
            result.add(new Attachment("head", "yellow_terracotta", LayerDefinition.create(mesh, 16, 16).bakeRoot()));
        }
        {
            var mesh = new MeshDefinition();
            var root = mesh.getRoot();
            root.addOrReplaceChild(
                "guante_izquierdo",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.05F, 1.95F, -2.08F, 2.6F, 4.1F, 4.16F),
                PartPose.ZERO
            );
            root.addOrReplaceChild(
                "guante_derecho",
                CubeListBuilder.create().texOffs(0, 0).addBox(1.45F, 1.95F, -2.08F, 2.6F, 4.1F, 4.16F),
                PartPose.ZERO
            );
            result.add(new Attachment("arms", "brown_terracotta", LayerDefinition.create(mesh, 16, 16).bakeRoot()));
        }
        return java.util.List.copyOf(result);
    }

    private static final class ExcavatorOutfit extends VillagerProfessionLayer<Villager, VillagerModel<Villager>> {

        private final java.util.List<Attachment> gear = accessories();

        private ExcavatorOutfit(ExcavatorVillagerRenderer renderer, EntityRendererProvider.Context context) {
            super(renderer, context.getResourceManager(), "villager");
        }

        @Override
        public void render(
            PoseStack pose,
            MultiBufferSource buffers,
            int light,
            Villager entity,
            float swing,
            float amount,
            float partial,
            float age,
            float yaw,
            float pitch
        ) {
            if (!excavator(entity)) {
                super.render(pose, buffers, light, entity, swing, amount, partial, age, yaw, pitch);
                return;
            }
            if (entity.isInvisible()) return;
            var model = getParentModel();
            var type = BuiltInRegistries.VILLAGER_TYPE.getKey(entity.getVillagerData().getType());
            var clothing = type.withPath(path -> "textures/entity/villager/type/" + path + ".png");
            renderColoredCutoutModel(model, clothing, pose, buffers, light, entity, -1);
            if (entity.isBaby()) return;
            renderColoredCutoutModel(model, OUTFIT, pose, buffers, light, entity, -1);
            var badge = ResourceLocation.withDefaultNamespace(
                "textures/entity/villager/profession_level/" +
                    switch (entity.getVillagerData().getLevel()) {
                        case 2 -> "iron";
                        case 3 -> "gold";
                        case 4 -> "emerald";
                        case 5 -> "diamond";
                        default -> "stone";
                    } +
                    ".png"
            );
            renderColoredCutoutModel(model, badge, pose, buffers, light, entity, -1);
            for (var attachment : gear) {
                pose.pushPose();
                try {
                    model.root().getChild(attachment.bone()).translateAndRotate(pose);
                    var texture = ResourceLocation.withDefaultNamespace(
                        "textures/block/" + attachment.material() + ".png"
                    );
                    attachment
                        .mesh()
                        .render(
                            pose,
                            buffers.getBuffer(RenderType.entityCutout(texture)),
                            light,
                            LivingEntityRenderer.getOverlayCoords(entity, 0)
                        );
                } finally {
                    pose.popPose();
                }
            }
        }
    }
}
