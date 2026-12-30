package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationProgress;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.PlayerState;
import java.util.function.Supplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {

    private ModAttachments() {}

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(
        NeoForgeRegistries.ATTACHMENT_TYPES,
        SpectrobesReforged.MODID
    );

    public static final Supplier<AttachmentType<PrizmodData>> PRIZMOD = ATTACHMENT_TYPES.register("prizmod", () ->
        AttachmentType.builder(PrizmodData::new)
            .serialize(PrizmodData.CODEC)
            .copyOnDeath() // recomendado para jugadores
            .build()
    );

    public static final Supplier<
        AttachmentType<ExcavationProgress>
    > EXCAVATION = ATTACHMENT_TYPES.register("excavation", () ->
        AttachmentType.builder(ExcavationProgress::new)
            .serialize(ExcavationProgress.CODEC)
            .copyOnDeath()
            .build()
    );

    /** Prism cubes already handed out for advancements, so each one arrives once even after death. */
    public static final Supplier<AttachmentType<java.util.Set<String>>> CUBE_GRANTS = ATTACHMENT_TYPES.register("cube_grants", () ->
        AttachmentType.<java.util.Set<String>>builder(() -> new java.util.HashSet<>())
            .serialize(com.mojang.serialization.Codec.STRING.listOf()
                .xmap(list -> (java.util.Set<String>) new java.util.HashSet<>(list), set -> new java.util.ArrayList<>(set)))
            .copyOnDeath()
            .build()
    );

    /** Who is out with the player, ability charge, scanner recharge and vortex pause; see {@link PlayerState}. */
    public static final Supplier<AttachmentType<PlayerState>> PLAYER = ATTACHMENT_TYPES.register("player", () ->
        AttachmentType.builder(PlayerState::new).serialize(PlayerState.CODEC).build()
    );

    /** On a field blast charge (a primed TNT): the player who placed it. Present only on those charges. */
    public static final Supplier<AttachmentType<java.util.UUID>> FIELD_BLAST = ATTACHMENT_TYPES.register("field_blast", () ->
        AttachmentType.builder(() -> new java.util.UUID(0, 0)).serialize(net.minecraft.core.UUIDUtil.CODEC).build()
    );

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}
