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
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** A whole {@link Arena} as one piece of a structure, with the way down to it if it is buried. */
public class ArenaPiece extends StructurePiece {
    private final Arena arena;
    private final BlockPos centre;
    private final int tunnel;

    /** tunnel = how far it has to climb to the open; 0 for none. */
    public ArenaPiece(Arena arena, BlockPos centre, int tunnel) {
        super(Bosses.ARENA_PIECE.get(), 0, new BoundingBox(centre.getX() - arena.out, centre.getY() + arena.deep, centre.getZ() - arena.out,
                centre.getX() + arena.out, centre.getY() + Math.max(arena.top, tunnel + 8), centre.getZ() + arena.out + (tunnel > 0 ? tunnel * 2 + 9 : 0)));
        this.arena = arena;
        this.centre = centre;
        this.tunnel = tunnel;
    }

    public ArenaPiece(CompoundTag tag) {
        super(Bosses.ARENA_PIECE.get(), tag);
        arena = Arenas.get(tag.getString("Arena"));
        centre = NbtUtils.readBlockPos(tag.getCompound("Centre"));
        tunnel = tag.getInt("Tunnel");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Arena", arena.id);
        tag.put("Centre", NbtUtils.writeBlockPos(centre));
        tag.putInt("Tunnel", tunnel);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pos) {
        arena.place(level, centre, tunnel, box);
    }
}
