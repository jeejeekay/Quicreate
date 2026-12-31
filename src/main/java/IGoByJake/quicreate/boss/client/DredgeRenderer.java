package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.BossMove.Stage;
import IGoByJake.quicreate.boss.dredge.SerpentBody;
import IGoByJake.quicreate.boss.dredge.Dredge;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

/** Draws the head, every segment along the body, and the weld beam. */
public class DredgeRenderer extends EntityRenderer<Dredge> {
    private static final ResourceLocation HEAD = tex("head"), HEAD_GLOW = tex("head_glow"), SEGMENT = tex("segment"), SEGMENT_GLOW = tex("segment_glow"),
            TAIL = tex("tail"), TAIL_GLOW = tex("tail_glow");
    private final ModelPart head, segment, tail;
    private final ModelPart[] petals = new ModelPart[3], fins = new ModelPart[2];

    public DredgeRenderer(EntityRendererProvider.Context context) {
        super(context);
        head = context.bakeLayer(ClientSetup.DREDGE_HEAD);
        segment = context.bakeLayer(ClientSetup.DREDGE_SEGMENT);
        tail = context.bakeLayer(ClientSetup.DREDGE_TAIL);
        ModelPart h = head.getChild("head");
        for (int i = 0; i < 3; i++) petals[i] = h.getChild("arm" + i).getChild("petal" + i);
        fins[0] = h.getChild("fin_l");
        fins[1] = h.getChild("fin_r");
        shadowRadius = 0;
    }

