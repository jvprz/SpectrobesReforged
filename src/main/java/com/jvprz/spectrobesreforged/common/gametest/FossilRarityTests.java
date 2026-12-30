package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.RawFossilItem;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationSpecimen;
import com.jvprz.spectrobesreforged.common.feature.excavation.FossilRarity;
import com.jvprz.spectrobesreforged.common.feature.fieldtools.FieldTools;
import com.jvprz.spectrobesreforged.common.registry.ModBlocks;
import java.util.HashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A mined fossil already knows its species, and deep ones turn up rare species far more than the surface would. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class FossilRarityTests {

    @GameTest(template = "raid_arena", timeoutTicks = 40)
    public static void minedFossilsRollTheirSpeciesByRarityAndDepth(GameTestHelper h) {
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(
            h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "FossilDigger"));
        var relative = new BlockPos(12, 2, 12);
        h.setBlock(relative, ModBlocks.CORONA_FOSSIL_ORE.get());
        var pos = h.absolutePos(relative);
        // The test arena sits below Y 0, so these all count as deep fossils.
        h.assertTrue(pos.getY() < 0, "The arena is in the deep band");
        var counts = new HashMap<String, Integer>();
        int rare = 0, total = 400;
        for (int i = 0; i < total; i++) {
            var raw = FieldTools.specimen(player, pos);
            h.assertTrue(raw.getItem() instanceof RawFossilItem, "A fossil ore drops a raw fossil");
            String species = LegacyItemView.data(raw).getString("Fossil");
            h.assertTrue(ExcavationSpecimen.candidates(raw).contains(species), "The rolled species belongs to the ore's element: " + species);
            counts.merge(species, 1, Integer::sum);
            if (FossilRarity.tier(species) == FossilRarity.Tier.RARE) rare++;
        }
        // Deep Corona: Vilar and Dongor share about 11.5% of the rolls (vs 1.9% near the surface).
        h.assertTrue(rare >= 18 && rare <= 80, "Deep rare share is off: " + rare + "/" + total + " " + counts);
        h.assertTrue(counts.size() >= 6, "Every kind of species still turns up: " + counts);
        h.succeed();
    }
}
