package com.jvprz.spectrobesreforged.common.feature.incubator.logic;

import com.jvprz.spectrobesreforged.common.content.item.RawFossilItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeSpecies;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeLevels;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Turns an incubated fossil into the Prizmod record of a newly awakened Spectrobe. */
public final class AwakenedSpectrobes {

    private static final String FOSSIL_SUFFIX = "_fossil";

    private AwakenedSpectrobes() {}

    /** Species key of a fossil item ({@code spectrobesreforged:inkana_fossil} gives {@code inkana}), or null. */
    @Nullable
    public static String speciesKey(ItemStack fossil) {
        if (fossil.isEmpty()) {
            return null;
        }
        return speciesKey(BuiltInRegistries.ITEM.getKey(fossil.getItem()).getPath());
    }

    /** Species key from a fossil item path such as {@code inkana_fossil}, or null if it is not a fossil. */
    @Nullable
    public static String speciesKey(String itemPath) {
        if (!itemPath.endsWith(FOSSIL_SUFFIX)) {
            return null;
        }
        String key = itemPath.substring(0, itemPath.length() - FOSSIL_SUFFIX.length());
        return key.isBlank() ? null : key;
    }

    /**
     * Builds the new individual: base stats of its species at level 1, adjusted by the
     * excavation result stored on the fossil (integrity, crown and cooperative digging).
     */
    public static SpectrobeEntry create(SpectrobeSpecies species, int color, ItemStack fossil) {
        int hp = species.stats().hp().base();
        int attack = species.stats().attack().base();
        int defense = species.stats().defense().base();
        SpectrobeEntry entry = new SpectrobeEntry(
            UUID.randomUUID(),
            species.key(),
            color,
            species.initialStage().name(),
            1,
            hp,
            hp,
            attack,
            defense,
            0,
            0,
            0,
            0
        );

        var excavation = RawFossilItem.data(fossil);
        entry = SpectrobeLevels.fromFossil(
            entry,
            excavation.contains("ExcavationIntegrity") ? excavation.getInt("ExcavationIntegrity") : -1,
            excavation.getBoolean("ExcavationCrown")
        );
        if (excavation.getBoolean("ExcavationCooperative")) {
            entry = entry.withProgress(entry.progress().withCooperative());
        }
        return entry;
    }

    /** Whether the fossil carried the excavation crown, which stays attached to the individual. */
    public static boolean crowned(ItemStack fossil) {
        return RawFossilItem.data(fossil).getBoolean("ExcavationCrown");
    }

    /** Display name used when no translation exists: the key with its first letter capitalized. */
    public static String fallbackName(String speciesKey) {
        return speciesKey.substring(0, 1).toUpperCase() + speciesKey.substring(1);
    }
}
