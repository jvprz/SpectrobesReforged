package com.jvprz.spectrobesreforged.client.screen.prizmod;

import java.util.List;
import java.util.function.Predicate;

/**
 * The chapters of the Prizmod guide, following the wiki's gameplay loop. Each step is ticked from something the
 * game already records: one of the player's advancements, or (for the companion) the Prizmod itself. Texts live
 * under {@code gui.spectrobesreforged.guide.<chapter>.*} and {@code gui.spectrobesreforged.guide.step.<step>.*}.
 */
public final class GuideChapters {

    private GuideChapters() {}

    /** A step: {@code advancement} is a path under the mod's namespace, or {@code null} for the companion check. */
    public record Step(String key, String advancement, boolean optional) {}

    /** {@code wiki} is the guide page slug; {@code icons} are item ids shown as the chapter's illustration. */
    public record Chapter(String key, String wiki, List<String> icons, List<Step> steps) {}

    public static final List<Chapter> CHAPTERS = List.of(
        new Chapter("explore", "fossils", List.of("spectrobesreforged:corona_fossil_ore", "spectrobesreforged:raw_corona_fossil"), List.of(
            new Step("fossil", "first_fossil", false),
            new Step("scan", "scan", false))),
        new Chapter("excavate", "excavation", List.of("spectrobesreforged:raw_corona_fossil", "spectrobesreforged:excavation_table", "spectrobesreforged:komainu_fossil"), List.of(
            new Step("extract", "excavate", false),
            new Step("perfect", "excavation_perfect", true))),
        new Chapter("awaken", "awakening", List.of("spectrobesreforged:komainu_fossil", "spectrobesreforged:incubator"), List.of(
            new Step("incubator", "incubator", false),
            new Step("awaken", "awakened", false))),
        new Chapter("raise", "prizmod", List.of("spectrobesreforged:white_prizmod"), List.of(
            new Step("prizmod", "prizmod", false),
            new Step("companion", null, false))),
        new Chapter("train", "minerals", List.of("spectrobesreforged:coronium_b", "spectrobesreforged:aurorium_b", "spectrobesreforged:flashium_b"), List.of(
            new Step("feed", "feed", false),
            new Step("level", "spectrobe_level_10", false))),
        new Chapter("vortices", "vortices", List.of("minecraft:iron_sword"), List.of(
            new Step("vortex", "seal_vortex", false)))
    );

    public static boolean chapterDone(Chapter chapter, Predicate<Step> done) {
        return chapter.steps().stream().allMatch(step -> step.optional() || done.test(step));
    }

    /** The first chapter with a required step left, or the last one when everything is done. */
    public static int firstOpen(Predicate<Step> done) {
        for (int i = 0; i < CHAPTERS.size(); i++) if (!chapterDone(CHAPTERS.get(i), done)) return i;
        return CHAPTERS.size() - 1;
    }

    /** The first required step left in a chapter, or {@code null}. */
    public static Step nextStep(Chapter chapter, Predicate<Step> done) {
        return chapter.steps().stream().filter(step -> !step.optional() && !done.test(step)).findFirst().orElse(null);
    }

    public static int requiredSteps() {
        return (int) CHAPTERS.stream().flatMap(c -> c.steps().stream()).filter(s -> !s.optional()).count();
    }

    public static int requiredDone(Predicate<Step> done) {
        return (int) CHAPTERS.stream().flatMap(c -> c.steps().stream()).filter(s -> !s.optional() && done.test(s)).count();
    }

    /** The guide page in the wiki for the game's language, falling back to English. */
    public static String wikiUrl(String slug, String minecraftLanguage) {
        String folder = switch (minecraftLanguage) {
            case "es_es", "es_mx", "es_ar" -> "es/";
            case "fr_fr", "fr_ca" -> "fr/";
            case "de_de", "de_at", "de_ch" -> "de/";
            case "it_it" -> "it/";
            case "pt_br", "pt_pt" -> "pt-BR/";
            default -> "";
        };
        return "https://jvprz.github.io/SpectrobesReforged/" + folder + slug + ".html";
    }
}
