package com.jvprz.spectrobesreforged.assets;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The mod's resources come from two folders: hand-made ones in src/main/resources and generated ones
 * in src/generated/resources, read here as one. Every reference must point at a file that exists in
 * either, every block must have its item model and loot table, and every item must have an English name.
 *
 * <p>Only the mod's own namespace is checked; references to vanilla assets are left to the game.
 */
class AssetIntegrityTest {

    private static final String MOD = "spectrobesreforged";
    private static final List<Path> ROOTS = List.of(Path.of("src/main/resources"), Path.of("src/generated/resources"));
    private static final String ASSETS = "assets/" + MOD + "/";
    private static final String DATA = "data/" + MOD + "/";

    private static boolean exists(String path) {
        return ROOTS.stream().anyMatch(root -> Files.exists(root.resolve(path)));
    }

    /** Every JSON file under a folder of either root, by its name inside that folder. */
    private static Map<String, Path> json(String dir) throws IOException {
        var found = new TreeMap<String, Path>();
        for (var root : ROOTS) {
            var base = root.resolve(dir);
            if (!Files.isDirectory(base)) continue;
            try (Stream<Path> files = Files.walk(base)) {
                for (var file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                    String relative = base.relativize(file).toString().replace('\\', '/');
                    var previous = found.put(relative.substring(0, relative.length() - ".json".length()), file);
                    if (previous != null) throw new AssertionError("In both folders: " + dir + relative);
                }
            }
        }
        return found;
    }

    private static JsonObject read(Path file) {
        try {
            return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            throw new AssertionError("Unreadable JSON: " + file, e);
        }
    }

    /** The path of a {@code spectrobesreforged:} reference, or {@code null} for other namespaces. */
    private static String own(String reference) {
        // Unqualified references mean minecraft, which is not checked here.
        return reference.startsWith(MOD + ":") ? reference.substring(MOD.length() + 1) : null;
    }

    @Test
    void theChecksReallySeeTheResources() throws IOException {
        // Guards against a wrong path silently turning every other check into a no-op.
        assertTrue(json(ASSETS + "blockstates").size() >= 50);
        assertTrue(json(ASSETS + "models/item").size() >= 200);
        assertTrue(json(DATA + "loot_table/blocks").size() >= 50);
        assertTrue(json(DATA + "recipe").size() >= 30);
    }

    private static void collectModels(JsonElement variant, Set<String> out) {
        if (variant.isJsonArray()) variant.getAsJsonArray().forEach(v -> collectModels(v, out));
        else if (variant.isJsonObject() && variant.getAsJsonObject().has("model"))
            out.add(variant.getAsJsonObject().get("model").getAsString());
    }

    @Test
    void blockstatesModelsAndTexturesReferenceExistingFiles() throws IOException {
        var missing = new ArrayList<String>();
        for (var entry : json(ASSETS + "blockstates").entrySet()) {
            var state = read(entry.getValue());
            var models = new TreeSet<String>();
            if (state.has("variants")) state.getAsJsonObject("variants").entrySet().forEach(e -> collectModels(e.getValue(), models));
            if (state.has("multipart")) for (var part : state.getAsJsonArray("multipart"))
                collectModels(part.getAsJsonObject().get("apply"), models);
            for (var model : models) {
                String path = own(model);
                if (path != null && !exists(ASSETS + "models/" + path + ".json"))
                    missing.add("blockstate " + entry.getKey() + " -> model " + model);
            }
        }
        for (var entry : json(ASSETS + "models").entrySet()) {
            var model = read(entry.getValue());
            String label = "model " + entry.getKey();
            if (model.has("parent")) {
                String parent = own(model.get("parent").getAsString());
                if (parent != null && !exists(ASSETS + "models/" + parent + ".json"))
                    missing.add(label + " -> parent " + model.get("parent").getAsString());
            }
            if (model.has("textures")) for (var texture : model.getAsJsonObject("textures").entrySet()) {
                String value = texture.getValue().getAsString();
                if (value.startsWith("#")) continue;
                String path = own(value);
                if (path != null && !exists(ASSETS + "textures/" + path + ".png"))
                    missing.add(label + " -> texture " + value);
            }
        }
        assertTrue(missing.isEmpty(), "Broken references:\n" + String.join("\n", missing));
    }

    @Test
    void everyBlockHasAnItemModelAndALootTable() throws IOException {
        var missing = new ArrayList<String>();
        for (String block : json(ASSETS + "blockstates").keySet()) {
            if (!exists(ASSETS + "models/item/" + block + ".json")) missing.add(block + ": item model");
            if (!exists(DATA + "loot_table/blocks/" + block + ".json")) missing.add(block + ": loot table");
        }
        for (String block : json(DATA + "loot_table/blocks").keySet()) {
            if (!exists(ASSETS + "blockstates/" + block + ".json")) missing.add(block + ": loot table without a block");
        }
        assertTrue(missing.isEmpty(), "Missing block assets:\n" + String.join("\n", missing));
    }

    @Test
    void everyItemHasAnEnglishName() throws IOException {
        var lang = read(Path.of("src/main/resources", ASSETS, "lang/en_us.json"));
        var missing = new ArrayList<String>();
        for (String item : json(ASSETS + "models/item").keySet()) {
            if (!lang.has("item." + MOD + "." + item) && !lang.has("block." + MOD + "." + item)) missing.add(item);
        }
        assertTrue(missing.isEmpty(), "Items without an en_us name:\n" + String.join("\n", missing));
    }

    /** Collects every {@code "item"}/{@code "name"}/{@code "id"} string that names one of the mod's items. */
    private static void collectItemReferences(JsonElement element, Set<String> out) {
        if (element.isJsonArray()) element.getAsJsonArray().forEach(e -> collectItemReferences(e, out));
        if (!element.isJsonObject()) return;
        var object = element.getAsJsonObject();
        for (var key : List.of("item", "name", "id")) {
            if (object.has(key) && object.get(key).isJsonPrimitive()) {
                String value = object.get(key).getAsString();
                if (value.startsWith(MOD + ":")) out.add(value.substring(MOD.length() + 1));
            }
        }
        object.entrySet().forEach(e -> collectItemReferences(e.getValue(), out));
    }

    @Test
    void lootTablesAndRecipesOnlyReferenceItemsThatExist() throws IOException {
        var missing = new ArrayList<String>();
        for (var dir : List.of(DATA + "loot_table", DATA + "recipe")) {
            for (var entry : json(dir).entrySet()) {
                var references = new TreeSet<String>();
                collectItemReferences(read(entry.getValue()), references);
                for (var item : references) {
                    if (!exists(ASSETS + "models/item/" + item + ".json"))
                        missing.add(dir + "/" + entry.getKey() + " -> " + MOD + ":" + item);
                }
            }
        }
        assertTrue(missing.isEmpty(), "Unknown items referenced:\n" + String.join("\n", missing));
    }
}
