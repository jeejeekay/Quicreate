package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.turbine.TurbineBlock;
import IGoByJake.quicreate.turbine.TurbineBlockEntity;
import IGoByJake.quicreate.turbine.TurbineContent;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/** What moves and glows on the Rocket Turbine: fan, compressor and turbine wheel, the burners, and the flame that strikes the heat pipe's plate. */
public class TurbineRenderer extends SafeBlockEntityRenderer<TurbineBlockEntity> {
    private static final ResourceLocation FLAME = new ResourceLocation(Quicreate.MODID, "textures/entity/turbine_flame.png");
    private static final String[] HEAT = {"off", "fuel", "cryo"};
    private static final int ROUND = 12;
    /** The flame's outline, pixels along and pixels wide: hardly burning, and at full rate, when it spreads over the plate and back. */
    private static final float[][] LOW = {{36.4F, 1.9F}, {37.6F, 2.1F}, {38.8F, 1.9F}, {39.8F, 1.5F}, {40.6F, 1}, {41.2F, 0.5F}, {41.6F, 0.05F}},
            FULL = {{36.4F, 2.6F}, {39.5F, 3.6F}, {42.7F, 3.8F}, {44.1F, 4.8F}, {44.6F, 6.7F}, {44.1F, 8.6F}, {42.5F, 10}};

    private static PartialModel rotor;
    private static final PartialModel[] GLOW = new PartialModel[3], WHEEL = new PartialModel[3];

    public TurbineRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** From the mod's constructor, client only: the models have to be known before any are loaded. */
    public static void init(IEventBus modBus) {
        rotor = model("rotor");
        for (int i = 0; i < 3; i++) {
            GLOW[i] = model("glow_" + HEAT[i]);
            WHEEL[i] = model("wheel_" + HEAT[i]);
        }
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(TurbineContent.TURBINE_BE.get(), TurbineRenderer::new));
    }

    private static PartialModel model(String name) {
        return PartialModel.of(new ResourceLocation(Quicreate.MODID, "block/rocket_turbine/" + name));
    }

    @Override
    protected void renderSafe(TurbineBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        Direction facing = state.getValue(TurbineBlock.HORIZONTAL_FACING);
        float seen = be.seen(partial);
        int heat = seen < 0.02F ? 0 : be.cryo() ? 2 : 1;
        VertexConsumer out = buffers.getBuffer(RenderType.cutoutMipped());
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));         // the models face north
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotation(KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), facing.getAxis()) * facing.getOpposite().getAxisDirection().getStep()));
        pose.translate(-0.5, -0.5, -0.5);
        CachedBuffers.partial(rotor, state).light(light).renderInto(pose, out);
        glowing(WHEEL[heat], state, heat, light).renderInto(pose, out);
        pose.popPose();
        pose.translate(-0.5, -0.5, -0.5);
        glowing(GLOW[heat], state, heat, light).renderInto(pose, out);
        if (heat > 0) flame(be, pose, buffers.getBuffer(RenderType.entityCutoutNoCull(FLAME)), seen, heat - 1, partial);
        pose.popPose();
    }

    private static SuperByteBuffer glowing(PartialModel model, BlockState state, int heat, int light) {
        SuperByteBuffer b = CachedBuffers.partial(model, state);
        if (heat > 0) return b.light(LightTexture.FULL_BRIGHT).<SuperByteBuffer>disableDiffuse();
        return b.light(light);
    }

    private static void flame(TurbineBlockEntity be, PoseStack pose, VertexConsumer out, float seen, int fuel, float partial) {
        float time = be.getLevel().getGameTime() % 1600 + partial;
        int frame = (int) (time * 0.85F) % 16;
        float u0 = frame % 8 / 8F, v0 = fuel * 0.5F + frame / 8 * 0.25F, flicker = 1 + 0.05F * Mth.sin(time * 1.9F) + 0.03F * Mth.sin(time * 3.7F);
        float full = Mth.clamp(seen * 1.15F - 0.1F, 0, 1), all = 0;
        float[] z = new float[7], r = new float[7], along = new float[7];
        for (int i = 0; i < 7; i++) {
            z[i] = Mth.lerp(full, LOW[i][0], FULL[i][0]) / 16;
            r[i] = Mth.lerp(full, LOW[i][1], FULL[i][1]) / 16 * (i == 0 ? 1 : flicker);
            if (i > 0) along[i] = all += (float) Math.hypot(z[i] - z[i - 1], r[i] - r[i - 1]);
        }
        PoseStack.Pose p = pose.last();
        for (int i = 0; i < 6; i++) ring(p, out, z[i], r[i], z[i + 1], r[i + 1], u0, v0 + along[i] / all * 0.249F, v0 + along[i + 1] / all * 0.249F);
        ring(p, out, z[0], r[0] * 0.6F, z[2], r[2] * 0.55F, u0, v0, v0 + 0.02F);           // the white of it, seen through the holes
    }

    private static void ring(PoseStack.Pose p, VertexConsumer out, float z0, float r0, float z1, float r1, float u, float va, float vb) {
        for (int k = 0; k < ROUND; k++) {
            float a = Mth.TWO_PI * k / ROUND, b = Mth.TWO_PI * (k + 1) / ROUND, ua = u + k / (ROUND * 8F) * 0.998F, ub = u + (k + 1) / (ROUND * 8F) * 0.998F;
            corner(p, out, a, r0, z0, ua, va);
            corner(p, out, b, r0, z0, ub, va);
            corner(p, out, b, r1, z1, ub, vb);
            corner(p, out, a, r1, z1, ua, vb);
        }
    }

    private static void corner(PoseStack.Pose p, VertexConsumer out, float a, float r, float z, float u, float v) {
        out.vertex(p.pose(), 0.5F + Mth.cos(a) * r, 0.5F + Mth.sin(a) * r, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(p.normal(), 0, 1, 0).endVertex();
    }

    @Override
    public boolean shouldRenderOffScreen(TurbineBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
