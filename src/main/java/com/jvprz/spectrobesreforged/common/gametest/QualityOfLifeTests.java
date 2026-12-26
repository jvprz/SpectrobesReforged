package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity;
import com.jvprz.spectrobesreforged.common.feature.progression.ModProgression;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.mojang.authlib.GameProfile;
import java.util.HashMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The /spectrobes commands and the collection advancements that read the Prizmod index. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class QualityOfLifeTests {

    private static ServerPlayer player(GameTestHelper h) {
        var p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), new GameProfile(UUID.randomUUID(), "QolTester"), ClientInformation.createDefault());
        p.connection = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "QolConnection")).connection;
        var pos = h.absolutePos(new BlockPos(1, 2, 1));
        p.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        p.setHealth(20);
        return p;
    }

    private static boolean done(ServerPlayer p, String key) {
        var holder = p.server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, key));
        return holder != null && p.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static int run(ServerPlayer p, String command) {
        try {
            return p.server.getCommands().getDispatcher().execute(command, p.createCommandSourceStack().withPermission(4));
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new AssertionError(command + ": " + e.getMessage(), e);
        }
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void collectionAdvancementsFollowThePrizmodIndex(GameTestHelper h) {
        var p = player(h);
        var seen = new HashMap<String, Integer>();
        seen.put("komainu", 0b001);
        seen.put("segu", 0b111);
        ModProgression.collections(p, seen);
        h.assertTrue(done(p, "colors"), "Three colors of one species complete the palette");
        h.assertFalse(done(p, "properties"), "Corona and Aurora alone are not all three properties");
        seen.put("harumi", 0b010);
        ModProgression.collections(p, seen);
        h.assertTrue(done(p, "properties"), "Adding a Flash species completes the properties");
        h.assertFalse(done(p, "collection"), "Three species are not the full collection");
        for (String key : SpectrobeSpeciesRegistry.keys()) seen.put(key, 1);
        ModProgression.collections(p, seen);
        h.assertTrue(done(p, "collection"), "Every Child species completes the collection");
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void spectrobesCommandTreeAndShortcutsAreRegistered(GameTestHelper h) {
        var p = player(h);
        var root = p.server.getCommands().getDispatcher().getRoot();
        for (String name : new String[] { "spectrobes", "givespectrobe", "spectrobehealth" })
            h.assertTrue(root.getChild(name) != null, "/" + name + " is registered");
        for (String sub : new String[] { "give", "heal", "info", "locate", "vortex" })
            h.assertTrue(root.getChild("spectrobes").getChild(sub) != null, "/spectrobes " + sub + " is registered");
        h.assertTrue(run(p, "spectrobes info") == 1, "info answers without a companion");
        h.assertTrue(run(p, "spectrobes give komainu 1") == 1, "give still works under the new tree");
        h.assertTrue(run(p, "spectrobes heal") == 1, "heal still works under the new tree");
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void vortexCommandsSpawnAndClear(GameTestHelper h) {
        var p = player(h);
        var area = new AABB(p.blockPosition()).inflate(24);
        h.assertTrue(run(p, "spectrobes vortex spawn blova") == 1, "spawn reports one vortex");
        h.assertTrue(h.getLevel().getEntitiesOfClass(KrawlVortexEntity.class, area).size() == 1, "A vortex appears near the caller");
        h.assertTrue(run(p, "spectrobes vortex clear 24") == 1, "clear reports the removed vortex");
        h.assertTrue(h.getLevel().getEntitiesOfClass(KrawlVortexEntity.class, area, KrawlVortexEntity::isAlive).isEmpty(), "No vortex is left");
        h.succeed();
    }
}
