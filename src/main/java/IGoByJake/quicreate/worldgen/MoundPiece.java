package IGoByJake.quicreate.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import java.util.ArrayList;
import java.util.List;

/**
 * The mountain of a {@link MoundedStructure}. It is the structure's first piece, so it is placed before the structure
 * in every chunk: it fills everything from the ground up to the mountain's surface, then the structure's own templates
 * place their blocks and air over it. Only the templates' structure-void cells (the outside of the building) keep the
 * mountain block. The tunnel is cleared (through any terrain too) from the entrance out to the edge.
 * <p>Options (see {@link MoundedStructure}): a spire (the mountain rises to a peak over the middle), and volcano
 * mode: no mountain; the structure (sunk in lava) gets footings of the block down to the first solid block under
 * it, and any lava within 2 blocks of it becomes the block (lava in the door's opening becomes air).
 */
public class MoundPiece extends StructurePiece {

    private final List<BoundingBox> boxes;
    private final BoundingBox structure;
    private final BoundingBox tunnel;      // null: no entrance
    private final BlockState block;
    private final int cover;
    private final float slope;
    private final int margin;
    private final long seed;
    private final int spire;
    private final float spireSlope;
    private final boolean lake;   // build up from the bed under fluids, and lay a causeway under the tunnel

    MoundPiece(List<BoundingBox> boxes, BoundingBox entrance, Direction facing, BlockState block, int cover, float slope, int margin, long seed,
               int tunnelLength, int spire, float spireSlope, boolean lake) {
        super(QuicreateWorldgen.MOUND_PIECE.get(), 0, outer(boxes, margin, cover + spire,
                entrance == null || facing == null ? null : extend(entrance, facing, tunnelLength >= 0 ? tunnelLength : margin + 8)));
        this.boxes = boxes;
        this.structure = BoundingBox.encapsulatingBoxes(boxes).orElseThrow();
        this.tunnel = entrance == null || facing == null ? null : extend(entrance, facing, tunnelLength >= 0 ? tunnelLength : margin + 8);
        this.block = block;
        this.cover = cover;
        this.slope = slope;
        this.margin = margin;
        this.seed = seed;
        this.spire = spire;
        this.spireSlope = spireSlope;
        this.lake = lake;
    }

