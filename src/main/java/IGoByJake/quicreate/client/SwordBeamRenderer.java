package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.entity.SwordBeamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The master sword's beam: a glowing crescent that spins like a chakram as it flies. PITCH, YAW and ROLL tilt the
 * whole disc; the spin is applied inside that tilt, so it always turns around its own axis.
 */
public class SwordBeamRenderer extends EntityRenderer<SwordBeamEntity> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(Quicreate.MODID, "textures/entity/sword_beam.png");

    private static final float HALF_SIZE = 0.75F;      // blocks
    private static final float SPIN = -90.0F;          // degrees per tick; negative turns the other way
    private static final float PITCH = -19.0F;         // 0 = lying flat along the flight path, -90 = facing the thrower
    private static final float YAW = 0.0F;
    private static final float ROLL = -59.0F;
    private static final float SPLIT = 1.0F;           // degrees; the two blades lean this far toward and away from the thrower
    private static final float HIDE_UNTIL = 1.4F;      // ticks; not drawn while it is still in the thrower's face

    public SwordBeamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SwordBeamEntity beam) {
        return TEXTURE;
    }

    @Override
    public void render(SwordBeamEntity beam, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = beam.tickCount - 1 + partial;      // ticks of flight drawn so far
        Vec3 motion = beam.getDeltaMovement();
        if (age < HIDE_UNTIL - 1 || motion.lengthSqr() < 1.0E-4) {
            return;
        }
        Vec3 dir = motion.normalize();
        float grow = Mth.clamp(0.45F + age * 0.25F, 0, 1);
        float fade = Mth.clamp((SwordBeamEntity.LIFETIME - age) / 3.0F, 0, 1);

        // Not the "emissive" type: that one writes no depth, so water and ice behind the beam were drawn over it.
        // This one does, and the full-bright light below gives the same glow.
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        // Lit as if facing straight up whatever its angle, so the glow doesn't flicker as it turns.
        Matrix3f normal = new Matrix3f(pose.last().normal());

        pose.pushPose();
        pose.translate(0, beam.getBbHeight() / 2, 0);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(dir.x, dir.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.asin(Mth.clamp(dir.y, -1, 1))));   // +z is now the flight path
        // Two blades crossing at the centre, one leaning SPLIT toward the thrower and one away.
        blade(pose, normal, buffer, -SPLIT, age, HALF_SIZE * grow, fade);
        blade(pose, normal, buffer, SPLIT, age, HALF_SIZE * grow, fade);
        pose.popPose();
        super.render(beam, yaw, partial, pose, buffers, light);
    }

    private static void blade(PoseStack pose, Matrix3f normal, VertexConsumer buffer, float lean, float age, float s, float alpha) {
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(lean));
        pose.mulPose(Axis.YP.rotationDegrees(YAW));
        pose.mulPose(Axis.ZP.rotationDegrees(ROLL));
        pose.mulPose(Axis.XP.rotationDegrees(PITCH));
        pose.mulPose(Axis.YP.rotationDegrees(-SPIN * age));
        Matrix4f at = pose.last().pose();
        vertex(at, normal, buffer, -s, 0, -s, 0, 0, alpha);
        vertex(at, normal, buffer, -s, 0, s, 0, 1, alpha);
        vertex(at, normal, buffer, s, 0, s, 1, 1, alpha);
        vertex(at, normal, buffer, s, 0, -s, 1, 0, alpha);
        pose.popPose();
    }

    private static void vertex(Matrix4f at, Matrix3f normal, VertexConsumer buffer, float x, float y, float z, float u, float v, float alpha) {
        buffer.vertex(at, x, y, z).color(1.0F, 1.0F, 1.0F, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(normal, 0, 1, 0).endVertex();
    }
}
