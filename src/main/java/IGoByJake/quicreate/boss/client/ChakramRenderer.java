package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.body.Pieces;
import IGoByJake.quicreate.boss.entity.Chakram;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The ring spins flat in the way it flies, with the little moon hanging still in its middle. */
public class ChakramRenderer extends LooseRenderer<Chakram> {
    static final ResourceLocation RING = Bosses.id("item/moon_chakram_ring");
    private final ItemStack stack = new ItemStack(Bosses.MOON_CHAKRAM.get());

    public ChakramRenderer(EntityRendererProvider.Context context) {
        super(context, ClientSetup.THINGS, "things", 0.3F);
    }

    @Override
    protected void pieces(Chakram e, float partial, float age, Pieces.Sink out) {
        e.draw(partial, age, out);
    }

    @Override
    public void render(Chakram e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(e, yaw, partial, pose, buffers, light);
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(0, e.getBbHeight() / 2, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yRotO, e.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(90 + Mth.lerp(partial, e.xRotO, e.getXRot())));
        pose.mulPose(Axis.ZP.rotationDegrees((e.tickCount + partial) * 52));
        pose.scale(1.7F, 1.7F, 1.7F);
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, LightTexture.pack(Math.max(12, LightTexture.block(light)), LightTexture.sky(light)), OverlayTexture.NO_OVERLAY, mc.getModelManager().getModel(RING));
        pose.popPose();
    }
}
