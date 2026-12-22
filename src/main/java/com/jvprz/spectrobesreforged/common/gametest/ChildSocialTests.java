package com.jvprz.spectrobesreforged.common.gametest;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.registry.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class ChildSocialTests {
    private static void floor(GameTestHelper h) {
        for(int x=5;x<20;x++)for(int z=5;z<20;z++) {
            h.setBlock(x,1,z,net.minecraft.world.level.block.Blocks.STONE);
            for(int y=2;y<5;y++)h.setBlock(x,y,z,net.minecraft.world.level.block.Blocks.AIR);
        }
    }
    private static ServerPlayer owner(GameTestHelper h) {
        var p=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.randomUUID(),"SocialOwner"));
        p.setHealth(20);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var pos=h.absolutePos(new BlockPos(12,2,12));p.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);return p;
    }
    private static SpectrobeEntity child(GameTestHelper h,ServerPlayer owner,double dx,String species,boolean ai) {
        var mob=new SpectrobeEntity(ModEntities.SPECTROBE.get(),h.getLevel()) {
            @Override public Optional<Player> getOwner() {return Optional.of(owner);}
        };
        mob.setSpeciesKey(species);mob.setOwner(owner);mob.setNoAi(!ai);
        mob.setPos(owner.getX()+dx,owner.getY(),owner.getZ());mob.setOnGround(true);mob.tickCount=1000;
        h.getLevel().addFreshEntity(mob);return mob;
    }
    private static void pair(GameTestHelper h,SpectrobeEntity a,SpectrobeEntity b) {
        h.assertTrue(a.socialGoal().canUse(),"Available child notices its idle neighbor");a.socialGoal().start();
        h.assertTrue(b.socialGoal().canUse(),"Neighbor accepts a mutual greeting");b.socialGoal().start();
        a.socialGoal().tick();b.socialGoal().tick();
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void greetingIsMutualExclusiveAndBothChildrenReceiveACooldown(GameTestHelper h) {
        floor(h);var owner=owner(h);var a=child(h,owner,-1,"komainu",false);var b=child(h,owner,.2,"spiko",false);
        pair(h,a,b);
        var c=child(h,owner,1.5,"segu",false);
        h.assertTrue(a.socialGoal().interacting() &&b.socialGoal().interacting(),"Both reserve the same encounter");
        h.assertFalse(c.socialGoal().canUse(),"A third child cannot join a reserved pair");
        h.assertTrue(a.getLifeGesture()==2 &&b.getLifeGesture()==2,"Both use their existing interest gesture");
        a.socialGoal().stop();h.assertFalse(b.socialGoal().canContinueToUse(),"Stopping one child releases the other");b.socialGoal().stop();
        h.assertTrue(a.getLifeGesture()==0 &&b.getLifeGesture()==0,"No lingering pose");
        h.assertFalse(a.socialGoal().canUse() ||b.socialGoal().canUse(),"Cooldown prevents repeated greetings");
        a.discard();b.discard();c.discard();h.succeed();
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void scanningFoodAndCarriedMineralsAlwaysInterruptTheGreeting(GameTestHelper h) {
        floor(h);var owner=owner(h);var a=child(h,owner,-1,"komainu",false);var b=child(h,owner,.2,"spiko",false);
        pair(h,a,b);a.triggerRangePause(30);
        h.assertFalse(a.socialGoal().canContinueToUse() ||b.socialGoal().canContinueToUse(),"Either scanner immediately invalidates the pair");
        a.socialGoal().stop();b.socialGoal().stop();a.stopRangePause();a.discard();b.discard();
        a=child(h,owner,-1,"spiko",false);b=child(h,owner,.2,"komainu",false);pair(h,a,b);
        b.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new ItemStack(ModItems.POWER_C.get()));
        h.assertFalse(a.socialGoal().canContinueToUse() ||b.socialGoal().canContinueToUse(),"Mouth cargo cancels both sides");
        a.socialGoal().stop();b.socialGoal().stop();h.assertTrue(b.getMainHandItem().getCount()==1,"Greeting never consumes a mineral");
        b.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,ItemStack.EMPTY);a.discard();b.discard();
        a=child(h,owner,-1,"komainu",false);b=child(h,owner,.2,"spiko",false);pair(h,a,b);
        owner.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(ModItems.POWER_C.get()));
        h.assertFalse(a.socialGoal().canContinueToUse() ||b.socialGoal().canContinueToUse(),"An offered mineral takes precedence");
        a.socialGoal().stop();b.socialGoal().stop();a.discard();b.discard();h.succeed();
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void everyChildSpeciesCanGreetButAdultsAndMovingOwnersDoNotParticipate(GameTestHelper h) {
        floor(h);var owner=owner(h);var otherOwner=owner(h);
        for(var species:SpectrobeSpeciesRegistry.all())if(species.initialStage()==SpectrobeStage.CHILD) {
            var a=child(h,owner,-1,species.key(),false);var b=child(h,otherOwner,.2,"komainu",false);pair(h,a,b);
            owner.setPos(owner.getX()+.5,owner.getY(),owner.getZ());
            h.assertFalse(a.socialGoal().canContinueToUse() ||b.socialGoal().canContinueToUse(),"Following the moving owner wins for "+species.key());
            a.socialGoal().stop();b.socialGoal().stop();a.discard();b.discard();
            owner.setPos(owner.getX()-.5,owner.getY(),owner.getZ());
        }
        var a=child(h,owner,-1,"komainu",false);var b=child(h,owner,.2,"spiko",false);
        a.setStage(SpectrobeStage.ADULT);a.tickCount=1000;
        h.assertFalse(a.socialGoal().canUse() ||b.socialGoal().canUse(),"Adults do not enter child greetings");
        a.discard();b.discard();h.succeed();
    }
    @GameTest(template="raid_arena",timeoutTicks=120)
    public static void realNavigationApproachesAndScannerStillPreemptsTheSocialGoal(GameTestHelper h) {
        floor(h);var owner=owner(h);var a=child(h,owner,-1.7,"komainu",true);var b=child(h,owner,1.4,"spiko",true);
        double initial=a.distanceToSqr(b);pair(h,a,b);
        h.runAfterDelay(40,()-> {
            h.assertTrue(a.distanceToSqr(b)<initial-1,"Actual navigation gently brings the pair closer");
            h.assertTrue(a.distanceToSqr(owner)<16 &&b.distanceToSqr(owner)<16,"Neither leaves its owner's neighborhood");
            h.assertTrue(a.getLifeGesture()==2 &&b.getLifeGesture()==2,"Both actually finish approaching and exchange a greeting; distance="+a.distanceTo(b));
            a.triggerRangePause(25);
            h.runAfterDelay(4,()-> {
                h.assertFalse(a.socialGoal().interacting() ||b.socialGoal().interacting(),"Priority and mutual cleanup release both when scanning");
                h.assertTrue(a.isRangePaused(),"The scanner continues normally");
                a.discard();b.discard();h.succeed();
            });
        });
    }
    @GameTest(template="raid_arena",timeoutTicks=110)
    public static void naturalGreetingEndsWithinThreeSecondsAndLeavesNoSocialPose(GameTestHelper h) {
        floor(h);var owner=owner(h);var a=child(h,owner,-1,"komainu",true);var b=child(h,owner,.2,"spiko",true);
        pair(h,a,b);
        h.runAfterDelay(65,()-> {
            h.assertFalse(a.socialGoal().interacting() ||b.socialGoal().interacting(),"The greeting cannot hold either child beyond its deadline");
            h.assertTrue(a.getLifeGesture()==0 &&b.getLifeGesture()==0,"Natural completion releases both interest poses");
            h.assertFalse(a.socialGoal().canUse() ||b.socialGoal().canUse(),"Both respect the shared cooldown after completion");
            a.discard();b.discard();h.succeed();
        });
    }

}
