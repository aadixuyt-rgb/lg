package pl.lg;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

import java.util.Map;

/**
 * Przywraca zapisany uklad zwyklymi klikniec w ekwipunku.
 * Zasady: nic nie podnosi, jesli uklad jest juz dobry; jedno klikniecie na tick;
 * nigdy nie wyrzuca przedmiotow; nie startuje z przedmiotem na kursorze.
 */
public final class Restorer {
    private static final int MAX_TICKS = 150;

    private static boolean active;
    private static boolean openedByUs;
    private static int ticks;
    private static int lastPickup = -1;

    private Restorer() {}

    public static boolean isActive() {
        return active;
    }

    public static void message(ClientPlayerEntity player, String text) {
        player.sendMessage(Text.literal("§8[§2LG§8] " + text), false);
    }

    public static void toggle(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null) return;

        if (active) {
            finish(client, "§cZatrzymano przywracanie.");
            return;
        }
        if (Layout.SAVED.isEmpty()) {
            message(player, "§cBrak zapisanego układu. Zapisz go: Ctrl+I.");
            return;
        }
        if (client.currentScreen != null && !(client.currentScreen instanceof InventoryScreen)) return;

        ScreenHandler handler = player.currentScreenHandler;
        if (!handler.getCursorStack().isEmpty()) {
            message(player, "§cMasz przedmiot na kursorze - odłóż go.");
            return;
        }
        if (next(handler) == null) {
            message(player, "§aUkład jest już poprawny - nic nie ruszam.");
            return;
        }

        // Jak zwykly gracz: klikamy w otwartym ekwipunku
        if (client.currentScreen == null) {
            client.setScreen(new InventoryScreen(player));
            openedByUs = true;
        }
        active = true;
        ticks = 0;
        lastPickup = -1;
        message(player, "§fPrzywracanie układu...");
    }

    /** Wywolywane co tick. */
    public static void tick(MinecraftClient client) {
        if (!active) return;
        ClientPlayerEntity player = client.player;
        if (player == null || client.interactionManager == null) {
            active = false;
            openedByUs = false;
            return;
        }
        // Gracz zamknal ekwipunek, ktory sami otworzylismy
        if (openedByUs && !(client.currentScreen instanceof InventoryScreen)) {
            finish(client, "§cPrzerwano - ekwipunek został zamknięty.");
            return;
        }
        if (++ticks > MAX_TICKS) {
            finish(client, "§cNie udało się przywrócić całego układu.");
            return;
        }

        ScreenHandler handler = player.currentScreenHandler;
        Slot target = next(handler);
        if (target == null) {
            finish(client, "§aUkład przywrócony!");
            return;
        }
        if (handler.getCursorStack().isEmpty()) lastPickup = target.getIndex();

        client.interactionManager.clickSlot(handler.syncId, handler.slots.indexOf(target), 0,
                SlotActionType.PICKUP, player);
    }

    private static void finish(MinecraftClient client, String text) {
        ClientPlayerEntity player = client.player;
        active = false;
        if (player != null) {
            ScreenHandler handler = player.currentScreenHandler;
            // Przedmiot zostal na kursorze - odkladamy go tam, skad go wzielismy
            if (!handler.getCursorStack().isEmpty() && lastPickup >= 0 && client.interactionManager != null) {
                Slot back = Layout.slot(handler, lastPickup);
                if (back != null && back.getStack().isEmpty()) {
                    client.interactionManager.clickSlot(handler.syncId, handler.slots.indexOf(back), 0,
                            SlotActionType.PICKUP, player);
                }
            }
            if (openedByUs && client.currentScreen instanceof InventoryScreen) player.closeHandledScreen();
            message(player, text);
        }
        openedByUs = false;
    }

    /** Slot, w ktory trzeba teraz kliknac, albo null, gdy nic juz nie trzeba robic. */
    private static Slot next(ScreenHandler handler) {
        ItemStack cursor = handler.getCursorStack();

        if (cursor.isEmpty()) {
            for (Map.Entry<Integer, ItemStack> entry : Layout.SAVED.entrySet()) {
                Slot target = Layout.slot(handler, entry.getKey());
                if (target == null || Layout.same(target.getStack(), entry.getValue())) continue;
                Slot source = source(handler, entry.getKey(), entry.getValue());
                if (source != null) return source;
            }
            return null;
        }

        for (Map.Entry<Integer, ItemStack> entry : Layout.SAVED.entrySet()) {
            Slot target = Layout.slot(handler, entry.getKey());
            if (target != null && Layout.same(cursor, entry.getValue())
                    && !Layout.same(target.getStack(), entry.getValue())) {
                return target;
            }
        }
        // Przedmiot na kursorze nie ma miejsca w ukladzie - do pustego slotu spoza ukladu
        for (int i = 0; i <= 35; i++) {
            Slot slot = Layout.slot(handler, i);
            if (slot != null && slot.getStack().isEmpty() && !Layout.SAVED.containsKey(i)) return slot;
        }
        Slot back = lastPickup >= 0 ? Layout.slot(handler, lastPickup) : null;
        if (back != null && back.getStack().isEmpty()) return back;
        for (int i = 0; i <= 35; i++) {
            Slot slot = Layout.slot(handler, i);
            if (slot != null && slot.getStack().isEmpty()) return slot;
        }
        return null;
    }

    /** Szukamy przedmiotu w innym slocie, ktory nie stoi juz na swoim zapisanym miejscu. */
    private static Slot source(ScreenHandler handler, int targetIndex, ItemStack wanted) {
        for (Slot slot : handler.slots) {
            if (!(slot.inventory instanceof PlayerInventory)) continue;
            int index = slot.getIndex();
            if (index == targetIndex || !Layout.isLayoutSlot(index)) continue;
            ItemStack stack = slot.getStack();
            if (stack.isEmpty() || !Layout.same(stack, wanted)) continue;
            ItemStack placed = Layout.SAVED.get(index);
            if (placed != null && Layout.same(stack, placed)) continue;
            return slot;
        }
        return null;
    }
}
