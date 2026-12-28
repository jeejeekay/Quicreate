package IGoByJake.quicreate.planet;

import IGoByJake.quicreate.ConfigManager;
import earth.terrarium.adastra.api.systems.TemperatureApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** Venus and Mercury: water boils away, and boilers need no fire. */
public final class HotWorlds {
    private HotWorlds() {
    }

    public static boolean is(Level level) {
        ResourceLocation id = level.dimension().location();
        return id.getNamespace().equals("ad_astra") && (id.getPath().equals("venus") || id.getPath().equals("mercury"));
    }

    /** Is this water that cannot last here? Where a temperature regulator keeps the air cool it can. */
    public static boolean boils(Level level, BlockPos at, FluidState fluid) {
        return !level.isClientSide && (fluid.is(Fluids.WATER) || fluid.is(Fluids.FLOWING_WATER)) && is(level) && ConfigManager.WATER_BOILS.get() && TemperatureApi.API.isHot(level, at);
    }

    /** Gone, with a hiss, as in the Nether. What stood in it stays. */
    public static void boil(Level level, BlockPos at) {
        BlockState s = level.getBlockState(at);
        if (s.is(Blocks.WATER)) level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        else if (s.hasProperty(BlockStateProperties.WATERLOGGED)) level.setBlock(at, s.setValue(BlockStateProperties.WATERLOGGED, false), Block.UPDATE_ALL);
        else return;                                                   // seagrass and the like: Ad Astra sees to those
        if (!s.getFluidState().isSource()) return;
        level.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F);
        if (level instanceof ServerLevel l) l.sendParticles(ParticleTypes.CLOUD, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 8, 0.35, 0.35, 0.35, 0.02);
    }

    public static boolean heatsBoilers(Level level) {
        return level != null && is(level) && ConfigManager.PLANET_HEAT.get();
    }
}
