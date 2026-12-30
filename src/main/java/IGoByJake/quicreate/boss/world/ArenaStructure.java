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
import IGoByJake.quicreate.worldgen.Hollows;
import IGoByJake.quicreate.worldgen.Land;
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
            Codec.intRange(1, 100).optionalFieldOf("sinkhole_one_in", 1).forGetter(s -> s.oneIn),
            Outside.CODEC.optionalFieldOf("rarer_outside").forGetter(s -> s.outside),
            Codec.INT.optionalFieldOf("beyond", 0).forGetter(s -> s.beyond),
            ResourceKey.codec(Registries.BIOME).optionalFieldOf("only_where_there_is").forGetter(s -> s.beside),
            net.minecraft.resources.ResourceLocation.CODEC.optionalFieldOf("opens_into").forGetter(s -> s.cavern)).apply(i, ArenaStructure::new));

    /** Outside this biome only one in so many of them comes to anything. */
    public record Outside(ResourceKey<Biome> biome, int oneIn) {
        static final Codec<Outside> CODEC = RecordCodecBuilder.create(i -> i.group(ResourceKey.codec(Registries.BIOME).fieldOf("biome").forGetter(Outside::biome),
                Codec.intRange(1, 100).fieldOf("one_in").forGetter(Outside::oneIn)).apply(i, Outside::new));
    }

    /** How many places it tries round the one it was given, and how far off they are. */
    private static final int[][] TRIES = {{0, 0}, {8, 0}, {0, 8}, {-8, 0}, {0, -8}};

    /** And at how many heights, if it is not told which. */
    private static final int HEIGHTS = 9;

    private final Arena arena;
    private final Where where;
    private final int at, to;
    /** Is it reached by a sinkhole, and by how many of them: one in so many. The others have ways to caves, like every other lair. */
    private final boolean sinkhole;
    private final int oneIn;
    private final Optional<Outside> outside;
    /** Not within so many chunks of the middle of the world. */
    private final int beyond;
    /** A biome that this world has to have somewhere. The Deep Dark is under the Overworld too. */
    private final Optional<ResourceKey<Biome>> beside;
    /** The set of the huge caverns its gate stands in the wall of, wherever there is one. */
    private final Optional<net.minecraft.resources.ResourceLocation> cavern;

    public ArenaStructure(StructureSettings settings, String arena, Where where, int at, Optional<Integer> to, boolean sinkhole, int oneIn, Optional<Outside> outside, int beyond, Optional<ResourceKey<Biome>> beside, Optional<net.minecraft.resources.ResourceLocation> cavern) {
        super(settings);
        this.arena = Arenas.get(arena);
        this.where = where;
        this.at = at;
        this.to = Math.max(at, to.orElse(at));
        this.sinkhole = sinkhole;
        this.oneIn = oneIn;
        this.outside = outside;
        this.beyond = beyond;
        this.beside = beside;
        this.cavern = cavern;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        if (beside.isPresent() && c.biomeSource().possibleBiomes().stream().noneMatch(b -> b.is(beside.get()))) return Optional.empty();
        if (Isles.out(c.chunkPos()) < beyond) return Optional.empty();
        int first = to > at ? at + c.random().nextInt(to - at + 1) : at;
        boolean hole = sinkhole && (oneIn == 1 || c.random().nextInt(oneIn) == 0) && !built(c);
        boolean rare = outside.isPresent() && c.random().nextInt(outside.get().oneIn) != 0;
        Hollows seen = where == Where.BELOW && !hole ? Hollows.of(c.chunkGenerator(), c.randomState()) : null;          // the same caves lie round every place and height it tries
        if (cavern.isPresent() && where == Where.BELOW && !hole) {
            GenerationStub s = beside(c, seen);
            if (s != null) return Optional.of(s);
        }
        java.util.Map<Long, Integer> tops = new java.util.HashMap<>();              // and the same ground over every height
        for (int[] t : TRIES) {
            int x = c.chunkPos().getMiddleBlockX() + t[0], z = c.chunkPos().getMiddleBlockZ() + t[1];
            for (int k = 0; k < (to > at ? HEIGHTS : 1); k++) {
                int y = at + Math.floorMod(first - at + k * (to - at) / HEIGHTS, to - at + 1);        // from the height it was given on, and round again from the bottom
                if (where == Where.BELOW && (!fits(c, x, y, z) || cuts(c, x, y, z))) continue;   // the cheapest question first
                GenerationStub s = switch (where) {
                    case BELOW -> below(c, x, y, z, seen, tops);
                    case GROUND -> ground(c, x, z);
                    case SEA -> sea(c, x, z);
                };
                if (s != null && fits(c, x, s.position().getY(), z) && clear(c, x, z) && !(rare && !biome(c, x, s.position().getY(), z).is(outside.get().biome))) return Optional.of(s);
            }
        }
        return Optional.empty();
    }

    private static boolean fits(GenerationContext c, int x, int y, int z) {
        return c.validBiome().test(biome(c, x, y, z));
    }

    private static net.minecraft.core.Holder<Biome> biome(GenerationContext c, int x, int y, int z) {
        return c.biomeSource().getNoiseBiome(x >> 2, y >> 2, z >> 2, c.randomState().sampler());
    }

    /** What stands on the ground and is not to be dug through by a sinkhole. */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.levelgen.structure.StructureSet> UNDUG = net.minecraft.tags.TagKey.create(Registries.STRUCTURE_SET, Bosses.id("no_sinkhole_warren"));

    /** Is there a spot for one of those round where the hole would be? Asked of where they can begin, for the structures themselves are not known yet. */
    private boolean built(GenerationContext c) {
        int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ() + arena.out + 16;
        for (var set : c.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getTagOrEmpty(UNDUG)) {
            if (!(set.value().placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement p)) continue;
            if (set.value().structures().stream().noneMatch(s -> s.structure().value().biomes().stream().anyMatch(c.biomeSource().possibleBiomes()::contains))) continue;      // of another world
            boolean ours = set.value().structures().stream().allMatch(s -> s.structure().value() instanceof ArenaStructure);
            for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
                ChunkPos at = p.getPotentialStructureChunk(c.seed(), (x >> 4) + i * p.spacing(), (z >> 4) + k * p.spacing());
                if (Math.hypot(at.getMiddleBlockX() - x, at.getMiddleBlockZ() - z) < (ours ? 54 : 100)) return true;      // an arena is as large as it is; villages sprawl
            }
        }
        return false;
    }

    private static final net.minecraft.resources.ResourceLocation PYRAMIDS = Bosses.id("desert_sites");
    /** How far the middle of the hall under one of those lies from where the building begins, and how deep under the ground that hall goes: both at most. */
    private static final int ASIDE = 34, UNDER = 56;

    /** Would it cut into the hall of the Captive Fossil? That one belongs to the building over it, so it is asked for by itself. */
    private boolean cuts(GenerationContext c, int x, int y, int z) {
        var set = c.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(PYRAMIDS);
        if (set == null || !(set.placement() instanceof net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement p) || !has(c, "martian_wastelands")) return false;
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            ChunkPos at = p.getPotentialStructureChunk(c.seed(), (x >> 4) + i * p.spacing(), (z >> 4) + k * p.spacing());
            if (Math.hypot(at.getMinBlockX() - x, at.getMinBlockZ() - z) < arena.out + Arenas.BONEYARD.out + ASIDE && y + arena.top + 4 > height(c, at.getMinBlockX(), at.getMinBlockZ()) - UNDER) return true;
        }
        return false;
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

    /** How far its gate is set back into the wall of a cavern, and how far off its own chunk its middle may lie at most. */
    private static final int BACK = 7, STRAY = 100;

    /** In the northern wall of the cavern next to it, at the foot of that, its gate wide open to all of it. */
    @Nullable
    private GenerationStub beside(GenerationContext c, @Nullable Hollows seen) {
        var big = IGoByJake.quicreate.worldgen.BigCave.of(c, cavern.get());
        if (big == null) return null;
        for (var ledge : big.ledges(arena.out, arena.deep, arena.top, BACK, seen)) {
            BlockPos end = ledge.at(), gate = end.north(BACK), centre = gate.north(arena.out);
            if (Math.abs(centre.getX() - c.chunkPos().getMiddleBlockX()) > STRAY || Math.abs(centre.getZ() - c.chunkPos().getMiddleBlockZ()) > STRAY) continue;
            if (centre.getY() + arena.deep <= c.heightAccessor().getMinBuildHeight() + 4 || !fits(c, end.getX(), end.getY(), end.getZ()) || centre.getY() + arena.top + 5 > lie(c, centre.getX(), centre.getZ())[0]) continue;
            if (!clear(c, centre.getX(), centre.getZ())) return null;
            if (cuts(c, centre.getX(), centre.getY(), centre.getZ())) continue;
            return new GenerationStub(end, pieces -> {
                pieces.addPiece(new ArenaPiece(arena, centre));
                pieces.addPiece(new WayPiece(arena, gate, end, WayPiece.MOUTH));
            });
        }
        return null;
    }

    @Nullable
    private GenerationStub below(GenerationContext c, int x, int y, int z, Hollows seen, java.util.Map<Long, Integer> tops) {
        if (y + arena.deep <= c.heightAccessor().getMinBuildHeight() + 4 || y + arena.top + 5 > tops.computeIfAbsent(ChunkPos.asLong(x, z), k -> lie(c, x, z)[0])) return null;
        BlockPos centre = new BlockPos(x, y, z), gate = centre.south(arena.out);
        if (seen == null) {
            if (!sinkhole) return null;
            BlockPos end = gate.south(cavern.isPresent() ? WayPiece.DEEP : 16);
            int sky = height(c, end.getX(), end.getZ()) - 1;
            return new GenerationStub(centre, pieces -> {
                pieces.addPiece(new ArenaPiece(arena, centre));
                if (cavern.isPresent()) pieces.addPiece(new WayPiece(arena, gate, end, WayPiece.HALL));          // a hall at the foot of the hole, open to every cave near it, and the gate wide open to that
                pieces.addPiece(new WayPiece(arena, gate, end, sky));
                if (cavern.isPresent()) pieces.addPiece(new WayPiece(arena, gate, gate.south(BACK), WayPiece.MOUTH));
            });
        }
        java.util.List<BlockPos> ends = new java.util.ArrayList<>();
        for (double way : WAYS) {
            BlockPos end = cave(gate, way, seen);
            if (end != null) ends.add(end);
        }
        if (ends.isEmpty()) return null;
        return new GenerationStub(centre, pieces -> {
            pieces.addPiece(new ArenaPiece(arena, centre));
            pieces.addPiece(new WayPiece(arena, gate, gate.south(WayPiece.DEEP), WayPiece.HALL));
            for (BlockPos end : ends) {                             // on from in there, not from the gate: it would be a ditch through its floor
                double dx = end.getX() - gate.getX(), dz = end.getZ() - gate.getZ(), far = Math.hypot(dx, dz), by = Math.min(20, far / 2) / Math.max(1, far);
                pieces.addPiece(new WayPiece(arena, gate.offset((int) (dx * by), 0, (int) (dz * by)), end, WayPiece.PLAIN));
            }
            pieces.addPiece(new WayPiece(arena, gate, gate.south(BACK), WayPiece.MOUTH));
        });
    }

    /** Straight out of its gate, and to either side: from each of those it takes the nearest cave, so there are up to three ways to come upon it. */
    private static final double[] WAYS = {0, 1.15, -1.15};
    /** How far off such a cave may be; and how far one has to be able to walk on from there for it to count as one. */
    private static final int FAR = 40, LEADS = 40;

    /** The nearest cave this way that leads somewhere, or null. */
    @Nullable
    private static BlockPos cave(BlockPos gate, double way, Hollows seen) {
        java.util.Set<Long> been = new java.util.HashSet<>();        // what has turned out to lead nowhere, once is enough
        for (int far = 4; far <= FAR; far += 3) for (double off : new double[]{0, 0.25, -0.25, 0.5, -0.5}) {
            // every fourth column only, so that all it looks at is worked out once
            int x = gate.getX() + (int) Math.round(Math.sin(way + off) * far) & ~3, z = gate.getZ() + Math.max(3, (int) Math.round(Math.cos(way + off) * far)) + 3 & ~3;
            int y = floor(x, gate.getY(), z, Math.min(12, 1 + far / 2), seen);
            if (y != Integer.MIN_VALUE && leads(new BlockPos(x, y, z), gate, seen, been)) return new BlockPos(x, y, z);
        }
        return null;
    }

    /** Can one walk on from here, in steps of four blocks, until one is far off? A hole one can stand in is not yet a cave. */
    private static boolean leads(BlockPos from, BlockPos gate, Hollows seen, java.util.Set<Long> been) {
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
                int y = floor(x, p.getY(), z, 5, seen);
                if (y != Integer.MIN_VALUE && been.add(BlockPos.asLong(x >> 2, y >> 2, z >> 2))) next.add(new BlockPos(x, y, z));
            }
        }
        return false;
    }

    /** Where one can stand in this column, five free blocks high, at most so far above or below this; MIN_VALUE if nowhere. */
    private static int floor(int x, int near, int z, int off, Hollows seen) {
        for (int up = 0; Math.abs(up) <= off; up = up <= 0 ? 1 - up : -up) {
            boolean open = !seen.air(x, near + up - 1, z);
            for (int k = 0; k < 5 && open; k++) open = seen.air(x, near + up + k, z);
            if (open) return near + up;
        }
        return Integer.MIN_VALUE;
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
