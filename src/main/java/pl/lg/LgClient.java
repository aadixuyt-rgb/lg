package pl.lg;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.slot.Slot;
import org.lwjgl.glfw.GLFW;
import pl.lg.mixin.HandledScreenAccessor;

import java.util.Map;

public class LgClient implements ClientModInitializer {
    private static KeyBinding restoreKey;
    private static KeyBinding saveKey;

    @Override
    public void onInitializeClient() {
        restoreKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lg.restore", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, "category.lg"));
        saveKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lg.save", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_I, "category.lg"));

        // Bez otwartego okna
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Restorer.tick(client);
            while (restoreKey.wasPressed()) {
                if (client.currentScreen == null) Restorer.toggle(client);
            }
            while (saveKey.wasPressed()) {
                if (client.currentScreen == null && Screen.hasControlDown()) save(client, null);
            }
        });

        // W otwartym ekwipunku klawisze trafiaja do ekranu, nie do KeyBinding
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventoryScreen)) return;

            ScreenKeyboardEvents.allowKeyPress(screen).register((s, key, scancode, modifiers) -> {
                if (restoreKey.matchesKey(key, scancode)) {
                    Restorer.toggle(client);
                    return false;
                }
                if (saveKey.matchesKey(key, scancode) && Screen.hasControlDown()) {
                    save(client, ((HandledScreenAccessor) inventoryScreen).lg$getFocusedSlot());
                    return false;
                }
                return true;
            });
            ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) ->
                    highlight(client, context, inventoryScreen));
        });
    }

    /** Ctrl+I: najechany slot albo caly ekwipunek. */
    private static void save(MinecraftClient client, Slot hovered) {
        if (client.player == null) return;
        if (hovered != null) {
            if (hovered.inventory != client.player.getInventory() || !Layout.isLayoutSlot(hovered.getIndex())) {
                Restorer.message(client.player, "§cTo nie jest odpowiedni slot do zapisu.");
                return;
            }
            Layout.saveSlot(hovered.getIndex(), hovered.getStack());
            Restorer.message(client.player, "§7Zapisano slot §a" + hovered.getIndex() + "§7.");
        } else {
            Layout.saveFull(client.player.getInventory());
            Restorer.message(client.player, "§7Cały układ ekwipunku został §azapisany§7!");
        }
    }

    /** Zielona ramka: slot zgadza sie z zapisem. Zolta: restore go poprawi. */
    private static void highlight(MinecraftClient client, DrawContext context, InventoryScreen screen) {
        if (client.player == null || Layout.SAVED.isEmpty()) return;
        HandledScreenAccessor accessor = (HandledScreenAccessor) screen;
        for (Map.Entry<Integer, net.minecraft.item.ItemStack> entry : Layout.SAVED.entrySet()) {
            Slot slot = Layout.slot(client.player.currentScreenHandler, entry.getKey());
            if (slot == null) continue;
            boolean ok = Layout.same(slot.getStack(), entry.getValue());
            context.drawBorder(accessor.lg$getX() + slot.x - 1, accessor.lg$getY() + slot.y - 1, 18, 18,
                    ok ? 0x8855FF55 : 0xCCFFFF55);
        }
    }
}
