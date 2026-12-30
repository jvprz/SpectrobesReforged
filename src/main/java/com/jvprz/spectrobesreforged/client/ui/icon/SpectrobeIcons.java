package com.jvprz.spectrobesreforged.client.ui.icon;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.hud.HudPortraits;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class SpectrobeIcons {

    private SpectrobeIcons() {}

    private static final Set<String> VARIANTS = Set.of("komainu", "spiko", "vilar", "segu", "inkana", "shakin", "zoza", "nagu", "dongor", "aoi", "bartor", "tenkro", "kubaku", "grilda", "masetto", "samukabu", "kasumi", "mossari", "harumi", "gejio", "danawa", "mesa");

    /** Location per species and color, and whether a resource pack provides it (looked up once); dropped on reload. */
    private static final class Icon {
        final ResourceLocation location;
        Boolean exists;

        Icon(ResourceLocation location) {
            this.location = location;
        }
    }

    private static final Map<String, Icon[]> CACHE = new ConcurrentHashMap<>();

    private static Icon cached(String species, int color) {
        var icons = CACHE.computeIfAbsent(species == null ? "" : species, key -> new Icon[3]);
        int v = Mth.clamp(color, 0, 2);
        if (icons[v] == null) icons[v] = new Icon(location(species, v));
        return icons[v];
    }

    public static ResourceLocation icon(String species, int color) {
        return cached(species, color).location;
    }

    /** Whether the icon exists in the loaded resources, without a resource lookup every frame. */
    public static boolean exists(String species, int color) {
        var icon = cached(species, color);
        if (icon.exists == null) icon.exists = Minecraft.getInstance().getResourceManager().getResource(icon.location).isPresent();
        return icon.exists;
    }

    /** Called from {@code ModelResources}' reload listener. */
    public static void clear() {
        CACHE.clear();
        HudPortraits.clear();
    }

    private static ResourceLocation location(String species, int color) {
        String key = species == null ? "unknown" : species.trim().toLowerCase(Locale.ROOT);
        int v = Mth.clamp(color, 0, 2);

        return ResourceLocation.fromNamespaceAndPath(
            SpectrobesReforged.MODID,
            "textures/gui/icons/" + key + (v > 0 && VARIANTS.contains(key) ? "_color_" + v : "") + ".png"
        );
    }
}