    private static ResourceLocation tex(String name) {
        return Bosses.id("textures/entity/boss/dredge_" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(Dredge e) {
        return HEAD;
    }

    @Override
    public void render(Dredge e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!e.body.ready() || e.getHealth() <= 0) return;              // gone: or all of it would be there again for a blink, red
        Vec3 origin = e.getPosition(partial), centre = origin.add(0, 1, 0);
        int overlay = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(e.hurtTime > 0));
        int shown = SerpentBody.SEGMENTS;                               // dying: it goes off from the tail
        if (e.doing("death") && e.stage() != Stage.WINDUP) shown = e.stage() == Stage.RECOVER ? 0 : (int) Math.ceil(SerpentBody.SEGMENTS * (1 - e.stageProgress(partial)));
        float age = e.tickCount + partial;
        for (int i = 0; i < shown; i++) {
            Vec3 at = e.body.at(i, partial), way = e.body.heading(i, centre, partial);
            boolean last = i == SerpentBody.SEGMENTS - 1;
            float size = (last ? 1.1F : 1.32F - 0.36F * i / SerpentBody.SEGMENTS) * (1 + i % 3 * 0.006F);         // tapers
            float heat = 0.65F + 0.35F * Mth.sin(age * 0.35F - i * 0.8F);                // a pulse of heat running down it
            piece(e, last ? tail : segment, last ? TAIL : SEGMENT, last ? TAIL_GLOW : SEGMENT_GLOW, pose, buffers, at.subtract(origin), at,
                    (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.asin(Mth.clamp(way.y, -1, 1)), size, overlay, heat);
        }
        if (e.beam() == Dredge.FIRING) Beams.rope(pose, buffers, centre.subtract(origin).add(e.getViewVector(partial).scale(1.5)), e.beamEnd().subtract(origin), 0.5, 0xFF3A14, 0xFFC24A, age, 0);
        float aimed = e.aimed(partial);
        if (aimed >= 0) Beams.strands(pose, buffers, centre.subtract(origin).add(e.getViewVector(partial).scale(1.5)), e.aimsAt(partial).subtract(origin), entityRenderDispatcher.camera.getPosition().subtract(origin), aimed, e.getId());
        double orb = e.orbSize(partial);
        if (orb > 0) Beams.orb(pose, buffers, centre.subtract(origin).add(e.getViewVector(partial).scale(1.7 + 0.35 * orb)), 0.75 * orb * (1 + 0.05 * Mth.sin(age * 1.4F)), 0xFF5A14, 0xFFC24A, age);
        float jaw = jaw(e, partial, age);
        for (int i = 0; i < 3; i++) petals[i].xRot = petals[i].getInitialPose().xRot - jaw * 1.15F;
        for (int i = 0; i < 2; i++) fins[i].zRot = fins[i].getInitialPose().zRot + (i == 0 ? 1 : -1) * (jaw * 0.25F + Mth.sin(age * 0.2F) * 0.06F);
        head.getChild("head").zRot = drilling(e) ? age * 0.9F : e.doing("constrict") && e.stage() != Stage.RECOVER ? age * 0.65F : 0;
        Vec3 nose = e.nose(partial);
        float pitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(nose.y, -1, 1)));
        if (e.doing("death") && e.stage() == Stage.RECOVER && e.stageTicks() < Dredge.FALLS) pitch = -Dredge.flip(e.stageTicks() + partial);       // right over itself: no pitch of an entity's can say that
        piece(e, head, HEAD, HEAD_GLOW, pose, buffers, centre.subtract(origin), centre,
                (float) Math.toDegrees(Math.atan2(-nose.x, nose.z)), pitch * Mth.DEG_TO_RAD, 1.3F, overlay, 0.8F + 0.2F * Mth.sin(age * 0.5F));
    }

    /** The petals close to a point and spin when it is going through something. */
    private static boolean drilling(Dredge e) {
        return e.doing("bomb") && e.stage() == Stage.ACTIVE || (e.doing("breach") && e.stageTicks() < 9 || e.doing("launch") || e.doing("burrow") || e.doing("sink")) && e.stage() == Stage.ACTIVE || e.doing("stitch");
    }

    private static float jaw(Dredge e, float partial, float age) {
        if (e.asleep() || drilling(e)) return 0;
        if (e.doing("constrict") && e.stage() != Stage.RECOVER) return 0.55F + Mth.sin(age * 1.9F) * 0.05F;
        if (e.doing("ball") && e.stage() != Stage.RECOVER) return Math.min(1.15F, 0.2F + (e.stage() == Stage.ACTIVE ? 1 : e.stageProgress(partial) * 3)) + Mth.sin(age * 2.6F) * 0.04F;
        if (e.doing("spin") && (e.stage() == Stage.ACTIVE || e.stage() == Stage.WINDUP && e.stageTicks() > 16)) return 0.95F + Mth.sin(age * 2.6F) * 0.05F;
        if (e.doing("breach") && e.stage() != Stage.WINDUP) return 1.15F + Mth.sin(age * 2.6F) * 0.04F;
        if (e.beam() != Dredge.NO_BEAM) return e.beam() == Dredge.AIMING ? 0.45F : 0.8F + Mth.sin(age * 3) * 0.05F;
        float p = e.stageProgress(partial);
        if (e.doing("rise")) {
            float t = e.stageTicks() + partial;
            if (e.stage() != Stage.ACTIVE) return 0;
            return t < Dredge.ROARS ? Mth.lerp(Mth.clamp((t - Dredge.OPENS) / 6, 0, 1), 0, 0.85F) : t < Dredge.SHUTS ? Math.min(1.1F, 0.85F + (t - Dredge.ROARS) * 0.1F) + Mth.sin(age * 2.2F) * 0.08F : Math.max(0, 1.1F - (t - Dredge.SHUTS) * 0.25F);
        }
        if (e.doing("death") && e.stage() == Stage.RECOVER) {      // falls with it half shut, bites the ground, lies there, and opens wide to burn
            float t = e.stageTicks() + partial - Dredge.FALLS;
            return t < 0 ? Mth.lerp(1 + t / Dredge.FALLS, 0.9F, 0.35F) : t < 10 ? Mth.lerp(t / 10, 1.25F, 0.6F) : t < 24 ? Mth.lerp(Math.min(1, (t - 10) / 5), 0.6F, 0.2F)
                    : t < 56 ? Math.min(1.2F, 0.2F + (t - 24) * 0.4F) + Mth.sin(age * 3) * 0.05F : Math.max(0.1F, 1.2F - (t - 56) * 0.18F);
        }
        if (e.doing("overheat") || e.doing("death")) return 0.9F + Mth.sin(age * 2.2F) * 0.1F;
        if (e.doing("snap")) return e.stage() == Stage.WINDUP ? p * 1.1F : e.stage() == Stage.ACTIVE ? Math.max(0, 1.1F - p * 2.2F) : 0;
        if (e.doing("thrash")) return 0.35F + Mth.sin(age * 0.8F) * 0.3F;
        return 0.14F + Mth.sin(age * 0.12F) * 0.08F;
    }

    private void piece(Dredge e, ModelPart model, ResourceLocation texture, ResourceLocation glow, PoseStack pose, MultiBufferSource buffers, Vec3 offset, Vec3 at,
                       float yaw, float pitch, float size, int overlay, float heat) {
        pose.pushPose();
        pose.translate(offset.x, offset.y, offset.z);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.scale(-size, -size, size);
        pose.mulPose(Axis.XP.rotation(pitch));
        BlockPos p = BlockPos.containing(at);
        int light = LightTexture.pack(Math.max(7, e.level().getBrightness(LightLayer.BLOCK, p)), e.level().getBrightness(LightLayer.SKY, p));
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay);
        model.render(pose, buffers.getBuffer(RenderType.eyes(glow)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, heat, heat, heat, 1);
        pose.popPose();
    }
}
