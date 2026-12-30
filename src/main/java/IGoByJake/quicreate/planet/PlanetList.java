package IGoByJake.quicreate.planet;

import net.minecraft.server.level.ServerLevel;

import java.lang.ref.WeakReference;

/** Ad Astra's list of a world's air, warmth and gravity, as last found. See mixin/PlanetHandlerMixin. */
public record PlanetList(WeakReference<ServerLevel> level, WeakReference<Object> list) {
    private static volatile PlanetList last;

    /** The list of this world, or null if another one was asked for last. */
    public static Object of(ServerLevel level) {
        PlanetList k = last;
        return k != null && k.level.refersTo(level) ? k.list.get() : null;
    }

    public static void keep(ServerLevel level, Object list) {
        last = new PlanetList(new WeakReference<>(level), new WeakReference<>(list));
    }
}
