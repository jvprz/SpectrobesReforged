package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.RawFossilItem;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import com.jvprz.spectrobesreforged.common.worldgen.FossilSitePreview;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Builds the ancient ruins and the meteorite crater on flat test ground and checks what a player would find. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class FossilSiteTests {

    /** Grass over stone, top at relative y 3, so sites have ground to dig into. */
    private static BlockPos ground(GameTestHelper h) {
        for (int x = 0; x < 24; x++) for (int z = 0; z < 24; z++) {
            for (int y = 0; y <= 2; y++) h.setBlock(x, y, z, Blocks.STONE);
            h.setBlock(x, 3, z, Blocks.GRASS_BLOCK);
            for (int y = 4; y <= 5; y++) h.setBlock(x, y, z, Blocks.AIR);
        }
        return h.absolutePos(new BlockPos(12, 4, 12));
    }

    /** Rolls the chest's loot table, which also proves the table loads. */
    private static java.util.List<net.minecraft.world.item.ItemStack> open(GameTestHelper h, BlockPos pos) {
        var chest = (ChestBlockEntity) h.getLevel().getBlockEntity(pos);
        chest.unpackLootTable(null);
        var items = new java.util.ArrayList<net.minecraft.world.item.ItemStack>();
        for (int i = 0; i < chest.getContainerSize(); i++) if (!chest.getItem(i).isEmpty()) items.add(chest.getItem(i));
        h.assertTrue(!items.isEmpty(), "The chest is not empty");
        return items;
    }

    private record Found(int chests, int fossils, java.util.Set<String> fossilKinds, int minerals, boolean lootTable) {}

    private static Found survey(GameTestHelper h, BlockPos center, int radius, int below, int above) {
        int chests = 0, fossils = 0, minerals = 0;
        boolean loot = true;
        var kinds = new java.util.TreeSet<String>();
        var level = h.getLevel();
        for (var pos : BlockPos.betweenClosed(center.offset(-radius, -below, -radius), center.offset(radius, above, radius))) {
            var state = level.getBlockState(pos);
            String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            if (state.is(Blocks.CHEST)) {
                chests++;
                loot &= level.getBlockEntity(pos) instanceof ChestBlockEntity chest && chest.getLootTable() != null;
            } else if (id.endsWith("_fossil_ore")) {
                fossils++;
                kinds.add(id.replace("deepslate_", "").replace("_fossil_ore", ""));
            } else if (id.endsWith("_mineral_ore")) minerals++;
        }
        return new Found(chests, fossils, kinds, minerals, loot);
    }

    @GameTest(template = "raid_arena", timeoutTicks = 40)
    public static void ancientRuinsHideAChestUnderTheAltarAndFossilsAround(GameTestHelper h) {
        var origin = ground(h);
        h.assertTrue(FossilSitePreview.ruins(h.getLevel(), origin, RandomSource.create(7), "corona"), "Flat dry ground takes the ruins");
        h.assertTrue(h.getLevel().getBlockState(origin.above()).is(Blocks.ORANGE_GLAZED_TERRACOTTA), "The altar carries the local symbol");
        var found = survey(h, origin, 5, 10, 7);
        h.assertTrue(found.chests() == 1 && found.lootTable(), "One buried chest with its loot table: " + found);
        h.assertTrue(h.getLevel().getBlockState(origin.below(4)).is(Blocks.CHEST), "The chest is under the altar");
        h.assertTrue(found.fossils() >= 3 && found.fossilKinds().equals(java.util.Set.of("corona")), "Local fossils around: " + found);
        for (var symbol : new net.minecraft.world.level.block.Block[] { Blocks.ORANGE_GLAZED_TERRACOTTA, Blocks.LIME_GLAZED_TERRACOTTA, Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA })
            h.assertTrue(
                BlockPos.betweenClosedStream(origin.offset(-4, 0, -4), origin.offset(4, 6, 4)).anyMatch(p -> h.getLevel().getBlockState(p).is(symbol)),
                "All three property symbols stand on the pillars"
            );
        var items = open(h, origin.below(4));
        h.assertTrue(items.stream().anyMatch(s -> s.is(ModItems.RAW_CORONA_FOSSIL.get())), "The ruins chest holds a Corona fossil: " + items);
        FossilSitePreview.dump(h.getLevel(), origin, 6, 6, 8, "ancient_ruins");
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 40)
    public static void meteorCratersHoldEveryPropertyAndAShipChest(GameTestHelper h) {
        var origin = ground(h);
        h.assertTrue(FossilSitePreview.crater(h.getLevel(), origin, RandomSource.create(11), 7), "Flat dry ground takes the crater");
        h.assertTrue(h.getLevel().getBlockState(origin.below()).isAir(), "The center is dug out");
        var found = survey(h, origin, 11, 8, 4);
        h.assertTrue(found.chests() == 1 && found.lootTable(), "One wreck chest with its loot table: " + found);
        h.assertTrue(found.fossilKinds().size() == 3, "Fossils of all three properties in the walls: " + found);
        h.assertTrue(found.minerals() >= 3, "Good mineral ores in the walls: " + found);
        h.assertTrue(
            BlockPos.betweenClosedStream(origin.offset(-2, -6, -2), origin.offset(2, 0, 2)).anyMatch(p -> h.getLevel().getBlockState(p).is(Blocks.CRYING_OBSIDIAN)),
            "A meteorite core sits in the middle"
        );
        var chest = BlockPos.betweenClosedStream(origin.offset(-11, -8, -11), origin.offset(11, 4, 11))
            .filter(p -> h.getLevel().getBlockState(p).is(Blocks.CHEST)).findFirst().orElseThrow().immutable();
        var items = open(h, chest);
        h.assertTrue(items.stream().anyMatch(s -> s.getItem() instanceof RawFossilItem), "The wreck chest holds a fossil: " + items);
        FossilSitePreview.dump(h.getLevel(), origin, 11, 7, 5, "meteor_crater");
        h.succeed();
    }
}
