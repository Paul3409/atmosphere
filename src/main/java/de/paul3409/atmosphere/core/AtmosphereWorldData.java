package de.paul3409.atmosphere.core;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.ArrayList;
import java.util.List;

/** Persistent, world-wide atmosphere simulation, stored in the Overworld. */
public final class AtmosphereWorldData extends SavedData {
    public static final String DATA_NAME = "atmosphere_world";
    public static final int DEFAULT_SEASON_LENGTH_DAYS = 30;
    private static final int UPDATE_INTERVAL = 100;
    private static final SavedData.Factory<AtmosphereWorldData> FACTORY =
            new SavedData.Factory<>(AtmosphereWorldData::new, AtmosphereWorldData::load, null);
    private long simulationTicks;
    private int seasonLengthDays = DEFAULT_SEASON_LENGTH_DAYS;
    private final List<PressureSystem> systems = new ArrayList<>();

    public static AtmosphereWorldData get(ServerLevel level) {
        AtmosphereWorldData data = level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
        if (data.systems.isEmpty()) { data.initialize(level.getSeed()); data.setDirty(); }
        return data;
    }

    public static AtmosphereWorldData load(CompoundTag tag, HolderLookup.Provider registries) {
        AtmosphereWorldData data = new AtmosphereWorldData();
        data.simulationTicks = Math.max(0L, tag.getLong("simulationTicks"));
        data.seasonLengthDays = Math.max(1, tag.getInt("seasonLengthDays"));
        ListTag list = tag.getList("systems", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) data.systems.add(PressureSystem.load(list.getCompound(i)));
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("simulationTicks", simulationTicks);
        tag.putInt("seasonLengthDays", seasonLengthDays);
        ListTag list = new ListTag();
        for (PressureSystem system : systems) list.add(system.save());
        tag.put("systems", list);
        return tag;
    }

    public void tick() {
        simulationTicks++;
        if (simulationTicks % UPDATE_INTERVAL == 0L) {
            for (PressureSystem system : systems) system.advance(UPDATE_INTERVAL);
            setDirty();
        }
    }

    private void initialize(long seed) {
        RandomSource random = RandomSource.create(seed ^ 0x41544D4F53504845L);
        for (int i = 0; i < 8; i++) {
            double x = (random.nextDouble() - 0.5) * 24_000.0;
            double z = (random.nextDouble() - 0.5) * 24_000.0;
            boolean high = i % 2 == 0;
            double pressure = high ? 1018.0 + random.nextDouble() * 8.0 : 986.0 + random.nextDouble() * 13.0;
            double angle = random.nextDouble() * Math.PI * 2.0;
            double speed = 0.10 + random.nextDouble() * 0.24;
            double humidity = high ? 30.0 + random.nextDouble() * 28.0 : 68.0 + random.nextDouble() * 27.0;
            double thermal = (random.nextDouble() - 0.5) * 12.0;
            systems.add(new PressureSystem(x, z, pressure, 3_200.0 + random.nextDouble() * 3_000.0,
                    Math.cos(angle) * speed, Math.sin(angle) * speed, humidity, thermal));
        }
    }

