package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.common.feature.fieldtools.FieldTools;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/**
 * A field repair kit: hold it for 1.6 seconds to restore a quarter of the durability of the item in your other
 * hand, or, with nothing to fix there, of your most worn armor piece.
 */
public final class RecoveryFieldToolItem extends Item {

    public static final int COOLDOWN = 200;

    public RecoveryFieldToolItem() {
        super(new Properties().durability(24));
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    /** The item this kit would repair for {@code player} holding it in {@code hand}, or an empty stack. */
    public static ItemStack target(Player player, InteractionHand hand) {
        var other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (repairable(other)) return other;
        ItemStack worst = ItemStack.EMPTY;
        for (var slot : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }) {
            var armor = player.getItemBySlot(slot);
            if (repairable(armor) && (worst.isEmpty() || armor.getDamageValue() * worst.getMaxDamage() > worst.getDamageValue() * armor.getMaxDamage())) worst = armor;
        }
        return worst;
    }

    private static boolean repairable(ItemStack stack) {
        return !stack.isEmpty() && stack.isDamageableItem() && stack.isDamaged() && !(stack.getItem() instanceof RecoveryFieldToolItem);
    }

    public static int amount(ItemStack target) {
        return Math.max(20, target.getMaxDamage() / 4);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this) || !player.isAlive() || player.isSpectator() || target(player, hand).isEmpty()) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player && !player.getCooldowns().isOnCooldown(this) && player.isAlive()) {
            var target = target(player, player.getUsedItemHand());
            if (!target.isEmpty()) {
                target.setDamageValue(Math.max(0, target.getDamageValue() - amount(target)));
                FieldTools.wear(player, stack, 1);
                player.getCooldowns().addCooldown(this, COOLDOWN);
                level.playSound(null, player.blockPosition(), ModSounds.fieldTool("recovery"), SoundSource.PLAYERS, .6F, 1F);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        FieldTools.describe(stack, lines);
    }
}
