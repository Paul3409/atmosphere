package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.weather.WeatherSnapshot;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class AtmosphereHud {
    private AtmosphereHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return;

        AtmosphereStormEffects.renderFlash(graphics,
                minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight());

        if (!AtmosphereClientState.hudVisible) return;
        WeatherSnapshot weather = AtmosphereClientState.current();
        if (weather == null) return;

        int x = 8;
        int y = 8;
        int width = 186;
        int height = 119;
        int accent = weather.weather().isConvective() ? 0xFFFF9A55 : 0xFF78C9F0;

        graphics.fill(x - 4, y - 4, x + width, y + height, 0xB80B1722);
        graphics.fill(x - 4, y - 4, x - 1, y + height, accent);
        graphics.drawString(minecraft.font, "ATMOSPHERE  /  LOCAL WEATHER", x + 4, y, 0xFFE7F4FC, false);
        graphics.drawString(minecraft.font, weather.weather().label(), x + 4, y + 14, accent, false);
        graphics.drawString(minecraft.font, "Clouds: " + weather.cloud().label()
                + "  " + Math.round(weather.cloudCover() * 100) + "%", x + 4, y + 28, 0xFFD4E4ED, false);
        graphics.drawString(minecraft.font, String.format(java.util.Locale.ROOT,
                "%.1f°C   %.0f hPa   RH %.0f%%", weather.temperatureC(),
                weather.pressureHpa(), weather.relativeHumidity() * 100.0),
                x + 4, y + 42, 0xFFD4E4ED, false);
        graphics.drawString(minecraft.font, String.format(java.util.Locale.ROOT,
                "Wind %s %.1f m/s   Precip %.1f mm/h", weather.windDirection(),
                weather.windSpeed(), weather.precipitationMmPerHour()),
                x + 4, y + 56, 0xFFD4E4ED, false);
        String cloudStatus = AtmosphereCloudRenderer.getRenderInvocations() == 0
                ? "Cloud mesh: waiting for render"
                : "Cloud mesh: " + AtmosphereCloudRenderer.getVisibleCellCount() + " triangles";
        graphics.drawString(minecraft.font, cloudStatus, x + 4, y + 73, 0xFF91A9B8, false);
        graphics.drawString(minecraft.font, "H HUD   R Radar   M Settings", x + 4, y + 87, 0xFF91A9B8, false);
        String transition = AtmosphereClientState.transitionPhase();
        if (!transition.isEmpty()) {
            graphics.drawString(minecraft.font, transition, x + 4, y + 101, 0xFFFFC77A, false);
        }
    }
}
