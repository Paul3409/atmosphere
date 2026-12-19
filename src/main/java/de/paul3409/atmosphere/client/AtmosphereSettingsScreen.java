package de.paul3409.atmosphere.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Settings screen with live controls wired directly to the procedural cloud renderer. */
public final class AtmosphereSettingsScreen extends Screen {
    public AtmosphereSettingsScreen() {
        super(Component.literal("Atmosphere – Einstellungen"));
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        int controlsX = center + 22;
        int rowY = Math.max(38, this.height / 2 - 92);

        addRow(controlsX, rowY, "Wolkenhöhe", "Blöcke",
                AtmosphereClientSettings.getCloudHeightOffset(),
                AtmosphereClientSettings::setCloudHeightOffset, 16, -64, 128);
        addRow(controlsX, rowY + 31, "Wolkensichtweite", "Raster",
                AtmosphereClientSettings.getCloudRenderRadius(),
                AtmosphereClientSettings::setCloudRenderRadius, 1, 1, 8);
        addRow(controlsX, rowY + 62, "Wolkendichte", "%",
                AtmosphereClientSettings.getCloudDensityPercent(),
                AtmosphereClientSettings::setCloudDensityPercent, 25, 25, 200);
        addRow(controlsX, rowY + 93, "Windbewegung", "%",
                AtmosphereClientSettings.getCloudWindPercent(),
                AtmosphereClientSettings::setCloudWindPercent, 25, 0, 200);

        addRow(controlsX, rowY + 124, "Windböen", "%",
                AtmosphereClientSettings.getWindGustPercent(),
                AtmosphereClientSettings::setWindGustPercent, 25, 0, 200);
        addRow(controlsX, rowY + 155, "Windscherung", "%",
                AtmosphereClientSettings.getVerticalWindShearPercent(),
                AtmosphereClientSettings::setVerticalWindShearPercent, 25, 0, 200);

        addRenderableWidget(Button.builder(Component.literal("Fertig"), button -> onClose())
                .bounds(center - 60, rowY + 190, 120, 20).build());
    }

    private void addRow(int controlsX, int y, String label, String unit, int initialValue,
                        java.util.function.IntConsumer setter, int step, int min, int max) {
        Button valueButton = Button.builder(valueText(initialValue, unit), button -> {})
                .bounds(controlsX + 28, y, 92, 20).build();
        addRenderableWidget(Button.builder(Component.literal("−"), button -> {
            int value = Math.max(min, currentValue(label) - step);
            setter.accept(value);
            valueButton.setMessage(valueText(value, unit));
            AtmosphereClientSettings.save();
        }).bounds(controlsX, y, 24, 20).build());
        addRenderableWidget(valueButton);
        addRenderableWidget(Button.builder(Component.literal("+"), button -> {
            int value = Math.min(max, currentValue(label) + step);
            setter.accept(value);
            valueButton.setMessage(valueText(value, unit));
            AtmosphereClientSettings.save();
        }).bounds(controlsX + 124, y, 24, 20).build());
    }

    private int currentValue(String label) {
        return switch (label) {
            case "Wolkenhöhe" -> AtmosphereClientSettings.getCloudHeightOffset();
            case "Wolkensichtweite" -> AtmosphereClientSettings.getCloudRenderRadius();
            case "Wolkendichte" -> AtmosphereClientSettings.getCloudDensityPercent();
            case "Windbewegung" -> AtmosphereClientSettings.getCloudWindPercent();
            case "Windböen" -> AtmosphereClientSettings.getWindGustPercent();
            case "Windscherung" -> AtmosphereClientSettings.getVerticalWindShearPercent();
            default -> 0;
        };
    }

    private static Component valueText(int value, String unit) {
        return Component.literal(value + " " + unit);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = this.width / 2;
        int rowY = Math.max(38, this.height / 2 - 92);
        graphics.drawCenteredString(this.font, this.title, center, 24, 0xFFE7F3FF);
        graphics.drawString(this.font, "Wolkenhöhe", center - 132, rowY + 6, 0xFFE7EEF5);
        graphics.drawString(this.font, "Wolkensichtweite", center - 132, rowY + 37, 0xFFE7EEF5);
        graphics.drawString(this.font, "Wolkendichte", center - 132, rowY + 68, 0xFFE7EEF5);
        graphics.drawString(this.font, "Windbewegung", center - 132, rowY + 99, 0xFFE7EEF5);
        graphics.drawString(this.font, "Windböen", center - 132, rowY + 130, 0xFFE7EEF5);
        graphics.drawString(this.font, "Windscherung", center - 132, rowY + 161, 0xFFE7EEF5);
        graphics.drawCenteredString(this.font,
                "Änderungen wirken sofort und werden lokal gespeichert.",
                center, this.height - 34, 0xFFB8C6D4);
    }

    @Override
    public void onClose() {
        AtmosphereClientSettings.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
