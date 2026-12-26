package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

import java.util.Map;
import java.util.WeakHashMap;

/** The Crescent Fin on somebody's back: folded, two horns that hang down like a cape, and one great crescent as soon as it glides. Only loaded with Curios. */
public final class CrescentFin implements ICurioRenderer {
    static final ResourceLocation HALF = Bosses.id("item/crescent_fin_half");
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
        Minecraft mc = Minecraft.getInstance();
        BakedModel half = mc.getModelManager().getModel(HALF);
        int lit = LightTexture.pack(Math.max(LightTexture.block(light), (int) (5 + 9 * s)), LightTexture.sky(light));
        pose.pushPose();
        ICurioRenderer.translateIfSneaking(pose, who);
        ICurioRenderer.rotateIfSneaking(pose, who);
        pose.translate(0, Mth.lerp(s, 0.06F, 0.16F), Mth.lerp(s, 0.17F, 0.2F));
        pose.mulPose(Axis.ZP.rotationDegrees(180));                 // from here up is up
        pose.mulPose(Axis.XP.rotationDegrees(-20 * s));             // the horns a little off the back, so that whoever flies behind sees a crescent and not a line
        for (int side = 1; side >= -1; side -= 2) {
            pose.pushPose();
            if (side < 0) pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.mulPose(Axis.YP.rotationDegrees(side * (Mth.lerp(s, 9, -4) + s * 4 * Mth.sin(age * 0.18F) + step)));
            pose.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(s, 16, -6)));
            pose.mulPose(Axis.XP.rotationDegrees(180));             // the horns down, the light rim to the feet
            float k = Mth.lerp(s, 0.72F, 2.0F);
            pose.scale(k, k, k);
            pose.translate(0.5, 0.5 - 6 / 32.0, side * 0.012);
            mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, lit, OverlayTexture.NO_OVERLAY, half);
            pose.popPose();
        }
        pose.popPose();
    }
}
