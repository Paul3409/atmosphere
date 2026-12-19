package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.weather.WeatherSimulation;
import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public final class AtmosphereRadarScreen extends Screen {
    private static final int GRID_SIZE = 15;
    private static final int CELL_SIZE = 9;
    private static final int SPACING = 80;

    private final WeatherSnapshot[][] samples = new WeatherSnapshot[GRID_SIZE][GRID_SIZE];
    private long lastSampled = Long.MIN_VALUE;

    public AtmosphereRadarScreen() {
        super(Component.translatable("screen.atmosphere.radar"));
    }

    private void refreshSamples() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;

        long time = minecraft.level.getGameTime();
        if (lastSampled != Long.MIN_VALUE && time - lastSampled < 10) return;

        BlockPos center = minecraft.player.blockPosition();
        int half = GRID_SIZE / 2;
        for (int row = 0; row < GRID_SIZE; row++) {
            for (int column = 0; column < GRID_SIZE; column++) {
                int x = center.getX() + (column - half) * SPACING;
                int z = center.getZ() + (row - half) * SPACING;
                samples[row][column] = WeatherSimulation.sample(
                        minecraft.level, new BlockPos(x, center.getY(), z), time);
            }
        }
        lastSampled = time;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        refreshSamples();

        int centerX = width / 2;
        int centerY = height / 2 - 6;
        int mapSize = GRID_SIZE * CELL_SIZE;
        int left = centerX - mapSize / 2;
        int top = centerY - mapSize / 2;

        graphics.drawCenteredString(font, title, centerX, top - 24, 0xFFFFFFFF);
        graphics.fill(left - 5, top - 5, left + mapSize + 5, top + mapSize + 5, 0xDD091521);

        for (int row = 0; row < GRID_SIZE; row++) {
            for (int column = 0; column < GRID_SIZE; column++) {
                WeatherSnapshot sample = samples[row][column];
                int color = sample == null ? 0xFF1A2B38 : radarColor(sample);
                int x = left + column * CELL_SIZE;
                int y = top + row * CELL_SIZE;
                graphics.fill(x, y, x + CELL_SIZE - 1, y + CELL_SIZE - 1, color);
            }
        }

        int center = GRID_SIZE / 2;
        int cx = left + center * CELL_SIZE;
        int cy = top + center * CELL_SIZE;
        graphics.fill(cx + 2, cy + 2, cx + CELL_SIZE - 3, cy + CELL_SIZE - 3, 0xFFFFFFFF);
        graphics.drawCenteredString(font, "N", centerX, top - 13, 0xFFE6F0F6);
        graphics.drawCenteredString(font, "You are here  •  Each cell ≈ 80 blocks",
                centerX, top + mapSize + 10, 0xFFD1E0E9);
        graphics.drawCenteredString(font, "Rain   Showers   Snow   Storm / Hail",
                centerX, top + mapSize + 24, 0xFF9FB5C3);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private static int radarColor(WeatherSnapshot sample) {
        WeatherType type = sample.weather();
        if (type == WeatherType.SUPERCELL || type == WeatherType.HAIL) return 0xFFE342C6;
        if (type == WeatherType.THUNDERSTORM) return 0xFFE84D3D;
        if (type == WeatherType.SNOW) return 0xFFBCEBFF;
        if (type == WeatherType.SLEET) return 0xFF82D9D5;
        if (type == WeatherType.RAIN || type == WeatherType.SHOWERS) {
            double amount = sample.precipitation();
            if (amount > 0.72) return 0xFF236FE0;
            if (amount > 0.38) return 0xFF318FC9;
            return 0xFF56B6C5;
        }
        if (type == WeatherType.OVERCAST) return 0xFF536879;
        if (type == WeatherType.CLOUDY) return 0xFF354D5E;
        return 0xFF172A36;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
