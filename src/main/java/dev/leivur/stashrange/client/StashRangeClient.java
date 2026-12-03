package dev.leivur.stashrange.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.leivur.stashrange.StashRange;
import dev.leivur.stashrange.logic.StashService;
import dev.leivur.stashrange.mixin.AbstractContainerScreenAccessor;
import dev.leivur.stashrange.net.StashRequest;
import dev.leivur.stashrange.net.StashResult;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Keys, locked-slot marking and the flying-item effect. All decisions come from the server. */
public class StashRangeClient implements ClientModInitializer {
    private static final int ALT = 4; // GLFW_MOD_ALT
    private static final int FLIGHT_TICKS = 10;

    private static KeyMapping stackKey;
    private static KeyMapping restockKey;
    private static final List<Flight> FLIGHTS = new ArrayList<>();

    private static final class Flight {
        final Vec3 from;
        final Vec3 to;
        int age;

        Flight(Vec3 from, Vec3 to) {
            this.from = from;
            this.to = to;
        }
    }

    @Override
    public void onInitializeClient() {
        ClientConfig.load();
        KeyMapping.Category category =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(StashRange.MOD_ID, "main"));
        stackKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.stashrange.stack",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_V, category));
        restockKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.stashrange.restock",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_B, category));

        ClientPlayNetworking.registerGlobalReceiver(StashResult.TYPE, (payload, context) ->
                context.client().execute(() -> onResult(context.client(), payload)));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (stackKey.consumeClick()) send(StashService.STACK);
            while (restockKey.consumeClick()) send(StashService.RESTOCK);
            tickFlights(client);
        });

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof InventoryScreen invScreen)) return;
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                if ((event.modifiers() & ALT) == 0 || !event.isLeft()) return true;
                Slot hovered = ((AbstractContainerScreenAccessor) invScreen).stashrange$hoveredSlot();
                if (hovered == null || !(hovered.container instanceof Inventory)) return true;
                int slot = hovered.getContainerSlot();
                if (slot >= 36 && slot != 40) return true;
                var locked = ClientConfig.get().lockedSlots;
                if (!locked.remove(slot)) locked.add(slot);
                ClientConfig.save();
                return false; // swallow the click so the item is not picked up
            });
            ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                AbstractContainerScreenAccessor win = (AbstractContainerScreenAccessor) invScreen;
                for (Slot slot : invScreen.getMenu().slots) {
                    if (!(slot.container instanceof Inventory)
                            || !ClientConfig.get().lockedSlots.contains(slot.getContainerSlot())) continue;
                    int x = win.stashrange$leftPos() + slot.x;
                    int y = win.stashrange$topPos() + slot.y;
                    graphics.fill(x, y, x + 16, y + 16, 0x66D03030);
                }
            });
        });
    }

    private static void send(int mode) {
        if (!ClientPlayNetworking.canSend(StashRequest.TYPE)) {
            Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(
                    net.minecraft.network.chat.Component.translatable("stashrange.no_server"));
            return;
        }
        ClientPlayNetworking.send(new StashRequest(mode, ClientConfig.get().lockedMask(), ""));
    }

    private static void onResult(Minecraft client, StashResult r) {
        if (client.player == null || client.level == null || r.itemsMoved() == 0 || !ClientConfig.get().animation) return;
        Vec3 from = client.player.getEyePosition().subtract(0, 0.3, 0);
        for (BlockPos pos : r.touched()) {
            boolean stacking = r.mode() == StashService.STACK;
            Vec3 chest = Vec3.atCenterOf(pos);
            FLIGHTS.add(stacking ? new Flight(from, chest) : new Flight(chest, from));
        }
        client.level.playLocalSound(client.player, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4f, 1.3f);
    }

    private static void tickFlights(Minecraft client) {
        if (client.level == null) {
            FLIGHTS.clear();
            return;
        }
        FLIGHTS.removeIf(f -> {
            double t = (double) f.age / FLIGHT_TICKS;
            Vec3 p = f.from.lerp(f.to, t);
            client.level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0, 0);
            return ++f.age > FLIGHT_TICKS;
        });
    }
}