    public Snapshot sample(ServerLevel level, double x, double y, double z, double baseTemperature) {
        double pressure = 1013.25, humidityWeighted = 0.0, thermalWeighted = 0.0, weightTotal = 0.0;
        for (PressureSystem system : systems) {
            double dx = x - system.x, dz = z - system.z;
            double weight = Math.exp(-(dx * dx + dz * dz) / (2.0 * system.radius * system.radius));
            pressure += (system.pressure - 1013.25) * weight;
            humidityWeighted += system.humidity * weight;
            thermalWeighted += system.thermalAnomaly * weight;
            weightTotal += weight;
        }

        double humidity = weightTotal < 0.01 ? 48.0
                : clamp(48.0 + (humidityWeighted / weightTotal - 48.0) * Math.min(1.0, weightTotal), 8.0, 100.0);
        double thermal = weightTotal < 0.01 ? 0.0
                : thermalWeighted / weightTotal * Math.min(1.0, weightTotal);
        pressure = clamp(pressure, 950.0, 1050.0);

        double pressureTendency = pressureTendencyAt(x, z);
        WindProfile wind = windProfileAt(x, z);
        TerrainFlow terrain = terrainFlow(level, x, z, wind.low().x(), wind.low().z());
        humidity = clamp(humidity + Math.max(0.0, terrain.lift()) * 12.0
                - Math.max(0.0, -terrain.lift()) * 7.0, 8.0, 100.0);
        double frontStrength = clamp(pressureGradientMagnitude(x, z) * 1620.0 + Math.abs(thermal) * 2.2, 0.0, 100.0);
        String front = frontStrength > 42.0 ? (thermal < -1.0 ? "Kaltfront" : "Warmfront") : "Keine Front";

        double airTemperature = baseTemperature + thermal;
        double feelsLike = airTemperature - Math.min(8.0, wind.surface().speed() * 0.22)
                + Math.max(0.0, humidity - 70.0) * 0.025;

        // Moisture/saturation and lifting mechanisms jointly control cloud formation.
        // Pressure is a contributor, never a hard-coded cloud/no-cloud switch.
        double dewPoint = dewPointCelsius(airTemperature, humidity);
        double dewPointDepression = Math.max(0.0, airTemperature - dewPoint);
        double saturation = 1.0 - smoothstep(3.0, 14.0, dewPointDepression);
        double moisture = smoothstep(42.0, 94.0, humidity);
        double lowPressureLift = 1.0 - smoothstep(985.0, 1025.0, pressure);
        double fallingPressureLift = smoothstep(0.15, 3.5, -pressureTendency);
        double frontalLift = clamp(frontStrength / 100.0, 0.0, 1.0);
        double convectiveLift = smoothstep(14.0, 29.0, airTemperature)
                * smoothstep(62.0, 94.0, humidity)
                * (0.45 + 0.55 * clamp((thermal + 5.0) / 18.0, 0.0, 1.0));
        double drySubsidence = smoothstep(1017.0, 1035.0, pressure)
                * (1.0 - saturation) * (1.0 - moisture);

        // Orographic uplift: horizontal airflow is forced up windward slopes;
        // the lee side receives subsidence and a drying penalty.
        double orographicLift = terrain.lift();
        double cloudCover = clamp(0.025 + moisture * 0.34 + saturation * 0.27
                + lowPressureLift * 0.11 + fallingPressureLift * 0.10
                + frontalLift * 0.11 + convectiveLift * 0.10
                + Math.max(0.0, orographicLift) * 0.16
                - Math.max(0.0, -orographicLift) * 0.12 - drySubsidence * 0.13, 0.02, 0.99);
        double verticalLift = clamp(orographicLift * 0.58 + frontalLift * 0.16
                + convectiveLift * 0.34 - drySubsidence * 0.12, -1.0, 1.0);
        double ascent = clamp(lowPressureLift * 0.22 + fallingPressureLift * 0.20
                + frontalLift * 0.22 + convectiveLift * 0.20
                + Math.max(0.0, verticalLift) * 0.32, 0.0, 1.0);
        double cloudGrowth = clamp(moisture * 0.22 + saturation * 0.28
                + convectiveLift * 0.24 + Math.max(0.0, verticalLift) * 0.36
                - Math.max(0.0, -verticalLift) * 0.18, 0.0, 1.0);
        double stormEnergy = clamp(convectiveLift * 0.48 + cloudGrowth * 0.24
                + Math.max(0.0, -pressureTendency) * 0.035
                + Math.max(0.0, verticalLift) * 0.28, 0.0, 1.0);
        double precipitationPotential = clamp(cloudCover * smoothstep(70.0, 96.0, humidity)
                * smoothstep(0.32, 0.78, ascent + frontalLift * 0.18)
                * (0.62 + saturation * 0.38), 0.0, 1.0);

        String cloudType = classifyCloud(cloudCover, humidity, pressure, frontalLift,
                convectiveLift, precipitationPotential, pressureTendency, saturation, stormEnergy, verticalLift);
        String weather = stormEnergy > 0.72 ? "Gewitterneigung"
                : precipitationPotential > 0.56 ? "Niederschlag möglich"
                : cloudCover > 0.78 ? "Stark bewölkt"
                : cloudCover > 0.46 ? "Wolkig"
                : cloudCover > 0.22 ? "Leicht bewölkt" : "Heiter";

        return new Snapshot(pressure, humidity,
                wind.surface().x(), wind.surface().z(),
                wind.mid().x(), wind.mid().z(), wind.high().x(), wind.high().z(),
                pressureTendency, cloudCover, precipitationPotential, airTemperature, feelsLike,
                frontStrength, verticalLift, cloudGrowth, stormEnergy, orographicLift,
                front, weather, cloudType);
    }

