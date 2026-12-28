package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import net.minecraft.core.component.DataComponentType;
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

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }
}
