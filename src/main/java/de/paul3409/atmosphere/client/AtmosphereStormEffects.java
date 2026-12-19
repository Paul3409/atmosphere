package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.weather.WeatherSnapshot;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;

/** Client-side lightning, adjustable flashes and delayed thunder. */
public final class AtmosphereStormEffects {
    private static long nextStrikeTick;
    private static int flashTicks;
    private static int flashMaximumTicks;
    private static int flashLevel;
    private static int thunderDelay = -1;

    private AtmosphereStormEffects() {}

    public static void tick(ClientLevel level, LocalPlayer player, WeatherSnapshot weather) {
        long now = level.getGameTime();
        if (flashTicks > 0) flashTicks--;

        if (thunderDelay >= 0) {
            thunderDelay--;
            if (thunderDelay <= 0) {
                float volume = AtmosphereClientState.thunderVolume / 5.0F;
                if (volume > 0.0F) {
                    level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                            SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER,
                            3.2F * volume, 0.84F + player.getRandom().nextFloat() * 0.28F, false);
                }
                thunderDelay = -1;
            }
        }

        if (!weather.weather().isConvective() || !level.canSeeSky(player.blockPosition())) {
            nextStrikeTick = Math.max(nextStrikeTick, now + 60L);
            return;
        }

        if (now < nextStrikeTick) return;
        int frequency = AtmosphereClientState.lightningFrequency;
        int minimumDelay = switch (frequency) {
            case 1 -> 700;
            case 2 -> 430;
            case 4 -> 135;
            case 5 -> 65;
            default -> 250;
        };
        int randomDelay = switch (frequency) {
            case 1 -> 1_000;
            case 2 -> 650;
            case 4 -> 280;
            case 5 -> 140;
            default -> 430;
        };
        nextStrikeTick = now + minimumDelay + player.getRandom().nextInt(randomDelay);
        float chance = 0.24F + (float) weather.precipitation() * 0.25F;
        if (player.getRandom().nextFloat() > chance) return;

        strike(level, player);
    }

    private static void strike(ClientLevel level, LocalPlayer player) {
        int brightness = AtmosphereClientState.lightningBrightness;
        double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
        double distance = 18.0 + player.getRandom().nextDouble() * 55.0;
        double x = player.getX() + Math.cos(angle) * distance;
        double z = player.getZ() + Math.sin(angle) * distance;
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (int) Math.floor(x), (int) Math.floor(z));
        double y = Math.max(groundY + 8.0, 120.0);

        double driftX = 0.0;
        double driftZ = 0.0;
        int segments = 22 + brightness * 5;
        for (int segment = 0; segment < segments; segment++) {
            double boltY = y - segment * Math.max(1.0, (y - groundY) / segments);
            driftX += (player.getRandom().nextDouble() - 0.5) * (1.2 + brightness * 0.22);
            driftZ += (player.getRandom().nextDouble() - 0.5) * (1.2 + brightness * 0.22);
            double bx = x + driftX;
            double bz = z + driftZ;
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, bx, boltY, bz,
                    (player.getRandom().nextDouble() - 0.5) * 0.08, 0.02,
                    (player.getRandom().nextDouble() - 0.5) * 0.08);
            if (segment % 2 == 0) {
                level.addParticle(ParticleTypes.END_ROD, bx, boltY, bz, 0.0, -0.02, 0.0);
            }
            if (brightness >= 4 && segment % 7 == 0) {
                double branchX = bx + (player.getRandom().nextDouble() - 0.5) * 9.0;
                double branchZ = bz + (player.getRandom().nextDouble() - 0.5) * 9.0;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, branchX, boltY - 2.0, branchZ,
                        0.0, -0.03, 0.0);
            }
        }
        level.addParticle(ParticleTypes.FLASH, x, groundY + 4.0, z, 0.0, 0.0, 0.0);

        flashLevel = brightness;
        flashMaximumTicks = 2 + brightness * 2;
        flashTicks = flashMaximumTicks;
        thunderDelay = Math.max(1, (int) (distance / 17.0));
    }

    public static void renderFlash(net.minecraft.client.gui.GuiGraphics graphics,
                                   int screenWidth, int screenHeight) {
        if (flashTicks <= 0) return;
        float progress = flashTicks / (float) Math.max(1, flashMaximumTicks);
        int alpha = Math.min(220, Math.round(progress * (24 + flashLevel * 38)));
        graphics.fill(0, 0, screenWidth, screenHeight, (alpha << 24) | 0x00FFFFFF);
    }
}
