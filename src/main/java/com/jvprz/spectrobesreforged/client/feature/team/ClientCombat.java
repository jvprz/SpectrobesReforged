package com.jvprz.spectrobesreforged.client.feature.team;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.team.AbilityCharge;
import com.jvprz.spectrobesreforged.common.network.C2SSpectrobeCommand;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The scan key doubles as the ability key: with a team member out and a Krawl nearby, it makes the Spectrobe
 * charge and unleash its ability, which then recharges; otherwise it scans as before.
 */
public final class ClientCombat {

    private static int cooldown;
    private static java.util.UUID out;
    /** The species of the player's fighter that is out, for the ability's name. */
    private static String fighter = "";

    private ClientCombat() {}

    /** {@link #compute()} cached once per client tick; the HUD asks several times per frame. */
    private static boolean ready;

    /** Whether the key uses the ability right now: a fighter of the player's is out and a Krawl is near. */
    public static boolean ready() {
        return ready;
    }

    private static boolean compute() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return false;
        var fighters = mc.level.getEntitiesOfClass(SpectrobeEntity.class, mc.player.getBoundingBox().inflate(24),
            m -> m.isAlive() && m.isFighter() && m.evolutionTicks() == 0 && m.getOwner().orElse(null) == mc.player);
        if (fighters.isEmpty()) return false;
        fighter = fighters.getFirst().getSpeciesKey();
        return !mc.level.getEntitiesOfClass(KrawlEntity.class, mc.player.getBoundingBox().inflate(16), KrawlEntity::isAlive).isEmpty();
    }

    /** The name of the ability of the fighter that is out, such as Spikan's Hammerlash. */
    public static net.minecraft.network.chat.Component abilityName() {
        return net.minecraft.network.chat.Component.translatableWithFallback("spectrobesreforged.ability." + fighter,
            net.minecraft.network.chat.Component.translatable("spectrobesreforged.ability.generic").getString());
    }

    public static void use() {
        PacketDistributor.sendToServer(C2SSpectrobeCommand.INSTANCE);
    }

    public static void applyCooldown(int ticks) {
        cooldown = ticks;
    }

    public static void applyOut(java.util.UUID id) {
        out = id;
    }

    /** Whether this team member is the one out with the player. */
    public static boolean isOut(java.util.UUID id) {
        return id != null && id.equals(out);
    }

    /** How charged the ability is, from 0 just used to 1 ready. */
    public static float abilityReady() {
        return 1 - Math.clamp(cooldown / (float) AbilityCharge.CHARGE_MAX, 0F, 1F);
    }

    /** Charge still missing before the ability is ready; 0 when it can be used. */
    public static int cooldown() {
        return cooldown;
    }

    public static void tick() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) {
            cooldown = 0;
            out = null;
        }
        ready = compute();
        // The charge only grows with the player's hits; the server sends every change.
    }
}
