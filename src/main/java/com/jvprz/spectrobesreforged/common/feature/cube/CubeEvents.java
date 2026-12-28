package com.jvprz.spectrobesreforged.common.feature.cube;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.ElementalMineralOreBlock;
import com.jvprz.spectrobesreforged.common.content.block.MineralOreBlock;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModEffects;
import com.jvprz.spectrobesreforged.common.registry.ModMineralLoot;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** Pi's extra minerals, and handing out the cubes that Chapter 1 ties to advancements. */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class CubeEvents {

    private CubeEvents() {}

    /** Pi: one in eight mineral ores mined inside its area drops its minerals twice (never the ore block itself). */
    @SubscribeEvent
    public static void minerals(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player) || !ModEffects.has(player, PrismCube.PI)) return;
        var block = event.getState().getBlock();
        if (!(block instanceof MineralOreBlock) && !(block instanceof ElementalMineralOreBlock)) return;
        if (player.getRandom().nextInt(8) != 0) return;
        var extra = new java.util.ArrayList<ItemEntity>();
        for (var drop : event.getDrops()) {
            var stack = drop.getItem();
            if (stack.isEmpty() || stack.getItem() instanceof BlockItem) continue;
            extra.add(new ItemEntity(event.getLevel(), drop.getX(), drop.getY(), drop.getZ(), stack.copy()));
        }
        event.getDrops().addAll(extra);
    }

    /** Xi: fire and lava do not hurt (like Fire Resistance, without its own effect icon). */
    @SubscribeEvent
    public static void fire(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && CubeBonuses.active(player, PrismCube.XI) &&
            event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) event.setCanceled(true);
    }

    /** Leaving every cube behind, or having the effect cleared, removes all the bonuses at once. */
    @SubscribeEvent
    public static void expired(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Expired event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getEffectInstance() != null &&
            event.getEffectInstance().getEffect().is(ModEffects.PRISM_CUBES)) CubeBonuses.clear(player);
    }

    @SubscribeEvent
    public static void removed(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Remove event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getEffect().is(ModEffects.PRISM_CUBES)) CubeBonuses.clear(player);
    }

    /** Bonuses do not survive death: the new player entity starts without them, on both sides. */
    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.isEndConquered()) CubeBonuses.reset(player);
    }

    @SubscribeEvent
    public static void earned(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) grant(player, event.getAdvancement().id());
    }

    /** Catch up advancements earned before cubes were handed out. */
    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (var cube : PrismCube.values()) {
            if (cube.advancement == null) continue;
            var holder = player.server.getAdvancements().get(id(cube.advancement));
            if (holder != null && player.getAdvancements().getOrStartProgress(holder).isDone()) grant(player, holder.id());
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, path);
    }

    /** Gives each player each advancement cube once, ever. */
    public static void grant(ServerPlayer player, ResourceLocation advancement) {
        if (!advancement.getNamespace().equals(SpectrobesReforged.MODID)) return;
        for (var cube : PrismCube.values()) {
            if (!advancement.getPath().equals(cube.advancement)) continue;
            var granted = player.getData(ModAttachments.CUBE_GRANTS.get());
            if (granted.contains(cube.key())) continue;
            var copy = new java.util.HashSet<>(granted);
            copy.add(cube.key());
            player.setData(ModAttachments.CUBE_GRANTS.get(), copy);
            var stack = ModMineralLoot.LOOT.get(cube.id()).get().getDefaultInstance();
            var name = stack.getHoverName();
            if (!player.getInventory().add(stack)) player.drop(stack, false);
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.cube_received", name)
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }
}
