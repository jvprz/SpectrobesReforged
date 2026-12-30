package com.jvprz.spectrobesreforged.datagen;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.HealingPodBlock;
import com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock;
import com.jvprz.spectrobesreforged.common.registry.ModBlocks;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Block states and the repetitive block models. Models with their own shape (Prism cube, incubator,
 * healing pod, excavation table) stay hand-made in src/main/resources and are only referenced here.
 */
final class ModBlockStates extends BlockStateProvider {

    /** Ore textures whose file name differs from the block id. */
    private static final Map<String, String> TEXTURES = Map.of(
        "frozen_flash_fossil_ore", "blue_ice_fossil_ore",
        "muddy_aurora_fossil_ore", "mud_fosil_ore",
        "sandy_corona_fossil_ore", "sandstone_fosil_ore",
        "red_sandy_corona_fossil_ore", "red_sandstone_fosil_ore"
    );

    /** Prism cube poses 0-15 turn in 22.5 degree steps; 16-19 hang on a wall. */
    private static final String[] CUBE_STEPS = { "cubo_prisma", "cubo_prisma_22", "cubo_prisma_45", "cubo_prisma_67" };

    ModBlockStates(PackOutput output, ExistingFileHelper files) {
        super(output, SpectrobesReforged.MODID, files);
    }

    @Override
    protected void registerStatesAndModels() {
        ores().forEach(this::ore);
        ModBlocks.PRISM_CUBES.values().forEach(cube -> prismCube(cube.get()));
        ModBlocks.INCUBATORS.values().forEach(incubator -> incubator(incubator.get()));
        horizontalBlock(ModBlocks.EXCAVATION_TABLE.get(), existing("excavation_table"));
        getVariantBuilder(ModBlocks.HEALING_POD.get()).forAllStates(state ->
            ConfiguredModel.builder()
                .modelFile(existing(state.getValue(HealingPodBlock.HEALING) ? "healing_pod_on" : "healing_pod"))
                .build()
        );
    }

    /** Every ore block: fossil, graded mineral, elemental mineral and environmental deposits. */
    static Stream<DeferredBlock<Block>> ores() {
        return Stream.of(
            Stream.of(
                ModBlocks.CORONA_FOSSIL_ORE, ModBlocks.AURORA_FOSSIL_ORE, ModBlocks.FLASH_FOSSIL_ORE,
                ModBlocks.DEEPSLATE_CORONA_FOSSIL_ORE, ModBlocks.DEEPSLATE_AURORA_FOSSIL_ORE,
                ModBlocks.DEEPSLATE_FLASH_FOSSIL_ORE,
                ModBlocks.C_MINERAL_ORE, ModBlocks.B_MINERAL_ORE, ModBlocks.A_MINERAL_ORE, ModBlocks.A_PLUS_MINERAL_ORE,
                ModBlocks.DEEPSLATE_C_MINERAL_ORE, ModBlocks.DEEPSLATE_B_MINERAL_ORE,
                ModBlocks.DEEPSLATE_A_MINERAL_ORE, ModBlocks.DEEPSLATE_A_PLUS_MINERAL_ORE
            ),
            ModBlocks.ELEMENTAL_MINERAL_ORES.values().stream(),
            ModBlocks.ENVIRONMENTAL_ORES.values().stream()
        ).flatMap(s -> s);
    }

    private void ore(DeferredBlock<Block> ore) {
        String id = ore.getId().getPath();
        var side = modLoc("block/" + TEXTURES.getOrDefault(id, id));
        String sandstone = OreHosts.of(id).sandstone();
        simpleBlock(
            ore.get(),
            sandstone == null
                ? models().cubeAll(id, side)
                : models().cubeBottomTop(
                      id,
                      side,
                      mcLoc("block/" + sandstone + "_bottom"),
                      mcLoc("block/" + sandstone + "_top")
                  )
        );
    }

    private void prismCube(Block cube) {
        var pose = (IntegerProperty) cube.getStateDefinition().getProperty("pose");
        getVariantBuilder(cube).forAllStates(state -> {
            int p = state.getValue(pose);
            boolean wall = p >= CUBE_STEPS.length * 4;
            return ConfiguredModel.builder()
                .modelFile(existing(wall ? "cubo_prisma_wall" : CUBE_STEPS[p % 4]))
                .rotationY(wall ? (p - 16) * 90 : (p + 1) / 4 % 4 * 90)
                .build();
        });
    }

    /** Each colour reuses the white incubator's four shapes with its own texture. */
    private void incubator(Block incubator) {
        String id = name(incubator);
        boolean white = id.equals("incubator");
        getVariantBuilder(incubator).forAllStates(state -> {
            String shape = "incubator_" + (state.getValue(IncubatorBlock.PART) == BedPart.HEAD ? "head" : "foot")
                + (state.getValue(IncubatorBlock.POWERED) ? "_on" : "");
            ModelFile model = white
                ? existing(shape)
                : models()
                      .withExistingParent(id + shape.substring("incubator".length()), modLoc("block/" + shape))
                      .texture("0", modLoc("block/" + id))
                      .texture("particle", modLoc("block/" + id));
            return ConfiguredModel.builder()
                .modelFile(model)
                .rotationY((int) state.getValue(IncubatorBlock.FACING).toYRot())
                .build();
        });
    }

    private ModelFile existing(String model) {
        return models().getExistingFile(modLoc("block/" + model));
    }

    private static String name(Block block) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block).getPath();
    }
}
