package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.worldgen.OutsideArenaFilter;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * {@code quicreate:magma_streaks}: the volcano's veins of magma in the walls and roofs of caves, to see by. A chunk at a time, only
 * where the rock is open to the air, never on a floor one could stand on and never in a boss's arena.
 */
public class MagmaStreaksFeature extends Feature<MagmaStreaksFeature.Config> {
    public record Config(Block rock, float scale, float width) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("rock").forGetter(Config::rock),
                Codec.floatRange(4, 64).optionalFieldOf("scale", 16F).forGetter(Config::scale),
                Codec.floatRange(0.01F, 0.3F).optionalFieldOf("width", 0.045F).forGetter(Config::width)).apply(i, Config::new));
    }

    public MagmaStreaksFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> c) {
        WorldGenLevel level = c.level();
        Config cfg = c.config();
        ChunkPos chunk = new ChunkPos(c.origin());
        var arenas = OutsideArenaFilter.arenas(level, chunk);
        int salt = (int) (level.getSeed() ^ 0x4D41474D);
        boolean any = false;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), q = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
            int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 6;
            boolean covered = false;                                   // a floor is not: that is where people walk
            for (int y = top; y > level.getMinBuildHeight() + 1; y--) {
                var s = level.getBlockState(p.set(x, y, z));
                boolean rock = s.is(cfg.rock), wall = covered;
                covered = !s.isAir();
                if (!rock || !wall || !VolcanoField.magma(salt, cfg.scale, cfg.width, x + 0.5, y, z + 0.5)) continue;
                boolean open = false;
                for (Direction d : Direction.values()) {
                    if (d == Direction.UP) continue;
                    q.setWithOffset(p, d);
                    if (d != Direction.DOWN && (Mth.floor(q.getX() / 16.0) != chunk.x || Mth.floor(q.getZ() / 16.0) != chunk.z) && !level.hasChunk(q.getX() >> 4, q.getZ() >> 4)) continue;
                    open |= level.getBlockState(q).isAir();
                }
                if (!open || arenas.stream().anyMatch(a -> a.near(p, 2))) continue;
                level.setBlock(p, Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                any = true;
            }
        }
        return any;
    }
}
