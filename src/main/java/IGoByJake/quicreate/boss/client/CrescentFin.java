package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

import java.util.Map;
import java.util.WeakHashMap;

/** The Crescent Fin on somebody's back: two flat sheets, like an elytra's. Folded they hang down like a cape; as soon as it glides they are one great crescent. Only loaded with Curios. */
public final class CrescentFin implements ICurioRenderer {
    private static final ResourceLocation SHEET = Bosses.id("textures/entity/crescent_fin.png");
    /** How far open they are on each back, and when that was. */
    private final Map<LivingEntity, float[]> open = new WeakHashMap<>();

    static void register() {
        CuriosRendererRegistry.register(Bosses.CRESCENT_FIN.get(), CrescentFin::new);
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot, PoseStack pose, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, float swing, float amount, float partial, float age, float yaw, float pitch) {
        LivingEntity who = slot.entity();
        float[] was = open.computeIfAbsent(who, e -> new float[]{0, age});
        float gone = Mth.clamp(age - was[1], 0, 10);
        was[0] = Mth.clamp(was[0] + (who.isFallFlying() ? 0.16F : -0.12F) * gone, 0, 1);
        was[1] = age;
        float s = was[0] * was[0] * (3 - 2 * was[0]), step = (1 - s) * amount * 9;
        int lit = LightTexture.pack(Math.max(LightTexture.block(light), (int) (5 + 9 * s)), LightTexture.sky(light));
        VertexConsumer into = buffers.getBuffer(RenderType.entityCutoutNoCull(SHEET));
        pose.pushPose();
        ICurioRenderer.translateIfSneaking(pose, who);
        ICurioRenderer.rotateIfSneaking(pose, who);
        pose.mulPose(Axis.ZP.rotationDegrees(180));                 // from here up is up, and forward is away from the back
        for (int side = 1; side >= -1; side -= 2) {
            pose.pushPose();
            pose.translate(side * Mth.lerp(s, 0.06F, 0), Mth.lerp(s, -0.12F, -0.2F), Mth.lerp(s, 0.17F, 0.2F) + (side > 0 ? 0.012F : 0));
            pose.mulPose(Axis.XP.rotationDegrees(-20 * s - step));  // the rim a little off the back, as an elytra's: so whoever flies behind sees a crescent and not a line
            pose.mulPose(Axis.YP.rotationDegrees(-side * (Mth.lerp(s, 8, 6) + s * 4 * Mth.sin(age * 0.18F))));
            pose.mulPose(Axis.ZP.rotationDegrees(-side * Mth.lerp(s, 44, 0)));
            float k = Mth.lerp(s, 0.62F, 1), wide = side * 2 * k, top = 0.5F * k, low = -1.5F * k;   // sixteen dots to the block, like the skin it hangs on
            sheet(into, pose.last(), wide, top, low, lit);
            pose.popPose();
        }
        pose.popPose();
    }

    /** One wing: a single flat sheet, no thicker than paper, seen from both sides. */
    private static void sheet(VertexConsumer into, PoseStack.Pose at, float tip, float top, float low, int light) {
        dot(into, at, 0, low, 0, 0, light);
        dot(into, at, tip, low, 1, 0, light);
        dot(into, at, tip, top, 1, 1, light);
        dot(into, at, 0, top, 0, 1, light);
    }

    private static void dot(VertexConsumer into, PoseStack.Pose at, float x, float y, float u, float v, int light) {
        into.vertex(at.pose(), x, y, 0).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(at.normal(), 0, 0, 1).endVertex();
    }
}
