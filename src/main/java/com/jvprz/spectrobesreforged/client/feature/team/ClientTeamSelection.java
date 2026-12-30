package com.jvprz.spectrobesreforged.client.feature.team;

import com.jvprz.spectrobesreforged.client.ui.UiSounds;
import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;

/** Which team member the selection keys point at; it only ever rests on an occupied slot. */
public final class ClientTeamSelection {

    private static int selected;

    private ClientTeamSelection() {}

    /** The selected slot, moved onto the nearest occupied one if its Spectrobe left the team; -1 if the team is empty. */
    public static int selected() {
        if (occupied(selected)) return selected;
        for (int i = 0; i < 6; i++) if (occupied(i)) return selected = i;
        return -1;
    }

    /** Moves the selection to the next occupied slot in that direction, wrapping around. */
    public static void move(int direction) {
        int from = selected();
        if (from < 0) return;
        for (int step = 1; step <= 6; step++) {
            int slot = Math.floorMod(from + direction * step, 6);
            if (occupied(slot)) {
                if (slot != from) UiSounds.play("hud.select", .35F);
                selected = slot;
                return;
            }
        }
    }

    public static ClientPrizmodState.Entry entry() {
        int slot = selected();
        return slot < 0 ? null : ClientPrizmodState.TEAM.get(slot);
    }

    private static boolean occupied(int slot) {
        return slot >= 0 && slot < ClientPrizmodState.TEAM.size() && ClientPrizmodState.TEAM.get(slot) != null;
    }
}
