package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.common.feature.fieldtools.FieldTools;
import com.jvprz.spectrobesreforged.common.feature.scanner.ScanTargets;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;

public final class ExtractionFieldToolItem extends Item {

    private final boolean blast;

    public ExtractionFieldToolItem(boolean blast) {
        super(new Properties().durability(blast ? 128 : 256));
        this.blast = blast;
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return 2;
    }

    /** Armed charges wait this long before going off on their own if never triggered. */
    public static final int CHARGE_TIMEOUT = 20 * 30, TRIGGER_RANGE = 64;

    /** The Blast tool used in the air triggers every charge its user has armed nearby. */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!blast) return net.minecraft.world.InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        return net.minecraft.world.InteractionResultHolder.consume(stack);
    }

    public static int trigger(ServerPlayer player) {
        var level = player.serverLevel();
        int count = 0;
        for (var charge : level.getEntitiesOfClass(PrimedTnt.class, player.getBoundingBox().inflate(TRIGGER_RANGE), e ->
            e.getPersistentData().getBoolean("SpectrobesFieldBlast") && e.getPersistentData().hasUUID("FieldBlastOwner") &&
            e.getPersistentData().getUUID("FieldBlastOwner").equals(player.getUUID()))) {
            charge.setFuse(Math.min(charge.getFuse(), 6 + count * 3));
            count++;
        }
        if (count > 0) level.playSound(null, player.blockPosition(), com.jvprz.spectrobesreforged.common.registry.ModSounds.fieldTool("blast_trigger"), SoundSource.PLAYERS, .7f, 1f);
        return count;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) return InteractionResult.PASS;
        context.getPlayer().startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsingItem(
        ItemStack stack,
        net.minecraft.world.level.Level level,
        net.minecraft.world.entity.LivingEntity entity
    ) {
        if (entity instanceof ServerPlayer player) {
            var hit = getPlayerPOVHitResult(level, player, net.minecraft.world.level.ClipContext.Fluid.NONE);
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) activate(
                new UseOnContext(player, player.getUsedItemHand(), hit)
            );
            else if (blast) trigger(player);
        }
        return stack;
    }

    /** Runs after the item-use transaction, so cancelled placement snapshots cannot duplicate rewards. */
    public InteractionResult activate(UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        var level = player.serverLevel();
        var pos = context.getClickedPos();
        var stack = context.getItemInHand();
        if (
            player.getCooldowns().isOnCooldown(this) || !FieldTools.allowed(player, pos, stack)
        ) return InteractionResult.FAIL;
        if (blast) {
            var place = pos.relative(context.getClickedFace());
            if (
                !FieldTools.canBreak(player, place, stack) || !level.getBlockState(place).canBeReplaced()
            ) return InteractionResult.FAIL;
            var charge = new PrimedTnt(level, place.getX() + .5, place.getY(), place.getZ() + .5, player);
            // Armed, not lit: it goes off when its owner uses the tool in the air, or on its own after 30 seconds.
            charge.setFuse(CHARGE_TIMEOUT);
            charge.getPersistentData().putBoolean("SpectrobesFieldBlast", true);
            charge.getPersistentData().putUUID("FieldBlastOwner", player.getUUID());
            if (!level.addFreshEntity(charge)) return InteractionResult.FAIL;
            stack.hurtAndBreak(
                player.isCreative() ? 0 : 8,
                player,
                net.minecraft.world.entity.LivingEntity.getSlotForHand(context.getHand())
            );
            player.getCooldowns().addCooldown(this, 20);
            level.playSound(null, place, com.jvprz.spectrobesreforged.common.registry.ModSounds.fieldTool("blast_arm"), SoundSource.PLAYERS, .6f, 1f);
            return InteractionResult.CONSUME;
        }
        if (
            ScanTargets.kind(level.getBlockState(pos)) == null || !FieldTools.canBreak(player, pos, stack)
        ) return InteractionResult.FAIL;
        var raw = FieldTools.specimen(player, pos);
        String key = FieldTools.resultKey(raw);
        String result = key + (raw.getItem() instanceof RawFossilItem ? "_fossil" : "");
        if (key.isEmpty() || !player.getData(ModAttachments.EXCAVATION.get()).knows(result)) {
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.field_giga_unknown"), true);
            // The species is rolled on every try: the cooldown keeps retries from rerolling it for free.
            player.getCooldowns().addCooldown(this, 20);
            return InteractionResult.FAIL;
        }
        var clean = FieldTools.clean(raw, 85);
        if (clean.isEmpty() || !level.destroyBlock(pos, false, player)) return InteractionResult.FAIL;
        FieldTools.drop(player, pos, clean);
        stack.hurtAndBreak(
            player.isCreative() ? 0 : 8,
            player,
            net.minecraft.world.entity.LivingEntity.getSlotForHand(context.getHand())
        );
        player.getCooldowns().addCooldown(this, 20);
        level.playSound(null, pos, com.jvprz.spectrobesreforged.common.registry.ModSounds.fieldTool("giga"), SoundSource.PLAYERS, .6f, 1f);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        FieldTools.describe(stack, lines);
    }
}
