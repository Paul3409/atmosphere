package de.paul3409.atmosphere.weather;

/** Cloud families used by the regional atmosphere and cloud morphology system. */
public enum CloudType {
    NONE("Clear sky"),
    CIRRUS("Cirrus"),
    CIRROSTRATUS("Cirrostratus"),
    CIRROCUMULUS("Cirrocumulus"),
    ALTOCUMULUS("Altocumulus"),
    ALTOSTRATUS("Altostratus"),
    STRATUS("Stratus"),
    STRATOCUMULUS("Stratocumulus"),
    NIMBOSTRATUS("Nimbostratus"),
    CUMULUS("Cumulus"),
    TOWERING_CUMULUS("Towering cumulus"),
    CUMULUS_CONGESTUS("Cumulus congestus"),
    CUMULONIMBUS("Cumulonimbus"),
    ANVIL("Anvil"),
    MAMMATUS("Mammatus"),
    SHELF("Shelf cloud"),
    FRACTUS("Fractus"),
    LENTICULAR("Lenticular");

    private final String label;

    CloudType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean isHighLevel() {
        return this == CIRRUS || this == CIRROSTRATUS || this == CIRROCUMULUS;
    }

    public boolean isLayered() {
        return this == ALTOSTRATUS || this == STRATUS
                || this == STRATOCUMULUS || this == NIMBOSTRATUS;
    }

    public boolean isConvective() {
        return this == TOWERING_CUMULUS || this == CUMULUS_CONGESTUS
                || this == CUMULONIMBUS || this == ANVIL || this == SHELF;
    }
}
