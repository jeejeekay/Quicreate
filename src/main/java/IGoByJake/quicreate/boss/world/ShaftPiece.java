package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A round shaft from the bottom of what stands above into an {@link Arena}'s roof, lined with stone, with the diggers' ladder still in it. */
public class ShaftPiece extends LairPiece {
    private static final double HOLE = 3.7, WALL = 5.6;
    private final Arena arena;
    private final BlockPos mouth;
    private final int down;

    public ShaftPiece(Arena arena, BlockPos mouth, int down) {
        super(Bosses.SHAFT_PIECE.get(), 0, new BoundingBox(mouth.getX() - 6, mouth.getY() - down + arena.top - 5, mouth.getZ() - 6, mouth.getX() + 6, mouth.getY(), mouth.getZ() + 6));
        this.arena = arena;
        this.mouth = mouth;
        this.down = down;
    }

    public ShaftPiece(CompoundTag tag) {
        super(Bosses.SHAFT_PIECE.get(), tag);
        arena = Arenas.get(tag.getString("Arena"));
        mouth = NbtUtils.readBlockPos(tag.getCompound("Mouth"));
        down = tag.getInt("Down");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Arena", arena.id);
        tag.put("Mouth", NbtUtils.writeBlockPos(mouth));
        tag.putInt("Down", down);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pos) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST);
        for (int y = boundingBox.minY(); y <= boundingBox.maxY(); y++) for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) {
            if (!box.isInside(p.set(mouth.getX() + x, y, mouth.getZ() + z))) continue;
            double r = Math.hypot(x, z);
            BlockState room = arena.at(x, y - mouth.getY() + down, z);
            boolean above = room == null || room.canOcclude();              // in the roof, or over it
            if (r < HOLE) level.setBlock(p, x == -3 && z == 0 && above ? ladder : Arena.air(), Block.UPDATE_CLIENTS);
            else if (r < WALL && above) {
                BlockState bed = arena.bed(x, y, z);
                if (r < HOLE + 1 || !level.getFluidState(p).isEmpty()) level.setBlock(p, bed == null ? Blocks.STONE.defaultBlockState() : Arena.firm(level, p, bed), Block.UPDATE_CLIENTS);
            }
        }
    }
}
