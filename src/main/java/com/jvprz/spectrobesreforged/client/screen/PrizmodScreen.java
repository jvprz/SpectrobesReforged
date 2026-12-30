package com.jvprz.spectrobesreforged.client.screen;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.client.screen.excavation.ExcavationHolo;
import com.jvprz.spectrobesreforged.client.ui.UiSounds;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.resources.ResourceLocation;
import static com.jvprz.spectrobesreforged.common.network.C2SOrganizePrizmod.Action.*;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.feature.team.ClientCombat;
import com.jvprz.spectrobesreforged.client.feature.team.PartBadge;
import com.jvprz.spectrobesreforged.client.screen.prizmod.*;
import com.jvprz.spectrobesreforged.client.screen.prizmod.PrizmodGuidePanel;
import com.jvprz.spectrobesreforged.client.ui.DeviceUi;
import com.jvprz.spectrobesreforged.client.ui.HealthBar;
import com.jvprz.spectrobesreforged.common.content.item.SerumItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import com.jvprz.spectrobesreforged.common.feature.training.*;
import com.jvprz.spectrobesreforged.common.feature.training.MedalSprites;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames;
import com.jvprz.spectrobesreforged.common.network.*;
import com.jvprz.spectrobesreforged.common.network.C2SEvolveSpectrobe;
import com.jvprz.spectrobesreforged.common.network.C2SUseSerum;
import com.jvprz.spectrobesreforged.common.network.SyncedGameData;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Selection and explicit actions keep the collection stable while pages/filters change. */
public final class PrizmodScreen extends AbstractContainerScreen<PrizmodMenu> {

