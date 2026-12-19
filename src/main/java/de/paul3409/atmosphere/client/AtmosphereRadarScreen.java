package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherSimulation;
import de.paul3409.atmosphere.weather.WeatherType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Interactive local radar with precipitation, cloud-cover and wind modes. */
public final class AtmosphereRadarScreen extends Screen {
    private static final int GRID_SIZE = 15;
    private static final int CELL_SIZE = 12;
    private static final int[] RANGE_SPACING = {160, 280, 480};
    private final WeatherSnapshot[][] samples = new WeatherSnapshot[GRID_SIZE][GRID_SIZE];

    private long lastSampled = Long.MIN_VALUE;
    private long lastWorldTick = Long.MIN_VALUE;
    private int rangeIndex = 1;
    private RadarMode mode = RadarMode.PRECIPITATION;
    private int selectedRow = GRID_SIZE / 2;
    private int selectedColumn = GRID_SIZE / 2;
    private int mapLeft;
    private int mapTop;

    public AtmosphereRadarScreen() {
        super(Component.translatable("screen.atmosphere.radar"));
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        addRenderableWidget(Button.builder(modeLabel(), button -> {
            mode = RadarMode.values()[(mode.ordinal() + 1) % RadarMode.values().length];
            button.setMessage(modeLabel());
        }).bounds(centerX - 122, 38, 130, 20).build());

        addRenderableWidget(Button.builder(rangeLabel(), button -> {
            rangeIndex = (rangeIndex + 1) % RANGE_SPACING.length;
            lastSampled = Long.MIN_VALUE;
            button.setMessage(rangeLabel());
        }).bounds(centerX + 13, 38, 130, 20).build());
    }

    private void refreshSamples() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;

        long time = minecraft.level.getGameTime();
        if (lastSampled != Long.MIN_VALUE && time - lastSampled < 20) return;

        BlockPos center = minecraft.player.blockPosition();
        int half = GRID_SIZE / 2;
        int spacing = RANGE_SPACING[rangeIndex];
        for (int row = 0; row < GRID_SIZE; row++) {
            for (int column = 0; column < GRID_SIZE; column++) {
                int x = center.getX() + (column - half) * spacing;
                int z = center.getZ() + (row - half) * spacing;
                WeatherSnapshot raw = WeatherSimulation.sample(
                        minecraft.level, new BlockPos(x, center.getY(), z), time);
                samples[row][column] = AtmosphereClientState.applyOverride(raw);
            }
        }
        lastWorldTick = time;
        lastSampled = time;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        refreshSamples();

        int centerX = width / 2;
        int mapSize = GRID_SIZE * CELL_SIZE;
        mapLeft = centerX - mapSize / 2;
        mapTop = Math.max(66, height / 2 - mapSize / 2 - 7);

        graphics.drawCenteredString(font, "Atmosphere Radar", centerX, 15, 0xFFFFFFFF);
        graphics.drawCenteredString(font, mode.description, centerX, 28, 0xFFAFBFCA);
        graphics.fill(mapLeft - 7, mapTop - 7, mapLeft + mapSize + 7, mapTop + mapSize + 7,
                0xE5091722);

        for (int row = 0; row < GRID_SIZE; row++) {
            for (int column = 0; column < GRID_SIZE; column++) {
                WeatherSnapshot sample = samples[row][column];
                int x = mapLeft + column * CELL_SIZE;
                int y = mapTop + row * CELL_SIZE;
                int color = sample == null ? 0xFF142431 : cellColor(sample);
                graphics.fill(x, y, x + CELL_SIZE - 1, y + CELL_SIZE - 1, color);
                if (mode == RadarMode.WIND && sample != null) {
                    drawWindMark(graphics, x, y, sample);
                }
            }
        }

        // Rotating sweep highlights the sampled grid without replacing its data.
        double angle = (System.currentTimeMillis() % 6_000L) / 6_000.0 * Math.PI * 2.0;
        int cx = mapLeft + mapSize / 2;
        int cy = mapTop + mapSize / 2;
        for (int step = 1; step <= 20; step++) {
            double distance = step / 20.0 * mapSize * 0.48;
            int px = cx + (int) Math.round(Math.cos(angle) * distance);
            int py = cy + (int) Math.round(Math.sin(angle) * distance);
            graphics.fill(px - 1, py - 1, px + 2, py + 2, 0x66D9F4FF);
        }

        int selectedX = mapLeft + selectedColumn * CELL_SIZE;
        int selectedY = mapTop + selectedRow * CELL_SIZE;
        graphics.fill(selectedX, selectedY, selectedX + CELL_SIZE, selectedY + 1, 0xFFFFFFFF);
        graphics.fill(selectedX, selectedY + CELL_SIZE - 1, selectedX + CELL_SIZE,
                selectedY + CELL_SIZE, 0xFFFFFFFF);
        graphics.fill(selectedX, selectedY, selectedX + 1, selectedY + CELL_SIZE, 0xFFFFFFFF);
        graphics.fill(selectedX + CELL_SIZE - 1, selectedY, selectedX + CELL_SIZE,
                selectedY + CELL_SIZE, 0xFFFFFFFF);

        graphics.drawCenteredString(font, "N", centerX, mapTop - 12, 0xFFE6F0F6);
        drawLegend(graphics, centerX, mapTop + mapSize + 9);
        drawSelectedReadout(graphics, centerX, mapTop + mapSize + 25);
        graphics.drawCenteredString(font, "Click a cell to inspect  •  ESC to close",
                centerX, height - 14, 0xFF91A9B8);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private int cellColor(WeatherSnapshot sample) {
        return switch (mode) {
            case PRECIPITATION -> precipitationColor(sample);
            case CLOUDS -> cloudColor(sample);
            case WIND -> windColor(sample);
        };
    }

