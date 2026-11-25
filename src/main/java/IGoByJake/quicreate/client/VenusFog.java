package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Venus keeps Ad Astra's thick fog, but it starts and ends {@link #EXTRA} blocks further out,
 * everywhere on the planet (surface and caves), so the Venus caves are readable. Wearing the Enchanted Necklace
 * of the Desert thins it a lot more: it starts {@link #NECKLACE_START} blocks further out still and reaches
 * {@link #NECKLACE_REACH} times as far, so you see a long way through it.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID, value = Dist.CLIENT)
public final class VenusFog {

    private static final ResourceLocation VENUS = new ResourceLocation("ad_astra", "venus");
    /** Blocks added to the fog's start and end. */
    private static final float EXTRA = 24.0F;
    /** With the necklace on: blocks added to the fog's start, and how many times as far its end goes. */
    private static final float NECKLACE_START = 40.0F, NECKLACE_REACH = 2.5F;

    private VenusFog() {
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || event.getType() != FogType.NONE) return;
        var level = event.getCamera().getEntity().level();
        if (!VENUS.equals(level.dimension().location())) return;
        float near = event.getNearPlaneDistance() + EXTRA, far = event.getFarPlaneDistance() + EXTRA;
        if (event.getCamera().getEntity() instanceof net.minecraft.world.entity.LivingEntity living
                && IGoByJake.quicreate.caves.SandstormTrinkets.wearsNecklace(living)) {
            near += NECKLACE_START;
            far = Math.max(far * NECKLACE_REACH, near + 32);
        }
        event.setNearPlaneDistance(near);
        event.setFarPlaneDistance(far);
        event.setCanceled(true);
    }
}
