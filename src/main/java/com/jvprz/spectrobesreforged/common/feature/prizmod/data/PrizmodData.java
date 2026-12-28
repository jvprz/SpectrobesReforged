package com.jvprz.spectrobesreforged.common.feature.prizmod.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;

public class PrizmodData {

    private final List<SpectrobeEntry> box = new ArrayList<>();
    private final List<SpectrobeEntry> team = new ArrayList<>(Collections.nCopies(6, null));
    private SpectrobeEntry babySlot;
    private PrizmodLayout layout = new PrizmodLayout();
    /**
     * Species index: every species this player has owned, with a bit per color variant seen
     * (bit 0 = color 0 …). It is a history, so trading a Spectrobe away keeps its entry.
     */
    private final Map<String, Integer> discovered = new TreeMap<>();

    public record TeamSlot(int slot, SpectrobeEntry entry) {
        public static final Codec<TeamSlot> CODEC = RecordCodecBuilder.create(inst ->
            inst
                .group(
                    Codec.INT.fieldOf("slot").forGetter(TeamSlot::slot),
                    SpectrobeEntry.CODEC.fieldOf("entry").forGetter(TeamSlot::entry)
                )
                .apply(inst, TeamSlot::new)
        );
    }

    /** Same format as {@code listOf()}, but a corrupt element is skipped (and logged) instead of failing the list. */
    private static <T> Codec<List<T>> lenientList(Codec<T> element, String field) {
        return Codec.of(
            element.listOf(),
            Codec.PASSTHROUGH.listOf().map(raw -> {
                List<T> out = new ArrayList<>();
                for (var value : raw) {
                    var result = element.parse(value);
                    result.error().ifPresent(error ->
                        com.jvprz.spectrobesreforged.SpectrobesReforged.LOGGER.warn(
                            "Skipping unreadable Prizmod {} entry: {}", field, error.message()
                        )
                    );
                    result.result().ifPresent(out::add);
                }
                return out;
            })
        );
    }

    public static final Codec<PrizmodData> CODEC = RecordCodecBuilder.create(inst ->
        inst
            .group(
                lenientList(SpectrobeEntry.CODEC, "box")
                    .optionalFieldOf("box", List.of())
                    .forGetter(d -> d.box),

                lenientList(TeamSlot.CODEC, "team")
                    .optionalFieldOf("team", List.of())
                    .forGetter(d -> {
                        List<TeamSlot> out = new ArrayList<>();
                        for (int i = 0; i < 6; i++) {
                            SpectrobeEntry e = d.team.get(i);
                            if (e != null) out.add(new TeamSlot(i, e));
                        }
                        return out;
                    }),

                SpectrobeEntry.CODEC.lenientOptionalFieldOf("babySlot").forGetter(d -> Optional.ofNullable(d.babySlot)),
                PrizmodLayout.CODEC.optionalFieldOf("layout").forGetter(d -> Optional.of(d.layout())),
                Codec.unboundedMap(Codec.STRING, Codec.INT)
                    .optionalFieldOf("discovered", Map.of())
                    .forGetter(d -> d.discovered)
            )
            .apply(inst, (boxList, teamSlots, babyOpt, savedLayout, savedIndex) -> {
                PrizmodData d = new PrizmodData();
                d.discovered.putAll(savedIndex);
                d.box.addAll(boxList);
                d.layout = savedLayout.orElseGet(PrizmodLayout::new);
                d.layout.synchronize(d.box);

                d.team.clear();
                d.team.addAll(Collections.nCopies(6, null));

                for (TeamSlot ts : teamSlots) {
                    int i = ts.slot();
                    if (i >= 0 && i < 6) {
                        d.team.set(i, ts.entry());
                    }
                }

                d.babySlot = babyOpt.orElse(null);
                return d;
            })
    );

    /** Species index: species key to a bit mask of the color variants seen. */
    public Map<String, Integer> discovered() {
        return Collections.unmodifiableMap(discovered);
    }

