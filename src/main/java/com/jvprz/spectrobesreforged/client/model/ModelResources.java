package com.jvprz.spectrobesreforged.client.model;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/**
 * Per-species model, texture and animation locations, resolved once instead of on every frame.
 *
 * <p>Spectrobe textures fall back to the base color when a variant has not been painted yet; that
 * resource-pack lookup is cached as well, and everything is dropped whenever resources reload. A form that paints
 * its parts over the base texture has its own {@code <species>_<form>_color_<n>} textures.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ModelResources {

    /** Matches the variant count accepted by {@code SpectrobeEntity#setTextureVariant}. */
    private static final int VARIANTS = 3;

    private static final Map<String, Spectrobe> SPECTROBES = new ConcurrentHashMap<>();
    private static final Map<String, Krawl> KRAWLS = new ConcurrentHashMap<>();
    private static final Map<String, ResourceLocation[]> FORM_TEXTURES = new ConcurrentHashMap<>();

    private ModelResources() {}

    private static ResourceLocation location(String path) {
        return ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, path);
    }

    private record Spectrobe(ResourceLocation model, ResourceLocation animation, ResourceLocation[] textures) {
        static Spectrobe of(String key) {
            var manager = Minecraft.getInstance().getResourceManager();
            var textures = new ResourceLocation[VARIANTS];
            textures[0] = location("textures/entity/spectrobe/" + key + "/" + key + "_color_0.png");
            for (int v = 1; v < VARIANTS; v++) {
                var texture = location("textures/entity/spectrobe/" + key + "/" + key + "_color_" + v + ".png");
                textures[v] = manager.getResource(texture).isPresent() ? texture : textures[0];
            }
            return new Spectrobe(
                location("geo/entity/spectrobe/" + key + ".geo.json"),
                location("animations/entity/spectrobe/" + key + ".animation.json"),
                textures
            );
        }
    }

    private record Krawl(ResourceLocation model, ResourceLocation texture, ResourceLocation animation) {
        static Krawl of(String key) {
            return new Krawl(
                location("geo/entity/krawl/" + key + ".geo.json"),
                location("textures/entity/krawl/" + key + ".png"),
                location("animations/entity/krawl/" + key + ".animation.json")
            );
        }
    }

    private static Spectrobe spectrobe(String key) {
        return SPECTROBES.computeIfAbsent(key, Spectrobe::of);
    }

    private static Krawl krawl(String key) {
        return KRAWLS.computeIfAbsent(key, Krawl::of);
    }

    public static ResourceLocation spectrobeModel(String key) {
        return spectrobe(key).model();
    }

    public static ResourceLocation spectrobeAnimation(String key) {
        return spectrobe(key).animation();
    }

    /** The variant texture, or the base color when that variant has not been painted yet. */
    public static ResourceLocation spectrobeTexture(String key, int variant) {
        var textures = spectrobe(key).textures();
        return textures[variant >= 0 && variant < textures.length ? variant : 0];
    }

    /** The variant texture of a form, or the species' own when the form has none painted. */
    public static ResourceLocation spectrobeTexture(String key, String form, int variant) {
        if (form == null) return spectrobeTexture(key, variant);
        var textures = FORM_TEXTURES.computeIfAbsent(key + "_" + form, ignored -> formTextures(key, form));
        return textures[variant >= 0 && variant < textures.length ? variant : 0];
    }

    private static ResourceLocation[] formTextures(String key, String form) {
        var manager = Minecraft.getInstance().getResourceManager();
        var textures = new ResourceLocation[VARIANTS];
        for (int v = 0; v < VARIANTS; v++) {
            var texture = location("textures/entity/spectrobe/" + key + "/" + key + "_" + form + "_color_" + v + ".png");
            textures[v] = manager.getResource(texture).isPresent() ? texture : spectrobeTexture(key, v);
        }
        return textures;
    }

    public static ResourceLocation krawlModel(String key) {
        return krawl(key).model();
    }

    public static ResourceLocation krawlTexture(String key) {
        return krawl(key).texture();
    }

    public static ResourceLocation krawlAnimation(String key) {
        return krawl(key).animation();
    }

    @SubscribeEvent
    public static void registerReloadListener(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) manager -> {
            SPECTROBES.clear();
            KRAWLS.clear();
            FORM_TEXTURES.clear();
            SpectrobeIcons.clear();
        });
    }
}
