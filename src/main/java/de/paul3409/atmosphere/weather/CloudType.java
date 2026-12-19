package de.paul3409.atmosphere.weather;

public enum CloudType {
    NONE("Clear sky"),
    CIRRUS("Cirrus"),
    CIRROSTRATUS("Cirrostratus"),
    ALTOSTRATUS("Altostratus"),
    STRATUS("Stratus"),
    STRATOCUMULUS("Stratocumulus"),
    CUMULUS("Cumulus"),
    TOWERING_CUMULUS("Towering cumulus"),
    CUMULONIMBUS("Cumulonimbus"),
    ANVIL("Anvil");

    private final String label;

    CloudType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