    /**
     * Adds every species and color currently in the box, team and companion slot to the index.
     * Older saves fill their index from what they own the first time this runs.
     *
     * @return whether anything new was recorded
     */
    public boolean recordDiscoveries() {
        boolean changed = false;
        var owned = new ArrayList<SpectrobeEntry>(box);
        team.stream().filter(Objects::nonNull).forEach(owned::add);
        if (babySlot != null) owned.add(babySlot);
        for (var entry : owned) {
            if (entry.species() == null || entry.species().isBlank()) continue;
            int bit = 1 << Math.clamp(entry.color(), 0, 2);
            int before = discovered.getOrDefault(entry.species(), 0);
            if ((before & bit) == 0) {
                discovered.put(entry.species(), before | bit);
                changed = true;
            }
        }
        return changed;
    }

    public PrizmodLayout layout() {
        layout.synchronize(box);
        return layout;
    }

    /** Whether the player starred this Spectrobe; favorites cannot be traded away. */
    public boolean isFavorite(UUID id) {
        return id != null && layout.favorites().contains(id);
    }

    // ===== BOX =====

    public List<SpectrobeEntry> getBox() {
        return Collections.unmodifiableList(box);
    }

    public Optional<SpectrobeEntry> findInBox(UUID id) {
        return box
            .stream()
            .filter(e -> e.id().equals(id))
            .findFirst();
    }

    public void addToBox(SpectrobeEntry entry) {
        box.add(entry);
    }

    public boolean removeFromBox(UUID id) {
        return box.removeIf(e -> e.id().equals(id));
    }

    public boolean hasInBox(UUID id) {
        return box.stream().anyMatch(e -> e.id().equals(id));
    }

    public SpectrobeEntry getBoxAt(int index) {
        if (index < 0 || index >= box.size()) return null;
        return box.get(index);
    }

    public SpectrobeEntry removeBoxAt(int index) {
        if (index < 0 || index >= box.size()) return null;
        return box.remove(index);
    }

    public void insertBoxAt(int index, SpectrobeEntry entry) {
        if (entry == null) return;
        if (index < 0 || index > box.size()) box.add(entry);
        else box.add(index, entry);
    }

    public boolean rearrangeBox(int from, int to) {
        if (from < 0 || from >= box.size() || to < 0 || from == to) return false;
        var layout = layout();
        var moving = box.get(from).id();
        var displaced = box.get(Math.min(to, box.size() - 1)).id();
        layout.move(List.of(moving), layout.positions().get(displaced), displaced);
        if (to >= box.size()) {
            var entry = box.remove(from);
            box.add(entry);
        } else Collections.swap(box, from, to);
        return true;
    }

    // ===== BABY =====

    public Optional<SpectrobeEntry> getBabySlot() {
        return Optional.ofNullable(babySlot);
    }

    public void setBabySlot(SpectrobeEntry entryOrNull) {
        this.babySlot = entryOrNull;
    }

    // ===== TEAM (6) =====

    public List<SpectrobeEntry> getTeamView() {
        return Collections.unmodifiableList(team);
    }

    public Optional<SpectrobeEntry> getTeamSlot(int i) {
        if (i < 0 || i >= 6) return Optional.empty();
        return Optional.ofNullable(team.get(i));
    }

    public void setTeamSlot(int i, SpectrobeEntry entryOrNull) {
        if (i < 0 || i >= 6) return;
        team.set(i, entryOrNull);
    }

    // ===== BUSQUEDA / REEMPLAZO =====

    public Optional<SpectrobeEntry> findAnywhere(UUID id) {
        if (id == null) return Optional.empty();

        for (SpectrobeEntry e : box) {
            if (e != null && id.equals(e.id())) return Optional.of(e);
        }

        for (SpectrobeEntry e : team) {
            if (e != null && id.equals(e.id())) return Optional.of(e);
        }

        if (babySlot != null && id.equals(babySlot.id())) {
            return Optional.of(babySlot);
        }

        return Optional.empty();
    }

