package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.mars.SunkenShrine;
import IGoByJake.quicreate.boss.venus.GlowPit;
import IGoByJake.quicreate.boss.mercury.LodeYard;
import IGoByJake.quicreate.boss.moon.StillCrater;
import IGoByJake.quicreate.boss.earth.DriftIsle;
import IGoByJake.quicreate.boss.earth.Shoals;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Every {@link Arena} there is, by name. */
public final class Arenas {
    private static final Map<String, Arena> ALL = new LinkedHashMap<>();
    public static final Arena BONEYARD = add(new BoneyardPlan()), WARREN = add(new WarrenPlan());
    public static final Arena CRATER = add(new StillCrater());
    public static final Arena SHRINE = add(new SunkenShrine());
    public static final Arena PIT = add(new GlowPit());
    public static final Arena LODEYARD = add(new LodeYard());
    public static final Arena ISLE = add(new DriftIsle());
    public static final Arena SHOALS = add(new Shoals());

    private Arenas() {
    }

    private static Arena add(Arena a) {
        ALL.put(a.id, a);
        return a;
    }

    public static Map<String, Arena> all() {
        return Collections.unmodifiableMap(ALL);
    }

    public static Arena get(String id) {
        Arena a = ALL.get(id);
        if (a == null) throw new IllegalArgumentException("No arena called " + id);
        return a;
    }
}
