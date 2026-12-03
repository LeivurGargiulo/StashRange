package dev.leivur.stashrange.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.leivur.stashrange.StashRange;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;

/** Per-player settings at config/stashrange-client.json. */
public final class ClientConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ClientConfig instance = new ClientConfig();

    /** Inventory slots (0-35, 40 = offhand) that quick stack must never move. Alt+click a slot to toggle. */
    public TreeSet<Integer> lockedSlots = new TreeSet<>();
    /** Play the flying-item particles and the pickup sound. */
    public boolean animation = true;
    /** Play the pickup sound after a quick stack or restock. */
    public boolean sound = true;

    public static ClientConfig get() {
        return instance;
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("stashrange-client.json");
    }

    public static void load() {
        try {
            if (Files.exists(file())) {
                ClientConfig read = GSON.fromJson(Files.readString(file()), ClientConfig.class);
                if (read != null && read.lockedSlots != null) instance = read;
            }
        } catch (IOException | RuntimeException e) {
            StashRange.LOGGER.error("Could not read {}, using defaults", file(), e);
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(instance));
        } catch (IOException e) {
            StashRange.LOGGER.error("Could not write {}", file(), e);
        }
    }

    public long lockedMask() {
        return dev.leivur.stashrange.client.gui.LockGrid.mask(lockedSlots);
    }
}
