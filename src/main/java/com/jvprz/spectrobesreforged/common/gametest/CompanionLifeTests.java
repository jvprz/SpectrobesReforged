package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeManager;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.CompanionLifeGoals;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import com.mojang.authlib.GameProfile;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class CompanionLifeTests {

    @GameTest(template="raid_arena",timeoutTicks=220)
    public static void scanRechargeRejectsSpamWithoutExtendingItsDeadline(GameTestHelper h) {
        var player=owner(h);
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.scanner.ScanCooldown.begin(player),"First scan is available");
        int duration=com.jvprz.spectrobesreforged.common.config.Config.scanCooldownTicks();
        h.assertTrue(duration==160,"Default scan interval is eight seconds");
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.scanner.ScanCooldown.remaining(player)==duration,"Recharge begins only on success");
        for(int i=0;i<20;i++)h.assertFalse(com.jvprz.spectrobesreforged.common.feature.scanner.ScanCooldown.begin(player),"Repeated requests cannot restart scan");
        var clone=owner(h);
        com.jvprz.spectrobesreforged.common.feature.scanner.ScanCooldown.clonePlayer(
                new net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone(clone,player,true));
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.scanner.ScanCooldown.remaining(clone)==duration,"Recharge survives respawn cloning");
        h.runAfterDelay(duration+1,()-> {
            h.assertTrue(com.jvprz.spectrobesreforged.common.feature.scanner.ScanCooldown.remaining(player)==0,"Timer expires despite rejected spam");
            h.assertTrue(com.jvprz.spectrobesreforged.common.feature.scanner.ScanCooldown.begin(player),"Next scan becomes available");
            h.succeed();
        });
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void komainuAndSpikoCarryMineralsWithoutAmbientPoseConflicts(GameTestHelper h) {
        roamingFloor(h);var player=owner(h);
        for(String species:new String[]{"komainu","spiko"}) {
            var mob=linked(h,player,10);mob.setSpeciesKey(species);mob.setOnGround(true);mob.tickCount=1000;
            mob.setLifeGesture(1);
            var item=new net.minecraft.world.entity.item.ItemEntity(h.getLevel(),mob.getX()+.2,mob.getY()+.2,mob.getZ(),new ItemStack(ModItems.POWER_C.get()));
            item.setNoPickUpDelay();h.getLevel().addFreshEntity(item);
            h.assertTrue(com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch.pickUp(mob,item),"Mineral is picked up");
            h.assertTrue(mob.hasCarriedMineral() &&mob.getLifeGesture()==0,"Pickup clears stale authored curiosity pose");
            h.assertFalse(new CompanionLifeGoals.CuriousPause(mob).canUse(),"Cannot start curiosity while holding mineral");
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.POWER_C.get()));
            h.assertFalse(new CompanionLifeGoals.WatchMineral(mob).canUse(),"Offered food cannot replace carrying pose");
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            h.assertFalse(com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.ChildRoaming.available(mob),"No wandering while delivering");
            h.assertFalse(com.jvprz.spectrobesreforged.common.feature.scanner.ScanCooldown.canScan(mob),"Scanner cannot interrupt the carried mineral");
            h.assertTrue(mob.getMainHandItem().getCount()==1,"Mineral is retained exactly once");
            mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,ItemStack.EMPTY);mob.discard();
        }
        h.succeed();
    }
    private static void roamingFloor(GameTestHelper h) {
        for(int x=5;x<=19;x++)for(int z=5;z<=19;z++) {
            h.setBlock(x,1,z,net.minecraft.world.level.block.Blocks.STONE);
            for(int y=2;y<=5;y++)h.setBlock(x,y,z,net.minecraft.world.level.block.Blocks.AIR);
        }
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void everyChildCanRoamWhileOwnerMovesAndYieldsToTasks(GameTestHelper h) {
        roamingFloor(h);var player=owner(h);player.setSprinting(true);
        for(var species:com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry.all()) {
            var mob=companion(h,player,10);mob.setSpeciesKey(species.key());mob.setOnGround(true);mob.tickCount=1000;
            var goal=new CompanionLifeGoals.NearbyStroll(mob);
            boolean chose=false;
            for(int attempt=0;attempt<8 &&!chose;attempt++) { mob.tickCount+=100;chose=goal.canUse(); }
            h.assertTrue(chose,species.key()+" can choose a nearby safe detour even while owner moves");
            goal.start();
            mob.triggerRangePause(30);
            h.assertFalse(goal.canContinueToUse(),"Scanning immediately cancels detours");
            goal.stop();mob.stopRangePause();
            mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new ItemStack(ModItems.POWER_C.get()));
            h.assertFalse(com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.ChildRoaming.available(mob),"Carried minerals retain delivery priority");
            mob.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            mob.tickCount+=500;
            chose=false;
            for(int attempt=0;attempt<8 &&!chose;attempt++) { mob.tickCount+=100;chose=goal.canUse(); }
            h.assertTrue(chose,"Detours can resume after task completes");goal.start();
            player.setPos(player.getX()+12,player.getY(),player.getZ());
            h.assertFalse(goal.canContinueToUse(),"A distant owner immediately wins over wandering");goal.stop();
            player.setPos(player.getX()-12,player.getY(),player.getZ());
            mob.setStage(com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage.ADULT);mob.tickCount+=500;
            h.assertFalse(goal.canUse(),"Adults retain their previous resting-only strolls");mob.discard();
        }
        h.succeed();
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void childDetoursRejectWaterFireAndUnsupportedLedges(GameTestHelper h) {
        roamingFloor(h);var player=owner(h);var mob=companion(h,player,10);
        var feet=h.absolutePos(new BlockPos(14,2,12));
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.ChildRoaming.safeFeet(mob,feet),"Dry supported terrain is accepted");
        for(var hazard:new net.minecraft.world.level.block.Block[]{net.minecraft.world.level.block.Blocks.WATER,
                net.minecraft.world.level.block.Blocks.LAVA,net.minecraft.world.level.block.Blocks.POWDER_SNOW,
                net.minecraft.world.level.block.Blocks.FIRE,net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH}) {
            h.getLevel().setBlockAndUpdate(feet,hazard.defaultBlockState());
            h.assertFalse(com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.ChildRoaming.safeFeet(mob,feet),"Detours avoid "+hazard);
        }
        h.getLevel().setBlockAndUpdate(feet,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.getLevel().setBlockAndUpdate(feet.below(),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.assertFalse(com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.ChildRoaming.safeFeet(mob,feet),"No unsupported destination at a ledge");
        h.getLevel().setBlockAndUpdate(feet.below(),net.minecraft.world.level.block.Blocks.MAGMA_BLOCK.defaultBlockState());
        h.assertFalse(com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.ChildRoaming.safeFeet(mob,feet),"No damaging ground");
        mob.discard();h.succeed();
    }
    @GameTest(template="raid_arena",timeoutTicks=260)
    public static void nearbyChildActuallyWalksAroundWithoutAnOwnerChase(GameTestHelper h) {
        roamingFloor(h);var player=owner(h);var mob=companion(h,player,11);
        var previous=new net.minecraft.world.phys.Vec3[]{mob.position()};double[] travelled={0};
        h.onEachTick(()-> {
            travelled[0]+=Math.sqrt(mob.position().subtract(previous[0]).horizontalDistanceSqr());previous[0]=mob.position();
        });
        h.runAfterDelay(200,()-> {
            h.assertTrue(travelled[0]>.8,"A child close to a stationary owner must physically roam");
            h.assertTrue(mob.distanceToSqr(player)<36,"Detours remain near their owner");
            mob.discard();h.succeed();
        });
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void indexedCompanionLookupPreservesLegacyRangeAndOwnerChecks(GameTestHelper h) {
        var player=owner(h);var mob=linked(h,player,10);
        mob.getPersistentData().putBoolean("PrizmodBaby",true);
        mob.getPersistentData().putUUID("PrizmodOwner",player.getUUID());
        h.assertTrue(SpectrobeManager.hasBabyNearby(h.getLevel(),player),"Old saves still adopt their linked companion");
        h.assertTrue(SpectrobeManager.findActiveBaby(h.getLevel(),player)==mob,"Recorded UUID resolves original companion");
        var initial=mob.position();
        mob.setPos(player.getX()+65.5,player.getY(),player.getZ());
        h.assertTrue(SpectrobeManager.findActiveBaby(h.getLevel(),player)==null,"UUID cannot bypass the old bounding-box range");
        mob.setPos(initial);
        mob.getPersistentData().putUUID("PrizmodOwner",UUID.randomUUID());
        h.assertTrue(SpectrobeManager.findActiveBaby(h.getLevel(),player)==null,"UUID cannot bypass owner validation");
        mob.discard();h.succeed();
    }
    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void microphoneAwakeningRejectsOtherPlayersAndStaleInput(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(11, 2, 12));
        level.setBlockAndUpdate(
            pos,
            com.jvprz.spectrobesreforged.common.registry.ModBlocks.INCUBATOR.get().defaultBlockState()
        );
        var incubator =
            (com.jvprz.spectrobesreforged.common.content.block.entity.IncubatorBlockEntity) level.getBlockEntity(pos);
        var player = owner(h);
        var other = owner(h);
        incubator.setItem(0, new ItemStack(ModItems.KOMAINU_FOSSIL.get()));
        h.assertTrue(incubator.startAwakening(player), "Fossil starts awakening");
        h.assertFalse(incubator.receiveMicrophone(player, 16), "Game sound mode ignores microphone");
        h.assertFalse(incubator.startAwakening(other), "A second player cannot take ownership of an active awakening");
        h.assertTrue(player.getUUID().equals(incubator.getAwakeningPlayerUuid()), "First starter remains the owner");
        player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+1.5);
        other.setPos(player.position());
        var ownerMenu=new com.jvprz.spectrobesreforged.common.feature.incubator.menu.IncubatorMenu(
                31,player.getInventory(),incubator,new net.minecraft.world.inventory.SimpleContainerData(7));
        var otherMenu=new com.jvprz.spectrobesreforged.common.feature.incubator.menu.IncubatorMenu(
                32,other.getInventory(),incubator,new net.minecraft.world.inventory.SimpleContainerData(7));
        h.assertFalse(otherMenu.clickMenuButton(other,1), "Other viewers cannot cancel the owner's awakening");
        h.assertTrue(incubator.isAwakening(), "Rejected cancellation leaves the awakening running");
        h.assertTrue(ownerMenu.canUseMicrophone() &&!otherMenu.canUseMicrophone(), "Microphone permission is specific to each viewer");
        h.assertTrue(incubator.getItem(0).is(ModItems.KOMAINU_FOSSIL.get()), "Rejected actions do not consume the fossil");
        incubator.enableMicrophone();
        h.assertFalse(incubator.receiveMicrophone(other, 16), "Other viewers cannot drive the signal");
        h.assertTrue(incubator.receiveMicrophone(player, 16), "Owner microphone accepted");
        h.assertFalse(incubator.receiveMicrophone(player, 0), "Updates in same tick are throttled");
        incubator.cancelAwakening();
        h.assertFalse(incubator.receiveMicrophone(player, 16), "Cancelled awakening rejects late packets");
        h.assertTrue(incubator.startAwakening(player), "Fossil can restart");
        h.assertFalse(incubator.receiveMicrophone(player, 16), "Restart defaults to game sound mode");
        incubator.cancelAwakening();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void scanMarkersFollowPartialBlockSurfaces(GameTestHelper h) {
        var level = h.getLevel();
        var floor = h.absolutePos(new BlockPos(8, 2, 8));
        var cover = floor.above();
        for (int y = 0; y < 5; y++) level.setBlockAndUpdate(
            cover.above(y),
            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState()
        );
        level.setBlockAndUpdate(floor, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        var snow = net.minecraft.world.level.block.Blocks.SNOW.defaultBlockState();
        for (int layers : new int[] { 1, 4, 8 }) {
            level.setBlockAndUpdate(
                cover,
                snow.setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, layers)
            );
            var point = com.jvprz.spectrobesreforged.common.feature.scanner.ScanSurface.at(
                level,
                cover.getX() + .5,
                cover.getZ() + .5,
                cover.getY()
            ).orElseThrow();
            h.assertTrue(
                Math.abs(point.y - (cover.getY() + layers / 8.0 + .018)) < .001,
                "The signal sits on the actual snow height, never the top of its block space"
            );
        }
        level.setBlockAndUpdate(cover, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(floor, net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState());
        var slab = com.jvprz.spectrobesreforged.common.feature.scanner.ScanSurface.at(
            level,
            floor.getX() + .5,
            floor.getZ() + .5,
            floor.getY() + 1
        ).orElseThrow();
        h.assertTrue(Math.abs(slab.y - (floor.getY() + .5 + .018)) < .001, "Bottom slabs use half-block height");
        level.setBlockAndUpdate(floor, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(cover, net.minecraft.world.level.block.Blocks.WHITE_CARPET.defaultBlockState());
        var carpet = com.jvprz.spectrobesreforged.common.feature.scanner.ScanSurface.at(
            level,
            cover.getX() + .5,
            cover.getZ() + .5,
            cover.getY()
        ).orElseThrow();
        h.assertTrue(
            Math.abs(carpet.y - (cover.getY() + .0625 + .018)) < .001,
            "Carpets keep the signal close to the ground"
        );
        level.setBlockAndUpdate(cover, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    private static ServerPlayer owner(GameTestHelper h) {
        var p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "LifeOwner"));
        p.setGameMode(GameType.SURVIVAL);
        p.setHealth(20);
        var pos = h.absolutePos(new BlockPos(12, 2, 12));
        p.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        // Companions only come out for a player carrying a Prizmod.
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(ModItems.PRIZMODS.get("white").get()));
        return p;
    }

    private static SpectrobeEntity companion(GameTestHelper h, ServerPlayer owner, int x) {
        var mob = new SpectrobeEntity(ModEntities.SPECTROBE.get(), h.getLevel()) {
            @Override
            public Optional<Player> getOwner() {
                return Optional.of(owner);
            }
        };
        mob.setSpeciesKey("komainu");
        mob.setOwner(owner);
        var pos = h.absolutePos(new BlockPos(x, 2, 12));
        mob.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        h.getLevel().addFreshEntity(mob);
        return mob;
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void playfulHopYieldsToMineralsScanningAndOtherSpecies(GameTestHelper h) {
        var owner = owner(h);
        var mob = companion(h, owner, 10);
        mob.setOnGround(true);
        var goal = new CompanionLifeGoals.KomainuPlayfulJump(mob);
        goal.start();
        h.assertTrue(mob.getLifeGesture() == 3 && goal.canContinueToUse(), "Komainu can finish one idle hop");
        owner.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.POWER_C.get()));
        h.assertFalse(goal.canContinueToUse(), "An offered mineral must interrupt the hop");
        owner.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        mob.triggerRangePause(30);
        h.assertFalse(goal.canContinueToUse(), "Scanning must interrupt the hop");
        goal.stop();
        h.assertTrue(mob.getLifeGesture() == 0, "No stale jumping gesture after interruption");
        mob.setSpeciesKey("spiko");
        h.assertFalse(goal.canUse(), "Other species must never use Komainu's hop");
        mob.discard();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void mineralAttentionNeverConsumesItemsAndYieldsToScanning(GameTestHelper h) {
        var owner = owner(h);
        var mob = companion(h, owner, 10);
        owner.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.POWER_C.get(), 4));
        var goal = new CompanionLifeGoals.WatchMineral(mob);
        h.assertTrue(goal.canUse(), "Offered mineral must attract attention");
        goal.start();
        goal.tick();
        h.assertTrue(
            mob.getLifeGesture() == 2 && owner.getMainHandItem().getCount() == 4,
            "Attention is cosmetic, no feeding"
        );
        mob.triggerRangePause(30);
        h.assertFalse(goal.canContinueToUse(), "Scanner must preempt mineral attention");
        h.assertTrue(mob.getLifeGesture() == 0, "Scanner clears ambient gesture");
        goal.stop();
        mob.discard();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void curiosityEndsWhenOwnerLeavesAndDoesNotStartAScan(GameTestHelper h) {
        var owner = owner(h);
        var mob = companion(h, owner, 10);
        var goal = new CompanionLifeGoals.CuriousPause(mob);
        goal.start();
        goal.tick();
        h.assertTrue(mob.getLifeGesture() == 1 && !mob.isRangePaused(), "Curiosity cannot start gameplay scanning");
        owner.moveTo(owner.getX() + 12, owner.getY(), owner.getZ(), 0, 0);
        h.assertFalse(goal.canContinueToUse(), "Leaving owner ends curiosity");
        goal.stop();
        h.assertTrue(mob.getLifeGesture() == 0, "Stopping releases the cosmetic state");
        mob.discard();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 140)
    public static void companionActuallyFollowsAndThenHoldsItsScannerPosition(GameTestHelper h) {
        var owner = owner(h);
        var mob = companion(h, owner, 4);
        double initial = mob.distanceToSqr(owner);
        h.runAfterDelay(60, () -> {
            h.assertTrue(mob.distanceToSqr(owner) < initial - 4, "Real server navigation must approach owner");
            mob.triggerRangePause(30);
            var center = mob.position();
            h.runAfterDelay(10, () -> {
                h.assertTrue(
                    mob.position().distanceToSqr(center) < .02,
                    "Ambient goals must not move a scanning companion"
                );
                h.assertTrue(mob.getLifeGesture() == 0, "Scanning suppresses ambient poses");
                mob.discard();
                h.succeed();
            });
        });
    }

    private static SpectrobeEntity linked(GameTestHelper h, ServerPlayer owner, int x) {
        var mob = companion(h, owner, x);
        var id = UUID.randomUUID();
        owner
            .getData(com.jvprz.spectrobesreforged.common.registry.ModAttachments.PRIZMOD.get())
            .setBabySlot(
                new com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry(
                    id,
                    "komainu",
                    0,
                    "CHILD",
                    1,
                    60,
                    60,
                    40,
                    30,
                    0,
                    0,
                    0,
                    0
                )
            );
        mob.getPersistentData().putUUID("SpectrobeId", id);
        h.assertTrue(
            com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch.linkedOwner(mob) != null,
            "Linked owner must resolve"
        );
        h.assertTrue(com.jvprz.spectrobesreforged.common.config.Config.fetchMinerals(), "Fetch config must be enabled");
        return mob;
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void distantCompanionIsRemovedAndOldCopyCannotBecomeActive(GameTestHelper h) {
        var player = owner(h);
        var original = linked(h, player, 10);
        var tag = original.getPersistentData();
        tag.putBoolean("PrizmodBaby", true);
        tag.putUUID("PrizmodOwner", player.getUUID());
        h.assertTrue(SpectrobeManager.hasBabyNearby(h.getLevel(), player), "The linked companion is adopted");

        var origin = player.position();
        player.setPos(origin.x + 1024, origin.y, origin.z);
        SpectrobeManager.despawnBabyEverywhere(h.getLevel().getServer(), player);
        h.assertTrue(original.isRemoved(), "The original must be removed even far from the teleport destination");

        player.setPos(origin);
        var entry = player
            .getData(com.jvprz.spectrobesreforged.common.registry.ModAttachments.PRIZMOD.get())
            .getBabySlot()
            .orElseThrow();
        h.assertTrue(SpectrobeManager.spawnBaby(h.getLevel(), player, entry), "A replacement can appear");
        var replacement = SpectrobeManager.findActiveBaby(h.getLevel(), player);
        h.assertTrue(replacement != null, "The replacement is registered as active");

        var oldCopy = companion(h, player, 12);
        oldCopy.getPersistentData().merge(tag);
        h.assertTrue(
            SpectrobeManager.findActiveBaby(h.getLevel(), player) == replacement,
            "A returning copy of the same collection entry cannot replace the active entity"
        );
        oldCopy.discard();
        replacement.discard();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void recoveredCompanionKeepsItsMineral(GameTestHelper h) {
        var player = owner(h);
        var original = linked(h, player, 10);
        original.getPersistentData().putBoolean("PrizmodBaby", true);
        original.getPersistentData().putUUID("PrizmodOwner", player.getUUID());
        h.assertTrue(SpectrobeManager.hasBabyNearby(h.getLevel(), player), "The original is active");
        var mineral = new ItemStack(ModItems.POWER_C.get());
        original.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, mineral);
        original.triggerRangePause(30);
        var entry = player
            .getData(com.jvprz.spectrobesreforged.common.registry.ModAttachments.PRIZMOD.get())
            .getBabySlot()
            .orElseThrow();

        // The owner walks away to solid ground elsewhere; recovery only lands companions on a walkable spot
        // beside a grounded owner, so the floor must exist and the owner must be standing on it.
        roamingFloor(h);
        var away = h.absolutePos(new BlockPos(18, 2, 18));
        player.setPos(away.getX() + .5, away.getY(), away.getZ() + .5);
        player.setOnGround(true);
        SpectrobeManager.recoverBaby(player, entry);

        h.assertFalse(original.isRemoved(), "Same-dimension recovery must move the existing companion");
        h.assertTrue(
            original.distanceToSqr(player) < 25 && !original.isRangePaused(),
            "The original arrives near the player and leaves its old scan"
        );
        h.assertTrue(
            original.getMainHandItem().is(ModItems.POWER_C.get()) && original.getMainHandItem().getCount() == 1,
            "Exactly one held mineral survives"
        );
        original.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        original.discard();
        h.succeed();
    }

    private static net.minecraft.world.entity.item.ItemEntity dropped(
        GameTestHelper h,
        SpectrobeEntity mob,
        int count
    ) {
        var item = new net.minecraft.world.entity.item.ItemEntity(
            h.getLevel(),
            mob.getX() + .5,
            mob.getY() + .2,
            mob.getZ(),
            new ItemStack(ModItems.POWER_C.get(), count)
        );
        item.setPickUpDelay(0);
        h.getLevel().addFreshEntity(item);
        return item;
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void fetchingTakesOneRespectsReservationAndRetrievesExactlyOnce(GameTestHelper h) {
        var owner = owner(h);
        var mob = linked(h, owner, 10);
        var item = dropped(h, mob, 2);
        item.setTarget(UUID.randomUUID());
        h.assertFalse(
            com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch.pickUp(mob, item),
            "Reserved item belongs to someone else"
        );
        item.setTarget(owner.getUUID());
        h.assertTrue(
            com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch.eligible(item, owner),
            "Eligible fixture"
        );
        var ray = h
            .getLevel()
            .clip(
                new net.minecraft.world.level.ClipContext(
                    mob.getEyePosition(),
                    item.position().add(0, .1, 0),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE,
                    mob
                )
            );
        h.assertTrue(
            ray.getType() == net.minecraft.world.phys.HitResult.Type.MISS,
            "Pickup sight: " +
                ray.getType() +
                " " +
                ray.getBlockPos() +
                " mob=" +
                mob.position() +
                " item=" +
                item.position()
        );
        h.assertTrue(
            com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch.pickUp(mob, item),
            "Owner-reserved mineral can be fetched"
        );
        h.assertTrue(item.getItem().getCount() == 1 && mob.getMainHandItem().getCount() == 1, "Take one unit only");
        h.assertFalse(mob.claimCarriedMineral(owner(h)), "Other players cannot claim it");
        h.assertTrue(mob.claimCarriedMineral(owner), "Owner can collect it");
        h.assertFalse(mob.claimCarriedMineral(owner), "A second click cannot duplicate it");
        h.assertTrue(owner.getInventory().countItem(ModItems.POWER_C.get()) == 1, "Exactly one delivered mineral");
        h.assertTrue(
            com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch.pickUp(mob, item),
            "Pick up remaining unit"
        );
        owner.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.POWER_C.get(), 4));
        owner.interactOn(mob, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertFalse(mob.hasCarriedMineral(), "Right click must retrieve even when holding a mineral");
        h.assertTrue(
            owner
                .getData(com.jvprz.spectrobesreforged.common.registry.ModAttachments.PRIZMOD.get())
                .getBabySlot()
                .orElseThrow()
                .mineralsFed() == 0,
            "Retrieval cannot accidentally feed the held mineral"
        );
        mob.discard();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void fullInventoryKeepsMineralAndScannerBlocksPickup(GameTestHelper h) {
        var owner = owner(h);
        var mob = linked(h, owner, 10);
        var item = dropped(h, mob, 1);
        mob.triggerRangePause(20);
        h.assertFalse(
            com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch.pickUp(mob, item),
            "Scanner owns movement and pickup"
        );
        mob.stopRangePause();
        h.assertTrue(
            com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch.pickUp(mob, item),
            "Pickup resumes after scan"
        );
        for (int i = 0; i < 36; i++) owner
            .getInventory()
            .setItem(i, new ItemStack(net.minecraft.world.item.Items.STONE, 64));
        h.assertFalse(mob.claimCarriedMineral(owner), "Full inventory must not destroy the carried mineral");
        h.assertTrue(mob.hasCarriedMineral(), "Item remains in mouth");
        mob.discard();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void carriedMineralSurvivesNbtAndIgnoredFoodUsesNormalTrainingOnce(GameTestHelper h) {
        var owner = owner(h);
        var mob = linked(h, owner, 10);
        var item = dropped(h, mob, 1);
        h.assertTrue(
            com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch.pickUp(mob, item),
            "Must pick up fixture mineral"
        );
        var saved = mob.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        mob.remove(net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
        var restored = new SpectrobeEntity(ModEntities.SPECTROBE.get(), h.getLevel()) {
            @Override
            public Optional<Player> getOwner() {
                return Optional.of(owner);
            }
        };
        saved.putInt(
            "CarriedMineralWait",
            com.jvprz.spectrobesreforged.common.config.Config.mineralPatienceTicks() - 1
        );
        restored.load(saved);
        h.assertTrue(restored.hasCarriedMineral(), "Vanilla equipment serialization preserves the mineral");
        restored.tick();
        var data = owner.getData(com.jvprz.spectrobesreforged.common.registry.ModAttachments.PRIZMOD.get());
        h.assertFalse(restored.hasCarriedMineral(), "Ignored mineral must be eaten");
        h.assertTrue(restored.getReaction() == 2, "Eating must trigger the eating animation state");
        h.assertTrue(data.getBabySlot().orElseThrow().mineralsFed() == 1, "Normal feeding awarded once");
        restored.tick();
        h.assertTrue(data.getBabySlot().orElseThrow().mineralsFed() == 1, "No repeated training from the same mineral");
        restored.discard();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void dismissingCompanionRefundsItsMineralToTheOwner(GameTestHelper h) {
        var owner = owner(h);
        var mob = linked(h, owner, 10);
        var item = dropped(h, mob, 1);
        h.assertTrue(
            com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.MineralFetch.pickUp(mob, item),
            "Pickup fixture"
        );
        var center = mob.getBoundingBox().inflate(2);
        mob.discard();
        var refunds = h
            .getLevel()
            .getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class,
                center,
                e -> e.getItem().is(ModItems.POWER_C.get()) && owner.getUUID().equals(e.getTarget())
            );
        h.assertTrue(
            refunds
                .stream()
                .mapToInt(e -> e.getItem().getCount())
                .sum() == 1,
            "Dismissal returns exactly one owner-reserved item"
        );
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 140)
    public static void companionNavigatesToDroppedMineralAndBringsItBack(GameTestHelper h) {
        var owner = owner(h);
        var mob = linked(h, owner, 10);
        var item = dropped(h, mob, 1);
        item.setPos(mob.getX() - 2, mob.getY() + .1, mob.getZ());
        // Keep this navigation fixture independent of item toss RNG and nearby parallel tests.
        item.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        item.setTarget(owner.getUUID());
        mob.getRandom().setSeed(17);
        h.succeedWhen(() -> {
            h.assertTrue(mob.hasCarriedMineral(), "Companion must navigate to and fetch dropped mineral");
            h.assertTrue(mob.distanceToSqr(owner) < 12, "Companion must bring mineral back toward owner");
            mob.discard();
            h.succeed();
        });
    }
}
