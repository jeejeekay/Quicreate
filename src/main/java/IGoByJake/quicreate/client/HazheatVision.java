package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.caves.CaveEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.tags.FluidTags;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderBlockScreenEffectEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Hazheat Space Suit, full set: clear sight in lava, powder snow and other thick liquids (any fluid
 * but water, which already reads fine), and no flames over the screen while burning.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID, value = Dist.CLIENT)
public final class HazheatVision {

    /** How far the wearer sees inside a thick liquid, in blocks. Placeholder. */
    private static final float SIGHT = 40.0F;

    private HazheatVision() {
    }

    private static boolean suited(Entity e) {
        return e instanceof LivingEntity l && CaveEvents.wearsHazheat(l);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFog(ViewportEvent.RenderFog event) {
        Entity e = event.getCamera().getEntity();
        if (!suited(e)) return;
        FogType type = event.getType();
        boolean thick = type == FogType.LAVA || type == FogType.POWDER_SNOW;
        if (!thick && type == FogType.NONE) {
            FluidState f = e.level().getFluidState(event.getCamera().getBlockPosition());
            thick = !f.isEmpty() && !f.is(FluidTags.WATER);
        }
        if (!thick) return;
        event.setNearPlaneDistance(0.0F);
        event.setFarPlaneDistance(Math.max(event.getFarPlaneDistance(), SIGHT));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onOverlay(RenderBlockScreenEffectEvent event) {
        if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE && suited(Minecraft.getInstance().player)) {
            event.setCanceled(true);
        }
    }
}
