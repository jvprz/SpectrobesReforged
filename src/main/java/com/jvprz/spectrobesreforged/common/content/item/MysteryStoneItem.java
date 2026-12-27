package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A mystery stone, cleaned at the excavation table like a fossil. As in the original game, each shape holds
 * something different: the skull holds a custom part (always freed by a perfect excavation), and the others hold
 * minerals, seeds or trade materials.
 */
public final class MysteryStoneItem extends Item {

    private static final List<String> COMMON = List.of("power_c", "defense_c", "health_c", "power_b", "defense_b", "health_b");
    private static final List<String> VALUABLE = List.of("power_a", "defense_a", "health_a", "power_a_plus", "defense_a_plus",
        "health_a_plus", "coronium_a", "aurorium_a", "flashium_a");
    private static final List<String> SEEDS = List.of("hp_seed", "atk_seed", "def_seed");
    private static final List<String> MATERIALS = List.of("metalium", "titanium", "marble");

    private final String shape;

    public MysteryStoneItem(String shape) {
        super(new Properties());
        this.shape = shape;
    }

    public String shape() {
        return shape;
    }

    /** Whether this stone holds a custom part rather than minerals. */
    public boolean holdsParts() {
        return shape.equals("skull");
    }

    /** What the excavation table can reveal: the parts for the skull, the stone itself for the others. */
    public List<String> candidates() {
        return holdsParts() ? CustomParts.discoverable() : List.of("mystery_stone_" + shape);
    }

    /** Every item this stone can contain, for JEI. */
    public List<String> possibleContents() {
        return switch (shape) {
            case "skull" -> CustomParts.discoverable();
            case "plate", "piggy_bank" -> COMMON;
            case "seed_pod" -> concat(SEEDS, COMMON);
            case "saucer" -> concat(MATERIALS, COMMON);
            case "chest" -> concat(VALUABLE, COMMON);
            case "question_mark" -> concat(VALUABLE, SEEDS, MATERIALS);
            default -> concat(VALUABLE, SEEDS, MATERIALS, COMMON);
        };
    }

    /** What a cleaned stone (other than the skull) gives, merged into stacks. */
    public List<ItemStack> contents(RandomSource random) {
        var picks = new ArrayList<String>();
        switch (shape) {
            case "plate" -> repeat(picks, 5, () -> pick(COMMON, random));
            case "piggy_bank" -> repeat(picks, 5, () -> pair(pick(COMMON, random)));
            case "seed_pod" -> {
                repeat(picks, 3, () -> pick(SEEDS, random));
                repeat(picks, 2, () -> pick(COMMON, random));
            }
            case "saucer" -> {
                repeat(picks, 3, () -> pick(MATERIALS, random));
                repeat(picks, 2, () -> pick(COMMON, random));
            }
            case "chest" -> {
                String twice = pick(VALUABLE, random);
                picks.add(twice);
                picks.add(twice);
                picks.add(pick(VALUABLE, random));
                repeat(picks, 4, () -> pick(COMMON, random));
            }
            case "question_mark" -> {
                String same = pick(valuableOrSeedOrMaterial(random), random);
                repeat(picks, 5, () -> same);
            }
            default -> {
                repeat(picks, 4, () -> pair(pick(valuableOrSeedOrMaterial(random), random)));
                String common = pick(COMMON, random);
                picks.add(common);
                picks.add(common);
            }
        }
        var counts = new LinkedHashMap<String, Integer>();
        for (String id : picks) for (String one : id.split(",")) counts.merge(one, 1, Integer::sum);
        var stacks = new ArrayList<ItemStack>();
        counts.forEach((id, count) -> {
            var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, id));
            stacks.add(new ItemStack(item, count));
        });
        return stacks;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.spectrobesreforged.mystery_stone." + shape).withStyle(ChatFormatting.GRAY));
    }

    private static List<String> valuableOrSeedOrMaterial(RandomSource random) {
        return switch (random.nextInt(3)) {
            case 0 -> VALUABLE;
            case 1 -> SEEDS;
            default -> MATERIALS;
        };
    }

    private static String pick(List<String> from, RandomSource random) {
        return from.get(random.nextInt(from.size()));
    }

    private static String pair(String id) {
        return id + "," + id;
    }

    private static void repeat(List<String> into, int times, java.util.function.Supplier<String> what) {
        for (int i = 0; i < times; i++) into.add(what.get());
    }

    @SafeVarargs
    private static List<String> concat(List<String>... lists) {
        var all = new ArrayList<String>();
        for (var list : lists) all.addAll(list);
        return List.copyOf(all);
    }
}
