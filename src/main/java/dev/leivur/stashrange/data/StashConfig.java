package dev.leivur.stashrange.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.leivur.stashrange.StashRange;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Server-side settings at config/stashrange.json. Clients can never exceed these. */
public final class StashConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static StashConfig instance = new StashConfig();

    /** Search radius (blocks) used when the player does not ask for less. */
    public int range = 32;
    /** Hard cap on the radius, whatever a client sends. */
    public int maxRange = 64;
    /** Ticks a player must wait between requests. */
    public int cooldownTicks = 10;
    /** Stack items from the hotbar too (vanilla "quick stack" keeps it by default). */
    public boolean stackHotbar = false;
    /** Block entity types that count as storage. Add modded ids here. */
    public List<String> containerTypes = new ArrayList<>(List.of(
            "minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel", "minecraft:shulker_box"));
    /** Item ids (never stacked into chests nor restocked from them). */
    public List<String> blacklist = new ArrayList<>();
    /** Enable /quickstack and /restock for players without the client mod. */
    public boolean commands = true;

    public static StashConfig get() {
        return instance;
    }

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("stashrange.json");
        try {
            if (Files.exists(file)) {
                StashConfig read = GSON.fromJson(Files.readString(file), StashConfig.class);
                if (read != null) instance = read;
            }
            instance.range = Math.max(1, Math.min(instance.range, instance.maxRange));
            Files.writeString(file, GSON.toJson(instance));
        } catch (IOException | RuntimeException e) {
            StashRange.LOGGER.error("Could not read {}, using defaults", file, e);
        }
    }
}
