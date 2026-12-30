package com.jvprz.spectrobesreforged.common.registry;

import com.jvprz.spectrobesreforged.common.content.item.data.ExcavationSite;
import com.jvprz.spectrobesreforged.common.content.item.data.Specimen;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.*;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationDeposits;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeType;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    private ModItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SpectrobesReforged.MODID);

    static {
        ModMineralLoot.register(ITEMS);
        // Registry aliases migrate saved stacks without registering duplicate gameplay items.
        for (var alias : java.util.Map.of(
            "uranium",
            "aurorium_s",
            "chrome",
            "flashium_s",
            "evolve",
            "evolve_m",
            "titanium_plate",
            "titanium"
        ).entrySet())
            ITEMS.addAlias(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, alias.getKey()),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                    SpectrobesReforged.MODID,
                    alias.getValue()
                )
            );
    }

    /** Separate components ready for future table recipes; the table still supplies its tools. */
    public static final java.util.Map<String, DeferredItem<Item>> EXCAVATION_TOOLS = excavationTools();

    private static java.util.Map<String, DeferredItem<Item>> excavationTools() {
        var result = new java.util.LinkedHashMap<String, DeferredItem<Item>>();
        for (String tool : List.of(
            "drill",
            "blower",
            "recovery",
            "piton",
            "fire",
            "water",
            "blower_s",
            "vacuum",
            "giga",
            "blast"
        )) {
            result.put(
                tool,
                ITEMS.register(
                    "excavation_" + tool,
                    () ->
                        switch (tool) {
                            case "drill" -> new FieldMiningToolItem(false);
                            case "piton" -> new FieldMiningToolItem(true);
                            case "blower" -> new BlowerItem();
                            case "blower_s" -> new BlowerItem(true);
                            case "fire" -> new FluidFieldToolItem(FluidFieldToolItem.Kind.FIRE);
                            case "water" -> new FluidFieldToolItem(FluidFieldToolItem.Kind.WATER);
                            case "vacuum" -> new FluidFieldToolItem(FluidFieldToolItem.Kind.VACUUM);
                            case "recovery" -> new RecoveryFieldToolItem();
                            case "giga" -> new ExtractionFieldToolItem(false);
                            case "blast" -> new ExtractionFieldToolItem(true);
                            default -> throw new IllegalArgumentException(tool);
                        }
                )
            );
        }
        return java.util.Collections.unmodifiableMap(result);
    }

    public static final DeferredItem<BlockItem> EXCAVATION_TABLE = ITEMS.registerSimpleBlockItem(
        "excavation_table",
        ModBlocks.EXCAVATION_TABLE
    );
    public static final DeferredItem<BlockItem> HEALING_POD = ITEMS.registerSimpleBlockItem(
        "healing_pod",
        ModBlocks.HEALING_POD
    );
    public static final DeferredItem<Item> RAW_CORONA_FOSSIL = ITEMS.register("raw_corona_fossil", () ->
        new RawFossilItem(SpectrobeType.CORONA, new Item.Properties())
    );
    public static final DeferredItem<Item> RAW_AURORA_FOSSIL = ITEMS.register("raw_aurora_fossil", () ->
        new RawFossilItem(SpectrobeType.AURORA, new Item.Properties())
    );
    public static final DeferredItem<Item> RAW_FLASH_FOSSIL = ITEMS.register("raw_flash_fossil", () ->
        new RawFossilItem(SpectrobeType.FLASH, new Item.Properties())
    );

    /** Portable specimens distinguish element and host; grade is stored on each stack. */
    public static final java.util.Map<String, DeferredItem<Item>> RAW_ELEMENTAL_MINERALS = rawElementalMinerals();

    private static java.util.Map<String, DeferredItem<Item>> rawElementalMinerals() {
        var result = new java.util.LinkedHashMap<String, DeferredItem<Item>>();
        for (String id : List.of(
            "raw_coronium_mineral",
            "raw_aurorium_mineral",
            "raw_flashium_mineral",
            "ice_raw_flashium_mineral",
            "sand_raw_coronium_mineral",
            "red_sand_raw_coronium_mineral",
            "mud_raw_aurorium_mineral"
        )) {
            result.put(
                id,
                ITEMS.register(id, () -> {
                    String family = SpectrobeType.ofMineral(id, SpectrobeType.FLASH).mineral();
                    var properties = new Item.Properties().component(ModComponents.SPECIMEN.get(), new Specimen("", family));
                    int terrain = id.startsWith("ice_") ? 2 : id.startsWith("sand_") || id.startsWith("red_sand_") ? 1
                        : id.startsWith("mud_") ? 5 : -1;
                    int rock = id.startsWith("sand_") ? 2 : id.startsWith("red_sand_") ? 4 : id.startsWith("mud_") ? 3 : -1;
                    if (terrain >= 0 || rock >= 0)
                        properties.component(ModComponents.EXCAVATION_SITE.get(), new ExcavationSite(terrain, rock));
                    return new RawMineralItem("c", properties);
                })
            );
        }
        return java.util.Collections.unmodifiableMap(result);
    }

    public static final DeferredItem<Item> RAW_C_MINERAL = ITEMS.register("raw_c_mineral", () ->
        new RawMineralItem("c")
    );
    public static final DeferredItem<Item> RAW_B_MINERAL = ITEMS.register("raw_b_mineral", () ->
        new RawMineralItem("b")
    );
    public static final DeferredItem<Item> RAW_A_MINERAL = ITEMS.register("raw_a_mineral", () ->
        new RawMineralItem("a")
    );
    public static final DeferredItem<Item> RAW_A_PLUS_MINERAL = ITEMS.register("raw_a_plus_mineral", () ->
        new RawMineralItem("a_plus")
    );

    /** Clean fossils by species, in registration order, with the element each one awakens as. */
    private static final List<Map.Entry<String, SpectrobeType>> FOSSIL_TABLE = List.of(
        Map.entry("vilar", SpectrobeType.CORONA),
        Map.entry("inkana", SpectrobeType.CORONA),
        Map.entry("dongor", SpectrobeType.CORONA),
        Map.entry("komainu", SpectrobeType.CORONA),
        Map.entry("zoza", SpectrobeType.CORONA),
        Map.entry("danawa", SpectrobeType.CORONA),
        Map.entry("tenkro", SpectrobeType.CORONA),
        Map.entry("mesa", SpectrobeType.CORONA),
        Map.entry("segu", SpectrobeType.AURORA),
        Map.entry("spiko", SpectrobeType.AURORA),
        Map.entry("bartor", SpectrobeType.AURORA),
        Map.entry("grilda", SpectrobeType.AURORA),
        Map.entry("gejio", SpectrobeType.AURORA),
        Map.entry("kubaku", SpectrobeType.AURORA),
        Map.entry("masetto", SpectrobeType.AURORA),
        Map.entry("harumi", SpectrobeType.FLASH),
        Map.entry("nagu", SpectrobeType.FLASH),
        Map.entry("aoi", SpectrobeType.FLASH),
        Map.entry("shakin", SpectrobeType.FLASH),
        Map.entry("kasumi", SpectrobeType.FLASH),
        Map.entry("samukabu", SpectrobeType.FLASH),
        Map.entry("mossari", SpectrobeType.FLASH)
    );

    /** Species whose fossils carry this element, sorted by key: the even pick of a fossil ore. */
    public static List<String> fossilSpecies(SpectrobeType element) {
        return FOSSIL_TABLE.stream().filter(f -> f.getValue() == element).map(Map.Entry::getKey).sorted().toList();
    }

    /** Clean fossil items by species key, e.g. {@code FOSSILS.get("komainu")}. */
    public static final Map<String, DeferredItem<Item>> FOSSILS = fossils();

    private static Map<String, DeferredItem<Item>> fossils() {
        var result = new LinkedHashMap<String, DeferredItem<Item>>();
        for (var fossil : FOSSIL_TABLE) result.put(
            fossil.getKey(),
            ITEMS.register(fossil.getKey() + "_fossil", () -> new FossilItem(fossil.getValue(), new Item.Properties()))
        );
        return Collections.unmodifiableMap(result);
    }

    public static final DeferredItem<Item> KOMAINU_FOSSIL = FOSSILS.get("komainu");

    // Block items
    public static final DeferredItem<BlockItem> CORONA_FOSSIL_ORE_ITEM = ITEMS.registerSimpleBlockItem(
        "corona_fossil_ore",
        ModBlocks.CORONA_FOSSIL_ORE
    );

    public static final DeferredItem<BlockItem> AURORA_FOSSIL_ORE_ITEM = ITEMS.registerSimpleBlockItem(
        "aurora_fossil_ore",
        ModBlocks.AURORA_FOSSIL_ORE
    );

    public static final DeferredItem<BlockItem> FLASH_FOSSIL_ORE_ITEM = ITEMS.registerSimpleBlockItem(
        "flash_fossil_ore",
        ModBlocks.FLASH_FOSSIL_ORE
    );

    public static final DeferredItem<BlockItem> DEEPSLATE_CORONA_FOSSIL_ORE_ITEM = ITEMS.registerSimpleBlockItem(
        "deepslate_corona_fossil_ore",
        ModBlocks.DEEPSLATE_CORONA_FOSSIL_ORE
    );

    public static final DeferredItem<BlockItem> DEEPSLATE_AURORA_FOSSIL_ORE_ITEM = ITEMS.registerSimpleBlockItem(
        "deepslate_aurora_fossil_ore",
        ModBlocks.DEEPSLATE_AURORA_FOSSIL_ORE
    );

    public static final DeferredItem<BlockItem> DEEPSLATE_FLASH_FOSSIL_ORE_ITEM = ITEMS.registerSimpleBlockItem(
        "deepslate_flash_fossil_ore",
        ModBlocks.DEEPSLATE_FLASH_FOSSIL_ORE
    );

    public static final DeferredItem<Item> C_MINERAL_ORE = ITEMS.register("c_mineral_ore", () ->
        new BlockItem(ModBlocks.C_MINERAL_ORE.get(), new Item.Properties())
    );

    public static final DeferredItem<Item> B_MINERAL_ORE = ITEMS.register("b_mineral_ore", () ->
        new BlockItem(ModBlocks.B_MINERAL_ORE.get(), new Item.Properties())
    );

    public static final DeferredItem<Item> A_MINERAL_ORE = ITEMS.register("a_mineral_ore", () ->
        new BlockItem(ModBlocks.A_MINERAL_ORE.get(), new Item.Properties())
    );

    public static final DeferredItem<Item> A_PLUS_MINERAL_ORE = ITEMS.register("a_plus_mineral_ore", () ->
        new BlockItem(ModBlocks.A_PLUS_MINERAL_ORE.get(), new Item.Properties())
    );

    public static final DeferredItem<Item> DEEPSLATE_C_MINERAL_ORE = ITEMS.register("deepslate_c_mineral_ore", () ->
        new BlockItem(ModBlocks.DEEPSLATE_C_MINERAL_ORE.get(), new Item.Properties())
    );

    public static final DeferredItem<Item> DEEPSLATE_B_MINERAL_ORE = ITEMS.register("deepslate_b_mineral_ore", () ->
        new BlockItem(ModBlocks.DEEPSLATE_B_MINERAL_ORE.get(), new Item.Properties())
    );

    public static final DeferredItem<Item> DEEPSLATE_A_MINERAL_ORE = ITEMS.register("deepslate_a_mineral_ore", () ->
        new BlockItem(ModBlocks.DEEPSLATE_A_MINERAL_ORE.get(), new Item.Properties())
    );

    public static final DeferredItem<Item> DEEPSLATE_A_PLUS_MINERAL_ORE = ITEMS.register(
        "deepslate_a_plus_mineral_ore",
        () -> new BlockItem(ModBlocks.DEEPSLATE_A_PLUS_MINERAL_ORE.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> INCUBATOR = ITEMS.registerSimpleBlockItem(
        "incubator",
        ModBlocks.INCUBATOR
    );

    public static final Map<String, DeferredItem<BlockItem>> INCUBATORS = incubators();

    private static Map<String, DeferredItem<BlockItem>> incubators() {
        var result = new LinkedHashMap<String, DeferredItem<BlockItem>>();
        ModBlocks.INCUBATORS.forEach((color, block) -> result.put(color,
            color.equals("white") ? INCUBATOR : ITEMS.registerSimpleBlockItem(color + "_incubator", block)));
        return Collections.unmodifiableMap(result);
    }

    /**
     * A classic feeding mineral: its rarity and the health, attack and defense it adds (negative
     * values lower the stat). The tooltip key is {@code tooltip.spectrobesreforged.mineral.<id>}.
     */
    private record MineralSpec(String id, Rarity rarity, int health, int attack, int defense) {}

    /** Classic minerals in registration order. */
    private static final List<MineralSpec> MINERAL_TABLE = List.of(
        new MineralSpec("power_c", Rarity.COMMON, 0, 8, 0),
        new MineralSpec("power_b", Rarity.COMMON, 0, 16, 0),
        new MineralSpec("defense_c", Rarity.COMMON, 0, 0, 8),
        new MineralSpec("defense_b", Rarity.COMMON, 0, 0, 16),
        new MineralSpec("health_c", Rarity.COMMON, 8, 0, 0),
        new MineralSpec("health_b", Rarity.COMMON, 16, 0, 0),
        new MineralSpec("power_a", Rarity.UNCOMMON, 0, 24, 0),
        new MineralSpec("power_a_plus", Rarity.UNCOMMON, 0, 32, 0),
        new MineralSpec("defense_a", Rarity.UNCOMMON, 0, 0, 24),
        new MineralSpec("defense_a_plus", Rarity.UNCOMMON, 0, 0, 32),
        new MineralSpec("health_a", Rarity.UNCOMMON, 24, 0, 0),
        new MineralSpec("health_a_plus", Rarity.UNCOMMON, 32, 0, 0),
        new MineralSpec("agate", Rarity.UNCOMMON, 0, 8, 8),
        new MineralSpec("lazuli", Rarity.UNCOMMON, 0, 16, 16),
        new MineralSpec("jade", Rarity.UNCOMMON, 8, 8, 0),
        new MineralSpec("amber", Rarity.UNCOMMON, 16, 16, 0),
        new MineralSpec("fluorite", Rarity.UNCOMMON, 8, 0, 8),
        new MineralSpec("coral", Rarity.UNCOMMON, 16, 0, 16),
        new MineralSpec("graphite", Rarity.RARE, 0, 30, -8),
        new MineralSpec("garnet", Rarity.RARE, 0, -8, 30),
        new MineralSpec("onyx", Rarity.RARE, 0, 40, -16),
        new MineralSpec("topaz", Rarity.RARE, 0, -16, 40),
        new MineralSpec("zircon", Rarity.RARE, -8, 30, 0),
        new MineralSpec("opal", Rarity.RARE, 30, -8, 0),
        new MineralSpec("cobalt", Rarity.RARE, -16, 40, 0),
        new MineralSpec("citrine", Rarity.RARE, 40, -16, 0),
        new MineralSpec("sylvite", Rarity.RARE, -8, 0, 30),
        new MineralSpec("spinal", Rarity.RARE, 30, 0, -8),
        new MineralSpec("azurite", Rarity.RARE, -16, 0, 40),
        new MineralSpec("quartz", Rarity.RARE, 40, 0, -16),
        new MineralSpec("platinum", Rarity.RARE, 5, 5, 5),
        new MineralSpec("pearl", Rarity.RARE, 12, 12, 12),
        new MineralSpec("sapphire", Rarity.RARE, 24, 24, 24),
        new MineralSpec("emerald", Rarity.RARE, 36, 36, 36),
        new MineralSpec("ruby", Rarity.EPIC, 50, 50, 50),
        new MineralSpec("diamond", Rarity.EPIC, 0, 0, 0),
        new MineralSpec("gold", Rarity.RARE, -15, -15, -15)
    );

    /** Classic mineral items by id, e.g. {@code MINERALS.get("power_c")}. Chroma minerals are separate. */
    public static final Map<String, DeferredItem<Item>> MINERALS = minerals();

    private static Map<String, DeferredItem<Item>> minerals() {
        var result = new LinkedHashMap<String, DeferredItem<Item>>();
        for (var mineral : MINERAL_TABLE) result.put(
            mineral.id(),
            ITEMS.register(mineral.id(), () -> new MineralItem(
                new Item.Properties().rarity(mineral.rarity()),
                mineral.health(),
                false,
                mineral.attack(),
                false,
                mineral.defense(),
                false,
                "tooltip.spectrobesreforged.mineral." + mineral.id()
            ))
        );
        return Collections.unmodifiableMap(result);
    }

    public static final DeferredItem<Item> POWER_C = MINERALS.get("power_c");
    public static final DeferredItem<Item> POWER_B = MINERALS.get("power_b");
    public static final DeferredItem<Item> DEFENSE_C = MINERALS.get("defense_c");
    public static final DeferredItem<Item> DEFENSE_B = MINERALS.get("defense_b");
    public static final DeferredItem<Item> HEALTH_C = MINERALS.get("health_c");
    public static final DeferredItem<Item> HEALTH_B = MINERALS.get("health_b");
    public static final DeferredItem<Item> POWER_A = MINERALS.get("power_a");
    public static final DeferredItem<Item> POWER_A_PLUS = MINERALS.get("power_a_plus");
    public static final DeferredItem<Item> DEFENSE_A = MINERALS.get("defense_a");
    public static final DeferredItem<Item> DEFENSE_A_PLUS = MINERALS.get("defense_a_plus");
    public static final DeferredItem<Item> HEALTH_A = MINERALS.get("health_a");
    public static final DeferredItem<Item> HEALTH_A_PLUS = MINERALS.get("health_a_plus");
    public static final DeferredItem<Item> AGATE = MINERALS.get("agate");
    public static final DeferredItem<Item> LAZULI = MINERALS.get("lazuli");
    public static final DeferredItem<Item> JADE = MINERALS.get("jade");
    public static final DeferredItem<Item> AMBER = MINERALS.get("amber");
    public static final DeferredItem<Item> FLUORITE = MINERALS.get("fluorite");
    public static final DeferredItem<Item> CORAL = MINERALS.get("coral");
    public static final DeferredItem<Item> GRAPHITE = MINERALS.get("graphite");
    public static final DeferredItem<Item> GARNET = MINERALS.get("garnet");
    public static final DeferredItem<Item> ONYX = MINERALS.get("onyx");
    public static final DeferredItem<Item> TOPAZ = MINERALS.get("topaz");
    public static final DeferredItem<Item> ZIRCON = MINERALS.get("zircon");
    public static final DeferredItem<Item> OPAL = MINERALS.get("opal");
    public static final DeferredItem<Item> COBALT = MINERALS.get("cobalt");
    public static final DeferredItem<Item> CITRINE = MINERALS.get("citrine");
    public static final DeferredItem<Item> SYLVITE = MINERALS.get("sylvite");
    public static final DeferredItem<Item> SPINAL = MINERALS.get("spinal");
    public static final DeferredItem<Item> AZURITE = MINERALS.get("azurite");
    public static final DeferredItem<Item> QUARTZ = MINERALS.get("quartz");
    public static final DeferredItem<Item> PLATINUM = MINERALS.get("platinum");
    public static final DeferredItem<Item> PEARL = MINERALS.get("pearl");
    public static final DeferredItem<Item> SAPPHIRE = MINERALS.get("sapphire");
    public static final DeferredItem<Item> EMERALD = MINERALS.get("emerald");
    public static final DeferredItem<Item> RUBY = MINERALS.get("ruby");
    public static final DeferredItem<Item> DIAMOND = MINERALS.get("diamond");
    public static final DeferredItem<Item> GOLD = MINERALS.get("gold");

    public static final DeferredItem<Item> CHROMA_0 = ITEMS.register("chroma_0", () ->
        new ChromaMineralItem(
            new Item.Properties()
                .rarity(Rarity.RARE)
                .component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true),
            0
        )
    );

    public static final DeferredItem<Item> CHROMA_1 = ITEMS.register("chroma_1", () ->
        new ChromaMineralItem(
            new Item.Properties()
                .rarity(Rarity.RARE)
                .component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true),
            1
        )
    );

    public static final DeferredItem<Item> CHROMA_2 = ITEMS.register("chroma_2", () ->
        new ChromaMineralItem(
            new Item.Properties()
                .rarity(Rarity.RARE)
                .component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true),
            2
        )
    );

    public static final List<DeferredItem<Item>> ALL_MINERALS = List.of(
        POWER_C,
        POWER_B,
        POWER_A,
        POWER_A_PLUS,
        DEFENSE_C,
        DEFENSE_B,
        DEFENSE_A,
        DEFENSE_A_PLUS,
        HEALTH_C,
        HEALTH_B,
        HEALTH_A,
        HEALTH_A_PLUS,
        AGATE,
        LAZULI,
        GRAPHITE,
        GARNET,
        ONYX,
        TOPAZ,
        JADE,
        AMBER,
        ZIRCON,
        OPAL,
        COBALT,
        CITRINE,
        FLUORITE,
        CORAL,
        SYLVITE,
        SPINAL,
        AZURITE,
        QUARTZ,
        PLATINUM,
        PEARL,
        SAPPHIRE,
        EMERALD,
        RUBY,
        DIAMOND,
        GOLD,
        CHROMA_0,
        CHROMA_1,
        CHROMA_2
    );

    // Tools
    /** Prizmod device colors in registration order. */
    private static final List<String> PRIZMOD_COLORS = ModBlocks.DEVICE_COLORS;

    /** Prizmod items by color, e.g. {@code PRIZMODS.get("white")}. */
    public static final Map<String, DeferredItem<Item>> PRIZMODS = prizmods();

    private static Map<String, DeferredItem<Item>> prizmods() {
        var result = new LinkedHashMap<String, DeferredItem<Item>>();
        for (var color : PRIZMOD_COLORS) result.put(
            color,
            ITEMS.register(color + "_prizmod", () -> new PrizmodItem(new Item.Properties().stacksTo(1)))
        );
        return Collections.unmodifiableMap(result);
    }

    public static final DeferredItem<Item> WHITE_PRIZMOD = PRIZMODS.get("white");

    public static final DeferredItem<Item> BLOVA_SPAWN_EGG = ITEMS.register("blova_spawn_egg", () ->
        new KrawlSpawnEggItem("blova", new Item.Properties().stacksTo(64))
    );

    public static final DeferredItem<Item> VIBLOVA_SPAWN_EGG = ITEMS.register("viblova_spawn_egg", () ->
        new KrawlSpawnEggItem("viblova", new Item.Properties().stacksTo(64))
    );

    public static final DeferredItem<Item> BLOVANT_SPAWN_EGG = ITEMS.register("blovant_spawn_egg", () ->
        new KrawlSpawnEggItem("blovant", new Item.Properties().stacksTo(64))
    );

    public static final DeferredItem<Item> SWAR_SPAWN_EGG = ITEMS.register("swar_spawn_egg", () ->
        new KrawlSpawnEggItem("swar", new Item.Properties().stacksTo(64))
    );
    public static final DeferredItem<Item> SWAR_FLASH_SPAWN_EGG = ITEMS.register("swar_flash_spawn_egg", () ->
        new KrawlSpawnEggItem("swar_flash", new Item.Properties().stacksTo(64))
    );

    public static final DeferredItem<Item> SWATRAP_SPAWN_EGG = ITEMS.register("swatrap_spawn_egg", () ->
        new KrawlSpawnEggItem("swatrap", new Item.Properties().stacksTo(64))
    );
    public static final DeferredItem<Item> SWATWIG_SPAWN_EGG = ITEMS.register("swatwig_spawn_egg", () ->
        new KrawlSpawnEggItem("swatwig", new Item.Properties().stacksTo(64))
    );
    public static final DeferredItem<Item> SWARMEC_SPAWN_EGG = ITEMS.register("swarmec_spawn_egg", () ->
        new KrawlSpawnEggItem("swarmec", new Item.Properties().stacksTo(64))
    );
    public static final DeferredItem<Item> MOLDOVA_SPAWN_EGG = ITEMS.register("moldova_spawn_egg", () ->
        new KrawlSpawnEggItem("moldova", new Item.Properties().stacksTo(64))
    );
    public static final DeferredItem<Item> SWATRAP_FLASH_SPAWN_EGG = ITEMS.register("swatrap_flash_spawn_egg", () ->
        new KrawlSpawnEggItem("swatrap_flash", new Item.Properties().stacksTo(64))
    );
    public static final DeferredItem<Item> CACSWAR_SPAWN_EGG = ITEMS.register("cacswar_spawn_egg", () ->
        new KrawlSpawnEggItem("cacswar", new Item.Properties().stacksTo(64))
    );
    public static final DeferredItem<Item> PETROVA_SPAWN_EGG = ITEMS.register("petrova_spawn_egg", () ->
        new KrawlSpawnEggItem("petrova", new Item.Properties().stacksTo(64))
    );
    public static final DeferredItem<Item> PILDOVA_SPAWN_EGG = ITEMS.register("pildova_spawn_egg", () ->
        new KrawlSpawnEggItem("pildova", new Item.Properties().stacksTo(64))
    );
    public static final DeferredItem<Item> PLASOVA_SPAWN_EGG = ITEMS.register("plasova_spawn_egg", () ->
        new KrawlSpawnEggItem("plasova", new Item.Properties().stacksTo(64))
    );

    public static final DeferredItem<Item> BAGRAX_SPAWN_EGG = ITEMS.register("bagrax_spawn_egg", () ->
        new KrawlSpawnEggItem("bagrax", new Item.Properties().stacksTo(64))
    );

    public static final DeferredItem<Item> ZEPI_SPAWN_EGG = ITEMS.register("zepi_spawn_egg", () ->
        new KrawlSpawnEggItem("zepi", new Item.Properties().stacksTo(64))
    );

    public static final java.util.Map<String, DeferredItem<Item>> ENVIRONMENTAL_RAWS = environmentalRaws();

    private static java.util.Map<String, DeferredItem<Item>> environmentalRaws() {
        var entries = new java.util.LinkedHashMap<String, DeferredItem<Item>>();
        for (var deposit : ExcavationDeposits.all()) {
            entries.put(
                deposit.rawId(),
                ITEMS.register(deposit.rawId(), () -> {
                    var properties = new Item.Properties().component(
                        ModComponents.EXCAVATION_SITE.get(),
                        new ExcavationSite(deposit.terrain(), deposit.rock())
                    );
                    return deposit.fossil()
                        ? new RawFossilItem(
                              SpectrobeType.valueOf(deposit.element().toUpperCase(java.util.Locale.ROOT)),
                              properties
                          )
                        : new RawMineralItem(deposit.grade(), properties);
                })
            );
        }
        return java.util.Collections.unmodifiableMap(entries);
    }

    public static final java.util.Map<String, DeferredItem<BlockItem>> ELEMENTAL_MINERAL_ORES = elementalMineralOres();

    private static java.util.Map<String, DeferredItem<BlockItem>> elementalMineralOres() {
        var result = new java.util.LinkedHashMap<String, DeferredItem<BlockItem>>();
        ModBlocks.ELEMENTAL_MINERAL_ORES.forEach((id, block) ->
            result.put(id, ITEMS.registerSimpleBlockItem(id, block))
        );
        return java.util.Collections.unmodifiableMap(result);
    }

    public static final java.util.Map<String, DeferredItem<BlockItem>> ENVIRONMENTAL_ORES = environmentalOres();

    private static java.util.Map<String, DeferredItem<BlockItem>> environmentalOres() {
        var entries = new java.util.LinkedHashMap<String, DeferredItem<BlockItem>>();
        ModBlocks.ENVIRONMENTAL_ORES.forEach((id, block) -> entries.put(id, ITEMS.registerSimpleBlockItem(id, block)));
        return java.util.Collections.unmodifiableMap(entries);
    }

    /** Holds four stacks of minerals; pickups go into it and the Prizmod feeds from it. */
    public static final DeferredItem<Item> MINERAL_POUCH = ITEMS.register("mineral_pouch", () ->
        new MineralPouchItem(new Item.Properties())
    );

    /** Serums, weakest first: they heal 50, 150, 250 or all HP of one Spectrobe; Revive heals the whole team. */
    public static final DeferredItem<SerumItem> BASIC_SERUM = ITEMS.register("basic_serum", () -> new SerumItem(50, false, new Item.Properties()));
    public static final DeferredItem<SerumItem> DELUXE_SERUM = ITEMS.register("deluxe_serum", () -> new SerumItem(150, false, new Item.Properties()));
    public static final DeferredItem<SerumItem> SUPER_SERUM = ITEMS.register("super_serum", () -> new SerumItem(250, false, new Item.Properties()));
    public static final DeferredItem<SerumItem> TOTAL_SERUM = ITEMS.register("total_serum", () -> new SerumItem(SerumItem.FULL, false, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<SerumItem> REVIVE_SERUM = ITEMS.register("revive_serum", () -> new SerumItem(SerumItem.FULL, true, new Item.Properties().rarity(Rarity.RARE)));
    public static final List<DeferredItem<SerumItem>> SERUMS = List.of(BASIC_SERUM, DELUXE_SERUM, SUPER_SERUM, TOTAL_SERUM, REVIVE_SERUM);

    public static void register(IEventBus modEventBus) {
        ExcavationDeposits.RETIRED_BLOCKS.forEach((from, to) ->
            ITEMS.addAlias(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, from),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, to)
            )
        );
        ExcavationDeposits.RETIRED_RAWS.forEach((from, to) ->
            ITEMS.addAlias(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, from),
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, to)
            )
        );
        ITEMS.register(modEventBus);
    }
}
