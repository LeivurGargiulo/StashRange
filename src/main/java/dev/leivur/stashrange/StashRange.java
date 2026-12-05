package dev.leivur.stashrange;

import com.mojang.brigadier.Command;
import dev.leivur.stashrange.command.StashCommands;
import dev.leivur.stashrange.data.StashConfig;
import dev.leivur.stashrange.logic.StashService;
import dev.leivur.stashrange.net.StashInfo;
import dev.leivur.stashrange.net.StashRequest;
import dev.leivur.stashrange.net.StashResult;
import dev.leivur.stashrange.net.UnloadRequest;
import dev.leivur.stashrange.logic.ShulkerUnloader;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class StashRange implements ModInitializer {
    public static final String MOD_ID = "stashrange";
    public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(MOD_ID);
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();

    @Override
    public void onInitialize() {
        StashConfig.load();
        PayloadTypeRegistry.serverboundPlay().register(StashRequest.TYPE, StashRequest.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(UnloadRequest.TYPE, UnloadRequest.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(StashResult.TYPE, StashResult.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(StashInfo.TYPE, StashInfo.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(StashRequest.TYPE, (payload, context) ->
                context.server().execute(() -> handle(context.player(), payload.mode(), payload.lockedMask(), payload.itemId())));
        ServerPlayNetworking.registerGlobalReceiver(UnloadRequest.TYPE, (payload, context) ->
                context.server().execute(() -> unload(context.player(), payload.lockedMask())));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sendInfo(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            COOLDOWN.remove(handler.getPlayer().getUUID());
            StashService.forget(handler.getPlayer().getUUID());
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, environment) -> {
            dispatcher.register(StashCommands.build());
            if (!StashConfig.get().commands) return;
            dispatcher.register(Commands.literal("quickstack").executes(ctx -> {
                handle(ctx.getSource().getPlayerOrException(), StashService.STACK, 0L, "");
                return Command.SINGLE_SUCCESS;
            }));
            dispatcher.register(Commands.literal("restock").executes(ctx -> {
                handle(ctx.getSource().getPlayerOrException(), StashService.RESTOCK, 0L, "");
                return Command.SINGLE_SUCCESS;
            }));
        });
    }

    /** Tells a client with the mod what this server allows (range, cap, cooldown). Others are skipped. */
    public static void sendInfo(ServerPlayer player) {
        if (!ServerPlayNetworking.canSend(player, StashInfo.TYPE)) return;
        StashConfig c = StashConfig.get();
        ServerPlayNetworking.send(player, new StashInfo(c.range, c.maxRange, c.cooldownTicks, c.stackHotbar));
    }

    /** Sends the current limits to every online client with the mod (after a config change). */
    public static void broadcastInfo(net.minecraft.server.MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) sendInfo(p);
    }

    /** Validates, runs the job, answers with a packet (if the client has the mod) and an action bar line. */
    public static StashResult handle(ServerPlayer player, int mode, long lockedMask, String itemId) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected() || (mode != StashService.STACK && mode != StashService.RESTOCK)) return null;
        StashConfig cfg = StashConfig.get();
        if (!cfg.enabled) {
            tell(player, "stashrange.disabled");
            return null;
        }
        if (cfg.disabledDimensions.contains(player.level().dimension().identifier().toString())) {
            tell(player, "stashrange.disabled_here");
            return null;
        }
        long now = player.level().getGameTime();
        Long until = COOLDOWN.get(player.getUUID());
        if (until != null && now < until) {
            tell(player, "stashrange.cooldown"); // say so instead of silently doing nothing
            return null;
        }
        COOLDOWN.put(player.getUUID(), now + cfg.cooldownTicks);

        StashResult result = StashService.run(player, mode, lockedMask, itemId == null ? "" : itemId);
        if (ServerPlayNetworking.canSend(player, StashResult.TYPE)) ServerPlayNetworking.send(player, result);
        if (cfg.showMessages) {
            player.sendSystemMessage(Component.translatable(result.messageKey(), result.messageArgs()), true);
        }
        return result;
    }

    /**
     * The unload button: with a chest, double chest or barrel open, empties up to two full shulker boxes of the
     * inventory into it. Shares the cooldown, the switches and the item blacklist with the quick stack.
     */
    public static void unload(ServerPlayer player, long lockedMask) {
        if (!player.isAlive() || player.isSpectator() || player.hasDisconnected()) return;
        StashConfig cfg = StashConfig.get();
        if (!cfg.enabled) {
            tell(player, "stashrange.disabled");
            return;
        }
        if (cfg.disabledDimensions.contains(player.level().dimension().identifier().toString())) {
            tell(player, "stashrange.disabled_here");
            return;
        }
        if (!(player.containerMenu instanceof net.minecraft.world.inventory.ChestMenu menu) || !menu.stillValid(player)) return;
        long now = player.level().getGameTime();
        Long until = COOLDOWN.get(player.getUUID());
        if (until != null && now < until) {
            tell(player, "stashrange.cooldown");
            return;
        }
        COOLDOWN.put(player.getUUID(), now + Math.min(cfg.cooldownTicks, 10));
        ShulkerUnloader.Result r = ShulkerUnloader.unload(player.getInventory(), i -> i < 36 && (lockedMask & (1L << i)) == 0,
                menu.getContainer(),
                s -> !cfg.blacklist.contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString()));
        menu.broadcastChanges();
        player.sendSystemMessage(switch (r.status()) {
            case NO_SHULKERS -> Component.translatable("stashrange.unload.no_shulkers");
            case CHEST_FULL -> Component.translatable("stashrange.unload.chest_full");
            case OK -> Component.translatable("stashrange.unload.done", r.moved(), r.shulkers());
        }, true);
    }

    private static void tell(ServerPlayer player, String key) {
        if (StashConfig.get().showMessages) player.sendSystemMessage(Component.translatable(key), true);
    }
}
