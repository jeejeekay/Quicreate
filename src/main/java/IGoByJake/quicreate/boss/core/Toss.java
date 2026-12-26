package IGoByJake.quicreate.boss.core;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.entity.Pack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Throws, shoves and hops, on whatever planet they happen. All the numbers in the fights are the Overworld's: that is where they were tried
 * out. Where it pulls less, the same push would send somebody five times as high and hold them up there for as long. So everything that is
 * thrown, or leaps by its own weight, goes through here: it rises as high and comes down as far off as in the Overworld, only slower, and
 * coming down from a boss's throw hurts as much. {@link #LOFT} is the one number to turn.
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID)
public final class Toss {
    /** How much higher than in the Overworld throws go where it hardly pulls at all. 1 = the same height everywhere. */
    public static final double LOFT = 1;

    private static final double PULL = 0.08, AIR = 0.98, DRAG = 0.91, FLOOR = 0.6;

    private Toss() {
    }

    /** How high it goes, how far (in times its speed along the ground), and for how long. */
    public record Flight(double high, double far, int ticks) { }

    /** Off the ground at this speed until it is as low again as it was, where it pulls this hard (the Overworld is 1). */
    public static Flight flies(double up, double pull, boolean floor) {
        double y = 0, v = up, high = 0, far = 0, slows = 1;
        int t = 0;
        do {
            v += PULL * (1 - pull);                                  // the way Ad Astra does it: it takes the difference off before the game moves them
            y += v;
            v = (v - PULL) * AIR;
            high = Math.max(high, y);
            far += slows;
            slows *= t == 0 && floor ? DRAG * FLOOR : DRAG;           // the floor holds on to whoever stands on it for one more tick
        } while (y > 0 && ++t < 400);
        return new Flight(high, far + slows * 1.2, t);
    }

    /** What to throw somebody up with here, so that they rise as high as this would send them in the Overworld. */
    public static double up(double up, double pull) {
        if (up <= 0.12 || Math.abs(pull - 1) < 0.02) return up;       // knocked along the ground, or down: that is no throw
        double high = flies(up, 1, false).high * (pull < 1 ? 1 + (LOFT - 1) * (1 - pull) : 1), least = 0, most = up * 1.6;
        for (int i = 0; i < 24; i++) {
            double mid = (least + most) / 2;
            if (flies(mid, pull, false).high < high) least = mid;
            else most = mid;
        }
        return most;
    }

    /** The same push as in the Overworld, for here: as high and as far. */
    public static Vec3 here(Entity who, Vec3 push) {
        double pull = push.y > 0.12 && who instanceof LivingEntity ? Pack.gravity(who) : 1;
        if (Math.abs(pull - 1) < 0.02) return push;
        double up = up(push.y, pull), less = flies(push.y, 1, who.onGround()).far / flies(up, pull, who.onGround()).far;
        return new Vec3(push.x * less, up, push.z * less);
    }

    // ------------------------------------------------------------------ coming down again

    private record Fall(double more, int since, boolean up) { }

    private static final Map<LivingEntity, Fall> FALLS = new WeakHashMap<>();

    /** A boss has thrown this one up with so much, in the Overworld's numbers: coming down is to hurt as much as it would there. */
    static void falls(LivingEntity who, double up) {
        FALLS.remove(who);
        double pull = up > 0.12 ? Pack.gravity(who) : 1, high = up > 0.12 ? flies(up, 1, false).high : 0;
        if (pull > 0.98 || high <= 3 || who.level().isClientSide) return;             // the first three blocks are free, there as here
        FALLS.put(who, new Fall((high - 3) / pull + 3 - high, who.tickCount, false));
    }

    /** Somebody has caught them, or let them down gently. */
    public static void forget(LivingEntity who) {
        FALLS.remove(who);
    }

    /** What a weak pull takes off a fall is put on again when they begin to come down, not before: they still stand on the ground when they are hit. */
    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (FALLS.isEmpty() || event.getEntity().level().isClientSide) return;
        LivingEntity who = event.getEntity();
        Fall f = FALLS.get(who);
        if (f == null) return;
        if (!who.onGround() && f.up && who.fallDistance > 0) {
            who.fallDistance += (float) f.more;
            FALLS.remove(who);
        } else if (who.tickCount > f.since + 200 || f.up && who.onGround()) FALLS.remove(who);
        else if (!who.onGround() && !f.up) FALLS.put(who, new Fall(f.more, f.since, true));
    }
}
