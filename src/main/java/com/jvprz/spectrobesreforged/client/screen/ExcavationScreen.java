package com.jvprz.spectrobesreforged.client.screen;

import com.jvprz.spectrobesreforged.client.screen.excavation.*;
import com.jvprz.spectrobesreforged.client.ui.UiSounds;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.feature.excavation.*;
import com.jvprz.spectrobesreforged.common.network.C2SExcavate;
import com.jvprz.spectrobesreforged.common.network.C2SExcavationCursor;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * The excavation table, drawn as a hologram like the incubator. Two tabs: Inventario holds the piece slot, the
 * Excavar button and the player's inventory; Excavar holds the dig board, its meters and the tool rails. Shared tables
 * list their participants to the left of the panel, with join requests the owner accepts or turns down.
 */
public final class ExcavationScreen extends AbstractContainerScreen<ExcavationMenu> {

    private static final int OY = 20, BOX = 24, GAP = 5, SIDE = 6, REQUEST_EXTRA = 13;
    private static final int INVENTORY_WIDTH = 264, INVENTORY_HEIGHT = 198, DIG_WIDTH = 354, DIG_HEIGHT = 286;
    private static final int SLOT_X = 124, SLOT_Y = 40;
    private static final int WELL_X = 49, WELL_Y = 68, WELL_W = 257, WELL_H = 162;
    private static final int BOARD_X = WELL_X + 2, BOARD_Y = WELL_Y + 2;
    private static final int METER_Y = 37, METER_W = 59, METER_STEP = 66;
    private static final int RAIL_LEFT = 13, RAIL_RIGHT = 317, RAIL_Y = WELL_Y + (WELL_H - 5 * ExcavationToolButton.SIZE) / 2;
    private static final int PROGRESS_Y = WELL_Y + WELL_H + 11, PROGRESS_X0 = WELL_X + 30, PROGRESS_X1 = WELL_X + WELL_W - 14;
    private static final int BUTTON_Y = DIG_HEIGHT - 26;
    private static final int LEVEL_X = INVENTORY_WIDTH - 5 - 21, LEVEL_Y = 8;
    private static final int CELL = ExcavationBoardRenderer.CELL, COLUMNS = ExcavationBoardRenderer.COLUMNS;
    private static final int BOARD_WIDTH = ExcavationBoardRenderer.BOARD_WIDTH,
        BOARD_HEIGHT = ExcavationBoardRenderer.BOARD_HEIGHT;
    private static final int[] TOOL_ORDER = ExcavationTools.RAIL;
    private static final String[] TOOLS = ExcavationTools.NAMES;
    private static final int MEDAL_SECONDS = ExcavationOutcome.MEDAL_SECONDS;
    private static final ResourceLocation DIGITS = ResourceLocation.fromNamespaceAndPath(
        com.jvprz.spectrobesreforged.SpectrobesReforged.MODID, "textures/gui/hud/digits.png");

    private final List<Button> tools = new ArrayList<>();
    private final ExcavationEffects effects = new ExcavationEffects();
    private final ExcavationBoardRenderer board = new ExcavationBoardRenderer();
    private final ExcavationOutcome outcome = new ExcavationOutcome();
    private int tool, sendDelay, confirmation, cursorDelay, tabWidth;
    private boolean scanning, working, danger;
    private C2SExcavationCursor lastCursor;
    private long lastCursorTick = Long.MIN_VALUE;
    private double pointerX, pointerY;
    /** Whole-screen scale, below 1 only when the window is too small for the panel at this GUI scale. */
    private float scale = 1;
    private Button extract, scanner, excavate, inventoryTab, excavationTab;
    // Previous state, for sounds and the automatic return to the Inventario tab.
    private int previousStatus = -1, previousRequests, previousFlags = -1;
    private boolean previousClean;
    /** Ticks the opening unfold takes, as on the incubator. */
    private static final float OPEN_TICKS = 7;
    private int openTicks;
    /** True while the opening unfold has the pose stack scaled. */
    private boolean unfolding;

    public ExcavationScreen(ExcavationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        effects.sampler(board::colorAt);
        updateViewDimensions();
    }

    private static Component text(String key, Object... args) {
        return ExcavationTools.text(key, args);
    }

    // ---------------------------------------------------------------- layout

    private boolean inventoryView() {
        return menu.playerInventoryVisible();
    }

    private void updateViewDimensions() {
        imageWidth = inventoryView() ? INVENTORY_WIDTH : DIG_WIDTH;
        imageHeight = inventoryView() ? INVENTORY_HEIGHT : DIG_HEIGHT;
    }

