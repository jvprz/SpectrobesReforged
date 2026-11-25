package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, SpectrobesReforged.MODID);

    public static final Supplier<SoundEvent> MINERAL_PICKUP = registerSound("mineral_pickup");
    public static final Supplier<SoundEvent> MINERAL_DELIVERY = registerSound("mineral_delivery");
    public static final Supplier<SoundEvent> SCANNER_EMPTY = registerSound("scanner_empty");
    public static final Supplier<SoundEvent> EXCAVATION_MUSIC = registerSound("excavation_music");

    public static final Supplier<SoundEvent> SPIKO_CRY = registerSound("entity.spiko.cry");
    public static final Supplier<SoundEvent> KOMAINU_CRY = registerSound("entity.komainu.cry");

    public static final Supplier<SoundEvent> AWAKENING_COMPLETE = registerSound("awakening_complete");
    public static final Supplier<SoundEvent> AWAKENING_CUE = registerSound("awakening_cue");
    public static final Supplier<SoundEvent> VORTEX_AMBIENT = registerSound("vortex_ambient");

    public static final Supplier<SoundEvent> BATTLE_START = registerSound("battle_start");
    public static final Supplier<SoundEvent> BATTLE_END = registerSound("battle_end");

    public static final Supplier<SoundEvent> SCANNER_OPEN =
            registerSound("scanner_open");

    public static final Supplier<SoundEvent> SCANNER_FOUND =
            registerSound("scanner_found");

    public static final Supplier<SoundEvent> KRAWL_IDLE =
            registerSound("entity.krawl.idle");

    public static final Supplier<SoundEvent> KRAWL_ATTACK =
            registerSound("entity.krawl.attack");

    public static final Supplier<SoundEvent> KRAWL_HURT =
            registerSound("entity.krawl.hurt");

    public static final Supplier<SoundEvent> KRAWL_DEATH =
            registerSound("entity.krawl.death");

    private static Supplier<SoundEvent> registerSound(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, name);

        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(net.neoforged.bus.api.IEventBus eventBus) {
        SOUNDS.register(eventBus);
    }

    private ModSounds() {}
}