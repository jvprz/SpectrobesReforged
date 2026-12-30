package com.jvprz.spectrobesreforged.common.feature.spectrobe.data;

import java.util.List;
import java.util.Locale;

/**
 * The three elements and everything that only depends on which one it is: its key in data and textures, the
 * elemental mineral family that matches it and its tooltip name. Colours stay with whatever draws them, since each
 * place (screens, particles, the vortex trail) uses its own shade.
 */
public enum SpectrobeType {
    CORONA("corona", "coronium"),
    AURORA("aurora", "aurorium"),
    FLASH("flash", "flashium");

    /** Mineral families in element order: coronium, aurorium, flashium. */
    public static final List<String> MINERALS = List.of(CORONA.mineral, AURORA.mineral, FLASH.mineral);

    private final String key, mineral;

    SpectrobeType(String key, String mineral) {
        this.key = key;
        this.mineral = mineral;
    }

    /** Lower-case key used in data files, textures and packets: "corona". */
    public String key() {
        return key;
    }

    /** The elemental mineral family of this element: "coronium". */
    public String mineral() {
        return mineral;
    }

    public String translationKey() {
        return "tooltip.spectrobesreforged.type." + key;
    }

    /** The element with this key, ignoring case and spaces, or null. */
    public static SpectrobeType byKey(String key) {
        if (key == null) return null;
        String k = key.trim().toLowerCase(Locale.ROOT);
        for (var type : values()) if (type.key.equals(k)) return type;
        return null;
    }

    /** The element with this key, or the fallback when there is none. */
    public static SpectrobeType byKey(String key, SpectrobeType fallback) {
        var type = byKey(key);
        return type == null ? fallback : type;
    }

    /** The element whose mineral family appears in this id ("sand_coronium_ore" is Corona), or the fallback. */
    public static SpectrobeType ofMineral(String id, SpectrobeType fallback) {
        if (id != null) for (var type : values()) if (id.contains(type.mineral)) return type;
        return fallback;
    }

    public static SpectrobeType fromString(String s) {
        if (s == null) throw new IllegalArgumentException("type is null");
        var type = byKey(s);
        if (type == null) throw new IllegalArgumentException("Unknown SpectrobeType: " + s);
        return type;
    }
}
