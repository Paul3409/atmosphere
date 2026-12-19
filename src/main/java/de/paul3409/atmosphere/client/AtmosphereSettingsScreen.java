package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.weather.WeatherType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Three-page client settings screen for weather, precipitation and storm effects. */
public final class AtmosphereSettingsScreen extends Screen {
    private int page;

    public AtmosphereSettingsScreen() {
        super(Component.translatable("screen.atmosphere.settings"));
    }

    @Override
    protected void init() {
        clearWidgets();
        int centerX = width / 2;
        int buttonWidth = Math.min(290, width - 24);
        int left = centerX - buttonWidth / 2;
        int itemCount = page == 2 ? 5 : 8;
        int rowSpacing = 19;
        int navigationY = height - 28;
        int maxStart = navigationY - (itemCount - 1) * rowSpacing - 18 - 8;
        int startY = Math.max(32, Math.min(height / 2 - itemCount * 10, maxStart));

        if (page == 0) {
            addButton(left, startY, buttonWidth, weatherLabel(), button -> {
                AtmosphereClientState.cycleManualWeather();
                button.setMessage(weatherLabel());
            });
            addButton(left, startY + rowSpacing, buttonWidth, cloudsLabel(), button -> {
                AtmosphereClientState.toggleCustomClouds();
                button.setMessage(cloudsLabel());
            });
            addButton(left, startY + rowSpacing * 2, buttonWidth, cloudQualityLabel(), button -> {
                AtmosphereClientState.cycleCloudQuality();
                button.setMessage(cloudQualityLabel());
            });
            addButton(left, startY + rowSpacing * 3, buttonWidth, cloudShadingLabel(), button -> {
                AtmosphereClientState.toggleCloudShading();
                button.setMessage(cloudShadingLabel());
            });
            addButton(left, startY + rowSpacing * 4, buttonWidth, lightingLabel(), button -> {
                AtmosphereClientState.cycleAtmosphericLightingQuality();
                button.setMessage(lightingLabel());
            });
            addButton(left, startY + rowSpacing * 5, buttonWidth, cloudDensityLabel(), button -> {
                AtmosphereClientState.cycleCloudDensity();
                button.setMessage(cloudDensityLabel());
            });
            addButton(left, startY + rowSpacing * 6, buttonWidth, cloudSoftnessLabel(), button -> {
                AtmosphereClientState.cycleCloudSoftness();
                button.setMessage(cloudSoftnessLabel());
            });
            addButton(left, startY + rowSpacing * 7, buttonWidth, hudLabel(), button -> {
                AtmosphereClientState.toggleHud();
                button.setMessage(hudLabel());
            });
        } else if (page == 1) {
            addButton(left, startY, buttonWidth, precipitationLabel(), button -> {
                AtmosphereClientState.togglePrecipitation();
                button.setMessage(precipitationLabel());
            });
            addButton(left, startY + rowSpacing, buttonWidth, rainDensityLabel(), button -> {
                AtmosphereClientState.cycleRainDensity();
                button.setMessage(rainDensityLabel());
            });
            addButton(left, startY + rowSpacing * 2, buttonWidth, snowDensityLabel(), button -> {
                AtmosphereClientState.cycleSnowDensity();
                button.setMessage(snowDensityLabel());
            });
            addButton(left, startY + rowSpacing * 3, buttonWidth, sleetDensityLabel(), button -> {
                AtmosphereClientState.cycleSleetDensity();
                button.setMessage(sleetDensityLabel());
            });
            addButton(left, startY + rowSpacing * 4, buttonWidth, hailDensityLabel(), button -> {
                AtmosphereClientState.cycleHailDensity();
                button.setMessage(hailDensityLabel());
            });
            addButton(left, startY + rowSpacing * 5, buttonWidth, particleSizeLabel(), button -> {
                AtmosphereClientState.cycleParticleSize();
                button.setMessage(particleSizeLabel());
            });
            addButton(left, startY + rowSpacing * 6, buttonWidth, curtainsLabel(), button -> {
                AtmosphereClientState.toggleRainCurtains();
                button.setMessage(curtainsLabel());
            });
            addButton(left, startY + rowSpacing * 7, buttonWidth, virgaLabel(), button -> {
                AtmosphereClientState.toggleVirga();
                button.setMessage(virgaLabel());
            });
        } else {
            addButton(left, startY, buttonWidth, lightningFrequencyLabel(), button -> {
                AtmosphereClientState.cycleLightningFrequency();
                button.setMessage(lightningFrequencyLabel());
            });
            addButton(left, startY + rowSpacing, buttonWidth, lightningBrightnessLabel(), button -> {
                AtmosphereClientState.cycleLightningBrightness();
                button.setMessage(lightningBrightnessLabel());
            });
            addButton(left, startY + rowSpacing * 2, buttonWidth, thunderVolumeLabel(), button -> {
                AtmosphereClientState.cycleThunderVolume();
                button.setMessage(thunderVolumeLabel());
            });
            addButton(left, startY + rowSpacing * 3, buttonWidth, stormDarknessLabel(), button -> {
                AtmosphereClientState.cycleStormDarkness();
                button.setMessage(stormDarknessLabel());
            });
            addButton(left, startY + rowSpacing * 4, buttonWidth, transitionSpeedLabel(), button -> {
                AtmosphereClientState.cycleWeatherTransitionSpeed();
                button.setMessage(transitionSpeedLabel());
            });
        }

        addRenderableWidget(Button.builder(Component.literal(
                        page == 0 ? "Precipitation  →" : page == 1 ? "Lightning & Transitions  →" : "←  Weather"),
                button -> {
                    page = page == 2 ? 0 : page + 1;
                    rebuildWidgets();
                }).bounds(centerX - 150, navigationY, 190, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
                .bounds(centerX + 46, navigationY, 104, 20).build());
    }

    private void addButton(int x, int y, int width, Component label,
                           java.util.function.Consumer<Button> action) {
        addRenderableWidget(Button.builder(label, action::accept)
                .bounds(x, y, width, 18).build());
    }

    private static Component weatherLabel() {
        WeatherType weather = AtmosphereClientState.manualWeather();
        return Component.literal("Manual weather: " + (weather == null ? "Automatic" : weather.label()));
    }

    private static Component cloudsLabel() {
        return Component.literal("Atmosphere clouds: "
                + (AtmosphereClientState.customCloudsEnabled ? "On" : "Off")
                + " (vanilla clouds remain off)");
    }

    private static Component cloudQualityLabel() {
        return Component.literal("Cloud detail: " + AtmosphereClientState.cloudQualityLabel());
    }

    private static Component cloudShadingLabel() {
        return Component.literal("Cloud shading: "
                + (AtmosphereClientState.cloudShadingEnabled ? "On" : "Off"));
    }

    private static Component lightingLabel() {
        return Component.literal("Atmospheric lighting: "
                + AtmosphereClientState.atmosphericLightingLabel());
    }

    private static Component cloudDensityLabel() {
        return Component.literal("Cloud density: " + AtmosphereClientState.cloudDensityLabel());
    }

    private static Component cloudSoftnessLabel() {
        return Component.literal("Cloud softness: " + AtmosphereClientState.cloudSoftnessLabel());
    }

    private static Component hudLabel() {
        return Component.literal("Weather HUD: " + (AtmosphereClientState.hudVisible ? "On" : "Off"));
    }

    private static Component precipitationLabel() {
        return Component.literal("Precipitation particles: "
                + (AtmosphereClientState.precipitationEnabled ? "On" : "Off"));
    }

    private static Component density(String label, int value) {
        return Component.literal(label + " density: " + AtmosphereClientState.densityLabel(value));
    }

    private static Component rainDensityLabel() { return density("Rain", AtmosphereClientState.rainDensity); }
    private static Component snowDensityLabel() { return density("Snow", AtmosphereClientState.snowDensity); }
    private static Component sleetDensityLabel() { return density("Sleet", AtmosphereClientState.sleetDensity); }
    private static Component hailDensityLabel() { return density("Hail", AtmosphereClientState.hailDensity); }

    private static Component particleSizeLabel() {
        return Component.literal("Particle size: " + AtmosphereClientState.particleSizeLabel());
    }

    private static Component curtainsLabel() {
        return Component.literal("Distant rain curtains: "
                + (AtmosphereClientState.rainCurtainsEnabled ? "On" : "Off"));
    }

    private static Component virgaLabel() {
        return Component.literal("Virga / evaporation: "
                + (AtmosphereClientState.virgaEnabled ? "On" : "Off"));
    }

    private static Component lightningFrequencyLabel() {
        return Component.literal("Lightning frequency: " + AtmosphereClientState.lightningFrequencyLabel());
    }

    private static Component lightningBrightnessLabel() {
        return Component.literal("Lightning brightness: " + AtmosphereClientState.lightningBrightnessLabel());
    }

    private static Component thunderVolumeLabel() {
        return Component.literal("Thunder volume: "
                + (AtmosphereClientState.thunderVolume == 0 ? "Off"
                : AtmosphereClientState.thunderVolume * 20 + "%"));
    }

    private static Component stormDarknessLabel() {
        return Component.literal("Storm darkness: " + AtmosphereClientState.stormDarknessLabel());
    }

    private static Component transitionSpeedLabel() {
        return Component.literal("Weather transition: "
                + AtmosphereClientState.weatherTransitionSpeedLabel());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        String subtitle = switch (page) {
            case 1 -> "Precipitation and particles";
            case 2 -> "Lightning, storm darkness and weather transitions";
            default -> "Clouds and weather";
        };
        graphics.drawCenteredString(font, subtitle, width / 2, 20, 0xFFB4C7D3);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
