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
    public static int radarZoom = 2;
    public static int radarOffset = 0;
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
        protected int top() { return Math.max(12, height / 2 - 195); }
        protected int panelWidth() { return right() - left(); }
        protected void shell(GuiGraphics g, String heading, String subtitle, String tab) {
            g.fill(0, 0, width, height, 0xB8071018);
            int l = left(), t = top(), r = right();
            g.fill(l, t, r, Math.min(height - 12, t + 390), PANEL);
            g.fill(l, t, r, t + 3, ACCENT);
            g.fill(l, t + 43, r, t + 44, 0xFF344B59);
            g.drawString(font, "ATMOSPHERE  /  " + tab, l + 15, t + 10, ACCENT, false);
            g.drawString(font, heading, l + 15, t + 23, TEXT, false);
            g.drawString(font, subtitle, l + 15, t + 52, MUTED, false);
        }
        protected void navButtons() {
            int y = Math.min(height - 32, top() + 358), x = left() + 14;
            addRenderableWidget(Button.builder(Component.literal("M · Einstellungen"), b -> openSettings()).bounds(x, y, 112, 20).build());
            addRenderableWidget(Button.builder(Component.literal("H · Wetterlage"), b -> openInfo()).bounds(x + 118, y, 104, 20).build());
            addRenderableWidget(Button.builder(Component.literal("R · Radar"), b -> openRadar()).bounds(x + 228, y, 82, 20).build());
            addRenderableWidget(Button.builder(Component.literal("×"), b -> onClose()).bounds(right() - 34, y, 20, 20).build());
        }
        protected WeatherState weather() { return ClientWeatherData.latest(); }
        protected String directionName(WeatherState.WindDirection d) { return switch (d) {
            case NORTH -> "Nord"; case NORTH_EAST -> "Nordost"; case EAST -> "Ost"; case SOUTH_EAST -> "Südost";
            case SOUTH -> "Süd"; case SOUTH_WEST -> "Südwest"; case WEST -> "West"; case NORTH_WEST -> "Nordwest";
        }; }
        protected String gustName(WeatherState.GustCategory c) { return switch (c) {
            case NORMAL -> "normal"; case STRONG -> "stark"; case STORM_FORCE -> "orkanartige Böen"; case HURRICANE_FORCE -> "Orkanböen";
        }; }
        protected String pressureName(WeatherState.PressureSystem p) { return switch (p) { case HIGH -> "Hochdruck"; case NEUTRAL -> "ausgeglichen"; case LOW -> "Tiefdruck"; }; }
        protected String frontName(WeatherState.FrontType f) { return switch (f) { case NONE -> "keine"; case WARM -> "Warmfront"; case COLD -> "Kaltfront"; case OCCLUDED -> "Okklusion"; }; }
        protected String airMassName(WeatherState.AirMass a) { return switch (a) { case ARCTIC -> "arktisch"; case POLAR -> "polar"; case TEMPERATE -> "gemäßigt"; case SUBTROPICAL -> "subtropisch"; }; }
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
            String shown = ClientWeatherData.controlMode() == mode ? "✓ " + label : label;
            return Button.builder(Component.literal(shown), b ->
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
            g.drawString(font, "WETTERSTEUERUNG", x, y + 82, TEXT, false);
            g.drawString(font, "Aktiv: " + switch (ClientWeatherData.controlMode()) {
                case 0 -> "Klar"; case 1 -> "Bewölkt"; case 2 -> "Regen";
                case 3 -> "Schnee"; case 4 -> "Sturm"; default -> "Natürlich";
            } + " · Übergänge erfolgen schrittweise.", x, y + 95, MUTED, false);
            super.render(g, mx, my, partial);
        }
    }

    private static final class InfoScreen extends AtmosphereScreen {
        InfoScreen() { super("Wetterlage"); }
        @Override protected void init() { navButtons(); }
        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            shell(g, "Aktuelle Wetterlage", "Messwerte aus der Atmosphere-Simulation · Aktualisierung ca. alle 10 s", "H / LIVE");
            WeatherState s = weather();
            WeatherState prev = ClientWeatherData.previous();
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
                if (ClientWeatherData.historySize() > 1 && prev != null) {
                    g.drawString(font, "Trend seit letzter Messung:", x + 2, y + 2, ACCENT, false);
                    g.drawString(font, "Temperatur " + ClientWeatherData.trend(celsius ? s.temperatureCelsius() : s.temperatureCelsius() * 9 / 5 + 32,
                        celsius ? prev.temperatureCelsius() : prev.temperatureCelsius() * 9 / 5 + 32, celsius ? " °C" : " °F")
                        + " · Druck " + ClientWeatherData.trend(s.pressureHpa(), prev.pressureHpa(), " hPa"), x + 2, y + 15, MUTED, false);
                    g.drawString(font, "Wind " + ClientWeatherData.trend(s.windSpeedKmh(), prev.windSpeedKmh(), " km/h")
                        + " · Feuchte " + ClientWeatherData.trend(s.relativeHumidity() * 100, prev.relativeHumidity() * 100, " %"), x + 2, y + 28, MUTED, false);
                } else {
                    g.drawString(font, "Trends erscheinen nach mindestens zwei Messungen.", x + 2, y + 8, MUTED, false);
                }
                y += 42;
                g.drawString(font, "Heute bisher: Tief " + temperature(ClientWeatherData.dailyMinimum())
                    + " · Hoch " + temperature(ClientWeatherData.dailyMaximum()), x + 2, top() + 345, ACCENT, false);
                if (showDetails) {
                    g.drawString(font, "Wind: " + directionName(s.windDirection()) + " · Böen: " + gustName(s.gustCategory()), x + 2, y + 2, MUTED, false);
                    g.drawString(font, "Druck: " + pressureName(s.pressureSystem()) + " · Front: " + frontName(s.frontType()), x + 2, y + 16, MUTED, false);
                    g.drawString(font, "Luftmasse: " + airMassName(s.airMass()) + " · Niederschlagsintensität: " + fmt(s.precipitationIntensity() * 100, " %"), x + 2, y + 30, MUTED, false);
                    g.drawString(font, "Minecraft-Zeit: Tag " + (s.gameTime() / 24000L + 1) + " · " + String.format(Locale.ROOT, "%02d:%02d", (s.gameTime() % 24000L) * 24 / 24000, ((s.gameTime() % 1000L) * 60 / 1000)), x + 2, y + 44, MUTED, false);
                }
            }
            super.render(g, mx, my, partial);
        }
    }

    private static final class RadarScreen extends AtmosphereScreen {
        RadarScreen() { super("Wetterradar"); }
        private String precipitationName(WeatherState.Precipitation p) { return switch (p) { case NONE -> "kein Niederschlag"; case RAIN -> "Regen"; case SNOW -> "Schnee"; case GRAUPEL -> "Graupel"; case HAIL -> "Hagel"; }; }
        @Override protected void init() {
            int bx = left() + 15, by = top() + 76;
            addRenderableWidget(Button.builder(Component.literal("− Zoom"), b -> {
                radarZoom = Math.max(0, radarZoom - 1);
            }).bounds(bx, by, 76, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Zoom " + (radarZoom + 1) + "/3"), b -> {
                radarZoom = (radarZoom + 1) % 3;
                b.setMessage(Component.literal("Zoom " + (radarZoom + 1) + "/3"));
            }).bounds(bx + 82, by, 88, 20).build());
            addRenderableWidget(Button.builder(Component.literal("+ Zoom"), b -> {
                radarZoom = Math.min(2, radarZoom + 1);
            }).bounds(bx + 176, by, 76, 20).build());
            addRenderableWidget(Button.builder(Component.literal("← älter"), b -> {
                radarOffset = Math.min(ClientWeatherData.historySize() - 1, radarOffset + 1);
            }).bounds(bx, by + 27, 86, 20).build());
            addRenderableableTimeButton(bx + 92, by + 27);
            addRenderableWidget(Button.builder(Component.literal("neuer →"), b -> {
                radarOffset = Math.max(0, radarOffset - 1);
            }).bounds(bx + 192, by + 27, 86, 20).build());
            navButtons();
        }
        private void addRenderableableTimeButton(int x, int y) {
            addRenderableWidget(Button.builder(Component.literal("Jetzt"), b -> radarOffset = 0)
                .bounds(x, y, 92, 20).build());
        }
        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            shell(g, "Lokales Wetterradar", "Modelliertes Niederschlagsfeld aus der aktuellen Wetterlage – keine Blockmessung", "R / RADAR");
            radarOffset = Math.max(0, Math.min(radarOffset, Math.max(0, ClientWeatherData.historySize() - 1)));
            WeatherState s = ClientWeatherData.weatherAt(radarOffset);
            int[] radarEcho = ClientWeatherData.radarEchoAt(radarOffset);
            int cx = left() + panelWidth() / 2, cy = top() + 214;
            int radius = Math.min(96, Math.max(48, panelWidth() / 5)) * (radarZoom + 1) / 3;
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
                // Synthetic storm-cell model: a spatialized display of the current global
                // simulation state, not measured block-by-block precipitation.
                int cellSize = 3 + radarZoom * 3;
                double strength = s.precipitationIntensity();
                double cloudCover = s.cloudiness();
                double driftX = s.windDirection().x() * Math.min(2.5, s.windSpeedKmh() / 35.0);
                double driftZ = s.windDirection().z() * Math.min(2.5, s.windSpeedKmh() / 35.0);
                for (int gz = -5; gz <= 5; gz++) for (int gx = -5; gx <= 5; gx++) {
                    double nx = (gx - driftX) / 3.2, nz = (gz - driftZ) / 2.5;
                    double core = Math.exp(-(nx * nx + nz * nz) * 0.72);
                    double coverage = cloudCover * (0.25 + 0.75 * core);
                    double echo = radarEcho[(gz + 5) * 11 + (gx + 5)] / 1000.0;
                    if (coverage < 0.16 && echo < 0.025) continue;
                    int alpha = (int)Math.max(24, Math.min(190, 24 + coverage * 48 + echo * 118));
                    int rgb = s.precipitation() == WeatherState.Precipitation.SNOW ? 0x00A9D9F0
                        : s.precipitation() == WeatherState.Precipitation.NONE ? 0x00658DA5 : 0x003FC49B;
                    if (echo > 0.58) rgb = 0x00E8B45C;
                    g.fill(cx + gx * cellSize - 3, cy + gz * cellSize - 3,
                        cx + gx * cellSize + 3, cy + gz * cellSize + 3, (alpha << 24) | rgb);
                }
                int dx = (int)Math.round(s.windDirection().x() * Math.min(28, s.windSpeedKmh() / 3));
                int dz = (int)Math.round(s.windDirection().z() * Math.min(28, s.windSpeedKmh() / 3));
                g.fill(cx - dx / 2 - 2, cy - dz / 2 - 2, cx - dx / 2 + 3, cy - dz / 2 + 3, 0xFFFFD166);
                g.fill(cx + dx / 2 - 1, cy + dz / 2 - 1, cx + dx / 2 + 2, cy + dz / 2 + 2, 0xFFFFD166);
                if (showRadarLabels) {
                    g.drawString(font, s.pressureSystem() + " · " + s.frontType(), left() + 15, top() + 76, TEXT, false);
                    g.drawString(font, "Wind " + directionName(s.windDirection()) + " / " + Math.round(s.windSpeedKmh()) + " km/h", left() + 15, top() + 302, MUTED, false);
                    g.drawString(font, "Echo: " + precipitationName(s.precipitation()) + " · " + Math.round(s.precipitationIntensity() * 100)
                        + " % · Zeit: " + (radarOffset == 0 ? "aktuell" : "-" + radarOffset * 10 + " s"), left() + 15, top() + 317, MUTED, false);
                    g.drawString(font, "Legende: Regen/Graupel grün · Schnee blau · Starkecho orange", left() + 15, top() + 331, MUTED, false);
                    g.drawString(font, "Reichweite: " + (radarZoom == 0 ? "nah" : radarZoom == 1 ? "mittel" : "weit")
                        + " · Verlauf: " + ClientWeatherData.historySize() + " Messungen", left() + 15, top() + 345, MUTED, false);
                }
            }
            super.render(g, mx, my, partial);
        }
    }
}
