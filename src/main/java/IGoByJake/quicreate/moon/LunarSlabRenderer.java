package IGoByJake.quicreate.moon;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/** Draws a Lunar Slab as a square of polished moon stone slabs, at the clock position (smooth, no network lag). */
public class LunarSlabRenderer extends EntityRenderer<LunarSlabEntity> {

    private BlockState slab;

    public LunarSlabRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.0F;
    }

    private BlockState slab() {
        if (slab == null) {
            var b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("ad_astra", "polished_moon_stone_slab"));
            slab = (b == null || b == Blocks.AIR ? Blocks.SMOOTH_STONE_SLAB : b).defaultBlockState();
        }
        return slab;
    }

    @Override
    public void render(LunarSlabEntity entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        var mc = Minecraft.getInstance();
        Vec3 at = entity.positionAt(entity.level().getGameTime() + partialTicks);
        Vec3 drawn = entity.getPosition(partialTicks);
        int n = entity.size();
        pose.pushPose();
        pose.translate(at.x - drawn.x - n / 2.0, at.y - drawn.y, at.z - drawn.z - n / 2.0);
        for (int x = 0; x < n; x++) {
            for (int z = 0; z < n; z++) {
                pose.pushPose();
                pose.translate(x, 0, z);
                mc.getBlockRenderer().renderSingleBlock(slab(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
        pose.popPose();
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(LunarSlabEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
