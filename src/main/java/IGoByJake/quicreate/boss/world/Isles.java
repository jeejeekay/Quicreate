package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Map;
import java.util.Optional;

/** What lies about in the Overworld's sea. It goes by the water, not by biomes: a skyblock's sea has every biome in it. */
public final class Isles {
    private Isles() {
    }

    /** Is there open sea here, deep enough, this far round? */
    static boolean open(Structure.GenerationContext c, int x, int z, int out, int sea) {
        for (int[] d : new int[][]{{0, 0}, {out, 0}, {-out, 0}, {0, out}, {0, -out}}) {
            NoiseColumn column = c.chunkGenerator().getBaseColumn(x + d[0], z + d[1], c.heightAccessor(), c.randomState());
            for (int y : new int[]{sea, sea - 6, sea - 12}) if (!column.getBlock(y).getFluidState().is(FluidTags.WATER)) return false;
            if (!column.getBlock(sea + 1).isAir()) return false;
        }
        return true;
    }

    /** How many chunks this is from the middle of the world, which is where a skyblock begins. */
    static double out(ChunkPos p) {
        return Math.hypot(p.x, p.z);
    }

    /** One of the {@link SmallIsle}s, of a kind drawn by lot. */
    public static class Small extends Structure {
        public static final Codec<Small> CODEC = RecordCodecBuilder.create(i -> i.group(settingsCodec(i),
                Codec.unboundedMap(SmallIsle.Kind.CODEC, ExtraCodecs.POSITIVE_INT).fieldOf("kinds").forGetter(s -> s.kinds),
                Codec.INT.optionalFieldOf("animals_beyond", 12).forGetter(s -> s.beyond)).apply(i, Small::new));

        private final Map<SmallIsle.Kind, Integer> kinds;
        /** Nearer to the middle of the world than this many chunks nobody finds a sheep. */
        private final int beyond;

        public Small(StructureSettings settings, Map<SmallIsle.Kind, Integer> kinds, int beyond) {
            super(settings);
            this.kinds = kinds;
            this.beyond = beyond;
        }

        @Override
        protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
            int x = c.chunkPos().getMiddleBlockX(), z = c.chunkPos().getMiddleBlockZ(), sea = c.chunkGenerator().getSeaLevel() - 1;
            if (!open(c, x, z, SmallIsle.OUT, sea)) return Optional.empty();
            RandomSource random = c.random();
            int lot = random.nextInt(kinds.values().stream().mapToInt(Integer::intValue).sum());
            SmallIsle.Kind kind = SmallIsle.Kind.BARE;
            for (SmallIsle.Kind k : SmallIsle.Kind.values()) if (kinds.containsKey(k) && (lot -= kinds.get(k)) < 0) {
                kind = k;
                break;
            }
            if (kind == SmallIsle.Kind.ANIMALS && out(c.chunkPos()) < beyond) kind = SmallIsle.Kind.BARE;
            SmallIsle.Kind it = kind;
            int seed = random.nextInt(1 << 20);
            BlockPos at = new BlockPos(x, sea, z);
            return Optional.of(new GenerationStub(at, pieces -> pieces.addPiece(new SmallIsle(it, at, seed))));
        }

        @Override
        public StructureType<?> type() {
            return Bosses.SMALL_ISLE.get();
        }
    }

    /** Scattered as usual, but none within so many chunks of the middle of the world. */
    public static class Spread extends RandomSpreadStructurePlacement {
        public static final Codec<Spread> CODEC = RecordCodecBuilder.create(i -> placementCodec(i).and(i.group(
                Codec.INT.fieldOf("spacing").forGetter(RandomSpreadStructurePlacement::spacing), Codec.INT.fieldOf("separation").forGetter(RandomSpreadStructurePlacement::separation),
                Codec.INT.fieldOf("beyond").forGetter(p -> p.beyond))).apply(i, Spread::new));

        private final int beyond;

        @SuppressWarnings("deprecation")
        public Spread(Vec3i offset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> zone, int spacing, int separation, int beyond) {
            super(offset, method, frequency, salt, zone, spacing, separation, RandomSpreadType.LINEAR);
            this.beyond = beyond;
        }

        @Override
        protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
            return Math.hypot(x, z) >= beyond && super.isPlacementChunk(state, x, z);
        }

        @Override
        public StructurePlacementType<?> type() {
            return Bosses.SEA_SPREAD.get();
        }
    }

    /** In exactly one chunk of the world: so many chunks from its middle, which way depends on the seed. One of these so that /locate finds it. */
    public static class NearSpawn extends RandomSpreadStructurePlacement {
        public static final Codec<NearSpawn> CODEC = RecordCodecBuilder.create(i -> placementCodec(i).and(i.group(
                Codec.INT.fieldOf("from").forGetter(p -> p.from), Codec.INT.fieldOf("to").forGetter(p -> p.to))).apply(i, NearSpawn::new));

        private final int from, to;

        @SuppressWarnings("deprecation")
        public NearSpawn(Vec3i offset, FrequencyReductionMethod method, float frequency, int salt, Optional<ExclusionZone> zone, int from, int to) {
            super(offset, method, frequency, salt, zone, 1024, 512, RandomSpreadType.LINEAR);
            this.from = from;
            this.to = to;
        }

        public ChunkPos chunk(long seed) {
            RandomSource random = RandomSource.create(seed + salt());
            double a = random.nextDouble() * Math.PI * 2, r = from + random.nextDouble() * (to - from);
            return new ChunkPos((int) Math.round(Math.cos(a) * r), (int) Math.round(Math.sin(a) * r));
        }

        @Override
        public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
            return chunk(seed);
        }

        @Override
        protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
            return chunk(state.getLevelSeed()).equals(new ChunkPos(x, z));
        }

        @Override
        public StructurePlacementType<?> type() {
            return Bosses.NEAR_SPAWN.get();
        }
    }
}
