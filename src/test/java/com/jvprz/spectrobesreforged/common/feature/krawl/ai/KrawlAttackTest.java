package com.jvprz.spectrobesreforged.common.feature.krawl.ai;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class KrawlAttackTest {

    private static final Path KRAWL = Path.of("src/main/resources/data/spectrobesreforged/entity/krawl");

    @Test
    void everyKrawlNamesAKnownAttackStyle() throws Exception {
        try (var files = Files.list(KRAWL)) {
            for (var file : files.filter(f -> f.toString().endsWith(".json")).toList()) {
                var type = JsonParser.parseString(Files.readString(file)).getAsJsonObject()
                    .getAsJsonObject("ai").get("type").getAsString();
                // A typo would silently fall back to melee, so the data must use an exact style name.
                assertDoesNotThrow(() -> KrawlAttack.valueOf(type.toUpperCase(Locale.ROOT)), file.getFileName() + ": " + type);
            }
        }
    }

    @Test
    void rangedStylesKeepTheirDistanceAndMeleeStylesCloseIn() {
        for (var style : KrawlAttack.values()) {
            assertTrue(style.retreatDistance < Math.max(style.attackDistance, 0.1), style + " backs away inside its own range");
        }
        assertTrue(KrawlAttack.MELEE.melee() && KrawlAttack.SLAM.melee() && KrawlAttack.COMBO.melee());
        assertFalse(KrawlAttack.RANGED.melee() || KrawlAttack.BOMBER.melee() || KrawlAttack.SPORES.melee());
        assertEquals(KrawlAttack.MELEE, KrawlAttack.of("unknown"));
        assertEquals(KrawlAttack.BOMBER, KrawlAttack.of("bomber"));
    }
}
