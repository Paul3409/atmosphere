package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.weather.WeatherType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class AtmosphereSettingsScreen extends Screen {
    public AtmosphereSettingsScreen() {
        super(Component.translatable("screen.atmosphere.settings"));
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        int startY = height / 2 - 64;

        addRenderableWidget(Button.builder(weatherLabel(), button -> {
            AtmosphereClientState.cycleManualWeather();
            button.setMessage(weatherLabel());
        }).bounds(centerX - 112, startY, 224, 20).build());

        addRenderableWidget(Button.builder(precipitationLabel(), button -> {
            AtmosphereClientState.togglePrecipitation();
            button.setMessage(precipitationLabel());
        }).bounds(centerX - 112, startY + 25, 224, 20).build());

        addRenderableWidget(Button.builder(densityLabel(), button -> {
            AtmosphereClientState.cycleParticleDensity();
            button.setMessage(densityLabel());
        }).bounds(centerX - 112, startY + 50, 224, 20).build());

        addRenderableWidget(Button.builder(hudLabel(), button -> {
            AtmosphereClientState.toggleHud();
            button.setMessage(hudLabel());
        }).bounds(centerX - 112, startY + 75, 224, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(centerX - 112, startY + 107, 224, 20).build());
    }

    private static Component weatherLabel() {
        WeatherType weather = AtmosphereClientState.manualWeather();
        return Component.literal("Manual weather: " + (weather == null ? "Automatic" : weather.label()));
    }

    private static Component precipitationLabel() {
        return Component.literal("Precipitation particles: "
                + (AtmosphereClientState.precipitationEnabled ? "On" : "Off"));
    }

    private static Component densityLabel() {
        return Component.literal("Particle density: " + AtmosphereClientState.densityLabel());
    }

    private static Component hudLabel() {
        return Component.literal("Weather HUD: " + (AtmosphereClientState.hudVisible ? "On" : "Off"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 91, 0xFFFFFF);
        graphics.drawCenteredString(font, "Changes apply to this client session.", width / 2,
                height / 2 + 72, 0xFFB4C7D3);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