    private static String classifyCloud(double cover, double humidity, double pressure, double frontalLift,
                                        double convectiveLift, double precipitation, double pressureTendency,
                                        double saturation, double stormEnergy, double verticalLift) {
        if (cover < 0.16) return pressureTendency < -1.4 && humidity > 58.0 ? "Cirrus" : "Keine";
        if (stormEnergy > 0.62 && convectiveLift > 0.38 && verticalLift > 0.10) return "Cumulonimbus";
        if (verticalLift > 0.30 && convectiveLift > 0.18 && cover > 0.24) return "Cumulus";
        if (precipitation > 0.50 && frontalLift > 0.34) return "Nimbostratus";
        if (saturation > 0.70 && pressure > 1015.0 && convectiveLift < 0.18) return "Stratus";
        if (pressureTendency < -2.0 && humidity > 55.0 && cover > 0.22) return "Cirrus";
        return "Stratocumulus";
    }

    private double pressureTendencyAt(double x, double z) {
        double tendency = 0.0;
        for (PressureSystem system : systems) {
            double dx = x - system.x, dz = z - system.z;
            double radiusSquared = system.radius * system.radius;
            double weight = Math.exp(-(dx * dx + dz * dz) / (2.0 * radiusSquared));
            double advection = (system.pressure - 1013.25)
                    * (dx * system.driftX + dz * system.driftZ) / radiusSquared * 1000.0;
            tendency += (system.pressureTendency + advection) * weight;
        }
        return clamp(tendency, -12.0, 12.0);
    }

    private double pressureGradientMagnitude(double x, double z) {
        double d = 128.0;
        double gx = (pressureAt(x + d, z) - pressureAt(x - d, z)) / (2.0 * d);
        double gz = (pressureAt(x, z + d) - pressureAt(x, z - d)) / (2.0 * d);
        return Math.sqrt(gx * gx + gz * gz);
    }

    private double pressureAt(double x, double z) {
        double value = 1013.25;
        for (PressureSystem system : systems) {
            double dx = x - system.x, dz = z - system.z;
            value += (system.pressure - 1013.25)
                    * Math.exp(-(dx * dx + dz * dz) / (2.0 * system.radius * system.radius));
        }
        return clamp(value, 950.0, 1050.0);
    }

    /** A spatially varying four-layer wind profile, sampled from pressure gradients. */
    private WindProfile windProfileAt(double x, double z) {
        double d = 128.0;
        double gx = (pressureAt(x + d, z) - pressureAt(x - d, z)) / (2.0 * d);
        double gz = (pressureAt(x, z + d) - pressureAt(x, z - d)) / (2.0 * d);
        double east = -gz * 4800.0 - gx * 1200.0;
        double south = gx * 4800.0 - gz * 1200.0;
        double length = Math.sqrt(east * east + south * south);
        if (length > 1.0E-8) { east /= length; south /= length; }
        double baseAngle = Math.atan2(south, east);
        double baseSpeed = Math.min(32.0, Math.sqrt(Math.abs(gx) + Math.abs(gz)) * 105.0);
        double phaseA = x * 0.0017 + z * 0.0011 + simulationTicks * 0.0043;
        double phaseB = x * -0.0008 + z * 0.0019 + simulationTicks * 0.0027;
        double spatialVeer = Math.sin(phaseA) * 0.075 + Math.cos(phaseB) * 0.045;
        double gust = 1.0 + 0.13 * Math.sin(simulationTicks * 0.021 + x * 0.00071 + z * 0.00043)
                + 0.055 * Math.sin(simulationTicks * 0.009 + x * 0.0003 - z * 0.0005 + 2.1);

        return new WindProfile(
                windLayer(baseAngle - 0.22 + spatialVeer * 0.55, baseSpeed * 0.70 * gust, phaseA, phaseB),
                windLayer(baseAngle - 0.08 + spatialVeer * 0.75, baseSpeed * 0.88 * gust, phaseA + 0.7, phaseB),
                windLayer(baseAngle + 0.13 + spatialVeer, baseSpeed * 1.08 * gust, phaseA, phaseB + 0.9),
                windLayer(baseAngle + 0.31 + spatialVeer * 1.25, baseSpeed * 1.28 * gust, phaseA + 1.1, phaseB + 0.4));
    }

    private static WindVector windLayer(double angle, double speed, double waveA, double waveB) {
        double localSpeed = Math.max(0.0, speed * (1.0 + 0.035 * Math.sin(waveA * 1.8 + waveB)));
        double localAngle = angle + 0.025 * Math.sin(waveB * 1.4 - waveA);
        return new WindVector(Math.cos(localAngle) * localSpeed, Math.sin(localAngle) * localSpeed);
    }

