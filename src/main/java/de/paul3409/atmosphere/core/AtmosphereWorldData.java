package de.paul3409.atmosphere.core;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/**
 * Persistent world-wide Atmosphere state. Pressure systems are stored in
 * world coordinates and continue moving even when their chunks are unloaded.
 */
public final class AtmosphereWorldData extends SavedData {
    public static final String DATA_NAME = "atmosphere_world";
    public static final int DEFAULT_SEASON_LENGTH_DAYS = 30;
    private static final int PRESSURE_UPDATE_INTERVAL = 200;
    private static final SavedData.Factory<AtmosphereWorldData> FACTORY =
            new SavedData.Factory<>(AtmosphereWorldData::new, AtmosphereWorldData::load, null);

    private long simulationTicks;
    private int seasonLengthDays = DEFAULT_SEASON_LENGTH_DAYS;
    private String weatherState = "CLEAR";
    private final List<PressureSystem> pressureSystems = new ArrayList<>();

    public static AtmosphereWorldData get(ServerLevel level) {
        AtmosphereWorldData data = level.getServer().overworld().getDataStorage()
                .computeIfAbsent(FACTORY, DATA_NAME);
        if (data.pressureSystems.isEmpty()) {
            data.initializePressureSystems(level.getSeed());
            data.setDirty();
        }
        return data;
    }

    public static AtmosphereWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        AtmosphereWorldData data = new AtmosphereWorldData();
        data.simulationTicks = Math.max(0L, tag.getLong("simulationTicks"));
        data.seasonLengthDays = Math.max(1, tag.getInt("seasonLengthDays"));
        String savedWeather = tag.getString("weatherState");
        data.weatherState = savedWeather.isBlank() ? "CLEAR" : savedWeather;

        ListTag systems = tag.getList("pressureSystems", Tag.TAG_COMPOUND);
        for (int i = 0; i < systems.size(); i++) {
            data.pressureSystems.add(PressureSystem.load(systems.getCompound(i)));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("simulationTicks", simulationTicks);
        tag.putInt("seasonLengthDays", seasonLengthDays);
        tag.putString("weatherState", weatherState);
        ListTag systems = new ListTag();
        for (PressureSystem system : pressureSystems) systems.add(system.save());
        tag.put("pressureSystems", systems);
        return tag;
    }

    /** Advance only while the world is open. */
    public void tick() {
        simulationTicks++;
        if (simulationTicks % PRESSURE_UPDATE_INTERVAL == 0L) {
            for (PressureSystem system : pressureSystems) system.advance(PRESSURE_UPDATE_INTERVAL);
            setDirty();
        }
        if (simulationTicks % 20L == 0L) setDirty();
    }

    private void initializePressureSystems(long seed) {
        RandomSource random = RandomSource.create(seed ^ 0x41544D4F53504845L);
        for (int i = 0; i < 6; i++) {
            double x = (random.nextDouble() - 0.5) * 18_000.0;
            double z = (random.nextDouble() - 0.5) * 18_000.0;
            boolean high = (i % 2 == 0);
            double pressure = high ? 1018.0 + random.nextDouble() * 8.0
                    : 984.0 + random.nextDouble() * 12.0;
            double angle = random.nextDouble() * Math.PI * 2.0;
            double speed = 0.12 + random.nextDouble() * 0.20;
            pressureSystems.add(new PressureSystem(x, z, pressure,
                    3_000.0 + random.nextDouble() * 3_000.0,
                    Math.cos(angle) * speed, Math.sin(angle) * speed));
        }
    }

    /** Sea-level pressure estimate in hPa at a world position. */
    public double pressureAt(double x, double z) {
        double pressure = 1013.25;
        for (PressureSystem system : pressureSystems) {
            double dx = x - system.x;
            double dz = z - system.z;
            double distanceSquared = dx * dx + dz * dz;
            double radiusSquared = system.radius * system.radius;
            pressure += (system.pressure - 1013.25)
                    * Math.exp(-distanceSquared / (2.0 * radiusSquared));
        }
        return Math.max(950.0, Math.min(1050.0, pressure));
    }

    /** Approximate horizontal wind vector derived from the pressure gradient. */
    public WindVector windAt(double x, double z) {
        final double sampleDistance = 96.0;
        double gradientX = (pressureAt(x + sampleDistance, z)
                - pressureAt(x - sampleDistance, z)) / (2.0 * sampleDistance);
        double gradientZ = (pressureAt(x, z + sampleDistance)
                - pressureAt(x, z - sampleDistance)) / (2.0 * sampleDistance);

        // Northern-hemisphere approximation: flow is mostly along isobars,
        // with a smaller component toward lower pressure.
        double east = -gradientZ * 5_000.0 - gradientX * 1_300.0;
        double south = gradientX * 5_000.0 - gradientZ * 1_300.0;
        double magnitude = Math.sqrt(east * east + south * south);
        if (magnitude > 1.0) {
            east /= magnitude;
            south /= magnitude;
        }
        double speed = Math.min(35.0, Math.sqrt(Math.abs(gradientX) + Math.abs(gradientZ)) * 95.0);
        return new WindVector(east * speed, south * speed);
    }

    public long getSimulationTicks() { return simulationTicks; }
    public int getSeasonLengthDays() { return seasonLengthDays; }
    public String getWeatherState() { return weatherState; }
    public int getPressureSystemCount() { return pressureSystems.size(); }

    public record WindVector(double x, double z) {
        public double speed() { return Math.sqrt(x * x + z * z); }
    }

    private static final class PressureSystem {
        private double x;
        private double z;
        private final double pressure;
        private final double radius;
        private final double driftX;
        private final double driftZ;

        private PressureSystem(double x, double z, double pressure, double radius,
                               double driftX, double driftZ) {
            this.x = x;
            this.z = z;
            this.pressure = pressure;
            this.radius = radius;
            this.driftX = driftX;
            this.driftZ = driftZ;
        }

        private void advance(int ticks) {
            x += driftX * ticks;
            z += driftZ * ticks;
        }

        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("x", x);
            tag.putDouble("z", z);
            tag.putDouble("pressure", pressure);
            tag.putDouble("radius", radius);
            tag.putDouble("driftX", driftX);
            tag.putDouble("driftZ", driftZ);
            return tag;
        }

        private static PressureSystem load(CompoundTag tag) {
            return new PressureSystem(tag.getDouble("x"), tag.getDouble("z"),
                    tag.getDouble("pressure"), Math.max(500.0, tag.getDouble("radius")),
                    tag.getDouble("driftX"), tag.getDouble("driftZ"));
        }
    }
}
