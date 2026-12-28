package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.progression.ChapterOne;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import com.jvprz.spectrobesreforged.common.registry.ModMineralLoot;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What Chapter 1 shows in the creative tabs and JEI, and the rare Chroma in meteorite crater chests. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class ChapterOneTests {

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void onlyObtainableItemsAreListed(GameTestHelper h) {
        h.assertFalse(ChapterOne.available(ModMineralLoot.EVOLVE.get("m").get()), "Evolve minerals wait for evolution");
        h.assertFalse(ChapterOne.available(ModItems.RUBY.get()), "Rare minerals have no source yet");
        h.assertTrue(ChapterOne.available(ModMineralLoot.LOOT.get("mystery_stone_gift").get()), "Mystery stones come from excavations");
        h.assertFalse(ChapterOne.available(ModMineralLoot.LOOT.get("cube_delta").get()), "Delta is dormant");
        h.assertTrue(ChapterOne.available(ModItems.CHROMA_1.get()), "Chroma is found in crater chests");
        h.assertTrue(ChapterOne.available(ModItems.EXCAVATION_TOOLS.get("giga").get()), "Advanced tools are sold by excavators");
        h.assertTrue(ChapterOne.available(ModMineralLoot.LOOT.get("cube_kappa").get()), "Chapter 1 cubes stay listed");
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void chromaIsARareCraterFind(GameTestHelper h) {
        var key = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "chests/meteor_crater"));
        var table = h.getLevel().getServer().reloadableRegistries().getLootTable(key);
        var chroma = java.util.Set.of(ModItems.CHROMA_0.get(), ModItems.CHROMA_1.get(), ModItems.CHROMA_2.get());
        int chests = 400, withChroma = 0;
        for (int i = 0; i < chests; i++) {
            var params = new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
            var items = table.getRandomItems(params);
            long found = items.stream().filter(s -> chroma.contains(s.getItem())).mapToInt(s -> s.getCount()).sum();
            h.assertTrue(found <= 1, "A crater chest holds at most one Chroma");
            if (found > 0) withChroma++;
        }
        // About one chest in ten: 40 expected out of 400.
        h.assertTrue(withChroma > 0 && withChroma < 100, "Chroma is rare but possible (" + withChroma + "/" + chests + ")");
        h.succeed();
    }
}
