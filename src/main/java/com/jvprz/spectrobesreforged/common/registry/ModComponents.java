package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.data.ExcavationResult;
import com.jvprz.spectrobesreforged.common.content.item.data.ExcavationSite;
import com.jvprz.spectrobesreforged.common.content.item.data.Specimen;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.component.BundleContents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item data components of the mod. */
public final class ModComponents {

    private ModComponents() {}

    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(
        Registries.DATA_COMPONENT_TYPE,
        SpectrobesReforged.MODID
    );

    /** What a mineral pouch holds; same format as a bundle's contents, with its own larger capacity. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BundleContents>> MINERAL_POUCH =
        COMPONENTS.registerComponentType("mineral_pouch", builder ->
            builder.persistent(BundleContents.CODEC).networkSynchronized(BundleContents.STREAM_CODEC).cacheEncoding()
        );

    /** What a raw fossil or mineral turns into once excavated. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Specimen>> SPECIMEN =
        COMPONENTS.registerComponentType("specimen", builder ->
            builder.persistent(Specimen.CODEC).networkSynchronized(Specimen.STREAM_CODEC).cacheEncoding()
        );

    /** Where a raw specimen was dug up. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ExcavationSite>> EXCAVATION_SITE =
        COMPONENTS.registerComponentType("excavation_site", builder ->
            builder.persistent(ExcavationSite.CODEC).networkSynchronized(ExcavationSite.STREAM_CODEC).cacheEncoding()
        );

    /** A dig left half done at the excavation table: the board, its stats and who helped. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompoundTag>> EXCAVATION_BOARD =
        COMPONENTS.registerComponentType("excavation_board", builder ->
            builder.persistent(CompoundTag.CODEC).networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
        );

    /** How a fossil or mineral came out of the excavation table. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ExcavationResult>> EXCAVATION_RESULT =
        COMPONENTS.registerComponentType("excavation_result", builder ->
            builder.persistent(ExcavationResult.CODEC).networkSynchronized(ExcavationResult.STREAM_CODEC).cacheEncoding()
        );

    /** Water carried by a fluid field tool. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FIELD_WATER =
        COMPONENTS.registerComponentType("field_water", builder ->
            builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT)
        );

    /** The element of the fossil a mystery skull came from (a {@code SpectrobeType} name). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> STONE_ELEMENT =
        COMPONENTS.registerComponentType("stone_element", builder ->
            builder.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8)
        );

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }
}
