package com.jvprz.spectrobesreforged.client.model;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class KrawlModel extends GeoModel<KrawlEntity> {

    private static String key(KrawlEntity entity) {
        var definition = entity.getDefinition();
        return definition == null ? "blova" : definition.key();
    }

    @Override
    public ResourceLocation getModelResource(KrawlEntity entity) {
        return ModelResources.krawlModel(key(entity));
    }

    @Override
    public ResourceLocation getTextureResource(KrawlEntity entity) {
        return ModelResources.krawlTexture(key(entity));
    }

    @Override
    public ResourceLocation getAnimationResource(KrawlEntity entity) {
        return ModelResources.krawlAnimation(key(entity));
    }
}
