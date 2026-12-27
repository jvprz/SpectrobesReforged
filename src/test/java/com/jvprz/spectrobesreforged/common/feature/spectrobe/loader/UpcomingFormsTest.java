package com.jvprz.spectrobesreforged.common.feature.spectrobe.loader;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.UpcomingForms;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The Adult and Evolved forms are defined, chained to their children, and never playable. */
class UpcomingFormsTest {

    private static final Path DATA = Path.of("src/main/resources/data/spectrobesreforged/entity");

    private static Map<String, JsonObject> files(String folder) throws Exception {
        var result = new HashMap<String, JsonObject>();
        try (var list = Files.list(DATA.resolve(folder))) {
            for (var p : list.filter(p -> p.toString().endsWith(".json")).toList()) {
                var json = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
                assertEquals(p.getFileName().toString().replace(".json", ""), json.get("key").getAsString(), p.toString());
                result.put(json.get("key").getAsString(), json);
            }
        }
        return result;
    }

    private static void load(Map<String, JsonObject> children, Map<String, JsonObject> forms) {
        var species = new HashMap<ResourceLocation, JsonElement>();
        children.forEach((k, v) -> species.put(ResourceLocation.fromNamespaceAndPath("spectrobesreforged", k), v));
        new SpectrobeSpeciesLoader().apply(species, null, null);
        var upcoming = new HashMap<ResourceLocation, JsonElement>();
        forms.forEach((k, v) -> upcoming.put(ResourceLocation.fromNamespaceAndPath("spectrobesreforged", k), v));
        new UpcomingFormsLoader().apply(upcoming, null, null);
    }

    @AfterEach
    void reset() {
        SpectrobeSpeciesRegistry.clear();
        UpcomingForms.clear();
    }

    @Test
    void everyChildHasItsAdultDefinedRightAfterItInTheSameProperty() throws Exception {
        var children = files("spectrobe");
        var forms = files("spectrobe_upcoming");
        for (var child : children.values()) {
            if (!"child".equals(child.get("stage").getAsString())) continue;
            String adultKey = child.getAsJsonObject("evolution").get("to").getAsString();
            var adult = forms.getOrDefault(adultKey, children.get(adultKey));
            assertNotNull(adult, child.get("key") + " evolves into " + adultKey + ", which has no file");
            assertEquals("adult", adult.get("stage").getAsString(), adultKey);
            assertEquals(child.get("id").getAsInt() + 1, adult.get("id").getAsInt(), adultKey);
            assertEquals(child.get("type").getAsString(), adult.get("type").getAsString(), adultKey);
        }
    }

    @Test
    void completeAdultsLeadToAnEvolvedFormThatEndsTheLine() throws Exception {
        var forms = files("spectrobe_upcoming");
        files("spectrobe").forEach((key, form) -> {
            if ("adult".equals(form.get("stage").getAsString())) forms.put(key, form);
        });
        int complete = 0;
        for (var adult : forms.values()) {
            if (!"adult".equals(adult.get("stage").getAsString())) continue;
            String evolvedKey = adult.getAsJsonObject("evolution").get("to").getAsString();
            var evolved = forms.get(evolvedKey);
            assertNotNull(evolved, adult.get("key") + " evolves into " + evolvedKey + ", which has no file");
            assertEquals("evolved", evolved.get("stage").getAsString());
            assertEquals(adult.get("id").getAsInt() + 1, evolved.get("id").getAsInt(), evolvedKey);
            assertEquals(adult.get("type").getAsString(), evolved.get("type").getAsString(), evolvedKey);
            assertEquals("", evolved.getAsJsonObject("evolution").get("to").getAsString(), evolvedKey + " is a final form");
            // Stats come later for some lines; those files say so instead of carrying made-up numbers.
            if (adult.has("data_status")) {
                assertFalse(adult.has("stats") || evolved.has("stats"), evolvedKey + " is marked pending but has stats");
                continue;
            }
            if (evolved.has("data_status")) {
                assertFalse(evolved.has("stats"));
                continue;
            }
            complete++;
            assertTrue(evolved.getAsJsonObject("stats").getAsJsonObject("hp").get("max").getAsInt() > 0);
        }
        assertEquals(22, forms.size() / 2, "Every line has an Adult and an Evolved form");
        assertTrue(complete >= 11, "At least the lines filled in so far have stats: " + complete);
    }

    @Test
    void theyLoadApartFromThePlayableSpeciesAndGiveTheIndexItsLines() throws Exception {
        var children = files("spectrobe");
        var forms = files("spectrobe_upcoming");
        for (var key : forms.keySet()) assertFalse(children.containsKey(key), key + " is both playable and upcoming");
        load(children, forms);

        assertEquals(children.size(), SpectrobeSpeciesRegistry.all().size(), "Upcoming forms are not playable species");
        assertEquals(forms.size(), UpcomingForms.all().size());
        for (var key : forms.keySet()) assertNull(SpectrobeSpeciesRegistry.getByKey(key), key + " must not be spawnable");
        for (var form : UpcomingForms.all()) assertNotEquals(SpectrobeStage.CHILD, form.stage());

        var komainu = UpcomingForms.lineOf(SpectrobeSpeciesRegistry.getByKey("komainu"));
        assertEquals(new UpcomingForms.Line("komanoto", "komadoros"), komainu);
        assertEquals(new UpcomingForms.Line("spikan", "spikanor"), UpcomingForms.lineOf(SpectrobeSpeciesRegistry.getByKey("spiko")));
        for (var child : SpectrobeSpeciesRegistry.all()) if (child.initialStage() == SpectrobeStage.CHILD) assertFalse(UpcomingForms.lineOf(child).adult().isEmpty(), child.key());
    }
}
