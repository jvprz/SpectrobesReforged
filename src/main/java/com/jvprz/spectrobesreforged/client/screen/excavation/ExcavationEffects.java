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

    /**
     * A fragment in board coordinates: a chip of 1 to 3 px that falls under gravity, or a dust puff grain that drifts
     * up and fades.
     */
    public static final class Chip {

        float x, y, vx, vy;
        int life;
        final int maxLife, size, color;
        final boolean puff;

        Chip(float x, float y, float vx, float vy, int color) {
            this(x, y, vx, vy, color, 2, false, 12);
        }

        Chip(float x, float y, float vx, float vy, int color, int size, boolean puff, int life) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.color = color;
            this.size = size;
            this.puff = puff;
            this.life = life;
            this.maxLife = life;
        }
    }

    public static final int LAYER_BREAK_TICKS = 14;
    private static final int[] DUST = { 0xffeee3bd, 0xffd6c8a0, 0xffc7b586, 0xfff7edd1 };
    /** Reads the colour the board showed at a pixel, so chips match the material they came from. */
    private java.util.function.IntBinaryOperator sampler = (x, y) -> 0xff968371;
    private long layerBreakSeed, random = 0x9e3779b97f4a7c15L;

    public void sampler(java.util.function.IntBinaryOperator sampler) {
        this.sampler = sampler;
    }

    public long layerBreakSeed() {
        return layerBreakSeed;
    }

    private int next(int bound) {
        random = random * 6364136223846793005L + 1442695040888963407L;
        return (int) ((random >>> 33) % bound);
    }

    /** A small cloud of pale grains around (x, y). */
    private void puff(float x, float y, int grains) {
        for (int i = 0; i < grains && chips.size() < MAX_CELL_CHIPS + 60; i++) chips.add(new Chip(
            x + next(7) - 3, y + next(7) - 3, (next(9) - 4) * .12F, -.15F - next(4) * .08F,
            DUST[next(DUST.length)], 1, true, 8 + next(6)));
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
            layerBreakTicks = LAYER_BREAK_TICKS;
            layerBreakSeed = random;
            brokenLayerMaterial = ExcavationProfile.openingTexture(previousOpening, menu.value(10), menu.value(18));
            if (!reduced) for (int i = 0; i < 36; i++) {
                int x = next(BOARD_WIDTH), y = next(BOARD_HEIGHT);
                chips.add(new Chip(x, y, (next(7) - 3) * .5f, -1.4f - next(4) * .35f, sampler.applyAsInt(x, y),
                    1 + next(3), false, 12));
                if (i % 3 == 0) puff(x, y, 4);
            }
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
            ) {
                int x = (i % COLUMNS) * CELL + next(CELL), y = (i / COLUMNS) * CELL + next(CELL);
                boolean dusty = (previousCells[i] & ExcavationPuzzle.DUST) != 0;
                chips.add(new Chip(x, y, (next(11) - 5) * .22f, -.6f - next(4) * .15f,
                    dusty ? DUST[next(DUST.length)] : sampler.applyAsInt(x, y), 1 + next(3), false, 12));
                if (next(3) == 0) puff(x, y, 3);
            }
            previousCells[i] = value;
        }
        snapshotReady = status == 1;
        if (reduced) chips.clear();
        chips.removeIf(c -> --c.life <= 0);
        for (var c : chips) {
            c.x += c.vx;
            c.y += c.vy;
            if (c.puff) c.vx *= .9f;
            else c.vy += .12f;
        }
    }
}
