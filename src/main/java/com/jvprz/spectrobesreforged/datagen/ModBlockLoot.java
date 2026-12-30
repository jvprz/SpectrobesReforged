package com.jvprz.spectrobesreforged.datagen;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.ElementalMineralOreBlock;
import com.jvprz.spectrobesreforged.common.content.block.FossilOreBlock;
import com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock;
import com.jvprz.spectrobesreforged.common.content.block.MineralOreBlock;
import com.jvprz.spectrobesreforged.common.content.item.data.ExcavationSite;
import com.jvprz.spectrobesreforged.common.content.item.data.Specimen;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationDeposits;
import com.jvprz.spectrobesreforged.common.registry.ModBlocks;
import com.jvprz.spectrobesreforged.common.registry.ModComponents;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Locale;
import java.util.Set;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.CopyBlockState;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;

/**
 * Block loot. Ores drop themselves with Silk Touch; otherwise a raw fossil or mineral that already
 * knows its species or grade and, where the rock is known, its excavation site.
 */
final class ModBlockLoot extends BlockLootSubProvider {

    /** Elemental ore grades 0-3, from plain to best. */
    private static final String[] GRADES = { "c", "b", "a", "a_plus" };

    ModBlockLoot(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream().map(Holder::value).map(Block.class::cast).toList();
    }

    @Override
    protected void generate() {
        ModBlocks.PRISM_CUBES.values().forEach(cube -> dropSelf(cube.get()));
        dropSelf(ModBlocks.EXCAVATION_TABLE.get());
        dropSelf(ModBlocks.HEALING_POD.get());
        // Only the foot drops the incubator, so breaking both halves gives one back.
        ModBlocks.INCUBATORS.values().forEach(incubator -> add(
            incubator.get(),
            LootTable.lootTable().withPool(
                LootPool.lootPool()
                    .add(LootItem.lootTableItem(incubator.get()))
                    .when(
                        LootItemBlockStatePropertyCondition.hasBlockStateProperties(incubator.get())
                            .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(IncubatorBlock.PART, BedPart.FOOT))
                    )
            )
        ));
        ModBlockStates.ores().forEach(ore -> {
            Block block = ore.get();
            switch (block) {
                case ElementalMineralOreBlock elemental -> elementalOre(elemental);
                case FossilOreBlock fossil -> fossilOre(fossil);
                case MineralOreBlock mineral -> mineralOre(mineral);
                default -> throw new IllegalStateException("No loot rule for " + ore.getId());
            }
        });
    }

    /** Raw fossil of an even species pick for the ore's element. */
    private void fossilOre(FossilOreBlock ore) {
        String id = id(ore);
        var deposit = ExcavationDeposits.find(id);
        String raw = deposit.map(ExcavationDeposits.Deposit::rawId).orElse("raw_" + ore.type().key() + "_fossil");
        var site = deposit.map(d -> new ExcavationSite(d.terrain(), d.rock())).orElse(null);
        var pool = LootPool.lootPool();
        for (String species : ModItems.fossilSpecies(ore.type())) pool.add(raw(raw, new Specimen(species, ""), site));
        add(ore, silkTouchOr(ore, pool));
    }

    /** The graded mineral ores give Aurorium; breaking it settles the family from where it was dug. */
    private void mineralOre(MineralOreBlock ore) {
        String grade = ore.tier().name().toLowerCase(Locale.ROOT);
        add(ore, silkTouchOr(ore, LootPool.lootPool().add(raw("raw_aurorium_mineral", new Specimen("aurorium_" + grade, "aurorium"), null))));
    }

    /** Silk Touch keeps the grade on the block; otherwise each grade drops its own raw mineral. */
    private void elementalOre(ElementalMineralOreBlock ore) {
        var host = OreHosts.of(id(ore));
        var table = LootTable.lootTable().withPool(
            LootPool.lootPool()
                .when(hasSilkTouch())
                .when(ExplosionCondition.survivesExplosion())
                .add(LootItem.lootTableItem(ore).apply(CopyBlockState.copyState(ore).copy(ElementalMineralOreBlock.GRADE)))
        );
        for (int grade = 0; grade < GRADES.length; grade++) table.withPool(
            LootPool.lootPool()
                .when(doesNotHaveSilkTouch())
                .when(ExplosionCondition.survivesExplosion())
                .when(
                    LootItemBlockStatePropertyCondition.hasBlockStateProperties(ore)
                        .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(ElementalMineralOreBlock.GRADE, grade))
                )
                .add(raw(
                    host.rawPrefix + "raw_" + ore.family() + "_mineral",
                    new Specimen(ore.family() + "_" + GRADES[grade], ore.family()),
                    host.site
                ))
        );
        add(ore, table);
    }

    private LootTable.Builder silkTouchOr(Block ore, LootPool.Builder drops) {
        return LootTable.lootTable()
            .withPool(
                LootPool.lootPool()
                    .when(hasSilkTouch())
                    .when(ExplosionCondition.survivesExplosion())
                    .add(LootItem.lootTableItem(ore))
            )
            .withPool(drops.when(doesNotHaveSilkTouch()).when(ExplosionCondition.survivesExplosion()));
    }

    private static LootPoolSingletonContainer.Builder<?> raw(String item, Specimen specimen, ExcavationSite site) {
        var patch = DataComponentPatch.builder().set(ModComponents.SPECIMEN.get(), specimen);
        if (site != null) patch.set(ModComponents.EXCAVATION_SITE.get(), site);
        return LootItem.lootTableItem(item(item)).apply(setComponents(patch.build()));
    }

    /** One set_components function for several components; vanilla's builder only takes one. */
    private static LootItemFunction.Builder setComponents(DataComponentPatch patch) {
        var json = new JsonObject();
        json.add("components", DataComponentPatch.CODEC.encodeStart(JsonOps.INSTANCE, patch).getOrThrow());
        var function = SetComponentsFunction.CODEC.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
        return () -> function;
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, id))
            .orElseThrow(() -> new IllegalStateException("Missing raw item " + id));
    }

    private static String id(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath();
    }
}
