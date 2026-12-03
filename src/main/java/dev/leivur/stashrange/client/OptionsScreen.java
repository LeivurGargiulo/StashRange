package dev.leivur.stashrange.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Client options, opened from Mod Menu. Buttons sit in the bottom-right corner. */
public class OptionsScreen extends Screen {
    private static final int BUTTON_W = 160;
    private static final int BUTTON_H = 20;
    private static final int GAP = 4;
    private static final int MARGIN = 8;

    private final Screen parent;
    private Button clearButton;

    public OptionsScreen(Screen parent) {
        super(Component.translatable("stashrange.options.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = this.width - BUTTON_W - MARGIN;
        int doneY = this.height - BUTTON_H - MARGIN;
        int clearY = doneY - BUTTON_H - GAP;
        int animY = clearY - BUTTON_H - GAP;

        this.addRenderableWidget(Button.builder(animationText(), b -> {
            ClientConfig c = ClientConfig.get();
            c.animation = !c.animation;
            b.setMessage(animationText());
        }).bounds(x, animY, BUTTON_W, BUTTON_H).build());

        clearButton = this.addRenderableWidget(Button.builder(clearText(), b -> {
            ClientConfig.get().lockedSlots.clear();
            ClientConfig.save();
            b.setMessage(clearText());
            b.active = false;
        }).bounds(x, clearY, BUTTON_W, BUTTON_H).build());
        clearButton.active = !ClientConfig.get().lockedSlots.isEmpty();

        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(x, doneY, BUTTON_W, BUTTON_H).build());
    }

    private static Component animationText() {
        return Component.translatable("stashrange.options.animation",
                Component.translatable(ClientConfig.get().animation ? "options.on" : "options.off"));
    }

    private static Component clearText() {
        return Component.translatable("stashrange.options.clear_locks", ClientConfig.get().lockedSlots.size());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;
        graphics.centeredText(this.font, this.title, cx, 20, 0xFFFFFFFF);
        graphics.centeredText(this.font, Component.translatable("stashrange.options.help_keys"), cx, 50, 0xFFAAAAAA);
        graphics.centeredText(this.font, Component.translatable("stashrange.options.help_lock"), cx, 64, 0xFFAAAAAA);
        graphics.centeredText(this.font, Component.translatable("stashrange.options.help_server"), cx, 78, 0xFFAAAAAA);
    }

    @Override
    public void onClose() {
        ClientConfig.save();
        this.minecraft.setScreenAndShow(this.parent);
    }
}
