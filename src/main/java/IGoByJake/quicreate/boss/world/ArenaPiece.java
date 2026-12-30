package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A whole {@link Arena} as one piece of a structure. */
public class ArenaPiece extends LairPiece {
    private final Arena arena;
    private final BlockPos centre;

    public ArenaPiece(Arena arena, BlockPos centre) {
        super(Bosses.ARENA_PIECE.get(), 0, arena.reach(centre));
        this.arena = arena;
        this.centre = centre;
    }

    public ArenaPiece(CompoundTag tag) {
        super(Bosses.ARENA_PIECE.get(), tag);
        arena = Arenas.get(tag.getString("Arena"));
        centre = NbtUtils.readBlockPos(tag.getCompound("Centre"));
    }

    /** The middle of its floor. */
    public BlockPos centre() {
        return centre;
    }

    public Arena arena() {
        return arena;
    }

    boolean at(BlockPos middle) {
        return centre.equals(middle);
    }

    /** Is this in it, or no further off than that? */
    public boolean near(BlockPos p, int by) {
        return Math.hypot(p.getX() - centre.getX(), p.getZ() - centre.getZ()) < arena.out + by && p.getY() > centre.getY() + arena.deep - by && p.getY() < centre.getY() + arena.top + by;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Arena", arena.id);
        tag.put("Centre", NbtUtils.writeBlockPos(centre));
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pos) {
        arena.place(level, centre, box);
    }
}
