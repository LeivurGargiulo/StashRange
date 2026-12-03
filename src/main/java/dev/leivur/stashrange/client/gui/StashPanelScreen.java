package dev.leivur.stashrange.client.gui;

import dev.leivur.stashrange.StashRange;
import dev.leivur.stashrange.client.ClientConfig;
import dev.leivur.stashrange.client.ClientState;
import dev.leivur.stashrange.client.StashRangeClient;
import dev.leivur.stashrange.client.gui.widgets.Widgets;
import dev.leivur.stashrange.logic.StashService;
import dev.leivur.stashrange.net.StashInfo;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Panel opened with the panel key or the inventory button: run actions, lock slots, see the server's limits. */
public class StashPanelScreen extends Screen {
    private static final int CELL = 18;
    private static final int HOTBAR_GAP = 4;
    private static final int GRID_W = LockGrid.COLUMNS * CELL;
    private static final int CONTENT_H = 214;
    private static final Identifier LOCK = Identifier.fromNamespaceAndPath(StashRange.MOD_ID, "lock");

    private final Screen parent;
    private UiLayout layout;
    private int top;
    private Button clearButton;

    public StashPanelScreen(Screen parent) {
        super(Component.translatable("stashrange.panel.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        layout = new UiLayout(this.width, this.height);
        top = layout.top(CONTENT_H);
        int left = layout.left();
        int half = layout.halfWidth();
        int actionsY = layout.rowY(top, 1);

        this.addRenderableWidget(actionButton("stack", "stashrange.panel.stack", "stashrange.panel.stack_tip",
                left, actionsY, half, StashService.STACK));
        this.addRenderableWidget(actionButton("restock", "stashrange.panel.restock", "stashrange.panel.restock_tip",
                layout.rightX(), actionsY, half, StashService.RESTOCK));

        int below = gridBottom() + 6;
        clearButton = this.addRenderableWidget(Widgets.plain(left, below, half, clearText(),
                Component.translatable("stashrange.panel.clear_tip"), b -> {
                    ClientConfig.get().lockedSlots.clear();
                    ClientConfig.save();
                    b.setMessage(clearText());
                    b.active = false;
                }));
        clearButton.active = !ClientConfig.get().lockedSlots.isEmpty();
        this.addRenderableWidget(Widgets.plain(layout.rightX(), below, half,
                Component.translatable("stashrange.panel.options"), null,
                b -> this.minecraft.setScreenAndShow(new OptionsScreen(this))));

        this.addRenderableWidget(Widgets.plain(left, below + 24, layout.width(), Component.translatable("gui.done"), null,
                b -> onClose()));
    }

    private Button actionButton(String sprite, String labelKey, String tipKey, int x, int y, int w, int mode) {
        SpriteIconButton button = SpriteIconButton.builder(Component.translatable(labelKey), b -> {
            StashRangeClient.request(mode);
        }, false).width(w).sprite(Identifier.fromNamespaceAndPath(StashRange.MOD_ID, sprite), 16, 16).build();
        button.setPosition(x, y);
        button.setTooltip(Tooltip.create(Component.translatable(tipKey)));
        return button;
    }

    private static Component clearText() {
        return Component.translatable("stashrange.panel.clear", ClientConfig.get().lockedSlots.size());
    }

    private int gridLeft() {
        return layout.left() + (layout.width() - GRID_W) / 2;
    }

    private int gridTop() {
        return layout.rowY(top, 1) + UiLayout.BUTTON_H + 22;
    }

    private int gridBottom() {
        return gridTop() + LockGrid.ROWS * CELL + HOTBAR_GAP;
    }

    private int cellY(int row) {
        return gridTop() + row * CELL + (row == LockGrid.ROWS - 1 ? HOTBAR_GAP : 0);
    }

    /** Slot under the cursor, or -1. The offhand cell sits right of the hotbar row. */
    private int slotAt(double mx, double my) {
        int gx = gridLeft();
        for (int row = 0; row < LockGrid.ROWS; row++) {
            int y = cellY(row);
            if (my < y || my >= y + CELL) continue;
            if (mx >= gx && mx < gx + GRID_W) return LockGrid.slotAt((int) ((mx - gx) / CELL), row);
            if (row == LockGrid.ROWS - 1 && mx >= gx + GRID_W + 6 && mx < gx + GRID_W + 6 + CELL) return LockGrid.OFFHAND;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            int slot = slotAt(event.x(), event.y());
            if (slot >= 0 && LockGrid.toggle(ClientConfig.get().lockedSlots, slot)) {
                ClientConfig.save();
                clearButton.setMessage(clearText());
                clearButton.active = !ClientConfig.get().lockedSlots.isEmpty();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        int left = layout.left();
        g.centeredText(this.font, this.title, this.width / 2, top, Widgets.WHITE);
        g.text(this.font, Component.translatable("stashrange.panel.locks"), left, gridTop() - 12, Widgets.GREY);
        drawGrid(g, mouseX, mouseY);

        int infoY = gridBottom() + 6 + 24 + 26;
        StashInfo info = ClientState.info();
        Component line = info == null ? Component.translatable("stashrange.panel.no_server")
                : Component.translatable("stashrange.panel.server_info", info.range(), info.maxRange(),
                String.format("%.1f", info.cooldownTicks() / 20.0),
                Component.translatable(info.stackHotbar() ? "stashrange.panel.hotbar_yes" : "stashrange.panel.hotbar_no"));
        g.text(this.font, line, left, infoY, info == null ? Widgets.RED : Widgets.GREY);
        Component result = ClientState.lastResult();
        if (!result.getString().isEmpty()) g.text(this.font, result, left, infoY + 12, Widgets.GREEN);
    }

    private void drawGrid(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Inventory inv = this.minecraft.player == null ? null : this.minecraft.player.getInventory();
        int hovered = slotAt(mouseX, mouseY);
        for (int row = 0; row < LockGrid.ROWS; row++) {
            for (int col = 0; col < LockGrid.COLUMNS; col++) {
                drawCell(g, inv, gridLeft() + col * CELL, cellY(row), LockGrid.slotAt(col, row), hovered);
            }
        }
        drawCell(g, inv, gridLeft() + GRID_W + 6, cellY(LockGrid.ROWS - 1), LockGrid.OFFHAND, hovered);
    }

    private void drawCell(GuiGraphicsExtractor g, Inventory inv, int x, int y, int slot, int hovered) {
        boolean locked = ClientConfig.get().lockedSlots.contains(slot);
        g.fill(x, y, x + CELL, y + CELL, 0xFF373737);
        g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, slot == hovered ? 0xFFA0A0B0 : 0xFF8B8B8B);
        if (inv != null) {
            ItemStack stack = inv.getItem(slot);
            if (!stack.isEmpty()) g.item(stack, x + 1, y + 1);
        }
        if (locked) {
            g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0x88D03030);
            g.blitSprite(RenderPipelines.GUI_TEXTURED, LOCK, x + 4, y + 4, 10, 10);
        }
    }

    @Override
    public void onClose() {
        ClientConfig.save();
        this.minecraft.setScreenAndShow(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
