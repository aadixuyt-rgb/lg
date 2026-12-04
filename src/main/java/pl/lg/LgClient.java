package pl.lg;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class LgClient implements ClientModInitializer {
    /** Slot -999 to klikniecie poza oknem ekwipunku. */
    private static final int OUTSIDE = -999;

    @Override
    public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.lg.press", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, "category.lg"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) {
                if (client.player == null || client.interactionManager == null) continue;

                var handler = client.player.currentScreenHandler;
                // Gdy trzymasz przedmiot kursorem, klikniecie poza oknem by go wyrzucilo
                if (!handler.getCursorStack().isEmpty()) {
                    client.player.sendMessage(Text.literal("§cMasz przedmiot na kursorze - odłóż go."), true);
                    continue;
                }
                // Puste klikniecie: zadnego slotu, zadnego przedmiotu
                client.interactionManager.clickSlot(handler.syncId, OUTSIDE, 0, SlotActionType.PICKUP, client.player);
                client.player.sendMessage(Text.literal("§aWysłano puste kliknięcie."), true);
            }
        });
    }
}
