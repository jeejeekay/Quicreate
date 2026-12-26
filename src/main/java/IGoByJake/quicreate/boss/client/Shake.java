package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Screen shake, and the deck that tips. How strong it is goes by the game's own accessibility settings: whichever of "Distortion
 * Effects" and "Damage Tilt" is set higher, so that turning down one of them for the sake of portals does not quietly take the
 * Driftback's tilt away; with both at 0 there is none.
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT)
public final class Shake {
    private static float amount, before;
    /** What the ground under the player is tipped by, in degrees; it goes back by itself when nobody says so any more. */
    private static float lean, leanO, want;

    private Shake() {
    }

    private static float much(Minecraft mc) {
        return (float) Math.max(mc.options.screenEffectScale().get(), mc.options.damageTiltStrength().get());
    }

    public static void add(float much) {
        amount = Math.min(1.5F, amount + much);
    }

    /** The deck somebody may be standing on, and how far it is tipped. */
    public static void aboard(net.minecraft.world.phys.Vec3 middle, double radius, double degrees) {
        net.minecraft.client.player.LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && p.position().subtract(middle).horizontalDistance() < radius && Math.abs(p.getY() - middle.y) < 12) want = (float) degrees;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Warning.tidy();
        leanO = lean;
        lean += (want - lean) * 0.12F;
        want *= 0.9F;
        before = amount;
        amount *= 0.86F;
        if (amount < 0.01F) amount = 0;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && Math.abs(lean) + Math.abs(leanO) > 0.02F) {
            double a = Math.toRadians(mc.player.getYRot());        // side on it is roll, looking along the slope it is pitch
            float tip = (leanO + (lean - leanO) * (float) event.getPartialTick()) * much(mc);
            event.setRoll(event.getRoll() + tip * (float) Math.cos(a));
            event.setPitch(event.getPitch() + tip * 0.5F * (float) Math.sin(a));
        }
        if (amount <= 0 && before <= 0 || mc.player == null) return;
        float a = (before + (amount - before) * (float) event.getPartialTick()) * much(mc);
        double t = mc.player.tickCount + event.getPartialTick();
        event.setPitch(event.getPitch() + (float) Math.sin(t * 2.3) * a * 1.6F);
        event.setYaw(event.getYaw() + (float) Math.sin(t * 1.9 + 1) * a * 1.3F);
        event.setRoll(event.getRoll() + (float) Math.sin(t * 2.7 + 2) * a * 1.2F);
    }
}
