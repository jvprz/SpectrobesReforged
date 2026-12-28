package com.jvprz.spectrobesreforged.common.feature.battle;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BattleTest {

    @Test
    void eachElementBeatsOneAndLosesToAnother() {
        assertEquals(Battle.ADVANTAGE, Battle.typeMultiplier("CORONA", "AURORA"));
        assertEquals(Battle.ADVANTAGE, Battle.typeMultiplier("aurora", "flash"));
        assertEquals(Battle.ADVANTAGE, Battle.typeMultiplier("FLASH", "CORONA"));
        assertEquals(Battle.DISADVANTAGE, Battle.typeMultiplier("AURORA", "CORONA"));
        assertEquals(Battle.DISADVANTAGE, Battle.typeMultiplier("FLASH", "AURORA"));
        assertEquals(Battle.DISADVANTAGE, Battle.typeMultiplier("CORONA", "FLASH"));
        assertEquals(1F, Battle.typeMultiplier("FLASH", "FLASH"));
        assertEquals(1F, Battle.typeMultiplier("DARK", "CORONA"));
        assertEquals(1F, Battle.typeMultiplier("CORONA", "DARK"));
        assertEquals(1F, Battle.typeMultiplier(null, ""));
    }

    @Test
    void matchUpsNameTheElementBeatenAndTheOneThatBeatsIt() {
        assertEquals("aurora", Battle.strongAgainst("CORONA"));
        assertEquals("flash", Battle.weakAgainst("corona"));
        assertEquals("flash", Battle.strongAgainst("aurora"));
        assertEquals("corona", Battle.weakAgainst("aurora"));
        assertEquals("corona", Battle.strongAgainst("flash"));
        assertEquals("aurora", Battle.weakAgainst("flash"));
        assertEquals("", Battle.strongAgainst("dark"));
        assertEquals("", Battle.weakAgainst("unknown"));
        assertEquals("", Battle.weakAgainst(null));
    }

    @Test
    void damageIsPowerTimesAttackOverDefenseTimesMatchUp() {
        assertEquals(4F, Battle.damage(2F, 200, 100, "FLASH", "FLASH"), 1e-4);
        assertEquals(6F, Battle.damage(2F, 200, 100, "CORONA", "AURORA"), 1e-4);
        assertEquals(2.68F, Battle.damage(2F, 200, 100, "AURORA", "CORONA"), 1e-4);
        assertTrue(Battle.damage(1F, 0, 0, "", "") > 0, "Zero stats never divide by zero");
    }
}
