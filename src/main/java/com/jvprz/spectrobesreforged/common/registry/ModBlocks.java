// src/main/java/com/jvprz/spectrobesreforged/registry/ModBlocks.java
package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.FossilOreBlock;
import com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock;
import com.jvprz.spectrobesreforged.common.content.block.MineralOreBlock;
import com.jvprz.spectrobesreforged.common.feature.mineral.MineralTier;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeType;
import com.jvprz.spectrobesreforged.common.content.block.PrismCubeBlock;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {

    private ModBlocks() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SpectrobesReforged.MODID);

    public static final Map<String, DeferredBlock<PrismCubeBlock>> PRISM_CUBES = new LinkedHashMap<>();

    static {
        for (String cube : ModMineralLoot.CUBES) {
            String id = "cube_" + cube;
            PRISM_CUBES.put(id, BLOCKS.register(id, () -> new PrismCubeBlock(
                BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.AMETHYST).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).lightLevel(state -> 5)
            )));
        }
    }

    public static final DeferredBlock<com.jvprz.spectrobesreforged.common.content.block.ExcavationTableBlock> EXCAVATION_TABLE =
        BLOCKS.register("excavation_table", () ->
            new com.jvprz.spectrobesreforged.common.content.block.ExcavationTableBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD)
            )
        );

    public static final DeferredBlock<com.jvprz.spectrobesreforged.common.content.block.HealingPodBlock> HEALING_POD =
        BLOCKS.register("healing_pod", () ->
            new com.jvprz.spectrobesreforged.common.content.block.HealingPodBlock(
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F, 6.0F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops().noOcclusion()
                    .lightLevel(state -> state.getValue(com.jvprz.spectrobesreforged.common.content.block.HealingPodBlock.HEALING) ? 12 : 5)
            )
        );

    /** Fossil ore properties: deepslate variants are darker, harder and sound like deepslate. */
    private static BlockBehaviour.Properties fossilOre(boolean deepslate) {
        return BlockBehaviour.Properties.of()
            .mapColor(deepslate ? MapColor.DEEPSLATE : MapColor.STONE)
            .strength(deepslate ? 3.0f : 1.5f, 6.0f)
            .sound(deepslate ? SoundType.DEEPSLATE : SoundType.STONE)
            .requiresCorrectToolForDrops();
    }

    private static DeferredBlock<Block> fossilOre(String id, SpectrobeType type, boolean deepslate) {
        return BLOCKS.register(id, () -> new FossilOreBlock(type, fossilOre(deepslate)));
    }

    /**
     * Mineral ores break like the rock they are embedded in, exactly like fossil and elemental ores:
     * stone 1.5, deepslate 3.0, both with blast resistance 6. Their sound and map color stay unchanged.
     */
    private static DeferredBlock<Block> mineralOre(String id, MineralTier tier, boolean deepslate) {
        return BLOCKS.register(id, () -> new MineralOreBlock(
            tier,
            BlockBehaviour.Properties.of().strength(deepslate ? 3.0F : 1.5F, 6.0F).requiresCorrectToolForDrops()
        ));
    }

    // Fossil ores
    public static final DeferredBlock<Block> CORONA_FOSSIL_ORE = fossilOre("corona_fossil_ore", SpectrobeType.CORONA, false);
    public static final DeferredBlock<Block> AURORA_FOSSIL_ORE = fossilOre("aurora_fossil_ore", SpectrobeType.AURORA, false);
    public static final DeferredBlock<Block> FLASH_FOSSIL_ORE = fossilOre("flash_fossil_ore", SpectrobeType.FLASH, false);
    public static final DeferredBlock<Block> DEEPSLATE_CORONA_FOSSIL_ORE =
        fossilOre("deepslate_corona_fossil_ore", SpectrobeType.CORONA, true);
    public static final DeferredBlock<Block> DEEPSLATE_AURORA_FOSSIL_ORE =
        fossilOre("deepslate_aurora_fossil_ore", SpectrobeType.AURORA, true);
    public static final DeferredBlock<Block> DEEPSLATE_FLASH_FOSSIL_ORE =
        fossilOre("deepslate_flash_fossil_ore", SpectrobeType.FLASH, true);

    // Mineral ores
    public static final DeferredBlock<Block> C_MINERAL_ORE = mineralOre("c_mineral_ore", MineralTier.C, false);
    public static final DeferredBlock<Block> B_MINERAL_ORE = mineralOre("b_mineral_ore", MineralTier.B, false);
    public static final DeferredBlock<Block> A_MINERAL_ORE = mineralOre("a_mineral_ore", MineralTier.A, false);
    public static final DeferredBlock<Block> A_PLUS_MINERAL_ORE = mineralOre("a_plus_mineral_ore", MineralTier.A_PLUS, false);
    public static final DeferredBlock<Block> DEEPSLATE_C_MINERAL_ORE = mineralOre("deepslate_c_mineral_ore", MineralTier.C, true);
    public static final DeferredBlock<Block> DEEPSLATE_B_MINERAL_ORE = mineralOre("deepslate_b_mineral_ore", MineralTier.B, true);
    public static final DeferredBlock<Block> DEEPSLATE_A_MINERAL_ORE = mineralOre("deepslate_a_mineral_ore", MineralTier.A, true);
    public static final DeferredBlock<Block> DEEPSLATE_A_PLUS_MINERAL_ORE =
        mineralOre("deepslate_a_plus_mineral_ore", MineralTier.A_PLUS, true);

    public static final java.util.List<String> DEVICE_COLORS = java.util.List.of(
        "white", "light_gray", "gray", "black", "brown", "red", "orange", "yellow", "lime", "green", "cyan", "light_blue", "blue", "purple", "magenta", "pink"
    );

    public static final DeferredBlock<Block> INCUBATOR = incubator("incubator");
    public static final java.util.Map<String, DeferredBlock<Block>> INCUBATORS = incubators();

    private static java.util.Map<String, DeferredBlock<Block>> incubators() {
        var result = new java.util.LinkedHashMap<String, DeferredBlock<Block>>();
        for (String color : DEVICE_COLORS) {
            result.put(color, color.equals("white") ? INCUBATOR : incubator(color + "_incubator"));
        }
        return java.util.Collections.unmodifiableMap(result);
    }

    private static DeferredBlock<Block> incubator(String name) {
        return BLOCKS.register(name, () ->
            new IncubatorBlock(
                BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(IncubatorBlock.POWERED) ? 12 : 0)
                    .noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
            )
        );
    }

    public static final java.util.Map<String, DeferredBlock<Block>> ELEMENTAL_MINERAL_ORES = elementalMineralOres();

    private static java.util.Map<String, DeferredBlock<Block>> elementalMineralOres() {
        var result = new java.util.LinkedHashMap<String, DeferredBlock<Block>>();
        for (String id : java.util.List.of(
            "coronium_ore",
            "aurorium_ore",
            "flashium_ore",
            "deepslate_coronium_ore",
            "deepslate_aurorium_ore",
            "deepslate_flashium_ore",
            "frozen_flashium_ore",
            "sandy_coronium_ore",
            "red_sandy_coronium_ore",
            "muddy_aurorium_ore"
        )) {
            String family = id.contains("coronium") ? "coronium" : id.contains("aurorium") ? "aurorium" : "flashium";
            String host = id.substring(0, id.indexOf(family));
            host = host.isEmpty() ? "stone" : host.substring(0, host.length() - 1);
            final String material = host;
            result.put(
                id,
                BLOCKS.register(id, () ->
                    new com.jvprz.spectrobesreforged.common.content.block.ElementalMineralOreBlock(
                        family,
                        material,
                        BlockBehaviour.Properties.of()
                            .strength(material.equals("deepslate") ? 3f : material.equals("frozen") ? 2.5f : 1.5f, 6f)
                            .sound(
                                material.equals("frozen")
                                    ? SoundType.GLASS
                                    : material.equals("muddy")
                                      ? SoundType.MUD
                                      : material.equals("deepslate")
                                        ? SoundType.DEEPSLATE
                                        : SoundType.STONE
                            )
                            .requiresCorrectToolForDrops()
                    )
                )
            );
        }
        return java.util.Collections.unmodifiableMap(result);
    }

    public static final java.util.Map<String, DeferredBlock<Block>> ENVIRONMENTAL_ORES = environmentalOres();

    private static java.util.Map<String, DeferredBlock<Block>> environmentalOres() {
        var entries = new java.util.LinkedHashMap<String, DeferredBlock<Block>>();
        for (var deposit : com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationDeposits.all()) {
            entries.put(
                deposit.id(),
                BLOCKS.register(deposit.id(), () -> {
                    var properties = BlockBehaviour.Properties.of()
                        .strength(deposit.terrain() == 2 ? 2.5F : 1.5F, 6F)
                        .sound(
                            deposit.terrain() == 2
                                ? SoundType.GLASS
                                : deposit.terrain() == 5
                                  ? SoundType.MUD
                                  : SoundType.STONE
                        )
                        .requiresCorrectToolForDrops();
                    return deposit.fossil()
                        ? new FossilOreBlock(
                              SpectrobeType.valueOf(deposit.element().toUpperCase(java.util.Locale.ROOT)),
                              properties
                          )
                        : new MineralOreBlock(
                              MineralTier.valueOf(deposit.grade().toUpperCase(java.util.Locale.ROOT)),
                              properties
                          );
                })
            );
        }
        return java.util.Collections.unmodifiableMap(entries);
    }

    public static void register(IEventBus modEventBus) {
        com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationDeposits.RETIRED_BLOCKS.forEach((from, to) ->
            BLOCKS.addAlias(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, from),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, to)
            )
        );
        BLOCKS.register(modEventBus);
    }
}
