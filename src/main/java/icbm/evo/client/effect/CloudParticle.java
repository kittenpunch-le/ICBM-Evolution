package icbm.evo.client.effect;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;

/** Puff of smoke or gas. Grows in, drifts, slows down and fades. */
public class CloudParticle extends TextureSheetParticle {
    private static final int GROW_TICKS = 4, FADE_TICKS = 20;

    private float drag = 0.96F;
    private float rise = 0.004F;

    private CloudParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        pickSprite(sprites);
        look(0xFFFFFF, 1, 100);
    }

    /** Darkens the colour by a random amount, so that a cloud does not look flat. */
    public CloudParticle look(int color, float size, int life) {
        float shade = random.nextFloat() * 0.9F;
        setColor((color >> 16 & 255) / 255F * shade, (color >> 8 & 255) / 255F * shade, (color & 255) / 255F * shade);
        quadSize = 0.15F * size * (random.nextFloat() * 0.5F + 0.5F);
        lifetime = Math.max(1, life);
        setSize(0.2F, 0.2F);
        return this;
    }

    public CloudParticle motion(float drag, float rise) {
        this.drag = drag;
        this.rise = rise;
        return this;
    }

    public CloudParticle ghost() {
        hasPhysics = false;
        return this;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        yd += rise;
        move(xd, yd, zd);
        xd *= drag;
        yd *= drag;
        zd *= drag;
        if (onGround) {
            xd *= 0.7;
            zd *= 0.7;
        }
        alpha = Mth.clamp((lifetime - age) / (float) Math.min(FADE_TICKS, lifetime), 0, 1);
    }

    @Override
    public float getQuadSize(float partialTick) {
        return quadSize * Mth.clamp((age + partialTick) / GROW_TICKS, 0.2F, 1);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new CloudParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}
