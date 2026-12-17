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

    public Snapshot sample(double x, double z, double baseTemperature) {
        double pressure = 1013.25, humidityWeighted = 0.0, thermalWeighted = 0.0, weightTotal = 0.0;
        for (PressureSystem system : systems) {
            double dx = x - system.x, dz = z - system.z;
            double weight = Math.exp(-(dx * dx + dz * dz) / (2.0 * system.radius * system.radius));
            pressure += (system.pressure - 1013.25) * weight;
            humidityWeighted += system.humidity * weight;
            thermalWeighted += system.thermalAnomaly * weight;
            weightTotal += weight;
        }
        double humidity = weightTotal < 0.01 ? 48.0 :
                clamp(48.0 + (humidityWeighted / weightTotal - 48.0) * Math.min(1.0, weightTotal), 8.0, 100.0);
        double thermal = weightTotal < 0.01 ? 0.0 : thermalWeighted / weightTotal * Math.min(1.0, weightTotal);
        WindVector wind = windAt(x, z);
        double frontStrength = clamp(pressureGradientMagnitude(x, z) * 1_620.0 + Math.abs(thermal) * 2.2, 0.0, 100.0);
        String front = frontStrength > 42.0 ? (thermal < -1.0 ? "Kaltfront" : "Warmfront") : "Keine Front";
        String weather = humidity > 84.0 && pressure < 1004.0 ? "Niederschlag möglich" :
                humidity > 72.0 && pressure < 1010.0 ? "Stark bewölkt" :
                humidity > 58.0 ? "Wolkig" : "Heiter";
        double air = baseTemperature + thermal;
        double feels = air - Math.min(8.0, wind.speed() * 0.22) + Math.max(0.0, humidity - 70.0) * 0.025;
        return new Snapshot(clamp(pressure,950.0,1050.0),humidity,wind.x,wind.z,frontStrength,front,weather,air,feels);
    }

    private double pressureGradientMagnitude(double x,double z) {
        double d=128.0;
        double gx=(pressureAt(x+d,z)-pressureAt(x-d,z))/(2.0*d);
        double gz=(pressureAt(x,z+d)-pressureAt(x,z-d))/(2.0*d);
        return Math.sqrt(gx*gx+gz*gz);
    }
    private double pressureAt(double x,double z) {
        double value=1013.25;
        for(PressureSystem s:systems) {
            double dx=x-s.x,dz=z-s.z;
            value+=(s.pressure-1013.25)*Math.exp(-(dx*dx+dz*dz)/(2.0*s.radius*s.radius));
        }
        return clamp(value,950.0,1050.0);
    }
    private WindVector windAt(double x,double z) {
        double d=128.0;
        double gx=(pressureAt(x+d,z)-pressureAt(x-d,z))/(2.0*d);
        double gz=(pressureAt(x,z+d)-pressureAt(x,z-d))/(2.0*d);
        double east=-gz*4800.0-gx*1200.0, south=gx*4800.0-gz*1200.0;
        double length=Math.sqrt(east*east+south*south);
        if(length>1.0){east/=length;south/=length;}
        double speed=Math.min(32.0,Math.sqrt(Math.abs(gx)+Math.abs(gz))*105.0);
        return new WindVector(east*speed,south*speed);
    }
    private static double clamp(double v,double min,double max){return Math.max(min,Math.min(max,v));}
    public long getSimulationTicks(){return simulationTicks;}
    public int getSeasonLengthDays(){return seasonLengthDays;}

    public record Snapshot(double pressureHpa,double humidity,double windX,double windZ,double frontStrength,
                           String front,String weather,double airTemperature,double feelsLike) {
        public double windSpeed(){return Math.sqrt(windX*windX+windZ*windZ);}
    }
    private record WindVector(double x,double z){ double speed(){return Math.sqrt(x*x+z*z);} }

    private static final class PressureSystem {
        private double x,z,pressure,radius,driftX,driftZ,humidity,thermalAnomaly;
        private PressureSystem(double x,double z,double pressure,double radius,double driftX,double driftZ,double humidity,double thermal) {
            this.x=x;this.z=z;this.pressure=pressure;this.radius=radius;this.driftX=driftX;this.driftZ=driftZ;this.humidity=humidity;this.thermalAnomaly=thermal;
        }
        private void advance(int ticks) {
            x+=driftX*ticks; z+=driftZ*ticks;
            double phase=Math.sin((x+z)/5500.0+ticks*0.0007);
            pressure=Math.max(980.0,Math.min(1032.0,pressure+(pressure<1013.25?-1.0:1.0)*phase*0.035));
            humidity=Math.max(18.0,Math.min(98.0,humidity+phase*0.08));
            thermalAnomaly=Math.max(-14.0,Math.min(14.0,thermalAnomaly+Math.cos(phase)*0.008));
        }
        private CompoundTag save() {
            CompoundTag t=new CompoundTag();t.putDouble("x",x);t.putDouble("z",z);t.putDouble("pressure",pressure);
            t.putDouble("radius",radius);t.putDouble("driftX",driftX);t.putDouble("driftZ",driftZ);
            t.putDouble("humidity",humidity);t.putDouble("thermalAnomaly",thermalAnomaly);return t;
        }
        private static PressureSystem load(CompoundTag t) {
            return new PressureSystem(t.getDouble("x"),t.getDouble("z"),t.getDouble("pressure"),Math.max(500.0,t.getDouble("radius")),
                    t.getDouble("driftX"),t.getDouble("driftZ"),clamp(t.getDouble("humidity"),0,100),t.getDouble("thermalAnomaly"));
        }
    }
}
