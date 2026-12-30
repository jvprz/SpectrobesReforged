package com.jvprz.spectrobesreforged.common.content.item.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * How a fossil or mineral came out of the excavation table.
 *
 * @param cooperative dug by two or more players
 * @param crown       the perfect medal
 * @param automatic   cleaned by a field tool instead of by hand
 * @param integrity   integrity left, 0..100
 * @param seconds     time the dig took
 */
public record ExcavationResult(boolean cooperative, boolean crown, boolean automatic, int integrity, int seconds) {

    public static final Codec<ExcavationResult> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.BOOL.optionalFieldOf("cooperative", false).forGetter(ExcavationResult::cooperative),
        Codec.BOOL.optionalFieldOf("crown", false).forGetter(ExcavationResult::crown),
        Codec.BOOL.optionalFieldOf("automatic", false).forGetter(ExcavationResult::automatic),
        Codec.INT.optionalFieldOf("integrity", 0).forGetter(ExcavationResult::integrity),
        Codec.INT.optionalFieldOf("seconds", 0).forGetter(ExcavationResult::seconds)
    ).apply(i, ExcavationResult::new));

    public static final StreamCodec<ByteBuf, ExcavationResult> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.BOOL, ExcavationResult::cooperative,
        ByteBufCodecs.BOOL, ExcavationResult::crown,
        ByteBufCodecs.BOOL, ExcavationResult::automatic,
        ByteBufCodecs.VAR_INT, ExcavationResult::integrity,
        ByteBufCodecs.VAR_INT, ExcavationResult::seconds,
        ExcavationResult::new
    );
}
