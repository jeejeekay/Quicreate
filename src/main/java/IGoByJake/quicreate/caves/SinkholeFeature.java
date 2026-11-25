package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * {@code quicreate:sinkhole}: a long, sky-open shaft from the surface down into a cave biome below
 * (Venus: into the Toxic Caves). It only forms where the target biome lies under the spot; it
 * digs to the first open cave inside the biome, or {@code extra_depth} blocks in. The opening is an
 * oval that wanders a little on the way down. Its walls lean outward toward the top (slope), and the top
 * flares into a funnel.
 * <p>It starts from the land's own height (the terrain noise), not from the top of a spire or pillar standing
 * there, and clears anything standing over the hole, so nothing is left floating. Any fluid (lava, acid) right
 * next to the shaft is walled off with stone, so nothing pours in and has to flow while the chunk loads. Place it
 * late (after pillars, deltas and lava springs).
 */
public class SinkholeFeature extends Feature<SinkholeConfiguration> {

    public SinkholeFeature(Codec<SinkholeConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<SinkholeConfiguration> ctx) {
        SinkholeConfiguration cfg = ctx.config();
        WorldGenLevel level = ctx.level();
        RandomSource rand = ctx.random();
        // centred in its chunk, so the widest shaft still stays inside the chunks being decorated
        BlockPos o = new BlockPos((ctx.origin().getX() & ~15) + 8, ctx.origin().getY(), (ctx.origin().getZ() & ~15) + 8);
        var server = level.getLevel().getChunkSource();
        int top = server.getGenerator().getBaseHeight(o.getX(), o.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level, server.randomState());
        BlockState wall = Blocks.STONE.defaultBlockState();
        var wallBlock = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("ad_astra", "venus_stone"));
        if (wallBlock != null && wallBlock != Blocks.AIR && level.getLevel().dimension().location().getPath().equals("venus")) wall = wallBlock.defaultBlockState();
        int floor = level.getMinBuildHeight() + 6;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

        int biomeTop = Integer.MIN_VALUE;
        for (int y = top - 6; y > floor; y -= 4) {
            if (level.getBiome(m.set(o.getX(), y, o.getZ())).is(cfg.target())) {
                biomeTop = y;
                break;
            }
        }
        if (biomeTop == Integer.MIN_VALUE) return false;

        // Bottom: the first open cave (6+ air in a row, at least 6 blocks into the biome), else extra_depth blocks in.
        int bottom = Math.max(floor, biomeTop - cfg.extraDepth());
        int air = 0;
        for (int y = biomeTop + 4; y > bottom; y--) {
            air = level.getBlockState(m.set(o.getX(), y, o.getZ())).isAir() ? air + 1 : 0;
            if (air >= 6 && y < biomeTop - 6) {
                bottom = y;
                break;
            }
        }

        int radius = Mth.nextInt(rand, cfg.minRadius(), Math.max(cfg.minRadius(), cfg.maxRadius()));
        float stretch = 1.0F + rand.nextFloat() * (cfg.stretch() - 1.0F);
        float angle = rand.nextFloat() * Mth.TWO_PI;
        float cos = Mth.cos(angle), sin = Mth.sin(angle);
        float phase = rand.nextFloat() * 10.0F;
        // The whole shaft leans: its middle drifts tilt blocks sideways from top to bottom, so one wall
        // overhangs and the other slopes back; plus a slow wander and bulges so no wall runs straight.
        float tiltAngle = rand.nextFloat() * Mth.TWO_PI;
        double tiltX = Mth.cos(tiltAngle) * cfg.tilt(), tiltZ = Mth.sin(tiltAngle) * cfg.tilt();
        double wx = 0, wz = 0;

        for (int y = top + 40; y >= bottom; y--) {
            boolean above = y > top + 2;   // over the hole: only clear what stands there (spires, pillars, lava)
            if ((top - y) % 6 == 0) {
                wx = Mth.clamp(wx + rand.nextInt(3) - 1, -3, 3);
                wz = Mth.clamp(wz + rand.nextInt(3) - 1, -3, 3);
            }
            int sy = Math.min(y, top + 2);
            float frac = SinkholeShape.height(sy, top + 2, bottom);   // 1 at the top, 0 at the bottom
            float r = SinkholeShape.radius(radius, cfg.slope(), cfg.funnelDepth(), cfg.funnelWidth(), cfg.roughness(), phase, sy, top + 2, bottom);
            float seal = r + 2;
            int reach = (int) Math.ceil(seal * stretch) + 1;
            // Keep every block within the area a feature may change (23 blocks either side of the chunk middle).
            double room = Math.max(0, 23 - reach);
            double cx = o.getX() + 0.5 + Mth.clamp(tiltX * -frac + wx, -room, room);
            double cz = o.getZ() + 0.5 + Mth.clamp(tiltZ * -frac + wz, -room, room);
            float r2 = r * r, s2 = seal * seal;
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double px = Math.floor(cx) + dx + 0.5 - cx, pz = Math.floor(cz) + dz + 0.5 - cz;
                    double u = (px * cos + pz * sin) / stretch, v = -px * sin + pz * cos;
                    double d2 = u * u + v * v;
                    if (d2 > s2) continue;
                    m.set(Mth.floor(cx) + dx, y, Mth.floor(cz) + dz);
                    BlockState s = level.getBlockState(m);
                    if (s.isAir() || s.is(Blocks.BEDROCK) || s.is(BlockTags.FEATURES_CANNOT_REPLACE) || s.hasBlockEntity()) continue;
                    if (d2 > r2) {
                        // The wall: fluids next to the shaft are walled off.
                        if (!above && !s.getFluidState().isEmpty()) level.setBlock(m, wall, 2);
                        continue;
                    }
                    level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        return true;
    }
}