    public boolean replaceEntry(UUID id, SpectrobeEntry newEntry) {
        if (id == null || newEntry == null) return false;

        for (int i = 0; i < box.size(); i++) {
            SpectrobeEntry e = box.get(i);
            if (e != null && id.equals(e.id())) {
                box.set(i, newEntry);
                return true;
            }
        }

        for (int i = 0; i < team.size(); i++) {
            SpectrobeEntry e = team.get(i);
            if (e != null && id.equals(e.id())) {
                team.set(i, newEntry);
                return true;
            }
        }

        if (babySlot != null && id.equals(babySlot.id())) {
            babySlot = newEntry;
            return true;
        }

        return false;
    }

    // ===== CAMBIOS COMUNES =====

    public boolean updateColorVariant(UUID spectrobeId, int color) {
        Optional<SpectrobeEntry> found = findAnywhere(spectrobeId);
        if (found.isEmpty()) return false;
        return replaceEntry(spectrobeId, found.get().withColor(color));
    }

    /** Old injured/fainted Children become usable under the exploration-only rules. */
    public void restoreProtectedChildren() {
        var entries = new java.util.ArrayList<SpectrobeEntry>(getBox());
        getTeamView().stream().filter(java.util.Objects::nonNull).forEach(entries::add);
        getBabySlot().ifPresent(entries::add);
        for (var entry : entries)
            if (entry.isChild() && entry.hpCur() != entry.hp()) replaceEntry(entry.id(), entry.healFull());
    }

    public boolean applyDamage(UUID spectrobeId, int dmg) {
        if (spectrobeId == null || dmg <= 0) return false;

        Optional<SpectrobeEntry> found = findAnywhere(spectrobeId);
        if (found.isEmpty()) return false;

        SpectrobeEntry e = found.get();
        if (e.isChild()) return false;
        int next = Math.max(0, e.hpCur() - dmg);
        return replaceEntry(spectrobeId, e.withHpCur(next));
    }

    public boolean healFull(UUID spectrobeId) {
        Optional<SpectrobeEntry> found = findAnywhere(spectrobeId);
        if (found.isEmpty()) return false;
        return replaceEntry(spectrobeId, found.get().healFull());
    }

    public boolean updateStage(UUID spectrobeId, String newStage) {
        Optional<SpectrobeEntry> found = findAnywhere(spectrobeId);
        if (found.isEmpty()) return false;
        return replaceEntry(spectrobeId, found.get().withStage(newStage));
    }

    public boolean updateStats(UUID spectrobeId, int hp, int hpCur, int atk, int def) {
        Optional<SpectrobeEntry> found = findAnywhere(spectrobeId);
        if (found.isEmpty()) return false;
        return replaceEntry(spectrobeId, found.get().withStats(hp, hpCur, atk, def));
    }

    public boolean addMineralsFed(UUID spectrobeId, int amount) {
        if (spectrobeId == null || amount <= 0) return false;

        Optional<SpectrobeEntry> found = findAnywhere(spectrobeId);
        if (found.isEmpty()) return false;

        SpectrobeEntry e = found.get();
        return replaceEntry(spectrobeId, e.withMineralsFed(e.mineralsFed() + amount));
    }

    public boolean updateMineralBonuses(UUID spectrobeId, int hpBonus, int atkBonus, int defBonus) {
        Optional<SpectrobeEntry> found = findAnywhere(spectrobeId);
        if (found.isEmpty()) return false;

        SpectrobeEntry e = found.get();
        return replaceEntry(spectrobeId, e.withMineralBonuses(hpBonus, atkBonus, defBonus));
    }

    public boolean applyMineral(UUID spectrobeId, int addHp, int addAtk, int addDef) {
        Optional<SpectrobeEntry> found = findAnywhere(spectrobeId);
        if (found.isEmpty()) return false;

        SpectrobeEntry e = found.get();
        return replaceEntry(spectrobeId, e.applyMineralBonuses(addHp, addAtk, addDef));
    }

    public void healEquippedFull() {
        for (int i = 0; i < team.size(); i++) {
            SpectrobeEntry e = team.get(i);
            if (e != null) team.set(i, e.healFull());
        }

        if (babySlot != null) {
            babySlot = babySlot.healFull();
        }
    }
}
