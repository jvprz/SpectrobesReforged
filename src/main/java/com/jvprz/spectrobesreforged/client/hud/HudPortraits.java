package com.jvprz.spectrobesreforged.client.hud;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Per-icon data for the HUD portraits, read once: the bounds of the drawn pixels (so each Spectrobe is centred by
 * what is visible, not by its 16x16 canvas) and a darkened greyscale copy for fainted Spectrobes.
 */
public final class HudPortraits {

    record Info(int x0, int y0, int width, int height, ResourceLocation gray) {}

    private static final Map<ResourceLocation, Info> CACHE = new HashMap<>();

    private HudPortraits() {}

    static Info info(ResourceLocation icon) {
        return CACHE.computeIfAbsent(icon, HudPortraits::load);
    }

    private static Info load(ResourceLocation icon) {
        var mc = Minecraft.getInstance();
        try (var in = mc.getResourceManager().open(icon); var image = NativeImage.read(in)) {
            int w = image.getWidth(), h = image.getHeight();
            int x0 = w, y0 = h, x1 = -1, y1 = -1;
            var gray = new NativeImage(w, h, true);
            for (int y = 0; y < h; y++)
                for (int x = 0; x < w; x++) {
                    int abgr = image.getPixelRGBA(x, y);
                    int alpha = abgr >>> 24;
                    if (alpha > 0) {
                        x0 = Math.min(x0, x);
                        y0 = Math.min(y0, y);
                        x1 = Math.max(x1, x);
                        y1 = Math.max(y1, y);
                    }
                    int r = abgr & 0xff, g = (abgr >> 8) & 0xff, b = (abgr >> 16) & 0xff;
                    int v = (int) ((r * .3f + g * .59f + b * .11f) * .7f);
                    gray.setPixelRGBA(x, y, alpha << 24 | v << 16 | v << 8 | v);
                }
            // Named after the icon, so a resource reload replaces the old copy instead of adding one.
            var location = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "hud_gray/" + icon.getPath());
            mc.getTextureManager().register(location, new DynamicTexture(gray));
            if (x1 < 0) return new Info(0, 0, w, h, location);
            return new Info(x0, y0, x1 - x0 + 1, y1 - y0 + 1, location);
        } catch (Exception missing) {
            return new Info(0, 0, 16, 16, icon);
        }
    }

    /** Resource packs may change the icons; the next frame reads them again. Called with SpectrobeIcons.clear(). */
    public static void clear() {
        CACHE.clear();
    }
}
