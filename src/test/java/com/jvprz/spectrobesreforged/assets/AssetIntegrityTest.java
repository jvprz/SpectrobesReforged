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
 * The mod's models, blockstates and loot tables are written by hand. These checks give the safety a
 * data generator would: every reference inside them must point at a file that exists, every block
 * must have its item model and loot table, and every item must have an English name.
 *
 * <p>Only the mod's own namespace is checked; references to vanilla assets are left to the game.
 */
class AssetIntegrityTest {

    private static final String MOD = "spectrobesreforged";
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path ASSETS = RESOURCES.resolve("assets/" + MOD);
    private static final Path DATA = RESOURCES.resolve("data/" + MOD);

    private static JsonObject read(Path file) {
        try {
            return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            throw new AssertionError("Unreadable JSON: " + file, e);
        }
    }

    private static List<Path> json(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> files = Files.walk(dir)) {
            return files.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
    }

    private static String name(Path dir, Path file) {
        String relative = dir.relativize(file).toString().replace('\\', '/');
        return relative.substring(0, relative.length() - ".json".length());
    }

    /** The path of a {@code spectrobesreforged:} reference, or {@code null} for other namespaces. */
    private static String own(String reference) {
        // Unqualified references mean minecraft, which is not checked here.
        return reference.startsWith(MOD + ":") ? reference.substring(MOD.length() + 1) : null;
    }

    @Test
    void theChecksReallySeeTheResources() throws IOException {
        // Guards against a wrong path silently turning every other check into a no-op.
        assertTrue(json(ASSETS.resolve("blockstates")).size() >= 50);
        assertTrue(json(ASSETS.resolve("models/item")).size() >= 200);
        assertTrue(json(DATA.resolve("loot_table/blocks")).size() >= 50);
        assertTrue(json(DATA.resolve("recipe")).size() >= 30);
    }

    private static void collectModels(JsonElement variant, Set<String> out) {
        if (variant.isJsonArray()) variant.getAsJsonArray().forEach(v -> collectModels(v, out));
        else if (variant.isJsonObject() && variant.getAsJsonObject().has("model"))
            out.add(variant.getAsJsonObject().get("model").getAsString());
    }

    @Test
    void blockstatesModelsAndTexturesReferenceExistingFiles() throws IOException {
        var missing = new ArrayList<String>();
        for (var file : json(ASSETS.resolve("blockstates"))) {
            var state = read(file);
            var models = new TreeSet<String>();
            if (state.has("variants")) state.getAsJsonObject("variants").entrySet().forEach(e -> collectModels(e.getValue(), models));
            if (state.has("multipart")) for (var part : state.getAsJsonArray("multipart"))
                collectModels(part.getAsJsonObject().get("apply"), models);
            for (var model : models) {
                String path = own(model);
                if (path != null && !Files.exists(ASSETS.resolve("models/" + path + ".json")))
                    missing.add("blockstate " + name(ASSETS.resolve("blockstates"), file) + " -> model " + model);
            }
        }
        for (var file : json(ASSETS.resolve("models"))) {
            var model = read(file);
            String label = "model " + name(ASSETS.resolve("models"), file);
            if (model.has("parent")) {
                String parent = own(model.get("parent").getAsString());
                if (parent != null && !Files.exists(ASSETS.resolve("models/" + parent + ".json")))
                    missing.add(label + " -> parent " + model.get("parent").getAsString());
            }
            if (model.has("textures")) for (var texture : model.getAsJsonObject("textures").entrySet()) {
                String value = texture.getValue().getAsString();
                if (value.startsWith("#")) continue;
                String path = own(value);
                if (path != null && !Files.exists(ASSETS.resolve("textures/" + path + ".png")))
                    missing.add(label + " -> texture " + value);
            }
        }
        assertTrue(missing.isEmpty(), "Broken references:\n" + String.join("\n", missing));
    }

    @Test
    void everyBlockHasAnItemModelAndALootTable() throws IOException {
        var missing = new ArrayList<String>();
        for (var file : json(ASSETS.resolve("blockstates"))) {
            String block = name(ASSETS.resolve("blockstates"), file);
            if (!Files.exists(ASSETS.resolve("models/item/" + block + ".json"))) missing.add(block + ": item model");
            if (!Files.exists(DATA.resolve("loot_table/blocks/" + block + ".json"))) missing.add(block + ": loot table");
        }
        for (var file : json(DATA.resolve("loot_table/blocks"))) {
            String block = name(DATA.resolve("loot_table/blocks"), file);
            if (!Files.exists(ASSETS.resolve("blockstates/" + block + ".json"))) missing.add(block + ": loot table without a block");
        }
        assertTrue(missing.isEmpty(), "Missing block assets:\n" + String.join("\n", missing));
    }

    @Test
    void everyItemHasAnEnglishName() throws IOException {
        var lang = read(ASSETS.resolve("lang/en_us.json"));
        var missing = new ArrayList<String>();
        for (var file : json(ASSETS.resolve("models/item"))) {
            String item = name(ASSETS.resolve("models/item"), file);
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
        for (var dir : List.of(DATA.resolve("loot_table"), DATA.resolve("recipe"))) {
            for (var file : json(dir)) {
                var references = new TreeSet<String>();
                collectItemReferences(read(file), references);
                for (var item : references) {
                    if (!Files.exists(ASSETS.resolve("models/item/" + item + ".json")))
                        missing.add(RESOURCES.relativize(file).toString().replace('\\', '/') + " -> " + MOD + ":" + item);
                }
            }
        }
        assertTrue(missing.isEmpty(), "Unknown items referenced:\n" + String.join("\n", missing));
    }
}
