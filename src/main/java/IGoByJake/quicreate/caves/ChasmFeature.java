package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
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
 * Abyssal chasms on a planet with no oceans (Glacio). Alex's Caves doesn't shape its chasm at all (in the Overworld
 * it is just the caves under a deep ocean, flooded by the sea), so here it is carved: in every column with the
 * target biome somewhere below, wherever a winding 2D noise is near zero the rock is cut from the floor up through
 * the surface, flooded up to water_level and open to the sky above it. The cut widens below the water into flooded
 * caverns, so a chasm is a narrow ravine at the top opening onto a big drowned gorge.
 * <p>Placed with no placement modifiers in the target biome (raw generation), so it runs once per chunk holding the
 * biome; it reads and writes only that chunk, and every column is worked out from the world seed alone.
 *
 * @param biome        the cave biome whose columns get chasms
 * @param scale        size of the noise, in blocks (bigger = longer, straighter chasms further apart)
 * @param width        half-width of the chasm at the top, as noise units (about scale × width / 1.3 blocks)
 * @param widen        how much wider it gets below the water (1 = twice as wide)
 * @param widenDepth   blocks below the water over which it widens
 * @param waterLevel   world y the chasm is flooded up to
 * @param floor        blocks above the bottom of the world it stops (left as rock)
 */
public class ChasmFeature extends Feature<ChasmFeature.Config> {

    public record Config(ResourceKey<Biome> biome, float scale, float width, float widen, int widenDepth, int waterLevel, int floor)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceKey.codec(Registries.BIOME).fieldOf("biome").forGetter(Config::biome),
                Codec.floatRange(8, 2048).fieldOf("scale").forGetter(Config::scale),
                Codec.floatRange(0, 1).fieldOf("width").forGetter(Config::width),
                Codec.floatRange(0, 8).optionalFieldOf("widen", 1.5F).forGetter(Config::widen),
                Codec.intRange(1, 256).optionalFieldOf("widen_depth", 30).forGetter(Config::widenDepth),
                Codec.intRange(-2048, 2048).fieldOf("water_level").forGetter(Config::waterLevel),
                Codec.intRange(0, 64).optionalFieldOf("floor", 6).forGetter(Config::floor)
        ).apply(i, Config::new));
    }

    private static long noiseSeed = Long.MIN_VALUE;
    private static SimplexNoise band, warpX, warpZ;

    public ChasmFeature(Codec<Config> codec) {
        super(codec);
    }

    private static synchronized void noises(long seed) {
        if (seed == noiseSeed && band != null) return;
        band = new SimplexNoise(new LegacyRandomSource(seed ^ 0x5C4A53L));
        warpX = new SimplexNoise(new LegacyRandomSource(seed ^ 0x77A19L));
        warpZ = new SimplexNoise(new LegacyRandomSource(seed ^ 0x2D6E1L));
        noiseSeed = seed;
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        Config cfg = ctx.config();
        WorldGenLevel level = ctx.level();
        noises(level.getSeed());
        ChunkAccess chunk = level.getChunk(ctx.origin());
        ChunkWriter w = new ChunkWriter(chunk);
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        int bottom = level.getMinBuildHeight() + cfg.floor();
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx, z = z0 + lz;
                // the biome somewhere below (it is underground only)
                boolean chasm = false;
                for (int y = bottom + 8; y <= cfg.waterLevel() && !chasm; y += 12) {
                    chasm = level.getBiome(p.set(x, y, z)).is(cfg.biome());
                }
                if (!chasm) continue;
                double s = cfg.scale();
                double wx = x + warpX.getValue(x / (s * 0.5), z / (s * 0.5)) * s * 0.25;
                double wz = z + warpZ.getValue(x / (s * 0.5), z / (s * 0.5)) * s * 0.25;
                double n = Math.abs(band.getValue(wx / s, wz / s));
                double maxWidth = cfg.width() * (1 + cfg.widen());
                if (n >= maxWidth) continue;
                int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, lx, lz);
                for (int y = bottom; y <= top; y++) {
                    double deep = Mth.clamp((cfg.waterLevel() - y) / (double) cfg.widenDepth(), 0, 1);
                    // rounded floor: it narrows again over the last few blocks above the bottom
                    double floorTaper = Mth.clamp((y - bottom) / 6.0, 0.3, 1);
                    double half = cfg.width() * (1 + cfg.widen() * deep * deep * (3 - 2 * deep)) * floorTaper;
                    if (n >= half) continue;
                    BlockState b = w.get(lx, y, lz);
                    if (b.is(Blocks.BEDROCK)) continue;
                    w.set(lx, y, lz, y > cfg.waterLevel() ? air : water);
                }
            }
        }
        w.finish();
        return w.changed();
    }
}
