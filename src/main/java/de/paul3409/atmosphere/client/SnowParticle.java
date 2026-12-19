package de.paul3409.atmosphere.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Light, tumbling snowflake whose horizontal drift follows the wind. */
public final class SnowParticle extends TextureSheetParticle {
    private final double phase;

    private SnowParticle(ClientLevel level, double x, double y, double z,
                         double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, xd, yd, zd);
        this.phase = this.random.nextDouble() * Math.PI * 2.0;
        this.gravity = 0.006F;
        this.friction = 0.995F;
        this.quadSize = 0.045F + this.random.nextFloat() * 0.075F;
        this.lifetime = 100 + this.random.nextInt(100);
        this.setSprite(sprites.get(this.random));
    }

    @Override
    public void tick() {
        xo = x; yo = y; zo = z;
        if (age++ >= lifetime) { remove(); return; }
        xd += Math.sin(age * 0.08 + phase) * 0.0015;
        zd += Math.cos(age * 0.06 + phase) * 0.0015;
        yd -= gravity;
        move(xd, yd, zd);
        xd *= friction;
        yd *= friction;
        zd *= friction;
        if (onGround) remove();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                double x, double y, double z, double xd, double yd, double zd) {
            return new SnowParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}
