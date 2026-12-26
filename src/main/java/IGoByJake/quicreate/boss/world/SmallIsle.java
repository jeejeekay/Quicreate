package IGoByJake.quicreate.boss.world;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BeetrootBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/** A scrap of land in the sea, ten to sixteen blocks across and closed underneath. Mostly grass and stone; now and then somebody's last carrot. */
public class SmallIsle extends LairPiece {
    public enum Kind implements StringRepresentable {
        BARE, GARDEN, ANIMALS, TREE, STACKS, RING;

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    static final int OUT = 11;
    private static final int DEEP = 15, TOP = 13;
    private static final List<EntityType<? extends Animal>> HERD = List.of(EntityType.SHEEP, EntityType.COW, EntityType.PIG, EntityType.CHICKEN);
    private static final List<ResourceKey<ConfiguredFeature<?, ?>>> TREES = List.of(TreeFeatures.OAK, TreeFeatures.BIRCH, TreeFeatures.SPRUCE, TreeFeatures.ACACIA, TreeFeatures.JUNGLE_TREE_NO_VINE, TreeFeatures.CHERRY, TreeFeatures.DARK_OAK);

    private final Kind kind;
    /** The highest block of the sea, in the middle. */
    private final BlockPos at;
    private final int seed;
    /** How big it is, how much longer than wide, and which way it lies. */
    private final double big, longer, turn;

    public SmallIsle(Kind kind, BlockPos at, int seed) {
        super(Bosses.SMALL_ISLE_PIECE.get(), 0, new BoundingBox(at.getX() - OUT, at.getY() - DEEP, at.getZ() - OUT, at.getX() + OUT, at.getY() + TOP, at.getZ() + OUT));
        this.kind = kind;
        this.at = at;
        this.seed = seed;
        RandomSource r = RandomSource.create(seed);
        big = kind == Kind.RING ? 6.2 : 4.6 + r.nextDouble() * 2;
        longer = 1 + r.nextDouble() * 0.35;
        turn = r.nextDouble() * Math.PI;
    }

    public SmallIsle(CompoundTag tag) {
        this(Kind.valueOf(tag.getString("Kind").toUpperCase(Locale.ROOT)), NbtUtils.readBlockPos(tag.getCompound("At")), tag.getInt("Seed"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("Kind", kind.getSerializedName());
        tag.put("At", NbtUtils.writeBlockPos(at));
        tag.putInt("Seed", seed);
    }

    private double wave(double x, double y, double z, double size) {
        return Arena.wave(x + seed % 997, y, z + seed / 997 % 997, size);
    }

    private int roll(int x, int y, int z) {
        return Arena.roll(x + seed % 991, y, z - seed % 787);
    }

    /** How far out this is: 0 the middle, 1 the shore. The shore runs in and out. */
    private double shore(int x, int z) {
        double c = Math.cos(turn), s = Math.sin(turn), a = (x * c + z * s) / longer, b = -x * s + z * c;
        return Math.hypot(a, b) / (big * (1 + 0.24 * wave(x, 0, z, 5)));
    }

    /** The height of its highest block here, from the sea's. Lower than any of it: open water. */
    private int ground(int x, int z) {
        double d = shore(x, z);
        if (kind == Kind.STACKS) {
            double high = -2 - d * d * 4;
            for (int i = 0; i < 3 + seed % 2; i++) {               // each a stump of rock, thinner towards the top
                double a = turn * 2 + i * 2.3, r = i == 0 ? 0.8 : 3.2 + roll(i, 1, 0) / 60.0, tall = 3 + roll(i, 2, 0) / 13.0, wide = 1.5 + tall * 0.13;
                double off = Math.hypot(x - Math.cos(a) * r, z - Math.sin(a) * r) + 0.4 * wave(x, 3, z, 2);
                if (off < wide + 1.4) high = Math.max(high, off < wide * 0.55 ? tall : tall * (1 - (off - wide * 0.55) / (wide * 0.7 + 1.4)) - 0.5);
            }
            return d > 1.35 ? -99 : (int) Math.round(high);
        }
        if (d > 1.25) return -99;
        if (kind == Kind.RING) return (int) Math.round(d < 0.44 ? -1.6 : 1.5 - Math.pow(Math.abs(d - 0.74) / 0.24, 2) * 1.6);
        return (int) Math.round(2.3 * (1 - d * d) + 0.5 * wave(x, 1, z, 3) - (d > 1 ? (d - 1) * 9 : 0));
    }

    /** And of its lowest. It hangs in the sea like the root of a tooth. */
    private int root(int x, int z) {
        double in = Math.max(0, 1 - Math.pow(shore(x, z) / 1.25, 2));
        return (int) Math.round(-2 - 7.5 * Math.pow(in, 0.7) * (0.85 + 0.3 * wave(x, 7, z, 4)) - 3 * Math.max(0, wave(x, 9, z, 2.2)) * in);
    }

    @Nullable
    private BlockState at(int x, int y, int z) {
        int top = ground(x, z), low = root(x, z);
        if (y > top || y < low) return null;
        int under = top - y;
        BlockState stone = (wave(x, y, z, 3) > 0.5 ? Blocks.ANDESITE : wave(x, y + 9, z, 3) > 0.62 ? Blocks.GRAVEL : Blocks.STONE).defaultBlockState();
        if (y == low && stone.is(Blocks.GRAVEL)) stone = Blocks.STONE.defaultBlockState();               // or it would trickle away
        switch (kind) {
            case STACKS -> {
                int n = roll(x, y, z);
                if (n == 0 && under > 0) {                          // about three in all of it: a head start for whoever takes the trouble, and no way round the sieve
                    int k = roll(x, y + 31, z);
                    if (k < 22) return (k < 10 ? Blocks.COAL_ORE : k < 16 ? Blocks.COPPER_ORE : Blocks.IRON_ORE).defaultBlockState();
                }
                return y < 0 && n < 14 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : stone.is(Blocks.GRAVEL) ? Blocks.COBBLESTONE.defaultBlockState() : stone;
            }
            case RING -> {
                return under > 2 ? (under > 4 ? stone : Blocks.SANDSTONE.defaultBlockState()) : wave(x, 2, z, 2.4) > 0.42 && top < 1 ? Blocks.CLAY.defaultBlockState() : y == low ? Blocks.SANDSTONE.defaultBlockState() : Blocks.SAND.defaultBlockState();
            }
            default -> {
                if (top <= 0 && under < 2) return (wave(x, 2, z, 3) > 0.1 && y > low ? Blocks.GRAVEL : Blocks.DIRT).defaultBlockState();
                if (under == 0) return Blocks.GRASS_BLOCK.defaultBlockState();
                return under <= 2 ? Blocks.DIRT.defaultBlockState() : stone;
            }
        }
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pos) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = -OUT; x <= OUT; x++) for (int z = -OUT; z <= OUT; z++) {
            if (!box.isInside(p.set(at.getX() + x, at.getY(), at.getZ() + z))) continue;
            for (int y = -DEEP; y <= TOP; y++) {
                BlockState s = at(x, y, z);
                if (s != null) level.setBlock(p.set(at.getX() + x, at.getY() + y, at.getZ() + z), Arena.firm(level, p, s), Block.UPDATE_CLIENTS);
            }
            int top = ground(x, z);
            if (kind != Kind.STACKS && kind != Kind.RING && top > 0 && at(x, top, z).is(Blocks.GRASS_BLOCK) && roll(x, 6, z) < 16) put(level, box, x, top + 1, z, (roll(x, 7, z) < 12 ? Blocks.DANDELION : Blocks.GRASS).defaultBlockState());
            if (kind == Kind.RING && top == 0 && roll(x, 6, z) < 34 && wet(x, z) && level.getBlockState(p.set(at.getX() + x, at.getY(), at.getZ() + z)).is(Blocks.SAND)) for (int k = 1; k <= 1 + roll(x, 8, z) % 3; k++) put(level, box, x, k, z, Blocks.SUGAR_CANE.defaultBlockState());
        }
        RandomSource own = RandomSource.create(seed + 77L);
        switch (kind) {
            case GARDEN -> garden(level, box, own);
            case ANIMALS -> herd(level, box, own);
            case TREE -> tree(level, generator, box, own);
            default -> { }
        }
    }

