package dev.leivur.stashrange.client.gui;

import dev.leivur.stashrange.client.ClientConfig;
import dev.leivur.stashrange.client.gui.widgets.Widgets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Client options, opened from Mod Menu or from the panel. */
public class OptionsScreen extends Screen {
    private static final int CONTENT_H = 190;

    private final Screen parent;
    private UiLayout layout;
    private int top;

    public OptionsScreen(Screen parent) {
        super(Component.translatable("stashrange.options.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        layout = new UiLayout(this.width, this.height);
        top = layout.top(CONTENT_H);
        ClientConfig c = ClientConfig.get();
        int left = layout.left();
        int half = layout.halfWidth();

        this.addRenderableWidget(Widgets.toggle(left, layout.rowY(top, 1), half, "stashrange.options.animation",
                "stashrange.options.animation_tip", () -> c.animation, v -> c.animation = v));
        this.addRenderableWidget(Widgets.toggle(layout.rightX(), layout.rowY(top, 1), half, "stashrange.options.sound",
                "stashrange.options.sound_tip", () -> c.sound, v -> c.sound = v));

        Button clear = this.addRenderableWidget(Widgets.plain(left, layout.rowY(top, 2), layout.width(), clearText(),
                Component.translatable("stashrange.options.clear_tip"), b -> {
                    c.lockedSlots.clear();
                    ClientConfig.save();
                    b.setMessage(clearText());
                    b.active = false;
                }));
        clear.active = !c.lockedSlots.isEmpty();

        this.addRenderableWidget(Widgets.plain(left, this.height - 28, layout.width(), Component.translatable("gui.done"),
                null, b -> onClose()));
    }

    private static Component clearText() {
        return Component.translatable("stashrange.options.clear_locks", ClientConfig.get().lockedSlots.size());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        int left = layout.left();
        g.centeredText(this.font, this.title, this.width / 2, top, Widgets.WHITE);
        int y = layout.rowY(top, 4);
        g.text(this.font, Component.translatable("stashrange.options.help_title"), left, y, Widgets.WHITE);
        String[] keys = {"stashrange.options.help_keys", "stashrange.options.help_lock", "stashrange.options.help_server"};
        int line = y + 14;
        for (String key : keys) {
            for (var part : this.font.split(Component.translatable(key), layout.width())) {
                g.text(this.font, part, left, line, Widgets.GREY);
                line += 10;
            }
            line += 4;
        }
    }

    @Override
    public void onClose() {
        ClientConfig.save();
        this.minecraft.setScreenAndShow(this.parent);
    }
}
