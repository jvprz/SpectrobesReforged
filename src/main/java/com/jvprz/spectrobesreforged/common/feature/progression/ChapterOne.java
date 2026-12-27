package com.jvprz.spectrobesreforged.common.feature.progression;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Items that are registered but cannot be obtained in Chapter 1 (no recipe, loot or reward yet, or they belong to
 * evolution). The creative tabs and JEI hide them so players only see what they can actually get.
 */
public final class ChapterOne {

    private ChapterOne() {}

    /** Item ids (without namespace) hidden until a later chapter gives them a source. */
    public static final Set<String> UNAVAILABLE = Stream.of(
        // Rare minerals: no recipe, loot or reward hands them out yet.
        Stream.of("graphite", "garnet", "onyx", "topaz", "zircon", "opal", "cobalt", "citrine", "sylvite", "spinal",
            "azurite", "quartz", "platinum", "pearl", "sapphire", "emerald", "ruby", "diamond", "gold"),
        // Evolution minerals: evolution comes in a later chapter.
        Stream.of("evolve_m", "evolve_l", "evolve_b"),
        // Placeholder discoveries.
        Stream.of("relic_crystal", "neo", "mystery_stone_skull", "mystery_stone_plate", "mystery_stone_piggy_bank",
            "mystery_stone_seed_pod", "mystery_stone_saucer", "mystery_stone_chest", "mystery_stone_question_mark",
            "mystery_stone_gift"),
        // Delta and Zeta wait for evolution.
        Stream.of(PrismCube.values()).filter(cube -> !cube.obtainable()).map(PrismCube::id)
    ).flatMap(s -> s).collect(Collectors.toUnmodifiableSet());

    public static boolean available(Item item) {
        var key = BuiltInRegistries.ITEM.getKey(item);
        return !(key.getNamespace().equals(SpectrobesReforged.MODID) && UNAVAILABLE.contains(key.getPath()));
    }
}
