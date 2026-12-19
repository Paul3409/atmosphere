package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.WeatherRadarModel;
import de.paul3409.atmosphere.WeatherState;
import java.util.ArrayDeque;
import java.util.Deque;

/** Recent authoritative weather and radar snapshots received from the integrated server. */
public final class ClientWeatherData {
    private static final int HISTORY_LIMIT = 36;
    private static final Deque<Snapshot> HISTORY = new ArrayDeque<>();
    private static WeatherState latest;
    private static int controlMode = -1;
    private static double dailyMinimum;
    private static double dailyMaximum;

    private record Snapshot(WeatherState state, long sequence, int[] radarEcho) {}

    private ClientWeatherData() {}

    public static void accept(WeatherState state, int mode, double min, double max, long sequence, int[] echo) {
        latest = state;
        controlMode = mode >= -1 && mode <= 4 ? mode : -1;
        dailyMinimum = min;
        dailyMaximum = max;
        int[] safeEcho = new int[WeatherRadarModel.CELL_COUNT];
        if (echo != null) System.arraycopy(echo, 0, safeEcho, 0, Math.min(echo.length, safeEcho.length));
        if (HISTORY.isEmpty() || HISTORY.peekLast().sequence() != sequence) {
            HISTORY.addLast(new Snapshot(state, sequence, safeEcho));
            while (HISTORY.size() > HISTORY_LIMIT) HISTORY.removeFirst();
        } else {
            HISTORY.removeLast();
            HISTORY.addLast(new Snapshot(state, sequence, safeEcho));
        }
    }

    public static WeatherState latest() { return latest; }
    public static int controlMode() { return controlMode; }
    public static double dailyMinimum() { return dailyMinimum; }
    public static double dailyMaximum() { return dailyMaximum; }
    public static int historySize() { return HISTORY.size(); }

    /** Offset 0 is newest; larger offsets move backward in time. */
    public static WeatherState weatherAt(int offset) {
        if (HISTORY.isEmpty()) return latest;
        int target = Math.max(0, Math.min(HISTORY.size() - 1, offset));
        var iterator = HISTORY.descendingIterator();
        for (int i = 0; iterator.hasNext(); i++) {
            Snapshot snapshot = iterator.next();
            if (i == target) return snapshot.state();
        }
        return latest;
    }

    public static int[] radarEchoAt(int offset) {
        if (HISTORY.isEmpty()) return new int[WeatherRadarModel.CELL_COUNT];
        int target = Math.max(0, Math.min(HISTORY.size() - 1, offset));
        var iterator = HISTORY.descendingIterator();
        for (int i = 0; iterator.hasNext(); i++) {
            Snapshot snapshot = iterator.next();
            if (i == target) return snapshot.radarEcho().clone();
        }
        return new int[WeatherRadarModel.CELL_COUNT];
    }

    public static WeatherState previous() { return HISTORY.size() < 2 ? null : weatherAt(1); }

    public static String trend(double current, double previous, String unit) {
        double delta = current - previous;
        if (Math.abs(delta) < 0.05) return "→ stabil";
        return (delta > 0 ? "↑ +" : "↓ ") + String.format(java.util.Locale.ROOT, "%.1f%s", delta, unit);
    }
}
