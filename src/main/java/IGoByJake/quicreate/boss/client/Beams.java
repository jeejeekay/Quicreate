package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The two things that come out of a boss in a straight line: a twisted rope of light, and a heavy jet of water (or acid). */
public final class Beams {
    private static final ResourceLocation WHITE = Bosses.id("textures/entity/boss/white.png");
    /** As the master sword's beam has it: one degree either way. */
    private static final double LEAN = Math.toRadians(1);
    private static final float[] SHADES = {0.8F, 0.8F, 1.05F, 0.6F};

    private Beams() {
    }

    /**
     * Two ribbons of flat squares wound round a thin white core. Each is two of them, tilted a little against each other, so that it is not gone when it is seen from its edge. Both ends are measured from where the pose stands now.
     *
     * @param tight 0 as it is, 1 drawn together round the core
     */
    static void rope(PoseStack pose, MultiBufferSource buffers, Vec3 a, Vec3 b, double wide, int one, int two, float age, float tight) {
        Vec3 d = b.subtract(a);
        double l = d.length();
        if (l < 0.05 || wide < 0.02) return;
        Vec3 w = d.scale(1 / l), side = w.cross(Math.abs(w.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(w);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        double core = 0.05 + 0.1 * wide, round = (0.1 + 0.52 * wide) * Mth.lerp(tight, 1, 0.4), bit = 0.07 + 0.085 * wide;
        box(out, pose, a.add(w.scale(l / 2)), w, side, up, core, core, l / 2, 0xFFFFFF);
        int n = (int) Mth.clamp(l * 4.2, 6, 150);
        for (int k = 0; k < 2; k++) for (int i = 0; i < n; i++) {
            double at = (i + 0.5) / n * l, turn = at * 1.85 - age * 0.62 + k * Math.PI;
            Vec3 out2 = side.scale(Math.cos(turn)).add(up.scale(Math.sin(turn)));
            Vec3 along = w.add(w.cross(out2).scale(-1.85 * round * 0.55)).normalize();
            Vec3 m = a.add(w.scale(at)).add(out2.scale(round)), flat = along.cross(out2);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 across = flat.scale(Math.cos(LEAN)).add(out2.scale(s * Math.sin(LEAN))), on = along.scale(Math.cos(LEAN)).add(out2.scale(s * Math.sin(LEAN)));
                face(out, pose, m, across.scale(bit * 1.15), on.scale(bit * 1.15), k == 0 ? one : two, 1, 1);
            }
        }
    }

    /**
     * What warns of something that comes through the air in a straight line: loose dashes that wind in on it and fall into place one after the
     * other, white, then pale red. When all of them lie in one hot line, it comes.
     *
     * @param eye  where it is looked at from, measured like the ends
     * @param done 0 as they appear, 1 as it comes
     */
    static void strands(PoseStack pose, MultiBufferSource buffers, Vec3 a, Vec3 b, Vec3 eye, float done, int seed) {
        Vec3 d = b.subtract(a);
        double l = d.length();
        if (l < 0.5) return;
        Vec3 w = d.scale(1 / l), side = w.cross(Math.abs(w.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(w);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        java.util.Random random = new java.util.Random(seed * 7919L);
        int n = (int) Mth.clamp(l * 3.3, 8, 130);
        double comes = Math.min(1, done * 8);
        for (int i = 0; i < n; i++) {
            double turn = random.nextDouble() * Math.PI * 2, far = 0.7 + random.nextDouble() * 1.7, late = random.nextDouble() * 0.35;
            double in = Mth.clamp((done - late) / (0.95 - late), 0, 1), x = in * in * (3 - 2 * in), r = far * (1 - x), at = turn + (1 - x) * 2.2, c = Math.cos(at), s = Math.sin(at);
            Vec3 m = a.add(w.scale((i + 0.5) * l / n)).add(side.scale(c * r)).add(up.scale(s * r));
            Vec3 along = w.add(side.scale(-s * r * 0.35)).add(up.scale(c * r * 0.35)).normalize(), flat = along.cross(m.subtract(eye));
            if (flat.lengthSqr() < 1.0E-6) continue;
            face(out, pose, m, flat.normalize().scale((0.05 + 0.03 * x) * comes), along.scale(0.22 * comes), x > 0.97 ? 0xFFE8D4 : x > 0.6 ? 0xFF7A5E : 0xFFFFFF, 1, 1);
        }
    }

    /** One smooth beam: a white core in a shell of colour that breathes a little. */
    static void beam(PoseStack pose, MultiBufferSource buffers, Vec3 a, Vec3 b, double wide, int colour, float age) {
        Vec3 d = b.subtract(a);
        double l = d.length();
        if (l < 0.05 || wide < 0.02) return;
        Vec3 w = d.scale(1 / l), side = w.cross(Math.abs(w.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(w), m = a.add(w.scale(l / 2));
        double shell = wide * (0.5 + 0.05 * Math.sin(age * 0.7));
        box(buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)), pose, m, w, side, up, wide * 0.24, wide * 0.24, l / 2, mix(colour, 0xFFFFFF, 0.8F), 1);
        box(buffers.getBuffer(RenderType.entityTranslucent(WHITE)), pose, m, w, side, up, shell, shell, l / 2, colour, 0.5F);
    }

    /** What it is made of: plain squares (0), the game's own splashes (1), or one stream of running water (2). */
    public static int jets = 0;
    private static final ResourceLocation[] DROPS = {new ResourceLocation("textures/particle/splash_0.png"), new ResourceLocation("textures/particle/splash_1.png"), new ResourceLocation("textures/particle/splash_2.png"), new ResourceLocation("textures/particle/splash_3.png")};
    private static final ResourceLocation RUNS = new ResourceLocation("textures/block/water_flow.png");

    /** Two sheets of running water that cross, one inside the other, twice; and squares that fly off the end. */
    private static void stream(PoseStack pose, MultiBufferSource buffers, Vec3 a, Vec3 b, double wide, int colour, float age) {
        Vec3 d = b.subtract(a);
        double l = d.length();
        Vec3 w = d.scale(1 / l), side = w.cross(Math.abs(w.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), up = side.cross(w);
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(RUNS));
        int n = (int) Mth.clamp(l * 1.5, 3, 40);
        for (int k = 0; k < 4; k++) {
            double turn = k * Math.PI / 4 + age * 0.05;
            Vec3 o = side.scale(Math.cos(turn)).add(up.scale(Math.sin(turn)));
            int c = k % 2 == 0 ? colour : mix(colour, 0xFFFFFF, 0.45F);
            for (int i = 0; i < n; i++) {
                double p = i / (double) n, q = (i + 1) / (double) n, r = (0.14 + 0.42 * p) * wide * (k % 2 == 0 ? 1 : 0.65), s = (0.14 + 0.42 * q) * wide * (k % 2 == 0 ? 1 : 0.65);
                Vec3 m = a.add(d.scale(p)), e = a.add(d.scale(q));
                float v = (float) (Mth.frac(p * l * 0.5 - age * 0.35) * 0.5 / 32), t = v + (float) (l / n * 0.5 / 32);
                Vec3[] all = {m.subtract(o.scale(r)), m.add(o.scale(r)), e.add(o.scale(s)), e.subtract(o.scale(s))};
                for (int j = 0; j < 4; j++) corner(out, pose, all[j].x, all[j].y, all[j].z, j == 1 || j == 2 ? 1 : 0, j > 1 ? t : v, c, 1, 0.85F);
            }
        }
    }

    /** A thick stream that starts narrow and swells; it takes a moment to get there and does not stand still. */
    static void jet(PoseStack pose, MultiBufferSource buffers, Vec3 a, Vec3 b, double wide, int colour, float age) {
        Vec3 d = b.subtract(a);
        double l = d.length();
        if (l < 0.05 || wide < 0.02) return;
        if (jets == 2) {
            stream(pose, buffers, a, b, wide, colour, age);
            return;
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        Quaternionf eye = Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation();
        int n = (int) Mth.clamp(l * 6.5, 14, 130);
        for (int i = 0; i < n; i++) {
            double f = Mth.frac(age * 0.95 / l + i / (double) n), r = (0.05 + f * 0.34) * wide;
            Vec3 at = a.add(d.scale(f)).add((rnd(i * 3) - 0.5) * r * 2, (rnd(i * 5) - 0.5) * r * 2, (rnd(i * 7) - 0.5) * r * 2);
            float s = (float) ((0.2 + f * 0.36) * wide * (0.8 + 0.4 * rnd(i * 11))) * (jets == 1 ? 1.25F : 0.72F);
            if (jets == 1) out = buffers.getBuffer(RenderType.entityCutoutNoCull(DROPS[i % DROPS.length]));
            float light = 0.78F + 0.22F * (float) rnd(i * 13);
            int c = i % 6 == 0 ? mix(colour, 0xFFFFFF, 0.75F) : mix(0, colour, light);
            Vector3f[] p = {new Vector3f(-s, -s, 0), new Vector3f(s, -s, 0), new Vector3f(s, s, 0), new Vector3f(-s, s, 0)};
            float[] u = {0, 1, 1, 0}, v = {1, 1, 0, 0};
            for (int k = 0; k < 4; k++) {
                p[k].rotate(eye).add((float) at.x, (float) at.y, (float) at.z);
                corner(out, pose, p[k].x, p[k].y, p[k].z, u[k], v[k], c, 1, 1);
            }
        }
    }

    /** A ball of the same stuff: squares tumbling through each other round something white. */
    static void orb(PoseStack pose, MultiBufferSource buffers, Vec3 at, double r, int one, int two, float age) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        for (int k = 0; k < 7; k++) {
            Quaternionf q = new Quaternionf().rotateXYZ(age * (0.11F + 0.05F * k) + k * 1.3F, age * (0.16F - 0.07F * k) + k * 2.1F, k * 0.8F);
            double h = r * (k < 2 ? 0.63 : 0.65);
            box(out, pose, at, turned(q, 0, 0, 1), turned(q, 1, 0, 0), turned(q, 0, 1, 0), h, h, h, k < 2 ? 0xFFFFFF : k % 2 == 0 ? two : one);
        }
        for (int k = 0; k < 7; k++) {                               // bits of it going round
            double a = age * (0.2 + 0.03 * k) + k * 0.9, b = k * 2.4 + age * 0.05, far = r * (1.25 + 0.2 * Math.sin(age * 0.3 + k));
            Vec3 w = new Vec3(Math.cos(a) * Math.cos(b), Math.sin(b), Math.sin(a) * Math.cos(b)), s = w.cross(new Vec3(0.3, 0.9, 0.2)).normalize();
            box(out, pose, at.add(w.scale(far)), w, s, s.cross(w), r * 0.09, r * 0.09, r * 0.09, k % 2 == 0 ? two : one);
        }
    }

    private static Vec3 turned(Quaternionf q, float x, float y, float z) {
        Vector3f v = q.transform(new Vector3f(x, y, z));
        return new Vec3(v.x, v.y, v.z);
    }

    static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255), g = (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255), bl = (int) Mth.lerp(t, a & 255, b & 255);
        return r << 16 | g << 8 | bl;
    }

    private static double rnd(int i) {
        return Mth.frac(Math.sin(i * 12.9898 + 4.1) * 43758.5453);
    }

    /** A box round this point: w along it, s and u its sides; half as long, wide and high as it is. */
    private static void box(VertexConsumer out, PoseStack pose, Vec3 at, Vec3 w, Vec3 s, Vec3 u, double hs, double hu, double hw, int colour) {
        box(out, pose, at, w, s, u, hs, hu, hw, colour, 1);
    }

    private static void box(VertexConsumer out, PoseStack pose, Vec3 at, Vec3 w, Vec3 s, Vec3 u, double hs, double hu, double hw, int colour, float alpha) {
        Vec3 a = s.scale(hs), b = u.scale(hu), c = w.scale(hw);
        Vec3[][] sides = {{a, b}, {a.scale(-1), b}, {b, a}, {b.scale(-1), a}};
        for (int i = 0; i < 4; i++) face(out, pose, at.add(sides[i][0]), sides[i][1], c, colour, SHADES[i], alpha);
        face(out, pose, at.add(c), a, b, colour, 0.9F, alpha);
        face(out, pose, at.subtract(c), a, b, colour, 0.9F, alpha);
    }

    private static void face(VertexConsumer out, PoseStack pose, Vec3 m, Vec3 a, Vec3 b, int colour, float shade, float alpha) {
        Vec3[] p = {m.subtract(a).subtract(b), m.add(a).subtract(b), m.add(a).add(b), m.subtract(a).add(b)};
        for (int k = 0; k < 4; k++) corner(out, pose, p[k].x, p[k].y, p[k].z, k == 1 || k == 2 ? 1 : 0, k > 1 ? 1 : 0, colour, shade, alpha);
    }

    private static void corner(VertexConsumer out, PoseStack pose, double x, double y, double z, float u, float v, int colour, float shade, float alpha) {
        out.vertex(pose.last().pose(), (float) x, (float) y, (float) z).color(Math.min(1, (colour >> 16 & 255) / 255F * shade), Math.min(1, (colour >> 8 & 255) / 255F * shade), Math.min(1, (colour & 255) / 255F * shade), alpha)
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(15728880).normal(pose.last().normal(), 0, 1, 0).endVertex();
    }
}
