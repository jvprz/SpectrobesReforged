package com.jvprz.spectrobesreforged.common.content.entity.krawl;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PetrovaSlamTest {
    @Test
    void waveExpandsOnlyInFrontAndNearGround() {
        assertTrue(PetrovaSlam.inside(1, 1, 0, 0));
        assertFalse(PetrovaSlam.inside(3, 3, 0, 0));
        assertTrue(PetrovaSlam.inside(3, 3, 0, 3));
        assertFalse(PetrovaSlam.inside(3.5, 3.5, 0, 3));
        assertFalse(PetrovaSlam.inside(1, -1, 0, 3));
        assertFalse(PetrovaSlam.inside(1, 0, 0, 3));
        assertFalse(PetrovaSlam.inside(1, 1, 1, 3));
    }
}
