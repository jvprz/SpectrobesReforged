package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpeciesCries;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(
        Registries.SOUND_EVENT,
        SpectrobesReforged.MODID
    );

    public static final Supplier<SoundEvent> MINERAL_PICKUP = registerSound("mineral_pickup");
    public static final Supplier<SoundEvent> MINERAL_DELIVERY = registerSound("mineral_delivery");
    public static final Supplier<SoundEvent> SCANNER_EMPTY = registerSound("scanner_empty");
    public static final Supplier<SoundEvent> EXCAVATION_MUSIC = registerSound("excavation_music");
    /** The vortex raid's battle music, from art/music-synth/raid_music.py. */
    public static final Supplier<SoundEvent> RAID_MUSIC = registerSound("raid_music");

    public static final Supplier<SoundEvent> SPIKO_CRY = registerSound("entity.spiko.cry");
    public static final Supplier<SoundEvent> KOMAINU_CRY = registerSound("entity.komainu.cry");

    static {
        for (String key : SpeciesCries.KEYS)
            if (!key.equals("komainu") && !key.equals("spiko")) registerSound("entity." + key + ".cry");
    }

    public static final Supplier<SoundEvent> AWAKENING_COMPLETE = registerSound("awakening_complete");
    public static final Supplier<SoundEvent> AWAKENING_CUE = registerSound("awakening_cue");

    public static final Supplier<SoundEvent> SCANNER_OPEN = registerSound("scanner_open");

    /** Field excavation tools: drill, piton, blower, recovery, fire, water, vacuum, giga, blast_arm, blast_trigger. */
    public static final java.util.Map<String, Supplier<SoundEvent>> FIELD_TOOL = fieldTools();

    private static java.util.Map<String, Supplier<SoundEvent>> fieldTools() {
        var result = new java.util.HashMap<String, Supplier<SoundEvent>>();
        for (String tool : java.util.List.of("drill", "piton", "blower", "recovery", "fire", "water", "vacuum", "giga", "blast_arm", "blast_trigger"))
            result.put(tool, registerSound("field_tool." + tool));
        return java.util.Map.copyOf(result);
    }

    public static SoundEvent fieldTool(String tool) {
        return FIELD_TOOL.get(tool).get();
    }

    /** Synthesized effects from art/sfx-synth/synth_sfx.py, keyed by event name (e.g. "excavation.crack"). */
    public static final java.util.Map<String, Supplier<SoundEvent>> SFX = effects();

    private static java.util.Map<String, Supplier<SoundEvent>> effects() {
        var result = new java.util.HashMap<String, Supplier<SoundEvent>>();
        for (String name : java.util.List.of(
            "excavation.dig_soil", "excavation.dig_rock", "excavation.layer_break", "excavation.crack",
            "excavation.shatter", "excavation.repair", "excavation.blast", "excavation.warning",
            "excavation.complete", "excavation.perfect", "mineral.feed", "mineral.chroma",
            "spectrobe.stat_up", "vortex.deflect", "vortex.appear", "vortex.hum", "vortex.approach",
            "vortex.raid_start", "vortex.cleared", "vortex.failed", "vortex.vanish", "scanner.fossil", "scanner.mineral",
            "prizmod.open", "prizmod.close", "prizmod.page", "villager.excavator_work",
            "spectrobe.swing", "spectrobe.sweep", "spectrobe.hit", "spectrobe.smash", "spectrobe.charge", "spectrobe.charged", "spectrobe.deploy", "spectrobe.recall", "spectrobe.part", "spectrobe.evolve_glow", "spectrobe.evolve_flash",
            "heal.pod_start", "heal.team_healed", "heal.serum", "heal.revive", "ability.gorabore_charge", "ability.gorabore_rush", "ability.chawjaw_stoke", "ability.chawjaw_bite", "ability.turbinder_whirl", "ability.impact", "ability.hammerlash_wave", "hud.select", "hud.battle_in", "hud.battle_out", "hud.ability_ready"
        )) result.put(name, registerSound(name));
        return java.util.Map.copyOf(result);
    }

    public static SoundEvent sfx(String name) {
        return java.util.Objects.requireNonNull(SFX.get(name), name).get();
    }

    public static final Supplier<SoundEvent> KRAWL_IDLE = registerSound("entity.krawl.idle");

    public static final Supplier<SoundEvent> KRAWL_ATTACK = registerSound("entity.krawl.attack");

    public static final Supplier<SoundEvent> KRAWL_HURT = registerSound("entity.krawl.hurt");

    public static final Supplier<SoundEvent> KRAWL_DEATH = registerSound("entity.krawl.death");

    private static Supplier<SoundEvent> registerSound(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, name);

        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(net.neoforged.bus.api.IEventBus eventBus) {
        SOUNDS.register(eventBus);
    }

    private ModSounds() {}
}
