package de.paul3409.atmosphere.weather;

/** Cloud families used by the regional atmosphere and custom renderer. */
public enum CloudType {
    NONE("Clear sky"),
    CIRRUS("Cirrus"),
    CIRROSTRATUS("Cirrostratus"),
    ALTOCUMULUS("Altocumulus"),
    ALTOSTRATUS("Altostratus"),
    STRATUS("Stratus"),
    STRATOCUMULUS("Stratocumulus"),
    NIMBOSTRATUS("Nimbostratus"),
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

    public boolean isHighLevel() {
        return this == CIRRUS || this == CIRROSTRATUS;
    }

    public boolean isLayered() {
        return this == ALTOSTRATUS || this == STRATUS
                || this == STRATOCUMULUS || this == NIMBOSTRATUS;
    }

    public boolean isConvective() {
        return this == TOWERING_CUMULUS || this == CUMULONIMBUS || this == ANVIL;
    }
}
