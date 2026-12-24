package com.jvprz.spectrobesreforged.client.screen.prizmod;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

class GuideChaptersTest {

    private static final Path RESOURCES = Path.of("src/main/resources");

    @Test
    void everyStepIsTickedByARealAdvancementOrTheCompanion() {
        for (var chapter : GuideChapters.CHAPTERS)
            for (var step : chapter.steps())
                if (step.advancement() != null)
                    assertTrue(Files.isRegularFile(RESOURCES.resolve("data/spectrobesreforged/advancement/" + step.advancement() + ".json")), step.key());
        assertEquals(10, GuideChapters.requiredSteps(), "Eleven steps, one of them optional");
    }

    @Test
    void everyTextExistsInAllSixLanguages() throws Exception {
        var keys = new HashSet<String>(List.of("button", "title", "progress", "back", "wiki", "optional", "next", "chapter_done"));
        for (var chapter : GuideChapters.CHAPTERS) {
            keys.add(chapter.key() + ".name");
            keys.add(chapter.key() + ".intro");
            for (var step : chapter.steps()) {
                keys.add("step." + step.key());
                keys.add("step." + step.key() + ".hint");
            }
        }
        for (var lang : List.of("en_us", "es_es", "fr_fr", "de_de", "it_it", "pt_br")) {
            JsonObject json = JsonParser.parseString(Files.readString(RESOURCES.resolve("assets/spectrobesreforged/lang/" + lang + ".json"))).getAsJsonObject();
            for (var key : keys) assertTrue(json.has("gui.spectrobesreforged.guide." + key), lang + " is missing " + key);
        }
    }

    @Test
    void theGuideOpensOnTheFirstUnfinishedChapterAndSkipsOptionalSteps() {
        // Nothing done: the first chapter, whose first step is next.
        assertEquals(0, GuideChapters.firstOpen(step -> false));
        // Explore done; Excavate only lacks its optional perfect medal, so it counts as finished.
        java.util.function.Predicate<GuideChapters.Step> done = step -> List.of("fossil", "scan", "extract").contains(step.key());
        assertEquals(2, GuideChapters.firstOpen(done));
        assertNull(GuideChapters.nextStep(GuideChapters.CHAPTERS.get(1), done));
        assertEquals("incubator", GuideChapters.nextStep(GuideChapters.CHAPTERS.get(2), done).key());
        assertEquals(3, GuideChapters.requiredDone(done));
        // Everything done: it stays on the last chapter.
        assertEquals(GuideChapters.CHAPTERS.size() - 1, GuideChapters.firstOpen(step -> true));
    }

    @Test
    void wikiLinksFollowTheGameLanguage() {
        assertEquals("https://jvprz.github.io/SpectrobesReforged/es/excavation.html", GuideChapters.wikiUrl("excavation", "es_es"));
        assertEquals("https://jvprz.github.io/SpectrobesReforged/pt-BR/fossils.html", GuideChapters.wikiUrl("fossils", "pt_br"));
        assertEquals("https://jvprz.github.io/SpectrobesReforged/vortices.html", GuideChapters.wikiUrl("vortices", "ja_jp"));
    }
}
