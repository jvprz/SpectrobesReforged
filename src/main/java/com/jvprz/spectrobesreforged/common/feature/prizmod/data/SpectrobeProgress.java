package com.jvprz.spectrobesreforged.common.feature.prizmod.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Additive save field; old collections receive neutral training/quality defaults. */
public record SpectrobeProgress(int xp, boolean crown, int quality, int battles, boolean cooperative, int seeds, String awakenedById, String awakenedByName) {
    public static final SpectrobeProgress EMPTY = new SpectrobeProgress(0, false, -1, 0);
    public static final Codec<SpectrobeProgress> CODEC = RecordCodecBuilder.create(i ->
        i
            .group(
                Codec.INT.optionalFieldOf("xp", 0).forGetter(SpectrobeProgress::xp),
                Codec.BOOL.optionalFieldOf("crown", false).forGetter(SpectrobeProgress::crown),
                Codec.INT.optionalFieldOf("quality", -1).forGetter(SpectrobeProgress::quality),
                Codec.INT.optionalFieldOf("battles", 0).forGetter(SpectrobeProgress::battles),
                Codec.BOOL.optionalFieldOf("cooperative", false).forGetter(SpectrobeProgress::cooperative),
                Codec.INT.optionalFieldOf("seeds", 0).forGetter(SpectrobeProgress::seeds),
                Codec.STRING.optionalFieldOf("awakenedById", "").forGetter(SpectrobeProgress::awakenedById),
                Codec.STRING.optionalFieldOf("awakenedByName", "").forGetter(SpectrobeProgress::awakenedByName)
            )
            .apply(i, SpectrobeProgress::new)
    );

    public SpectrobeProgress(int xp,boolean crown,int quality,int battles,boolean cooperative,int seeds) {
        this(xp,crown,quality,battles,cooperative,seeds,"","");
    }
    public SpectrobeProgress withAwakener(java.util.UUID id,String name) {
        if(!awakenedById.isEmpty())return this;
        return new SpectrobeProgress(xp,crown,quality,battles,cooperative,seeds,id.toString(),name);
    }
    public SpectrobeProgress(int xp, boolean crown, int quality, int battles, boolean cooperative) {
        this(xp, crown, quality, battles, cooperative, 0);
    }

    public SpectrobeProgress(int xp, boolean crown, int quality, int battles) {
        this(xp, crown, quality, battles, false);
    }

    public SpectrobeProgress {
        xp = Math.clamp(xp, 0, 10000000);
        quality = Math.clamp(quality, -1, 100);
        crown = crown || quality == 100;
        battles = Math.max(0, battles);
        seeds = Math.clamp(seeds, 0, 100);
        awakenedById=awakenedById==null?"":awakenedById;
        awakenedByName=awakenedByName==null?"":awakenedByName.substring(0,Math.min(64,awakenedByName.length()));
    }

    public SpectrobeProgress withXp(int value) {
        return new SpectrobeProgress(value, crown, quality, battles, cooperative, seeds, awakenedById, awakenedByName);
    }

    public SpectrobeProgress withCrown() {
        return new SpectrobeProgress(xp, true, quality, battles, cooperative, seeds, awakenedById, awakenedByName);
    }

    public SpectrobeProgress withCooperative() {
        return new SpectrobeProgress(xp, crown, quality, battles, true, seeds, awakenedById, awakenedByName);
    }

    public SpectrobeProgress withSeeds(int value) {
        return new SpectrobeProgress(xp, crown, quality, battles, cooperative, value, awakenedById, awakenedByName);
    }

    public SpectrobeProgress withBattles(int value) {
        return new SpectrobeProgress(xp, crown, quality, value, cooperative, seeds, awakenedById, awakenedByName);
    }

    public SpectrobeProgress won() {
        return new SpectrobeProgress(xp, crown, quality, Math.min(1000000, battles + 1), cooperative, seeds, awakenedById, awakenedByName);
    }
}
