package pl.lg;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class LgClient implements ClientModInitializer {
    private String[] previousSlots;
    private int previousSelected = -1;
    private String previousScreen = "";
    private String previousCursor = "-";

    @Override
    public void onInitializeClient() {
        Log.add("START moda LG Debug");

        KeyBinding copy = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lg.copy", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, "category.lg"));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            String server = client.getCurrentServerEntry() != null ? client.getCurrentServerEntry().address : "singleplayer";
            Log.add("=== WEJSCIE NA SERWER " + server + " ===");
            previousSlots = null; // po wejsciu pierwszy odczyt eq nie jest zmiana
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                Log.add("=== ROZLACZENIE Z SERWEREM ==="));

        ClientReceiveMessageEvents.GAME.register((message, overlay) ->
                Log.add((overlay ? "NAPIS-NAD-PASKIEM " : "WIADOMOSC ") + cut(message.getString())));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Log.tick++;
            watch(client);
            while (copy.wasPressed()) {
                String text = Log.export();
                client.keyboard.setClipboard(text);
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("§aSkopiowano log (" + Log.size()
                            + " linii). Wklej go w czacie z Claude: Ctrl+V."), false);
                }
            }
        });
    }

    /** Co tick: ekran, kursor i zmiany w ekwipunku. */
    private void watch(MinecraftClient client) {
        String screen = client.currentScreen == null ? "-" : client.currentScreen.getClass().getName();
        if (!screen.equals(previousScreen)) {
            Log.add("EKRAN " + previousScreen + " -> " + screen);
            previousScreen = screen;
        }
        if (client.player == null) {
            previousSlots = null;
            return;
        }

        String cursor = item(client.player.currentScreenHandler.getCursorStack());
        if (!cursor.equals(previousCursor)) {
            Log.add("KURSOR " + previousCursor + " -> " + cursor);
            previousCursor = cursor;
        }

        PlayerInventory inventory = client.player.getInventory();
        if (inventory.selectedSlot != previousSelected) {
            Log.add("WYBRANY-SLOT " + previousSelected + " -> " + inventory.selectedSlot);
            previousSelected = inventory.selectedSlot;
        }

        String[] current = new String[inventory.size()];
        for (int i = 0; i < current.length; i++) current[i] = item(inventory.getStack(i));
        if (previousSlots != null) {
            int changes = 0;
            for (int i = 0; i < current.length; i++) {
                if (current[i].equals(previousSlots[i])) continue;
                if (++changes <= 12) Log.add("EKWIPUNEK slot " + i + ": " + previousSlots[i] + " -> " + current[i]);
            }
            if (changes > 12) Log.add("EKWIPUNEK ... i " + (changes - 12) + " kolejnych zmian");
        }
        previousSlots = current;
    }

    private static String item(ItemStack stack) {
        if (stack.isEmpty()) return "-";
        return Registries.ITEM.getId(stack.getItem()).getPath() + "x" + stack.getCount();
    }

    private static String cut(String text) {
        text = text.replace('\n', ' ');
        return text.length() > 140 ? text.substring(0, 140) + "..." : text;
    }
}
