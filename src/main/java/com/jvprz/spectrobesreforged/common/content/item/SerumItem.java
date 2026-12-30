package com.jvprz.spectrobesreforged.common.content.item;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodAccess;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.team.TeamDeploy;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A serum heals Spectrobes: the plain ones a set amount of HP (or all of it) on one Spectrobe that has not fainted,
 * the Revive serum the whole team, fainted members included. Used from the hand on the Spectrobe that is out, or
 * from the Prizmod on any Spectrobe.
 */
public class SerumItem extends Item {
    /** {@link #amount} of a serum that restores all HP. */
    public static final int FULL = Integer.MAX_VALUE;
    /** Wait between serums used in the world while a Krawl is near. */
    public static final int COMBAT_COOLDOWN = 100;
    private static final double COMBAT_RANGE = 24;

    private final int amount;
    private final boolean revive;

    public SerumItem(int amount, boolean revive, Properties properties) {
        super(properties.stacksTo(16));
        this.amount = amount;
        this.revive = revive;
    }

    public boolean revives() {
        return revive;
    }

    /** The tooltip line saying what this serum does. */
    public Component effect() {
        if (revive) return Component.translatable("tooltip.spectrobesreforged.serum.revive");
        if (amount == FULL) return Component.translatable("tooltip.spectrobesreforged.serum.full");
        return Component.translatable("tooltip.spectrobesreforged.serum.amount", amount);
    }

    /**
     * Uses one serum from {@code stack} on Spectrobe {@code id} (ignored by the Revive serum). Returns null when it
     * worked, otherwise the message key saying why not; the stack is only used up when it worked.
     */
    public String use(ServerPlayer player, UUID id, ItemStack stack) {
        if (!PrizmodAccess.carries(player)) return "message.spectrobesreforged.serum.no_prizmod";
        if (revive) {
            if (!TeamDeploy.healTeam(player)) return "message.spectrobesreforged.serum.healthy";
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.team_healed").withStyle(ChatFormatting.GREEN), true);
        } else {
            var book = player.getData(ModAttachments.PRIZMOD.get());
            var found = id == null ? null : book.findAnywhere(id).orElse(null);
            if (found == null) return "message.spectrobesreforged.serum.no_spectrobe";
            if (found.isDead()) return "message.spectrobesreforged.serum.fainted";
            if (found.hpCur() >= found.hp()) return "message.spectrobesreforged.serum.healthy";
            int healed = (int) Math.min((long) found.hp(), (long) found.hpCur() + amount);
            book.replaceEntry(found.id(), found.withHpCur(healed));
            PrizmodSync.sync(player, book);
            player.displayClientMessage(Component.translatable(
                "message.spectrobesreforged.serum.healed",
                Component.translatable("spectrobesreforged.spectrobe." + found.species()),
                healed - found.hpCur()
            ).withStyle(ChatFormatting.GREEN), true);
        }
        player.serverLevel().playSound(null, player.blockPosition(), ModSounds.sfx(revive ? "heal.revive" : "heal.serum"), SoundSource.PLAYERS, 1F, 1F);
        player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1, player.getZ(), 8, .4, .5, .4, 0);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer server)) return InteractionResultHolder.success(stack);
        UUID out = TeamDeploy.outId(server);
        String problem = !revive && out == null ? "message.spectrobesreforged.serum.no_spectrobe" : use(server, out, stack);
        if (problem != null) {
            server.displayClientMessage(Component.translatable(problem), true);
            return InteractionResultHolder.fail(stack);
        }
        // In a fight serums cannot be chained: all of them wait a few seconds.
        if (!level.getEntitiesOfClass(KrawlEntity.class, server.getBoundingBox().inflate(COMBAT_RANGE)).isEmpty())
            for (var serum : ModItems.SERUMS) server.getCooldowns().addCooldown(serum.get(), COMBAT_COOLDOWN);
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(effect().copy().withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.spectrobesreforged.serum.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
