package IGoByJake.quicreate.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.core.Direction;

/**
 * The cavern the Citadel stands in, carved before the stairway and the Citadel's pieces are built: a rounded hollow
 * just big enough for the ruins (roof 13 above the ground at the walls, 19 in the middle, low enough for the end rods to light the ruins; walls leaning in near the
 * top), coated three blocks deep in end stone with a little purpur and end stone brick, end rods hanging from the
 * roof. In the temple's frame ({@link MoonTempleFrame}); the Citadel's walls are at x -5..60, z 44..109.
 */
public class CitadelCavernPiece extends StructurePiece {

    static final int X0 = -19, X1 = 74, Z0 = 30, Z1 = 123;       // footprint in the frame (14 round the Citadel's walls)
    static final int GROUND = 3, ROOF_EDGE = 13, ROOF_TOP = 19;   // lowest hollow layer (the Citadel's courtyard floor; its island stands 1 higher); roof above it
    static final int COAT = 3;

    private final BlockPos start;
    private final Rotation rotation;

    public CitadelCavernPiece(BlockPos start, Rotation rotation) {
        super(MoonStructures.CAVERN_PIECE.get(), 0, box(start, rotation));
        this.start = start;
        this.rotation = rotation;
    }

    public CitadelCavernPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(MoonStructures.CAVERN_PIECE.get(), tag);
        this.start = NbtUtils.readBlockPos(tag.getCompound("Start"));
        this.rotation = Rotation.valueOf(tag.getString("Rot"));
    }

    private static BoundingBox box(BlockPos start, Rotation rot) {
        BlockPos a = MoonTempleFrame.toWorld(start, rot, X0 - COAT - 6, GROUND - COAT - 2, Z0 - COAT - 6);
        BlockPos b = MoonTempleFrame.toWorld(start, rot, X1 + COAT + 6, GROUND + ROOF_TOP + COAT + 6, Z1 + COAT + 6);
        return BoundingBox.fromCorners(a, b);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.put("Start", NbtUtils.writeBlockPos(start));
        tag.putString("Rot", rotation.name());
    }

    // ---- the shape, in the frame ------------------------------------------------------------------------------

    private static double hash(int x, int y, int z, int seed) {
        long n = x * 73856093L ^ y * 19349663L ^ z * 83492791L ^ seed * 2654435761L;
        n = (n ^ (n >>> 13)) * 1274126177L;
        return ((n ^ (n >>> 16)) & 0xffff) / 65535.0;
    }

    static double noise(double x, double y, double z, int seed) {
        int xi = Mth.floor(x), yi = Mth.floor(y), zi = Mth.floor(z);
        double xf = x - xi, yf = y - yi, zf = z - zi;
        xf = xf * xf * (3 - 2 * xf);
        yf = yf * yf * (3 - 2 * yf);
        zf = zf * zf * (3 - 2 * zf);
        double v = 0;
        for (int dx = 0; dx <= 1; dx++)
            for (int dy = 0; dy <= 1; dy++)
                for (int dz = 0; dz <= 1; dz++)
                    v += (dx == 1 ? xf : 1 - xf) * (dy == 1 ? yf : 1 - yf) * (dz == 1 ? zf : 1 - zf) * hash(xi + dx, yi + dy, zi + dz, seed);
        return v;
    }

    /** True inside the hollow (frame coordinates). */
    static boolean hollow(int x, int y, int z) {
        if (y < GROUND) return false;
        double cx = (X0 + X1) / 2.0, cz = (Z0 + Z1) / 2.0, hx = (X1 - X0) / 2.0, hz = (Z1 - Z0) / 2.0;
        double u = Math.abs(x - cx) / hx, v = Math.abs(z - cz) / hz;
        double r = Math.sqrt(Math.sqrt(u * u * u * u + v * v * v * v));
        double wob = 0.06 * (noise(x / 9.0, y / 7.0, z / 9.0, 7) - 0.5);
        if (r > 1 + wob) return false;
        double roof = GROUND + ROOF_EDGE + (ROOF_TOP - ROOF_EDGE) * Math.max(0, 1 - r * r) + 3 * (noise(x / 6.0, 0, z / 6.0, 5) - 0.5);
        double lean = Math.max(0, (y - GROUND - ROOF_EDGE * 0.6) / (ROOF_EDGE * 0.4));
        if (r > 1 - 0.12 * lean + wob) return false;
        return y <= roof;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        BlockState air = Blocks.AIR.defaultBlockState(), end = Blocks.END_STONE.defaultBlockState(), bricks = Blocks.END_STONE_BRICKS.defaultBlockState();
        BlockState purpur = Blocks.PURPUR_BLOCK.defaultBlockState();
        BlockState rod = Blocks.END_ROD.defaultBlockState().setValue(net.minecraft.world.level.block.EndRodBlock.FACING, Direction.DOWN);
        int y0 = start.getY() + (GROUND - COAT - 1) - MoonTempleFrame.ANCHOR.getY();
        int y1 = start.getY() + (GROUND + ROOF_TOP + COAT + 2) - MoonTempleFrame.ANCHOR.getY();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int minX = Math.max(chunkBox.minX(), boundingBox.minX()), maxX = Math.min(chunkBox.maxX(), boundingBox.maxX());
        int minZ = Math.max(chunkBox.minZ(), boundingBox.minZ()), maxZ = Math.min(chunkBox.maxZ(), boundingBox.maxZ());
        for (int wx = minX; wx <= maxX; wx++) {
            for (int wz = minZ; wz <= maxZ; wz++) {
                int[] f = MoonTempleFrame.toFrame(start, rotation, wx, wz);
                int fx = f[0], fz = f[1];
                for (int wy = y0; wy <= y1; wy++) {
                    int fy = wy - start.getY() + MoonTempleFrame.ANCHOR.getY();
                    m.set(wx, wy, wz);
                    if (hollow(fx, fy, fz)) {
                        // end rods hang from the roof on a 6-block grid
                        if (Math.floorMod(fx, 6) == 0 && Math.floorMod(fz, 6) == 0 && !hollow(fx, fy + 1, fz)) level.setBlock(m, rod, 2);
                        else level.setBlock(m, air, 2);
                        continue;
                    }
                    if (near(fx, fy, fz)) {
                        BlockState s = noise(fx / 3.0, fy / 3.0, fz / 3.0, 11) > 0.86 ? purpur
                                : Math.floorMod(fx * 7 + fy * 3 + fz, 13) == 0 ? bricks : end;
                        level.setBlock(m, s, 2);
                    }
                }
            }
        }
    }

    private static boolean near(int x, int y, int z) {
        for (int d = 1; d <= COAT; d++) {
            if (hollow(x + d, y, z) || hollow(x - d, y, z) || hollow(x, y + d, z) || hollow(x, y - d, z)
                    || hollow(x, y, z + d) || hollow(x, y, z - d)) return true;
        }
        return false;
    }
}
