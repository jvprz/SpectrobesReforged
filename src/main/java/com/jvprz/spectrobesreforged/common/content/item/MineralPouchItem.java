package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.registry.ModComponents;
import com.jvprz.spectrobesreforged.common.ui.tooltip.MineralPouchTooltip;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BundleContents;

/**
 * A bundle for minerals only. It holds four stacks' worth (256 minerals), filled and emptied with a right
 * click in the inventory like a bundle. Minerals the player picks up go into it first, and the Prizmod can
 * feed straight from it.
 */
public final class MineralPouchItem extends Item {

    /** Items in the {@code spectrobesreforged:minerals} tag are the only ones it takes. */
    public static final TagKey<Item> MINERALS = TagKey.create(
        Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "minerals")
    );
    /** Capacity in items of a 64-stack: four stacks. */
    public static final int CAPACITY = 256;
    /** Tint of the pouch and its fullness bar. */
    public static final int COLOR = 0x6FD3DB;

    public MineralPouchItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** Whether this stack may go into a pouch. */
    public static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.is(MINERALS) && !(stack.getItem() instanceof MineralPouchItem) &&
            stack.canFitInsideContainerItems();
    }

    /** Room one item of this stack takes, so smaller stacks fill the pouch faster (like a bundle). */
    private static int weight(ItemStack stack) {
        return 64 / Mth.clamp(stack.getMaxStackSize(), 1, 64);
    }

    private static BundleContents contents(ItemStack pouch) {
        return pouch.getOrDefault(ModComponents.MINERAL_POUCH.get(), BundleContents.EMPTY);
    }

    /** A copy of everything inside, most recently added first. */
    public static List<ItemStack> items(ItemStack pouch) {
        var list = new ArrayList<ItemStack>();
        contents(pouch).itemsCopy().forEach(list::add);
        return list;
    }

    private static void set(ItemStack pouch, List<ItemStack> items) {
        items.removeIf(ItemStack::isEmpty);
        if (items.isEmpty()) pouch.remove(ModComponents.MINERAL_POUCH.get());
        else pouch.set(ModComponents.MINERAL_POUCH.get(), new BundleContents(List.copyOf(items)));
    }

    /** Room used, in items of a 64-stack. */
    public static int used(ItemStack pouch) {
        int used = 0;
        for (var stack : contents(pouch).items()) used += stack.getCount() * weight(stack);
        return used;
    }

    /** How many of this stack still fit. */
    public static int room(ItemStack pouch, ItemStack stack) {
        if (!(pouch.getItem() instanceof MineralPouchItem) || !accepts(stack)) return 0;
        return Math.max(0, (CAPACITY - used(pouch)) / weight(stack));
    }

    /** Moves as much of {@code stack} as fits into the pouch, shrinking it; returns how many moved. */
    public static int insert(ItemStack pouch, ItemStack stack) {
        int moved = Math.min(stack.getCount(), room(pouch, stack));
        if (moved <= 0) return 0;
        var items = items(pouch);
        int left = moved;
        for (int i = 0; i < items.size() && left > 0; i++) {
            var held = items.get(i);
            if (!ItemStack.isSameItemSameComponents(held, stack)) continue;
            int add = Math.min(left, held.getMaxStackSize() - held.getCount());
            if (add <= 0) continue;
            items.set(i, held.copyWithCount(held.getCount() + add));
            left -= add;
        }
        while (left > 0) {
            int add = Math.min(left, stack.getMaxStackSize());
            items.addFirst(stack.copyWithCount(add));
            left -= add;
        }
        set(pouch, items);
        stack.shrink(moved);
        return moved;
    }

    /** Takes out the most recently added stack, or returns empty. */
    public static ItemStack removeFirst(ItemStack pouch) {
        var items = items(pouch);
        if (items.isEmpty()) return ItemStack.EMPTY;
        var first = items.removeFirst();
        set(pouch, items);
        return first;
    }

    /** Removes one item from the stack at {@code index}; returns whether there was one. */
    public static boolean shrink(ItemStack pouch, int index) {
        var items = items(pouch);
        if (index < 0 || index >= items.size()) return false;
        var held = items.get(index);
        items.set(index, held.copyWithCount(held.getCount() - 1));
        set(pouch, items);
        return true;
    }

    /** Puts as much as fits of {@code stack} into the pouches in the player's inventory; returns how many moved. */
    public static int absorb(Player player, ItemStack stack) {
        if (!accepts(stack)) return 0;
        int moved = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && !stack.isEmpty(); i++) {
            var pouch = inventory.getItem(i);
            if (pouch.getItem() instanceof MineralPouchItem) moved += insert(pouch, stack);
        }
        if (moved > 0) inventory.setChanged();
        return moved;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack pouch, Slot slot, ClickAction action, Player player) {
        if (pouch.getCount() != 1 || action != ClickAction.SECONDARY) return false;
        var other = slot.getItem();
        if (other.isEmpty()) {
            var out = removeFirst(pouch);
            if (!out.isEmpty()) {
                playSound(player, SoundEvents.BUNDLE_REMOVE_ONE);
                var rest = slot.safeInsert(out);
                if (!rest.isEmpty()) insert(pouch, rest);
            }
        } else if (accepts(other)) {
            int fits = room(pouch, other);
            if (fits > 0) {
                var taken = slot.safeTake(other.getCount(), fits, player);
                if (insert(pouch, taken) > 0) playSound(player, SoundEvents.BUNDLE_INSERT);
            }
        }
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(
        ItemStack pouch, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access
    ) {
        if (pouch.getCount() != 1 || action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (other.isEmpty()) {
            var out = removeFirst(pouch);
            if (!out.isEmpty()) {
                playSound(player, SoundEvents.BUNDLE_REMOVE_ONE);
                access.set(out);
            }
        } else if (insert(pouch, other) > 0) playSound(player, SoundEvents.BUNDLE_INSERT);
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return used(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.min(13, 1 + used(stack) * 12 / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return COLOR;
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        if (stack.has(DataComponents.HIDE_TOOLTIP) || stack.has(DataComponents.HIDE_ADDITIONAL_TOOLTIP))
            return Optional.empty();
        return Optional.of(new MineralPouchTooltip(items(stack), used(stack) >= CAPACITY));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.spectrobesreforged.mineral_pouch.fullness", used(stack), CAPACITY)
            .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.spectrobesreforged.mineral_pouch.hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void onDestroyed(ItemEntity entity) {
        var items = items(entity.getItem());
        if (items.isEmpty()) return;
        entity.getItem().remove(ModComponents.MINERAL_POUCH.get());
        ItemUtils.onContainerDestroyed(entity, items);
    }

    private static void playSound(Entity entity, net.minecraft.sounds.SoundEvent sound) {
        entity.playSound(sound, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }
}
