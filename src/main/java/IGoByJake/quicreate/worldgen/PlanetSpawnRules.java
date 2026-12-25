package IGoByJake.quicreate.worldgen;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Natural spawn rules for Ad Astra's Venus mobs (biome spawn lists set where and how many):
 * <ul>
 *   <li>Pygros spawn in any light, so groups of them wander the surface by day too. Ad Astra gave
 *       them monster rules, which only allow darkness.</li>
 *   <li>Moglers spawn only in the dark: in caves and on the surface at night. Ad Astra let them
 *       spawn in any light.</li>
 *   <li>On Glacio, animals in the glacian woods and wild jungle spawn on the dark forest floor, not on the canopy.</li>
 * </ul>
 * Spawners, spawn eggs and structures are untouched.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID)
public final class PlanetSpawnRules {

    private static final ResourceLocation PYGRO = new ResourceLocation("ad_astra", "pygro");
    private static final ResourceLocation MOGLER = new ResourceLocation("ad_astra", "mogler");

    private PlanetSpawnRules() {
    }

    private static boolean is(EntityType<?> type, ResourceLocation id) {
        return id.equals(ForgeRegistries.ENTITY_TYPES.getKey(type));
    }

    private static boolean natural(MobSpawnType spawnType) {
        return spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION;
    }

    private static final ResourceLocation GLACIO = new ResourceLocation("ad_astra", "glacio");
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> WILD_JUNGLE =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, new ResourceLocation(Quicreate.MODID, "glacio_wild_jungle"));

    /**
     * Glacio's wild jungle: animals spawn on the ground under the canopy (too dark for the animal light rule,
     * so they only ever turned up on top of the trees), and never on the canopy itself (leaves, logs, the ice in it).
     * Returns null when the rule doesn't apply, else whether the spot is allowed.
     */
    private static Boolean forestGround(net.minecraft.world.level.ServerLevelAccessor level, BlockPos pos, EntityType<?> type) {
        if (type.getCategory() != net.minecraft.world.entity.MobCategory.CREATURE) return null;
        if (!level.getLevel().dimension().location().equals(GLACIO)) return null;
        var biome = level.getBiome(pos);
        if (!biome.is(WILD_JUNGLE)) return null;
        BlockPos below = pos.below();
        var ground = level.getBlockState(below);
        if (ground.is(net.minecraft.tags.BlockTags.LEAVES) || ground.is(net.minecraft.tags.BlockTags.LOGS)) return false;
        if (ground.is(net.minecraft.world.level.block.Blocks.PACKED_ICE)) {
            for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos side = below.relative(d);
                // While a chunk is being generated the level only holds that chunk: skip neighbours outside it.
                if (!level.hasChunk(side.getX() >> 4, side.getZ() >> 4)) continue;
                if (level.getBlockState(side).is(net.minecraft.tags.BlockTags.LEAVES)) return false;   // ice in the canopy
            }
        }
        return ground.is(net.minecraft.tags.BlockTags.ANIMALS_SPAWNABLE_ON) && ground.isValidSpawn(level, below, type) ? Boolean.TRUE : null;
    }

    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> PRIMORDIAL_CAVES =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BIOME, new ResourceLocation("alexscaves", "primordial_caves"));

    /**
     * Wan's Ancient Beasts in the Primordial Caves: they are creatures, and creatures only spawn on grass in good
     * light, so in the dark caves every attempt failed. There they spawn on any solid floor, light or not.
     * Returns null when the rule doesn't apply, else whether the spot is allowed.
     */
    private static Boolean caveBeasts(net.minecraft.world.level.ServerLevelAccessor level, BlockPos pos, EntityType<?> type) {
        var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(type);
        if (id == null || !id.getNamespace().equals("wan_ancient_beasts")) return null;
        if (!level.getBiome(pos).is(PRIMORDIAL_CAVES)) return null;
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP);
    }

    @SubscribeEvent
    public static void onSpawnPlacement(MobSpawnEvent.SpawnPlacementCheck event) {
        if (!natural(event.getSpawnType())) {
            return;
        }
        EntityType<?> type = event.getEntityType();
        Boolean beasts = caveBeasts(event.getLevel(), event.getPos(), type);
        if (beasts != null) {
            event.setResult(beasts ? Event.Result.ALLOW : Event.Result.DENY);
            return;
        }
        Boolean forest = forestGround(event.getLevel(), event.getPos(), type);
        if (forest != null) {
            event.setResult(forest ? Event.Result.ALLOW : Event.Result.DENY);
            return;
        }
        boolean mogler = is(type, MOGLER);
        if (!mogler && !is(type, PYGRO)) {
            return;
        }
        BlockPos below = event.getPos().below();
        boolean ok = event.getLevel().getBlockState(below).isValidSpawn(event.getLevel(), below, type);
        if (mogler) {
            ok = ok && event.getLevel().getDifficulty() != Difficulty.PEACEFUL
                    && Monster.isDarkEnoughToSpawn(event.getLevel(), event.getPos(), event.getRandom());
        }
        event.setResult(ok ? Event.Result.ALLOW : Event.Result.DENY);
    }

    /** Pygros are monsters, and monsters normally refuse lit spots; let them spawn wherever they fit. */
    @SubscribeEvent
    public static void onPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (natural(event.getSpawnType())
                && Boolean.TRUE.equals(forestGround(event.getLevel(), event.getEntity().blockPosition(), event.getEntity().getType()))) {
            // animals rate dark ground as a bad place to walk, which also stops the spawn
            event.setResult(event.getEntity().checkSpawnObstruction(event.getLevel()) ? Event.Result.ALLOW : Event.Result.DENY);
            return;
        }
        if (natural(event.getSpawnType()) && is(event.getEntity().getType(), PYGRO)) {
            event.setResult(event.getEntity().checkSpawnObstruction(event.getLevel()) ? Event.Result.ALLOW : Event.Result.DENY);
        }
    }
}
