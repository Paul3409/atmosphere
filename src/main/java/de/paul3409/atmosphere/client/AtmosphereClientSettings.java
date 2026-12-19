package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.Atmosphere;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Persistent local rendering settings; these are intentionally client-only. */
public final class AtmosphereClientSettings {
    private static final Path FILE = FMLPaths.CONFIGDIR.get().resolve("atmosphere-client.properties");
    private static int cloudHeightOffset = 0;
    private static int cloudRenderRadius = 4;
    private static int cloudDensityPercent = 100;
    private static int cloudWindPercent = 100;
    private static int windGustPercent = 100;
    private static int verticalWindShearPercent = 100;

    private AtmosphereClientSettings() {}

    public static void load() {
        if (!Files.isRegularFile(FILE)) return;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
            cloudHeightOffset = clamp(parse(properties, "cloudHeightOffset", 0), -64, 128);
            cloudRenderRadius = clamp(parse(properties, "cloudRenderRadius", 4), 1, 8);
            cloudDensityPercent = clamp(parse(properties, "cloudDensityPercent", 100), 25, 200);
            cloudWindPercent = clamp(parse(properties, "cloudWindPercent", 100), 0, 200);
            windGustPercent = clamp(parse(properties, "windGustPercent", 100), 0, 200);
            verticalWindShearPercent = clamp(parse(properties, "verticalWindShearPercent", 100), 0, 200);
        } catch (IOException | NumberFormatException exception) {
            Atmosphere.LOGGER.warn("Could not load Atmosphere client settings from {}", FILE, exception);
        }
    }

    public static void save() {
        Properties properties = new Properties();
        properties.setProperty("cloudHeightOffset", Integer.toString(cloudHeightOffset));
        properties.setProperty("cloudRenderRadius", Integer.toString(cloudRenderRadius));
        properties.setProperty("cloudDensityPercent", Integer.toString(cloudDensityPercent));
        properties.setProperty("cloudWindPercent", Integer.toString(cloudWindPercent));
        properties.setProperty("windGustPercent", Integer.toString(windGustPercent));
        properties.setProperty("verticalWindShearPercent", Integer.toString(verticalWindShearPercent));
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                properties.store(writer, "Atmosphere client rendering settings");
            }
        } catch (IOException exception) {
            Atmosphere.LOGGER.warn("Could not save Atmosphere client settings to {}", FILE, exception);
        }
    }

    private static int parse(Properties properties, String key, int fallback) {
        String value = properties.getProperty(key);
        return value == null ? fallback : Integer.parseInt(value.trim());
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public static int getCloudHeightOffset() { return cloudHeightOffset; }
    public static int getCloudRenderRadius() { return cloudRenderRadius; }
    public static int getCloudDensityPercent() { return cloudDensityPercent; }
    public static int getCloudWindPercent() { return cloudWindPercent; }
    public static int getWindGustPercent() { return windGustPercent; }
    public static int getVerticalWindShearPercent() { return verticalWindShearPercent; }

    public static void setCloudHeightOffset(int value) { cloudHeightOffset = clamp(value, -64, 128); }
    public static void setCloudRenderRadius(int value) { cloudRenderRadius = clamp(value, 1, 8); }
    public static void setCloudDensityPercent(int value) { cloudDensityPercent = clamp(value, 25, 200); }
    public static void setCloudWindPercent(int value) { cloudWindPercent = clamp(value, 0, 200); }
    public static void setWindGustPercent(int value) { windGustPercent = clamp(value, 0, 200); }
    public static void setVerticalWindShearPercent(int value) { verticalWindShearPercent = clamp(value, 0, 200); }
}
