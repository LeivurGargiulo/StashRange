package dev.leivur.stashrange.client.gui.widgets;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Small widget factories shared by the mod's screens. */
public final class Widgets {
    public static final int GREY = 0xFFAAAAAA;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int GREEN = 0xFF55FF55;
    public static final int RED = 0xFFFF5555;

    private Widgets() {
    }

    /** A button that shows "Label: On/Off" and flips the value when pressed. */
    public static Button toggle(int x, int y, int w, String labelKey, String tooltipKey,
                                BooleanSupplier get, Consumer<Boolean> set) {
        Button button = Button.builder(toggleText(labelKey, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(toggleText(labelKey, get.getAsBoolean()));
        }).bounds(x, y, w, 20).build();
        if (tooltipKey != null) button.setTooltip(Tooltip.create(Component.translatable(tooltipKey)));
        return button;
    }

    private static Component toggleText(String labelKey, boolean on) {
        return Component.translatable(labelKey, Component.translatable(on ? "options.on" : "options.off"));
    }

    public static Button plain(int x, int y, int w, Component text, Component tooltip, Button.OnPress action) {
        Button button = Button.builder(text, action).bounds(x, y, w, 20).build();
        if (tooltip != null) button.setTooltip(Tooltip.create(tooltip));
        return button;
    }
}
