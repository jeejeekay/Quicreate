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

    /** How far one sees (blocks) this far from the middle of a storm (1 = the edge of the cloud). One sees its dark middle until about forty blocks from it; from there on the walls close in fast. */
    private static final float[][] SIGHT = {{0, 3.4F}, {0.07F, 4.4F}, {0.13F, 7}, {0.23F, 13}, {0.4F, 32}, {0.62F, 66}, {1, 120}, {1.3F, 240}};
    /** Within this of the middle the big sand is as large as it can be. */
    private static final float CORE = 0.36F;
    private static float close;

    /** How close to the middle of a storm the camera was when it last looked: 0 = not at all, 1 = there. */
    public static float close() {
        return close;
    }

    /** How far the camera is from the middle of the nearest storm, 1 = the edge of its cloud; a fading storm is farther off. */
    private static float out(net.minecraft.client.Camera cam) {
        var level = cam.getEntity().level();
        var pos = cam.getPosition();
        float best = 9;
        for (SandstormEntity e : level.getEntitiesOfClass(SandstormEntity.class, new net.minecraft.world.phys.AABB(pos, pos).inflate(260))) {
            if (e.fade() <= 0) continue;
            float rad = e.radius();
            double dx = (pos.x - e.getX()) / rad, dy = Math.max(0, Math.abs(pos.y - e.getY()) - 6) / e.height(), dz = (pos.z - e.getZ()) / rad;
            best = Math.min(best, (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + (1 - e.fade()) * 1.3F);
        }
        return best;
    }

    private static float sight(float out) {
        for (int i = 1; i < SIGHT.length; i++) {
            if (out < SIGHT[i][0]) {
                float t = (out - SIGHT[i - 1][0]) / (SIGHT[i][0] - SIGHT[i - 1][0]);
                return (float) Math.exp(Mth.lerp(t, Math.log(SIGHT[i - 1][1]), Math.log(SIGHT[i][1])));
            }
        }
        return Float.MAX_VALUE;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFog(ViewportEvent.RenderFog event) {
        float out = out(event.getCamera());
        close = Mth.clamp(1 - out / CORE, 0, 1);
        float far = sight(out);
        SandstormEntity.sight = Math.min(far, 1000);
        if (far >= event.getFarPlaneDistance()) return;
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), far * Mth.lerp(close, 0.1F, 0.45F)));      // in the thick of it the sand right in front of one stays sharp
        event.setFarPlaneDistance(far);
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFogColour(ViewportEvent.ComputeFogColor event) {
        float out = out(event.getCamera()), d = Math.max(0, 1 - out);
        if (out >= 1.3F) return;
        float k = Math.min(1, (1.3F - out) * 2);
        // Sand colour at the edge, darkening toward deep brown as the core gets closer.
        float dark = Mth.clamp((d - 0.15F) / 0.75F, 0, 1);
        float r = Mth.lerp(dark, 0.76F, 0.18F), g = Mth.lerp(dark, 0.51F, 0.10F), b = Mth.lerp(dark, 0.32F, 0.06F);
        event.setRed(Mth.lerp(k, event.getRed(), r));
        event.setGreen(Mth.lerp(k, event.getGreen(), g));
        event.setBlue(Mth.lerp(k, event.getBlue(), b));
    }
}
