package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import de.paul3409.atmosphere.core.AtmosphereClimate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import java.util.Locale;

/** Compact split HUD: current conditions at left, outlook at right. */
@EventBusSubscriber(modid = Atmosphere.MOD_ID, value = Dist.CLIENT)
public final class AtmosphereHud {
    private static boolean enabled = true;
    private static final float HUD_SCALE = 0.78F;
    private static final int[] FORECAST_HOURS = {8, 14, 19, 2};
    private static final String[] FORECAST_LABELS = {"Morgen", "Mittag", "Abend", "Nacht"};

    private AtmosphereHud() {
    }

    public static void toggle() {
        enabled = !enabled;
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        if (!enabled) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.screen != null) return;

        Level level = minecraft.level;
        BlockPos pos = minecraft.player.blockPosition();
        long dayTime = level.getDayTime();
        int seasonLength = 30;
        double temperature = AtmosphereClimate.temperatureCelsius(level, pos, dayTime, seasonLength);
        String time = formatTime(dayTime);
        String season = AtmosphereClimate.getSeason(dayTime, seasonLength);

        GuiGraphics graphics = event.getGuiGraphics();
        graphics.pose().pushPose();
        graphics.pose().scale(HUD_SCALE, HUD_SCALE, 1.0F);

        int guiWidth = (int) (minecraft.getWindow().getGuiScaledWidth() / HUD_SCALE);
        int leftX = 8;
        int topY = 8;
        int leftWidth = 154;
        int leftHeight = 91;
        drawPanel(graphics, leftX, topY, leftWidth, leftHeight);
        graphics.drawString(minecraft.font, "ATMOSPHERE", leftX + 8, topY + 7, 0xFFBFE8FF, false);
        graphics.drawString(minecraft.font, "Zeit: " + time, leftX + 8, topY + 22, 0xFFE7EEF5, false);
        graphics.drawString(minecraft.font, "Jahreszeit: " + season, leftX + 8, topY + 35, 0xFFE7EEF5, false);
        graphics.drawString(minecraft.font, "Wetter: Klar", leftX + 8, topY + 48, 0xFFE7EEF5, false);
        graphics.drawString(minecraft.font,
                String.format(Locale.ROOT, "Temperatur: %.1f °C", temperature),
                leftX + 8, topY + 61, 0xFFFFD18A, false);
        graphics.drawString(minecraft.font,
                String.format(Locale.ROOT, "Gefühlt: %.1f °C", temperature),
                leftX + 8, topY + 74, 0xFFE7EEF5, false);

        int rightWidth = 170;
        int rightHeight = 78;
        int rightX = Math.max(leftX + leftWidth + 12, guiWidth - rightWidth - 8);
        drawPanel(graphics, rightX, topY, rightWidth, rightHeight);
        graphics.drawString(minecraft.font, "WETTERVORHERSAGE", rightX + 8, topY + 7, 0xFFBFE8FF, false);

        for (int i = 0; i < FORECAST_HOURS.length; i++) {
            long forecastTime = nextOccurrenceOfHour(dayTime, FORECAST_HOURS[i]);
            double forecastTemperature = AtmosphereClimate.temperatureCelsius(
                    level, pos, forecastTime, seasonLength);
            String line = String.format(Locale.ROOT, "%-7s Klar %5.1f °C",
                    FORECAST_LABELS[i], forecastTemperature);
            graphics.drawString(minecraft.font, line, rightX + 8, topY + 23 + i * 12, 0xFFE7EEF5, false);
        }

        graphics.pose().popPose();
    }

    private static void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xB9101722);
        graphics.fill(x, y, x + width, y + 2, 0xFF79BFE8);
        graphics.fill(x, y + 2, x + 1, y + height, 0xFF405A70);
    }

    private static long nextOccurrenceOfHour(long currentDayTime, int hour) {
        long dayStart = currentDayTime - Math.floorMod(currentDayTime, 24_000L);
        long target = dayStart + Math.floorMod(hour - 6, 24) * 1_000L;
        return target < currentDayTime ? target + 24_000L : target;
    }

    private static String formatTime(long dayTime) {
        long ticks = Math.floorMod(dayTime, 24_000L);
        int hour = (int) ((ticks / 1_000L + 6L) % 24L);
        int minute = (int) ((ticks % 1_000L) * 60L / 1_000L);
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }
}
