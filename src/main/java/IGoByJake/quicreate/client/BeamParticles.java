package IGoByJake.quicreate.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Client-only: a few sparks thrown off the master sword's crescent, and the burst when it strikes. Kept sparse and
 * short-lived so the crescent itself (SwordBeamRenderer) is what you see.
 */
public final class BeamParticles {

    private BeamParticles() {
    }

    /** Two sparks a tick, dropped behind the blade's edge. */
    public static void trail(double x, double y, double z, Vec3 motion) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        RandomSource random = mc.level.random;
        for (int i = 0; i < 2; i++) {
            double back = random.nextDouble();
            spawn(mc, ParticleTypes.END_ROD,
                    x - motion.x * back + (random.nextDouble() - 0.5) * 1.6,
                    y - motion.y * back + (random.nextDouble() - 0.5) * 0.8,
                    z - motion.z * back + (random.nextDouble() - 0.5) * 1.6,
                    0, 0, 0, 4 + random.nextInt(3));
        }
    }

    /** The crescent shattering against a mob or wall. */
    public static void burst(double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        RandomSource random = mc.level.random;
        for (int i = 0; i < 12; i++) {
            spawn(mc, i % 3 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.END_ROD, x, y, z,
                    (random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.4, (random.nextDouble() - 0.5) * 0.5,
                    6 + random.nextInt(5));
        }
    }

    private static void spawn(Minecraft mc, ParticleOptions type, double x, double y, double z, double vx, double vy, double vz, int life) {
        Particle p = mc.particleEngine.createParticle(type, x, y, z, vx, vy, vz);
        if (p != null) {
            p.setLifetime(life);
        }
    }
}
