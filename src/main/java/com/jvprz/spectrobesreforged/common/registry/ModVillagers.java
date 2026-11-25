package com.jvprz.spectrobesreforged.common.registry;

import com.google.common.collect.ImmutableSet;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModVillagers {

    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(
        Registries.POINT_OF_INTEREST_TYPE,
        SpectrobesReforged.MODID
    );
    private static final DeferredRegister<VillagerProfession> PROFESSIONS = DeferredRegister.create(
        Registries.VILLAGER_PROFESSION,
        SpectrobesReforged.MODID
    );
    public static final DeferredHolder<PoiType, PoiType> EXCAVATION_SITE = POIS.register("excavation_table", () ->
        new PoiType(Set.copyOf(ModBlocks.EXCAVATION_TABLE.get().getStateDefinition().getPossibleStates()), 1, 1)
    );
    public static final DeferredHolder<VillagerProfession, VillagerProfession> EXCAVATOR = PROFESSIONS.register(
        "excavator",
        () ->
            new VillagerProfession(
                "spectrobesreforged.excavator",
                holder -> holder.is(EXCAVATION_SITE.getKey()),
                holder -> holder.is(EXCAVATION_SITE.getKey()),
                ImmutableSet.of(),
                ImmutableSet.of(),
                SoundEvents.VILLAGER_WORK_MASON
            )
    );

    public static void register(IEventBus bus) {
        POIS.register(bus);
        PROFESSIONS.register(bus);
    }

    private ModVillagers() {}
}
