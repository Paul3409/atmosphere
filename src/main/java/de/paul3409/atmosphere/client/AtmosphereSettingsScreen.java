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
        int startY = height / 2 - 88;

        addRenderableWidget(Button.builder(weatherLabel(), button -> {
            AtmosphereClientState.cycleManualWeather();
            button.setMessage(weatherLabel());
        }).bounds(centerX - 115, startY, 230, 20).build());

        addRenderableWidget(Button.builder(cloudsLabel(), button -> {
            AtmosphereClientState.toggleCustomClouds();
            button.setMessage(cloudsLabel());
        }).bounds(centerX - 115, startY + 23, 230, 20).build());

        addRenderableWidget(Button.builder(cloudQualityLabel(), button -> {
            AtmosphereClientState.cycleCloudQuality();
            button.setMessage(cloudQualityLabel());
        }).bounds(centerX - 115, startY + 46, 230, 20).build());

        addRenderableWidget(Button.builder(precipitationLabel(), button -> {
            AtmosphereClientState.togglePrecipitation();
            button.setMessage(precipitationLabel());
        }).bounds(centerX - 115, startY + 69, 230, 20).build());

        addRenderableWidget(Button.builder(particleDensityLabel(), button -> {
            AtmosphereClientState.cycleParticleDensity();
            button.setMessage(particleDensityLabel());
        }).bounds(centerX - 115, startY + 92, 230, 20).build());

        addRenderableWidget(Button.builder(hudLabel(), button -> {
            AtmosphereClientState.toggleHud();
            button.setMessage(hudLabel());
        }).bounds(centerX - 115, startY + 115, 230, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(centerX - 115, startY + 147, 230, 20).build());
    }

    private static Component weatherLabel() {
        WeatherType weather = AtmosphereClientState.manualWeather();
        return Component.literal("Manual weather: " + (weather == null ? "Automatic" : weather.label()));
    }

    private static Component cloudsLabel() {
        return Component.literal("Atmosphere clouds: "
                + (AtmosphereClientState.customCloudsEnabled ? "On" : "Off")
                + " (vanilla clouds stay disabled)");
    }

    private static Component cloudQualityLabel() {
        return Component.literal("Cloud detail: " + AtmosphereClientState.cloudQualityLabel());
    }

    private static Component precipitationLabel() {
        return Component.literal("Precipitation particles: "
                + (AtmosphereClientState.precipitationEnabled ? "On" : "Off"));
    }

    private static Component particleDensityLabel() {
        return Component.literal("Particle density: " + AtmosphereClientState.densityLabel());
    }

    private static Component hudLabel() {
        return Component.literal("Weather HUD: " + (AtmosphereClientState.hudVisible ? "On" : "Off"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 112, 0xFFFFFF);
        graphics.drawCenteredString(font, "Custom clouds replace vanilla clouds in the Overworld.",
                width / 2, height / 2 + 83, 0xFFB4C7D3);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
