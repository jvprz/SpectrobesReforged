package com.jvprz.spectrobesreforged.client.screen.excavation;

import static com.jvprz.spectrobesreforged.client.screen.excavation.ExcavationBoardRenderer.*;

import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMenu;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationProfile;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationPuzzle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Purely visual feedback on the board, advanced once per client tick: chips flying off worked cells,
 * the red flash when integrity drops, the shatter when the specimen breaks and the overburden layer breaking.
 */
public final class ExcavationEffects {

    /** A small square fragment in board coordinates, falling under gravity for a few ticks. */
    public static final class Chip {

        float x, y, vx, vy;
        int life = 12;
        final int color;

        Chip(float x, float y, float vx, float vy, int color) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.color = color;
        }
    }

    private static final int MAX_CELL_CHIPS = 100;

    private final List<Chip> chips = new ArrayList<>();
    private final int[] previousCells = new int[ExcavationPuzzle.CELLS];
    private int flashTicks, previousIntegrity = 100, previousStatus, previousOpening = -1, layerBreakTicks;
    private String brokenLayerMaterial = "stone";
    private boolean snapshotReady;

    public int flashTicks() {
        return flashTicks;
    }

    public int layerBreakTicks() {
        return layerBreakTicks;
    }

    public String brokenLayerMaterial() {
        return brokenLayerMaterial;
    }

    List<Chip> chips() {
        return Collections.unmodifiableList(chips);
    }

    public void tick(ExcavationMenu menu) {
        boolean reduced = ClientConfig.reducedMotion();
        int status = menu.value(3), opening = menu.value(9);
        if (layerBreakTicks > 0) layerBreakTicks--;
        if (flashTicks > 0) flashTicks--;
        if (menu.value(1) < previousIntegrity) flashTicks = 8;
        previousIntegrity = menu.value(1);
        if (status == 2 && previousStatus == 1) {
            chips.clear();
            flashTicks = 16;
            if (!reduced) for (int i = 0; i < 24; i++) chips.add(new Chip(
                BOARD_WIDTH / 2f + ((i % 6) - 3) * 7,
                BOARD_HEIGHT / 2f + (i / 6 - 2) * 8,
                ((i % 7) - 3) * .7f,
                -1.4f - (i % 3) * .4f,
                i % 2 == 0 ? 0xffd9c79a : 0xff88847b
            ));
        }
        if (status == 1 && previousStatus == 1 && previousOpening > opening && previousOpening > 0) {
            layerBreakTicks = 12;
            brokenLayerMaterial = ExcavationProfile.openingTexture(previousOpening, menu.value(10), menu.value(18));
            if (!reduced) for (int i = 0; i < 36; i++) chips.add(new Chip(
                (i * 47) % BOARD_WIDTH,
                (i * 61) % BOARD_HEIGHT,
                ((i % 7) - 3) * .5f,
                -1.4f - (i % 4) * .35f,
                0xffc4c6c1
            ));
        }
        if (status != 1) layerBreakTicks = 0;
        previousOpening = opening;
        previousStatus = status;
        for (int i = 0; i < previousCells.length; i++) {
            int value = menu.cell(i);
            if (
                !reduced &&
                snapshotReady &&
                value != previousCells[i] &&
                chips.size() < MAX_CELL_CHIPS &&
                status == 1 &&
                i % 3 == 0
            ) chips.add(new Chip(
                (i % COLUMNS) * CELL + 2,
                (i / COLUMNS) * CELL + 2,
                (((i * 37) % 11) - 5) * .22f,
                -.6f - (i % 4) * .15f,
                (previousCells[i] & ExcavationPuzzle.DUST) != 0 ? 0xffeee3bd : 0xff968371
            ));
            previousCells[i] = value;
        }
        snapshotReady = status == 1;
        if (reduced) chips.clear();
        chips.removeIf(c -> --c.life <= 0);
        for (var c : chips) {
            c.x += c.vx;
            c.y += c.vy;
            c.vy += .12f;
        }
    }
}
