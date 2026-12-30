package com.jvprz.spectrobesreforged.common.feature.prizmod.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.*;
import net.minecraft.core.UUIDUtil;

/** Storage coordinates belong to collection IDs, independently of the dense save list. */
public final class PrizmodLayout {

    /** A page is a 9x7 grid. Saves from before it carry no {@code page_size} and used 6x5 pages of 30. */
    public static final int PAGE_SIZE = 63;
    static final int LEGACY_PAGE_SIZE = 30;
    public static final int MAX_PAGES = 547;
    public static final int MAX_NAME = 24;
    public static final Codec<PrizmodLayout> CODEC = RecordCodecBuilder.create(i ->
        i
            .group(
                Codec.STRING.listOf().fieldOf("pages").forGetter(PrizmodLayout::pages),
                Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.INT)
                    .fieldOf("positions")
                    .forGetter(PrizmodLayout::positions),
                UUIDUtil.STRING_CODEC.listOf()
                    .fieldOf("favorites")
                    .forGetter(l -> List.copyOf(l.favorites)),
                Codec.INT.optionalFieldOf("page_size", LEGACY_PAGE_SIZE).forGetter(l -> PAGE_SIZE)
            )
            .apply(i, PrizmodLayout::new)
    );

    private final List<String> pages = new ArrayList<>();
    private final Map<UUID, Integer> positions = new LinkedHashMap<>();
    private final Set<UUID> favorites = new LinkedHashSet<>();

    public PrizmodLayout() {
        this(List.of(""), Map.of(), List.of());
    }

    public PrizmodLayout(List<String> pages, Map<UUID, Integer> positions, List<UUID> favorites) {
        this(pages, positions, favorites, PAGE_SIZE);
    }

    /** A layout saved with pages of {@code savedPageSize}: every Spectrobe keeps its page and its order on it. */
    PrizmodLayout(List<String> pages, Map<UUID, Integer> positions, List<UUID> favorites, int savedPageSize) {
        if (savedPageSize != PAGE_SIZE) positions = migrate(positions, savedPageSize);
        pages.stream().limit(MAX_PAGES).map(PrizmodLayout::cleanName).forEach(this.pages::add);
        if (this.pages.isEmpty()) this.pages.add("");
        var occupied = new BitSet();
        positions.forEach((id, slot) -> {
            if (slot >= 0 && slot < this.pages.size() * PAGE_SIZE && !occupied.get(slot)) {
                this.positions.put(id, slot);
                occupied.set(slot);
            }
        });
        this.favorites.addAll(favorites);
    }

    private static Map<UUID, Integer> migrate(Map<UUID, Integer> positions, int savedPageSize) {
        if (savedPageSize <= 0 || savedPageSize > PAGE_SIZE) return Map.of();
        var moved = new LinkedHashMap<UUID, Integer>();
        positions.forEach((id, slot) -> {
            if (slot >= 0) moved.put(id, (slot / savedPageSize) * PAGE_SIZE + slot % savedPageSize);
        });
        return moved;
    }

    public PrizmodLayout copy() {
        return new PrizmodLayout(pages, positions, List.copyOf(favorites));
    }

    public List<String> pages() {
        return List.copyOf(pages);
    }

    public Map<UUID, Integer> positions() {
        return Collections.unmodifiableMap(positions);
    }

    public Set<UUID> favorites() {
        return Collections.unmodifiableSet(favorites);
    }

    private static String cleanName(String name) {
        String clean = net.minecraft.util.StringUtil.filterText(name).strip();
        return clean.substring(
            0,
            clean.offsetByCodePoints(0, Math.min(MAX_NAME, clean.codePointCount(0, clean.length())))
        );
    }

    public void synchronize(List<SpectrobeEntry> box) {
        var ids = new LinkedHashSet<UUID>();
        box.forEach(entry -> ids.add(entry.id()));
        positions.keySet().retainAll(ids);
        var occupied = new BitSet();
        positions.values().forEach(occupied::set);
        int free = 0;
        for (UUID id : ids) {
            if (positions.containsKey(id)) continue;
            free = occupied.nextClearBit(free);
            if (free >= MAX_PAGES * PAGE_SIZE) break;
            while (free >= pages.size() * PAGE_SIZE) pages.add("");
            positions.put(id, free);
            occupied.set(free);
        }
    }

    void replaceOccupant(UUID oldId, UUID newId, int slot) {
        positions.remove(oldId);
        positions.put(newId, slot);
    }

    public boolean create() {
        if (pages.size() >= MAX_PAGES) return false;
        pages.add("");
        return true;
    }

    public boolean rename(int page, String name) {
        if (!validPage(page)) return false;
        pages.set(page, cleanName(name));
        return true;
    }

    public boolean delete(int page) {
        if (
            pages.size() == 1 ||
            !validPage(page) ||
            positions
                .values()
                .stream()
                .anyMatch(i -> i / PAGE_SIZE == page)
        ) return false;
        pages.remove(page);
        positions.replaceAll((id, slot) -> slot / PAGE_SIZE > page ? slot - PAGE_SIZE : slot);
        return true;
    }

    public boolean shiftPage(int from, int to) {
        if (!validPage(from) || !validPage(to) || from == to) return false;
        Collections.swap(pages, from, to);
        positions.replaceAll((id, slot) -> {
            int page = slot / PAGE_SIZE;
            return page == from
                ? to * PAGE_SIZE + (slot % PAGE_SIZE)
                : page == to
                  ? from * PAGE_SIZE + (slot % PAGE_SIZE)
                  : slot;
        });
        return true;
    }

    public void toggleFavorite(UUID id) {
        if (!favorites.remove(id)) favorites.add(id);
    }

    private boolean validPage(int page) {
        return page >= 0 && page < pages.size();
    }

    public boolean move(List<UUID> moving, int target, UUID expectedTarget) {
        if (target < 0 || !validPage(target / PAGE_SIZE) || moving.isEmpty() || moving.size() > PAGE_SIZE) return false;
        var unique = new LinkedHashSet<>(moving);
        if (unique.size() != moving.size() || !positions.keySet().containsAll(unique)) return false;
        UUID occupant = positions
            .entrySet()
            .stream()
            .filter(e -> e.getValue() == target)
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse(null);
        if (!Objects.equals(occupant, expectedTarget)) return false;
        if (moving.size() == 1) {
            UUID id = moving.getFirst();
            int from = positions.get(id);
            positions.put(id, target);
            if (occupant != null) positions.put(occupant, from);
            return true;
        }

        var blocked = new BitSet();
        positions.forEach((id, slot) -> {
            if (!unique.contains(id)) blocked.set(slot);
        });
        if (blocked.get(target)) return false;
        int start = (target / PAGE_SIZE) * PAGE_SIZE;
        var destinations = new ArrayList<Integer>();
        for (int offset = 0; offset < PAGE_SIZE && destinations.size() < moving.size(); offset++) {
            int slot = start + ((target - start + offset) % PAGE_SIZE);
            if (!blocked.get(slot)) destinations.add(slot);
        }
        if (destinations.size() != moving.size()) return false;
        for (int i = 0; i < moving.size(); i++) positions.put(moving.get(i), destinations.get(i));
        return true;
    }

    @Override
    public boolean equals(Object other) {
        return (
            other instanceof PrizmodLayout layout &&
            pages.equals(layout.pages) &&
            positions.equals(layout.positions) &&
            favorites.equals(layout.favorites)
        );
    }

    @Override
    public int hashCode() {
        return Objects.hash(pages, positions, favorites);
    }
}
