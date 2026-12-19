package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.WeatherState;
import java.util.ArrayDeque;
import java.util.Deque;

/** Recent authoritative snapshots received from the integrated server. */
public final class ClientWeatherData {
    private static final int HISTORY_LIMIT = 36;
    private static final Deque<WeatherState> HISTORY = new ArrayDeque<>();
    private static WeatherState latest;
    private static int controlMode = -1;

    private ClientWeatherData() {}

    public static void accept(WeatherState state, int mode) {
        latest = state;
        controlMode = mode >= -1 && mode <= 4 ? mode : -1;
        if (HISTORY.isEmpty() || HISTORY.peekLast().gameTime() != state.gameTime()) {
            HISTORY.addLast(state);
            while (HISTORY.size() > HISTORY_LIMIT) HISTORY.removeFirst();
        }
    }

    public static WeatherState latest() { return latest; }
    public static int controlMode() { return controlMode; }
    public static WeatherState previous() {
        if (HISTORY.size() < 2) return null;
        var iterator = HISTORY.descendingIterator();
        iterator.next();
        return iterator.next();
    }

    public static String trend(double current, double previous, String unit) {
        double delta = current - previous;
        if (Math.abs(delta) < 0.05) return "→ stabil";
        return (delta > 0 ? "↑ +" : "↓ ") + String.format(java.util.Locale.ROOT, "%.1f%s", delta, unit);
    }
}
