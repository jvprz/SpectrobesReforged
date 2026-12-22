package com.jvprz.spectrobesreforged.common.feature.excavation;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
class SpecimenFramingTest {
    @Test void seededRotatedSpecimensHaveIdenticalBoundsUnderChangingCover() {
        var mask=ExcavationMasks.get("komainu");assertNotNull(mask);
        var untouched=mask.clone();
        for(int turns=0;turns<4;turns++)for(int seed=0;seed<12;seed++) {
            var rotated=ExcavationMasks.rotate(mask,turns);
            var placed=ExcavationMasks.place(rotated,seed);
            int[] cells=new int[placed.length];
            for(int i=0;i<cells.length;i++)cells[i]=(placed[i]?ExcavationPuzzle.FOSSIL:0)|3|32;
            var frame=SpecimenFraming.measure(mask,turns,i->cells[i]);
            assertNotNull(frame);
            int minX=51,minY=32,maxX=-1,maxY=-1;
            for(int i=0;i<placed.length;i++)if(placed[i]) {
                minX=Math.min(minX,i%51);maxX=Math.max(maxX,i%51);
                minY=Math.min(minY,i/51);maxY=Math.max(maxY,i/51);
            }
            assertEquals(minX,frame.buriedX());assertEquals(minY,frame.buriedY());
            int originalWidth=0,originalHeight=0;
            for(int i=0;i<rotated.length;i++)if(rotated[i]) {
                originalWidth=Math.max(originalWidth,i%32-frame.originalX()+1);
                originalHeight=Math.max(originalHeight,i/32-frame.originalY()+1);
            }
            assertEquals((maxX-minX+1F)/originalWidth,frame.scaleX());
            assertEquals((maxY-minY+1F)/originalHeight,frame.scaleY());
            for(int i=0;i<cells.length;i++)cells[i]&=ExcavationPuzzle.FOSSIL;
            assertEquals(frame,SpecimenFraming.measure(mask,turns,i->cells[i]));
        }
        assertArrayEquals(untouched,mask);
        assertNull(SpecimenFraming.measure(mask,0,i->0));
    }
}
