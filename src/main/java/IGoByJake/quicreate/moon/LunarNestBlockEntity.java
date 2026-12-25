package IGoByJake.quicreate.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Every {@link #EVERY} ticks, with a player within {@link #NEAR} blocks and fewer than {@link #CAP} Endermaptera
 * about, there is a {@link #CHANCE} chance one comes up onto the floor above the nest, somewhere within
 * {@link #SPREAD} blocks. They drop the void jaws for the Maptera Razor Sword.
 */
public class LunarNestBlockEntity extends BlockEntity {

    private static final ResourceLocation ENDERMAPTERA = new ResourceLocation("cataclysm", "endermaptera");
    private static final int EVERY = 300, NEAR = 24, CAP = 3, SPREAD = 10;
    private static final float CHANCE = 0.35F;

    public LunarNestBlockEntity(BlockPos pos, BlockState state) {
        super(MoonContent.LUNAR_NEST_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LunarNestBlockEntity be) {
        if (!(level instanceof ServerLevel server)) return;
        if ((level.getGameTime() + pos.asLong()) % EVERY != 0) return;
        if (server.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, NEAR, false) == null) return;
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(ENDERMAPTERA);
        if (type == null || !ENDERMAPTERA.equals(ForgeRegistries.ENTITY_TYPES.getKey(type))) return;
        if (server.getEntities(type, new AABB(pos).inflate(NEAR), e -> true).size() >= CAP) return;
        var random = server.getRandom();
        if (random.nextFloat() >= CHANCE) return;
        for (int attempt = 0; attempt < 12; attempt++) {
            int x = pos.getX() + random.nextInt(SPREAD * 2 + 1) - SPREAD, z = pos.getZ() + random.nextInt(SPREAD * 2 + 1) - SPREAD;
            for (int y = pos.getY() + 1; y < pos.getY() + 10; y++) {
                BlockPos at = new BlockPos(x, y, z);
                if (server.getBlockState(at).isAir() && server.getBlockState(at.above()).isAir()
                        && server.getBlockState(at.below()).isFaceSturdy(server, at.below(), net.minecraft.core.Direction.UP)) {
                    if (!(type.create(server) instanceof Mob mob)) return;
                    mob.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360F, 0);
                    if (!server.noCollision(mob)) {
                        mob.discard();
                        break;
                    }
                    mob.finalizeSpawn(server, server.getCurrentDifficultyAt(at), MobSpawnType.SPAWNER, null, null);
                    server.addFreshEntity(mob);
                    return;
                }
            }
        }
    }
}
