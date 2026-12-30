package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.rat.SculkRat;
import IGoByJake.quicreate.caves.SinkholeConfiguration;
import IGoByJake.quicreate.caves.SinkholeFeature;
import IGoByJake.quicreate.caves.SinkholeField;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * The way to an {@link Arena}'s gate: on foot from a cave, or, with a sinkhole at its end, from the open sky. The Rat King keeps a
 * lookout up there.
 */
public class WayPiece extends LairPiece {
    /** How far the shaft leans, and how wide it can get. */
    private static final int LEAN = 4, WIDE = 16;
    private static final SinkholeConfiguration HOLE = new SinkholeConfiguration(net.minecraft.world.level.biome.Biomes.DEEP_DARK, 4, 5, 1.3F, 0, 1.5F, 9, 3, LEAN, 1.2F, 1, new net.minecraft.resources.ResourceLocation("stone"));

    /** In place of a height: it is no way at all but a wide mouth, right in the wall of a cavern. */
    static final int MOUTH = -9999;
    /** Where there is no cavern: one of its own before the gate, that cuts into every cave near it. Its end is the middle of that. */
    static final int HALL = -9998, DEEP = 21;
    /** A way like any other, but nothing grows along it. */
    static final int PLAIN = -9997;
    private final Arena arena;
    private final BlockPos gate, end;
    /** Height of the ground over its end if a sinkhole goes up from there; 0 if not. */
    private final int sky;

    public WayPiece(Arena arena, BlockPos gate, BlockPos end, int sky) {
        super(Bosses.WAY_PIECE.get(), 0, sky == HALL ? new BoundingBox(end.getX() - 32, end.getY() - 4, gate.getZ() + 1, end.getX() + 32, end.getY() + 22, end.getZ() + 28) : sky == MOUTH ? new BoundingBox(gate.getX() - 11, gate.getY() - 3, gate.getZ() - 2, gate.getX() + 11, gate.getY() + 12, end.getZ() + 9).encapsulate(arena.roots() == null ? new BoundingBox(end) : new BoundingBox(end).inflatedBy(Roots.FAR)) : sky == 0 && arena.roots() != null ? around(gate).encapsulate(new BoundingBox(end).inflatedBy(Roots.FAR)) : sky == 0 || sky == PLAIN
                ? new BoundingBox(Math.min(gate.getX(), end.getX()) - 8, Math.min(gate.getY(), end.getY()) - 2, Math.min(gate.getZ(), end.getZ()) - 8, Math.max(gate.getX(), end.getX()) + 8, Math.max(gate.getY(), end.getY()) + 6, Math.max(gate.getZ(), end.getZ()) + 8)
                : new BoundingBox(end.getX() - WIDE, end.getY() - 2, gate.getZ() - 4, end.getX() + WIDE, sky + 40, end.getZ() + WIDE));
        this.arena = arena;
        this.gate = gate;
        this.end = end;
        this.sky = sky;
    }

    private static BoundingBox around(BlockPos gate) {
        return new BoundingBox(gate).inflatedBy(8);
    }

    public WayPiece(CompoundTag tag) {
        super(Bosses.WAY_PIECE.get(), tag);
        arena = Arenas.get(tag.getString("Arena"));
        gate = NbtUtils.readBlockPos(tag.getCompound("Gate"));
        end = NbtUtils.readBlockPos(tag.getCompound("End"));
        sky = tag.getInt("Sky");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Arena", arena.id);
        tag.put("Gate", NbtUtils.writeBlockPos(gate));
        tag.put("End", NbtUtils.writeBlockPos(end));
        tag.putInt("Sky", sky);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pos) {
        // not into another arena; its own has its gate there
        var others = IGoByJake.quicreate.worldgen.OutsideArenaFilter.arenas(level, chunk).stream().filter(a -> !a.at(gate.north(arena.out))).toList();
        if (sky == HALL) {
            arena.hollows(level, gate, end, box, p -> others.stream().noneMatch(a -> a.near(p, 3)));
            return;
        }
        if (sky == MOUTH) {
            arena.gapes(level, gate, end, box, p -> others.stream().noneMatch(a -> a.near(p, 1)));
        } else arena.digs(level, gate, end, box, p -> others.stream().noneMatch(a -> a.near(p, 1)));
        if ((sky == 0 || sky == MOUTH) && arena.roots() != null) Roots.grow(level, gate, end, box, arena.roots(), p -> !arena.within(gate.north(arena.out), p) && others.stream().noneMatch(a -> a.near(p, 1)));
        if (sky == 0 || sky == MOUTH || sky == PLAIN) return;
        var wall = switch (arena.id) {                             // what lava it meets up there is kept out with the stone of that place
            case "lodeyard" -> Arena.other("ad_astra:mercury_stone", Blocks.STONE);
            case "shrine" -> Arena.other("ad_astra:mars_stone", Blocks.STONE);
            case "pit" -> Arena.other("ad_astra:venus_stone", Blocks.STONE);
            default -> arena.bed(0, arena.deep, 0);
        };
        SinkholeFeature.dig(level, hole(end), HOLE, wall == null ? Blocks.STONE.defaultBlockState() : wall, sky, end.getY(), box, p -> others.stream().noneMatch(a -> a.near(p, 5)));
        if (!arena.id.equals("warren")) return;
        BlockPos post = SculkRat.post(end, sky);
        if (box.isInside(post)) SculkRat.lookout(level, post, end);
    }

    /** The same place always gets the same hole. */
    private static SinkholeField.Sink hole(BlockPos at) {
        RandomSource random = RandomSource.create(at.asLong());
        float turn = random.nextFloat() * 6.283F, lean = random.nextFloat() * 6.283F;
        return new SinkholeField.Sink(at.getX() + 0.5, at.getZ() + 0.5, 4 + random.nextInt(2), 1.1F + random.nextFloat() * 0.3F, (float) Math.cos(turn), (float) Math.sin(turn), random.nextFloat() * 10, Math.cos(lean) * LEAN, Math.sin(lean) * LEAN, random.nextLong());
    }
}
