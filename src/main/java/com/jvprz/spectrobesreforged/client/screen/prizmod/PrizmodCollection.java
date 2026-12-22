package com.jvprz.spectrobesreforged.client.screen.prizmod;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import java.util.*;
import java.util.function.Function;
import net.minecraft.locale.Language;

/**
 * The collection as the Prizmod screen shows it: search, element/medal/favorite filters, sorting,
 * pages and the cells of one page. Results are cached and rebuilt only when the synced state, the
 * layout or the view settings change, so drawing a frame never rescans the box.
 */
public final class PrizmodCollection {

    public static final int COLUMNS = 6, ROWS = 5, PER_PAGE = COLUMNS * ROWS;
    public static final int FILTERS = 6, SORTS = 3;
    /** Filters 1–3 match these elements; 4 is perfect (crowned) and 5 is favorites. */
    public static final String[] ELEMENT_FILTERS = { "", "corona", "aurora", "flash" };

    private int filter, sort;

    private record ViewKey(long revision, PrizmodLayout layout, String query, int filter, int sort,
            Language language, boolean medals) {}

    private ViewKey viewKey;
    private List<PrizmodHit> view = List.of();
    private PrizmodLayout namesLayout;
    private List<String> pageNames = List.of();
    private Set<UUID> favorites = Set.of();
    private List<PrizmodHit> cellsView;
    private PrizmodLayout cellsLayout;
    private int cellsPage = -1;
    private PrizmodHit[] cells;
    private long indexRevision = -1;
    private final Map<UUID, PrizmodHit> index = new HashMap<>();
    private int total;

    public int filter() {
        return filter;
    }

    public int sort() {
        return sort;
    }

    public void cycleFilter() {
        filter = (filter + 1) % FILTERS;
    }

    public void cycleSort() {
        sort = (sort + 1) % SORTS;
    }

    private static PrizmodLayout layout() {
        return ClientPrizmodState.layout;
    }

    private static String normalize(String query) {
        return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    }

    /** Manual order: the player's own pages and slots, only shown without search, filter or sort. */
    public boolean manual(String query) {
        return sort == 0 && filter == 0 && (query == null || query.isBlank());
    }

    public List<String> pageNames() {
        if (namesLayout != layout()) {
            namesLayout = layout();
            pageNames = namesLayout.pages();
            favorites = namesLayout.favorites();
        }
        return pageNames;
    }

    public Set<UUID> favorites() {
        pageNames();
        return favorites;
    }

    /** Box entries matching the search and filter, in the chosen sort order. */
    public List<PrizmodHit> entries(String rawQuery) {
        String query = normalize(rawQuery);
        var key = new ViewKey(ClientPrizmodState.revision(), layout(), query, filter, sort,
            Language.getInstance(), ClientConfig.nameMedals());
        if (key.equals(viewKey)) return view;
        var names = new HashMap<UUID, String>();
        Function<ClientPrizmodState.Entry, String> displayName =
            entry -> names.computeIfAbsent(entry.id(), id -> PrizmodUi.name(entry).getString());
        List<PrizmodHit> result = new ArrayList<>();
        var favoriteIds = favorites();
        for (int i = 0; i < ClientPrizmodState.BOX.size(); i++) {
            var e = ClientPrizmodState.BOX.get(i);
            if (
                !query.isEmpty() &&
                !e.species().toLowerCase(Locale.ROOT).contains(query) &&
                !displayName.apply(e).toLowerCase(Locale.ROOT).contains(query)
            ) continue;
            if (filter == 4 && !e.crowned()) continue;
            if (filter == 5 && !favoriteIds.contains(e.id())) continue;
            if (filter > 0 && filter < 4 && !e.element().equals(ELEMENT_FILTERS[filter])) continue;
            result.add(new PrizmodHit(PrizmodHit.BOX, i, e));
        }
        if (sort != 0) result.sort(
            sort == 2
                ? Comparator.<PrizmodHit>comparingInt(h -> h.entry().level())
                      .reversed()
                      .thenComparing(h -> displayName.apply(h.entry()))
                : Comparator.comparing(h -> displayName.apply(h.entry()))
        );
        viewKey = key;
        view = List.copyOf(result);
        return view;
    }

    public int pages(String query) {
        return manual(query) ? pageNames().size() : Math.max(1, (entries(query).size() + PER_PAGE - 1) / PER_PAGE);
    }

    /** The {@link #PER_PAGE} cells of a page; empty slots are {@code null}. */
    public PrizmodHit[] cells(String query, int page) {
        var entries = entries(query);
        if (cells != null && cellsView == entries && cellsPage == page && cellsLayout == layout()) return cells;
        var result = new PrizmodHit[PER_PAGE];
        if (manual(query)) {
            var positions = layout().positions();
            for (var hit : entries) {
                Integer pos = positions.get(hit.entry().id());
                if (pos != null && pos / PER_PAGE == page) result[pos % PER_PAGE] = hit;
            }
        } else for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) result[i] = entries.get(page * PER_PAGE + i);
        cellsView = entries;
        cellsPage = page;
        cellsLayout = layout();
        cells = result;
        return result;
    }

    private void reindex() {
        if (indexRevision == ClientPrizmodState.revision()) return;
        index.clear();
        for (int i = 0; i < ClientPrizmodState.BOX.size(); i++) {
            var e = ClientPrizmodState.BOX.get(i);
            index.put(e.id(), new PrizmodHit(PrizmodHit.BOX, i, e));
        }
        int team = 0;
        for (int i = 0; i < ClientPrizmodState.TEAM.size(); i++) {
            var e = ClientPrizmodState.TEAM.get(i);
            if (e == null) continue;
            index.put(e.id(), new PrizmodHit(PrizmodHit.TEAM, i, e));
            team++;
        }
        var baby = ClientPrizmodState.BABY;
        if (baby != null) index.put(baby.id(), new PrizmodHit(PrizmodHit.BABY, 0, baby));
        total = ClientPrizmodState.BOX.size() + team + (baby == null ? 0 : 1);
        indexRevision = ClientPrizmodState.revision();
    }

    /** Where an entry is now, by id; rebuilt once per synced change instead of scanned every frame. */
    public PrizmodHit find(UUID id) {
        if (id == null) return null;
        reindex();
        return index.get(id);
    }

    /** Every Spectrobe in the box, team and companion slot. */
    public int total() {
        reindex();
        return total;
    }

    /** The single held box entry, if it is a healthy child that can become the companion. */
    public PrizmodHit equippableChild(List<UUID> holding) {
        if (holding.size() != 1) return null;
        var hit = find(holding.getFirst());
        return hit != null && hit.type() == PrizmodHit.BOX && hit.entry().hpCur() > 0 &&
            hit.entry().stage().equalsIgnoreCase("CHILD") ? hit : null;
    }
}
