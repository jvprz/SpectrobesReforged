package com.jvprz.spectrobesreforged.common.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** World/server-owned balance. NeoForge synchronizes this SERVER config to connecting clients. */
public final class Config {

    private Config() {}

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    // After 0.9.0-beta: renamed discoverySeconds, cooldownSeconds and vortexSpeed so that existing worlds drop the old,
    // much faster pacing (20 s checks, 1 min pause, 5 blocks/s) and pick up the new defaults.
    static {
        B.translation("spectrobesreforged.configuration.vortices").push("vortices");
    }

    public static final ModConfigSpec.BooleanValue NATURAL_VORTICES = B.translation(
        "spectrobesreforged.configuration.naturalVortices"
    )
        .comment("Enable natural vortex discovery. Summoned vortices remain available.")
        .define("naturalVortices", true);
    public static final ModConfigSpec.IntValue DISCOVERY_SECONDS = B.translation(
        "spectrobesreforged.configuration.discoverySeconds"
    )
        .comment("Seconds between eligible discovery checks, at 20 TPS.")
        .defineInRange("discoveryIntervalSeconds", 60, 5, 600);
    public static final ModConfigSpec.DoubleValue DISCOVERY_CHANCE = B.translation(
        "spectrobesreforged.configuration.discoveryChance"
    )
        .comment("Attempt probability for each eligible check, from 0 to 1.")
        .defineInRange("discoveryChance", 0.5, 0, 1);
    public static final ModConfigSpec.IntValue COOLDOWN_SECONDS = B.translation(
        "spectrobesreforged.configuration.cooldownSeconds"
    )
        .comment("Personal pause after discovery or a finished/cancelled encounter.")
        .defineInRange("discoveryCooldownSeconds", 300, 0, 3600);
    public static final ModConfigSpec.DoubleValue SPEED = B.translation("spectrobesreforged.configuration.vortexSpeed")
        .comment("Vortex speed in blocks per second on clear level terrain, at 20 TPS.")
        .defineInRange("chaseSpeed", 3.5, 0.5, 10.0);
    public static final ModConfigSpec.IntValue MAX_VORTICES = B.translation(
        "spectrobesreforged.configuration.maxVortices"
    )
        .comment(
            "Loaded vortices per dimension before natural discovery stops; includes active encounters. Does not remove existing entities."
        )
        .defineInRange("maxVortices", 32, 1, 256);
    public static final ModConfigSpec.IntValue SAFE_RADIUS = B.translation(
        "spectrobesreforged.configuration.safeRadius"
    )
        .comment(
            "Blocks around a player's respawn point (bed or anchor) where natural vortices never appear and vortices stop chasing that player. 0 disables it."
        )
        .defineInRange("safeRadius", 48, 0, 256);
    public static final ModConfigSpec.DoubleValue DAY_DISCOVERY_MULTIPLIER = B.translation(
        "spectrobesreforged.configuration.dayDiscoveryMultiplier"
    )
        .comment("Multiplies the attempt chance during the day; night and thunderstorms keep the full chance.")
        .defineInRange("dayDiscoveryMultiplier", 0.5, 0, 1);
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> VORTEX_DIMENSIONS = B.translation(
        "spectrobesreforged.configuration.vortexDimensions"
    )
        .comment("Dimensions where vortices are discovered naturally. Summoned vortices work anywhere.")
        .defineListAllowEmpty("vortexDimensions", java.util.List.of("minecraft:overworld"), () -> "minecraft:overworld",
            Config::validId);
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> VORTEX_BIOME_BLACKLIST = B.translation(
        "spectrobesreforged.configuration.vortexBiomeBlacklist"
    )
        .comment("Biome ids or #tags where vortices are never discovered naturally. Summoned vortices are unaffected.")
        .defineListAllowEmpty("vortexBiomeBlacklist", java.util.List.of(), () -> "minecraft:mushroom_fields",
            value -> value instanceof String s && validId(s.startsWith("#") ? s.substring(1) : s));

    static {
        B.pop();
    }

    static {
        B.translation("spectrobesreforged.configuration.battle").push("battle");
    }

    public static final ModConfigSpec.DoubleValue TYPE_ADVANTAGE = B.translation(
        "spectrobesreforged.configuration.typeAdvantage"
    )
        .comment("Damage multiplier against the element this one beats (Corona > Aurora > Flash > Corona).")
        .defineInRange("typeAdvantage", 1.5, 1.0, 4.0);
    public static final ModConfigSpec.DoubleValue TYPE_DISADVANTAGE = B.translation(
        "spectrobesreforged.configuration.typeDisadvantage"
    )
        .comment("Damage multiplier against the element that beats this one.")
        .defineInRange("typeDisadvantage", 0.67, 0.1, 1.0);
    public static final ModConfigSpec.DoubleValue KRAWL_POWER = B.translation(
        "spectrobesreforged.configuration.krawlPower"
    )
        .comment("How hard Krawl hit Spectrobes compared to players, before Attack against Defense and the element match-up.")
        .defineInRange("krawlPower", 0.6, 0.05, 5.0);
    public static final ModConfigSpec.DoubleValue SPECTROBE_POWER = B.translation(
        "spectrobesreforged.configuration.spectrobePower"
    )
        .comment("Power of a Spectrobe's basic hit before Attack against Defense and the element match-up.")
        .defineInRange("spectrobePower", 2.4, 0.1, 20.0);
    public static final ModConfigSpec.IntValue REST_BETWEEN_MOVES = B.translation(
        "spectrobesreforged.configuration.restBetweenMoves"
    )
        .comment("Ticks a team Spectrobe waits after each move.")
        .defineInRange("restBetweenMovesTicks", 30, 0, 200);
    public static final ModConfigSpec.IntValue CHARGE_PER_HIT = B.translation(
        "spectrobesreforged.configuration.chargePerHit"
    )
        .comment("Ability charge (out of 100) each player hit on a Krawl adds.")
        .defineInRange("abilityChargePerHit", 12, 0, 100);
    public static final ModConfigSpec.IntValue CHARGE_PER_SPEED = B.translation(
        "spectrobesreforged.configuration.chargePerSpeed"
    )
        .comment("Extra ability charge per hit for each point of the fighter's charge speed.")
        .defineInRange("abilityChargePerSpeedPoint", 3, 0, 50);

