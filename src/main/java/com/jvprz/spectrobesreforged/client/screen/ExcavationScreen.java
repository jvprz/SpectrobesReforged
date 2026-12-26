package com.jvprz.spectrobesreforged.client.screen;

import com.jvprz.spectrobesreforged.client.screen.excavation.*;
import com.jvprz.spectrobesreforged.client.ui.DeviceUi;
import com.jvprz.spectrobesreforged.common.config.ClientConfig;
import com.jvprz.spectrobesreforged.common.feature.excavation.*;
import com.jvprz.spectrobesreforged.common.network.C2SExcavate;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class ExcavationScreen extends AbstractContainerScreen<ExcavationMenu> {

    private static final int BOARD_X = 41,
        BOARD_Y = 76,
        CELL = ExcavationBoardRenderer.CELL;
    private static final int COLUMNS = ExcavationBoardRenderer.COLUMNS;
    private static final int BOARD_WIDTH = ExcavationBoardRenderer.BOARD_WIDTH,
        BOARD_HEIGHT = ExcavationBoardRenderer.BOARD_HEIGHT;
    private static final int INVENTORY_WIDTH = 264,
        INVENTORY_HEIGHT = 190;
    private static final int EXCAVATION_WIDTH = 338,
        EXCAVATION_HEIGHT = 260;
    private static final int[] TOOL_ORDER = ExcavationTools.RAIL;
    private static final String[] TOOLS = ExcavationTools.NAMES;
    private final List<Button> tools = new ArrayList<>();
    private final ExcavationEffects effects = new ExcavationEffects();
    private final ExcavationBoardRenderer board = new ExcavationBoardRenderer();
    private int tool,
        sendDelay,
        confirmation;
    private boolean scanning, working, danger;
    /** Seconds a dig may take and still earn the perfect medal (same rule as ExcavationPuzzle.crowned()). */
    private static final int MEDAL_SECONDS = 60;
    private int cursorDelay;
    private com.jvprz.spectrobesreforged.common.network.C2SExcavationCursor lastCursor;
    private long lastCursorTick=Long.MIN_VALUE;
    private double pointerX, pointerY;
    private Button extract, scanner, inventoryTab, excavationTab, privateAccess, sharedAccess, openAccess;

    public ExcavationScreen(ExcavationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        updateViewDimensions();
    }

    private Component text(String key, Object... args) {
        return ExcavationTools.text(key, args);
    }

    private void select(int next) {
        tool = next;
        working = false;
        confirmation = 0;
        menu.showPlayerInventory(false);
        sendCursor();
    }

    private void showInventory(boolean visible) {
        if (menu.playerInventoryVisible() == visible || !menu.getCarried().isEmpty()) return;
        menu.showPlayerInventory(visible);
        working = false;
        confirmation = 0;
        updateViewDimensions();
        leftPos = (width - imageWidth) / 2;
        topPos = (height - imageHeight) / 2;
        positionWidgets();
        refreshButtons();
        sendCursor();
    }

    private void updateViewDimensions() {
        boolean inventory = menu.playerInventoryVisible();
        imageWidth = inventory ? INVENTORY_WIDTH : EXCAVATION_WIDTH;
        imageHeight = inventory ? INVENTORY_HEIGHT : EXCAVATION_HEIGHT;
    }

    private void positionWidgets() {
        int tabWidth = menu.playerInventoryVisible() ? 66 : 92;
        int tabs = leftPos + imageWidth - 10 - tabWidth * 2 - 2;
        inventoryTab.setRectangle(tabWidth, 18, tabs, topPos + 5);
        excavationTab.setRectangle(tabWidth, 18, tabs + tabWidth + 2, topPos + 5);
        for (int i = 0; i < tools.size(); i++) {
            tools.get(i).setPosition(leftPos + (i < 5 ? 12 : 300), topPos + 78 + (i % 5) * 30);
        }
        scanner.setPosition(leftPos + 10, topPos + 240);
        extract.setPosition(leftPos + 260, topPos + 240);
        if(privateAccess!=null) {
            privateAccess.setPosition(leftPos+imageWidth/2-109,topPos+imageHeight/2+17);
            sharedAccess.setPosition(leftPos+imageWidth/2+3,topPos+imageHeight/2+17);
            openAccess.setPosition(leftPos+imageWidth-104,topPos+imageHeight-14);
        }
    }

    private Button viewTab(int x, boolean inventory) {
        return new Button(
            x,
            topPos + 5,
            92,
            18,
            text(inventory ? "inventory" : "excavate"),
            button -> showInventory(inventory),
            narration -> narration.get()
        ) {
            @Override
            protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                boolean selected = menu.playerInventoryVisible() == inventory;
                int edge = selected ? 0xff81e6c1 : isHoveredOrFocused() ? 0xffaecac3 : 0xff536e72;
                g.fill(getX(), getY(), getX() + width, getY() + height, edge);
                g.fill(
                    getX() + 1,
                    getY() + 1,
                    getX() + width - 1,
                    getY() + height - 1,
                    selected ? 0xff31534e : 0xff202c32
                );
                drawFittedLabel(
                    g,
                    getMessage(),
                    getX() + width / 2,
                    getY() + 5,
                    width - 8,
                    selected ? 0xffe2fff4 : 0xffc3d5d1
                );
            }
        };
    }

    @Override
    protected void init() {
        updateViewDimensions();
        super.init();
        tools.clear();
        for (int index = 0; index < TOOL_ORDER.length; index++) {
            int column = index / 5,
                row = index % 5;
            int id = TOOL_ORDER[index];
            tools.add(addRenderableWidget(new ExcavationToolButton(
                leftPos + (column == 0 ? 12 : 300), topPos + 78 + row * 30, id, () -> tool, this::busy, b -> select(id)
            )));
        }
        inventoryTab = addRenderableWidget(viewTab(leftPos + 142, true));
        excavationTab = addRenderableWidget(viewTab(leftPos + 236, false));
        inventoryTab.setTooltip(Tooltip.create(text("view_shortcut", Component.literal("I"))));
        excavationTab.setTooltip(Tooltip.create(text("view_shortcut", Component.literal("I"))));
        scanner = addRenderableWidget(
            DeviceUi.button(font, text("scanner"), leftPos + 10, topPos + 240, 68, 16, b -> {
                scanning = !scanning;
                working = false;
            })
        );
        extract = addRenderableWidget(
            DeviceUi.button(font, text("extract"), leftPos + 260, topPos + 240, 68, 16, b -> {
                working = false;
                if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(
                    menu.containerId,
                    0
                );
            })
        );
        privateAccess=addRenderableWidget(DeviceUi.button(font,text("private"),0,0,106,18,b->chooseAccess(false)));
        sharedAccess=addRenderableWidget(DeviceUi.button(font,text("share"),0,0,106,18,b->chooseAccess(true)));
        openAccess=addRenderableWidget(DeviceUi.button(font,text("share"),0,0,94,12,b->chooseAccess(true)));
        openAccess.setTooltip(Tooltip.create(text("share_hint")));
        positionWidgets();
        refreshButtons();
    }
    private void chooseAccess(boolean shared) {
        if(minecraft!=null &&minecraft.gameMode!=null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,shared?11:10);
    }

    private void refreshButtons() {
        boolean inventoryVisible = menu.playerInventoryVisible();
        boolean digging = !inventoryVisible && menu.value(3) == 1 &&!menu.permissionPending();
        for (int row = 0; row < tools.size(); row++) {
            var button = tools.get(row);
            int id = TOOL_ORDER[row];
            button.visible = digging;
            button.active =
                !busy(id) &&
                menu.value(3) == 1 &&
                (id != ExcavationPuzzle.RECOVERY || (menu.value(8) > 0 && menu.value(1) < 100)) &&
                (id != ExcavationPuzzle.GIGA || menu.value(13) == 1) &&
                com.jvprz.spectrobesreforged.common.feature.excavation.CarriedTools.available(minecraft.player, id);
        }
        boolean cursorEmpty = menu.getCarried().isEmpty();
        inventoryTab.active = cursorEmpty &&!menu.permissionPending();
        excavationTab.active = cursorEmpty &&!menu.permissionPending();
        scanner.visible = digging;
        extract.visible = digging;
        scanner.active = menu.value(3) == 1;
        scanner.setMessage(text(scanning ? "scanner_on" : "scanner"));
        extract.active = menu.value(3) == 1 && menu.value(0) >= 90 && menu.getSlot(1).getItem().isEmpty() &&menu.getSlot(0).mayPickup(minecraft.player);
        if(privateAccess!=null) {
            privateAccess.visible=sharedAccess.visible=menu.permissionPending() &&menu.sessionLeader();
            openAccess.visible=inventoryVisible &&!menu.permissionPending() &&menu.sessionLeader() &&!menu.shared() &&menu.multiplayer();
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshButtons();
        if (busy(menu.value(9) > 0 ? ExcavationPuzzle.TAP : tool)) working = false;
        if (--cursorDelay <= 0) {
            cursorDelay = 1;
            sendCursor();
        }
        if (sendDelay > 0) sendDelay--;
        if (confirmation > 0) confirmation--;
        if(menu.permissionPending())working=false;
        if (working && sendDelay == 0) sendWork();
        if (menu.value(3) != 1) {
            working = false;
            confirmation = 0;
            scanning = false;
        }
        effects.tick(menu);
        boolean nowDanger = menu.value(3) == 1 && (menu.value(5) >= 75 || menu.value(6) >= 85 || menu.value(7) >= 85);
        if (nowDanger && !danger) uiSound("excavation.warning", .7F);
        danger = nowDanger;
    }

    private void uiSound(String name, float volume) {
        if (minecraft != null) minecraft.getSoundManager().play(
            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                com.jvprz.spectrobesreforged.common.registry.ModSounds.sfx(name), 1F, volume));
    }

    /** 0 = still possible, 1 = earned, 2 = lost for this specimen. */
    private int medalState() {
        if (menu.value(16) == 1) return 1;
        boolean possible = menu.value(1) == 100 && menu.value(2) < MEDAL_SECONDS && menu.value(15) == 0
            && menu.value(3) == 1;
        return possible ? 0 : 2;
    }

    private boolean blink() {
        return minecraft != null && minecraft.level != null && (minecraft.level.getGameTime() / 5) % 2 == 0;
    }

    private static int integrityColor(int value) {
        return value > 60 ? 0xff70d6ae : value > 30 ? 0xffe0bb61 : 0xffdf625a;
    }

    private boolean onBoard(double x, double y) {
        return (
            menu.value(3) == 1 &&
            !menu.playerInventoryVisible() &&
            menu.getCarried().isEmpty() &&
            x >= leftPos + BOARD_X &&
            x < leftPos + BOARD_X + BOARD_WIDTH &&
            y >= topPos + BOARD_Y &&
            y < topPos + BOARD_Y + BOARD_HEIGHT
        );
    }

    private int boardX(double x) {
        return (int) (x - leftPos - BOARD_X);
    }

    private int boardY(double y) {
        return (int) (y - topPos - BOARD_Y);
    }

    private boolean busy(int id) {
        var owner = menu.toolOwner(id);
        return (
            owner != null &&
            minecraft != null &&
            minecraft.player != null &&
            !owner.player().equals(minecraft.player.getUUID())
        );
    }

    private void sendCursor() {
        if (minecraft == null || minecraft.player == null) return;
        boolean inside = onBoard(pointerX, pointerY);
        int x = inside ? boardX(pointerX) : -1,
            y = inside ? boardY(pointerY) : -1;
        var packet=new com.jvprz.spectrobesreforged.common.network.C2SExcavationCursor(
                menu.containerId,x,y,menu.value(9)>0?ExcavationPuzzle.TAP:tool,working &&inside);
        long now=minecraft.level==null?0:minecraft.level.getGameTime();
        // At most one packet per tick. Idle heartbeats preserve the short tool lease.
        if(lastCursor!=null &&now>=lastCursorTick
                &&(now==lastCursorTick ||packet.equals(lastCursor) &&now-lastCursorTick<4))return;
        PacketDistributor.sendToServer(packet);lastCursor=packet;lastCursorTick=now;
    }

    private void renderCoop(GuiGraphics g) {
        if (minecraft == null || minecraft.player == null) return;
        int bx = leftPos + BOARD_X,
            by = topPos + BOARD_Y;
        if (!menu.playerInventoryVisible()) ExcavationCoopOverlay.render(g, font, menu, minecraft.player.getUUID(), bx, by);
        if (menu.coop().size() > 1) g.drawCenteredString(
            font,
            text("coop_count", menu.coop().size()),
            leftPos + imageWidth / 2,
            topPos + (menu.playerInventoryVisible() ? 181 : 250),
            0xffa3e3d0
        );
    }

    private void sendWork() {
        if (!onBoard(pointerX, pointerY) || menu.value(3) != 1 || sendDelay > 0) return;
        if (busy(menu.value(9) > 0 ? ExcavationPuzzle.TAP : tool)) {
            working = false;
            return;
        }
        int x = boardX(pointerX) / CELL,
            y = boardY(pointerY) / CELL;
        int action = menu.value(9) > 0 ? ExcavationPuzzle.TAP : tool;
        PacketDistributor.sendToServer(new C2SExcavate(menu.containerId, x, y, action));
        sendDelay = 2;
        if (
            action == ExcavationPuzzle.TAP ||
            action == ExcavationPuzzle.RECOVERY ||
            action == ExcavationPuzzle.BLAST ||
            action == ExcavationPuzzle.GIGA
        ) working = false;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if(menu.permissionPending()) {
            if(privateAccess!=null) {privateAccess.mouseClicked(x,y,button);sharedAccess.mouseClicked(x,y,button);}
            return true;
        }
        pointerX = x;
        pointerY = y;
        if (button == 0 && onBoard(x, y)) {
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
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        pointerX = x;
        pointerY = y;
        if (working) return true;
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (button == 0) {
            working = false;
            sendCursor();
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (minecraft != null &&minecraft.options.keyInventory.matches(key,scanCode))return super.keyPressed(key,scanCode,modifiers);
        if (key == GLFW.GLFW_KEY_I) {
            showInventory(!menu.playerInventoryVisible());
            return true;
        }
        if (menu.playerInventoryVisible()) return super.keyPressed(key, scanCode, modifiers);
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

    private void meter(GuiGraphics g, int px, int py, String key, int value, int color) {
        int x = leftPos + px,
            y = topPos + py;
        g.drawString(font, text(key, value), x, y, 0xffc6d9d6, false);
        g.fill(x, y + 9, x + 78, y + 12, 0xff0a141a);
        g.fill(x, y + 9, x + (value * 78) / 100, y + 12, color);
    }

    private String statusKey() {
        if (menu.value(3) == 0) return "insert";
        if (menu.value(3) == 2) return "broken";
        if (menu.value(3) == 3) return "finished";
        if (confirmation > 0) return "confirm_blast";
        if (menu.value(17) == 1) return "giga_locked";
        if (menu.value(7) >= 85) return "gas_warning";
        if (menu.value(6) >= 85) return "heat_warning";
        if (onBoard(pointerX, pointerY) && menu.value(9) == 0) {
            int cx = boardX(pointerX) / CELL,
                cy = boardY(pointerY) / CELL;
            int value = menu.cell(cy * COLUMNS + cx);
            if ((value & ExcavationPuzzle.COVER) != 0) return "terrain_" + menu.value(10);
            if ((value & ExcavationPuzzle.DUST) != 0) return "dust_hint";
            if ((value & 7) > 1) return "rock_hint";
            if ((value & 7) == 1) return "soil_hint";
            return (value & ExcavationPuzzle.FOSSIL) != 0 ? "exposed_hint" : "clear_hint";
        }
        return "terrain_" + menu.value(10);
    }

    private void renderOutcome(GuiGraphics g, int bx, int by) {
        if (menu.value(3) == 1 || menu.playerInventoryVisible()) return;
        int status = menu.value(3),
            cx = bx + BOARD_WIDTH / 2;
        String title = status == 2 ? "broken" : status == 3 ? "finished" : "insert";
        String hint = status == 2 ? "lost_hint" : status == 3 ? "collected_hint" : "inventory_hint";
        var lines = font.split(text(hint), Math.min(BOARD_WIDTH - 32, 180));
        int height = 34 + lines.size() * 10 + (status == 3 ? 26 : 0);
        int top = by + (BOARD_HEIGHT - height) / 2;
        g.fill(bx + 6, top, bx + BOARD_WIDTH - 6, top + height, 0xff17262e);
        g.renderOutline(bx + 6, top, BOARD_WIDTH - 12, height, 0xff405b62);
        g.drawCenteredString(font, text(title), cx, top + 9, status == 2 ? 0xffffa096 : 0xffb7e5d2);
        for (int i = 0; i < lines.size(); i++) {
            g.drawCenteredString(font, lines.get(i), cx, top + 24 + i * 10, 0xffc6d1d3);
        }
        if (status == 3) {
            var xp = text("xp_award", menu.value(14));
            g.drawCenteredString(
                font,
                font.plainSubstrByWidth(xp.getString(), BOARD_WIDTH - 24),
                cx,
                top + 26 + lines.size() * 10,
                0xffa7df92
            );
            var summary = text("summary", menu.value(1), timeLabel(menu.value(2)).getString());
            g.drawCenteredString(font, font.plainSubstrByWidth(summary.getString(), BOARD_WIDTH - 24), cx,
                top + 38 + lines.size() * 10, 0xffc6d1d3);
        }
    }

    private int shownPercent = -1, shownSeconds = -1;
    private Component percentText, timeText;

    /** Progress as "042%"; formatted only when the value changes, not every frame. */
    private Component percentLabel(int percent) {
        if (percent != shownPercent) {
            shownPercent = percent;
            percentText = Component.literal(String.format(java.util.Locale.ROOT, "%03d%%", percent));
        }
        return percentText;
    }

    /** Elapsed time as "mm:ss"; formatted only when the value changes, not every frame. */
    private Component timeLabel(int seconds) {
        if (seconds != shownSeconds) {
            shownSeconds = seconds;
            timeText = Component.literal(String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60));
        }
        return timeText;
    }

    private Component skillLabel() {
        return text("skill", menu.value(11), menu.value(12));
    }

    private int skillX() {
        return leftPos + (menu.value(3) == 1 && !menu.playerInventoryVisible() ? 85 : 89);
    }

    private int skillY() {
        return topPos + (menu.value(3) == 1 && !menu.playerInventoryVisible() ? 27 : 34);
    }

    private int skillWidth() {
        return Math.min(font.width(skillLabel()), menu.playerInventoryVisible() ? 156 : 164);
    }

    private void drawSkill(GuiGraphics g) {
        int labelWidth = skillWidth();
        drawFittedLabel(g, skillLabel(), skillX() + labelWidth / 2, skillY(), labelWidth, 0xff91ddc4);
    }

    private void drawFittedLabel(GuiGraphics g, Component label, int centerX, int y, int maxWidth, int color) {
        int width = font.width(label);
        float scale = Math.min(1F, maxWidth / (float) Math.max(1, width));
        g.pose().pushPose();
        g.pose().translate(centerX, y, 0);
        g.pose().scale(scale, scale, 1);
        g.drawString(font, label, -(width / 2), 0, color, false);
        g.pose().popPose();
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos,
            y = topPos,
            bx = x + BOARD_X,
            by = y + BOARD_Y;
        DeviceUi.frame(g, x, y, imageWidth, imageHeight);
        g.fill(x + 5, y + 5, x + imageWidth - 5, y + 23, 0xff30434a);
        if (menu.playerInventoryVisible()) {
            g.fill(x + 8, y + 26, x + imageWidth - 8, y + 73, 0xff22343c);
            g.renderOutline(x + 8, y + 26, imageWidth - 16, 47, 0xff405b62);
            g.fill(x + 77, y + 28, x + 78, y + 71, 0xff405b62);
        }
        if (!menu.playerInventoryVisible()) g.fill(x + 8, y + 26, x + 76, y + 65, 0xff26363d);
        boolean inventoryVisible = menu.playerInventoryVisible();
        boolean digging = !inventoryVisible && menu.value(3) == 1;
        drawFittedLabel(g, text("slots"), x + 42, y + 29, 62, 0xffc2d5d3);
        if (digging) {
            g.fill(x + 81, y + 26, x + 253, y + 65, 0xff12272d);
            g.fill(x + 258, y + 26, x + 330, y + 65, 0xff223b40);
            for (int gx = 82; gx < 252; gx += 8) g.fill(x + gx, y + 27, x + gx + 1, y + 64, 0x183bbd9b);
            for (int gy = 27; gy < 65; gy += 8) g.fill(x + 82, y + gy, x + 252, y + gy + 1, 0x183bbd9b);
            drawSkill(g);
            boolean flash = blink();
            meter(g, 85, 39, "integrity", menu.value(1), integrityColor(menu.value(1)));
            meter(g, 169, 39, "stress", menu.value(5),
                menu.value(5) >= 75 ? (flash ? 0xffff8a80 : 0xffdf625a) : 0xffe0bb61);
            meter(g, 85, 52, "heat", menu.value(6), menu.value(6) >= 85 && flash ? 0xffffc08a : 0xffe38b54);
            meter(g, 169, 52, "gas", menu.value(7), menu.value(7) >= 85 && flash ? 0xffe8ecef : 0xffb2b9be);
            int percent = menu.value(0);
            g.pose().pushPose();
            g.pose().translate(x + 262, y + 28, 0);
            g.pose().scale(1.5f, 1.5f, 1);
            g.drawString(font, percentLabel(percent), 0, 0, percent >= 90 ? 0xffd6ffe9 : 0xffa0efd5, false);
            g.pose().popPose();
            // Progress bar: the notch marks where extraction unlocks (90%); the end is a full clean (100%).
            int barX = x + 262, barY = y + 43, barW = 64;
            g.fill(barX, barY, barX + barW, barY + 4, 0xff0a141a);
            g.fill(barX, barY, barX + percent * barW / 100, barY + 4, percent >= 90 ? 0xff9ff0c8 : 0xff4fb796);
            g.fill(barX + barW * 9 / 10, barY - 1, barX + barW * 9 / 10 + 1, barY + 5, 0xffe6cf9a);
            g.drawString(font, timeLabel(menu.value(2)), x + 262, y + 51, 0xffc3d5d1, false);
            int medal = medalState();
            int medalColor = medal == 1 ? 0xffffd75c : medal == 0 ? 0xffe9c766 : 0xff5d6b70;
            g.drawString(font, Component.literal("\u2605"), x + 316, y + 29, medalColor, false);
            if (medal == 0) {
                String left = Integer.toString(MEDAL_SECONDS - menu.value(2));
                g.drawString(font, left, x + 320 - font.width(left) / 2, y + 51,
                    MEDAL_SECONDS - menu.value(2) <= 10 && blink() ? 0xffffe9a8 : 0xffd8c27a, false);
            }
        } else {
            if (!inventoryVisible) g.fill(x + 81, y + 26, x + 330, y + 65, 0xff22343c);
            drawSkill(g);
            if (inventoryVisible) {
                String hint = menu.getSlot(1).hasItem()
                    ? "take_output"
                    : menu.getSlot(0).hasItem()
                      ? "start_digging"
                      : "inventory_hint";
                g.drawWordWrap(font, text(hint), x + 89, y + 46, 159, 0xffc6d1d3);
            }
        }
        if (!menu.playerInventoryVisible()) {
            if (digging) {
                g.fill(bx, by - 11, bx + BOARD_WIDTH, by - 2, 0xff243a40);
                drawFittedLabel(g, text(TOOLS[tool]), bx + BOARD_WIDTH / 2, by - 11, BOARD_WIDTH - 12, 0xffd0eee4);
            }
            g.fill(
                bx - 1,
                by - 2,
                bx + BOARD_WIDTH + 2,
                by + BOARD_HEIGHT + 2,
                effects.flashTicks() > 0 ? 0xffe45656 : 0xff111116
            );
            g.fill(bx, by, bx + BOARD_WIDTH, by + BOARD_HEIGHT, 0xff20282a);
            for (int line = 0; line < BOARD_WIDTH; line += 10) {
                g.fill(bx + line, by, bx + line + 1, by + BOARD_HEIGHT, 0xff2a3538);
            }
            for (int line = 0; line < BOARD_HEIGHT; line += 10) {
                g.fill(bx, by + line, bx + BOARD_WIDTH, by + line + 1, 0xff2a3538);
            }
            board.render(g, menu, effects, bx, by, partial, scanning);
            if (menu.value(3) == 1 && onBoard(mouseX, mouseY) && menu.value(9) == 0) {
                int radius = ExcavationPuzzle.radius(tool),
                    xx = bx + (boardX(mouseX) / CELL) * CELL,
                    yy = by + (boardY(mouseY) / CELL) * CELL;
                int l = Math.max(bx, xx - radius * CELL),
                    t = Math.max(by, yy - radius * CELL);
                g.renderOutline(
                    l,
                    t,
                    Math.min(bx + BOARD_WIDTH, xx + (radius + 1) * CELL) - l,
                    Math.min(by + BOARD_HEIGHT, yy + (radius + 1) * CELL) - t,
                    0xffe6cf9a
                );
            }
            renderOutcome(g, bx, by);
            if (digging && menu.value(9) > 0) {
                int centerX = bx + BOARD_WIDTH / 2;
                int centerY = by + BOARD_HEIGHT / 2;
                g.fill(centerX - 78, centerY - 19, centerX + 78, centerY + 19, 0xdd171b22);
                drawFittedLabel(g, text("surface", menu.value(9)), centerX, centerY - 13, 148, 0xfff1eee6);
                drawFittedLabel(g, text("tap"), centerX, centerY + 3, 148, 0xffb6dbe8);
            }
        } else {
            g.fill(x + 8, y + 74, x + imageWidth - 8, y + 181, 0xff202f37);
            g.renderOutline(x + 8, y + 74, imageWidth - 16, 107, 0xff405b62);
            g.drawString(font, playerInventoryTitle, x + 13, y + 84, 0xffc4e1d9, false);
            g.fill(x + 10, y + 97, x + imageWidth - 10, y + 98, 0xff405b62);
            g.fill(x + 50, y + 99, x + 214, y + 155, 0xff14212a);
            g.fill(x + 50, y + 157, x + 214, y + 177, 0xff182731);
        }
        int highlightedSlot = menu.getSlot(1).hasItem() ? 1 : menu.getSlot(0).hasItem() || digging ? -1 : 0;
        for (var slot : menu.slots)
            if (slot.isActive()) {
                int rim = highlightedSlot >= 0 && slot == menu.getSlot(highlightedSlot) ? 0xff81e6c1 : 0xff0c171c;
                g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, rim);
                g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xff4d6268);
            }
        if (digging && confirmation == 0) {
            String status = statusKey();
            boolean warning = status.equals("gas_warning") || status.equals("heat_warning");
            drawFittedLabel(
                g,
                text(status),
                bx + BOARD_WIDTH / 2,
                by + BOARD_HEIGHT + 5,
                174,
                warning ? 0xffffbd87 : 0xffb4cbd0
            );
        }
        if (confirmation > 0 && menu.value(3) == 1 && !menu.playerInventoryVisible()) {
            g.fill(bx + 2, by + BOARD_HEIGHT - 29, bx + BOARD_WIDTH - 2, by + BOARD_HEIGHT - 2, 0xee361b20);
            g.drawWordWrap(font, text("confirm_blast"), bx + 7, by + BOARD_HEIGHT - 25, BOARD_WIDTH - 14, 0xffffc2b6);
        }
        if (effects.layerBreakTicks() > 0 && !menu.playerInventoryVisible()) {
            g.fill(bx + 13, by + BOARD_HEIGHT - 20, bx + BOARD_WIDTH - 13, by + BOARD_HEIGHT - 3, 0xd91a2d2a);
            g.drawCenteredString(font, text("layer_broken"), bx + BOARD_WIDTH / 2, by + BOARD_HEIGHT - 16, 0xffb4f0d5);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int space = menu.playerInventoryVisible() ? 108 : 126;
        drawFittedLabel(g, title, 10 + space / 2, 9, space, 0xfff2f3f5);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        pointerX = mouseX;
        pointerY = mouseY;
        super.render(g, mouseX, mouseY, partial);
        if(menu.permissionPending()) {
            g.pose().pushPose();g.pose().translate(0,0,300);
            g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xd90b151b);
            int px=leftPos+imageWidth/2-117,py=topPos+imageHeight/2-45;
            DeviceUi.frame(g,px,py,234,86);
            g.drawCenteredString(font,text("permissions"),px+117,py+10,0xffd0eee4);
            g.drawWordWrap(font,text("share_hint"),px+10,py+25,214,0xffb7ced0);
            privateAccess.render(g,mouseX,mouseY,partial);
            sharedAccess.render(g,mouseX,mouseY,partial);
            g.pose().popPose();
            return;
        }
        renderCoop(g);
        renderTooltip(g, mouseX, mouseY);
        if (
            mouseX >= skillX() &&
            mouseX < skillX() + skillWidth() &&
            mouseY >= skillY() &&
            mouseY < skillY() + font.lineHeight
        ) {
            var lines = new ArrayList<>(font.split(text("skill_hint"), 210));
            lines.addAll(
                font.split(
                    text("skill_damage_chance", ExcavationPuzzle.damageChanceAtMaxStress(menu.value(11)) + "%"),
                    210
                )
            );
            g.renderTooltip(font, lines, mouseX, mouseY);
            return;
        }
        if (menu.value(3) == 1 && !menu.playerInventoryVisible()) {
            int px = leftPos + 258, py = topPos + 26;
            if (mouseX >= px + 52 && mouseX < px + 72 && mouseY >= py && mouseY < py + 39) {
                int medal = medalState();
                var lines = new ArrayList<>(font.split(text("medal"), 210));
                lines.addAll(font.split(text("medal_hint"), 210));
                lines.addAll(font.split(medal == 1 ? text("medal_won")
                    : medal == 0 ? text("medal_left", MEDAL_SECONDS - menu.value(2)) : text("medal_lost"), 210));
                g.renderTooltip(font, lines, mouseX, mouseY);
                return;
            }
            if (mouseX >= px && mouseX < px + 52 && mouseY >= py && mouseY < py + 39) {
                g.renderTooltip(font, font.split(text("progress_hint"), 210), mouseX, mouseY);
                return;
            }
        }
        for (int row = 0; row < tools.size(); row++) if (tools.get(row).visible && tools.get(row).isHovered()) {
            int id = TOOL_ORDER[row];
            var lines = new ArrayList<net.minecraft.util.FormattedCharSequence>(font.split(text(TOOLS[id]), 220));
            if (ClientConfig.excavationHints()) lines.addAll(font.split(text(TOOLS[id] + "_hint"), 220));
            var owner = menu.toolOwner(id);
            if (owner != null && busy(id)) lines.addAll(font.split(text("tool_busy", owner.name()), 220));
            if (id == ExcavationPuzzle.RECOVERY) lines.addAll(font.split(text("repairs", menu.value(8)), 220));
            if (!com.jvprz.spectrobesreforged.common.feature.excavation.CarriedTools.available(minecraft.player, id)) lines.addAll(font.split(text("tool_needs_item"), 220));
            g.renderTooltip(font, lines, mouseX, mouseY);
        }
        if (onBoard(mouseX, mouseY) && menu.value(4) > 0 && scanning) g.renderTooltip(
            font,
            BuiltInRegistries.ITEM.byId(menu.value(4)).getDescription(),
            mouseX,
            mouseY
        );

    }
}
