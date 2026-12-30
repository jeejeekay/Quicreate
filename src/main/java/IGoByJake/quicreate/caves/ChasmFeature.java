package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Cuts an abyssal chasm (where: {@link ChasmField}) out of a planet without oceans, open to the sky from end to end: a broken shoulder, cliffs
 * down into the water, a ledge not far under it, and then the drop to the floor. Every column has one height and nothing hangs over it, so
 * nothing is left standing in the air, and the caves in its walls and under its floor are closed with rock, so that no water stands
 * beside an empty hole.
 * <p>Placed with no placement modifiers in the chasm's biome (raw generation), so it runs once for each of its chunks and writes only there.
 */
public class ChasmFeature extends Feature<ChasmFeature.Config> {

    /** @param waterLevel the height the water stands at; floor = blocks over the bottom of the world its ground lies; rock and mud = what closes caves and what lies on the ground */
    public record Config(int waterLevel, int floor, BlockState rock, BlockState mud) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(-2048, 2048).fieldOf("water_level").forGetter(Config::waterLevel),
                Codec.intRange(1, 64).optionalFieldOf("floor", 6).forGetter(Config::floor),
                BlockState.CODEC.fieldOf("rock").forGetter(Config::rock),
                BlockState.CODEC.fieldOf("mud").forGetter(Config::mud)
        ).apply(i, Config::new));
    }

    /** The shoulder: so wide, and so many blocks down over it. The ledge: so deep under water, and so wide. */
    private static final double SHOULDER = 9, FALLS = 12, UNDER = 9, LEDGE = 5;
    private static final SimplexNoise ROUGH = new SimplexNoise(new LegacyRandomSource(0x5C4A53L));

    public ChasmFeature(Codec<Config> codec) {
        super(codec);
    }

    /** The height of the ground so many blocks in from the rim. */
    static double ground(double in, double was, double water, double bed) {
        if (in <= 0) return was;
        double edge = was - FALLS;
        if (in < SHOULDER) return was - FALLS * (Math.floor(in / 2.25) + 1) / 4;           // in four broad steps
        double ledge = water - UNDER, to = SHOULDER + Math.max(0, edge - ledge) / 4;
        if (in < to) return edge - (in - SHOULDER) * 4;
        if (in < to + LEDGE) return Math.min(edge, ledge);
        return Math.max(bed, Math.min(edge, ledge) - (in - to - LEDGE) * 6);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        Config cfg = ctx.config();
        WorldGenLevel level = ctx.level();
        ChunkAccess chunk = level.getChunk(ctx.origin());
        ChunkWriter w = new ChunkWriter(chunk);
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), bottom = level.getMinBuildHeight(), water = cfg.waterLevel();
        BlockState air = Blocks.AIR.defaultBlockState(), sea = Blocks.WATER.defaultBlockState();
        for (int lx = 0; lx < 16; lx++) for (int lz = 0; lz < 16; lz++) {
            int x = x0 + lx, z = z0 + lz;
            double in = ChasmField.inside(level.getLevel(), x, z);
            if (in <= -4) continue;
            if (in <= 2) {                                                                // low ground at the rim: a bank, or the water would stand there with nothing beside it
                int low = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
                if (low < water + 2) {
                    for (int y = water + 2; y > bottom; y--) {
                        BlockState b = w.get(lx, y, lz);
                        if (b.isAir() || !b.getFluidState().isEmpty()) w.set(lx, y, lz, cfg.rock());
                    }
                    continue;
                }
            }
            if (in <= 0) continue;
            in = Math.max(0.01, in + ROUGH.getValue(x / 11.0, z / 11.0) * 1.8 * Math.min(1, in / 6));
            int was = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
            double bed = bottom + cfg.floor() + 2.5 + ROUGH.getValue(x / 30.0, z / 30.0) * 2.5;
            int now = Mth.clamp((int) Math.round(ground(in, was, water, bed)), bottom + 1, was);
            for (int y = Math.max(was, water); y > now; y--) w.set(lx, y, lz, y > water ? air : sea);
            for (int y = now; y > bottom; y--) {
                BlockState b = w.get(lx, y, lz);
                if (b.isAir() || !b.getFluidState().isEmpty()) w.set(lx, y, lz, cfg.rock());
            }
            if (now < water - UNDER - 2 && now <= bed + 1 && !w.get(lx, now, lz).is(Blocks.BEDROCK)) w.set(lx, now, lz, cfg.mud());
        }
        w.finish();
        return w.changed();
    }
}
