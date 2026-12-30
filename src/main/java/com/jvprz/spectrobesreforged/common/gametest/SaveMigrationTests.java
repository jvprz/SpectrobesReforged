package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity;
import com.jvprz.spectrobesreforged.common.content.item.data.ItemData;
import com.jvprz.spectrobesreforged.common.feature.krawl.KrawlRegistry;
import com.jvprz.spectrobesreforged.common.feature.krawl.factory.KrawlFactory;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.PlayerState;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.registry.ModComponents;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Worlds saved by older versions keep their data: loose keys move to components, fields and attachments. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class SaveMigrationTests {

    @GameTest(template = "raid_arena")
    public static void oldItemDataIsReadAndConvertedOnWrite(GameTestHelper h) {
        var raw = new ItemStack(ModItems.RAW_CORONA_FOSSIL.get());
        var legacy = new CompoundTag();
        legacy.putString("Fossil", "komainu");
        legacy.putInt("ExcavationTerrain", 2);
        legacy.putInt("ExcavationRock", 1);
        var board = new CompoundTag();
        board.putInt("Integrity", 80);
        legacy.put("Excavation", board);
        legacy.putString("OtherMod", "kept");
        raw.set(DataComponents.CUSTOM_DATA, CustomData.of(legacy));

        h.assertTrue(ItemData.specimen(raw).key().equals("komainu"), "The old fossil key is read");
        h.assertTrue(ItemData.site(raw).terrain() == 2 && ItemData.site(raw).rock() == 1, "The old site is read");
        h.assertTrue(ItemData.board(raw) != null && ItemData.board(raw).getInt("Integrity") == 80, "The old board is read");
        h.assertTrue(raw.has(DataComponents.CUSTOM_DATA) && !raw.has(ModComponents.SPECIMEN.get()), "Reading changes nothing");

        ItemData.migrate(raw);
        h.assertTrue(raw.get(ModComponents.SPECIMEN.get()).key().equals("komainu"), "Writing converts the specimen");
        h.assertTrue(raw.has(ModComponents.EXCAVATION_BOARD.get()), "Writing converts the board");
        var rest = raw.get(DataComponents.CUSTOM_DATA).copyTag();
        h.assertTrue(rest.size() == 1 && rest.getString("OtherMod").equals("kept"), "Other mods' keys stay in custom data");

        var fossil = new ItemStack(ModItems.KOMAINU_FOSSIL.get());
        var result = new CompoundTag();
        result.putBoolean("ExcavationCrown", true);
        result.putBoolean("ExcavationCooperative", true);
        result.putInt("ExcavationIntegrity", 91);
        result.putInt("ExcavationSeconds", 42);
        fossil.set(DataComponents.CUSTOM_DATA, CustomData.of(result));
        ItemData.migrate(fossil);
        var converted = fossil.get(ModComponents.EXCAVATION_RESULT.get());
        h.assertTrue(converted != null && converted.crown() && converted.cooperative() && converted.integrity() == 91
            && converted.seconds() == 42, "The excavation result converts with its medals");
        h.assertFalse(fossil.has(DataComponents.CUSTOM_DATA), "Nothing else left, so custom data is removed");
        h.succeed();
    }

    @GameTest(template = "raid_arena")
    public static void oldSpectrobeAndKrawlLinksLoadFromPersistentData(GameTestHelper h) {
        var level = h.getLevel();
        UUID entry = UUID.randomUUID(), owner = UUID.randomUUID(), vortex = UUID.randomUUID();

        var old = ModEntities.SPECTROBE.get().create(level);
        old.setSpeciesKey("komainu");
        old.getPersistentData().putUUID(SaveKeys.SPECTROBE_ID, entry);
        old.getPersistentData().putUUID(SaveKeys.PRIZMOD_OWNER, owner);
        old.getPersistentData().putBoolean(SaveKeys.PRIZMOD_BABY, true);
        var saved = old.saveWithoutId(new CompoundTag());
        var loaded = ModEntities.SPECTROBE.get().create(level);
        loaded.load(saved);
        h.assertTrue(entry.equals(loaded.entryId()) && owner.equals(loaded.prizmodOwner()) && loaded.isPrizmodBaby(),
            "An old companion keeps its Prizmod link");
        h.assertFalse(loaded.getPersistentData().contains(SaveKeys.SPECTROBE_ID), "The old keys are removed");
        var again = ModEntities.SPECTROBE.get().create(level);
        again.load(loaded.saveWithoutId(new CompoundTag()));
        h.assertTrue(entry.equals(again.entryId()) && again.isPrizmodBaby(), "It saves and loads in the new format");

        var krawl = KrawlFactory.create(level, KrawlRegistry.getByKey("swarmec"));
        krawl.getPersistentData().putUUID(KrawlVortexEntity.ENCOUNTER_TAG, vortex);
        var loadedKrawl = KrawlFactory.create(level, KrawlRegistry.getByKey("swarmec"));
        loadedKrawl.load(krawl.saveWithoutId(new CompoundTag()));
        h.assertTrue(vortex.equals(loadedKrawl.vortex()), "An old raid Krawl keeps its vortex");
        h.assertFalse(loadedKrawl.getPersistentData().contains(KrawlVortexEntity.ENCOUNTER_TAG), "The old key is removed");
        h.succeed();
    }

    @GameTest(template = "raid_arena")
    public static void oldPlayerKeysMoveToTheAttachment(GameTestHelper h) {
        UUID member = UUID.randomUUID(), fighter = UUID.randomUUID(), companion = UUID.randomUUID();
        var legacy = new CompoundTag();
        legacy.putUUID(SaveKeys.ACTIVE_MEMBER, member);
        legacy.putUUID(SaveKeys.DEPLOYED_FIGHTER, fighter);
        legacy.putUUID("PrizmodActiveCompanion", companion);
        legacy.putInt("SpectrobeAbilityCharge", 60);
        legacy.putLong("SpectrobesScanReadyAt", 1234L);
        legacy.putInt("SpectrobesScanRecharge", 160);
        legacy.putLong("SpectrobesNextVortexDiscovery", 999L);
        legacy.putString("OtherMod", "kept");
        var state = new PlayerState();
        state.migrate(legacy);
        h.assertTrue(member.equals(state.activeMember()) && fighter.equals(state.deployedFighter())
            && companion.equals(state.activeCompanion()), "Who is out moves over");
        h.assertTrue(state.abilityCharge() == 60 && state.scanReadyAt() == 1234L && state.scanDuration() == 160
            && state.nextVortexDiscovery() == 999L, "Charge, scanner and vortex pause move over");
        h.assertTrue(legacy.size() == 1 && legacy.contains("OtherMod"), "Only the mod's keys are removed");
        h.succeed();
    }
}
