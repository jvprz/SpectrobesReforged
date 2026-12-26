package com.jvprz.spectrobesreforged.common.feature.audio;

/** Relative mix gains applied locally before Minecraft's own category controls. */
public final class ModSoundBalance {

    private ModSoundBalance() {}

    public static float gain(String event) {
        return switch (event) {
            case "scanner.fossil", "scanner.mineral" -> .35F;
            case "scanner_open" -> .60F;
            case "awakening_cue" -> .45F;
            case "awakening_complete" -> .50F;
            case "vortex.raid_start", "vortex.cleared" -> .60F;
            case "entity.krawl.idle", "entity.krawl.hurt", "entity.krawl.death" -> .85F;
            case "entity.krawl.attack" -> .90F;
            default -> 1F;
        };
    }
}
