package com.jvprz.spectrobesreforged.client.screen;

import static com.jvprz.spectrobesreforged.common.network.C2SOrganizePrizmod.Action.*;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.screen.prizmod.*;
import com.jvprz.spectrobesreforged.client.ui.DeviceUi;
import com.jvprz.spectrobesreforged.common.content.item.MineralItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import com.jvprz.spectrobesreforged.common.feature.training.*;
import com.jvprz.spectrobesreforged.common.network.*;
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
    private static final int GRID_X = 174,
        GRID_Y = 68,
        GRID_WIDTH = 182;
    private static final int SLOT_STEP_X = 30,
        SLOT_STEP_Y = 26,
        SLOT_WIDTH = 28,
        SLOT_HEIGHT = 24;

    private static int slotX(int slot) {
        return GRID_X + 2 + (slot % COLUMNS) * SLOT_STEP_X;
    }

    private static int slotY(int slot) {
        return GRID_Y + 2 + (slot / COLUMNS) * SLOT_STEP_Y;
    }


    private UUID selected;
    private PrizmodTradePanel tradePanel;
    private PrizmodIndexPanel indexPanel;
    private com.jvprz.spectrobesreforged.client.screen.prizmod.PrizmodGuidePanel guidePanel;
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
        imageWidth = 366;
        imageHeight = 255;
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
            DeviceUi.button(font, Component.literal(glyph), leftPos + x, topPos + y, width, 16, handler)
        );
        button.setTooltip(Tooltip.create(text(hint)));
        return button;
    }

    private void uiSound(String name) {
        if (minecraft != null) minecraft.getSoundManager().play(
            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                com.jvprz.spectrobesreforged.common.registry.ModSounds.sfx(name), 1F, .7F));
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

    /** A mineral to feed: in inventory slot {@code slot}, or at {@code pouchIndex} inside the pouch there. */
    private record MineralSource(int slot, int pouchIndex, ItemStack stack) {}

    /** Minerals in the inventory and its pouches, scanned once per tick instead of every frame and per feed button. */
    private List<MineralSource> mineralSlots = List.of();

    private List<MineralSource> minerals() {
        return mineralSlots;
    }

    private void scanMinerals() {
        List<MineralSource> sources = new ArrayList<>();
        if (minecraft != null && minecraft.player != null) for (int i = 0; i < 36; i++) {
            var stack = minecraft.player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof MineralItem) sources.add(new MineralSource(i, C2SFeedSpectrobe.INVENTORY, stack));
            else if (stack.getItem() instanceof com.jvprz.spectrobesreforged.common.content.item.MineralPouchItem) {
                var inside = com.jvprz.spectrobesreforged.common.content.item.MineralPouchItem.items(stack);
                for (int j = 0; j < inside.size(); j++)
                    if (inside.get(j).getItem() instanceof MineralItem) sources.add(new MineralSource(i, j, inside.get(j)));
            }
        }
        mineralSlots = sources;
        List<MineralSource> serums = new ArrayList<>();
        if (minecraft != null && minecraft.player != null) for (int i = 0; i < 36; i++) {
            var stack = minecraft.player.getInventory().getItem(i);
            if (stack.getItem() instanceof com.jvprz.spectrobesreforged.common.content.item.SerumItem)
                serums.add(new MineralSource(i, C2SFeedSpectrobe.INVENTORY, stack));
        }
        serumSlots = serums;
    }

    /** Serums in the inventory, scanned with the minerals. */
    private List<MineralSource> serumSlots = List.of();

    /** What the open list offers: serums or minerals. */
    private List<MineralSource> listed() {
        return healing ? serumSlots : mineralSlots;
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
        return addRenderableWidget(DeviceUi.button(font, text(key), leftPos + x, topPos + y, width, 16, action));
    }

    @Override
    protected void init() {
        String query = search == null ? "" : search.getValue();
        super.init();
        // Kept across re-inits (window resize) so the 3D preview is not rebuilt.
        if (details == null) {
            details = new PrizmodDetailsPanel(font);
            uiSound("prizmod.open");
        }
        feedButtons.clear();
        tooltipKeys.clear();
        scanMinerals();
        var trade=addRenderableWidget(DeviceUi.button(font,Component.translatable("gui.spectrobesreforged.trade.title"),
                leftPos+92,topPos+6,76,16,b->tradePanel=new PrizmodTradePanel(()->tradePanel=null)));
        trade.setTooltip(Tooltip.create(Component.translatable("gui.spectrobesreforged.trade.storage_only")));
        var index=addRenderableWidget(DeviceUi.button(font,text("index"),
                leftPos+290,topPos+6,66,16,b->indexPanel=new PrizmodIndexPanel(()->indexPanel=null)));
        index.setTooltip(Tooltip.create(text("index_hint")));
        var guide=addRenderableWidget(DeviceUi.button(font,Component.translatable("gui.spectrobesreforged.guide.button"),
                leftPos+252,topPos+6,36,16,b->guidePanel=new com.jvprz.spectrobesreforged.client.screen.prizmod.PrizmodGuidePanel(()->guidePanel=null)));
        guide.setTooltip(Tooltip.create(Component.translatable("gui.spectrobesreforged.guide.title")));
        search = addRenderableWidget(new EditBox(font, leftPos + GRID_X, topPos + 26, 96, 18, text("search")));
        search.setMaxLength(64);
        search.setHint(text("search"));
        search.setValue(query);
        search.setResponder(v -> {
            page = 0;
            marked.clear();
            holding = List.of();
        });
        filterButton = button("all", 274, 26, 48, b -> {
            collection.cycleFilter();
            page = 0;
            marked.clear();
            holding = List.of();
        });
        sortButton = button("sort_name", 326, 26, 30, b -> {
            collection.cycleSort();
            page = 0;
            marked.clear();
            holding = List.of();
        });
        previous = button("previous", GRID_X, 201, 22, b -> changePage(page - 1));
        next = button("next", 334, 201, 22, b -> changePage(page + 1));
        companion = button("companion", 10, 179, 76, b -> moveTo(2, 0));
        store = button("store", 10, 179, 76, b -> moveTo(0, Integer.MAX_VALUE));
        team = button("team", 10, 179, 76, b -> {
            int slot = freeTeam();
            if (slot >= 0) moveTo(1, slot);
        });
        evolve = button("evolve", 10, 204, DETAILS_WIDTH, b -> {
            var hit = selection();
            if (hit != null) PacketDistributor.sendToServer(new com.jvprz.spectrobesreforged.common.network.C2SEvolveSpectrobe(hit.entry().id()));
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
        jumpPage = addRenderableWidget(new EditBox(font, leftPos + 220, topPos + 201, 90, 16, text("jump_page")));
        jumpPage.setFilter(value -> value.matches("[0-9]{0,3}"));
        jumpPage.setMaxLength(3);
        jumpPage.setVisible(false);
        jumpButton = command("", "jump_page", 220, 201, 90, b -> {
            jumpPage.setValue(Integer.toString(page + 1));
            jumpPage.setVisible(true);
            if (editingName()) {
                pageName.setVisible(false);
                pageName.setFocused(false);
            }
            jumpPage.setFocused(true);
            refresh();
        });
        pageName = addRenderableWidget(new EditBox(font, leftPos + GRID_X, topPos + 47, 112, 16, text("rename_page")));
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
        earlierPage = command("«", "page_earlier", 198, 201, 16, b -> {
            organize(REORDER, page, page - 1, "", List.of(), null);
            changePage(page - 1);
        });
        laterPage = command("»", "page_later", 316, 201, 16, b -> {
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
            PacketDistributor.sendToServer(new com.jvprz.spectrobesreforged.common.network.C2SUseSerum(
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
                    ? com.jvprz.spectrobesreforged.common.feature.training.MedalSprites.perfect()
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
        feed.active = selected != null && selected.entry().hpCur() > 0 && !minerals().isEmpty();
        heal.visible = !feeding && selected != null && !child;
        heal.active = selected != null && selected.entry().hpCur() < selected.entry().hp() && !serumSlots.isEmpty();
        tooltip(heal, "heal_hint", () -> text("heal_hint"));
        // A Child whose Adult form is playable can evolve from here once it meets its species' requirements.
        String adult = child && selected != null ? com.jvprz.spectrobesreforged.common.network.SyncedGameData.playableAdult(selected.entry().species()) : null;
        evolve.visible = !feeding && adult != null && holding.isEmpty() && marked.isEmpty();
        if (adult != null) {
            var e = selected.entry();
            var rules = com.jvprz.spectrobesreforged.common.network.SyncedGameData.evolution(e.species());
            boolean ready = rules == null || (e.mineralsFed() >= rules.minerals() && e.level() >= rules.level() && e.battles() >= rules.battles());
            evolve.active = ready && freeTeam() >= 0;
            evolve.setMessage(text("evolve", com.jvprz.spectrobesreforged.common.feature.training.SpectrobeNames.name(adult, false)));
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
        if (feedbackTicks > 0) feedbackTicks--;
        scanMinerals();
        if (requestedPage >= 0) {
            if (pageNames().size() > beforeCreate) {
                page = requestedPage;
                requestedPage = -1;
            } else if (minecraft.level != null && minecraft.level.getGameTime() >= createTimeout) requestedPage = -1;
        }
        refresh();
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
        if (inside(mx, my, DETAILS_X, 223, DETAILS_WIDTH, 27) && ClientPrizmodState.BABY != null) {
            return new PrizmodHit(2, 0, ClientPrizmodState.BABY);
        }
        for (int i = 0; i < 6; i++) {
            if (
                i < ClientPrizmodState.TEAM.size() &&
                ClientPrizmodState.TEAM.get(i) != null &&
                inside(mx, my, GRID_X + i * 30, 232, 27, 18)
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
        if (vertical != 0 && inside(x, y, GRID_X, GRID_Y, GRID_WIDTH, ROWS * SLOT_STEP_Y + 2)) {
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
        for (int i = 0; i < 6; i++) if (inside(x, y, GRID_X + i * 30, 232, 27, 18)) return i;
        return -1;
    }

    /**
     * Drag and drop for the team: a box Spectrobe goes into the slot it is dropped on (swapping with the one
     * there), team members swap places, and a team member dropped on the box goes back to storage.
     */
    private boolean dropHeldOnTeam(double x, double y) {
        if (holding.size() != 1) return false;
        var hit = collection.find(holding.getFirst());
        if (hit == null || hit.type() == PrizmodHit.BABY) return false;
        int target = teamSlotAt(x, y);
        if (target >= 0) {
            if (hit.entry().stage().equalsIgnoreCase("CHILD") || (hit.type() == PrizmodHit.TEAM && hit.index() == target)) return false;
            PacketDistributor.sendToServer(new C2SMoveSpectrobe(hit.type(), hit.index(), PrizmodHit.TEAM, target, hit.entry().id()));
        } else if (hit.type() == PrizmodHit.TEAM && gridSlot(x, y) >= 0) {
            PacketDistributor.sendToServer(new C2SMoveSpectrobe(PrizmodHit.TEAM, hit.index(), PrizmodHit.BOX, Integer.MAX_VALUE, hit.entry().id()));
        } else return false;
        holding = List.of();
        marked.clear();
        refresh();
        return true;
    }

    private boolean overCompanion(double x, double y) {
        return inside(x, y, DETAILS_X, 223, DETAILS_WIDTH, 27);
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
        if (button == 0 && pressed != null && Math.abs(x - pressX) + Math.abs(y - pressY) >= 4) {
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

    private void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(leftPos + x, topPos + y, leftPos + x + w, topPos + y + h, 0xff1c2a34);
        g.renderOutline(leftPos + x, topPos + y, w, h, 0xff394e5b);
    }

    private void card(GuiGraphics g, ClientPrizmodState.Entry entry, int x, int y, int mouseX, int mouseY) {
        int px = leftPos + x,
            py = topPos + y;
        if (entry != null && holding.contains(entry.id())) {
            g.fill(px, py, px + SLOT_WIDTH, py + SLOT_HEIGHT, 0xff14232c);
            g.renderOutline(px, py, SLOT_WIDTH, SLOT_HEIGHT, 0xff405761);
            return;
        }
        boolean active = entry != null && entry.id().equals(selected);
        boolean hover = entry != null && inside(mouseX, mouseY, x, y, SLOT_WIDTH, SLOT_HEIGHT);
        g.fill(
            px,
            py,
            px + SLOT_WIDTH,
            py + SLOT_HEIGHT,
            active ? 0xff315365 : entry == null ? 0xff182933 : 0xff233b48
        );
        boolean markedEntry = entry != null && (marked.contains(entry.id()) || holding.contains(entry.id()));
        if (
            active ||
            hover ||
            markedEntry ||
            (!holding.isEmpty() && inside(mouseX, mouseY, x, y, SLOT_WIDTH, SLOT_HEIGHT))
        ) {
            g.renderOutline(
                px,
                py,
                SLOT_WIDTH,
                SLOT_HEIGHT,
                markedEntry ? 0xffefc57c : active ? DeviceUi.ACCENT : 0xff739ca8
            );
        }
        if (entry == null) return;
        icon(g, entry, px + 6, py + 3, 16);
        if (favorites().contains(entry.id())) star(g, px + 22, py + 2);
        if (entry.hpCur() < entry.hp()) {
            int health = (int) ((22L * entry.hpCur()) / Math.max(1, entry.hp()));
            g.fill(px + 3, py + 21, px + 25, py + 22, 0xff172831);
            g.fill(px + 3, py + 21, px + 3 + health, py + 22, 0xff73cfa9);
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
        DeviceUi.frame(g, leftPos, topPos, imageWidth, imageHeight);
        g.drawString(
            font,
            Component.translatable("gui.spectrobesreforged.prizmod"),
            leftPos + 10,
            topPos + 8,
            DeviceUi.TEXT,
            false
        );
        int total = collection.total();
        g.drawString(font, text("count", total), leftPos + GRID_X, topPos + 8, 0xff9eb6c5, false);
        panel(g, GRID_X, GRID_Y, GRID_WIDTH, ROWS * SLOT_STEP_Y + 2);
        if (!editingName()) {
            Component label =
                manual() && !pageNames().get(page).isEmpty()
                    ? Component.literal(pageNames().get(page))
                    : text("collection");
            g.drawString(
                font,
                font.plainSubstrByWidth(label.getString(), manual() ? 112 : 180),
                leftPos + GRID_X,
                topPos + 51,
                0xff9eb6c5,
                false
            );
        }
        var cells = pageEntries();
        for (int slot = 0; slot < PER_PAGE; slot++) {
            card(g, cells[slot] == null ? null : cells[slot].entry(), slotX(slot), slotY(slot), mouseX, mouseY);
        }
        if (!manual() && Arrays.stream(cells).allMatch(Objects::isNull)) {
            g.drawCenteredString(font, text("no_results"), leftPos + GRID_X + GRID_WIDTH / 2, topPos + 122, 0xffa8bbc6);
        }
        var pageStatus =
            feedbackTicks > 0
                ? text("move_no_room")
                : !holding.isEmpty()
                  ? text("move_destination", holding.size())
                  : !marked.isEmpty()
                    ? text("marked_count", marked.size())
                    : text("move_group_short");
        if (feedbackTicks > 0 || !holding.isEmpty() || !marked.isEmpty()) g.drawString(
            font,
            font.plainSubstrByWidth(pageStatus.getString(), DETAILS_WIDTH),
            leftPos + DETAILS_X,
            topPos + 208,
            0xffa6c1cd,
            false
        );
        panel(g, DETAILS_X, 24, DETAILS_WIDTH, 178);
        var selection = selection();
        if (selection == null) g.drawWordWrap(
            font,
            text("select"),
            leftPos + DETAILS_X + 8,
            topPos + 64,
            140,
            0xffb5c8d4
        );
        else details.render(g, selection.entry(), leftPos + DETAILS_X + 5, topPos, mouseX, mouseY, feeding, healing, listed().isEmpty());
        panel(g, DETAILS_X, 223, DETAILS_WIDTH, 27);
        boolean canEquip = heldChild() != null;
        if (canEquip) g.renderOutline(
            leftPos + DETAILS_X,
            topPos + 223,
            DETAILS_WIDTH,
            27,
            overCompanion(mouseX, mouseY) ? DeviceUi.ACCENT : 0xff62888c
        );
        g.drawString(
            font,
            text("companion"),
            leftPos + 15,
            topPos + 226,
            canEquip ? DeviceUi.ACCENT : 0xff8db7cc,
            false
        );
        var baby = ClientPrizmodState.BABY;
        var babyName = baby == null ? text("empty") : SpectrobeNames.name(baby.species(), false);
        g.drawString(
            font,
            net.minecraft.locale.Language.getInstance().getVisualOrder(font.substrByWidth(babyName, 119)),
            leftPos + 15,
            topPos + 238,
            0xffdbe8ee,
            false
        );
        icon(g, baby, leftPos + 145, topPos + 229, 16);
        g.drawString(font, text("team_label"), leftPos + GRID_X, topPos + 222, 0xff8db7cc, false);
        for (int i = 0; i < 6; i++) {
            int x = GRID_X + i * 30;
            panel(g, x, 232, 27, 18);
            var entry = i < ClientPrizmodState.TEAM.size() ? ClientPrizmodState.TEAM.get(i) : null;
            if (entry != null && entry.id().equals(selected)) g.renderOutline(
                leftPos + x,
                topPos + 232,
                27,
                18,
                DeviceUi.ACCENT
            );
            icon(g, entry, leftPos + x + 5, topPos + 233, 16);
            if (entry != null) com.jvprz.spectrobesreforged.client.feature.team.PartBadge.render(g, entry.progress().part(), leftPos + x + 18, topPos + 241);
            // The member that is out wears a small light in the corner of its slot.
            if (entry != null && com.jvprz.spectrobesreforged.client.feature.team.ClientCombat.isOut(entry.id()))
                g.fill(leftPos + x + 21, topPos + 233, leftPos + x + 25, topPos + 237, 0xff7fe0a0);
        }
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
        if(guidePanel!=null) {guidePanel.render(g,width,height,mouseX,mouseY,partial);return;}
        if(indexPanel!=null) {indexPanel.render(g,width,height,mouseX,mouseY,partial);return;}
        if(tradePanel!=null) {tradePanel.render(g,width,height,mouseX,mouseY,partial);return;}
        super.render(g, mouseX, mouseY, partial);
        if (holding.isEmpty() && medalTooltip(g, mouseX, mouseY)) return;
        var hit = hit(mouseX, mouseY);
        if (!holding.isEmpty()) {
            var held = collection.find(holding.getFirst());
            if (held != null && held.type() == PrizmodHit.BOX) {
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
                if (stack.getItem() instanceof com.jvprz.spectrobesreforged.common.content.item.SerumItem serum) {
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
                if (at < minerals().size() && minerals().get(at).pouchIndex() != C2SFeedSpectrobe.INVENTORY)
                    lines.add(text("from_pouch"));
                g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
            }
        }
    }

}
