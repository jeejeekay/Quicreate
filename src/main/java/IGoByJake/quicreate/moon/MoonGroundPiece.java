package IGoByJake.quicreate.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Levels the land round the Moon Temple before the template is placed, so the temple sits on the ground instead of
 * in a cleared box. Over the temple and its courtyard the land is cut down or filled up to the temple's ground; for
 * {@link #MARGIN} blocks round it the land may rise or fall one block per block of distance, so the cut and fill
 * blend into the slopes. Only land that is there is cut (no air above the natural surface is touched), and the
 * surface block (moon sand, regolith...) is kept on top.
 */
public class MoonGroundPiece extends StructurePiece {

    /** The temple and courtyard in the frame (plinth, piers, porch and front steps included). */
    static final int RX0 = 11, RX1 = 53, RZ0 = 6, RZ1 = 62;
    static final int MARGIN = 8;

    private final BlockPos start;
    private final Rotation rotation;

    public MoonGroundPiece(BlockPos start, Rotation rotation) {
        super(MoonStructures.GROUND_PIECE.get(), 0, box(start, rotation));
        this.start = start;
        this.rotation = rotation;
    }

    public MoonGroundPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(MoonStructures.GROUND_PIECE.get(), tag);
        this.start = NbtUtils.readBlockPos(tag.getCompound("Start"));
        this.rotation = Rotation.valueOf(tag.getString("Rot"));
    }

    private static BoundingBox box(BlockPos start, Rotation rot) {
        int g = MoonTempleFrame.GROUND;
        BlockPos a = MoonTempleFrame.toWorld(start, rot, RX0 - MARGIN, g - MARGIN - 8, RZ0 - MARGIN);
        BlockPos b = MoonTempleFrame.toWorld(start, rot, RX1 + MARGIN, g + MARGIN + 40, RZ1 + MARGIN);
        return BoundingBox.fromCorners(a, b);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.put("Start", NbtUtils.writeBlockPos(start));
        tag.putString("Rot", rotation.name());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        BlockState stone = block("ad_astra:moon_stone", Blocks.STONE);
        BlockState sand = block("ad_astra:moon_sand", Blocks.SAND);
        BlockState air = Blocks.AIR.defaultBlockState();
        int groundTop = start.getY() + (MoonTempleFrame.GROUND - 1) - MoonTempleFrame.ANCHOR.getY();   // world y
        int minY = boundingBox.minY(), maxY = boundingBox.maxY();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int minX = Math.max(chunkBox.minX(), boundingBox.minX()), maxX = Math.min(chunkBox.maxX(), boundingBox.maxX());
        int minZ = Math.max(chunkBox.minZ(), boundingBox.minZ()), maxZ = Math.min(chunkBox.maxZ(), boundingBox.maxZ());
        for (int wx = minX; wx <= maxX; wx++) {
            for (int wz = minZ; wz <= maxZ; wz++) {
                int[] f = MoonTempleFrame.toFrame(start, rotation, wx, wz);
                int dx = Math.max(0, Math.max(RX0 - f[0], f[0] - RX1)), dz = Math.max(0, Math.max(RZ0 - f[1], f[1] - RZ1));
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > MARGIN) continue;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, wx, wz) - 1;     // natural top block
                if (top < minY || top > maxY) continue;
                BlockState cover = level.getBlockState(m.set(wx, top, wz));
                if (cover.isAir() || !cover.isSolidRender(level, m)) cover = sand;
                int hi = groundTop + (int) Math.ceil(d), lo = groundTop - (int) Math.ceil(d);
                if (top > hi) {
                    for (int y = hi + 1; y <= top; y++) level.setBlock(m.set(wx, y, wz), air, 2);
                    level.setBlock(m.set(wx, hi, wz), cover, 2);
                } else if (top < lo) {
                    level.setBlock(m.set(wx, top, wz), stone, 2);
                    for (int y = top + 1; y < lo; y++) level.setBlock(m.set(wx, y, wz), stone, 2);
                    level.setBlock(m.set(wx, lo, wz), cover, 2);
                }
            }
        }
    }

    private static BlockState block(String id, net.minecraft.world.level.block.Block fallback) {
        var b = BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(id));
        return b.map(net.minecraft.world.level.block.Block::defaultBlockState).orElse(fallback.defaultBlockState());
    }
}
