package com.jvprz.spectrobesreforged.client.screen;

import static com.jvprz.spectrobesreforged.common.network.C2SOrganizePrizmod.Action.*;

import com.jvprz.spectrobesreforged.client.feature.prizmod.ClientPrizmodState;
import com.jvprz.spectrobesreforged.client.ui.DeviceUi;
import com.jvprz.spectrobesreforged.client.ui.icon.SpectrobeIcons;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.content.item.MineralItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.training.*;
import com.jvprz.spectrobesreforged.common.network.*;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Selection and explicit actions keep the collection stable while pages/filters change. */
public final class PrizmodScreen extends AbstractContainerScreen<PrizmodMenu> {

    private static final int COLUMNS = 6,
        ROWS = 5,
        PER_PAGE = COLUMNS * ROWS;
    private static final int DETAILS_X = 10,
        DETAILS_WIDTH = 156;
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

    private record Hit(int type, int index, ClientPrizmodState.Entry entry) {}

    private UUID selected;
    // A single client-only display entity, never inserted into the world or ticked for AI.
    private SpectrobeEntity preview;
    private UUID previewId;
    private String previewSpecies;
    private boolean previewAvailable;
    private int page, filter, feedPage;
    private int sort;
    private boolean feeding;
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

    private boolean manual() {
        return sort == 0 && filter == 0 && (search == null || search.getValue().isBlank());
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
    private Button filterButton, sortButton, previous, next, companion, store, team, feed, back, feedPrevious, feedNext;
    private final List<FeedButton> feedButtons = new ArrayList<>();

    public PrizmodScreen(PrizmodMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 366;
        imageHeight = 255;
    }

    private Component text(String key, Object... args) {
        return Component.translatable("gui.spectrobesreforged.prizmod_ui." + key, args);
    }

    private Component name(ClientPrizmodState.Entry entry) {
        return SpectrobeNames.name(
            entry.species(),
            com.jvprz.spectrobesreforged.common.config.ClientConfig.nameMedals() && entry.crowned(),
            com.jvprz.spectrobesreforged.common.config.ClientConfig.nameMedals() && entry.cooperative()
        );
    }

    private List<Hit> entries() {
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        List<Hit> result = new ArrayList<>();
        for (int i = 0; i < ClientPrizmodState.BOX.size(); i++) {
            var e = ClientPrizmodState.BOX.get(i);
            if (
                !query.isEmpty() &&
                !e.species().toLowerCase(Locale.ROOT).contains(query) &&
                !name(e).getString().toLowerCase(Locale.ROOT).contains(query)
            ) continue;
            if (filter == 4 && !e.crowned()) continue;
            if (filter == 5 && !layout().favorites().contains(e.id())) continue;
            if (
                filter > 0 &&
                filter < 4 &&
                !e.element().equals(new String[] { "", "corona", "aurora", "flash" }[filter])
            ) continue;
            result.add(new Hit(0, i, e));
        }
        if (sort != 0) result.sort(
            sort == 2
                ? Comparator.<Hit>comparingInt(h -> h.entry.level())
                      .reversed()
                      .thenComparing(h -> name(h.entry).getString())
                : Comparator.comparing(h -> name(h.entry).getString())
        );
        return result;
    }

    private Hit selection() {
        if (selected == null) return null;
        for (int i = 0; i < ClientPrizmodState.BOX.size(); i++) if (
            selected.equals(ClientPrizmodState.BOX.get(i).id())
        ) return new Hit(0, i, ClientPrizmodState.BOX.get(i));
        for (int i = 0; i < ClientPrizmodState.TEAM.size(); i++) {
            var e = ClientPrizmodState.TEAM.get(i);
            if (e != null && selected.equals(e.id())) return new Hit(1, i, e);
        }
        var baby = ClientPrizmodState.BABY;
        return baby != null && selected.equals(baby.id()) ? new Hit(2, 0, baby) : null;
    }

    private int pages() {
        return manual() ? layout().pages().size() : Math.max(1, (entries().size() + PER_PAGE - 1) / PER_PAGE);
    }

    private int gridSlot(double mx, double my) {
        for (int slot = 0; slot < PER_PAGE; slot++) {
            if (inside(mx, my, slotX(slot), slotY(slot), SLOT_WIDTH, SLOT_HEIGHT)) return slot;
        }
        return -1;
    }

    private Hit[] pageEntries() {
        var cells = new Hit[PER_PAGE];
        var entries = entries();
        if (manual()) {
            for (var hit : entries) {
                Integer pos = layout().positions().get(hit.entry.id());
                if (pos != null && pos / PER_PAGE == page) cells[pos % PER_PAGE] = hit;
            }
        } else {
            for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) {
                cells[i] = entries.get(page * PER_PAGE + i);
            }
        }
        return cells;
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

    private void changePage(int destination) {
        page = Math.clamp(destination, 0, pages() - 1);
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
        pageName.setValue(layout().pages().get(page));
        pageName.setVisible(true);
        setFocused(pageName);
        pageName.setFocused(true);
        refresh();
    }

    private void place(int slot) {
        Hit[] cells = pageEntries();
        var occupant = cells[slot];
        UUID expected = occupant == null ? null : occupant.entry.id();
        if (holding.size() > 1) {
            int available = 0;
            for (var hit : cells) if (hit == null || holding.contains(hit.entry.id())) available++;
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

    private List<Integer> minerals() {
        List<Integer> slots = new ArrayList<>();
        if (minecraft == null || minecraft.player == null) return slots;
        for (int i = 0; i < 36; i++) {
            var stack = minecraft.player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.getItem() instanceof MineralItem) slots.add(i);
        }
        return slots;
    }

    private void moveTo(int type, int index) {
        var hit = selection();
        if (hit == null) return;
        PacketDistributor.sendToServer(new C2SMoveSpectrobe(hit.type, hit.index, type, index, hit.entry.id()));
        feeding = false;
    }

    private Button button(String key, int x, int y, int width, Button.OnPress action) {
        return addRenderableWidget(DeviceUi.button(font, text(key), leftPos + x, topPos + y, width, 16, action));
    }

    @Override
    protected void init() {
        String query = search == null ? "" : search.getValue();
        super.init();
        feedButtons.clear();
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
            filter = (filter + 1) % 6;
            page = 0;
            marked.clear();
            holding = List.of();
        });
        sortButton = button("sort_name", 326, 26, 30, b -> {
            sort = (sort + 1) % 3;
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
        feed = button("feed", 90, 179, 76, b -> {
            feeding = true;
            feedPage = 0;
        });
        back = button("back", 10, 184, 78, b -> feeding = false);
        feedPrevious = button("previous", 94, 184, 32, b -> feedPage = Math.max(0, feedPage - 1));
        feedNext = button("next", 130, 184, 36, b -> feedPage++);
        for (int i = 0; i < 6; i++) feedButtons.add(
            addRenderableWidget(new FeedButton(leftPos + DETAILS_X, topPos + 53 + i * 21, i))
        );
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
            beforeCreate = layout().pages().size();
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

    private final class FeedButton extends Button {

        private final int row;

        FeedButton(int x, int y, int row) {
            super(x, y, 156, 20, text("feed"), b -> sendFeed(row), DEFAULT_NARRATION);
            this.row = row;
        }

        private ItemStack stack() {
            var slots = minerals();
            int at = feedPage * 6 + row;
            return at < slots.size() ? minecraft.player.getInventory().getItem(slots.get(at)) : ItemStack.EMPTY;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            var stack = stack();
            g.fill(getX(), getY(), getX() + width, getY() + height, isHoveredOrFocused() ? 0xff3b5865 : 0xff293d48);
            g.renderItem(stack, getX() + 2, getY() + 2);
            g.drawString(
                font,
                net.minecraft.locale.Language.getInstance().getVisualOrder(
                    font.substrByWidth(stack.getHoverName(), 104)
                ),
                getX() + 23,
                getY() + 6,
                0xffe5edf0,
                false
            );
            g.drawString(font, Component.literal("×" + stack.getCount()), getX() + 132, getY() + 6, 0xff9dc8db, false);
        }
    }

    private void sendFeed(int row) {
        var hit = selection();
        var slots = minerals();
        int at = feedPage * 6 + row;
        if (hit == null || at >= slots.size()) return;
        int slot = slots.get(at);
        var stack = minecraft.player.getInventory().getItem(slot);
        PacketDistributor.sendToServer(
            new C2SFeedSpectrobe(hit.entry.id(), slot, BuiltInRegistries.ITEM.getId(stack.getItem()))
        );
    }

    private void refresh() {
        page = Math.min(page, pages() - 1);
        var selected = selection();
        if (selected == null) feeding = false;
        filterButton.setMessage(
            filter == 0
                ? text("all")
                : filter == 5
                  ? Component.literal("★")
                  : filter == 4
                    ? com.jvprz.spectrobesreforged.common.feature.training.MedalSprites.perfect()
                    : Component.translatable(
                          "tooltip.spectrobesreforged.type." + new String[] { "", "corona", "aurora", "flash" }[filter]
                      )
        );
        filterButton.setTooltip(Tooltip.create(text("filter_hint")));
        sortButton.setMessage(sort == 0 ? Component.literal("↕") : text(sort == 2 ? "sort_level" : "sort_name"));
        sortButton.setTooltip(Tooltip.create(text(sort == 0 ? "sort_manual" : "sort_hint")));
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
        addPage.active = layout().pages().size() < PrizmodLayout.MAX_PAGES && requestedPage < 0 && !editingName();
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
                (selected != null && layout().positions().containsKey(selected.entry.id())));
        moveGroup.setMessage(Component.literal(holding.isEmpty() ? "↔" : "×"));
        favorite.visible = !feeding && selected != null;
        favorite.setMessage(
            Component.literal(selected != null && layout().favorites().contains(selected.entry.id()) ? "★" : "☆")
        );
        boolean child = selected != null && selected.entry.stage().equalsIgnoreCase("CHILD");
        companion.visible = !feeding && selected != null && selected.type == 0 && child;
        team.visible = !feeding && selected != null && selected.type == 0 && !child;
        store.visible = !feeding && selected != null && selected.type != 0;
        feed.visible = !feeding && selected != null;
        companion.active = selected != null && child && selected.type != 2 && selected.entry.hpCur() > 0;
        store.active = selected != null && selected.type != 0;
        team.active = selected != null && !child && selected.type != 1 && freeTeam() >= 0 && selected.entry.hpCur() > 0;
        team.setTooltip(Tooltip.create(text("team_hint")));
        feed.active = selected != null && selected.entry.hpCur() > 0 && !minerals().isEmpty();
        back.visible = feedPrevious.visible = feedNext.visible = feeding;
        int count = minerals().size(),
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
        if (requestedPage >= 0) {
            if (layout().pages().size() > beforeCreate) {
                page = requestedPage;
                requestedPage = -1;
            } else if (minecraft.level != null && minecraft.level.getGameTime() >= createTimeout) requestedPage = -1;
        }
        refresh();
    }

    @Override
    public void removed() {
        preview = null;
        previewId = null;
        previewSpecies = null;
        super.removed();
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= leftPos + x && mx < leftPos + x + w && my >= topPos + y && my < topPos + y + h;
    }

    private Hit hit(double mx, double my) {
        int slot = gridSlot(mx, my);
        if (slot >= 0) return pageEntries()[slot];
        if (inside(mx, my, DETAILS_X, 223, DETAILS_WIDTH, 27) && ClientPrizmodState.BABY != null) {
            return new Hit(2, 0, ClientPrizmodState.BABY);
        }
        for (int i = 0; i < 6; i++) {
            if (
                i < ClientPrizmodState.TEAM.size() &&
                ClientPrizmodState.TEAM.get(i) != null &&
                inside(mx, my, GRID_X + i * 30, 232, 27, 18)
            ) return new Hit(1, i, ClientPrizmodState.TEAM.get(i));
        }
        return null;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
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
            if (entries.get(i).entry.id().equals(selected)) {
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
            var slots = new HashMap<Integer, Hit>();
            var positions = layout().positions();
            for (var hit : entries) {
                Integer slot = positions.get(hit.entry.id());
                if (slot != null) slots.put(slot, hit);
            }
            while (index >= 0 && index < pages() * PER_PAGE) {
                var hit = slots.get(index);
                if (hit != null) {
                    selected = hit.entry.id();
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
            selected = entries.get(index).entry.id();
        }
        refresh();
        return true;
    }

    private Hit heldChild() {
        if (holding.size() != 1) return null;
        UUID id = holding.getFirst();
        for (int i = 0; i < ClientPrizmodState.BOX.size(); i++) {
            var entry = ClientPrizmodState.BOX.get(i);
            if (entry.id().equals(id) && entry.hpCur() > 0 && entry.stage().equalsIgnoreCase("CHILD")) {
                return new Hit(0, i, entry);
            }
        }
        return null;
    }

    private boolean overCompanion(double x, double y) {
        return inside(x, y, DETAILS_X, 223, DETAILS_WIDTH, 27);
    }

    private boolean equipHeldChild(double x, double y) {
        if (!overCompanion(x, y)) return false;
        var hit = heldChild();
        if (hit == null) return false;
        PacketDistributor.sendToServer(new C2SMoveSpectrobe(hit.type, hit.index, 2, 0, hit.entry.id()));
        holding = List.of();
        marked.clear();
        refresh();
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int slot = gridSlot(x, y);
        if (button == 0 && equipHeldChild(x, y)) return true;
        if (button == 0 && slot >= 0 && manual() && !holding.isEmpty()) {
            place(slot);
            return true;
        }
        var hit = hit(x, y);
        if (button == 0 && hit != null) {
            selected = hit.entry.id();
            feeding = false;
            search.setFocused(false);
            if (manual() && slot >= 0 && hasControlDown()) {
                if (!marked.remove(selected) && marked.size() < PER_PAGE) marked.add(selected);
            } else {
                marked.clear();
                if (slot >= 0) {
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
        if (e != null) g.blit(SpectrobeIcons.icon(e.species(), e.color()), x, y, 0, 0, size, size, size, size);
    }

    private com.jvprz.spectrobesreforged.client.model.PrizmodSpectrobeModel.Framing framing;
    private long previewStarted;

    private void renderPreview(GuiGraphics g, ClientPrizmodState.Entry entry, int x, int y, int mouseX, int mouseY) {
        g.fillGradient(x, y, x + 84, y + 70, 0xff14232d, 0xff213944);
        g.renderOutline(x, y, 84, 70, DeviceUi.EDGE);
        if (minecraft == null || minecraft.level == null) return;
        boolean reduced = com.jvprz.spectrobesreforged.common.config.ClientConfig.reducedMotion();
        if (
            !entry.id().equals(previewId) ||
            !entry.species().equals(previewSpecies) ||
            (preview != null && (preview.level() != minecraft.level || preview.isPreviewAnimationFrozen() != reduced))
        ) {
            preview = null;
            previewId = entry.id();
            previewSpecies = entry.species();
            previewAvailable = false;
            // Unknown/datapack-only species may not have client models: keep a safe portrait fallback.
            String prefix = "spectrobesreforged:";
            var resources = minecraft.getResourceManager();
            previewAvailable =
                ResourceLocation.tryParse(prefix + "geo/entity/spectrobe/" + entry.species() + ".geo.json") != null &&
                resources
                    .getResource(
                        ResourceLocation.parse(prefix + "geo/entity/spectrobe/" + entry.species() + ".geo.json")
                    )
                    .isPresent() &&
                resources
                    .getResource(
                        ResourceLocation.parse(
                            prefix + "animations/entity/spectrobe/" + entry.species() + ".animation.json"
                        )
                    )
                    .isPresent();
            if (previewAvailable) {
                framing = com.jvprz.spectrobesreforged.client.model.PrizmodSpectrobeModel.Framing.measure(
                    ResourceLocation.parse(prefix + "geo/entity/spectrobe/" + entry.species() + ".geo.json")
                );
                previewStarted = net.minecraft.Util.getMillis();
                preview = ModEntities.SPECTROBE.get().create(minecraft.level);
                if (preview != null) {
                    preview.setSpeciesKey(entry.species());
                    preview.setNoAi(true);
                    preview.setSilent(true);
                    preview.setNoGravity(true);
                    preview.setOnGround(true);
                    preview.markPrizmodPreview();
                    preview.setPreviewAnimationFrozen(reduced);
                }
            }
        }
        var texture = ResourceLocation.tryParse(
            "spectrobesreforged:textures/entity/spectrobe/" + entry.species() + "/" + entry.species() + "_color_0.png"
        );
        if (
            preview == null ||
            !previewAvailable ||
            texture == null ||
            minecraft.getResourceManager().getResource(texture).isEmpty()
        ) {
            icon(g, entry, x + 22, y + 15, 40);
            return;
        }
        preview.setTextureVariant(entry.color());
        try {
            preview.setStage(SpectrobeStage.valueOf(entry.stage().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknownStage) {
            preview.setStage(SpectrobeStage.CHILD);
        }
        // Aim slightly off-center to show the body and tail on long species.
        float time = (net.minecraft.Util.getMillis() - previewStarted) / 1000F;
        float yaw = reduced
            ? 1.10F
            : 1.10F + .16F * Mth.sin(time * 1.35F) + Mth.clamp((mouseX - x - 42) / 160F, -.19F, .19F);
        float pitch = reduced ? 0F : .065F * Mth.sin(time * .9F) + Mth.clamp((mouseY - y - 35) / 300F, -.10F, .10F);
        int scale = Mth.clamp(Math.round(Math.min(72F / framing.width(), 54F / framing.height()) / .75F), 12, 132);
        InventoryScreen.renderEntityInInventoryFollowsAngle(
            g,
            x + 2,
            y + 2,
            x + 82,
            y + 68,
            scale,
            framing.centerY() * .75F - preview.getBbHeight() / 2F,
            yaw,
            pitch,
            preview
        );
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
        if (layout().favorites().contains(entry.id())) g.fill(px + 23, py + 3, px + 25, py + 5, 0xffffd270);
        if (entry.hpCur() < entry.hp()) {
            int health = (int) ((22L * entry.hpCur()) / Math.max(1, entry.hp()));
            g.fill(px + 3, py + 21, px + 25, py + 22, 0xff172831);
            g.fill(px + 3, py + 21, px + 3 + health, py + 22, 0xff73cfa9);
        }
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
        int total =
            ClientPrizmodState.BOX.size() +
            (int) ClientPrizmodState.TEAM.stream().filter(Objects::nonNull).count() +
            (ClientPrizmodState.BABY == null ? 0 : 1);
        g.drawString(font, text("count", total), leftPos + GRID_X, topPos + 8, 0xff9eb6c5, false);
        panel(g, GRID_X, GRID_Y, GRID_WIDTH, ROWS * SLOT_STEP_Y + 2);
        if (!editingName()) {
            Component label =
                manual() && !layout().pages().get(page).isEmpty()
                    ? Component.literal(layout().pages().get(page))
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
            card(g, cells[slot] == null ? null : cells[slot].entry, slotX(slot), slotY(slot), mouseX, mouseY);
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
        else renderDetails(g, selection.entry, mouseX, mouseY);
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
        }
    }

    private void renderDetails(GuiGraphics g, ClientPrizmodState.Entry e, int mouseX, int mouseY) {
        int x = leftPos + DETAILS_X + 5,
            y = topPos;
        String title = font.plainSubstrByWidth(SpectrobeNames.name(e.species(), false).getString(), DETAILS_WIDTH - 27);
        g.drawString(font, title, x, y + 29, 0xffe1f0f5, false);
        if (feeding) {
            g.drawString(font, text("choose_mineral"), x, y + 42, 0xffa3c8da, false);
            if (minerals().isEmpty()) g.drawWordWrap(font, text("no_minerals"), x, y + 73, 145, 0xffb5c8d4);
            return;
        }
        g.drawString(
            font,
            Component.empty()
                .append(Component.translatable("spectrobe.stage." + e.stage().toLowerCase(Locale.ROOT)))
                .append(" · ")
                .append(
                    e.element().equals("unknown")
                        ? Component.literal("?")
                        : Component.translatable("tooltip.spectrobesreforged.type." + e.element())
                ),
            x,
            y + 43,
            0xff9eb6c5,
            false
        );
        renderPreview(g, e, x, y + 52, mouseX, mouseY);
        int dataX = x + 90;
        g.drawString(font, text("level", e.level()), dataX, y + 55, 0xff9cdbf7, false);
        int needed = SpectrobeLevels.required(e.level());
        var xp = needed == 0 ? text("max_level") : text("xp", e.xp(), needed);
        g.pose().pushPose();
        g.pose().translate(dataX, y + 68, 0);
        float xpScale = Math.min(1F, 55F / Math.max(1, font.width(xp)));
        g.pose().scale(xpScale, xpScale, 1);
        g.drawString(font, xp, 0, 0, 0xffa8cfe4, false);
        g.pose().popPose();
        g.fill(dataX, y + 79, dataX + 54, y + 82, 0xff0e1b24);
        g.fill(
            dataX,
            y + 79,
            dataX + (needed == 0 ? 54 : (int) Math.min(54, (54L * e.xp()) / needed)),
            y + 82,
            DeviceUi.ACCENT
        );
        if (e.quality() >= 0) g.drawString(
            font,
            font.plainSubstrByWidth(text("quality", SpectrobeLevels.qualityPercent(e.quality())).getString(), 55),
            dataX,
            y + 88,
            0xffdfcf8e,
            false
        );
        if (e.crowned()) medalSlot(g, "crown", dataX, y + 103);
        if (e.cooperative()) medalSlot(g, "coop", dataX + 16, y + 103);
        g.drawString(font, text("health", e.hpCur(), e.hp()), x, y + 124, 0xff9fd8b9, false);
        g.drawString(font, text("stats", e.atk(), e.def()), x, y + 135, 0xffd1dce4, false);
        var rules = com.jvprz.spectrobesreforged.common.network.SyncedGameData.evolution(e.species());
        Component progress =
            rules == null || rules.minerals() == 0
                ? text("counters", e.mineralsFed(), e.battles())
                : text("evolution_minerals", Math.min(e.mineralsFed(), rules.minerals()), rules.minerals());
        g.drawString(
            font,
            font.plainSubstrByWidth(progress.getString(), DETAILS_WIDTH - 10),
            x,
            y + 146,
            0xff93a9b7,
            false
        );
    }

    private void medalSlot(GuiGraphics g, String medal, int x, int y) {
        g.fill(x, y, x + 13, y + 11, 0xff14232e);
        var texture = ResourceLocation.fromNamespaceAndPath(
            "spectrobesreforged",
            "textures/gui/medals/" + medal + ".png"
        );
        g.blit(texture, x + 2, y + 1, 0, 0, 9, 9, 9, 9);
    }

    private boolean medalTooltip(GuiGraphics g, int mouseX, int mouseY) {
        var selected = selection();
        if (selected == null || feeding) return false;
        var entry = selected.entry;
        int x = leftPos + DETAILS_X + 95,
            y = topPos + 103;
        if (entry.crowned()) {
            if (mouseX >= x && mouseX < x + 13 && mouseY >= y && mouseY < y + 11) {
                g.renderTooltip(
                    font,
                    List.of(
                        Component.translatable("tooltip.spectrobesreforged.excavation_crown"),
                        Component.translatable("tooltip.spectrobesreforged.medal_perfect_obtained")
                    ),
                    Optional.empty(),
                    mouseX,
                    mouseY
                );
                return true;
            }
        }
        x += 16;
        if (entry.cooperative() && mouseX >= x && mouseX < x + 13 && mouseY >= y && mouseY < y + 11) {
            g.renderTooltip(
                font,
                List.of(
                    Component.translatable("tooltip.spectrobesreforged.excavation_cooperative"),
                    Component.translatable("tooltip.spectrobesreforged.medal_cooperative_obtained")
                ),
                Optional.empty(),
                mouseX,
                mouseY
            );
            return true;
        }
        return false;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int x, int y) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        if (holding.isEmpty() && medalTooltip(g, mouseX, mouseY)) return;
        var hit = hit(mouseX, mouseY);
        if (!holding.isEmpty()) {
            UUID first = holding.getFirst();
            ClientPrizmodState.BOX.stream()
                .filter(entry -> entry.id().equals(first))
                .findFirst()
                .ifPresent(entry -> {
                    g.pose().pushPose();
                    g.pose().translate(0, 0, 220);
                    icon(g, entry, mouseX + 5, mouseY + 5, 16);
                    g.pose().popPose();
                });
        } else if (hit != null && !hit.entry.id().equals(selected)) {
            g.renderTooltip(font, SpectrobeNames.name(hit.entry.species(), false), mouseX, mouseY);
        }
        if (
            holding.isEmpty() &&
            !feeding &&
            selection() != null &&
            inside(mouseX, mouseY, DETAILS_X + 5, 145, DETAILS_WIDTH - 10, 10)
        ) {
            var lines = new ArrayList<Component>();
            addEvolutionProgress(lines, selection().entry);
            if (!lines.isEmpty()) g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
        }
        for (var button : feedButtons)
            if (button.visible && button.isHovered()) {
                var stack = button.stack();
                var selected = selection();
                List<Component> lines = new ArrayList<>();
                lines.add(stack.getHoverName());
                lines.add(
                    selected != null && selected.entry.level() >= 100
                        ? text("max_level")
                        : text(
                              "mineral_xp",
                              SpectrobeLevels.mineralPercent(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath())
                          )
                );
                lines.add(text("one_mineral"));
                g.renderTooltip(font, lines, Optional.empty(), mouseX, mouseY);
            }
    }

    private void addEvolutionProgress(List<Component> lines, ClientPrizmodState.Entry entry) {
        var rules = com.jvprz.spectrobesreforged.common.network.SyncedGameData.evolution(entry.species());
        if (rules == null) return;
        if (rules.minerals() > 0) lines.add(
            text("evolution_minerals", Math.min(entry.mineralsFed(), rules.minerals()), rules.minerals())
        );
        if (rules.level() > 0) lines.add(
            text("evolution_level", Math.min(entry.level(), rules.level()), rules.level())
        );
        if (rules.battles() > 0) lines.add(
            text("evolution_battles", Math.min(entry.battles(), rules.battles()), rules.battles())
        );
        lines.add(text("evolution_pending"));
    }
}
