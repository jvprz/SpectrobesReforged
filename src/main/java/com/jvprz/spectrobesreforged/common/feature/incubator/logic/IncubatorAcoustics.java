package com.jvprz.spectrobesreforged.common.feature.incubator.logic;

/** Pure sound rules for the incubator: vibration strength, frequency clamping and color bands. */
public final class IncubatorAcoustics {

    /** Highest frequency the incubator meter can show. */
    public static final int MAX_FREQUENCY = 16;

    private IncubatorAcoustics() {}

    /**
     * Converts a vanilla vibration into an incubator frequency.
     *
     * <p>The vanilla 1-15 scale is stretched to 1-16 and weakened with distance (square-root
     * falloff). Any vibration that reaches the listener yields at least 1.
     *
     * @return the frequency, or 0 if the vibration does not count (no vanilla frequency or out of range)
     */
    public static int vibrationFrequency(int vanillaFrequency, double distance, int radius) {
        if (vanillaFrequency <= 0 || distance > radius) {
            return 0;
        }
        int baseFrequency = (int) Math.ceil((vanillaFrequency * 16.0) / 15.0);
        double distanceFactor = Math.sqrt(Math.max(0.0, Math.min(1.0, 1.0 - distance / radius)));
        int finalFrequency = (int) Math.round(baseFrequency * distanceFactor);
        return Math.max(finalFrequency, 1);
    }

    public static int clampFrequency(int frequency) {
        return Math.max(0, Math.min(MAX_FREQUENCY, frequency));
    }

    /** Color variant locked in by a frequency: 0 for 0-5, 1 for 6-10, 2 above. */
    public static int colorForFrequency(int frequency) {
        if (frequency <= 5) {
            return 0;
        }
        return frequency <= 10 ? 1 : 2;
    }
}
