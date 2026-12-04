package pl.lg;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

import java.util.Map;
import java.util.TreeMap;

/** Zapisany uklad: numer slotu w ekwipunku gracza (0-35 i 40 = druga reka) -> przedmiot. */
public final class Layout {
    public static final Map<Integer, ItemStack> SAVED = new TreeMap<>();

    private Layout() {}

    public static boolean isLayoutSlot(int index) {
        return (index >= 0 && index <= 35) || index == PlayerInventory.OFF_HAND_SLOT;
    }

    public static void saveFull(PlayerInventory inventory) {
        SAVED.clear();
        for (int i = 0; i < inventory.size(); i++) {
            if (isLayoutSlot(i) && !inventory.getStack(i).isEmpty()) {
                SAVED.put(i, inventory.getStack(i).copy());
            }
        }
    }

    public static void saveSlot(int index, ItemStack stack) {
        if (stack.isEmpty()) {
            SAVED.remove(index);
        } else {
            SAVED.put(index, stack.copy());
        }
    }

    /** Ten sam przedmiot, nie liczac zuzycia (wytrzymalosci). */
    public static boolean same(ItemStack a, ItemStack b) {
        if (a.isEmpty() || b.isEmpty()) return a.isEmpty() && b.isEmpty();
        if (!ItemStack.areItemsEqual(a, b)) return false;
        if (a.isDamageable() && b.isDamageable()) {
            ItemStack x = a.copy();
            ItemStack y = b.copy();
            x.setDamage(0);
            y.setDamage(0);
            return ItemStack.areItemsAndComponentsEqual(x, y);
        }
        return ItemStack.areItemsAndComponentsEqual(a, b);
    }

    /** Slot okna, ktory jest slotem ekwipunku gracza o tym numerze. */
    public static Slot slot(ScreenHandler handler, int index) {
        for (Slot slot : handler.slots) {
            if (slot.inventory instanceof PlayerInventory && slot.getIndex() == index) return slot;
        }
        return null;
    }
}
