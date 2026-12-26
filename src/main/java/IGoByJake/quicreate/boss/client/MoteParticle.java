package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.entity.Mote;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

/** One square of light, shrinking to nothing; those with a look shrink in steps. */
public class MoteParticle extends TextureSheetParticle {
    private final float full;
    private final int look;

    protected MoteParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, Mote m) {
        super(level, x, y, z);
        xd = vx;
        yd = vy;
        zd = vz;
        lifetime = Math.max(1, m.life() + random.nextInt(Math.max(1, m.life() / 3)));
        look = m.look();
        friction = 0.94F;
        gravity = look == Mote.DROP || look == Mote.GRAIN ? 0.7F : look == Mote.EMBER || look == Mote.FLAME ? -0.05F : 0;
        hasPhysics = false;
        full = quadSize = 0.075F * m.size() * (0.8F + random.nextFloat() * 0.4F);
        float dim = 0.72F + 0.28F * random.nextFloat();
        setColor((m.colour() >> 16 & 255) / 255F * dim, (m.colour() >> 8 & 255) / 255F * dim, (m.colour() & 255) / 255F * dim);
    }

    /** Not right in front of anybody's eyes: the bigger it is the further off it has to be. */
    @Override
    public void render(com.mojang.blaze3d.vertex.VertexConsumer out, net.minecraft.client.Camera camera, float partial) {
        double near = full * 11;
        if (camera.getPosition().distanceToSqr(x, y, z) > near * near) super.render(out, camera, partial);
    }

    @Override
    public float getQuadSize(float partial) {
        float left = 1 - (age + partial) / lifetime;
        if (look > 0) return full * 1.5F * (left > 0.6F ? 1 : left > 0.3F ? 0.7F : 0.4F);
        return full * Math.min(1, left * 2.2F);
    }

    @Override
    protected int getLightColor(float partial) {
        return 15728880;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<Mote> {
        @Override
        public Particle createParticle(Mote m, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            MoteParticle p = new MoteParticle(level, x, y, z, vx, vy, vz, m);
            p.setSprite(sprites.get(m.look(), 9));
            return p;
        }
    }
}
