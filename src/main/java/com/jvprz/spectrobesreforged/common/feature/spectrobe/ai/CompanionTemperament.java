package com.jvprz.spectrobesreforged.common.feature.spectrobe.ai;

/**
 * Small behavioral differences; no species stats or saved collection values change.
 * Per-species values come from the {@code companion.temperament} block of the species JSON.
 */
public record CompanionTemperament(double pace, int curiosityInterval, int strollInterval) {

    public static final CompanionTemperament DEFAULT = new CompanionTemperament(1.0, 220, 170);

    public CompanionTemperament {
        pace = Math.clamp(pace, .3, 2);
        curiosityInterval = Math.clamp(curiosityInterval, 20, 2400);
        strollInterval = Math.clamp(strollInterval, 20, 2400);
    }

    public double followSpeed(double distance) {
        return Math.min(1.45, (.75 + Math.clamp((distance - 3) / 6, 0, 1) * .6) * pace);
    }
}
