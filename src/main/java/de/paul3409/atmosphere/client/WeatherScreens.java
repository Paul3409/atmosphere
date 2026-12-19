package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.WeatherState;
import de.paul3409.atmosphere.WeatherControlPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** Polished M/H/R weather interfaces. Radar remains an explicitly schematic local visualization. */
public final class WeatherScreens {
    private WeatherScreens() {}

    public static boolean celsius = true;
    public static boolean showRadarLabels = true;
    public static boolean showDetails = true;
    private static final int PANEL = 0xF014202B;
    private static final int PANEL_ALT = 0xFF1D2D3A;
    private static final int TEXT = 0xFFF1F6F8;
    private static final int MUTED = 0xFF9FB8C7;
    private static final int ACCENT = 0xFF61B7D5;
    private static final int GOOD = 0xFF78C6A3;
    private static final int WARN = 0xFFFFC56E;

    public static void openSettings() { if (inWorld()) Minecraft.getInstance().setScreen(new SettingsScreen()); }
    public static void openInfo() { if (inWorld()) Minecraft.getInstance().setScreen(new InfoScreen()); }
    public static void openRadar() { if (inWorld()) Minecraft.getInstance().setScreen(new RadarScreen()); }
    private static boolean inWorld() { return Minecraft.getInstance().level != null; }

    private abstract static class AtmosphereScreen extends Screen {
        protected AtmosphereScreen(String title) { super(Component.literal(title)); }
        protected int left() { return Math.max(12, width / 2 - Math.min(230, (width - 24) / 2)); }
        protected int right() { return Math.min(width - 12, width / 2 + Math.min(230, (width - 24) / 2)); }
        protected int top() { return Math.max(12, height / 2 - 132); }
        protected int panelWidth() { return right() - left(); }
        protected void shell(GuiGraphics g, String heading, String subtitle, String tab) {
            g.fill(0, 0, width, height, 0xB8071018);
            int l = left(), t = top(), r = right();
            g.fill(l, t, r, Math.min(height - 12, t + 264), PANEL);
            g.fill(l, t, r, t + 3, ACCENT);
            g.fill(l, t + 43, r, t + 44, 0xFF344B59);
            g.drawString(font, "ATMOSPHERE  /  " + tab, l + 15, t + 10, ACCENT, false);
            g.drawString(font, heading, l + 15, t + 23, TEXT, false);
            g.drawString(font, subtitle, l + 15, t + 52, MUTED, false);
        }
        protected void navButtons() {
            int y = Math.min(height - 32, top() + 232), x = left() + 14;
            addRenderableWidget(Button.builder(Component.literal("M · Einstellungen"), b -> openSettings()).bounds(x, y, 112, 20).build());
            addRenderableWidget(Button.builder(Component.literal("H · Wetterlage"), b -> openInfo()).bounds(x + 118, y, 104, 20).build());
            addRenderableWidget(Button.builder(Component.literal("R · Radar"), b -> openRadar()).bounds(x + 228, y, 82, 20).build());
            addRenderableWidget(Button.builder(Component.literal("×"), b -> onClose()).bounds(right() - 34, y, 20, 20).build());
        }
        protected WeatherState weather() { return ClientWeatherData.latest(); }
        protected String fmt(double v, String unit) { return String.format(Locale.GERMANY, "%.1f%s", v, unit); }
        protected String temperature(double c) { return fmt(celsius ? c : c * 9 / 5 + 32, celsius ? " °C" : " °F"); }
        protected void metric(GuiGraphics g, int x, int y, int w, String label, String value, int color) {
            g.fill(x, y, x + w, y + 34, PANEL_ALT);
            g.drawString(font, label, x + 8, y + 5, MUTED, false);
            g.drawString(font, value, x + 8, y + 18, color, false);
        }
        protected void noData(GuiGraphics g, int x, int y) {
            g.drawString(font, "Warte auf Wetterdaten des lokalen Weltenservers …", x, y, WARN, false);
        }
    }