    public MoundPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(QuicreateWorldgen.MOUND_PIECE.get(), tag);
        this.boxes = new ArrayList<>();
        for (Tag t : tag.getList("boxes", Tag.TAG_INT_ARRAY)) {
            boxes.add(box(((IntArrayTag) t).getAsIntArray()));
        }
        this.structure = BoundingBox.encapsulatingBoxes(boxes).orElse(getBoundingBox());
        this.tunnel = tag.contains("tunnel") ? box(tag.getIntArray("tunnel")) : null;
        this.block = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("block"));
        this.cover = tag.getInt("cover");
        this.slope = tag.getFloat("slope");
        this.margin = tag.getInt("margin");
        this.seed = tag.getLong("seed");
        this.spire = tag.getInt("spire");
        this.spireSlope = tag.contains("spire_slope") ? tag.getFloat("spire_slope") : 1.0F;
        this.lake = tag.getBoolean("lake");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        ListTag list = new ListTag();
        for (BoundingBox b : boxes) {
            list.add(new IntArrayTag(ints(b)));
        }
        tag.put("boxes", list);
        if (tunnel != null) {
            tag.putIntArray("tunnel", ints(tunnel));
        }
        tag.put("block", NbtUtils.writeBlockState(block));
        tag.putInt("cover", cover);
        tag.putFloat("slope", slope);
        tag.putInt("margin", margin);
        tag.putLong("seed", seed);
        tag.putInt("spire", spire);
        tag.putFloat("spire_slope", spireSlope);
        tag.putBoolean("lake", lake);
    }

    private static BoundingBox outer(List<BoundingBox> boxes, int margin, int cover, BoundingBox tunnel) {
        BoundingBox all = BoundingBox.encapsulatingBoxes(boxes).orElseThrow();
        BoundingBox box = new BoundingBox(all.minX() - margin, all.minY() - 64, all.minZ() - margin,
                all.maxX() + margin, all.maxY() + cover + 4, all.maxZ() + margin);
        if (tunnel != null) {
            box = BoundingBox.encapsulatingBoxes(List.of(box, new BoundingBox(tunnel.minX(), tunnel.minY() - 2, tunnel.minZ(),
                    tunnel.maxX(), tunnel.maxY(), tunnel.maxZ()))).orElse(box);
        }
        return box;
    }

    /** The entrance box stretched outward in the way it faces. */
    private static BoundingBox extend(BoundingBox entrance, Direction facing, int length) {
        BoundingBox far = entrance.moved(facing.getStepX() * length, 0, facing.getStepZ() * length);
        return BoundingBox.encapsulatingBoxes(List.of(entrance, far)).orElse(entrance);
    }

    private static int[] ints(BoundingBox b) {
        return new int[]{b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()};
    }

    private static BoundingBox box(int[] a) {
        return new BoundingBox(a[0], a[1], a[2], a[3], a[4], a[5]);
    }

    /** Horizontal distance to the nearest piece, 0 when over or under one. */
    private double distance(int x, int z) {
        double best = Double.MAX_VALUE;
        for (BoundingBox b : boxes) {
            int dx = Math.max(Math.max(b.minX() - x, 0), x - b.maxX());
            int dz = Math.max(Math.max(b.minZ() - z, 0), z - b.maxZ());
            best = Math.min(best, Math.sqrt(dx * dx + dz * dz));
        }
        return best;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        RandomState randomState = level.getLevel().getChunkSource().randomState();
        SimplexNoise noise = new SimplexNoise(RandomSource.create(seed));
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int roof = structure.maxY();
        double midX = (structure.minX() + structure.maxX()) / 2.0, midZ = (structure.minZ() + structure.maxZ()) / 2.0;
        BoundingBox area = getBoundingBox();
        int minX = Math.max(chunkBox.minX(), area.minX()), maxX = Math.min(chunkBox.maxX(), area.maxX());
        int minZ = Math.max(chunkBox.minZ(), area.minZ()), maxZ = Math.min(chunkBox.maxZ(), area.maxZ());
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                double d = distance(x, z);
                boolean inTunnel = tunnel != null && x >= tunnel.minX() && x <= tunnel.maxX() && z >= tunnel.minZ() && z <= tunnel.maxZ();
                if (lake) {
                    // Volcano: footings down to the lake bed, and a casing of the block wherever lava touches the factory.
                    if (d > 2) continue;
                    if (d == 0) {
                        int lowest = Integer.MAX_VALUE;
                        for (BoundingBox b : boxes) {
                            if (x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ()) lowest = Math.min(lowest, b.minY());
                        }
                        for (int y = Math.min(lowest - 1, chunkBox.maxY()); y >= chunkBox.minY(); y--) {
                            pos.set(x, y, z);
                            BlockState s = level.getBlockState(pos);
                            if (!s.isAir() && s.getFluidState().isEmpty()) break;
                            level.setBlock(pos, block, 2);
                        }
                    }
                    for (int y = Math.max(chunkBox.minY(), structure.minY() - 2); y <= Math.min(chunkBox.maxY(), roof + 2); y++) {
                        pos.set(x, y, z);
                        BlockState s = level.getBlockState(pos);
                        if (s.getFluidState().isEmpty()) continue;
                        boolean door = tunnel != null && tunnel.isInside(pos);
                        level.setBlock(pos, door ? air : block, 2);
                    }
                    continue;
                }
                if (d > margin && !inTunnel) {
                    continue;
                }
                double bumps = 2.5 * noise.getValue(x * 0.045, z * 0.045) + 1.2 * noise.getValue(x * 0.13 + 97, z * 0.13 + 41);
                int top = Mth.floor(roof + cover + bumps - slope * d);
                if (spire > 0) {
                    double dc = Math.sqrt((x - midX) * (x - midX) + (z - midZ) * (z - midZ));
                    top = Math.max(top, Mth.floor(roof + spire + bumps - spireSlope * dc));
                }
                if (d == 0) {
                    top = Math.max(top, roof + 1);
                }
                int ground;
                if (lake) {
                    // The first solid block under any lava or air: the lake bed.
                    int y = Math.min(Math.max(top, tunnel != null ? tunnel.maxY() : top) + 1, level.getMaxBuildHeight() - 1);
                    int stop = Math.max(level.getMinBuildHeight(), y - 160);
                    ground = stop;
                    for (; y > stop; y--) {
                        pos.set(x, y, z);
                        BlockState s = level.getBlockState(pos);
                        if (s.isSolid() && s.getFluidState().isEmpty()) {
                            ground = y;
                            break;
                        }
                    }
                } else {
                    ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, randomState) - 1;
                }
                if (d > margin) {
                    top = ground;   // past the mountain: only the tunnel and its causeway
                }
                int low = Math.max(chunkBox.minY(), inTunnel ? Math.min(ground + 1, tunnel.minY()) : ground + 1);
                int high = Math.min(chunkBox.maxY(), Math.max(top, inTunnel ? tunnel.maxY() : top));
                for (int y = low; y <= high; y++) {
                    pos.set(x, y, z);
                    if (inTunnel && y >= tunnel.minY() && y <= tunnel.maxY()) {
                        level.setBlock(pos, air, 2);  // keep the way in open, through hills too
                    } else if (y <= top && y > ground) {
                        level.setBlock(pos, block, 2);
                    }
                }
                if (lake && inTunnel) {
                    // The causeway: two blocks under the tunnel wherever it would cross lava or air.
                    for (int y = tunnel.minY() - 2; y < tunnel.minY(); y++) {
                        if (y < chunkBox.minY() || y > chunkBox.maxY()) continue;
                        pos.set(x, y, z);
                        BlockState s = level.getBlockState(pos);
                        if (s.isAir() || !s.getFluidState().isEmpty()) level.setBlock(pos, block, 2);
                    }
                }
            }
        }
    }
}
