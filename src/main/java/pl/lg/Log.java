package pl.lg;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** Log w pamieci (przezywa rozlaczenia z serwerem) i jego zapis do pliku. */
public final class Log {
    private static final int MAX_LINES = 3000;
    private static final int COPY_LINES = 500;
    private static final int COPY_CHARS = 60000;
    private static final long START = System.nanoTime();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lg_log.txt");
    private static final Deque<String> LINES = new ArrayDeque<>();
    public static int tick;

    private Log() {}

    public static synchronized void add(String text) {
        double seconds = (System.nanoTime() - START) / 1e9;
        LINES.addLast(String.format(Locale.ROOT, "%8.3f T%-6d %s", seconds, tick, text));
        while (LINES.size() > MAX_LINES) LINES.removeFirst();
    }

    /** Naglowek z wersja gry i lista modow - zeby bylo wiadomo, co jest zainstalowane. */
    private static String header() {
        String mods = FabricLoader.getInstance().getAllMods().stream()
                .map(ModContainer::getMetadata)
                .filter(m -> !m.getId().startsWith("fabric-") && !m.getId().equals("java")
                        && !m.getId().equals("mixinextras"))
                .map(m -> m.getId() + " " + m.getVersion().getFriendlyString())
                .sorted()
                .collect(Collectors.joining(", "));
        return "LG Debug log | Minecraft 1.21.4 | mody: " + mods + "\n"
                + "Kolumny: czas[s] tick zdarzenie\n";
    }

    /** Zapisuje caly log do pliku i zwraca ostatnie linie do schowka. */
    public static synchronized String export() {
        List<String> all = new ArrayList<>(LINES);
        try {
            Files.writeString(FILE, header() + String.join("\n", all) + "\n");
        } catch (IOException e) {
            System.err.println("[lg] Nie mozna zapisac " + FILE + ": " + e);
        }
        List<String> tail = all.subList(Math.max(0, all.size() - COPY_LINES), all.size());
        String text = header() + String.join("\n", tail);
        if (text.length() > COPY_CHARS) text = text.substring(text.length() - COPY_CHARS);
        return text;
    }

    public static synchronized int size() {
        return LINES.size();
    }

    public static Path file() {
        return FILE;
    }
}