    private static final class SettingsScreen extends AtmosphereScreen {
        SettingsScreen() { super("Einstellungen"); }
        @Override protected void init() {
            int x = left() + 15, y = top() + 78, w = panelWidth() - 30;
            addRenderableWidget(Button.builder(Component.literal("Temperatureinheit: " + (celsius ? "Celsius (°C)" : "Fahrenheit (°F)")),
                b -> { celsius = !celsius; b.setMessage(Component.literal("Temperatureinheit: " + (celsius ? "Celsius (°C)" : "Fahrenheit (°F)"))); })
                .bounds(x, y, w, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Radar-Beschriftungen: " + onOff(showRadarLabels)),
                b -> { showRadarLabels = !showRadarLabels; b.setMessage(Component.literal("Radar-Beschriftungen: " + onOff(showRadarLabels))); })
                .bounds(x, y + 27, w, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Erweiterte Messwerte: " + onOff(showDetails)),
                b -> { showDetails = !showDetails; b.setMessage(Component.literal("Erweiterte Messwerte: " + onOff(showDetails))); })
                .bounds(x, y + 54, w, 20).build());

            int gap = 4, cell = (w - gap * 2) / 3;
            addRenderableWidget(weatherButton("Klar", 0, x, y + 81, cell));
            addRenderableWidget(weatherButton("Bewölkt", 1, x + cell + gap, y + 81, cell));
            addRenderableWidget(weatherButton("Regen", 2, x + (cell + gap) * 2, y + 81, cell));
            addRenderableWidget(weatherButton("Schnee", 3, x, y + 107, cell));
            addRenderableWidget(weatherButton("Sturm", 4, x + cell + gap, y + 107, cell));
            addRenderableWidget(weatherButton("Natürlich", -1, x + (cell + gap) * 2, y + 107, cell));
            navButtons();
        }
        private Button weatherButton(String label, int mode, int x, int y, int width) {
            return Button.builder(Component.literal(label), b ->
                PacketDistributor.sendToServer(new WeatherControlPayload(mode)))
                .bounds(x, y, width, 20).build();
        }
        private String onOff(boolean v) { return v ? "Ein" : "Aus"; }
        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            shell(g, "Anzeige & Oberfläche", "Persönliche Darstellung der lokalen Einzelspielerwelt", "M / SETTINGS");
            int x = left() + 16, y = top() + 115;
            g.drawString(font, "Temperatur", x, y, TEXT, false);
            g.drawString(font, "Alle Temperaturwerte in H und R folgen dieser Einheit.", x, y + 13, MUTED, false);
            g.drawString(font, "Radar", x, y + 41, TEXT, false);
            g.drawString(font, "Beschriftungen und Messwertdetails lassen sich getrennt schalten.", x, y + 54, MUTED, false);
            g.drawString(font, "Wettersteuerung", x, y + 82, TEXT, false);
            g.drawString(font, "Klar, bewölkt, Regen, Schnee oder Sturm: Die Umstellung", x, y + 95, MUTED, false);
            g.drawString(font, "erfolgt serverseitig und schrittweise. Natürlich = Simulation.", x, y + 108, MUTED, false);
            super.render(g, mx, my, partial);
        }
    }

    private static final class InfoScreen extends AtmosphereScreen {
        InfoScreen() { super("Wetterlage"); }
        @Override protected void init() { navButtons(); }
        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            shell(g, "Aktuelle Wetterlage", "Messwerte aus der Atmosphere-Simulation · Aktualisierung ca. alle 10 s", "H / LIVE");
            WeatherState s = weather();
            int x = left() + 15, y = top() + 76, gap = 8, w = (panelWidth() - 38) / 2;
            if (s == null) noData(g, x, y);
            else {
                metric(g, x, y, w, "TEMPERATUR", temperature(s.temperatureCelsius()), TEXT);
                metric(g, x + w + gap, y, w, "GEFÜHLT", temperature(s.feelsLikeCelsius()), TEXT);
                y += 42;
                metric(g, x, y, w, "LUFTDRUCK", fmt(s.pressureHpa(), " hPa"), TEXT);
                metric(g, x + w + gap, y, w, "FEUCHTE", fmt(s.relativeHumidity() * 100, " %"), TEXT);
                y += 42;
                metric(g, x, y, w, "BEWÖLKUNG", fmt(s.cloudiness() * 100, " %"), TEXT);
                metric(g, x + w + gap, y, w, "NIEDERSCHLAG", s.precipitation().toString(), s.precipitation() == WeatherState.Precipitation.NONE ? GOOD : WARN);
                y += 42;
                metric(g, x, y, w, "WIND", fmt(s.windSpeedKmh(), " km/h"), TEXT);
                metric(g, x + w + gap, y, w, "BÖEN", fmt(s.windGustKmh(), " km/h"), s.windGustKmh() >= 90 ? WARN : TEXT);
                y += 42;
                if (showDetails) {
                    g.drawString(font, "Windrichtung: " + s.windDirection() + "     Böenstufe: " + s.gustCategory(), x + 2, y + 2, MUTED, false);
                    g.drawString(font, "Drucksystem: " + s.pressureSystem() + "     Front: " + s.frontType(), x + 2, y + 16, MUTED, false);
                    g.drawString(font, "Luftmasse: " + s.airMass() + "     Intensität: " + fmt(s.precipitationIntensity() * 100, " %"), x + 2, y + 30, MUTED, false);
                }
            }
            super.render(g, mx, my, partial);
        }
    }

    private static final class RadarScreen extends AtmosphereScreen {
        RadarScreen() { super("Wetterradar"); }
        @Override protected void init() { navButtons(); }
        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            shell(g, "Lokales Wetterradar", "Schematische Visualisierung der simulierten Wetterlage – kein Echtzeit-Blockradar", "R / RADAR");
            WeatherState s = weather();
            int cx = left() + panelWidth() / 2, cy = top() + 151;
            int radius = Math.min(76, Math.max(42, panelWidth() / 5));
            // Coordinate grid and range rings.
            for (int i = 1; i <= 4; i++) {
                int r = radius * i / 4;
                g.fill(cx - r, cy - 1, cx + r, cy + 1, 0xFF345260);
                g.fill(cx - 1, cy - r, cx + 1, cy + r, 0xFF345260);
                g.fill(cx - r, cy - r, cx - r + 1, cy + r, 0xFF345260);
                g.fill(cx + r - 1, cy - r, cx + r, cy + r, 0xFF345260);
            }
            g.fill(cx - 1, cy - radius - 7, cx + 1, cy + radius + 7, 0xFF294653);
            g.fill(cx - radius - 7, cy - 1, cx + radius + 7, cy + 1, 0xFF294653);
            g.drawString(font, "N", cx - 3, cy - radius - 17, MUTED, false);
            g.drawString(font, "S", cx - 3, cy + radius + 8, MUTED, false);
            if (s == null) noData(g, left() + 16, top() + 77);
            else {
                int cloud = (int)(12 + Math.max(0, Math.min(1, s.cloudiness())) * 42);
                int precip = s.precipitation() == WeatherState.Precipitation.NONE ? 0x665F9BB8 : 0xAA56B6A8;
                // Soft-edged pixel cells make intensity and cloud cover visible without claiming geographic precision.
                for (int ring = 3; ring >= 0; ring--) {
                    int r = cloud * (ring + 1) / 4;
                    int alpha = Math.max(35, 115 - ring * 18);
                    int color = (alpha << 24) | (precip & 0x00FFFFFF);
                    g.fill(cx + 18 - r, cy - 24 - r / 2, cx + 18 + r, cy - 24 + r / 2, color);
                }
                int dx = (int)Math.round(s.windDirection().x() * Math.min(28, s.windSpeedKmh() / 3));
                int dz = (int)Math.round(s.windDirection().z() * Math.min(28, s.windSpeedKmh() / 3));
                g.fill(cx - dx / 2 - 2, cy - dz / 2 - 2, cx - dx / 2 + 3, cy - dz / 2 + 3, 0xFFFFD166);
                g.fill(cx + dx / 2 - 1, cy + dz / 2 - 1, cx + dx / 2 + 2, cy + dz / 2 + 2, 0xFFFFD166);
                if (showRadarLabels) {
                    g.drawString(font, s.pressureSystem() + " · " + s.frontType(), left() + 15, top() + 76, TEXT, false);
                    g.drawString(font, "Wind " + s.windDirection() + " / " + Math.round(s.windSpeedKmh()) + " km/h", left() + 15, top() + 205, MUTED, false);
                    g.drawString(font, "Niederschlag " + s.precipitation() + " · " + Math.round(s.precipitationIntensity() * 100) + " %", left() + 15, top() + 217, MUTED, false);
                }
            }
            super.render(g, mx, my, partial);
        }
    }
}