    private static int precipitationColor(WeatherSnapshot sample) {
        WeatherType type = sample.weather();
        double intensity = sample.precipitation();
        if (type == WeatherType.SUPERCELL) return blend(0xFF7028A8, 0xFFFF4C32, intensity);
        if (type == WeatherType.HAIL) return blend(0xFF9C32B5, 0xFFFFA52C, intensity);
        if (type == WeatherType.THUNDERSTORM) return blend(0xFF334D9D, 0xFFFF573D, intensity);
        if (type == WeatherType.SNOW) return blend(0xFF274A6A, 0xFFE8F8FF, intensity);
        if (type == WeatherType.SLEET) return blend(0xFF285B70, 0xFF93E6E0, intensity);
        if (type == WeatherType.RAIN || type == WeatherType.SHOWERS) {
            if (intensity > 0.72) return blend(0xFF1E56C5, 0xFF28C7E4, intensity);
            if (intensity > 0.38) return blend(0xFF174C79, 0xFF2C9BCB, intensity);
            return blend(0xFF152A3A, 0xFF368A9E, intensity);
        }
        if (type == WeatherType.OVERCAST) return 0xFF586875;
        if (type == WeatherType.CLOUDY) return 0xFF354D5E;
        return 0xFF152633;
    }

    private static int cloudColor(WeatherSnapshot sample) {
        int cover = (int) Math.round(Math.max(0.0, Math.min(1.0, sample.cloudCover())) * 180.0);
        int red = 22 + cover / 3;
        int green = 45 + cover / 2;
        int blue = 62 + cover;
        if (sample.weather().isConvective()) {
            red += 24;
            green += 6;
        }
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private static int windColor(WeatherSnapshot sample) {
        double speed = sample.windSpeed();
        if (speed > 19) return 0xFFEF7044;
        if (speed > 13) return 0xFFE6B84D;
        if (speed > 7) return 0xFF54B6C5;
        return 0xFF274B69;
    }

    private static int blend(int first, int second, double amount) {
        double t = Math.max(0.0, Math.min(1.0, amount));
        int r = (int) (((first >> 16) & 255) * (1 - t) + ((second >> 16) & 255) * t);
        int g = (int) (((first >> 8) & 255) * (1 - t) + ((second >> 8) & 255) * t);
        int b = (int) ((first & 255) * (1 - t) + (second & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private void drawWindMark(GuiGraphics graphics, int x, int y, WeatherSnapshot sample) {
        double speed = Math.max(0.001, sample.windSpeed());
        double dx = sample.windX() / speed;
        double dz = sample.windZ() / speed;
        int cx = x + CELL_SIZE / 2;
        int cy = y + CELL_SIZE / 2;
        int ex = cx + (int) Math.round(dx * 4.0);
        int ey = cy + (int) Math.round(dz * 4.0);
        drawLine(graphics, cx, cy, ex, ey, 0xFFDCEBF4);
    }

    private static void drawLine(GuiGraphics graphics, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) steps = 1;
        for (int i = 0; i <= steps; i++) {
            int x = x0 + (x1 - x0) * i / steps;
            int y = y0 + (y1 - y0) * i / steps;
            graphics.fill(x, y, x + 2, y + 2, color);
        }
    }

    private void drawLegend(GuiGraphics graphics, int centerX, int y) {
        String legend = switch (mode) {
            case PRECIPITATION -> "Light rain  →  Heavy rain  →  Storm / Hail";
            case CLOUDS -> "Clear  →  Broken cloud  →  Overcast";
            case WIND -> "Low wind  →  Moderate wind  →  Strong wind";
        };
        graphics.drawCenteredString(font, legend, centerX, y, 0xFFC7D7E2);
    }

    private void drawSelectedReadout(GuiGraphics graphics, int centerX, int y) {
        WeatherSnapshot selected = samples[selectedRow][selectedColumn];
        if (selected == null) return;
        String line = selected.weather().label() + "  •  "
                + selected.cloud().label() + "  •  "
                + String.format(java.util.Locale.ROOT, "%.1f mm/h  •  %.1f m/s",
                selected.precipitationMmPerHour(), selected.windSpeed());
        graphics.drawCenteredString(font, line, centerX, y, 0xFFE6F0F6);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        int size = GRID_SIZE * CELL_SIZE;
        if (mouseX >= mapLeft && mouseX < mapLeft + size
                && mouseY >= mapTop && mouseY < mapTop + size) {
            selectedColumn = Math.max(0, Math.min(GRID_SIZE - 1,
                    (int) ((mouseX - mapLeft) / CELL_SIZE)));
            selectedRow = Math.max(0, Math.min(GRID_SIZE - 1,
                    (int) ((mouseY - mapTop) / CELL_SIZE)));
            return true;
        }
        return false;
    }

    private Component modeLabel() {
        return Component.literal("Layer: " + mode.label);
    }

    private Component rangeLabel() {
        return Component.literal("Range: " + switch (rangeIndex) {
            case 0 -> "Short";
            case 2 -> "Long";
            default -> "Medium";
        });
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private enum RadarMode {
        PRECIPITATION("Precipitation", "Rain, snow, hail and storm intensity"),
        CLOUDS("Cloud cover", "Regional cloud coverage"),
        WIND("Wind", "Wind speed and direction");

        private final String label;
        private final String description;

        RadarMode(String label, String description) {
            this.label = label;
            this.description = description;
        }
    }
}
