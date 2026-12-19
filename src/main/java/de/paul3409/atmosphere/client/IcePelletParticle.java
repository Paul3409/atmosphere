package de.paul3409.atmosphere.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Compact ice pellets; hail is larger, faster and has a shorter lifetime. */
public final class IcePelletParticle extends TextureSheetParticle {
    private final boolean hail;

    private IcePelletParticle(ClientLevel level, double x, double y, double z,
            double xd, double yd, double zd, SpriteSet sprites, boolean hail) {
        super(level, x, y, z, xd, yd, zd);
        this.hail = hail;
        this.gravity = hail ? 0.075F : 0.045F;
        this.friction = hail ? 0.985F : 0.992F;
        this.quadSize = hail
            ? 0.11F + this.random.nextFloat() * 0.09F
            : 0.055F + this.random.nextFloat() * 0.045F;
        this.lifetime = hail ? 24 + this.random.nextInt(12) : 38 + this.random.nextInt(18);
        this.setSprite(sprites.get(this.random));
    }

    @Override
    public void tick() {
        xo = x; yo = y; zo = z;
        if (age++ >= lifetime) { remove(); return; }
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

    public record GraupelProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                double x, double y, double z, double xd, double yd, double zd) {
            return new IcePelletParticle(level, x, y, z, xd, yd, zd, sprites, false);
        }
    }

    public record HailProvider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                double x, double y, double z, double xd, double yd, double zd) {
            return new IcePelletParticle(level, x, y, z, xd, yd, zd, sprites, true);
        }
    }
}
