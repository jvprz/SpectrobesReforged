package com.jvprz.spectrobesreforged.common.gametest;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.incubator.logic.IncubatorMusic;
import com.jvprz.spectrobesreforged.common.feature.excavation.*;
import com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class PerformanceRegressionTests {
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void sparseJukeboxSearchKeepsLegacyDistanceAndTieOrder(GameTestHelper h) {
        var level=h.getLevel();var origin=h.absolutePos(new BlockPos(12,3,12));
        for(var offset:new BlockPos[]{new BlockPos(3,0,0),new BlockPos(-3,0,0),new BlockPos(0,0,3),new BlockPos(0,0,-3),new BlockPos(0,3,0),new BlockPos(0,-3,0)}) {
            var pos=origin.offset(offset);
            level.setBlockAndUpdate(pos,Blocks.JUKEBOX.defaultBlockState());
            ((JukeboxBlockEntity)level.getBlockEntity(pos)).setItem(0,new ItemStack(Items.MUSIC_DISC_CAT));
        }
        for(int stage=0;stage<6;stage++) {
            BlockPos expected=null;double nearest=Double.MAX_VALUE;
            for(var candidate:BlockPos.betweenClosed(origin.offset(-16,-16,-16),origin.offset(16,16,16))) {
                double distance=candidate.distSqr(origin);
                if(distance>256 ||distance>=nearest ||!level.hasChunkAt(candidate))continue;
                if(level.getBlockEntity(candidate) instanceof JukeboxBlockEntity jukebox &&jukebox.getSongPlayer().isPlaying()) {
                    expected=candidate.immutable();nearest=distance;
                }
            }
            var actual=IncubatorMusic.findNearestPlayingJukebox(level,origin,16);
            h.assertTrue(expected!=null &&expected.equals(actual),"Same nearest playing jukebox and legacy tie order");
            level.setBlockAndUpdate(actual,Blocks.AIR.defaultBlockState());
        }
        h.assertTrue(IncubatorMusic.findNearestPlayingJukebox(level,origin,16)==null,"No playing jukebox produces no signal");
        h.succeed();
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void specimenCacheInvalidatesOnlyWhenItsSilhouetteChanges(GameTestHelper h) {
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        var menu=new ExcavationMenu(1,player.getInventory());
        int index=17;
        long initial=menu.specimenRevision();
        menu.applyCell(index,3);h.assertTrue(menu.specimenRevision()==initial,"Cover changes keep bounds cached");
        menu.applyCell(index,3|ExcavationPuzzle.FOSSIL);h.assertTrue(menu.specimenRevision()==initial+1,"New buried silhouette invalidates bounds");
        menu.applyCell(index,ExcavationPuzzle.FOSSIL);h.assertTrue(menu.specimenRevision()==initial+1,"Cleaning preserves the same bounds");
        menu.applyCell(index,0);h.assertTrue(menu.specimenRevision()==initial+2,"Removing a fossil cell invalidates bounds");
        h.succeed();
    }
}
