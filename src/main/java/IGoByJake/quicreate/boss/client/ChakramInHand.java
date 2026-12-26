package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * The Moon Chakram in somebody's hand, and only there (models/item/moon_chakram.json asks for this in the four ways a hand holds it): the
 * flat ring, and its little moon turning in the middle. Everywhere else, and while it is out, it is its flat picture.
 */
public final class ChakramInHand extends BlockEntityWithoutLevelRenderer {
    static final ResourceLocation HELD = Bosses.id("item/moon_chakram_held");
    private static final ResourceLocation SKIN = LooseRenderer.texture("things"), GLOW = LooseRenderer.texture("things_glow");
    private static ChakramInHand only;
    private ModelPart moon;

    private ChakramInHand() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    /** What the item says of itself on a client. */
    public static IClientItemExtensions of() {
        return new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (only == null) only = new ChakramInHand();
                return only;
            }
        };
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext how, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);                             // the ring has no way of being held of its own: that is done already
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, mc.getModelManager().getModel(HELD));
        if (moon == null) moon = mc.getEntityModels().bakeLayer(ClientSetup.THINGS).getChild("moonorb");
        float t = (Util.getMillis() % 1_000_000) / 50F;
        pose.mulPose(Axis.ZP.rotationDegrees(t * 6));
        pose.mulPose(Axis.YP.rotationDegrees(t * 9));
        pose.mulPose(Axis.XP.rotationDegrees(25));
        pose.scale(0.36F, 0.36F, 0.36F);
        moon.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), light, overlay);
        moon.render(pose, buffers.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.55F, 0.55F, 0.55F, 1);
        pose.popPose();
    }
}
