package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.trading.ExcavatorTrades;
import com.jvprz.spectrobesreforged.common.registry.*;
import java.util.HashSet;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.npc.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class ExcavatorTradeTests {

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void oldTablesRepairMissingSitesWithoutReleasingOccupiedTickets(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new net.minecraft.core.BlockPos(12, 2, 10));
        level.setBlockAndUpdate(pos, ModBlocks.EXCAVATION_TABLE.get().defaultBlockState());
        var table =
            (com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity) level.getBlockEntity(
                pos
            );
        var manager = level.getPoiManager();
        manager.remove(pos);
        h.assertTrue(manager.getType(pos).isEmpty(), "Simulate an older saved table with no job-site entry");
        table.onLoad();
        com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity.serverTick(
            level,
            pos,
            level.getBlockState(pos),
            table
        );
        h.assertTrue(
            manager
                .getType(pos)
                .map(site -> site.is(ModVillagers.EXCAVATION_SITE.getKey()))
                .orElse(false),
            "Old tables become discoverable again"
        );
        h.assertTrue(
            manager
                .take(
                    site -> site.is(ModVillagers.EXCAVATION_SITE.getKey()),
                    (site, target) -> target.equals(pos),
                    pos,
                    1
                )
                .isPresent(),
            "Villager can claim repaired site"
        );
        table.onLoad();
        com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity.serverTick(
            level,
            pos,
            level.getBlockState(pos),
            table
        );
        h.assertTrue(
            manager
                .take(
                    site -> site.is(ModVillagers.EXCAVATION_SITE.getKey()),
                    (site, target) -> target.equals(pos),
                    pos,
                    1
                )
                .isEmpty(),
            "Reload must preserve the original villager's ticket"
        );
        manager.release(pos);
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 400)
    public static void unemployedVillagerWalksToTableAndTakesExcavatorJob(GameTestHelper h) {
        var level = h.getLevel();
        for (int x = 6; x <= 16; x++) for (int z = 6; z <= 16; z++) {
            h.setBlock(x, 1, z, net.minecraft.world.level.block.Blocks.STONE);
            for (int y = 2; y <= 5; y++) h.setBlock(x, y, z, net.minecraft.world.level.block.Blocks.AIR);
        }
        var table = h.absolutePos(new net.minecraft.core.BlockPos(12, 2, 10));
        level.setBlockAndUpdate(table, ModBlocks.EXCAVATION_TABLE.get().defaultBlockState());
        var villager = EntityType.VILLAGER.create(level);
        villager.setVillagerData(new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1));
        var start = h.absolutePos(new net.minecraft.core.BlockPos(8, 2, 10));
        villager.moveTo(start.getX() + .5, start.getY(), start.getZ() + .5, 0, 0);
        villager.setPersistenceRequired();
        level.addFreshEntity(villager);
        level.setDayTime(2000);
        h.succeedWhen(() -> {
            h.assertTrue(
                villager.getVillagerData().getProfession() == ModVillagers.EXCAVATOR.get(),
                "Unemployed villager must naturally find the table, walk to it and acquire its profession"
            );
            h.assertTrue(
                villager
                    .getBrain()
                    .getMemory(net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE)
                    .map(job -> job.pos().equals(table))
                    .orElse(false),
                "The table must be the actual claimed work site"
            );
            villager.discard();
        });
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void excavationTableIsAnAcquirableWorkstationInEveryState(GameTestHelper h) {
        var profession = ModVillagers.EXCAVATOR.get();
        for (var state : ModBlocks.EXCAVATION_TABLE.get().getStateDefinition().getPossibleStates()) {
            var poi = PoiTypes.forState(state).orElseThrow();
            h.assertTrue(
                profession.heldJobSite().test(poi) && profession.acquirableJobSite().test(poi),
                "All table orientations belong to excavators"
            );
            h.assertTrue(
                VillagerProfession.ALL_ACQUIRABLE_JOBS.test(poi),
                "Unemployed villagers can discover this job site"
            );
            h.assertTrue(poi.value().maxTickets() == 1, "Each table employs only one villager");
        }
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void excavatorTradePoolHasProgressionStockLimitsAndPersistentVariation(GameTestHelper h) {
        var signatures = new HashSet<String>();
        for (int level = 1; level <= 5; level++) {
            var villager = EntityType.VILLAGER.create(h.getLevel());
            villager.setVillagerData(new VillagerData(VillagerType.PLAINS, ModVillagers.EXCAVATOR.get(), level));
            var generated = villager.getOffers();
            h.assertTrue(generated.size() == 2, "Registered profession supplies two real offers at each level");
            for (var offer : generated) {
                h.assertTrue(offer.getResult().getCount() == 1, "Special materials never sell in bulk");
                h.assertTrue(offer.getMaxUses() >= 1 && offer.getMaxUses() <= 3, "Strict stock cap");
                // Materials cost two mineral stacks; advanced tools cost materials.
                boolean tool = ModItems.EXCAVATION_TOOLS.values().stream().anyMatch(item -> offer.getResult().is(item.get()));
                h.assertTrue(
                    !offer.getCostB().isEmpty() && (tool
                        ? offer.getCostA().getItem() instanceof com.jvprz.spectrobesreforged.common.content.item.TradeMaterialItem
                        : offer.getCostB().getCount() >= 8),
                    "Every trade retains a substantial second cost"
                );
                if (level < 3) h.assertFalse(
                    offer.getResult().is(ModMineralLoot.MATERIALS.get("titanium").get()),
                    "Titanium is locked until journeyman"
                );
                var floor = offer.getCostB().copy();
                offer.setSpecialPriceDiff(-64);
                h.assertTrue(
                    net.minecraft.world.item.ItemStack.matches(floor, offer.getCostB()),
                    "Curing and reputation cannot erase the second mineral cost"
                );
                offer.resetSpecialPriceDiff();
            }
            var saved = new CompoundTag();
            villager.saveWithoutId(saved);
            var restored = EntityType.VILLAGER.create(h.getLevel());
            restored.load(saved);
            h.assertTrue(restored.getOffers().size() == 2, "Offers survive saving");
            for (int i = 0; i < 2; i++) {
                h.assertTrue(
                    net.minecraft.world.item.ItemStack.matches(
                        generated.get(i).getCostA(),
                        restored.getOffers().get(i).getCostA()
                    ),
                    "Prices do not reroll on reload"
                );
                h.assertTrue(
                    net.minecraft.world.item.ItemStack.matches(
                        generated.get(i).getCostB(),
                        restored.getOffers().get(i).getCostB()
                    ),
                    "Specialties do not reroll on reload"
                );
            }
            villager.discard();
            restored.discard();
        }
        for (int i = 0; i < 24; i++) {
            var villager = EntityType.VILLAGER.create(h.getLevel());
            var offer = ExcavatorTrades.listing(ExcavatorTrades.recipes(1).getFirst(), 0).getOffer(
                villager,
                RandomSource.create(i)
            );
            signatures.add(offer.getCostA().toString() + offer.getCostB());
            villager.discard();
        }
        h.assertTrue(signatures.size() > 3, "Different excavators offer distinct specialties and prices");
        h.succeed();
    }
}
