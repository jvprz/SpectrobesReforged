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
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeType;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;

/**
 * A mystery stone: now and then an excavated raw specimen turns out to be one of these instead. Right-click it to
 * break it open. The skull comes from raw fossils and holds an upgrade of an Adult of the fossil's element; the
 * other shapes come from raw minerals and hold minerals, seeds or trade materials.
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

    /** Chance that an extracted raw fossil or mineral is a mystery stone instead. */
    public static final float CHANCE = 0.03F;

    /** Shapes a raw mineral can turn into: every one but the skull. */
    public static final List<String> MINERAL_SHAPES = List.of("plate", "piggy_bank", "seed_pod", "saucer", "chest", "question_mark", "gift");

    /** Whether this stone holds an upgrade rather than minerals. */
    public boolean holdsParts() {
        return shape.equals("skull");
    }

    /** Remembers which element the skull's fossil had, so it opens into an upgrade of that element. */
    public static void markElement(ItemStack skull, SpectrobeType element) {
        CustomData.update(DataComponents.CUSTOM_DATA, skull, tag -> tag.putString("Element", element.name()));
    }

    /** The upgrades a skull of this element can hold; every discoverable one if no Adult has that element yet. */
    public static List<String> upgrades(String element) {
        var all = CustomParts.discoverable();
        var matching = all.stream().filter(id -> {
            var species = SpectrobeSpeciesRegistry.getByKey(CustomParts.byId(id).species());
            return species != null && species.type().name().equals(element);
        }).toList();
        return matching.isEmpty() ? all : matching;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            var element = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString("Element");
            var found = holdsParts() ? upgrade(element, level.random) : contents(level.random);
            if (found.isEmpty()) return InteractionResultHolder.fail(stack);
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)), player.getX(), player.getEyeY() - .3, player.getZ(), 16, .2, .2, .2, .08);
            server.playSound(null, player.blockPosition(), SoundEvents.DECORATED_POT_SHATTER, SoundSource.PLAYERS, .8F, 1F);
            stack.consume(1, player);
            for (var item : found) if (!player.getInventory().add(item)) player.drop(item, false);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static List<ItemStack> upgrade(String element, RandomSource random) {
        var choices = upgrades(element);
        if (choices.isEmpty()) return List.of();
        var item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, choices.get(random.nextInt(choices.size()))));
        return List.of(new ItemStack(item));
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

    /** What a stone other than the skull gives when broken, merged into stacks. */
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