    @Override
    protected void init() {
        updateViewDimensions();
        int realWidth = minecraft.getWindow().getGuiScaledWidth(), realHeight = minecraft.getWindow().getGuiScaledHeight();
        float needWidth = imageWidth + 2 * (BOX + SIDE + REQUEST_EXTRA + 4), needHeight = imageHeight + OY + 6;
        scale = Math.min(1F, Math.min(realWidth / needWidth, realHeight / needHeight));
        width = (int) Math.ceil(realWidth / scale);
        height = (int) Math.ceil(realHeight / scale);
        super.init();
        leftPos = (width - imageWidth) / 2 + (BOX + SIDE) / 2;
        topPos = (height - imageHeight + OY) / 2;
        tabWidth = Math.clamp(Math.max(font.width(text("inventory")), font.width(text("excavate"))) + 18, 70, 120);
        tools.clear();
        for (int index = 0; index < TOOL_ORDER.length; index++) {
            int id = TOOL_ORDER[index];
            tools.add(addRenderableWidget(new ExcavationToolButton(
                leftPos + (index < 5 ? RAIL_LEFT : RAIL_RIGHT), topPos + RAIL_Y + (index % 5) * ExcavationToolButton.SIZE,
                id, () -> tool, this::busyColor, this::ownerOnly, b -> select(id))));
        }
        int tabs = leftPos + imageWidth - tabWidth;
        excavationTab = addRenderableWidget(tab(tabs, false));
        inventoryTab = addRenderableWidget(tab(tabs - tabWidth - 2, true));
        excavate = addRenderableWidget(plate(text("excavate"), leftPos + 132 - 38, topPos + SLOT_Y + 25, b -> startDigging()));
        scanner = addRenderableWidget(plate(text("scanner"), leftPos + WELL_X, topPos + BUTTON_Y, b -> {
            scanning = !scanning;
            working = false;
        }));
        extract = addRenderableWidget(plate(text("extract"), leftPos + WELL_X + WELL_W - 76, topPos + BUTTON_Y, b -> {
            working = false;
            press(ExcavationMenu.EXTRACT);
        }));
        refreshButtons();
    }

