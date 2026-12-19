package de.paul3409.atmosphere.weather;

/**
 * One atmospheric cloud layer. Heights are Minecraft world Y coordinates,
 * while width/depth describe the horizontal half-extent in blocks.
 */
public record CloudLayer(
        CloudType type,
        Shape shape,
        double baseY,
        double topY,
        double halfWidth,
        double halfDepth,
        double coverage,
        float opacity,
        boolean windAligned,
        int seed
) {
    public enum Shape {
        SHEET,
        PATCHES,
        STORM_TOWER,
        MAMMATUS
    }

    public CloudLayer {
        if (topY <= baseY) {
            throw new IllegalArgumentException("Cloud layer top must be above its base");
        }
        coverage = Math.max(0.0, Math.min(1.0, coverage));
        opacity = Math.max(0.0F, Math.min(1.0F, opacity));
        halfWidth = Math.max(16.0, halfWidth);
        halfDepth = Math.max(16.0, halfDepth);
    }
}
