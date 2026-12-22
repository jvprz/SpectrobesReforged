package com.jvprz.spectrobesreforged.common.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Every item and block the mod registers must ship its hand-written assets. The unit test
 * {@code AssetIntegrityTest} checks the files against each other; this checks them against the
 * real registries, which only exist once the game has loaded.
 */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class AssetCoverageTests {

    private static boolean resource(String path) {
        return AssetCoverageTests.class.getResource("/assets/" + SpectrobesReforged.MODID + "/" + path) != null;
    }

    private static JsonObject english() {
        try (var stream = AssetCoverageTests.class.getResourceAsStream("/assets/" + SpectrobesReforged.MODID + "/lang/en_us.json")) {
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new IllegalStateException("en_us.json is missing or invalid", e);
        }
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void everyRegisteredItemAndBlockHasItsAssets(GameTestHelper helper) {
        var missing = new ArrayList<String>();
        var english = english();
        int items = 0, blocks = 0;
        for (var item : BuiltInRegistries.ITEM) {
            var id = BuiltInRegistries.ITEM.getKey(item);
            if (!id.getNamespace().equals(SpectrobesReforged.MODID)) continue;
            items++;
            if (!resource("models/item/" + id.getPath() + ".json")) missing.add(id + ": item model");
            if (!english.has(item.getDescriptionId())) missing.add(id + ": en_us name " + item.getDescriptionId());
        }
        var loot = helper.getLevel().getServer().reloadableRegistries();
        for (var block : BuiltInRegistries.BLOCK) {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals(SpectrobesReforged.MODID)) continue;
            blocks++;
            if (!resource("blockstates/" + id.getPath() + ".json")) missing.add(id + ": blockstate");
            var table = block.getLootTable();
            if (table != null && loot.getLootTable(table) == LootTable.EMPTY) missing.add(id + ": loot table");
        }
        helper.assertTrue(items >= 200 && blocks >= 50, "Registries look empty: " + items + " items, " + blocks + " blocks");
        helper.assertTrue(missing.isEmpty(), "Registered content without assets: " + String.join(", ", missing));
        helper.succeed();
    }
}
