package com.jvprz.spectrobesreforged.client.ui;

import net.minecraft.util.Mth;

/** How full a Spectrobe's health is, the same way wherever it is drawn. */
public final class HealthBar {

    private HealthBar() {}

    /** Share of health left, from 0 to 1. */
    public static float fraction(int current, int max) {
        return max <= 0 ? 0 : Mth.clamp(current / (float) max, 0, 1);
    }

    /** Percent left, rounded up so it reads 0 only once the Spectrobe has really fainted. */
    public static int percent(int current, int max) {
        return current <= 0 || max <= 0 ? 0 : Mth.clamp((int) Math.ceil(current * 100.0 / max), 1, 100);
    }

    /** Filled pixels of a bar this wide, rounded down. */
    public static int pixels(int current, int max, int width) {
        return (int) Mth.clamp((long) width * current / Math.max(1, max), 0, width);
    }
}
