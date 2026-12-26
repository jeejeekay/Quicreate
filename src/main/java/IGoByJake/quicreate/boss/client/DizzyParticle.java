package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.entity.Dizzy;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A star on a flat ring over a boss's head; it goes when the boss comes to. */
public class DizzyParticle extends TextureSheetParticle {
    private final Dizzy what;
    private float shown;

    protected DizzyParticle(ClientLevel level, double x, double y, double z, Dizzy what) {
        super(level, x, y, z);
        this.what = what;
        lifetime = 600;
        gravity = 0;
        hasPhysics = false;
        tick();
        xo = this.x;
        yo = this.y;
        zo = this.z;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        Vec3 at = level.getEntity(what.boss()) instanceof PhasedBoss b && !b.isRemoved() ? b.dizzy() : null;
        shown = Mth.clamp(shown + (at == null ? -0.25F : 0.2F), 0, 1);
        if (++age > lifetime || at == null && shown <= 0) {
            remove();
            return;
        }
        if (at == null) return;
        double a = age * 0.16 + what.index() * Math.PI / 2, r = 1.15;
        setPos(at.x + Math.cos(a) * r, at.y + 0.12 * Math.sin(a * 2 + what.index()), at.z + Math.sin(a) * r);
        roll = 0.3F * Mth.sin(age * 0.23F + what.index() * 2);
    }

    @Override
    public float getQuadSize(float partial) {
        return 0.42F * shown;
    }

    @Override
    protected int getLightColor(float partial) {
        return 15728880;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<Dizzy> {
        @Override
        public Particle createParticle(Dizzy d, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
            DizzyParticle p = new DizzyParticle(level, x, y, z, d);
            p.pickSprite(sprites);
            return p;
        }
    }
}
