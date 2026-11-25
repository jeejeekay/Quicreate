package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * One kind of radiation in the pack: Alex's Caves' Irradiated.
 * <ul>
 *   <li>New Age reactor radiation (Radiation Poisoning) is turned into Irradiated of the same length and level.</li>
 *   <li>A full Hazheat Space Suit keeps out all of it; a full Alex's Caves Hazmat suit keeps out the
 *       converted New Age radiation too (Alex's Caves already handles its own sources for Hazmat).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID)
public final class CaveEvents {

    private static final ResourceLocation IRRADIATED = new ResourceLocation("alexscaves", "irradiated");
    private static final ResourceLocation NEW_AGE_RADIATION = new ResourceLocation("create_new_age", "radiation_poisoning");
    /** Hazheat suit pieces. */
    public static final TagKey<Item> HAZHEAT = TagKey.create(Registries.ITEM, new ResourceLocation(Quicreate.MODID, "hazheat_suit"));
    /** Alex's Caves Hazmat pieces. */
    public static final TagKey<Item> HAZMAT = TagKey.create(Registries.ITEM, new ResourceLocation(Quicreate.MODID, "hazmat_suit"));
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private CaveEvents() {
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        ResourceLocation id = ForgeRegistries.MOB_EFFECTS.getKey(event.getEffectInstance().getEffect());
        LivingEntity e = event.getEntity();
        if (IRRADIATED.equals(id)) {
            if (wearsFull(e, HAZHEAT)) event.setResult(Event.Result.DENY);
        } else if (NEW_AGE_RADIATION.equals(id)) {
            event.setResult(Event.Result.DENY);
            if (e.level().isClientSide || wearsFull(e, HAZHEAT) || wearsFull(e, HAZMAT)) return;
            MobEffect irradiated = ForgeRegistries.MOB_EFFECTS.getValue(IRRADIATED);
            if (irradiated == null || !ForgeRegistries.MOB_EFFECTS.containsKey(IRRADIATED)) return;
            MobEffectInstance from = event.getEffectInstance();
            e.addEffect(new MobEffectInstance(irradiated, from.getDuration(), from.getAmplifier(), from.isAmbient(), from.isVisible(), from.showIcon()));
        }
    }

    /** A full Hazheat Space Suit, on either side. */
    public static boolean wearsHazheat(LivingEntity e) {
        return wearsFull(e, HAZHEAT);
    }

    static boolean wearsFull(LivingEntity e, TagKey<Item> tag) {
        for (EquipmentSlot s : ARMOR) {
            if (!e.getItemBySlot(s).is(tag)) return false;
        }
        return true;
    }

    private static final ResourceLocation PYGRO = new ResourceLocation("ad_astra", "pygro");

    /**
     * Ad Astra's Pygros never despawn (they return false from removeWhenFarAway), so natural spawns pile up and
     * fill the monster cap. Wild ones now follow the normal monster despawn rules; ones that picked something up
     * or were placed by a structure are persistent and are never asked.
     */
    @SubscribeEvent
    public static void onDespawn(MobSpawnEvent.AllowDespawn event) {
        Mob mob = event.getEntity();
        if (!PYGRO.equals(ForgeRegistries.ENTITY_TYPES.getKey(mob.getType()))) return;
        Player p = mob.level().getNearestPlayer(mob, -1);
        if (p == null) return;
        double d = p.distanceToSqr(mob);
        int far = mob.getType().getCategory().getDespawnDistance(), near = mob.getType().getCategory().getNoDespawnDistance();
        if (d > (double) far * far) event.setResult(Event.Result.ALLOW);
        else if (mob.getNoActionTime() > 600 && mob.getRandom().nextInt(800) == 0 && d > (double) near * near) event.setResult(Event.Result.ALLOW);
    }

    private static final ResourceLocation KOBOLETON = new ResourceLocation("cataclysm", "koboleton");

    /**
     * Koboletons are added to the Mars biomes' spawns (data: biome modifier mars_koboletons), but may only
     * spawn naturally on the valley floors of hoodoo fields, around the Cursed Pyramids they come from.
     */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> HOODOO_MOBS =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, new net.minecraft.resources.ResourceLocation("quicreate", "hoodoo_field_mobs"));

    /** The Ancient Factory's bots, which also roam the volcano tunnels (see VolcanoField). */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> VOLCANO_MOBS =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, new net.minecraft.resources.ResourceLocation("quicreate", "volcano_mobs"));
    private static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.structure.Structure> FACTORY =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE, new net.minecraft.resources.ResourceLocation("cataclysm", "ancient_factory"));

    /**
     * Venus volcanoes: Watchers spawn naturally only on a volcano's open outer slope (day or night), Prowlers only on
     * its tunnel floors, each capped (VolcanoSettings mobs); both may also spawn inside the factory itself (its
     * spawn list). Other mobs don't spawn on tunnel floors.
     */
    private static boolean volcanoSpawn(MobSpawnEvent.SpawnPlacementCheck event) {
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel server)) return false;
        if (!server.dimension().location().equals(VolcanoField.VENUS)) return false;
        var type = event.getSpawnType();
        var id = ForgeRegistries.ENTITY_TYPES.getKey(event.getEntityType());
        boolean bot = event.getEntityType().is(VOLCANO_MOBS);
        boolean prowler = bot && id != null && id.getPath().contains("prowler");
        if (bot && type == net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION) {
            event.setResult(Event.Result.DENY);
            return true;
        }
        if (type != net.minecraft.world.entity.MobSpawnType.NATURAL) return false;
        BlockPos pos = event.getPos();
        boolean tunnel = server.getBlockState(pos).isAir() && VolcanoField.onTunnelFloor(server, pos);
        if (!bot) {
            if (tunnel) {
                event.setResult(Event.Result.DENY);
                return true;
            }
            return false;
        }
        var factory = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).get(FACTORY);
        if (factory != null && server.structureManager().getStructureWithPieceAt(pos, factory).isValid()) return true;   // the factory's own garrison
        boolean place = prowler ? tunnel : !tunnel && VolcanoField.onOuterSlope(server, pos);
        if (!place) {
            event.setResult(Event.Result.DENY);
            return true;
        }
        var mobs = VolcanoField.settings(server.registryAccess()).mobs();
        int limit = prowler ? mobs.prowlerLimit() : mobs.watcherLimit();
        var area = new net.minecraft.world.phys.AABB(pos).inflate(mobs.radius(), 64, mobs.radius());
        boolean ok = server.getEntities(event.getEntityType(), area, e -> true).size() < limit;
        event.setResult(ok ? Event.Result.ALLOW : Event.Result.DENY);
        return true;
    }

    /** Watchers on a volcano's outer slope also spawn in daylight (the monster light rule would stop them). */
    @SubscribeEvent
    public static void onSpawnPosition(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() != net.minecraft.world.entity.MobSpawnType.NATURAL) return;
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel server)) return;
        if (!server.dimension().location().equals(VolcanoField.VENUS)) return;
        var mob = event.getEntity();
        if (!mob.getType().is(VOLCANO_MOBS)) return;
        var id = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        if (id == null || id.getPath().contains("prowler")) return;
        if (VolcanoField.onOuterSlope(server, mob.blockPosition())) event.setResult(Event.Result.ALLOW);
    }

    @SubscribeEvent
    public static void onSpawnCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (volcanoSpawn(event)) return;
        // Inside a hoodoo field only skeletal mobs (the entity tag quicreate:hoodoo_field_mobs) spawn naturally.
        if (event.getSpawnType() == net.minecraft.world.entity.MobSpawnType.NATURAL
                && event.getLevel() instanceof net.minecraft.server.level.ServerLevel server
                && !event.getEntityType().is(HOODOO_MOBS)
                && HoodooField.inField(server, event.getPos())) {
            event.setResult(Event.Result.DENY);
            return;
        }
        if (!KOBOLETON.equals(ForgeRegistries.ENTITY_TYPES.getKey(event.getEntityType()))) return;
        var type = event.getSpawnType();
        if (type == net.minecraft.world.entity.MobSpawnType.CHUNK_GENERATION) {
            event.setResult(Event.Result.DENY); // not while chunks are being made: only the normal spawn cycle
        } else if (type == net.minecraft.world.entity.MobSpawnType.NATURAL) {
            boolean ok = false;
            if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel server
                    && server.getBlockState(event.getPos()).isAir() && HoodooField.onValleyFloor(server, event.getPos())) {
                // One spawn starts a whole group (see onFinalizeSpawn), so only allow it if the group fits the cap.
                var mobs = HoodooField.settings(server.registryAccess()).mobs();
                var area = new net.minecraft.world.phys.AABB(event.getPos()).inflate(mobs.koboletonRadius(), 64, mobs.koboletonRadius());
                ok = server.getEntities(event.getEntityType(), area, e -> true).size() + mobs.koboletonGroup() <= mobs.koboletonLimit();
            }
            event.setResult(ok ? Event.Result.ALLOW : Event.Result.DENY);
        }
    }

    /** A Koboleton that spawns naturally on the maze floor brings the rest of its group with it. */
    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getSpawnType() != net.minecraft.world.entity.MobSpawnType.NATURAL) return;
        var mob = event.getEntity();
        if (!KOBOLETON.equals(ForgeRegistries.ENTITY_TYPES.getKey(mob.getType()))) return;
        var server = event.getLevel().getLevel();
        int extra = HoodooField.settings(server.registryAccess()).mobs().koboletonGroup() - 1;
        BlockPos at = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        for (int i = 0; i < extra; i++) {
            BlockPos p = at.offset(server.getRandom().nextInt(5) - 2, 0, server.getRandom().nextInt(5) - 2);
            if (!server.getBlockState(p).isAir() || !server.getBlockState(p.above()).isAir() || !server.getBlockState(p.below()).isSolid()) p = at;
            mob.getType().spawn(server, p, net.minecraft.world.entity.MobSpawnType.EVENT);
        }
    }

    /**
     * Bottling a storm: wearing the enchanted necklace, right-click a glass bottle within 16 blocks of a Cursed
     * Sandstorm's core to get a Sandstorm in a Bottle (Cataclysm's item). The storm is used up (see SandstormEntity#bottle).
     */
    @SubscribeEvent
    public static void onBottleStorm(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem event) {
        var stack = event.getItemStack();
        if (!stack.is(net.minecraft.world.item.Items.GLASS_BOTTLE)) return;
        var player = event.getEntity();
        if (!SandstormTrinkets.wearsNecklace(player)) return;
        var level = event.getLevel();
        var storms = level.getEntitiesOfClass(SandstormEntity.class, player.getBoundingBox().inflate(16, 12, 16));
        if (storms.isEmpty()) return;
        var bottled = ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("cataclysm", "sandstorm_in_a_bottle"));
        if (bottled == null || bottled == net.minecraft.world.item.Items.AIR) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        if (!player.getAbilities().instabuild) stack.shrink(1);
        var out = new net.minecraft.world.item.ItemStack(bottled);
        if (!player.getInventory().add(out)) player.drop(out, false);
        player.getCooldowns().addCooldown(net.minecraft.world.item.Items.GLASS_BOTTLE, 20);
        // The nearest storm goes into the bottle: it bursts and its maze waits a while for a new one.
        storms.stream().min(java.util.Comparator.comparingDouble(player::distanceToSqr)).ifPresent(SandstormEntity::bottle);
        level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.BOTTLE_FILL_DRAGONBREATH,
                net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    @SubscribeEvent
    public static void onLevelTick(net.minecraftforge.event.TickEvent.LevelTickEvent event) {
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END && event.level instanceof net.minecraft.server.level.ServerLevel server) {
            SandstormEntity.manage(server);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        EchoNetwork.clear();
        SandstormEntity.clearAll();
    }
}
