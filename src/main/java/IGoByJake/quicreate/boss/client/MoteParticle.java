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
        look = m.look();
        boolean exact = look == Mote.EXACT;
        lifetime = Math.max(1, m.life() + (exact ? 0 : random.nextInt(Math.max(1, m.life() / 3))));
        friction = 0.94F;
        gravity = look == Mote.GRAIN || look == Mote.CRUMB ? 0.7F : 0;
        hasPhysics = false;
        full = quadSize = 0.075F * m.size() * (exact ? 1 : 0.8F + random.nextFloat() * 0.4F);
        float dim = exact ? 1 : 0.72F + 0.28F * random.nextFloat();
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
        if (look == Mote.EXACT) return full * Math.min(1, left * 1.5F);
        if (look > 0 && look != Mote.CRUMB) return full * 1.5F * (left > 0.6F ? 1 : left > 0.3F ? 0.7F : 0.4F);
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
            if (m.look() == Mote.BLOOM) {
                blooms(m, level, x, y, z);
                return null;
            }
            if (m.look() == Mote.RAYS) {
                rays(m, level, x, y, z, new net.minecraft.world.phys.Vec3(vx, vy, vz));
                return null;
            }
            MoteParticle p = new MoteParticle(level, x, y, z, vx, vy, vz, m);
            p.setSprite(sprites.get(m.look() > 9 ? 0 : m.look(), 10));
            return p;
        }

        private void rays(Mote m, ClientLevel level, double x, double y, double z, net.minecraft.world.phys.Vec3 v) {
            double wide = v.length();
            if (wide < 1.0E-3) return;
            net.minecraft.world.phys.Vec3 w = v.scale(1 / wide), l = (Math.abs(w.y) > 0.95 ? new net.minecraft.world.phys.Vec3(1, 0, 0) : new net.minecraft.world.phys.Vec3(0, 1, 0)).cross(w).normalize(), u = w.cross(l);
            for (int i = 0; i < m.life(); i++) {
                double round = Math.PI * 2 * (i + level.random.nextDouble() * 0.7) / m.life(), off = wide * Math.sqrt(level.random.nextDouble()), s = m.size() * (0.7 + level.random.nextDouble() * 0.6);
                net.minecraft.world.phys.Vec3 d = w.scale(Math.cos(off)).add(l.scale(Math.cos(round) * Math.sin(off))).add(u.scale(Math.sin(round) * Math.sin(off)));
                net.minecraft.client.Minecraft.getInstance().particleEngine.add(new StreakParticle(level, x, y, z, d.x * s, d.y * s, d.z * s, m.colour(), sprites.get(10, 10)));
            }
        }

        /** Evenly over a ball, the way seeds lie in a sunflower; and a moment of white in the middle of it. */
        private static void blooms(Mote m, ClientLevel level, double x, double y, double z) {
            int n = net.minecraft.util.Mth.clamp((int) (14 + m.size() * 20), 20, 130);
            double speed = m.size() * 0.06 / (1 - Math.pow(0.94, m.life())), turn = Math.PI * (3 - Math.sqrt(5));
            float big = 1.3F + 0.28F * m.size();
            for (int i = 0; i < n; i++) {
                double up = 1 - 2 * (i + 0.5) / n, r = Math.sqrt(1 - up * up), a = i * turn;
                int c = m.colour() == 0 ? net.minecraft.util.Mth.hsvToRgb((float) ((a / (Math.PI * 2) + up * 0.12 + 1) % 1), 0.58F, 1) : m.colour();
                level.addParticle(new Mote(c, big, m.life(), Mote.EXACT), true, x, y, z, Math.cos(a) * r * speed, up * speed, Math.sin(a) * r * speed);
            }
            level.addParticle(new Mote(0xFFFFFF, big * 3, 4, Mote.EXACT), true, x, y, z, 0, 0, 0);
        }
    }
}
