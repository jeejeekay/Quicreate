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
