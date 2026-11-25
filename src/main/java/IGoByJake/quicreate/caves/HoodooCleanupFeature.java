package IGoByJake.quicreate.caves;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Last step of Mars generation: sweeps the hoodoo maze clean of anything other features dropped into it (guano
 * piles, boulders, plants, pools). Between the maze's inner edge and the bowl rim, every block above the corridor
 * floor that isn't the field's own rock (Mars stone, Mars cobblestone, smooth Mars sandstone) becomes air,
 * Mars stone in the conglomerate bands becomes conglomerate (here, after the ores, so no ancient debris gets in), and the floor itself goes back to Mars sand.
 * The plaza (where the pyramid stands) is left alone.
 */
public class HoodooCleanupFeature extends Feature<NoneFeatureConfiguration> {

    public HoodooCleanupFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        ChunkPos chunk = new ChunkPos(ctx.origin());
        var centers = HoodooField.near(level, chunk, 0);
        if (centers.isEmpty()) return false;
        ServerLevel server = level.getLevel();
        HoodooSettings set = HoodooField.settings(server.registryAccess());
        Block stone = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("ad_astra", "mars_stone"));
        Block smooth = MarsSandstone.SMOOTH.get();
        Block cobble = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("ad_astra", "mars_cobblestone"));
        BlockState conglomerate = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("ad_astra", "conglomerate")).defaultBlockState();
        boolean bands = set.walls().conglomerateShare() > 0;
        BlockState sand = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("ad_astra", "mars_sand")).defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        int inner = set.mazeStart(), outer = set.layout().radius() - set.layout().bowlWidth();
        int height = Math.max(set.walls().heightMax(), set.details().spireHeightMax()) + (int) set.wind().topNoise() + 24;
        ChunkWriter w = new ChunkWriter(level.getChunk(chunk.x, chunk.z));
        Block sandBlock = sand.getBlock();
        boolean any = false;
        for (HoodooField.Center c : centers) {
            int base = HoodooField.plazaHeight(server.getChunkSource().getGenerator(), level, server.getChunkSource().randomState(), c.x(), c.z())
                    - set.layout().floorDrop();
            for (int lx = 0; lx < 16; lx++) {
                for (int lz = 0; lz < 16; lz++) {
                    int x = chunk.getMinBlockX() + lx, z = chunk.getMinBlockZ() + lz;
                    double dx = x - c.x(), dz = z - c.z(), r = Math.sqrt(dx * dx + dz * dz);
                    if (r < inner || r > outer) continue;
                    int floor = HoodooField.floorAt(set, c.seedSalt(), base, x, z);
                    int wave = bands ? HoodooField.bandWave(c.seedSalt(), set, dx, dz) : 0;
                    BlockState f = w.get(lx, floor, lz);
                    if (!f.isAir() && !f.is(sandBlock)) w.set(lx, floor, lz, sand);
                    for (int y = floor + 1; y <= floor + height && y <= w.maxY(); y++) {
                        // Skip whole 16-block sections holding nothing but air and the field's own rock.
                        if ((y & 15) == 0 || y == floor + 1) {
                            var sec = w.section(y);
                            if (sec.hasOnlyAir() || !sec.maybeHas(b -> !b.isAir() && (bands ? !b.is(smooth) && !b.is(cobble) && !b.is(sandBlock) : !b.is(stone) && !b.is(smooth) && !b.is(cobble) && !b.is(sandBlock)))) {
                                y |= 15;
                                continue;
                            }
                        }
                        BlockState s = w.get(lx, y, lz);
                        if (s.is(stone)) {
                            if (bands && HoodooField.bandKind(y, wave, set) == HoodooField.BAND_CONGLOMERATE) w.set(lx, y, lz, conglomerate);
                            continue;
                        }
                        if (s.isAir() || s.is(smooth) || s.is(cobble)) continue;
                        w.set(lx, y, lz, air);
                        any = true;
                    }
                }
            }
        }
        w.finish();
        return any;
    }
}
