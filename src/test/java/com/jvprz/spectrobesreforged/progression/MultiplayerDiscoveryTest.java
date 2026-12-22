package com.jvprz.spectrobesreforged.progression;
import static org.junit.jupiter.api.Assertions.*;
import com.jvprz.spectrobesreforged.common.feature.progression.MultiplayerDiscovery;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
class MultiplayerDiscoveryTest {
    @Test void lanWithoutAnotherPlayerDoesNotUnlockAndLeavingNeverRelocks() {
        var discovery=new MultiplayerDiscovery();
        assertFalse(discovery.observe(0));assertFalse(discovery.observe(1));assertTrue(discovery.observe(2));
        assertTrue(discovery.observe(1));assertTrue(discovery.observe(0));
    }
    @Test void worldSavePreservesTheLatchAcrossReloads() {
        var discovery=new MultiplayerDiscovery();discovery.observe(2);
        var loaded=MultiplayerDiscovery.load(discovery.save(new CompoundTag(),null),null);
        assertTrue(loaded.unlocked());assertTrue(loaded.observe(1));
        assertFalse(MultiplayerDiscovery.load(new CompoundTag(),null).unlocked());
    }
}