    private static final int COLUMNS = PrizmodCollection.COLUMNS,
        ROWS = PrizmodCollection.ROWS,
        PER_PAGE = PrizmodCollection.PER_PAGE;
    private static final int DETAILS_X = 10,
        DETAILS_WIDTH = PrizmodDetailsPanel.WIDTH;
    /** The hologram panel; the tabs stand {@link #OY} above it and the team island sits to its right. */
    private static final int PANEL_WIDTH = 366,
        PANEL_HEIGHT = 226,
        OY = 20;
    private static final int GRID_X = 174,
        GRID_Y = 68,
        GRID_WIDTH = 182;
    /** Storage cells touch like an inventory's: 16x16 icons in 18x18 wells. */
    private static final int CELLS_X = 184,
        CELL = 18,
        SLOT_WIDTH = CELL,
        SLOT_HEIGHT = CELL;
    /** The team island: a header, the six adults level with the grid's rows, then the companion. */
    private static final int TEAM_X = PANEL_WIDTH + 6,
        TEAM_WIDTH = 44,
        TEAM_HEAD = 14,
        TEAM_Y = GRID_Y - TEAM_HEAD,
        TEAM_SLOT_X = TEAM_X + (TEAM_WIDTH - CELL) / 2,
        COMPANION_Y = GRID_Y + 6 * CELL + 9;
    private static final ResourceLocation PANEL = ResourceLocation.fromNamespaceAndPath(
        SpectrobesReforged.MODID, "textures/gui/prizmod/panel.png"),
        TEAM_ISLAND = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/prizmod/team.png"),
        INDEX_PANEL = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/prizmod/index.png"),
        GUIDE_PANEL = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/prizmod/guide.png"),
        PLAIN_PANEL = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "textures/gui/prizmod/plain.png");
    private static final int STORAGE = 0, INDEX = 1, GUIDE = 2, TRADE = 3;
    private static final float OPEN_TICKS = 7;
    /** Ticks a dragged Spectrobe rests on {@code <} or {@code >} before the page turns. */
    private static final int FLIP_TICKS = 10;

    private static int slotX(int slot) {
        return CELLS_X + (slot % COLUMNS) * CELL;
    }

    private static int slotY(int slot) {
        return GRID_Y + (slot / COLUMNS) * CELL;
    }

    private int tabWidth, openTicks, flipTicks, pointerX, pointerY;
    private boolean unfolding;


    private UUID selected;
    private PrizmodTradePanel tradePanel;
    private PrizmodIndexPanel indexPanel;
    private PrizmodGuidePanel guidePanel;
    // A single client-only display entity, never inserted into the world or ticked for AI.
    private final PrizmodCollection collection = new PrizmodCollection();
    private PrizmodDetailsPanel details;
    private int page, feedPage;
    private boolean feeding;
    /** The list open while {@link #feeding} shows serums instead of minerals. */
    private boolean healing;
    private EditBox pageName, jumpPage;
    private Button jumpButton;
    private Button addPage, renamePage, deletePage, earlierPage, laterPage, favorite, moveGroup;
    private final Set<UUID> marked = new LinkedHashSet<>();
    private List<UUID> holding = List.of();
    private UUID pressed;
    private double pressX, pressY;
    private boolean dragging;
    private int requestedPage = -1;
    private int beforeCreate;
    private long createTimeout;
    private int feedbackTicks;

    private String query() {
        return search == null ? "" : search.getValue();
    }

    private boolean manual() {
        return collection.manual(query());
    }

    private boolean editingPageNumber() {
        return jumpPage != null && jumpPage.isVisible();
    }

    private boolean editingName() {
        return pageName != null && pageName.isVisible();
    }

    private PrizmodLayout layout() {
        return ClientPrizmodState.layout;
    }

    private EditBox search;
    private Button filterButton, sortButton, previous, next, companion, store, team, feed, heal, evolve, back, feedPrevious, feedNext;
    private final List<PrizmodFeedButton> feedButtons = new ArrayList<>();

    public PrizmodScreen(PrizmodMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = PANEL_WIDTH + 6 + TEAM_WIDTH;
        imageHeight = PANEL_HEIGHT;
    }

    private Component text(String key, Object... args) {
        return PrizmodUi.text(key, args);
    }

    private List<String> pageNames() {
        return collection.pageNames();
    }

    private Set<UUID> favorites() {
        return collection.favorites();
    }

    private List<PrizmodHit> entries() {
        return collection.entries(query());
    }

    private PrizmodHit selection() {
        return collection.find(selected);
    }

    private int pages() {
        return collection.pages(query());
    }

    private int gridSlot(double mx, double my) {
        for (int slot = 0; slot < PER_PAGE; slot++) {
            if (inside(mx, my, slotX(slot), slotY(slot), SLOT_WIDTH, SLOT_HEIGHT)) return slot;
        }
        return -1;
    }

    private PrizmodHit[] pageEntries() {
        return collection.cells(query(), page);
    }

    private void organize(
        C2SOrganizePrizmod.Action action,
        int index,
        int destination,
        String label,
        List<UUID> ids,
        UUID expected
    ) {
        PacketDistributor.sendToServer(new C2SOrganizePrizmod(action, index, destination, label, ids, expected));
    }

    private Button command(String glyph, String hint, int x, int y, int width, Button.OnPress handler) {
        var button = addRenderableWidget(
            ExcavationHolo.button(font, Component.literal(glyph), leftPos + x, topPos + y, width, 16, handler)
        );
        button.setTooltip(Tooltip.create(text(hint)));
        return button;
    }

    private static void uiSound(String name) {
        UiSounds.play(name, .7F);
    }

    private void changePage(int destination) {
        int before = page;
        page = Math.clamp(destination, 0, pages() - 1);
        if (page != before) uiSound("prizmod.page");
        if (editingPageNumber()) {
            jumpPage.setVisible(false);
            jumpPage.setFocused(false);
        }
        if (editingName()) {
            pageName.setVisible(false);
            pageName.setFocused(false);
        }
        refresh();
    }

    private void startRename() {
        if (editingPageNumber()) {
            jumpPage.setVisible(false);
            jumpPage.setFocused(false);
        }
        pageName.setValue(pageNames().get(page));
        pageName.setVisible(true);
        setFocused(pageName);
        pageName.setFocused(true);
        refresh();
    }

    private void place(int slot) {
        PrizmodHit[] cells = pageEntries();
        var occupant = cells[slot];
        UUID expected = occupant == null ? null : occupant.entry().id();
        if (holding.size() > 1) {
            int available = 0;
            for (var hit : cells) if (hit == null || holding.contains(hit.entry().id())) available++;
            if (available < holding.size() || (expected != null && !holding.contains(expected))) {
                feedbackTicks = 50;
                return;
            }
        }
        organize(MOVE, page, page * PER_PAGE + slot, "", holding, expected);
        holding = List.of();
        marked.clear();
        refresh();
    }

    private int freeTeam() {
        for (int i = 0; i < 6; i++) if (
            i >= ClientPrizmodState.TEAM.size() || ClientPrizmodState.TEAM.get(i) == null
        ) return i;
        return -1;
    }

    /** Minerals and serums the player carries, scanned once per tick instead of every frame and per feed button. */
    private PrizmodFeeding.Supplies supplies = PrizmodFeeding.Supplies.NONE;

    private void scanMinerals() {
        supplies = PrizmodFeeding.scan(minecraft == null ? null : minecraft.player);
    }

    /** What the open list offers: serums or minerals. */
    private List<PrizmodFeeding.Source> listed() {
        return healing ? supplies.serums() : supplies.minerals();
    }

    /** Last tooltip key per button, so refresh() does not rebuild unchanged tooltips every tick. */
    private final java.util.Map<Button, String> tooltipKeys = new java.util.IdentityHashMap<>();

    private void tooltip(Button button, String key, java.util.function.Supplier<Component> text) {
        if (key.equals(tooltipKeys.put(button, key))) return;
        button.setTooltip(Tooltip.create(text.get()));
    }

    private void moveTo(int type, int index) {
        var hit = selection();
        if (hit == null) return;
        PacketDistributor.sendToServer(new C2SMoveSpectrobe(hit.type(), hit.index(), type, index, hit.entry().id()));
        feeding = false;
    }

    private Button button(String key, int x, int y, int width, Button.OnPress action) {
        return addRenderableWidget(ExcavationHolo.button(font, text(key), leftPos + x, topPos + y, width, 16, action));
    }

    @Override
    protected void init() {
        String query = search == null ? "" : search.getValue();
        super.init();
        topPos = (height - imageHeight + OY) / 2;
        tabWidth = Math.clamp(Arrays.stream(tabLabels()).mapToInt(font::width).max().orElse(0) + 18, 70, 120);
        // Kept across re-inits (window resize) so the 3D preview is not rebuilt.
        if (details == null) {
            details = new PrizmodDetailsPanel(font);
            uiSound("prizmod.open");
        }
        feedButtons.clear();
        tooltipKeys.clear();
        scanMinerals();
        search = addRenderableWidget(new EditBox(font, leftPos + GRID_X + 4, topPos + 31, 90, 10, text("search")));
        search.setBordered(false);
        search.setTextColor(ExcavationHolo.TEXT);
        search.setMaxLength(64);
        search.setHint(text("search"));
        search.setValue(query);
        search.setResponder(v -> {
            page = 0;
            marked.clear();
            holding = List.of();
        });
        filterButton = button("all", 274, 27, 48, b -> {
            collection.cycleFilter();
            page = 0;
            marked.clear();
            holding = List.of();
        });
        sortButton = button("sort_name", 326, 27, 30, b -> {
            collection.cycleSort();
            page = 0;
            marked.clear();
            holding = List.of();
        });
        previous = button("previous", GRID_X, 204, 22, b -> changePage(page - 1));
        next = button("next", 334, 204, 22, b -> changePage(page + 1));
        companion = button("companion", 10, 179, 76, b -> moveTo(2, 0));
        store = button("store", 10, 179, 76, b -> moveTo(0, Integer.MAX_VALUE));
        team = button("team", 10, 179, 76, b -> {
            int slot = freeTeam();
            if (slot >= 0) moveTo(1, slot);
        });
        evolve = button("evolve", 10, 204, DETAILS_WIDTH, b -> {
            var hit = selection();
            if (hit != null) PacketDistributor.sendToServer(new C2SEvolveSpectrobe(hit.entry().id()));
        });
        feed = button("feed", 90, 179, 76, b -> {
            feeding = true;
            healing = false;
            feedPage = 0;
        });
        // Only Adults get hurt, and only Children evolve: Heal takes Evolve's place.
        heal = button("heal", 10, 204, DETAILS_WIDTH, b -> {
            feeding = true;
            healing = true;
            feedPage = 0;
        });
        back = button("back", 10, 184, 78, b -> feeding = false);
        feedPrevious = button("previous", 94, 184, 32, b -> feedPage = Math.max(0, feedPage - 1));
        feedNext = button("next", 130, 184, 36, b -> feedPage++);
        for (int i = 0; i < 6; i++) {
            final int row = i;
            feedButtons.add(addRenderableWidget(new PrizmodFeedButton(
                font, leftPos + DETAILS_X, topPos + 53 + i * 21, () -> feedStack(row), b -> sendFeed(row)
            )));
        }
        jumpPage = addRenderableWidget(new EditBox(font, leftPos + 204, topPos + 208, 122, 10, text("jump_page")));
        jumpPage.setBordered(false);
        jumpPage.setTextColor(ExcavationHolo.TEXT);
        jumpPage.setFilter(value -> value.matches("[0-9]{0,3}"));
        jumpPage.setMaxLength(3);
        jumpPage.setVisible(false);
        jumpButton = command("", "jump_page", 200, 204, 130, b -> {
            jumpPage.setValue(Integer.toString(page + 1));
            jumpPage.setVisible(true);
            if (editingName()) {
                pageName.setVisible(false);
                pageName.setFocused(false);
            }
            jumpPage.setFocused(true);
            refresh();
        });
        pageName = addRenderableWidget(new EditBox(font, leftPos + GRID_X + 4, topPos + 51, 76, 10, text("rename_page")));
        pageName.setBordered(false);
        pageName.setTextColor(ExcavationHolo.TEXT);
        pageName.setMaxLength(PrizmodLayout.MAX_NAME);
        pageName.setVisible(false);
        addPage = command("+", "new_page", 292, 47, 15, b -> {
            beforeCreate = pageNames().size();
            requestedPage = beforeCreate;
            createTimeout = minecraft.level == null ? 0 : minecraft.level.getGameTime() + 60;
            organize(CREATE, page, 0, "", List.of(), null);
        });
        renamePage = command("…", "rename_page", 308, 47, 15, b -> {
            if (editingName()) {
                organize(RENAME, page, 0, pageName.getValue(), List.of(), null);
                pageName.setVisible(false);
                pageName.setFocused(false);
                refresh();
            } else startRename();
        });
        deletePage = command("−", "delete_page", 324, 47, 15, b -> organize(DELETE, page, 0, "", List.of(), null));
        moveGroup = command("↔", "move_group", 340, 47, 16, b -> {
            if (!holding.isEmpty()) holding = List.of();
            else if (!marked.isEmpty()) holding = List.copyOf(marked);
            else if (selected != null && layout().positions().containsKey(selected)) holding = List.of(selected);
            refresh();
        });
        earlierPage = command("«", "page_earlier", 260, 47, 15, b -> {
            organize(REORDER, page, page - 1, "", List.of(), null);
            changePage(page - 1);
        });
        laterPage = command("»", "page_later", 276, 47, 15, b -> {
            organize(REORDER, page, page + 1, "", List.of(), null);
            changePage(page + 1);
        });
        favorite = command("☆", "favorite", 147, 26, 16, b -> {
            if (selected != null) organize(FAVORITE, page, 0, "", List.of(selected), null);
        });
        refresh();
    }

    private ItemStack feedStack(int row) {
        var sources = listed();
        int at = feedPage * 6 + row;
        return at < sources.size() ? sources.get(at).stack() : ItemStack.EMPTY;
    }

    private void sendFeed(int row) {
        var hit = selection();
        scanMinerals();
        var sources = listed();
        int at = feedPage * 6 + row;
        if (hit == null || at >= sources.size()) return;
        var source = sources.get(at);
        if (healing) {
            PacketDistributor.sendToServer(new C2SUseSerum(
                hit.entry().id(), source.slot(), BuiltInRegistries.ITEM.getId(source.stack().getItem())
            ));
            return;
        }
        PacketDistributor.sendToServer(new C2SFeedSpectrobe(
            hit.entry().id(), source.slot(), source.pouchIndex(), BuiltInRegistries.ITEM.getId(source.stack().getItem())
        ));
    }

    private void refresh() {
        page = Math.min(page, pages() - 1);
        var selected = selection();
        if (selected == null) feeding = false;
        int filter = collection.filter(), sort = collection.sort();
        filterButton.setMessage(
            filter == 0
                ? text("all")
                : filter == 5
                  ? Component.literal("★")
                  : filter == 4
                    ? MedalSprites.perfect()
                    : Component.translatable(
                          "tooltip.spectrobesreforged.type." + PrizmodCollection.ELEMENT_FILTERS[filter]
                      )
        );
        tooltip(filterButton, "filter_hint", () -> text("filter_hint"));
        sortButton.setMessage(sort == 0 ? Component.literal("↕") : text(sort == 2 ? "sort_level" : "sort_name"));
        String sortHint = sort == 0 ? "sort_manual" : "sort_hint";
        tooltip(sortButton, sortHint, () -> text(sortHint));
        previous.active = page > 0;
        next.active = page < pages() - 1;
        jumpButton.setMessage(text("page", page + 1, pages()));
        jumpButton.visible = !editingPageNumber();
        boolean editable = manual();
        if (!editable && editingName()) {
            pageName.setVisible(false);
            pageName.setFocused(false);
        }
        addPage.visible = renamePage.visible = deletePage.visible = moveGroup.visible = earlierPage.visible =
            laterPage.visible = editable;
        addPage.active = pageNames().size() < PrizmodLayout.MAX_PAGES && requestedPage < 0 && !editingName();
        renamePage.setMessage(Component.literal(editingName() ? "✓" : "…"));
        deletePage.active =
            pages() > 1 &&
            Arrays.stream(pageEntries()).allMatch(Objects::isNull) &&
            !editingName() &&
            holding.isEmpty();
        earlierPage.active = previous.active && !editingName() && holding.isEmpty();
        laterPage.active = next.active && !editingName() && holding.isEmpty();
        moveGroup.active =
            !editingName() &&
            (!marked.isEmpty() ||
                !holding.isEmpty() ||
                (selected != null && layout().positions().containsKey(selected.entry().id())));
        moveGroup.setMessage(Component.literal(holding.isEmpty() ? "↔" : "×"));
        favorite.visible = !feeding && selected != null;
        favorite.setMessage(
            Component.literal(selected != null && favorites().contains(selected.entry().id()) ? "★" : "☆")
        );
        boolean child = selected != null && selected.entry().stage().equalsIgnoreCase("CHILD");
        companion.visible = !feeding && selected != null && selected.type() == 0 && child;
        team.visible = !feeding && selected != null && selected.type() == 0 && !child;
        store.visible = !feeding && selected != null && selected.type() != 0;
        feed.visible = !feeding && selected != null;
        companion.active = selected != null && child && selected.type() != 2 && selected.entry().hpCur() > 0;
        store.active = selected != null && selected.type() != 0;
        team.active = selected != null && !child && selected.type() != 1 && freeTeam() >= 0 && selected.entry().hpCur() > 0;
        tooltip(team, "team_hint", () -> text("team_hint"));
        feed.active = selected != null && selected.entry().hpCur() > 0 && !supplies.minerals().isEmpty();
        heal.visible = !feeding && selected != null && !child;
        heal.active = selected != null && selected.entry().hpCur() < selected.entry().hp() && !supplies.serums().isEmpty();
        tooltip(heal, "heal_hint", () -> text("heal_hint"));
        // A Child whose Adult form is playable can evolve from here once it meets its species' requirements.
        String adult = child && selected != null ? SyncedGameData.playableAdult(selected.entry().species()) : null;
        evolve.visible = !feeding && adult != null && holding.isEmpty() && marked.isEmpty();
        if (adult != null) {
            var e = selected.entry();
            var rules = SyncedGameData.evolution(e.species());
            boolean ready = rules == null || (e.mineralsFed() >= rules.minerals() && e.level() >= rules.level() && e.battles() >= rules.battles());
            evolve.active = ready && freeTeam() >= 0;
            evolve.setMessage(text("evolve", SpectrobeNames.name(adult, false)));
            String evolveHint = !ready ? "evolve_not_ready" : freeTeam() < 0 ? "evolve_team_full" : "evolve_hint";
            tooltip(evolve, evolveHint, () -> text(evolveHint));
        }
        back.visible = feedPrevious.visible = feedNext.visible = feeding;
        int count = listed().size(),
            last = Math.max(0, (count - 1) / 6);
        feedPage = Math.min(feedPage, last);
        feedPrevious.active = feedPage > 0;
        feedNext.active = feedPage < last;
        for (int i = 0; i < feedButtons.size(); i++) {
            feedButtons.get(i).visible = feeding && feedPage * 6 + i < count;
            feedButtons.get(i).active = selected != null;
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        openTicks++;
        if (feedbackTicks > 0) feedbackTicks--;
        turnPageWhileDragging();
        scanMinerals();
        if (requestedPage >= 0) {
            if (pageNames().size() > beforeCreate) {
                page = requestedPage;
                requestedPage = -1;
            } else if (minecraft.level != null && minecraft.level.getGameTime() >= createTimeout) requestedPage = -1;
        }
        refresh();
    }

    /** A dragged Spectrobe that rests on {@code <} or {@code >} turns the page, so it can be dropped on another one. */
    private void turnPageWhileDragging() {
        Button over = !dragging || holding.isEmpty() ? null
            : previous.active && previous.isMouseOver(pointerX, pointerY) ? previous
            : next.active && next.isMouseOver(pointerX, pointerY) ? next : null;
        if (over == null) flipTicks = 0;
        else if (++flipTicks >= FLIP_TICKS) {
            flipTicks = 0;
            changePage(page + (over == next ? 1 : -1));
        }
    }

    @Override
    public void removed() {
        uiSound("prizmod.close");
        if(tradePanel!=null)tradePanel.close();
        indexPanel=null;
        guidePanel=null;
        if (details != null) details.clear();
        super.removed();
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= leftPos + x && mx < leftPos + x + w && my >= topPos + y && my < topPos + y + h;
    }

    private PrizmodHit hit(double mx, double my) {
        int slot = gridSlot(mx, my);
        if (slot >= 0) return pageEntries()[slot];
        if (overCompanion(mx, my) && ClientPrizmodState.BABY != null) {
            return new PrizmodHit(2, 0, ClientPrizmodState.BABY);
        }
        for (int i = 0; i < 6; i++) {
            if (
                i < ClientPrizmodState.TEAM.size() &&
                ClientPrizmodState.TEAM.get(i) != null &&
                inside(mx, my, TEAM_SLOT_X, GRID_Y + i * CELL, CELL, CELL)
            ) return new PrizmodHit(1, i, ClientPrizmodState.TEAM.get(i));
        }
        return null;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (guidePanel != null) return guidePanel.mouseScrolled(vertical);
        if (indexPanel != null) return indexPanel.mouseScrolled(vertical);
        // The trade panel covers the grid: scrolling must not page it underneath.
        if (tradePanel != null) return true;
        if (vertical != 0 && inside(x, y, CELLS_X, GRID_Y, COLUMNS * CELL, ROWS * CELL)) {
            changePage(page + (vertical < 0 ? 1 : -1));
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    private boolean navigateCollection(int key) {
        var entries = entries();
        int current = -1;
        if (manual()) current = layout().positions().getOrDefault(selected, -1);
        else for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).entry().id().equals(selected)) {
                current = i;
                break;
            }
        }
        int move = switch (key) {
            case GLFW.GLFW_KEY_LEFT -> -1;
            case GLFW.GLFW_KEY_RIGHT -> 1;
            case GLFW.GLFW_KEY_UP -> -COLUMNS;
            case GLFW.GLFW_KEY_DOWN -> COLUMNS;
            case GLFW.GLFW_KEY_PAGE_UP -> -PER_PAGE;
            case GLFW.GLFW_KEY_PAGE_DOWN -> PER_PAGE;
            default -> 0;
        };
        if (move == 0) return false;
        if (manual()) {
            int start = current < 0 ? page * PER_PAGE : current;
            int index = Math.clamp(start + move, 0, pages() * PER_PAGE - 1);
            int step = Math.abs(move) == COLUMNS ? move : move > 0 ? 1 : -1;
            if (Math.abs(move) == PER_PAGE) {
                changePage(page + Integer.signum(move));
                return true;
            }
            var slots = new HashMap<Integer, PrizmodHit>();
            var positions = layout().positions();
            for (var hit : entries) {
                Integer slot = positions.get(hit.entry().id());
                if (slot != null) slots.put(slot, hit);
            }
            while (index >= 0 && index < pages() * PER_PAGE) {
                var hit = slots.get(index);
                if (hit != null) {
                    selected = hit.entry().id();
                    page = index / PER_PAGE;
                    break;
                }
                index += step;
            }
        } else {
            if (entries.isEmpty()) return true;
            int index =
                current < 0 || current / PER_PAGE != page
                    ? page * PER_PAGE
                    : Math.clamp(current + move, 0, entries.size() - 1);
            page = index / PER_PAGE;
            selected = entries.get(index).entry().id();
        }
        refresh();
        return true;
    }

    private PrizmodHit heldChild() {
        return collection.equippableChild(holding);
    }

    private int teamSlotAt(double x, double y) {
        for (int i = 0; i < 6; i++) if (inside(x, y, TEAM_SLOT_X, GRID_Y + i * CELL, CELL, CELL)) return i;
        return -1;
    }

    /**
     * Drag and drop for the team: a box Spectrobe goes into the slot it is dropped on (swapping with the one
     * there), team members swap places, and a team member dropped on the box goes back to storage.
     */
    private boolean dropHeldOnTeam(double x, double y) {
        if (holding.size() != 1) return false;
        var move = PrizmodFeeding.drop(collection.find(holding.getFirst()), teamSlotAt(x, y), gridSlot(x, y) >= 0);
        if (move == null) return false;
        PacketDistributor.sendToServer(move);
        holding = List.of();
        marked.clear();
        refresh();
        return true;
    }

    private boolean overCompanion(double x, double y) {
        return inside(x, y, TEAM_SLOT_X, COMPANION_Y, CELL, CELL);
    }

    private boolean equipHeldChild(double x, double y) {
        if (!overCompanion(x, y)) return false;
        var hit = heldChild();
        if (hit == null) return false;
        PacketDistributor.sendToServer(new C2SMoveSpectrobe(hit.type(), hit.index(), 2, 0, hit.entry().id()));
        holding = List.of();
        marked.clear();
        refresh();
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int tab = tabAt(x, y);
        if (button == 0 && tab >= 0) {
            showTab(tab);
            return true;
        }
        if(guidePanel!=null)return guidePanel.mouseClicked(x,y,button);
        if(indexPanel!=null)return indexPanel.mouseClicked(x,y,button);
        if(tradePanel!=null)return tradePanel.mouseClicked(x,y,button);
        int slot = gridSlot(x, y);
        if (button == 0 && equipHeldChild(x, y)) return true;
        if (button == 0 && slot >= 0 && manual() && !holding.isEmpty()) {
            place(slot);
            return true;
        }
        var hit = hit(x, y);
        if (button == 0 && hit != null) {
            selected = hit.entry().id();
            feeding = false;
            search.setFocused(false);
            if (manual() && slot >= 0 && hasControlDown()) {
                if (!marked.remove(selected) && marked.size() < PER_PAGE) marked.add(selected);
            } else {
                marked.clear();
                if (slot >= 0 || hit.type() == PrizmodHit.TEAM) {
                    pressed = selected;
                    pressX = x;
                    pressY = y;
                }
            }
            refresh();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if(tradePanel!=null ||indexPanel!=null ||guidePanel!=null)return true;
        // A few pixels of travel before a press becomes a drag, so a slightly shaky click still only selects.
        if (button == 0 && pressed != null && Math.hypot(x - pressX, y - pressY) >= 6) {
            holding = List.of(pressed);
            dragging = true;
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && pressed != null) {
            pressed = null;
            if (dragging) {
                dragging = false;
                if (equipHeldChild(x, y)) return true;
                if (dropHeldOnTeam(x, y)) return true;
                int slot = gridSlot(x, y);
                if (slot >= 0 && manual()) place(slot);
                else {
                    holding = List.of();
                    refresh();
                }
                return true;
            }
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if(guidePanel!=null) {
            if(key==GLFW.GLFW_KEY_ESCAPE)guidePanel.close();
            else if(minecraft!=null &&minecraft.options.keyInventory.matches(key,scanCode))onClose();
            return true;
        }
        if(indexPanel!=null) {
            if(key==GLFW.GLFW_KEY_ESCAPE)indexPanel.close();
            else if(minecraft!=null &&minecraft.options.keyInventory.matches(key,scanCode))onClose();
            return true;
        }
        if(tradePanel!=null) {
            if(key==GLFW.GLFW_KEY_ESCAPE)tradePanel.back();
            else if(minecraft!=null &&minecraft.options.keyInventory.matches(key,scanCode))onClose();
            return true;
        }
        if (editingPageNumber()) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                if (!jumpPage.getValue().isBlank()) changePage(Integer.parseInt(jumpPage.getValue()) - 1);
                return true;
            }
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                changePage(page);
                return true;
            }
            if (key != GLFW.GLFW_KEY_TAB) {
                jumpPage.setFocused(true);
                return jumpPage.keyPressed(key, scanCode, modifiers);
            }
        }
        if (editingName() && key == GLFW.GLFW_KEY_ENTER) {
            renamePage.onPress();
            return true;
        }
        if (editingName() && key == GLFW.GLFW_KEY_ESCAPE) {
            pageName.setVisible(false);
            pageName.setFocused(false);
            refresh();
            return true;
        }
        if (editingName() && key != GLFW.GLFW_KEY_TAB) {
            pageName.setFocused(true);
            return pageName.keyPressed(key, scanCode, modifiers);
        }
        if (search.isFocused()) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                search.setFocused(false);
                return true;
            }
            search.keyPressed(key, scanCode, modifiers);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && (!holding.isEmpty() || !marked.isEmpty())) {
            holding = List.of();
            marked.clear();
            refresh();
            return true;
        }
        if (feeding && key == GLFW.GLFW_KEY_ESCAPE) {
            feeding = false;
            return true;
        }
        if (!feeding && navigateCollection(key)) return true;
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char character, int modifiers) {
        // Open panels take no text; typing must not edit the hidden boxes behind them.
        if (tradePanel != null || indexPanel != null || guidePanel != null) return true;
        if (editingPageNumber()) {
            jumpPage.setFocused(true);
            return jumpPage.charTyped(character, modifiers);
        }
        if (editingName()) {
            pageName.setFocused(true);
            return pageName.charTyped(character, modifiers);
        }
        return super.charTyped(character, modifiers);
    }

    private void icon(GuiGraphics g, ClientPrizmodState.Entry e, int x, int y, int size) {
        PrizmodUi.icon(g, e, x, y, size);
    }

    // ---------------------------------------------------------------- tabs

    private Component[] tabLabels() {
        return new Component[] {
            text("collection"),
            text("index"),
            Component.translatable("gui.spectrobesreforged.guide.button"),
            Component.translatable("gui.spectrobesreforged.trade.title")
        };
    }

    private int openTab() {
        return indexPanel != null ? INDEX : guidePanel != null ? GUIDE : tradePanel != null ? TRADE : STORAGE;
    }

    /** The right edge and the top of the frame the tabs stand on: the Prizmod's panel, or the open view's frame. */
    /** Every tab draws inside the same panel, so the tabs never move. */
    private int tabsRight() {
        return leftPos + PANEL_WIDTH;
    }

    private int tabsTop() {
        return topPos;
    }

    private int tabX(int tab) {
        return tabsRight() - tabWidth * (4 - tab) - 2 * (3 - tab);
    }

    private int tabAt(double x, double y) {
        int top = tabsTop();
        if (y < top - OY || y >= top) return -1;
        for (int tab = 0; tab < 4; tab++) if (x >= tabX(tab) && x < tabX(tab) + tabWidth) return tab;
        return -1;
    }

    private void showTab(int tab) {
        if (tab == openTab()) return;
        if (tradePanel != null) tradePanel.close();
        indexPanel = null;
        guidePanel = null;
        tradePanel = null;
        holding = List.of();
        pressed = null;
        dragging = false;
        switch (tab) {
            case INDEX -> indexPanel = new PrizmodIndexPanel(() -> indexPanel = null);
            case GUIDE -> guidePanel = new PrizmodGuidePanel(() -> guidePanel = null);
            case TRADE -> tradePanel = new PrizmodTradePanel(() -> tradePanel = null);
            default -> {}
        }
        uiSound("prizmod.page");
    }

    /** The unselected tabs, then (on the storage view) the panel with a gap under the selected one, then that tab. */
    private void renderTabs(GuiGraphics g, ResourceLocation panel) {
        int selected = openTab(), top = tabsTop();
        for (int tab = 0; tab < 4; tab++) if (tab != selected) ExcavationHolo.tab(g, tabX(tab), top, tabWidth, false, false);
        if (panel != null) ExcavationHolo.panel(g, panel, PANEL_WIDTH + 2, PANEL_HEIGHT + 2, leftPos, topPos,
            tabX(selected) - 1, tabWidth + 2);
        ExcavationHolo.tab(g, tabX(selected), top, tabWidth, true, selected == TRADE);
        var labels = tabLabels();
        for (int tab = 0; tab < 4; tab++) ExcavationHolo.fitted(g, font, labels[tab], tabX(tab) + tabWidth / 2,
            top - (tab == selected ? 13 : 11), tabWidth - 8,
            tab == selected ? ExcavationHolo.HI : ExcavationHolo.alpha(ExcavationHolo.LIT, .8F));
    }

    private void tabTooltip(GuiGraphics g, int mouseX, int mouseY) {
        var hint = switch (tabAt(mouseX, mouseY)) {
            case INDEX -> text("index_hint");
            case GUIDE -> Component.translatable("gui.spectrobesreforged.guide.title");
            case TRADE -> Component.translatable("gui.spectrobesreforged.trade.storage_only");
            default -> null;
        };
        if (hint != null) g.renderTooltip(font, font.split(hint, 200), mouseX, mouseY);
    }

    // ---------------------------------------------------------------- drawing

    private static void rim(GuiGraphics g, int x, int y, int color) {
        g.renderOutline(x, y, CELL, CELL, color);
    }

    /** Whether a Spectrobe is being dragged over this cell, which then lights up as the drop target. */
    private boolean dropTarget(int x, int y, int mouseX, int mouseY) {
        return !holding.isEmpty() && inside(mouseX, mouseY, x, y, CELL, CELL);
    }

    /** A storage cell: the well is part of the panel, so only its rim, the icon and its marks are drawn here. */
    private void card(GuiGraphics g, ClientPrizmodState.Entry entry, int x, int y, int mouseX, int mouseY) {
        int px = leftPos + x,
            py = topPos + y;
        boolean target = manual() && dropTarget(x, y, mouseX, mouseY);
        if (target) rim(g, px, py, ExcavationHolo.HI);
        // The picked-up Spectrobe leaves its cell empty while it travels.
        if (entry == null || holding.contains(entry.id())) return;
        boolean active = entry.id().equals(selected);
        boolean markedEntry = marked.contains(entry.id());
        if (!target && (markedEntry || active)) rim(g, px, py, markedEntry ? ExcavationHolo.AMBER : ExcavationHolo.HI);
        else if (!target && inside(mouseX, mouseY, x, y, CELL, CELL)) rim(g, px, py, ExcavationHolo.alpha(ExcavationHolo.LIT, .8F));
        // The occupant of the drop target fades: the two will swap places.
        if (target) RenderSystem.setShaderColor(1, 1, 1, .35F);
        icon(g, entry, px + 1, py + 1, 16);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        if (favorites().contains(entry.id())) star(g, px + 12, py + 1);
        if (entry.hpCur() < entry.hp()) {
            int health = HealthBar.pixels(entry.hpCur(), entry.hp(), 16);
            g.fill(px + 1, py + 16, px + 17, py + 17, 0xc8062e36);
            g.fill(px + 1, py + 16, px + 1 + health, py + 17, 0xff73cfa9);
        }
    }

    /** A 5×4 pixel star marking a favorite. */
    private static void star(GuiGraphics g, int x, int y) {
        int c = 0xffffd270;
        g.fill(x + 2, y, x + 3, y + 1, c);
        g.fill(x, y + 1, x + 5, y + 2, c);
        g.fill(x + 1, y + 2, x + 4, y + 3, c);
        g.fill(x + 1, y + 3, x + 2, y + 4, c);
        g.fill(x + 3, y + 3, x + 4, y + 4, c);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        renderTabs(g, PANEL);
        ExcavationHolo.text(g, font, Component.translatable("gui.spectrobesreforged.prizmod"), leftPos + 8, topPos + 7,
            ExcavationHolo.TEXT);
        var count = text("count", collection.total());
        ExcavationHolo.text(g, font, count, leftPos + PANEL_WIDTH - 8 - font.width(count), topPos + 7,
            ExcavationHolo.alpha(ExcavationHolo.LIT, .7F));
        if (editingName()) ExcavationHolo.well(g, leftPos + GRID_X, topPos + 47, 84, 16);
        else {
            Component label =
                manual() && !pageNames().get(page).isEmpty()
                    ? Component.literal(pageNames().get(page))
                    : text("collection");
            ExcavationHolo.text(g, font, Component.literal(font.plainSubstrByWidth(label.getString(), manual() ? 84 : 180)),
                leftPos + GRID_X, topPos + 51, ExcavationHolo.LIT);
        }
        if (editingPageNumber()) ExcavationHolo.well(g, leftPos + 200, topPos + 204, 130, 16);
        var cells = pageEntries();
        for (int slot = 0; slot < PER_PAGE; slot++) {
            card(g, cells[slot] == null ? null : cells[slot].entry(), slotX(slot), slotY(slot), mouseX, mouseY);
        }
        if (!manual() && Arrays.stream(cells).allMatch(Objects::isNull)) {
            ExcavationHolo.centered(g, font, text("no_results"), leftPos + CELLS_X + COLUMNS * CELL / 2,
                topPos + GRID_Y + ROWS * CELL / 2 - 4, ExcavationHolo.LIT);
        }
        var pageStatus =
            feedbackTicks > 0
                ? text("move_no_room")
                : !holding.isEmpty()
                  ? text("move_destination", holding.size())
                  : !marked.isEmpty()
                    ? text("marked_count", marked.size())
                    : text("move_group_short");
        if (feedbackTicks > 0 || !holding.isEmpty() || !marked.isEmpty()) ExcavationHolo.text(g, font,
            Component.literal(font.plainSubstrByWidth(pageStatus.getString(), DETAILS_WIDTH)),
            leftPos + DETAILS_X, topPos + 208, feedbackTicks > 0 ? ExcavationHolo.AMBER : ExcavationHolo.LIT);
        var selection = selection();
        if (selection == null) g.drawWordWrap(
            font,
            text("select"),
            leftPos + DETAILS_X + 8,
            topPos + 64,
            140,
            ExcavationHolo.LIT
        );
        else details.render(g, selection.entry(), leftPos + DETAILS_X + 5, topPos, mouseX, mouseY, feeding, healing, listed().isEmpty());
        renderTeamIsland(g, mouseX, mouseY);
    }

    /** The island beside the panel: the adult team, and below a divider the companion. */
    private void renderTeamIsland(GuiGraphics g, int mouseX, int mouseY) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(TEAM_ISLAND, leftPos + TEAM_X - 1, topPos + TEAM_Y - 1, 0, 0, TEAM_WIDTH + 2, 160, TEAM_WIDTH + 2, 160);
        ExcavationHolo.fitted(g, font, text("team"), leftPos + TEAM_X + TEAM_WIDTH / 2, topPos + TEAM_Y + 3,
            TEAM_WIDTH - 4, ExcavationHolo.LIT);
        int x = leftPos + TEAM_SLOT_X;
        boolean single = holding.size() == 1;
        for (int i = 0; i < 6; i++) {
            int y = topPos + GRID_Y + i * CELL;
            var entry = i < ClientPrizmodState.TEAM.size() ? ClientPrizmodState.TEAM.get(i) : null;
            boolean travelling = entry != null && holding.contains(entry.id());
            if (single && dropTarget(TEAM_SLOT_X, GRID_Y + i * CELL, mouseX, mouseY)) rim(g, x, y, ExcavationHolo.HI);
            else if (entry != null && entry.id().equals(selected)) rim(g, x, y, ExcavationHolo.HI);
            if (entry == null || travelling) continue;
            icon(g, entry, x + 1, y + 1, 16);
            PartBadge.render(g, entry.progress().part(), x + 10, y + 10);
            // The member that is out wears a small light in the corner of its slot.
            if (ClientCombat.isOut(entry.id())) g.fill(x + 14, y + 1, x + 17, y + 4, 0xff7fe0a0);
        }
        int y = topPos + COMPANION_Y;
        var baby = ClientPrizmodState.BABY;
        if (heldChild() != null) rim(g, x, y, overCompanion(mouseX, mouseY) ? ExcavationHolo.HI : ExcavationHolo.alpha(ExcavationHolo.LIT, .8F));
        else if (baby != null && baby.id().equals(selected)) rim(g, x, y, ExcavationHolo.HI);
        icon(g, baby, x + 1, y + 1, 16);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        // The world dimming stays full screen; only the hologram unfolds from its middle.
        float open = ClientConfig.reducedMotion() ? 1 : Math.min(1, (openTicks + partial) / OPEN_TICKS);
        unfolding = open < 1;
        if (!unfolding) {
            super.renderBackground(g, mouseX, mouseY, partial);
            return;
        }
        renderTransparentBackground(g);
        float middle = topPos - OY + (imageHeight + OY) / 2F;
        float eased = 1 - (1 - open) * (1 - open) * (1 - open);
        g.pose().pushPose();
        g.pose().translate(0, middle, 0);
        g.pose().scale(1, Math.max(eased, 0.02F), 1);
        g.pose().translate(0, -middle, 0);
        renderBg(g, partial, mouseX, mouseY);
    }

    private boolean medalTooltip(GuiGraphics g, int mouseX, int mouseY) {
        var selected = selection();
        if (selected == null || feeding) return false;
        return details.medalTooltip(g, selected.entry(), leftPos + DETAILS_X + 95, topPos + PrizmodDetailsPanel.MEDAL_Y, mouseX, mouseY)
            || details.matchUpTooltip(g, selected.entry(), leftPos + DETAILS_X + 5, topPos, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int x, int y) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        pointerX = mouseX;
        pointerY = mouseY;
        if (indexPanel != null || guidePanel != null || tradePanel != null) {
            // The other tabs live inside the same panel, under the same title and tabs.
            renderTransparentBackground(g);
            renderTabs(g, indexPanel != null ? INDEX_PANEL : guidePanel != null ? GUIDE_PANEL : PLAIN_PANEL);
            ExcavationHolo.text(g, font, Component.translatable("gui.spectrobesreforged.prizmod"), leftPos + 8, topPos + 7,
                ExcavationHolo.TEXT);
            Component status = indexPanel != null ? indexPanel.progress() : guidePanel != null ? guidePanel.progress()
                : tradePanel.partner();
            if (status != null) ExcavationHolo.text(g, font, status, leftPos + PANEL_WIDTH - 8 - font.width(status),
                topPos + 7, ExcavationHolo.LIT);
            if (indexPanel != null) indexPanel.render(g, leftPos, topPos, mouseX, mouseY);
            else if (guidePanel != null) guidePanel.render(g, leftPos, topPos, mouseX, mouseY, partial);
            else tradePanel.render(g, leftPos, topPos, mouseX, mouseY, partial);
            tabTooltip(g, mouseX, mouseY);
            return;
        }
        super.render(g, mouseX, mouseY, partial);
        if (unfolding) {
            g.pose().popPose();
            unfolding = false;
            return;
        }
        tabTooltip(g, mouseX, mouseY);
        if (holding.isEmpty() && medalTooltip(g, mouseX, mouseY)) return;
        var hit = hit(mouseX, mouseY);
        if (!holding.isEmpty()) {
            var held = collection.find(holding.getFirst());
            if (held != null) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 220);
                icon(g, held.entry(), mouseX + 5, mouseY + 5, 16);
                g.pose().popPose();
            }
        } else if (hit != null && !hit.entry().id().equals(selected)) {
            g.renderTooltip(font, SpectrobeNames.name(hit.entry().species(), false), mouseX, mouseY);
        }
        if (
            holding.isEmpty() &&
            !feeding &&
            selection() != null &&
            inside(mouseX, mouseY, DETAILS_X + 5, 145, DETAILS_WIDTH - 10, 10)
        ) {
            var lines = new ArrayList<Component>();
            PrizmodDetailsPanel.addEvolutionProgress(lines, selection().entry());
            if (!lines.isEmpty()) g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
        }
        for (int row = 0; row < feedButtons.size(); row++) {
            var button = feedButtons.get(row);
            if (button.visible && button.isHovered()) {
                var stack = button.stack();
                var selected = selection();
                List<Component> lines = new ArrayList<>();
                lines.add(stack.getHoverName());
                if (stack.getItem() instanceof SerumItem serum) {
                    lines.add(serum.effect());
                    lines.add(text("one_serum"));
                    g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
                    continue;
                }
                lines.add(
                    selected != null && selected.entry().level() >= 100
                        ? text("max_level")
                        : text(
                              "mineral_xp",
                              SpectrobeLevels.mineralPercent(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath())
                          )
                );
                lines.add(text("one_mineral"));
                int at = feedPage * 6 + row;
                if (at < supplies.minerals().size() && supplies.minerals().get(at).inPouch())
                    lines.add(text("from_pouch"));
                g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
            }
        }
    }

}
