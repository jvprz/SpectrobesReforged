package com.jvprz.spectrobesreforged.common.feature.cube;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.network.S2CCubeBonuses;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Which cubes currently reach each player. Every placed cube refreshes its own bonus for a few seconds; all of
 * them show as one "Prism cubes" effect. The server keeps the expiry per cube, sends the player a bit mask so
 * the client can show the list (and Lambda can colour scan hints), and applies the attribute bonuses of the
 * combat-themed cubes itself, so nothing else appears in the effect list.
 */
@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class CubeBonuses {

    private static final Map<UUID, long[]> EXPIRES = new HashMap<>();
    private static final Map<UUID, Integer> SENT = new HashMap<>();
    /** Bonuses of the local player, as last sent by the server (client side only). */
    private static volatile int clientMask;

    private CubeBonuses() {}

    private static long now(LivingEntity entity) {
        return entity.level().getGameTime();
    }

    /** A placed cube reached {@code player}: keep its bonus for one more pulse. */
    public static void refresh(ServerPlayer player, PrismCube cube) {
        EXPIRES.computeIfAbsent(player.getUUID(), id -> new long[PrismCube.values().length])[cube.ordinal()] =
            now(player) + PrismCube.EFFECT_TICKS;
    }

    public static boolean active(LivingEntity entity, PrismCube cube) {
        if (!(entity instanceof Player player)) return false;
        if (player.level().isClientSide) return (clientMask & (1 << cube.ordinal())) != 0;
        var expires = EXPIRES.get(player.getUUID());
        return expires != null && expires[cube.ordinal()] > now(player);
    }

    public static int mask(ServerPlayer player) {
        int mask = 0;
        for (var cube : PrismCube.values()) if (active(player, cube)) mask |= 1 << cube.ordinal();
        return mask;
    }

    /** Re-reads which bonuses are still on, updates the attribute bonuses and tells the client when it changed. */
    public static void update(ServerPlayer player) {
        int mask = mask(player);
        bonus(player, Attributes.ATTACK_DAMAGE, PrismCube.ETA, 3, AttributeModifier.Operation.ADD_VALUE, mask);
        bonus(player, Attributes.BLOCK_BREAK_SPEED, PrismCube.THETA, .2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, mask);
        bonus(player, Attributes.JUMP_STRENGTH, PrismCube.MU, .1, AttributeModifier.Operation.ADD_VALUE, mask);
        bonus(player, Attributes.SAFE_FALL_DISTANCE, PrismCube.MU, 1, AttributeModifier.Operation.ADD_VALUE, mask);
        Integer sent = SENT.get(player.getUUID());
        if (sent == null || sent != mask) {
            SENT.put(player.getUUID(), mask);
            PacketDistributor.sendToPlayer(player, new S2CCubeBonuses(mask));
        }
    }

    /** Removes every bonus at once, when the effect ends or is cleared. */
    public static void clear(ServerPlayer player) {
        EXPIRES.remove(player.getUUID());
        update(player);
    }

    /** Forgets everything sent before, so a fresh player entity gets an empty mask even if it was already empty. */
    public static void reset(ServerPlayer player) {
        EXPIRES.remove(player.getUUID());
        SENT.remove(player.getUUID());
        update(player);
    }

    private static void bonus(ServerPlayer player, Holder<Attribute> attribute, PrismCube cube, double amount,
                              AttributeModifier.Operation operation, int mask) {
        var instance = player.getAttribute(attribute);
        if (instance == null) return;
        var id = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "cube_" + cube.key());
        boolean on = (mask & (1 << cube.ordinal())) != 0;
        if (on && !instance.hasModifier(id)) instance.addTransientModifier(new AttributeModifier(id, amount, operation));
        if (!on && instance.hasModifier(id)) instance.removeModifier(id);
    }

    public static void applyClient(int mask) {
        clientMask = mask;
    }

    public static int clientMask() {
        return clientMask;
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        EXPIRES.remove(event.getEntity().getUUID());
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        EXPIRES.clear();
        SENT.clear();
    }
}
