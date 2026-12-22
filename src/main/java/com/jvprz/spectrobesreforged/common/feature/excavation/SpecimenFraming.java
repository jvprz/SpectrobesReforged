package com.jvprz.spectrobesreforged.common.feature.excavation;

import java.util.function.IntUnaryOperator;

/** Immutable drawing bounds; cover, dust and damage do not alter the buried silhouette. */
public record SpecimenFraming(int originalX,int originalY,int buriedX,int buriedY,float scaleX,float scaleY) {
    public static SpecimenFraming measure(boolean[] original,int turns,IntUnaryOperator cells) {
        if(original==null)return null;
        if(turns!=0)original=ExcavationMasks.rotate(original,turns);
        int originalX=ExcavationPuzzle.LEGACY_WIDTH,originalY=ExcavationPuzzle.HEIGHT;
        int buriedX=ExcavationPuzzle.WIDTH,buriedY=ExcavationPuzzle.HEIGHT;
        int originalRight=-1,originalBottom=-1,buriedRight=-1,buriedBottom=-1;
        for(int i=0;i<ExcavationPuzzle.CELLS;i++) {
            if(i<original.length &&original[i]) {
                originalRight=Math.max(originalRight,i%32);originalBottom=Math.max(originalBottom,i/32);
                originalX=Math.min(originalX,i%32);originalY=Math.min(originalY,i/32);
            }
            if((cells.applyAsInt(i)&ExcavationPuzzle.FOSSIL)!=0) {
                buriedRight=Math.max(buriedRight,i%ExcavationPuzzle.WIDTH);
                buriedBottom=Math.max(buriedBottom,i/ExcavationPuzzle.WIDTH);
                buriedX=Math.min(buriedX,i%ExcavationPuzzle.WIDTH);buriedY=Math.min(buriedY,i/ExcavationPuzzle.WIDTH);
            }
        }
        if(buriedX==ExcavationPuzzle.WIDTH ||originalX==ExcavationPuzzle.LEGACY_WIDTH)return null;
        return new SpecimenFraming(originalX,originalY,buriedX,buriedY,
                (buriedRight-buriedX+1F)/(originalRight-originalX+1),
                (buriedBottom-buriedY+1F)/(originalBottom-originalY+1));
    }
}
