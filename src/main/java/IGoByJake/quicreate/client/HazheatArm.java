package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.caves.HazheatSuit;
import IGoByJake.quicreate.caves.HazheatSuitItem;
import earth.terrarium.adastra.client.models.armor.SpaceSuitModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Hazheat Space Suit's sleeve on the first-person arm. Ad Astra hides the normal arm for every space suit
 * chestplate and redraws it only for its own suits, so with the hazheat chestplate on the arm vanished. This draws
 * the arm (skin and sleeve) and the suit's arm, the way Ad Astra does for its suits, before Ad Astra's code runs.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID, value = Dist.CLIENT)
public final class HazheatArm {

    private HazheatArm() {
    }

    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (!(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof HazheatSuitItem)) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) return;
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        model.attackTime = 0.0F;
        model.crouching = false;
        model.swimAmount = 0.0F;
        model.setupAnim(player, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        ModelPart arm = right ? model.rightArm : model.leftArm;
        ModelPart sleeve = right ? model.rightSleeve : model.leftSleeve;
        arm.xRot = 0.0F;
        sleeve.xRot = 0.0F;
        var pose = event.getPoseStack();
        var buffers = event.getMultiBufferSource();
        int light = event.getPackedLight();
        arm.render(pose, buffers.getBuffer(RenderType.entitySolid(player.getSkinTextureLocation())), light, OverlayTexture.NO_OVERLAY);
        sleeve.render(pose, buffers.getBuffer(RenderType.entityTranslucent(player.getSkinTextureLocation())), light, OverlayTexture.NO_OVERLAY);
        ModelPart suit = mc.getEntityModels().bakeLayer(SpaceSuitModel.NETHERITE_SPACE_SUIT_LAYER).getChild(right ? "right_arm" : "left_arm");
        suit.copyFrom(arm);
        suit.render(pose, buffers.getBuffer(RenderType.entityTranslucent(HazheatSuit.TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        event.setCanceled(true);
    }
}
