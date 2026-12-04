package pl.lg;

import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.common.CommonPongC2SPacket;
import net.minecraft.network.packet.c2s.common.CustomPayloadC2SPacket;
import net.minecraft.network.packet.c2s.common.KeepAliveC2SPacket;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientTickEndC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.List;

/** Opisuje pakiety wysylane do serwera i kto je wyslal. */
public final class PacketLog {
    private PacketLog() {}

    public static void sent(Packet<?> packet) {
        // Ruch i odpowiedzi techniczne - zbyt czeste, nie wnosza nic
        if (packet instanceof PlayerMoveC2SPacket || packet instanceof KeepAliveC2SPacket
                || packet instanceof CommonPongC2SPacket || packet instanceof ClientTickEndC2SPacket
                || packet instanceof PlayerInputC2SPacket) {
            return;
        }

        String what;
        if (packet instanceof ClickSlotC2SPacket p) {
            what = "KLIK-W-EKWIPUNKU syncId=" + p.getSyncId() + " slot=" + p.getSlot()
                    + " przycisk=" + p.getButton() + " akcja=" + p.getActionType()
                    + " kursor=" + item(p.getStack()) + " zmiany=" + p.getModifiedStacks().size();
        } else if (packet instanceof CloseHandledScreenC2SPacket p) {
            what = "ZAMKNIECIE-OKNA syncId=" + p.getSyncId();
        } else if (packet instanceof UpdateSelectedSlotC2SPacket p) {
            what = "ZMIANA-SLOTU-PASKA slot=" + p.getSelectedSlot();
        } else if (packet instanceof CustomPayloadC2SPacket p) {
            what = "PAKIET-MODA kanal=" + p.payload().getId().id();
        } else {
            // Na zywej grze nazwa jest "class_NNNN" - da sie ja odczytac z map Fabrica
            what = "PAKIET " + packet.getClass().getName();
        }
        Log.add("WYSLANO  " + what + "  <- " + origin());
    }

    private static String item(ItemStack stack) {
        if (stack.isEmpty()) return "-";
        return Registries.ITEM.getId(stack.getItem()).getPath() + "x" + stack.getCount();
    }

    /** Pierwsze ramki stosu spoza gry - wskazuja, ktory mod wyslal pakiet. */
    private static String origin() {
        List<String> frames = StackWalker.getInstance().walk(stream -> {
            List<String> found = new ArrayList<>();
            stream.forEach(f -> {
                String c = f.getClassName();
                if (found.size() >= 3 || c.startsWith("net.minecraft.") || c.startsWith("com.mojang.")
                        || c.startsWith("net.fabricmc.") || c.startsWith("org.spongepowered.")
                        || c.startsWith("java.") || c.startsWith("jdk.") || c.startsWith("io.netty.")
                        || c.startsWith("pl.lg.") || c.startsWith("sun.")) {
                    return;
                }
                found.add(c + "." + f.getMethodName());
            });
            return found;
        });
        return frames.isEmpty() ? "gra" : String.join(" <- ", frames);
    }
}
