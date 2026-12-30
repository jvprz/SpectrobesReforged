package com.jvprz.spectrobesreforged.client.ui;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class HealthBarTest {

    @Test
    void percentOnlyReadsZeroWhenFainted() {
        assertEquals(1, HealthBar.percent(1, 1000));
        assertEquals(100, HealthBar.percent(120, 120));
        assertEquals(0, HealthBar.percent(0, 120));
        assertEquals(0, HealthBar.percent(5, 0));
    }

    @Test
    void barStaysInsideItsWidth() {
        assertEquals(11, HealthBar.pixels(60, 120, 22));
        assertEquals(0, HealthBar.pixels(-5, 120, 22));
        assertEquals(22, HealthBar.pixels(500, 120, 22));
        assertEquals(.5f, HealthBar.fraction(60, 120));
    }
}
