package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * {@code quicreate:volcano_hill}: a small volcano on the Venus plains: a cone of Venus stone with a crater at the top,
 * a lava pool in it, and infernal spire block lining the crater. A raised rim round the crater always stands at least
 * a block over the pool (the lava is placed still, without updates, so nothing flows while chunks load). Centred near the middle of its chunk so it stays
 * inside the area a feature may build in (radius at most 22).
 * <ul>
 *   <li>{@code radius_min} / {@code radius_max}: the foot.</li>
 *   <li>{@code height_min} / {@code height_max}: the peak above the ground.</li>
 *   <li>{@code crater}: the crater's radius as a share of the foot's.</li>
 *   <li>{@code crater_depth}: how far the crater floor sits under the rim.</li>
 *   <li>{@code lava}: depth of the lava pool (0 = none).</li>
 *   <li>{@code lining}: thickness of infernal spire block round the crater.</li>
 * </ul>
 */
public class VolcanoHillFeature extends Feature<VolcanoHillFeature.Config> {

    public record Config(int radiusMin, int radiusMax, int heightMin, int heightMax, float crater, int craterDepth, int lava, int lining)
            implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(4, 22).optionalFieldOf("radius_min", 12).forGetter(Config::radiusMin),
                Codec.intRange(4, 22).optionalFieldOf("radius_max", 20).forGetter(Config::radiusMax),
                Codec.intRange(2, 64).optionalFieldOf("height_min", 10).forGetter(Config::heightMin),
                Codec.intRange(2, 64).optionalFieldOf("height_max", 22).forGetter(Config::heightMax),
                Codec.floatRange(0, 0.8F).optionalFieldOf("crater", 0.28F).forGetter(Config::crater),
                Codec.intRange(0, 32).optionalFieldOf("crater_depth", 5).forGetter(Config::craterDepth),
                Codec.intRange(0, 16).optionalFieldOf("lava", 2).forGetter(Config::lava),
                Codec.intRange(0, 8).optionalFieldOf("lining", 2).forGetter(Config::lining)
        ).apply(i, Config::new));
    }

    public VolcanoHillFeature(Codec<Config> codec) {
        super(codec);
    }

    private static BlockState block(String ns, String path) {
        var b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(ns, path));
        return (b == null ? Blocks.STONE : b).defaultBlockState();
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        Config cfg = ctx.config();
        WorldGenLevel level = ctx.level();
        RandomSource rnd = ctx.random();
        BlockPos o = ctx.origin();
        int cx = (o.getX() & ~15) + 8 + rnd.nextInt(5) - 2, cz = (o.getZ() & ~15) + 8 + rnd.nextInt(5) - 2;
        int radius = Math.min(21, Mth.nextInt(rnd, Math.min(cfg.radiusMin(), cfg.radiusMax()), Math.max(cfg.radiusMin(), cfg.radiusMax())));
        int height = Mth.nextInt(rnd, Math.min(cfg.heightMin(), cfg.heightMax()), Math.max(cfg.heightMin(), cfg.heightMax()));
        int ground = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, cx, cz) - 1;
        if (VolcanoField.inField(level, new BlockPos(cx, ground, cz), radius + 8)) return false;
        // Not across a canyon: the cone would fill it from top to bottom, with a wall at either end.
        for (int x = cx - radius; x < cx + radius; x++) for (int z = cz - radius; z < cz + radius; z++) {
            int g = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
            if (Math.abs(level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x + 1, z) - g) > 6 || Math.abs(level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z + 1) - g) > 6) return false;
        }
        SimplexNoise noise = new SimplexNoise(rnd);
        BlockState stone = block("ad_astra", "venus_stone");
        BlockState spire = block("ad_astra", "infernal_spire_block");
        BlockState lavaBlock = Blocks.LAVA.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        int peak = ground + height;
        double craterR = radius * cfg.crater();
        int floor = peak - cfg.craterDepth();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = cx - radius; x <= cx + radius; x++) {
            for (int z = cz - radius; z <= cz + radius; z++) {
                double dx = x - cx, dz = z - cz;
                double r = Math.sqrt(dx * dx + dz * dz) + 1.2 * noise.getValue(x * 0.15, z * 0.15);
                if (r > radius) continue;
                int natural = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                double t = r / radius;
                double cone = height * Math.pow(1 - t, 1.5) + 1.2 * noise.getValue(x * 0.09 + 31, z * 0.09);
                int top = (int) Math.round(ground + cone);
                boolean inCrater = r < craterR;
                if (inCrater) {
                    double f = r / Math.max(1, craterR);
                    top = Math.min(top, floor + (int) Math.round(cfg.craterDepth() * f * f));
                } else if (cfg.lava() > 0 && r < craterR + 2.5) {
                    // The rim: a ring that always holds the pool in.
                    int pool = floor + cfg.lava() - 1;
                    top = Math.max(top, pool + 1 + (int) Math.round(0.8 + 0.8 * noise.getValue(x * 0.3 + 7, z * 0.3)));
                }
                // Ease into the land at the foot.
                if (t > 0.8 && r >= craterR + 2.5) {
                    double b = (t - 0.8) / 0.2;
                    top = (int) Math.round(Mth.lerp(b * b * (3 - 2 * b), top, natural));
                }
                int from = Math.min(natural, top) - 2;
                for (int y = from; y <= Math.max(top, natural); y++) {
                    pos.set(x, y, z);
                    if (y <= top) {
                        boolean lined = r < craterR + cfg.lining() && top - y < cfg.lining() + 1;
                        level.setBlock(pos, lined ? spire : stone, 2);
                    } else {
                        level.setBlock(pos, air, 2);
                    }
                }
                if (inCrater && cfg.lava() > 0) {
                    for (int y = top + 1; y <= floor + cfg.lava() - 1; y++) {
                        pos.set(x, y, z);
                        level.setBlock(pos, lavaBlock, 2);
                    }
                }
            }
        }
        return true;
    }
}
