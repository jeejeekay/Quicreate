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
import net.minecraft.world.phys.Vec3;

/**
 * Its two blades, one on either side of the little moon, spinning flat in the way it flies; the grip stays in the hand. They come apart as they
 * leave it, and draw together again as they come home, with echoes of themselves behind them.
 */
public class ChakramRenderer extends LooseRenderer<Chakram> {
    /** One blade as it lies in the whole thing, the upper left one; the other is the same turned half round. Then its echoes, each fainter. */
    static final ResourceLocation[] BLADES = {Bosses.id("item/moon_chakram_blade"), Bosses.id("item/moon_chakram_echo_1"), Bosses.id("item/moon_chakram_echo_2"), Bosses.id("item/moon_chakram_echo_3")};
    /** How far each blade goes out from its place, against the size of the picture; how far it turns in a tick; how many ticks lie between two echoes. */
    private static final float APART = 0.23F, TURNS = 52, LATE = 0.45F;
    /** Every echo stands that much wider than the one before it: whoever threw it sees it from straight ahead, and would see none of them otherwise. */
    private static final float WIDER = 0.4F;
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
        float age = e.tickCount + partial, open;
        if (e.moon()) {                                             // out they go, a little too far, and settle
            float x = Math.min(1, age / 5) - 1;
            open = 1 + 2.4F * x * x * x + 1.4F * x * x;
        } else open = Mth.clamp((float) (e.home(partial) - 1.5) / 9, 0, 1);
        int lit = LightTexture.pack(Math.max(12, LightTexture.block(light)), LightTexture.sky(light));
        if (!e.moon()) for (int i = BLADES.length - 1; i > 0; i--) {
            Vec3 back = e.getDeltaMovement().scale(-LATE * i);
            if (e.homeward() > LATE * i) blades(e, BLADES[i], back, age - LATE * i, partial, open * (1 + WIDER * i), pose, buffers, LightTexture.FULL_BRIGHT);
        }
        blades(e, BLADES[0], Vec3.ZERO, age, partial, open, pose, buffers, lit);
    }

    private void blades(Chakram e, ResourceLocation which, Vec3 off, float age, float partial, float open, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(off.x, off.y + e.getBbHeight() / 2, off.z);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, e.yRotO, e.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(90 + Mth.lerp(partial, e.xRotO, e.getXRot())));
        pose.mulPose(Axis.ZP.rotationDegrees(age * TURNS));
        pose.scale(1.25F, 1.25F, 1.25F);
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(180 * i));
            pose.translate(-APART * open, APART * open, 0);
            mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, mc.getModelManager().getModel(which));
            pose.popPose();
        }
        pose.popPose();
    }
}
