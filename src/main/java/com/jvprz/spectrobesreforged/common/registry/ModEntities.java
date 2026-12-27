package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.PlasovaScreen;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlHazard;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {

    private ModEntities() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(
        Registries.ENTITY_TYPE,
        SpectrobesReforged.MODID
    );

    public static final DeferredHolder<EntityType<?>, EntityType<SpectrobeEntity>> SPECTROBE = ENTITIES.register(
        "spectrobe",
        () -> EntityType.Builder.of(SpectrobeEntity::new, MobCategory.CREATURE).sized(0.7f, 0.9f).build("spectrobe")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<com.jvprz.spectrobesreforged.common.content.entity.krawl.SludgeBomb>> SLUDGE_BOMB =
        ENTITIES.register("sludge_bomb", () -> EntityType.Builder.<com.jvprz.spectrobesreforged.common.content.entity.krawl.SludgeBomb>of(
            com.jvprz.spectrobesreforged.common.content.entity.krawl.SludgeBomb::new, MobCategory.MISC)
            .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave().build("sludge_bomb"));
    public static final DeferredHolder<EntityType<?>, EntityType<KrawlHazard>> SPORES = hazard("spores");

    private static DeferredHolder<EntityType<?>, EntityType<KrawlHazard>> hazard(String id) {
        return ENTITIES.register(id, () -> EntityType.Builder.<KrawlHazard>of(KrawlHazard::new, MobCategory.MISC)
            .sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(2).noSave().build(id));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<PlasovaScreen>> PLASOVA_SCREEN = ENTITIES.register(
        "plasova_screen", () -> EntityType.Builder.<PlasovaScreen>of(PlasovaScreen::new, MobCategory.MISC)
            .sized(0.55F, 0.35F).clientTrackingRange(6).updateInterval(1).noSave().build("plasova_screen")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<KrawlEntity>> KRAWL = ENTITIES.register("krawl", () ->
        EntityType.Builder.of(KrawlEntity::new, MobCategory.MONSTER).sized(0.8f, 0.8f).build("krawl")
    );

    public static final DeferredHolder<EntityType<?>, EntityType<KrawlVortexEntity>> KRAWL_VORTEX = ENTITIES.register(
        "krawl_vortex",
        () ->
            EntityType.Builder.<KrawlVortexEntity>of(KrawlVortexEntity::new, MobCategory.MISC)
                .sized(1.6F, 2.7F)
                .clientTrackingRange(8)
                .updateInterval(3)
                .fireImmune()
                .build("krawl_vortex")
    );

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
