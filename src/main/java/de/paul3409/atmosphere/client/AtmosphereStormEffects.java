package de.paul3409.atmosphere.client;

import de.paul3409.atmosphere.weather.WeatherSnapshot;
import de.paul3409.atmosphere.weather.WeatherType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Heightmap;

/** Client-side lightning flash, bolt particles and delayed thunder. */
public final class AtmosphereStormEffects {
    private static long nextStrikeTick;
    private static int flashTicks;
    private static int thunderDelay = -1;

    private AtmosphereStormEffects() {}

    public static void tick(ClientLevel level, LocalPlayer player, WeatherSnapshot weather) {
        long now = level.getGameTime();
        if (flashTicks > 0) flashTicks--;

        if (thunderDelay >= 0) {
            thunderDelay--;
            if (thunderDelay == 0) {
                level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                        SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER,
                        3.0F, 0.88F + player.getRandom().nextFloat() * 0.22F, false);
                thunderDelay = -1;
            }
        }

        if (!weather.weather().isConvective() || !level.canSeeSky(player.blockPosition())) {
            nextStrikeTick = Math.max(nextStrikeTick, now + 60L);
            return;
        }

        if (now < nextStrikeTick) return;
        nextStrikeTick = now + 100L + player.getRandom().nextInt(240);
        float chance = 0.025F + (float) weather.precipitation() * 0.025F;
        if (player.getRandom().nextFloat() > chance) return;

        strike(level, player);
    }

    private static void strike(ClientLevel level, LocalPlayer player) {
        double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
        double distance = 18.0 + player.getRandom().nextDouble() * 40.0;
        double x = player.getX() + Math.cos(angle) * distance;
        double z = player.getZ() + Math.sin(angle) * distance;
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (int) Math.floor(x), (int) Math.floor(z));
        double y = Math.max(groundY + 8.0, 120.0);

        double driftX = 0.0;
        double driftZ = 0.0;
        for (int segment = 0; segment < 22; segment++) {
            double boltY = y - segment * Math.max(1.0, (y - groundY) / 22.0);
            driftX += (player.getRandom().nextDouble() - 0.5) * 2.2;
            driftZ += (player.getRandom().nextDouble() - 0.5) * 2.2;
            double bx = x + driftX;
            double bz = z + driftZ;
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, bx, boltY, bz,
                    (player.getRandom().nextDouble() - 0.5) * 0.08, 0.02,
                    (player.getRandom().nextDouble() - 0.5) * 0.08);
            if (segment % 2 == 0) {
                level.addParticle(ParticleTypes.END_ROD, bx, boltY, bz, 0.0, -0.02, 0.0);
            }
        }
        level.addParticle(ParticleTypes.FLASH, x, groundY + 4.0, z, 0.0, 0.0, 0.0);

        flashTicks = 5;
        thunderDelay = Math.max(3, (int) (distance / 9.0));
    }

    public static void renderFlash(net.minecraft.client.gui.GuiGraphics graphics,
                                   int screenWidth, int screenHeight) {
        if (flashTicks <= 0) return;
        int alpha = Math.min(115, flashTicks * 23);
        graphics.fill(0, 0, screenWidth, screenHeight, (alpha << 24) | 0x00FFFFFF);
    }
}
