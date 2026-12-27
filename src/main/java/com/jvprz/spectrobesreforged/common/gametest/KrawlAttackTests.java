package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.SludgeBomb;
import com.jvprz.spectrobesreforged.common.feature.krawl.KrawlRegistry;
import com.jvprz.spectrobesreforged.common.feature.krawl.ai.KrawlAttack;
import com.jvprz.spectrobesreforged.common.feature.krawl.factory.KrawlFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Swarmec's bombs and Plasova's ranged attack. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class KrawlAttackTests {

    private static void floor(GameTestHelper h, int length) {
        // A clear stone strip, so the template's own blocks do not get in the way.
        for (int x = 0; x <= length; x++)
            for (int z = 0; z <= 4; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE.defaultBlockState());
                for (int y = 2; y <= 6; y++) h.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
            }
    }

    private static KrawlEntity krawl(GameTestHelper h, String key, int x) {
        var mob = KrawlFactory.create(h.getLevel(), KrawlRegistry.getByKey(key));
        var pos = h.absolutePos(new BlockPos(x, 2, 2));
        mob.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, -90, 0);
        h.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static Pig target(GameTestHelper h, int x) {
        var pig = EntityType.PIG.create(h.getLevel());
        var pos = h.absolutePos(new BlockPos(x, 2, 2));
        pig.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        pig.setNoAi(true);
        h.getLevel().addFreshEntity(pig);
        return pig;
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void attackStylesComeFromTheData(GameTestHelper h) {
        h.assertTrue(KrawlAttack.of(KrawlRegistry.getByKey("swarmec").ai().type()) == KrawlAttack.BOMBER, "Swarmec throws bombs");
        h.assertTrue(KrawlAttack.of(KrawlRegistry.getByKey("plasova").ai().type()) == KrawlAttack.RANGED, "Plasova shoots");
        h.assertTrue(KrawlAttack.of(KrawlRegistry.getByKey("petrova").ai().type()) == KrawlAttack.SLAM, "Petrova slams");
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 140)
    public static void swarmecBombLandsAtTheTargetAndExplodesWithoutHurtingKrawl(GameTestHelper h) {
        floor(h, 10);
        var swarmec = krawl(h, "swarmec", 1);
        swarmec.setNoAi(true);
        var ally = krawl(h, "blova", 8);
        ally.setNoAi(true);
        var pig = target(h, 8);
        var bomb = SludgeBomb.lob(swarmec, pig);
        h.assertTrue(bomb != null, "The bomb is thrown");
        h.runAfterDelay(30, () -> {
            h.assertTrue(bomb.armed() && bomb.isAlive(), "The bomb has landed and is fizzing");
            h.assertTrue(bomb.distanceTo(pig) < 1.8, "It lands at the target's feet (" + bomb.distanceTo(pig) + " bomb=" + bomb.position().subtract(swarmec.position()) + " pig=" + pig.position().subtract(swarmec.position()) + ")");
            h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "Landing does no damage by itself");
        });
        h.runAfterDelay(30 + SludgeBomb.FUSE_TICKS + 5, () -> {
            h.assertTrue(bomb.isRemoved(), "The bomb has exploded");
            h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "The explosion hurts the target");
            h.assertTrue(ally.getHealth() == ally.getMaxHealth(), "Bombs never hurt other Krawl");
            h.succeed();
        });
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void bombDamageFadesTowardsTheEdge(GameTestHelper h) {
        h.assertTrue(SludgeBomb.damageAt(10, 0) == 10, "Full damage at the centre");
        h.assertTrue(Math.abs(SludgeBomb.damageAt(10, SludgeBomb.RADIUS) - 10 * SludgeBomb.EDGE_DAMAGE) < 1e-4, "Reduced damage at the edge");
        h.assertTrue(SludgeBomb.damageAt(10, 1) > SludgeBomb.damageAt(10, 2), "Closer hurts more");
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 120)
    public static void plasovaBacksAwayFromACloseTarget(GameTestHelper h) {
        floor(h, 14);
        var plasova = krawl(h, "plasova", 6);
        var pig = target(h, 4);
        plasova.setTarget(pig);
        double before = plasova.distanceTo(pig);
        h.runAfterDelay(80, () -> {
            h.assertTrue(plasova.distanceTo(pig) > before + 1, "Plasova keeps its distance (" + before + " -> " + plasova.distanceTo(pig) + " pigHp=" + pig.getHealth() + " target=" + plasova.getTarget() + " nav=" + plasova.getNavigation().isDone() + " anim=" + plasova.isAttackingAnimation() + ")");
            h.succeed();
        });
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void waveLeadersAreBiggerAndStronger(GameTestHelper h) {
        floor(h, 6);
        var follower = krawl(h, "swar", 1);
        var leader = KrawlFactory.create(h.getLevel(), KrawlRegistry.getByKey("swar"));
        leader.setLeader(true);
        var pos = h.absolutePos(new BlockPos(4, 2, 2));
        leader.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        h.getLevel().addFreshEntity(leader);
        h.assertTrue(leader.getBbHeight() > follower.getBbHeight() * 1.3, "The leader's hitbox is bigger");
        h.assertTrue(leader.getMaxHealth() > follower.getMaxHealth() * 1.5, "The leader has more health");
        h.assertTrue(leader.attackDamage() > follower.attackDamage(), "The leader hits harder");
        var saved = new net.minecraft.nbt.CompoundTag();
        leader.saveWithoutId(saved);
        var reloaded = KrawlFactory.create(h.getLevel(), KrawlRegistry.getByKey("swar"));
        reloaded.load(saved);
        h.assertTrue(reloaded.isLeader() && reloaded.getMaxHealth() == leader.getMaxHealth(), "Leaders stay leaders after a reload");
        h.succeed();
    }
}
