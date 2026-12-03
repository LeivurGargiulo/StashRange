package dev.leivur.stashrange.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.leivur.stashrange.client.gui.OptionsScreen;

/** Only loaded when Mod Menu is installed (declared as the "modmenu" entrypoint). */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return OptionsScreen::new;
    }
}