    private void put(WorldGenLevel level, BoundingBox box, int x, int y, int z, BlockState s) {
        BlockPos p = at.offset(x, y, z);
        if (box.isInside(p)) level.setBlock(p, s, Block.UPDATE_CLIENTS);
    }

    /** Is there water beside the ground here, for cane? */
    private boolean wet(int x, int z) {
        return ground(x + 1, z) < 0 || ground(x - 1, z) < 0 || ground(x, z + 1) < 0 || ground(x, z - 1) < 0;
    }

    /** One to four plants, each by itself, whatever has lived. */
    private void garden(WorldGenLevel level, BoundingBox box, RandomSource random) {
        for (int i = 0, n = 1 + random.nextInt(4), tries = 0; i < n && tries < 60; tries++) {
            int x = random.nextInt(9) - 4, z = random.nextInt(9) - 4, top = ground(x, z), what = random.nextInt(9);
            if (top < 1) continue;
            i++;
            if (what == 8) {
                put(level, box, x, top + 1, z, (random.nextBoolean() ? Blocks.PUMPKIN : Blocks.MELON).defaultBlockState());
                continue;
            }
            put(level, box, x, top, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            put(level, box, x, top + 1, z, switch (what % 4) {
                case 0 -> Blocks.CARROTS.defaultBlockState().setValue(CropBlock.AGE, 7);
                case 1 -> Blocks.POTATOES.defaultBlockState().setValue(CropBlock.AGE, 7);
                case 2 -> Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7);
                default -> Blocks.BEETROOTS.defaultBlockState().setValue(BeetrootBlock.AGE, 3);
            });
        }
    }

    private void herd(WorldGenLevel level, BoundingBox box, RandomSource random) {
        EntityType<? extends Animal> kind = HERD.get(random.nextInt(HERD.size()));
        for (int i = 0, n = 2 + random.nextInt(3), tries = 0; i < n && tries < 60; tries++) {
            int x = random.nextInt(7) - 3, z = random.nextInt(7) - 3, top = ground(x, z);
            if (top < 1) continue;
            i++;
            BlockPos p = at.offset(x, top + 1, z);
            if (!box.isInside(p)) continue;
            Animal a = kind.create(level.getLevel());
            if (a == null) continue;
            a.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, random.nextFloat() * 360, 0);
            a.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null, null);
            a.setPersistenceRequired();
            level.addFreshEntity(a);
        }
    }

    private void tree(WorldGenLevel level, ChunkGenerator generator, BoundingBox box, RandomSource random) {
        BlockPos p = at.above(ground(0, 0) + 1);
        if (!box.isInside(p)) return;
        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getHolder(TREES.get(random.nextInt(TREES.size()))).map(Holder::value).ifPresent(t -> t.place(level, generator, random, p));
    }
}
