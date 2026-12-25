package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The Hullbreaker on Glacio: never part of the Abyssal Chasm's spawn list (data), so none waits in view of the
 * trench's rim. Once a player is in the chasm's water and no Hullbreaker is about anywhere on Glacio, one comes up
 * out of the dark 28-44 blocks away, somewhere the player can't see. It despawns like any water mob when left
 * behind, so there is only ever the one.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID)
public final class HullbreakerSpawns {

    private static final ResourceLocation GLACIO = new ResourceLocation("ad_astra", "glacio");
    private static final ResourceLocation HULLBREAKER = new ResourceLocation("alexscaves", "hullbreaker");
    private static final ResourceKey<Biome> ABYSSAL = ResourceKey.create(Registries.BIOME, new ResourceLocation("alexscaves", "abyssal_chasm"));
    /** Ticks between checks. */
    private static final int EVERY = 100;

    private HullbreakerSpawns() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % EVERY != 0 || !level.dimension().location().equals(GLACIO)) return;
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(HULLBREAKER);
        if (type == null || !HULLBREAKER.equals(ForgeRegistries.ENTITY_TYPES.getKey(type))) return;   // Alex's Caves missing
        ServerPlayer diver = null;
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && p.isInWater() && level.getBiome(p.blockPosition()).is(ABYSSAL)) {
                diver = p;
                break;
            }
        }
        if (diver == null) return;
        for (var e : level.getAllEntities()) {
            if (e.getType() == type && e.isAlive()) return;   // already one about
        }
        var random = level.getRandom();
        Vec3 eye = diver.getEyePosition();
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Mth.TWO_PI;
            double dist = 28 + random.nextDouble() * 16;
            BlockPos at = BlockPos.containing(diver.getX() + Math.cos(angle) * dist, diver.getY() + random.nextInt(25) - 12, diver.getZ() + Math.sin(angle) * dist);
            if (!level.isLoaded(at) || !level.getFluidState(at).is(FluidTags.WATER) || !level.getBiome(at).is(ABYSSAL)) continue;
            // out of sight: something solid between the player's eyes and the spot
            var hit = level.clip(new ClipContext(eye, Vec3.atCenterOf(at), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, diver));
            if (hit.getType() == HitResult.Type.MISS) continue;
            if (!(type.create(level) instanceof Mob mob)) return;
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, random.nextFloat() * 360F, 0);
            if (!level.noCollision(mob) || !waterAll(level, mob)) {
                mob.discard();
                continue;
            }
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
            level.addFreshEntity(mob);
            return;
        }
    }

    /** True when every block the mob's box covers is water (it is big, so it must fit wholly underwater). */
    private static boolean waterAll(ServerLevel level, Mob mob) {
        var box = mob.getBoundingBox();
        for (BlockPos p : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ),
                Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            if (!level.getFluidState(p).is(FluidTags.WATER)) return false;
        }
        return true;
    }
}
