package IGoByJake.quicreate.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;

/**
 * The Moon Temple's layout frame: the temple template's own coordinates. The structure's start position sits at
 * {@link #ANCHOR} in this frame, so a frame point p lands at {@code start + rotate(p - ANCHOR)} (rotation about the
 * vertical axis only). The Citadel is started at the same position, turned a further {@link #CITADEL_TURN} so its
 * gate faces the temple: its template point g (Cataclysm's 18 tiles, assembled) lands at frame
 * {@code (80 - g.z, g.y - 42, 22 + g.x)}.
 */
public final class MoonTempleFrame {

    /** Ground (the courtyard's level) in the temple template. */
    public static final int GROUND = 40;
    /**
     * The Citadel's start position in the frame: straight down the temple's axis (x 32 = the middle of its gate),
     * with its ground (frame y 4) 36 below the temple's.
     */
    public static final BlockPos ANCHOR = new BlockPos(43, 2, 58);
    /** How much further the Citadel is turned than the temple, so its gate (its west side) faces north, toward the temple. */
    public static final Rotation CITADEL_TURN = Rotation.CLOCKWISE_90;
    /** Where the ground height is sampled (frame x, z): the temple's corners and middle and the courtyard's ends. */
    public static final int[][] GROUND_SAMPLES = {{17, 10}, {47, 10}, {17, 38}, {47, 38}, {32, 24}, {14, 58}, {50, 58}, {32, 50}};

    private MoonTempleFrame() {
    }

    public static BlockPos toWorld(BlockPos start, Rotation rot, int x, int y, int z) {
        BlockPos r = new BlockPos(x - ANCHOR.getX(), 0, z - ANCHOR.getZ()).rotate(rot);
        return new BlockPos(start.getX() + r.getX(), start.getY() + y - ANCHOR.getY(), start.getZ() + r.getZ());
    }

    /** World x/z back to the frame (y: frame y = world y - start y + ANCHOR y). */
    public static int[] toFrame(BlockPos start, Rotation rot, int wx, int wz) {
        Rotation back = switch (rot) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> rot;
        };
        BlockPos r = new BlockPos(wx - start.getX(), 0, wz - start.getZ()).rotate(back);
        return new int[]{r.getX() + ANCHOR.getX(), r.getZ() + ANCHOR.getZ()};
    }
}
