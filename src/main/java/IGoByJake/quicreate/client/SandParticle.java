package IGoByJake.quicreate.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * Sandstorm particles, tinted in Mars sand shades. A puff is a big, slow billow drawn with vanilla's campfire smoke
 * sprites; grit is a small fleck seen from afar that fills out the body; a gust is a tiny quick streak near the
 * player, like the airflow streaks off a Create fan. Both stay fairly bright inside rock so the storm doesn't go
 * dark where it passes through the walls.
 */
public class SandParticle extends TextureSheetParticle {

    /** Ad Astra's Mars sand, from its lighter to darker grains. */
    private static final float[][] SHADES = {{0.84F, 0.60F, 0.40F}, {0.80F, 0.56F, 0.37F}, {0.76F, 0.51F, 0.32F}, {0.72F, 0.45F, 0.31F}};

    /** Kinds: a puff, a small fleck of grit (seen from afar), a quick wind streak (close by), or one of the huge dark billows its middle is made of. */
    public enum Kind { PUFF, GRIT, GUST, BILLOW }

    private final Kind kind;
    private final float peakAlpha;

    SandParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites, Kind kind) {
        super(level, x, y, z);
        this.kind = kind;
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.hasPhysics = false;
        this.friction = 1.0F;
        this.gravity = 0;
        float[] c = SHADES[random.nextInt(SHADES.length)];
        float v = 0.94F + random.nextFloat() * 0.08F;
        if (kind == Kind.BILLOW) v *= 0.5F + random.nextFloat() * 0.25F;
        setColor(c[0] * v, c[1] * v, c[2] * v);
        switch (kind) {
            case GUST -> {
                lifetime = 10 + random.nextInt(10);
                quadSize = 0.05F + random.nextFloat() * 0.06F;
                peakAlpha = 0.9F;
            }
            case GRIT -> {
                lifetime = 14 + random.nextInt(12);
                quadSize = 0.4F + random.nextFloat() * 0.6F;
                peakAlpha = 0.9F;
            }
            case BILLOW -> {
                lifetime = 34 + random.nextInt(20);
                quadSize = 3 + random.nextFloat() * 2.5F;
                peakAlpha = 0.85F;
                roll = oRoll = random.nextFloat() * Mth.TWO_PI;
            }
            default -> {
                lifetime = 22 + random.nextInt(22);
                // Small to mid-sized, weighted toward the small end (1 to 2.5).
                float f = random.nextFloat();
                quadSize = 1.0F + 1.5F * f * f;
                peakAlpha = 0.65F + random.nextFloat() * 0.25F;
                roll = oRoll = random.nextFloat() * Mth.TWO_PI;
            }
        }
        alpha = 0;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (age % 10 == 0) light = -1;
        float life = (float) age / lifetime;
        // Snappy fades: in over the first 6% of its life, out over the last fifth.
        alpha = peakAlpha * Math.min(1, Math.min(life * 16, (1 - life) * 5));
        if (kind == Kind.PUFF || kind == Kind.BILLOW) {
            oRoll = roll;
            roll += 0.004F;
            quadSize *= 1.004F;
        }
    }

    /**
     * As large as it looks good from where one stands: large far off, much smaller close by, but never under a quarter of a block. The closer
     * one is to the middle of the storm, the less of that: there they are huge again and shut out everything. None ever covers more of the
     * view than about half, however close it comes, so that a hundred of them can be drawn.
     */
    @Override
    public float getQuadSize(float partial) {
        if (kind == Kind.GUST) return quadSize;
        net.minecraft.world.phys.Vec3 eye = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double far = Math.sqrt(eye.distanceToSqr(Mth.lerp(partial, xo, x), Mth.lerp(partial, yo, y), Mth.lerp(partial, zo, z)));
        float small = (float) Math.min(1, far / 22), close = SandstormFog.close();
        if (kind == Kind.GRIT) return Math.max(0.05F, quadSize * small);
        return Math.max(0.125F, Math.min(quadSize * Mth.lerp(Math.min(1, close * 1.6F), small, 1), (float) far * 0.5F));      // half of what it measures across
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    /** Looked up now and then only: there are a thousand of them, and it is asked for every one in every picture. */
    private int light = -1;

    @Override
    protected int getLightColor(float partial) {
        if (light < 0) {
            int here = super.getLightColor(partial);
            light = LightTexture.pack(Math.max(LightTexture.block(here), 12), Math.max(LightTexture.sky(here), 8));
        }
        return light;
    }

    public record Provider(SpriteSet sprites, Kind kind) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            return new SandParticle(level, x, y, z, vx, vy, vz, sprites, kind);
        }
    }
}
