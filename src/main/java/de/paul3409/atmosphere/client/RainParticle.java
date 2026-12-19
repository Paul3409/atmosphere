package de.paul3409.atmosphere.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Fast elongated raindrop with wind-driven horizontal motion. */
public final class RainParticle extends TextureSheetParticle {
    private RainParticle(ClientLevel level, double x, double y, double z,
                         double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z, xd, yd, zd);
        this.gravity = 0.08F;
        this.friction = 0.98F;
        this.quadSize = 0.075F + this.random.nextFloat() * 0.035F;
        this.lifetime = 18 + this.random.nextInt(8);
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
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                double x, double y, double z, double xd, double yd, double zd) {
            return new RainParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}
