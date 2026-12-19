package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.WeatherState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** M: settings, H: live weather information, R: compact synoptic radar. */
public final class WeatherScreens {
    private WeatherScreens() {}

    public static boolean celsius = true;
    public static boolean showRadarLabels = true;

    public static void openSettings() { net.minecraft.client.Minecraft.getInstance().setScreen(new SettingsScreen()); }
    public static void openInfo() { net.minecraft.client.Minecraft.getInstance().setScreen(new InfoScreen()); }
    public static void openRadar() { net.minecraft.client.Minecraft.getInstance().setScreen(new RadarScreen()); }

    private abstract static class AtmosphereScreen extends Screen {
        protected AtmosphereScreen(String title) { super(Component.literal(title)); }
        protected void panel(GuiGraphics g, String heading, String subtitle) {
            int left = width / 2 - 170, top = height / 2 - 112;
            g.fill(0, 0, width, height, 0x99050910);
            g.fill(left, top, left + 340, top + 224, 0xF014202B);
            g.fill(left, top, left + 340, top + 2, 0xFF61B7D5);
            g.drawString(font, heading, left + 16, top + 13, 0xFFFFFFFF, false);
            g.drawString(font, subtitle, left + 16, top + 29, 0xFF9FB8C7, false);
        }
        protected void closeButton() {
            addRenderableWidget(Button.builder(Component.literal("Schließen"), b -> onClose())
                .bounds(width / 2 - 50, height / 2 + 83, 100, 20).build());
        }
        protected WeatherState weather() { return ClientWeatherData.latest(); }
        protected String value(double v, String unit) { return String.format(java.util.Locale.ROOT, "%.1f%s", v, unit); }
    }

    private static final class SettingsScreen extends AtmosphereScreen {
        SettingsScreen() { super("Atmosphere – Einstellungen"); }
        @Override protected void init() {
            int x = width / 2 - 145, y = height / 2 - 65;
            addRenderableWidget(Button.builder(Component.literal("Temperatureinheit: " + (celsius ? "°C" : "°F")),
                b -> { celsius = !celsius; b.setMessage(Component.literal("Temperatureinheit: " + (celsius ? "°C" : "°F"))); })
                .bounds(x, y, 290, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Radar-Beschriftungen: " + (showRadarLabels ? "Ein" : "Aus")),
                b -> { showRadarLabels = !showRadarLabels; b.setMessage(Component.literal("Radar-Beschriftungen: " + (showRadarLabels ? "Ein" : "Aus"))); })
                .bounds(x, y + 27, 290, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Wetterinformationen öffnen"), b -> openInfo())
                .bounds(x, y + 54, 140, 20).build());
            addRenderableWidget(Button.builder(Component.literal("Wetterradar öffnen"), b -> openRadar())
                .bounds(x + 150, y + 54, 140, 20).build());
            closeButton();
        }
        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            renderBackground(g, mx, my, partial);
            panel(g, "Einstellungen", "Anzeigeoptionen für die lokale Einzelspielerwelt");
            g.drawString(font, "Die Wettersteuerung wird in einem späteren Ausbau ergänzt.", width / 2 - 145, height / 2 + 17, 0xFFD4E0E8, false);
            g.drawString(font, "Alle Wetterdaten stammen aus der Simulation der Welt.", width / 2 - 145, height / 2 + 31, 0xFF9FB8C7, false);
            super.render(g, mx, my, partial);
        }
    }

    private static final class InfoScreen extends AtmosphereScreen {
        InfoScreen() { super("Atmosphere – Wetterlage"); }
        @Override protected void init() { closeButton(); }
        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            renderBackground(g, mx, my, partial);
            panel(g, "Aktuelle Wetterlage", "Live-Daten der Atmosphere-Simulation");
            WeatherState s = weather();
            int x = width / 2 - 150, y = height / 2 - 62, line = 15;
            if (s == null) {
                g.drawString(font, "Warte auf die erste Wetteraktualisierung …", x, y, 0xFFFFD27A, false);
            } else {
                row(g, x, y, "Temperatur", value(celsius ? s.temperatureCelsius() : s.temperatureCelsius() * 9 / 5 + 32, celsius ? " °C" : " °F")); y += line;
                row(g, x, y, "Gefühlt", value(celsius ? s.feelsLikeCelsius() : s.feelsLikeCelsius() * 9 / 5 + 32, celsius ? " °C" : " °F")); y += line;
                row(g, x, y, "Luftdruck", value(s.pressureHpa(), " hPa")); y += line;
                row(g, x, y, "Luftfeuchtigkeit", value(s.relativeHumidity() * 100, " %")); y += line;
                row(g, x, y, "Bewölkung", value(s.cloudiness() * 100, " %")); y += line;
                row(g, x, y, "Wind", value(s.windSpeedKmh(), " km/h") + " " + s.windDirection()); y += line;
                row(g, x, y, "Böen", value(s.windGustKmh(), " km/h") + " (" + s.gustCategory() + ")"); y += line;
                row(g, x, y, "Luftmasse", s.airMass().toString()); y += line;
                row(g, x, y, "Drucksystem / Front", s.pressureSystem() + " / " + s.frontType()); y += line;
                row(g, x, y, "Niederschlag", s.precipitation() + " · " + value(s.precipitationIntensity() * 100, " %"));
            }
            super.render(g, mx, my, partial);
        }
        private void row(GuiGraphics g, int x, int y, String label, String val) {
            g.drawString(font, label, x, y, 0xFF9FB8C7, false);
            g.drawString(font, val, x + 150, y, 0xFFFFFFFF, false);
        }
    }

    private static final class RadarScreen extends AtmosphereScreen {
        RadarScreen() { super("Atmosphere – Wetterradar"); }
        @Override protected void init() { closeButton(); }
        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            renderBackground(g, mx, my, partial);
            panel(g, "Synoptisches Wetterradar", "Schematische regionale Lage – kein Block-genaues Niederschlagsradar");
            int cx = width / 2, cy = height / 2 + 2, radius = 72;
            for (int r = radius; r > 0; r -= 18) {
                int color = r == radius ? 0xFF477386 : 0xFF294653;
                g.fill(cx - r, cy - 1, cx + r, cy + 1, color);
                g.fill(cx - 1, cy - r, cx + 1, cy + r, color);
            }
            g.fill(cx - 2, cy - 2, cx + 3, cy + 3, 0xFFFFD166);
            WeatherState s = weather();
            if (s != null) {
                int cloudRadius = (int)(12 + s.cloudiness() * 48);
                g.fill(cx + 18 - cloudRadius / 2, cy - 30 - cloudRadius / 2,
                    cx + 18 + cloudRadius / 2, cy - 30 + cloudRadius / 2,
                    s.precipitation() == WeatherState.Precipitation.NONE ? 0x554F91B8 : 0xAA56B6A8);
                if (showRadarLabels) {
                    g.drawString(font, s.pressureSystem().toString(), cx - 160, height / 2 - 73, 0xFFE7F2F7, false);
                    g.drawString(font, "Wind: " + s.windDirection() + " · " + Math.round(s.windSpeedKmh()) + " km/h",
                        cx - 160, height / 2 + 64, 0xFFE7F2F7, false);
                    g.drawString(font, "Niederschlag: " + s.precipitation(), cx + 58, height / 2 - 73, 0xFFE7F2F7, false);
                }
            } else {
                g.drawString(font, "Warte auf Wetterdaten …", cx - 55, cy + 82, 0xFFFFD27A, false);
            }
            super.render(g, mx, my, partial);
        }
    }
}