    private Button tab(int x, boolean inventory) {
        return new Button(x, topPos - OY, tabWidth, OY, text(inventory ? "inventory" : "excavate"),
            b -> {
                if (inventory) showInventory(true);
                else startDigging();
            }, narration -> narration.get()) {
            @Override
            protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
                // Drawn with the panel in renderBg, so the unselected tab sits behind it.
            }
        };
    }

    private static Button plate(Component label, int x, int y, Button.OnPress action) {
        return new Button(x, y, 76, 16, label, action, narration -> narration.get()) {
            @Override
            protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
                var font = net.minecraft.client.Minecraft.getInstance().font;
                ExcavationHolo.plate(g, getX(), getY(), !active ? 2 : isHoveredOrFocused() ? 1 : 0);
                ExcavationHolo.fitted(g, font, getMessage(), getX() + 38, getY() + 4, 70,
                    active ? ExcavationHolo.TEXT : 0xff5a8c87);
            }
        };
    }

    private void press(int button) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private void showInventory(boolean visible) {
        if (inventoryView() == visible || !menu.getCarried().isEmpty()) return;
        if (visible && inventoryLocked()) return;
        menu.showPlayerInventory(visible);
        working = false;
        confirmation = 0;
        rebuildWidgets();
        sendCursor();
    }

    /** The Excavar button and tab: start the clock on the piece and open the board. */
    private void startDigging() {
        if (!canDig()) return;
        if (!menu.started()) press(ExcavationMenu.START);
        showInventory(false);
    }

    private boolean canDig() {
        return menu.value(3) == 1 && menu.getSlot(1).getItem().isEmpty() && !menu.waiting();
    }

    /** While a piece is being dug the Inventario tab stays shut until it is extracted or breaks. */
    private boolean inventoryLocked() {
        return !inventoryView() && menu.started() && menu.value(3) == 1;
    }

    private void select(int next) {
        tool = next;
        working = false;
        confirmation = 0;
        sendCursor();
    }

    private void refreshButtons() {
        boolean inventory = inventoryView();
        boolean digging = !inventory && menu.value(3) == 1;
        for (int row = 0; row < tools.size(); row++) {
            var button = tools.get(row);
            int id = TOOL_ORDER[row];
            button.visible = digging;
            button.active = busyColor(id) == 0 && !ownerOnly(id) && menu.value(3) == 1 && !menu.waiting()
                && (id != ExcavationPuzzle.RECOVERY || (menu.value(8) > 0 && menu.value(1) < 100))
                && (id != ExcavationPuzzle.GIGA || menu.value(13) == 1)
                && CarriedTools.available(minecraft.player, id);
        }
        boolean cursorEmpty = menu.getCarried().isEmpty();
        inventoryTab.active = cursorEmpty && !inventoryLocked();
        excavationTab.active = cursorEmpty && (!inventory || canDig());
        excavate.visible = inventory;
        excavate.active = cursorEmpty && canDig();
        scanner.visible = extract.visible = digging;
        scanner.active = menu.value(3) == 1;
        scanner.setMessage(text(scanning ? "scanner_on" : "scanner"));
        extract.active = menu.value(3) == 1 && menu.value(0) >= 90 && menu.getSlot(1).getItem().isEmpty()
            && pieceOwner(4) && !menu.waiting();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        openTicks++;
        int status = menu.value(3);
        // Back to the Inventario tab with the clean piece once it is extracted (or the piece left the table).
        if (!inventoryView() && previousStatus == 1 && (status == 3 || status == 0)) {
            menu.showPlayerInventory(true);
            rebuildWidgets();
        }
        playStateSounds(status);
        previousStatus = status;
        refreshButtons();
        if (busyColor(menu.value(9) > 0 ? ExcavationPuzzle.TAP : tool) != 0) working = false;
        if (--cursorDelay <= 0) {
            cursorDelay = 1;
            sendCursor();
        }
        if (sendDelay > 0) sendDelay--;
        if (confirmation > 0) confirmation--;
        if (menu.waiting()) working = false;
        if (working && sendDelay == 0) sendWork();
        if (status != 1) {
            working = false;
            confirmation = 0;
            scanning = false;
        }
        effects.tick(menu);
        boolean nowDanger = status == 1 && (menu.value(5) >= 75 || menu.value(6) >= 85 || menu.value(7) >= 85);
        if (nowDanger && !danger) UiSounds.play("excavation.warning", .7F);
        danger = nowDanger;
    }

    /** Join requests arriving, being let in, the room opening or closing and collecting the clean piece. */
    private void playStateSounds(int status) {
        int flags = (menu.sessionLeader() ? 2 : 0) | (menu.shared() ? 4 : 0) | (menu.waiting() ? 256 : 0);
        int requests = (int) participants().stream().filter(c -> (c.role() & 3) == ExcavationAccess.REQUEST).count();
        boolean clean = !menu.getSlot(1).getItem().isEmpty();
        if (previousFlags >= 0) {
            if (menu.sessionLeader() && requests > previousRequests)
                UiSounds.play(SoundEvents.NOTE_BLOCK_PLING, 1.5F, .6F);
            if ((previousFlags & 256) != 0 && !menu.waiting())
                UiSounds.play(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.3F, .5F);
            if ((previousFlags & 4) != (flags & 4))
                UiSounds.play(menu.shared() ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, 1.4F, .5F);
            if (previousClean && !clean && status == 0) UiSounds.play(SoundEvents.ITEM_PICKUP, 1.2F, .6F);
        }
        previousFlags = flags;
        previousRequests = requests;
        previousClean = clean;
    }

    // ---------------------------------------------------------------- participants

    private List<ExcavationCoop.Cursor> participants() {
        var list = new ArrayList<ExcavationCoop.Cursor>();
        for (var c : menu.coop()) if ((c.role() & 3) != ExcavationAccess.NONE && list.size() < 4) list.add(c);
        return list;
    }

    private int columnX() {
        return leftPos - SIDE - BOX;
    }

    private int boxY(int index) {
        return topPos + index * (BOX + GAP);
    }

    private boolean lockVisible() {
        return menu.multiplayer() || menu.shared();
    }

    private int lockY() {
        return topPos + imageHeight - BOX;
    }

    /** Name of whoever owns the raw ({@code bit} 4) or clean ({@code bit} 8) piece, if they are at the table. */
    private Component ownerName(int bit) {
        for (var c : menu.coop()) if ((c.role() & bit) != 0) return Component.literal(c.name());
        return text("someone");
    }

    private boolean pieceOwner(int bit) {
        return (menu.access() & (bit == 4 ? 16 : 32)) != 0;
    }

    private void renderParticipants(GuiGraphics g) {
        var list = participants();
        UUID self = minecraft.player.getUUID();
        int x = columnX();
        for (int i = 0; i < list.size(); i++) {
            var c = list.get(i);
            int y = boxY(i), role = c.role() & 3;
            boolean request = role == ExcavationAccess.REQUEST;
            if (request) {
                ExcavationHolo.requestBox(g, x - REQUEST_EXTRA, y);
                if (menu.sessionLeader()) {
                    ExcavationHolo.tick(g, x - REQUEST_EXTRA + 5, y + 6);
                    ExcavationHolo.cross(g, x - REQUEST_EXTRA + 6, y + 14);
                }
            } else ExcavationHolo.box(g, x, y);
            float light = request ? .6F : .8F;
            RenderSystem.enableBlend();
            g.setColor(light, light, light, 1);
            var info = minecraft.getConnection() == null ? null : minecraft.getConnection().getPlayerInfo(c.player());
            PlayerFaceRenderer.draw(g, info != null ? info.getSkin() : DefaultPlayerSkin.get(c.player()), x + 4, y + 4, 16);
            g.setColor(1, 1, 1, 1);
            if (role == ExcavationAccess.GUEST) ExcavationHolo.rim(g, x + 3, y + 3, 18, 18,
                ExcavationHolo.alpha(ExcavationCoopOverlay.color(c.player()), 150 / 255F));
            if (role != ExcavationAccess.LEADER && c.player().equals(self) && !request)
                ExcavationHolo.rim(g, x + 3, y + 3, 18, 18, ExcavationHolo.alpha(ExcavationCoopOverlay.color(c.player()), 150 / 255F));
        }
        if (lockVisible()) {
            ExcavationHolo.box(g, x, lockY());
            ExcavationHolo.lock(g, x + 8, lockY() + 7, menu.shared());
        }
    }

    /** Index of the participant box under the mouse, and which part: 0 face, 1 accept, 2 reject; or null. */
    private int[] participantAt(double mx, double my) {
        var list = participants();
        int x = columnX();
        for (int i = 0; i < list.size(); i++) {
            int y = boxY(i);
            boolean request = (list.get(i).role() & 3) == ExcavationAccess.REQUEST;
            if (my < y || my >= y + BOX) continue;
            if (mx >= x && mx < x + BOX) return new int[] { i, 0 };
            if (request && mx >= x - REQUEST_EXTRA && mx < x) return new int[] { i, my < y + BOX / 2 ? 1 : 2 };
        }
        return null;
    }

    private boolean overLock(double mx, double my) {
        return lockVisible() && mx >= columnX() && mx < columnX() + BOX && my >= lockY() && my < lockY() + BOX;
    }

    private boolean clickParticipants(double mx, double my) {
        if (overLock(mx, my)) {
            if (menu.sessionLeader()) press(menu.shared() ? ExcavationMenu.CLOSE_ROOM : ExcavationMenu.OPEN_ROOM);
            return true;
        }
        var hit = participantAt(mx, my);
        if (hit == null) return false;
        if (!menu.sessionLeader()) return true;
        var who = participants().get(hit[0]);
        int role = who.role() & 3;
        if (hit[1] == 1) {
            press(ExcavationMenu.ACCEPT + hit[0]);
            UiSounds.play(SoundEvents.NOTE_BLOCK_BELL, 1.6F, .5F);
        } else if (hit[1] == 2 || (hit[1] == 0 && role == ExcavationAccess.GUEST)) {
            press(ExcavationMenu.DISMISS + hit[0]);
            UiSounds.play(SoundEvents.NOTE_BLOCK_BASS, .8F, .6F);
        }
        return true;
    }

    @Override
    protected boolean hasClickedOutside(double mx, double my, int left, int top, int button) {
        boolean column = mx >= columnX() - REQUEST_EXTRA && mx < leftPos && my >= topPos && my < topPos + imageHeight;
        boolean tabs = my >= topPos - OY && my < topPos && mx >= leftPos && mx < leftPos + imageWidth;
        return super.hasClickedOutside(mx, my, left, top, button) && !column && !tabs;
    }

    // ---------------------------------------------------------------- tools and board input

    /** Colour of another player holding this tool, or 0. */
    private int busyColor(int id) {
        var owner = menu.toolOwner(id);
        if (owner == null || minecraft == null || minecraft.player == null || owner.player().equals(minecraft.player.getUUID()))
            return 0;
        return ExcavationCoopOverlay.color(owner.player());
    }

    private boolean ownerOnly(int id) {
        return (id == ExcavationPuzzle.BLAST || id == ExcavationPuzzle.GIGA) && !menu.sessionLeader();
    }

    private boolean onBoard(double x, double y) {
        return menu.value(3) == 1 && !inventoryView() && menu.getCarried().isEmpty()
            && x >= leftPos + BOARD_X && x < leftPos + BOARD_X + BOARD_WIDTH
            && y >= topPos + BOARD_Y && y < topPos + BOARD_Y + BOARD_HEIGHT;
    }

    private int boardX(double x) {
        return (int) (x - leftPos - BOARD_X);
    }

    private int boardY(double y) {
        return (int) (y - topPos - BOARD_Y);
    }

    private void sendCursor() {
        if (minecraft == null || minecraft.player == null) return;
        boolean inside = onBoard(pointerX, pointerY);
        int x = inside ? boardX(pointerX) : -1, y = inside ? boardY(pointerY) : -1;
        var packet = new C2SExcavationCursor(menu.containerId, x, y, menu.value(9) > 0 ? ExcavationPuzzle.TAP : tool,
            working && inside);
        long now = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        // At most one packet per tick. Idle heartbeats preserve the short tool lease.
        if (lastCursor != null && now >= lastCursorTick
            && (now == lastCursorTick || packet.equals(lastCursor) && now - lastCursorTick < 4)) return;
        PacketDistributor.sendToServer(packet);
        lastCursor = packet;
        lastCursorTick = now;
    }

    private void sendWork() {
        if (!onBoard(pointerX, pointerY) || menu.value(3) != 1 || sendDelay > 0) return;
        int action = menu.value(9) > 0 ? ExcavationPuzzle.TAP : tool;
        if (busyColor(action) != 0 || ownerOnly(action)) {
            working = false;
            return;
        }
        PacketDistributor.sendToServer(new C2SExcavate(menu.containerId, boardX(pointerX) / CELL, boardY(pointerY) / CELL, action));
        sendDelay = 2;
        if (action == ExcavationPuzzle.TAP || action == ExcavationPuzzle.RECOVERY || action == ExcavationPuzzle.BLAST
            || action == ExcavationPuzzle.GIGA) working = false;
    }

    @Override
    public boolean mouseClicked(double rx, double ry, int button) {
        double x = rx / scale, y = ry / scale;
        pointerX = x;
        pointerY = y;
        if (button == 0 && clickParticipants(x, y)) return true;
        if (button == 0 && inventoryLocked() && inventoryTab.isMouseOver(x, y)) {
            UiSounds.play(SoundEvents.NOTE_BLOCK_BASS, .6F, .4F);
            return true;
        }
        if (button == 0 && onBoard(x, y) && !menu.waiting()) {
            if (menu.value(9) == 0 && tool == ExcavationPuzzle.BLAST && confirmation == 0) {
                confirmation = 100;
                working = false;
                return true;
            }
            working = true;
            sendWork();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double rx, double ry, int button, double dx, double dy) {
        pointerX = rx / scale;
        pointerY = ry / scale;
        if (working) return true;
        return super.mouseDragged(pointerX, pointerY, button, dx / scale, dy / scale);
    }

    @Override
    public boolean mouseReleased(double rx, double ry, int button) {
        if (button == 0) {
            working = false;
            sendCursor();
        }
        return super.mouseReleased(rx / scale, ry / scale, button);
    }

    @Override
    public boolean mouseScrolled(double rx, double ry, double sx, double sy) {
        return super.mouseScrolled(rx / scale, ry / scale, sx, sy);
    }

    @Override
    public void mouseMoved(double rx, double ry) {
        super.mouseMoved(rx / scale, ry / scale);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scanCode)) return super.keyPressed(key, scanCode, modifiers);
        if (key == GLFW.GLFW_KEY_I) {
            if (inventoryView()) startDigging();
            else if (inventoryLocked()) UiSounds.play(SoundEvents.NOTE_BLOCK_BASS, .6F, .4F);
            else showInventory(true);
            return true;
        }
        if (inventoryView()) return super.keyPressed(key, scanCode, modifiers);
        if (key == GLFW.GLFW_KEY_R) {
            scanning = !scanning;
            working = false;
            return true;
        }
        if (key == GLFW.GLFW_KEY_1) {
            select(ExcavationPuzzle.DRILL);
            return true;
        }
        if (key == GLFW.GLFW_KEY_2) {
            select(ExcavationPuzzle.BLOWER);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void removed() {
        board.close();
        super.removed();
    }

    // ---------------------------------------------------------------- drawing

    private boolean blink() {
        return minecraft != null && minecraft.level != null && (minecraft.level.getGameTime() / 5) % 2 == 0;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        boolean inventory = inventoryView();
        int invX = inventoryTab.getX(), digX = excavationTab.getX();
        ExcavationHolo.tab(g, inventory ? digX : invX, y, tabWidth, false, false);
        ExcavationHolo.panel(g, inventory, x, y, (inventory ? invX : digX) - 1, tabWidth + 2);
        ExcavationHolo.tab(g, inventory ? invX : digX, y, tabWidth, true, !inventory);
        tabLabel(g, inventoryTab, inventory, inventoryTab.active);
        tabLabel(g, excavationTab, !inventory, excavationTab.active);
        ExcavationHolo.text(g, font, title, x + 8, y + 7, ExcavationHolo.TEXT);
        if (inventory) renderInventoryView(g, x, y);
        else renderDigView(g, x, y, mouseX, mouseY, partial);
        renderParticipants(g);
    }

    private void tabLabel(GuiGraphics g, Button tab, boolean selected, boolean enabled) {
        int color = selected ? ExcavationHolo.HI : enabled ? ExcavationHolo.alpha(ExcavationHolo.LIT, .8F) : ExcavationHolo.DIM;
        ExcavationHolo.fitted(g, font, tab.getMessage(), tab.getX() + tabWidth / 2, topPos - (selected ? 13 : 11),
            tabWidth - 8, color);
    }

    private void renderInventoryView(GuiGraphics g, int x, int y) {
        drawLevel(g, x + LEVEL_X, y + LEVEL_Y, Math.clamp(menu.value(11), 0, 99));
        boolean clean = !menu.getSlot(1).getItem().isEmpty();
        ExcavationHolo.centered(g, font, text(clean ? "clean_piece" : "raw_piece"), x + SLOT_X + 8, y + SLOT_Y - 13,
            ExcavationHolo.LIT);
        if (clean || menu.getSlot(0).getItem().isEmpty())
            ExcavationHolo.rim(g, x + SLOT_X - 1, y + SLOT_Y - 1, 18, 18, ExcavationHolo.HI);
        ExcavationHolo.text(g, font, playerInventoryTitle, x + 52, y + 97, ExcavationHolo.LIT);
    }

    /** "LV" in yellow and two ice-blue digits, as on the Spectrobes' HUD. */
    private void drawLevel(GuiGraphics g, int x, int y, int level) {
        int[][] letters = { { 0, 0 }, { 0, 1 }, { 0, 2 }, { 0, 3 }, { 1, 3 }, { 3, 0 }, { 3, 1 }, { 3, 2 }, { 5, 0 }, { 5, 1 },
            { 5, 2 }, { 4, 3 } };
        for (int[] p : letters)
            g.fill(x + 1 + p[0], y + p[1], x + 2 + p[0], y + p[1] + 1, p[1] < 2 ? 0xfff7f700 : 0xffd1d100);
        String digits = String.format(Locale.ROOT, "%02d", level);
        int dx = x + 10;
        RenderSystem.enableBlend();
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < digits.length(); i++) {
            int d = digits.charAt(i) - '0', off = pass == 0 ? 1 : 0;
            g.blit(DIGITS, dx + i * 4 + off, y + off, d * 4, pass == 0 ? 8 : 0, 3, 4, 44, 21);
        }
    }

    private void renderDigView(GuiGraphics g, int x, int y, int mouseX, int mouseY, float partial) {
        boolean digging = menu.value(3) == 1;
        int bx = x + BOARD_X, by = y + BOARD_Y;
        if (digging) {
            boolean flash = blink();
            meter(g, 0, "integrity_name", menu.value(1), false);
            meter(g, 1, "stress_name", menu.value(5), menu.value(5) >= 75 && flash);
            meter(g, 2, "heat_name", menu.value(6), menu.value(6) >= 85 && flash);
            meter(g, 3, "gas_name", menu.value(7), menu.value(7) >= 85 && flash);
            ExcavationHolo.fitted(g, font, text(TOOLS[tool]), x + WELL_X + WELL_W / 2, y + WELL_Y - 14, WELL_W - 20,
                ExcavationHolo.TEXT);
        }
        g.fill(bx, by, bx + BOARD_WIDTH, by + BOARD_HEIGHT, 0xff101416);
        if (effects.flashTicks() > 0) ExcavationHolo.rim(g, bx - 1, by - 1, BOARD_WIDTH + 2, BOARD_HEIGHT + 2, 0xffe45656);
        board.render(g, menu, effects, bx, by, partial, scanning);
        if (digging) ExcavationCoopOverlay.render(g, menu, minecraft.player.getUUID(), bx, by);
        if (digging && onBoard(mouseX, mouseY) && menu.value(9) == 0) {
            int radius = ExcavationPuzzle.radius(tool),
                xx = bx + (boardX(mouseX) / CELL) * CELL,
                yy = by + (boardY(mouseY) / CELL) * CELL;
            int l = Math.max(bx, xx - radius * CELL), t = Math.max(by, yy - radius * CELL);
            g.renderOutline(l, t, Math.min(bx + BOARD_WIDTH, xx + (radius + 1) * CELL) - l,
                Math.min(by + BOARD_HEIGHT, yy + (radius + 1) * CELL) - t, 0xffe6cf9a);
        }
        outcome.render(g, font, menu, bx, by, BOARD_WIDTH, BOARD_HEIGHT);
        if (digging && menu.value(9) > 0) {
            int centerX = bx + BOARD_WIDTH / 2, centerY = by + BOARD_HEIGHT / 2;
            g.fill(centerX - 78, centerY - 19, centerX + 78, centerY + 19, 0xdd0a2a30);
            ExcavationHolo.fitted(g, font, text("surface", menu.value(9)), centerX, centerY - 13, 148, ExcavationHolo.TEXT);
            ExcavationHolo.fitted(g, font, text("tap"), centerX, centerY + 3, 148, ExcavationHolo.LIT);
        }
        if (confirmation > 0 && digging) {
            g.fill(bx + 2, by + BOARD_HEIGHT - 29, bx + BOARD_WIDTH - 2, by + BOARD_HEIGHT - 2, 0xee361b20);
            g.drawWordWrap(font, text("confirm_blast"), bx + 7, by + BOARD_HEIGHT - 25, BOARD_WIDTH - 14, 0xffffc2b6);
        }
        if (effects.layerBreakTicks() > 0) {
            g.fill(bx + 13, by + BOARD_HEIGHT - 20, bx + BOARD_WIDTH - 13, by + BOARD_HEIGHT - 3, 0xd90a2a30);
            ExcavationHolo.centered(g, font, text("layer_broken"), bx + BOARD_WIDTH / 2, by + BOARD_HEIGHT - 16, ExcavationHolo.TEXT);
        }
        if (!digging) return;
        // Progress: percentage, bar with the 90% extraction mark, and the medal star.
        int percent = menu.value(0), py = y + PROGRESS_Y;
        ExcavationHolo.text(g, font, Component.literal(percent + "%"), x + WELL_X + 1, py, percent >= 90 ? ExcavationHolo.HI : ExcavationHolo.LIT);
        int x0 = x + PROGRESS_X0, x1 = x + PROGRESS_X1;
        ExcavationHolo.well(g, x0, py + 1, x1 - x0, 5);
        ExcavationHolo.fill(g, x0 + 1, py + 2, (x1 - x0 - 2) * percent / 100, 0xc828c8c8);
        int mark = x0 + (x1 - x0) * 9 / 10;
        g.fill(mark, py - 1, mark + 1, py + 7, 0xffffdc5a);
        ExcavationHolo.star(g, x1 + 7, py, ExcavationOutcome.medalState(menu) == 2);
    }

    private void meter(GuiGraphics g, int index, String key, int value, boolean warn) {
        int x = leftPos + WELL_X + index * METER_STEP, y = topPos + METER_Y;
        ExcavationHolo.fitted(g, font, text(key), x + METER_W / 2, y - 11, METER_W + 4, ExcavationHolo.LIT);
        ExcavationHolo.well(g, x, y, METER_W, 5);
        ExcavationHolo.fill(g, x + 1, y + 1, (METER_W - 2) * Math.clamp(value, 0, 100) / 100, warn ? 0xc8ffc846 : 0xc828c8c8);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        // The world dimming stays full screen; only the hologram (tabs and participants included) unfolds from its middle.
        float open = ClientConfig.reducedMotion() ? 1 : Math.min(1, (openTicks + partial) / OPEN_TICKS);
        unfolding = open < 1;
        if (!unfolding) {
            super.renderBackground(g, mouseX, mouseY, partial);
            return;
        }
        renderTransparentBackground(g);
        float middle = topPos - OY + (imageHeight + OY) / 2F;
        float eased = 1 - (1 - open) * (1 - open) * (1 - open); // ease-out: fast start, gentle landing
        g.pose().pushPose();
        g.pose().translate(0, middle, 0);
        g.pose().scale(1, Math.max(eased, 0.02F), 1);
        g.pose().translate(0, -middle, 0);
        renderBg(g, partial, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        // Titles are drawn with the hologram shadow in renderBg.
    }

    @Override
    public void render(GuiGraphics g, int rx, int ry, float partial) {
        int mouseX = (int) (rx / scale), mouseY = (int) (ry / scale);
        pointerX = mouseX;
        pointerY = mouseY;
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1);
        super.render(g, mouseX, mouseY, partial);
        if (unfolding) {
            g.pose().popPose();
            g.pose().popPose();
            unfolding = false;
            return;
        }
        renderForeignPiece(g);
        if (!renderTooltips(g, mouseX, mouseY)) renderTooltip(g, mouseX, mouseY);
        g.pose().popPose();
    }

    /** Someone else's clean piece: faded behind glass with a small padlock. */
    private void renderForeignPiece(GuiGraphics g) {
        if (!inventoryView() || menu.getSlot(1).getItem().isEmpty() || pieceOwner(8)) return;
        int x = leftPos + SLOT_X, y = topPos + SLOT_Y;
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        g.fill(x, y, x + 16, y + 16, 0x8c0d3b42);
        ExcavationHolo.padlock(g, x + 8, y + 6);
        g.pose().popPose();
    }

    // ---------------------------------------------------------------- tooltips

    private boolean tip(GuiGraphics g, int mouseX, int mouseY, Component... lines) {
        var split = new ArrayList<FormattedCharSequence>();
        for (var line : lines) split.addAll(font.split(line, 220));
        g.renderTooltip(font, split, mouseX, mouseY);
        return true;
    }

    private static Component gray(Component c) {
        return c.copy().withStyle(ChatFormatting.GRAY);
    }

    private static Component aqua(Component c) {
        return c.copy().withStyle(ChatFormatting.AQUA);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean renderTooltips(GuiGraphics g, int mx, int my) {
        if (overLock(mx, my)) return menu.shared()
            ? tip(g, mx, my, text("room_open"), gray(text(menu.sessionLeader() ? "room_open_hint" : "room_open_guest")))
            : tip(g, mx, my, text("room_closed"), gray(text(menu.sessionLeader() ? "room_closed_hint" : "room_closed_guest")));
        var hit = participantAt(mx, my);
        if (hit != null) {
            var c = participants().get(hit[0]);
            var name = Component.literal(c.name());
            int role = c.role() & 3;
            if (role == ExcavationAccess.REQUEST) return menu.sessionLeader()
                ? tip(g, mx, my, text("request", c.name()), gray(text("request_hint")))
                : tip(g, mx, my, name, gray(text("waiting")));
            if (role == ExcavationAccess.LEADER)
                return tip(g, mx, my, name, text("owner").copy().withStyle(s -> s.withColor(0xffaa00)));
            return menu.sessionLeader() ? tip(g, mx, my, name, gray(text("kick_hint"))) : tip(g, mx, my, name);
        }
        if (inventoryLocked() && inventoryTab.isMouseOver(mx, my))
            return tip(g, mx, my, text("inventory"), gray(text("inventory_locked")));
        if (inventoryView()) {
            if (inside(mx, my, leftPos + LEVEL_X, topPos + LEVEL_Y - 2, 21, 8)) return tip(g, mx, my,
                text("level_title", menu.value(11)), aqua(text("level_xp", menu.value(12), 250)), gray(text("skill_hint")),
                gray(text("skill_damage_chance", ExcavationPuzzle.damageChanceAtMaxStress(menu.value(11)) + "%")));
            if (!menu.getSlot(1).getItem().isEmpty() && !pieceOwner(8) && inside(mx, my, leftPos + SLOT_X, topPos + SLOT_Y, 16, 16)) {
                var owner = ownerName(8);
                return tip(g, mx, my, text("clean_owner", owner), gray(text("clean_owner_hint", owner)));
            }
            return false;
        }
        if (menu.value(3) != 1) return false;
        for (int i = 0; i < 4; i++) {
            int x = leftPos + WELL_X + i * METER_STEP;
            if (!inside(mx, my, x, topPos + METER_Y - 12, METER_W, 18)) continue;
            int value = menu.value(new int[] { 1, 5, 6, 7 }[i]);
            var percent = aqua(Component.literal(value + " %"));
            return switch (i) {
                case 0 -> tip(g, mx, my, text("integrity_name"), percent, gray(text("integrity_tip")), gray(text("integrity_tip_medal")));
                case 1 -> tip(g, mx, my, text("stress_name"), percent, gray(text("stress_tip")), gray(text("stress_tip_max")));
                case 2 -> tip(g, mx, my, text("heat_name"), percent, gray(text("heat_tip")));
                default -> tip(g, mx, my, text("gas_name"), percent, gray(text("gas_tip")));
            };
        }
        for (int row = 0; row < tools.size(); row++) if (tools.get(row).visible && tools.get(row).isMouseOver(mx, my)) {
            int id = TOOL_ORDER[row];
            var lines = new ArrayList<Component>();
            lines.add(text(TOOLS[id]));
            if (ownerOnly(id)) lines.add(gray(text("owner_only")));
            else {
                var owner = menu.toolOwner(id);
                if (owner != null && busyColor(id) != 0) lines.add(gray(text("tool_busy", owner.name())));
                else if (ClientConfig.excavationHints()) lines.add(gray(text(TOOLS[id] + "_hint")));
                if (id == ExcavationPuzzle.RECOVERY) lines.add(gray(text("repairs", menu.value(8))));
                if (!CarriedTools.available(minecraft.player, id)) lines.add(gray(text("tool_needs_item")));
            }
            return tip(g, mx, my, lines.toArray(Component[]::new));
        }
        int py = topPos + PROGRESS_Y, starX = leftPos + PROGRESS_X1 + 7;
        if (inside(mx, my, starX - 1, py - 1, 8, 8)) {
            int medal = ExcavationOutcome.medalState(menu);
            return tip(g, mx, my, text("medal"), gray(text("medal_hint")), aqua(medal == 1 ? text("medal_won")
                : medal == 0 ? text("medal_left", MEDAL_SECONDS - menu.value(2)) : text("medal_lost")));
        }
        if (inside(mx, my, leftPos + WELL_X, py - 1, PROGRESS_X1 - WELL_X, 9))
            return tip(g, mx, my, gray(text("progress_hint")));
        if (scanner.visible && scanner.isMouseOver(mx, my)) return tip(g, mx, my, text("scanner_tip"), gray(text("scanner_key")));
        if (extract.visible && extract.isMouseOver(mx, my)) return tip(g, mx, my, text("extract"), gray(text("extract_tip")));
        if (onBoard(mx, my)) {
            if (scanning && menu.value(4) > 0) return tip(g, mx, my, BuiltInRegistries.ITEM.byId(menu.value(4)).getDescription());
            if (menu.value(9) > 0) return false;
            if (menu.value(17) == 1) return tip(g, mx, my, gray(text("giga_locked")));
            int cell = menu.cell((boardY(my) / CELL) * COLUMNS + boardX(mx) / CELL), terrain = menu.value(10);
            if ((cell & ExcavationPuzzle.COVER) != 0)
                return tip(g, mx, my, text("terrain_name_" + terrain), gray(text("terrain_tip_" + terrain)));
            String hint = (cell & ExcavationPuzzle.DUST) != 0 ? "dust_hint" : (cell & 7) > 1 ? "rock_hint"
                : (cell & 7) == 1 ? "soil_hint" : (cell & ExcavationPuzzle.FOSSIL) != 0 ? "exposed_hint" : "clear_hint";
            return tip(g, mx, my, gray(text(hint)));
        }
        return false;
    }
}
