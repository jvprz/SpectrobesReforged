package com.jvprz.spectrobesreforged.common.feature.spectrobe.data;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class SpectrobeTypeTest {

    @Test
    void keysAndMineralsMatchTheirElement() {
        assertEquals(SpectrobeType.AURORA, SpectrobeType.byKey(" Aurora "));
        assertNull(SpectrobeType.byKey("void"));
        assertEquals(SpectrobeType.FLASH, SpectrobeType.byKey("void", SpectrobeType.FLASH));
        assertEquals(List.of("coronium", "aurorium", "flashium"), SpectrobeType.MINERALS);
        assertEquals(SpectrobeType.CORONA, SpectrobeType.ofMineral("red_sandy_coronium_ore", SpectrobeType.FLASH));
        assertEquals("tooltip.spectrobesreforged.type.flash", SpectrobeType.FLASH.translationKey());
        assertThrows(IllegalArgumentException.class, () -> SpectrobeType.fromString("void"));
    }
}
