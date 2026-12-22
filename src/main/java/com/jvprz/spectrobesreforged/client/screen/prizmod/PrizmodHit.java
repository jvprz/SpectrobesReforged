package com.jvprz.spectrobesreforged.client.screen.prizmod;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;

/**
 * Where an entry lives in the Prizmod: the box, a team slot or the companion (baby) slot.
 *
 * @param type {@link #BOX}, {@link #TEAM} or {@link #BABY}
 * @param index position in the box or team; always 0 for the companion
 */
public record PrizmodHit(int type, int index, ClientPrizmodState.Entry entry) {

    public static final int BOX = 0, TEAM = 1, BABY = 2;
}
