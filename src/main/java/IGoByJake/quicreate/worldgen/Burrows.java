package IGoByJake.quicreate.worldgen;

import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** Winding passages some ten blocks across that run into each other, with a chamber here and there: what of a huge cavern stays open. */
public final class Burrows {
    private static final SimplexNoise ONE = new SimplexNoise(new LegacyRandomSource(0xB0770L)), TWO = new SimplexNoise(new LegacyRandomSource(0xB0771L)), WIDE = new SimplexNoise(new LegacyRandomSource(0xB0772L));
    /** How far it is from one bend to the next, and how much flatter than wide they are. */
    private static final double LONG = 62, FLAT = 1.5;
    private static final double PASSAGE = 0.085, CHAMBER = 0.5;

    private Burrows() {
    }

    public static boolean open(int x, int y, int z) {
        double h = y * FLAT, a = ONE.getValue(x / LONG, h / LONG, z / LONG);
        if (a * a < PASSAGE) {
            double b = TWO.getValue(x / LONG, h / LONG, z / LONG);
            if (a * a + b * b < PASSAGE) return true;
        }
        return WIDE.getValue(x / 80.0, h / 60.0, z / 80.0) > CHAMBER;
    }
}
