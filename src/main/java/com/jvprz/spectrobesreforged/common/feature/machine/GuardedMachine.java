package com.jvprz.spectrobesreforged.common.feature.machine;

import net.minecraft.world.entity.player.Player;

/**
 * A machine that players take turns at (the incubator, the excavation table): opening it claims it, closing it
 * releases it, and nobody else can break it while someone's work or items are in it.
 */
public interface GuardedMachine {

    /** Lets this player in, if nobody else holds it. True when they may open its menu. */
    boolean claim(Player player);

    /** The player closed its menu. */
    void release(Player player);

    /** Whether this player may break it now; its contents still drop. */
    boolean canBreak(Player player);

    /** OPs and creative players can clear an abandoned machine. */
    static boolean bypass(Player player) {
        return player.isCreative() || player.hasPermissions(2);
    }
}