    /**
     * Orographic flow uses the terrain height sampled upwind, at the player,
     * downwind and on both crosswind shoulders. Positive values are windward
     * ascent; negative values represent lee-side descent/drying.
     */
    private static TerrainFlow terrainFlow(ServerLevel level, double x, double z, double windX, double windZ) {
        double speed = Math.sqrt(windX * windX + windZ * windZ);
        if (speed < 0.15) return new TerrainFlow(0.0, 0.0, 0.0);
        double ux = windX / speed;
        double uz = windZ / speed;
        int distance = 96;
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        int up = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                bx - (int) Math.round(ux * distance), bz - (int) Math.round(uz * distance));
        int down = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                bx + (int) Math.round(ux * distance), bz + (int) Math.round(uz * distance));
        int left = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                bx - (int) Math.round(uz * distance), bz + (int) Math.round(ux * distance));
        int right = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                bx + (int) Math.round(uz * distance), bz - (int) Math.round(ux * distance));
        double slopeAlongWind = (down - up) / (double) (distance * 2);
        double crossConvergence = Math.abs(left - right) / (double) (distance * 2);
        double lift = clamp(slopeAlongWind * speed * 0.62 - crossConvergence * speed * 0.10, -1.0, 1.0);
        return new TerrainFlow(lift, up, down);
    }

    private static double dewPointCelsius(double temperature, double relativeHumidity) {
        double t = clamp(temperature, -80.0, 60.0);
        double rh = clamp(relativeHumidity, 1.0, 100.0) / 100.0;
        double alpha = Math.log(rh) + 17.625 * t / (243.04 + t);
        return 243.04 * alpha / (17.625 - alpha);
    }

    private static double smoothstep(double edge0, double edge1, double value) {
        double t = clamp((value - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }
    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public long getSimulationTicks() { return simulationTicks; }
    public int getSeasonLengthDays() { return seasonLengthDays; }

    public record Snapshot(double pressureHpa, double humidity,
                           double windX, double windZ, double windMidX, double windMidZ,
                           double windHighX, double windHighZ,
                           double pressureTendency, double cloudCover, double precipitationPotential,
                           double airTemperature, double feelsLike, double frontStrength,
                           double verticalLift, double cloudGrowth, double stormEnergy, double orographicLift,
                           String front, String weather, String cloudType) {
        public double windSpeed() { return Math.sqrt(windX * windX + windZ * windZ); }
    }

    private record WindVector(double x, double z) {
        double speed() { return Math.sqrt(x * x + z * z); }
    }
    private record WindProfile(WindVector surface, WindVector low, WindVector mid, WindVector high) {}
    private record TerrainFlow(double lift, double upwindHeight, double downwindHeight) {}

    private static final class PressureSystem {
        private double x, z, pressure, radius, driftX, driftZ, humidity, thermalAnomaly, pressureTendency;
        private PressureSystem(double x, double z, double pressure, double radius, double driftX, double driftZ,
                               double humidity, double thermalAnomaly) {
            this.x=x; this.z=z; this.pressure=pressure; this.radius=radius;
            this.driftX=driftX; this.driftZ=driftZ; this.humidity=humidity; this.thermalAnomaly=thermalAnomaly;
        }
        private void advance(int ticks) {
            x += driftX * ticks; z += driftZ * ticks;
            double oldPressure = pressure;
            double phase = Math.sin((x + z) / 5500.0 + ticks * 0.0007);
            pressure = clamp(pressure + (pressure < 1013.25 ? -1.0 : 1.0) * phase * 0.035, 980.0, 1032.0);
            pressureTendency = (pressure - oldPressure) * (1000.0 / ticks);
            humidity = clamp(humidity + phase * 0.08, 18.0, 98.0);
            thermalAnomaly = clamp(thermalAnomaly + Math.cos(phase) * 0.008, -14.0, 14.0);
        }
        private CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("x",x); tag.putDouble("z",z); tag.putDouble("pressure",pressure);
            tag.putDouble("radius",radius); tag.putDouble("driftX",driftX); tag.putDouble("driftZ",driftZ);
            tag.putDouble("humidity",humidity); tag.putDouble("thermalAnomaly",thermalAnomaly);
            tag.putDouble("pressureTendency",pressureTendency);
            return tag;
        }
        private static PressureSystem load(CompoundTag tag) {
            PressureSystem system = new PressureSystem(tag.getDouble("x"), tag.getDouble("z"),
                    tag.getDouble("pressure"), Math.max(500.0, tag.getDouble("radius")),
                    tag.getDouble("driftX"), tag.getDouble("driftZ"),
                    clamp(tag.getDouble("humidity"),0.0,100.0), tag.getDouble("thermalAnomaly"));
            system.pressureTendency = tag.getDouble("pressureTendency");
            return system;
        }
    }
}