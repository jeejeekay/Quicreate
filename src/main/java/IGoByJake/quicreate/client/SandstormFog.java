package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.caves.SandstormEntity;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Inside a sandstorm the view fills with sand: the fog closes in and turns sand-coloured the deeper the camera is
 * in the cloud, from light haze at its edge to arm's length at its middle. Nothing changes outside a cloud.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID, value = Dist.CLIENT)
public final class SandstormFog {

    private SandstormFog() {
    }

    /** How deep the camera is in the nearest cloud: 0 = outside, 1 = at its middle. */
    private static float depth(net.minecraft.client.Camera cam) {
        var level = cam.getEntity().level();
        var pos = cam.getPosition();
        float best = 0;
        for (SandstormEntity e : level.getEntitiesOfClass(SandstormEntity.class, new net.minecraft.world.phys.AABB(pos, pos).inflate(200))) {
            float rad = e.radius();
            double dx = (pos.x - e.getX()) / rad, dy = (pos.y - e.getY()) / e.height(), dz = (pos.z - e.getZ()) / rad;
            best = Math.max(best, (float) (1 - Math.sqrt(dx * dx + dy * dy + dz * dz)) * e.fade());   // fading storms thin out
        }
        return Mth.clamp(best, 0, 1);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFog(ViewportEvent.RenderFog event) {
        float k = depth(event.getCamera());
        if (k <= 0) return;
        // A gradient: hazy at the edge, closing in steadily to arm's length at the middle.
        float far = Mth.lerp((float) Math.pow(k, 0.6), event.getFarPlaneDistance(), 3.0F);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), far * 0.1F));
        event.setFarPlaneDistance(far);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFogColour(ViewportEvent.ComputeFogColor event) {
        float d = depth(event.getCamera());
        if (d <= 0) return;
        float k = Math.min(1, d * 3);
        // Sand colour at the edge, darkening toward deep brown as the core gets closer.
        float dark = Mth.clamp((d - 0.15F) / 0.75F, 0, 1);
        float r = Mth.lerp(dark, 0.76F, 0.18F), g = Mth.lerp(dark, 0.51F, 0.10F), b = Mth.lerp(dark, 0.32F, 0.06F);
        event.setRed(Mth.lerp(k, event.getRed(), r));
        event.setGreen(Mth.lerp(k, event.getGreen(), g));
        event.setBlue(Mth.lerp(k, event.getBlue(), b));
    }
}
