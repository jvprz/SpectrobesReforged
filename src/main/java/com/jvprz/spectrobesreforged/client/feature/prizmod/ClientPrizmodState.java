package com.jvprz.spectrobesreforged.client.feature.prizmod;

import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeProgress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ClientPrizmodState {

    private ClientPrizmodState() {}

    public static final List<Entry> BOX = new ArrayList<>();
    public static final List<Entry> TEAM = new ArrayList<>(6);
    public static PrizmodLayout layout = new PrizmodLayout();
    public static Entry BABY = null;
    /** Species index from the server: species key to a bit mask of the color variants seen. */
    private static Map<String, Integer> index = Map.of();
    private static long revision;
    public static long revision() { return revision; }

    public static record Entry(
        UUID id,
        String species,
        int color,
        String stage,
        int level,
        int hp,
        int hpCur,
        int atk,
        int def,
        int mineralsFed,
        int mineralHpBonus,
        int mineralAtkBonus,
        int mineralDefBonus,
        SpectrobeProgress progress,
        String element
    ) {
        public int xp() {
            return progress.xp();
        }

        public boolean crowned() {
            return progress.crown();
        }

        public boolean cooperative() {
            return progress.cooperative();
        }

        public int quality() {
            return progress.quality();
        }

        public int battles() {
            return progress.battles();
        }
    }

    public static void setSnapshot(List<Entry> box, List<Entry> team, Entry baby) {
        setSnapshot(box, team, baby, new PrizmodLayout());
    }

    public static void setSnapshot(List<Entry> box, List<Entry> team, Entry baby, PrizmodLayout storage) {
        layout = storage;
        BOX.clear();
        BOX.addAll(box);

        TEAM.clear();
        TEAM.addAll(team);

        BABY = baby;
        revision++;
    }

    public static Map<String, Integer> index() {
        return index;
    }

    public static void setIndex(Map<String, Integer> discovered) {
        index = Map.copyOf(discovered);
        revision++;
    }

    /**
     * Applies changes since the previous snapshot or delta.
     *
     * @param boxOrder full box order, or {@code null} to keep the current order
     * @param upserts entries that are new or changed
     * @param storage new layout, or {@code null} to keep the current one
     */
    public static void applyDelta(List<UUID> boxOrder, List<Entry> upserts, List<Entry> team, Entry baby,
            PrizmodLayout storage) {
        var byId = new java.util.HashMap<UUID, Entry>(BOX.size() * 2);
        for (var entry : BOX) byId.put(entry.id(), entry);
        for (var entry : upserts) byId.put(entry.id(), entry);
        if (boxOrder != null) {
            var ordered = new ArrayList<Entry>(boxOrder.size());
            for (var id : boxOrder) {
                var entry = byId.get(id);
                if (entry != null) ordered.add(entry);
            }
            BOX.clear();
            BOX.addAll(ordered);
        } else {
            for (int i = 0; i < BOX.size(); i++) BOX.set(i, byId.get(BOX.get(i).id()));
        }
        TEAM.clear();
        TEAM.addAll(team);
        BABY = baby;
        if (storage != null) layout = storage;
        revision++;
    }
}
