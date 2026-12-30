package com.jvprz.spectrobesreforged.common.content.item.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Where a raw specimen was dug up, which shapes its excavation board.
 *
 * @param terrain the covering layer ({@code ExcavationPuzzle} terrain), or -1 if not known yet
 * @param rock    the host rock ({@code ExcavationProfile} rock), or -1 if not known yet
 */
public record ExcavationSite(int terrain, int rock) {

    public static final ExcavationSite UNKNOWN = new ExcavationSite(-1, -1);

    public static final Codec<ExcavationSite> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.INT.optionalFieldOf("terrain", -1).forGetter(ExcavationSite::terrain),
        Codec.INT.optionalFieldOf("rock", -1).forGetter(ExcavationSite::rock)
    ).apply(i, ExcavationSite::new));

    public static final StreamCodec<ByteBuf, ExcavationSite> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, s -> s.terrain() + 1,
        ByteBufCodecs.VAR_INT, s -> s.rock() + 1,
        (terrain, rock) -> new ExcavationSite(terrain - 1, rock - 1)
    );

    public boolean knowsTerrain() {
        return terrain >= 0;
    }

    public boolean knowsRock() {
        return rock >= 0;
    }

    /** The terrain, or 0 when unknown. */
    public int terrainOrZero() {
        return Math.max(0, terrain);
    }

    /** The rock, or 0 when unknown. */
    public int rockOrZero() {
        return Math.max(0, rock);
    }

    /** This site with the unknown parts taken from {@code other}. */
    public ExcavationSite orElse(int otherTerrain, int otherRock) {
        return new ExcavationSite(knowsTerrain() ? terrain : otherTerrain, knowsRock() ? rock : otherRock);
    }
}
