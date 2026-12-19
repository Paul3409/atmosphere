package de.paul3409.atmosphere.weather;

public enum WeatherType {
    CLEAR("Clear"),
    CLOUDY("Partly cloudy"),
    OVERCAST("Overcast"),
    RAIN("Rain"),
    SHOWERS("Showers"),
    SNOW("Snow"),
    SLEET("Sleet"),
    HAIL("Hail"),
    THUNDERSTORM("Thunderstorm"),
    SUPERCELL("Supercell");

    private final String label;

    WeatherType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean hasPrecipitation() {
        return switch (this) {
            case RAIN, SHOWERS, SNOW, SLEET, HAIL, THUNDERSTORM, SUPERCELL -> true;
            default -> false;
        };
    }

    public boolean isConvective() {
        return this == THUNDERSTORM || this == SUPERCELL || this == HAIL;
    }
}
