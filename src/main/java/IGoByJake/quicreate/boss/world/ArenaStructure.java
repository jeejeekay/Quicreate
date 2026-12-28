package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.caves.HoodooField;
import IGoByJake.quicreate.caves.VolcanoField;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import IGoByJake.quicreate.worldgen.Land;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Optional;

/**
 * Puts an {@link Arena} into the world: at a fixed height under the ground, with a way to its gate; on the ground; or in the sea.
 * It is its own middle that has to lie in one of the structure's biomes, so a lair under the ground asks for a cave biome.
 */
public class ArenaStructure extends Structure {
    public enum Where implements StringRepresentable {
        /** at = the height of its floor, or the lowest it can be, up to {@code to}. Caves that lead somewhere have to be near its gate, or else it gets a sinkhole of its own. */
        BELOW,
        /** at = how far its floor lies above the ground. */
        GROUND,
        /** at = where the sea's highest block lies, seen from its floor. */
        SEA;

        public static final Codec<Where> CODEC = StringRepresentable.fromEnum(Where::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Codec<ArenaStructure> CODEC = RecordCodecBuilder.create(i -> i.group(settingsCodec(i),
            Codec.STRING.fieldOf("arena").forGetter(s -> s.arena.id),
            Where.CODEC.fieldOf("where").forGetter(s -> s.where),
            Codec.INT.fieldOf("at").forGetter(s -> s.at),
            Codec.INT.optionalFieldOf("to").forGetter(s -> s.to > s.at ? Optional.of(s.to) : Optional.empty()),
            Codec.BOOL.optionalFieldOf("sinkhole", false).forGetter(s -> s.sinkhole),
            Codec.INT.optionalFieldOf("beyond", 0).forGetter(s -> s.beyond),
            ResourceKey.codec(Registries.BIOME).optionalFieldOf("only_where_there_is").forGetter(s -> s.beside)).apply(i, ArenaStructure::new));

    /** How many places it tries round the one it was given, and how far off they are. */
    private static final int[][] TRIES = {{0, 0}, {8, 0}, {0, 8}, {-8, 0}, {0, -8}};

    /** And at how many heights, if it is not told which. */
    private static final int HEIGHTS = 9;

    private final Arena arena;
    private final Where where;
    private final int at, to;
    private final boolean sinkhole;
    /** Not within so many chunks of the middle of the world. */
    private final int beyond;
    /** A biome that this world has to have somewhere. The Deep Dark is under the Overworld too. */
    private final Optional<ResourceKey<Biome>> beside;

    public ArenaStructure(StructureSettings settings, String arena, Where where, int at, Optional<Integer> to, boolean sinkhole, int beyond, Optional<ResourceKey<Biome>> beside) {
        super(settings);
        this.arena = Arenas.get(arena);
        this.where = where;
        this.at = at;
        this.to = Math.max(at, to.orElse(at));
        this.sinkhole = sinkhole;
        this.beyond = beyond;
        this.beside = beside;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        if (beside.isPresent() && c.biomeSource().possibleBiomes().stream().noneMatch(b -> b.is(beside.get()))) return Optional.empty();
        if (Isles.out(c.chunkPos()) < beyond) return Optional.empty();
        int first = to > at ? at + c.random().nextInt(to - at + 1) : at;
        java.util.Map<Long, NoiseColumn> seen = new java.util.HashMap<>();          // the same caves lie round every place and height it tries
        java.util.Map<Long, Integer> tops = new java.util.HashMap<>();              // and the same ground over every height
        for (int[] t : TRIES) {
            int x = c.chunkPos().getMiddleBlockX() + t[0], z = c.chunkPos().getMiddleBlockZ() + t[1];
            for (int k = 0; k < (to > at ? HEIGHTS : 1); k++) {
                int y = at + Math.floorMod(first - at + k * (to - at) / HEIGHTS, to - at + 1);        // from the height it was given on, and round again from the bottom
                if (where == Where.BELOW && !fits(c, x, y, z)) continue;   // the cheapest question first
                GenerationStub s = switch (where) {
                    case BELOW -> below(c, x, y, z, seen, tops);
                    case GROUND -> ground(c, x, z);
                    case SEA -> sea(c, x, z);
                };
                if (s != null && fits(c, x, s.position().getY(), z) && clear(c, x, z)) return Optional.of(s);
            }
        }
        return Optional.empty();
    }

    private static boolean fits(GenerationContext c, int x, int y, int z) {
        return c.validBiome().test(c.biomeSource().getNoiseBiome(x >> 2, y >> 2, z >> 2, c.randomState().sampler()));
    }

    /** Lowest and highest ground over it, or under it. */
    private int[] lie(GenerationContext c, int x, int z) {
        int r = arena.out * 2 / 3, low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        for (int[] d : new int[][]{{0, 0}, {r, 0}, {-r, 0}, {0, r}, {0, -r}}) {
            int h = height(c, x + d[0], z + d[1]);
            low = Math.min(low, h);
            high = Math.max(high, h);
        }
        return new int[]{low, high};
    }

    @Nullable
    private GenerationStub below(GenerationContext c, int x, int y, int z, java.util.Map<Long, NoiseColumn> seen, java.util.Map<Long, Integer> tops) {
        if (y + arena.deep <= c.heightAccessor().getMinBuildHeight() + 4 || y + arena.top + 5 > tops.computeIfAbsent(ChunkPos.asLong(x, z), k -> lie(c, x, z)[0])) return null;
        BlockPos centre = new BlockPos(x, y, z), gate = centre.south(arena.out);
        if (sinkhole) {
            BlockPos end = gate.south(16);
            int sky = height(c, end.getX(), end.getZ()) - 1;
            return new GenerationStub(centre, pieces -> {
                pieces.addPiece(new ArenaPiece(arena, centre));
                pieces.addPiece(new WayPiece(arena, gate, end, sky));
            });
        }
        java.util.List<BlockPos> ends = new java.util.ArrayList<>();
        for (double way : WAYS) {
            BlockPos end = cave(c, gate, way, seen);
            if (end != null) ends.add(end);
        }
        if (ends.isEmpty()) return null;
        return new GenerationStub(centre, pieces -> {
            pieces.addPiece(new ArenaPiece(arena, centre));
            for (BlockPos end : ends) pieces.addPiece(new WayPiece(arena, gate, end, 0));
        });
    }

    /** Straight out of its gate, and to either side: from each of those it takes the nearest cave, so there are up to three ways to come upon it. */
    private static final double[] WAYS = {0, 1.15, -1.15};
    /** How far off such a cave may be; and how far one has to be able to walk on from there for it to count as one. */
    private static final int FAR = 40, LEADS = 40;

    /** The nearest cave this way that leads somewhere, or null. */
    @Nullable
    private static BlockPos cave(GenerationContext c, BlockPos gate, double way, java.util.Map<Long, NoiseColumn> seen) {
        java.util.Set<Long> been = new java.util.HashSet<>();        // what has turned out to lead nowhere, once is enough
        for (int far = 4; far <= FAR; far += 3) for (double off : new double[]{0, 0.25, -0.25, 0.5, -0.5}) {
            // every fourth column only, so that all it looks at is worked out once
            int x = gate.getX() + (int) Math.round(Math.sin(way + off) * far) & ~3, z = gate.getZ() + Math.max(3, (int) Math.round(Math.cos(way + off) * far)) + 3 & ~3;
            int y = floor(c, x, gate.getY(), z, Math.min(12, 1 + far / 2), seen);
            if (y != Integer.MIN_VALUE && leads(c, new BlockPos(x, y, z), gate, seen, been)) return new BlockPos(x, y, z);
        }
        return null;
    }

    /** Can one walk on from here, in steps of four blocks, until one is far off? A hole one can stand in is not yet a cave. */
    private static boolean leads(GenerationContext c, BlockPos from, BlockPos gate, java.util.Map<Long, NoiseColumn> seen, java.util.Set<Long> been) {
        java.util.ArrayDeque<BlockPos> next = new java.util.ArrayDeque<>();
        if (!been.add(BlockPos.asLong(from.getX() >> 2, from.getY() >> 2, from.getZ() >> 2))) return false;
        next.add(from);
        int looked = 0;
        while (!next.isEmpty() && looked++ < 160) {
            BlockPos p = next.poll();
            if (Math.hypot(p.getX() - from.getX(), p.getZ() - from.getZ()) >= LEADS) return true;
            for (int[] d : new int[][]{{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
                int x = p.getX() + d[0], z = p.getZ() + d[1];
                if (z < gate.getZ() && Math.abs(x - gate.getX()) < 30) continue;                        // that is where the arena will be
                int y = floor(c, x, p.getY(), z, 5, seen);
                if (y != Integer.MIN_VALUE && been.add(BlockPos.asLong(x >> 2, y >> 2, z >> 2))) next.add(new BlockPos(x, y, z));
            }
        }
        return false;
    }

    /** Where one can stand in this column, five free blocks high, at most so far above or below this; MIN_VALUE if nowhere. */
    private static int floor(GenerationContext c, int x, int near, int z, int off, java.util.Map<Long, NoiseColumn> seen) {
        for (int up = 0; Math.abs(up) <= off; up = up <= 0 ? 1 - up : -up) {
            boolean open = !air(c, x, near + up - 1, z, seen);
            for (int k = 0; k < 5 && open; k++) open = air(c, x, near + up + k, z, seen);
            if (open) return near + up;
        }
        return Integer.MIN_VALUE;
    }

    /** Working out a whole column of the land takes long, and hardly any of it is ever asked for: so it is done 32 blocks at a time. */
    private static boolean air(GenerationContext c, int x, int y, int z, java.util.Map<Long, NoiseColumn> seen) {
        int part = Math.floorDiv(y, 32);
        return seen.computeIfAbsent(BlockPos.asLong(x, part, z), k -> {
            NoiseColumn column = c.chunkGenerator().getBaseColumn(x, z, LevelHeightAccessor.create(part * 32, 32), c.randomState());
            return column == null ? new NoiseColumn(part * 32, new net.minecraft.world.level.block.state.BlockState[0]) : column;       // over or under all land there is nothing, not even a column
        }).getBlock(y).isAir();
    }

    @Nullable
    private GenerationStub ground(GenerationContext c, int x, int z) {
        int[] lie = lie(c, x, z);
        if (lie[1] - lie[0] > 7) return null;                      // too steep to stand on
        BlockPos centre = new BlockPos(x, (lie[0] + lie[1]) / 2 + at, z);
        return new GenerationStub(centre, pieces -> pieces.addPiece(new ArenaPiece(arena, centre)));
    }

    @Nullable
    private GenerationStub sea(GenerationContext c, int x, int z) {
        int sea = c.chunkGenerator().getSeaLevel() - 1;
        if (!Isles.open(c, x, z, arena.out, sea)) return null;
        BlockPos centre = new BlockPos(x, sea - at, z);
        return new GenerationStub(centre, pieces -> pieces.addPiece(new ArenaPiece(arena, centre)));
    }

    /** Not in a volcano, nor in the maze round the Cursed Pyramid. Only Venus and Mars have those. */
    private boolean clear(GenerationContext c, int x, int z) {
        if (where == Where.SEA) return true;
        ChunkPos chunk = new ChunkPos(x >> 4, z >> 4);
        int far = arena.out + (where == Where.BELOW ? 52 : 8);
        boolean venus = has(c, "venus_wastelands"), mars = has(c, "martian_wastelands");
        return !(venus && !VolcanoField.near(c.registryAccess(), c.chunkGenerator(), c.randomState(), c.structureTemplateManager(), c.heightAccessor(), c.seed(), null, chunk, far).isEmpty()
                || mars && !HoodooField.near(c.registryAccess(), c.chunkGenerator(), c.randomState(), c.heightAccessor(), c.seed(), null, chunk, far).isEmpty());
    }

    private static boolean has(GenerationContext c, String biome) {
        return c.biomeSource().possibleBiomes().stream().anyMatch(b -> b.unwrapKey().map(k -> k.location().getNamespace().equals("ad_astra") && k.location().getPath().equals(biome)).orElse(false));
    }

    private int height(GenerationContext c, int x, int z) {
        return Land.top(c.chunkGenerator(), x, z, c.heightAccessor(), c.randomState());
    }

    @Override
    public StructureType<?> type() {
        return Bosses.ARENA.get();
    }
}
