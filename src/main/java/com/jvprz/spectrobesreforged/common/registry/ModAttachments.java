package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.attachment.AttachmentType;

import java.util.function.Supplier;

public final class ModAttachments {
    private ModAttachments() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SpectrobesReforged.MODID);

    public static final Supplier<AttachmentType<PrizmodData>> PRIZMOD =
            ATTACHMENT_TYPES.register("prizmod",
                    () -> AttachmentType.builder(PrizmodData::new)
                            .serialize(PrizmodData.CODEC)
                            .copyOnDeath() // recomendado para jugadores
                            .build()
            );

    public static final Supplier<AttachmentType<com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationProgress>> EXCAVATION =
            ATTACHMENT_TYPES.register("excavation", () -> AttachmentType.builder(com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationProgress::new)
                    .serialize(com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationProgress.CODEC).copyOnDeath().build());

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}
