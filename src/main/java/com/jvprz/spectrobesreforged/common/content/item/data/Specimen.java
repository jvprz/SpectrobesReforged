package com.jvprz.spectrobesreforged.common.content.item.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a raw specimen turns into once excavated.
 *
 * @param key    the fossil's species, or the mineral it yields ({@code coronium_a}); empty if not settled yet
 * @param family the mineral family of a raw mineral ({@code coronium}); empty for fossils or if unknown
 */
public record Specimen(String key, String family) {

    public static final Specimen EMPTY = new Specimen("", "");

    public static final Codec<Specimen> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.STRING.optionalFieldOf("key", "").forGetter(Specimen::key),
        Codec.STRING.optionalFieldOf("family", "").forGetter(Specimen::family)
    ).apply(i, Specimen::new));

    public static final StreamCodec<ByteBuf, Specimen> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.STRING_UTF8, Specimen::key,
        ByteBufCodecs.STRING_UTF8, Specimen::family,
        Specimen::new
    );

    public Specimen withKey(String value) {
        return new Specimen(value, family);
    }
}