    static {
        B.pop();
    }

    static {
        B.translation("spectrobesreforged.configuration.server").push("server");
    }

    public static final ModConfigSpec.BooleanValue LOG_TRADES = B.translation(
        "spectrobesreforged.configuration.logTrades"
    )
        .comment("Write one line to the server log for every completed Prizmod trade.")
        .define("logTrades", true);

    static {
        B.pop();
    }

    static {
        B.translation("spectrobesreforged.configuration.companions").push("companions");
    }

    public static final ModConfigSpec.BooleanValue LIVING_COMPANIONS = B.translation(
        "spectrobesreforged.configuration.livingCompanions"
    )
        .comment(
            "Experimental companion behavior: curiosity, nearby strolls, brief child greetings, mineral attention and smoother following."
        )
        .define("livingCompanions", true);
    public static final ModConfigSpec.BooleanValue FETCH_MINERALS = B.translation(
        "spectrobesreforged.configuration.fetchMinerals"
    )
        .comment("Collect nearby clean feeding minerals, carry them for the owner and eat one if ignored.")
        .define("fetchMinerals", true);
    public static final ModConfigSpec.IntValue MINERAL_PATIENCE = B.translation(
        "spectrobesreforged.configuration.mineralPatience"
    )
        .comment("Seconds spent waiting near a living owner before eating a fetched mineral.")
        .defineInRange("mineralPatienceSeconds", 30, 10, 300);

    public static final ModConfigSpec.IntValue SCAN_COOLDOWN_SECONDS=B
        .translation("spectrobesreforged.configuration.scanCooldownSeconds")
        .comment("Seconds between successful child scans, including the scan animation.")
        .defineInRange("scanCooldownSeconds",8,0,60);
    public static int scanCooldownTicks() { return get(SCAN_COOLDOWN_SECONDS)*20; }

    public static boolean fetchMinerals() {
        return get(FETCH_MINERALS);
    }

    public static int mineralPatienceTicks() {
        return get(MINERAL_PATIENCE) * 20;
    }

    public static boolean livingCompanions() {
        return get(LIVING_COMPANIONS);
    }

    static {
        B.pop();
    }

    public static final ModConfigSpec SPEC = B.build();

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static boolean naturalVortices() {
        return get(NATURAL_VORTICES);
    }

    public static int discoveryTicks() {
        return get(DISCOVERY_SECONDS) * 20;
    }

    public static double discoveryChance() {
        return get(DISCOVERY_CHANCE);
    }

    public static int cooldownTicks() {
        return get(COOLDOWN_SECONDS) * 20;
    }

    public static double vortexSpeed() {
        return get(SPEED) / 20.0;
    }

    public static int maxVortices() {
        return get(MAX_VORTICES);
    }

    public static int safeRadius() {
        return get(SAFE_RADIUS);
    }

    public static double dayDiscoveryMultiplier() {
        return get(DAY_DISCOVERY_MULTIPLIER);
    }

    public static java.util.List<? extends String> vortexDimensions() {
        return get(VORTEX_DIMENSIONS);
    }

    public static java.util.List<? extends String> vortexBiomeBlacklist() {
        return get(VORTEX_BIOME_BLACKLIST);
    }

    public static float typeAdvantage() {
        return get(TYPE_ADVANTAGE).floatValue();
    }

    public static float typeDisadvantage() {
        return get(TYPE_DISADVANTAGE).floatValue();
    }

    public static float krawlPower() {
        return get(KRAWL_POWER).floatValue();
    }

    public static float spectrobePower() {
        return get(SPECTROBE_POWER).floatValue();
    }

    public static int restBetweenMoves() {
        return get(REST_BETWEEN_MOVES);
    }

    public static int chargePerHit() {
        return get(CHARGE_PER_HIT);
    }

    public static int chargePerSpeed() {
        return get(CHARGE_PER_SPEED);
    }

    public static boolean logTrades() {
        return get(LOG_TRADES);
    }

    /** A namespaced id such as minecraft:overworld. */
    private static boolean validId(Object value) {
        return value instanceof String s && net.minecraft.resources.ResourceLocation.tryParse(s) != null;
    }
}
