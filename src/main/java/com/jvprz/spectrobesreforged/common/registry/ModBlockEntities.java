package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.entity.IncubatorBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {

    private ModBlockEntities() {}

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(
        Registries.BLOCK_ENTITY_TYPE,
        SpectrobesReforged.MODID
    );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IncubatorBlockEntity>> INCUBATOR =
        BLOCK_ENTITIES.register("incubator", () ->
            BlockEntityType.Builder.of(IncubatorBlockEntity::new, ModBlocks.INCUBATORS.values().stream()
                .map(block -> block.get()).toArray(net.minecraft.world.level.block.Block[]::new)).build(null)
        );

    public static final DeferredHolder<
        BlockEntityType<?>,
        BlockEntityType<com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity>
    > EXCAVATION_TABLE = BLOCK_ENTITIES.register("excavation_table", () ->
        BlockEntityType.Builder.of(
            com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity::new,
            ModBlocks.EXCAVATION_TABLE.get()
        ).build(null)
    );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.jvprz.spectrobesreforged.common.content.block.entity.PrismCubeBlockEntity>> PRISM_CUBE =
        BLOCK_ENTITIES.register("prism_cube", () -> BlockEntityType.Builder.of(
            com.jvprz.spectrobesreforged.common.content.block.entity.PrismCubeBlockEntity::new,
            ModBlocks.PRISM_CUBES.values().stream().map(net.neoforged.neoforge.registries.DeferredBlock::get)
                .toArray(net.minecraft.world.level.block.Block[]::new)
        ).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.jvprz.spectrobesreforged.common.content.block.entity.HealingPodBlockEntity>> HEALING_POD =
        BLOCK_ENTITIES.register("healing_pod", () -> BlockEntityType.Builder.of(
            com.jvprz.spectrobesreforged.common.content.block.entity.HealingPodBlockEntity::new,
            ModBlocks.HEALING_POD.get()
        ).build(null));

    public static void register(IEventBus bus) {
        BLOCK_ENTITIES.register(bus);
    }
}
