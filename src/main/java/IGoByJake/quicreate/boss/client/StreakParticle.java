package IGoByJake.quicreate.boss.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A dart of light: stretched along its flight, white at first, cooling to a colour of its own as it slows. For the roar a boss begins with. */
public class StreakParticle extends TextureSheetParticle {
    private final int hue;

    protected StreakParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, int hue, net.minecraft.client.renderer.texture.TextureAtlasSprite sprite) {
        super(level, x, y, z);
        setSprite(sprite);
        this.hue = hue;
        xd = vx;
        yd = vy;
        zd = vz;
        lifetime = 14 + random.nextInt(14);
        gravity = 0.25F;
        friction = 0.93F;
        hasPhysics = false;
        quadSize = 0.07F + random.nextFloat() * 0.06F;
    }

    @Override
    public void render(VertexConsumer out, Camera camera, float partial) {
        Vec3 c = camera.getPosition();
        Vector3f at = new Vector3f((float) (Mth.lerp(partial, xo, x) - c.x), (float) (Mth.lerp(partial, yo, y) - c.y), (float) (Mth.lerp(partial, zo, z) - c.z));
        Vector3f way = new Vector3f((float) xd, (float) yd, (float) zd);
        float speed = way.length();
        if (speed < 1.0E-3F) return;
        way.div(speed);
        Vector3f side = new Vector3f(way).cross(at);
        if (side.lengthSquared() < 1.0E-6F) return;
        side.normalize().mul(quadSize * (this.age < lifetime * 0.6F ? 1.15F : 0.7F));
        Vector3f tail = new Vector3f(way).mul(-(0.16F + speed * 1.1F)).add(at);
        float age = (int) ((this.age + partial) / lifetime * 4) / 4F, a = 1;     // in steps, and never see-through: like the game's own
        float w = Mth.clamp(1.45F - age * 2.6F, 0, 1), dim = 1 - 0.45F * age;     // white, then its own colour, then half as bright
        float r = Mth.lerp(w, (hue >> 16 & 255) / 255F * dim, 1), g = Mth.lerp(w, (hue >> 8 & 255) / 255F * dim, 1), b = Mth.lerp(w, (hue & 255) / 255F * dim, 1);
        Vector3f[] p = {new Vector3f(tail).sub(side), new Vector3f(tail).add(side), new Vector3f(at).add(side), new Vector3f(at).sub(side)};
        float[] u = {getU0(), getU0(), getU1(), getU1()}, v = {getV0(), getV1(), getV1(), getV0()};
        for (int i = 0; i < 4; i++) corner(out, p[i], u[i], v[i], r, g, b, a);
        for (int i = 3; i >= 0; i--) corner(out, p[i], u[i], v[i], r, g, b, a);       // seen from behind too
    }

    private static void corner(VertexConsumer out, Vector3f p, float u, float v, float r, float g, float b, float a) {
        out.vertex(p.x, p.y, p.z).uv(u, v).color(r, g, b, a).uv2(15728880).endVertex();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }
}
