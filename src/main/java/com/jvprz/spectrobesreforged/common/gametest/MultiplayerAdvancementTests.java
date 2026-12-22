package com.jvprz.spectrobesreforged.common.gametest;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.progression.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.advancements.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.advancements.AdvancementVisibilityEvaluator;
import net.minecraft.server.level.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class MultiplayerAdvancementTests {
    private static ServerPlayer player(GameTestHelper h) {
        var profile=new GameProfile(UUID.randomUUID(),"CoopMilestone");
        var p=new ServerPlayer(h.getLevel().getServer(),h.getLevel(),profile,ClientInformation.createDefault());
        p.connection=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.randomUUID(),"TestConnection")).connection;
        p.setHealth(20);return p;
    }
    private static ResourceLocation id(String key) {return ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID,key);}
    private static boolean done(ServerPlayer p,String key) {
        return p.getAdvancements().getOrStartProgress(p.server.getAdvancements().get(id(key))).isDone();
    }
    private static Set<ResourceLocation> visible(ServerPlayer p) {
        var tree=new AdvancementTree();var holders=new ArrayList<AdvancementHolder>();
        for(String key:List.of("root","multiplayer","multiplayer_excavation","multiplayer_perfect","multiplayer_trade","multiplayer_vortex","multiplayer_expedition"))
            holders.add(p.server.getAdvancements().get(id(key)));
        tree.addAll(holders);var result=new HashSet<ResourceLocation>();
        AdvancementVisibilityEvaluator.evaluateVisibility(tree.get(id("root")),
            node->p.getAdvancements().getOrStartProgress(node.holder()).isDone(),
            (node,value)-> {if(value)result.add(node.holder().id());});
        return result;
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void multiplayerBranchIsActuallyInvisibleUntilItsRootIsAwarded(GameTestHelper h) {
        var p=player(h);ModProgression.award(p,"root");var before=visible(p);
        h.assertTrue(before.contains(id("root")),"Normal advancement tab is visible");
        h.assertFalse(before.contains(id("multiplayer")) ||before.contains(id("multiplayer_trade")) ||before.contains(id("multiplayer_excavation")),"Vanilla visibility hides the multiplayer branch in solo");
        ModProgression.award(p,"multiplayer");var after=visible(p);
        h.assertTrue(after.contains(id("multiplayer")) &&after.contains(id("multiplayer_trade")) &&after.contains(id("multiplayer_excavation")),"Unlocking reveals cooperative objectives, not only the parent");
        h.assertTrue(done(p,"multiplayer"),"Root remains an earned vanilla advancement");h.succeed();
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void spectatorsAndDuplicatedWorkersCannotEarnCooperativeExcavationAndChallengeNeedsAllActions(GameTestHelper h) {
        var a=player(h);var b=player(h);var observer=player(h);
        for(var p:List.of(a,b,observer))ModProgression.award(p,"multiplayer");
        MultiplayerProgression.excavation(List.of(a,a),true);
        h.assertFalse(done(a,"multiplayer_excavation"),"Repeated references to one worker do not make a group");
        MultiplayerProgression.excavation(List.of(a,b),true);
        h.assertTrue(done(a,"multiplayer_excavation") &&done(b,"multiplayer_perfect"),"Actual workers earn shared and perfect milestones");
        h.assertFalse(done(observer,"multiplayer_excavation"),"A viewer does not earn excavation credit");
        MultiplayerProgression.action(a,"trade");h.assertFalse(done(a,"multiplayer_expedition"),"Two activities are not the complete expedition");
        MultiplayerProgression.action(a,"vortex");h.assertTrue(done(a,"multiplayer_expedition"),"All three activities complete the challenge");
        h.assertFalse(done(b,"multiplayer_expedition"),"Challenge progression belongs to each player");h.succeed();
    }
}
