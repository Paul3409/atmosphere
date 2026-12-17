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

/** Lightweight top-left weather information panel. */
@EventBusSubscriber(modid = Atmosphere.MOD_ID, value = Dist.CLIENT)
public final class AtmosphereHud {
    private static boolean enabled = true;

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

        String time = formatTime(dayTime);
        String season = AtmosphereClimate.getSeason(dayTime, seasonLength);
        double temperature = AtmosphereClimate.temperatureCelsius(level, pos, dayTime, seasonLength);

        GuiGraphics graphics = event.getGuiGraphics();
        int x = 8;
        int y = 8;
        int width = 174;
        int height = 111;

        graphics.fill(x, y, x + width, y + height, 0xB9101722);
        graphics.fill(x, y, x + width, y + 2, 0xFF79BFE8);
        graphics.fill(x, y + 2, x + 1, y + height, 0xFF405A70);

        graphics.drawString(minecraft.font, "ATMOSPHERE", x + 8, y + 7, 0xFFBFE8FF, false);
        graphics.drawString(minecraft.font, "Zeit: " + time, x + 8, y + 21, 0xFFE7EEF5, false);
        graphics.drawString(minecraft.font, "Jahreszeit: " + season, x + 8, y + 33, 0xFFE7EEF5, false);
        graphics.drawString(minecraft.font, "Wetter: Klar", x + 8, y + 45, 0xFFE7EEF5, false);
        graphics.drawString(minecraft.font,
                String.format(Locale.ROOT, "Temperatur: %.1f °C", temperature),
                x + 8, y + 57, 0xFFFFD18A, false);
        graphics.drawString(minecraft.font,
                String.format(Locale.ROOT, "Gefühlt: %.1f °C", temperature),
                x + 8, y + 69, 0xFFE7EEF5, false);
        graphics.fill(x + 7, y + 83, x + width - 7, y + 84, 0x665F8199);
        graphics.drawString(minecraft.font, "Vorhersage (vorläufig)", x + 8, y + 88, 0xFFBFE8FF, false);
    }

    private static String formatTime(long dayTime) {
        long ticks = Math.floorMod(dayTime, 24_000L);
        int hour = (int) ((ticks / 1_000L + 6L) % 24L);
        int minute = (int) ((ticks % 1_000L) * 60L / 1_000L);
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }
}
