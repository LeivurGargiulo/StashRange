package dev.leivur.stashrange.client.gui;

import dev.leivur.stashrange.client.ClientConfig;
import dev.leivur.ui.config.ConfigBuilder;
import dev.leivur.ui.dialog.ChoiceDialog;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Client options, opened from Mod Menu or from the panel. Built with LeivurUI. */
public final class OptionsScreen {
    private OptionsScreen() {
    }

    public static Screen create(Screen parent) {
        ClientConfig c = ClientConfig.get();
        Component help = Component.empty()
                .append(Component.translatable("stashrange.options.help_keys")).append("\n\n")
                .append(Component.translatable("stashrange.options.help_lock")).append("\n\n")
                .append(Component.translatable("stashrange.options.help_server"));
        return ConfigBuilder.create(Component.translatable("stashrange.options.title"))
                .onSave(ClientConfig::save)
                .toggle(Component.translatable("stashrange.options.animation"), () -> c.animation, v -> c.animation = v, true)
                .tooltip(Component.translatable("stashrange.options.animation_tip"))
                .toggle(Component.translatable("stashrange.options.sound"), () -> c.sound, v -> c.sound = v, true)
                .tooltip(Component.translatable("stashrange.options.sound_tip"))
                .action(Component.translatable("stashrange.options.clear_locks", c.lockedSlots.size()), () -> {
                    c.lockedSlots.clear();
                    ClientConfig.save();
                    Minecraft.getInstance().setScreenAndShow(create(parent));
                })
                .tooltip(Component.translatable("stashrange.options.clear_tip"))
                .action(Component.translatable("stashrange.options.help_title"), () -> Minecraft.getInstance()
                        .setScreenAndShow(new ChoiceDialog<Void>(create(parent), Component.translatable("stashrange.options.help_title"),
                                help, List.of(), v -> { })))
                .build(parent);
    }
}
