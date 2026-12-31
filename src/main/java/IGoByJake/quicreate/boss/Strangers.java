package IGoByJake.quicreate.boss;

import IGoByJake.quicreate.ConfigManager;
import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.dive.DiveNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * The bosses of Cataclysm and Mowzie's Mobs begin with a frame of their planet too (client/Planets), but only for whoever such a boss goes for,
 * when it does so for the first time in this fight: not when its health bar shows. If it has a way of waking, the frame waits for the moment in
 * that at which it roars. Nothing is worked out per tick but while one is waiting for that moment.
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID)
public final class Strangers {
    /** So long after it last went for somebody it is a new fight for them, in ticks. */
    private static final int OVER = 1200;
    private static final String CATACLYSM = "cataclysm:", MOWZIE = "mowziesmobs:";
    private static final Map<String, Moment> KINDS = Map.ofEntries(
            // Cataclysm. These four are up and about as they are.
            Map.entry(CATACLYSM + "ender_guardian", (b, w) -> true), Map.entry(CATACLYSM + "ignis", (b, w) -> true),
            Map.entry(CATACLYSM + "maledictus", (b, w) -> true), Map.entry(CATACLYSM + "the_leviathan", (b, w) -> true),
            // Gets up out of the lava, roaring from the start; or has never got as far as lying down, and is at it already.
            Map.entry(CATACLYSM + "netherite_monstrosity", (b, w) -> is(b, "getIsAwaken") || number(b, "getAttackState") > 2 || w.age > 20),
            // Has its necklace back: gets up, and from the 20th tick its mouth is wide open, without a sound.
            Map.entry(CATACLYSM + "ancient_remnant", (b, w) -> {
                if (number(b, "getAttackState") != 2) return !is(b, "isSleep");
                if (field(b, "attackTicks") < 20) return false;
                if (ConfigManager.STRANGERS_ROAR.get()) sound(b, "cataclysm:remnant_roar", 3);
                return true;
            }),
            Map.entry(CATACLYSM + "scylla", (b, w) -> number(b, "getAttackState") == 24 ? field(b, "attackTicks") >= 10 : !is(b, "isSleep")),
            // Starts up for two seconds, and is heard at the end of that.
            Map.entry(CATACLYSM + "the_harbinger", (b, w) -> is(b, "getIsAct") && field(b, "deactivateProgress") <= 1),
            // Mowzie's Mobs. The roar in Frostmaw's waking, with and without its crystal.
            Map.entry(MOWZIE + "frostmaw", (b, w) -> {
                if (!is(b, "getActive")) return false;
                int all = lasts(b), now = number(b, "getAnimationTick");
                return all == 118 ? now >= 51 : all != 100 || now >= 33;
            }),
            Map.entry(MOWZIE + "ferrous_wroughtnaut", (b, w) -> is(b, "isActive") && (lasts(b) != 45 || number(b, "getAnimationTick") >= 24)),
            Map.entry(MOWZIE + "sculptor", (b, w) -> is(b, "isFighting")),
            // Has a roar, but only for when there is nobody: here it begins with that, see roars().
            Map.entry(MOWZIE + "umvuthi", (b, w) -> !w.roars || w.age >= 2));
    private static final Map<EntityType<?>, Moment> BY_TYPE = new HashMap<>();
    /** When each of them last went for whom; MAX_VALUE = is after them now. */
    private static final Map<Mob, Map<UUID, Long>> FIGHTS = new WeakHashMap<>();
    private static final List<Waiting> WAITING = new ArrayList<>();

    private Strangers() {
    }

    /** Is this the moment? Asked every tick until it is. */
    private interface Moment {
        boolean now(Mob boss, Waiting w);
    }

    private static final class Waiting {
        final Mob boss;
        final ServerPlayer player;
        int age;
        boolean roars;

        Waiting(Mob boss, ServerPlayer player) {
            this.boss = boss;
            this.player = player;
        }
    }

    private static Moment moment(EntityType<?> type) {
        if (BY_TYPE.isEmpty()) KINDS.forEach((name, m) -> {
            var id = new net.minecraft.resources.ResourceLocation(name);
            if (ForgeRegistries.ENTITY_TYPES.containsKey(id)) BY_TYPE.put(ForgeRegistries.ENTITY_TYPES.getValue(id), m);
        });
        return BY_TYPE.get(type);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void turns(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob boss) || boss.level().isClientSide || moment(boss.getType()) == null) return;
        LivingEntity old = boss.getTarget(), now = event.getNewTarget();
        if (old == now) return;
        Map<UUID, Long> fight = FIGHTS.computeIfAbsent(boss, b -> new HashMap<>());
        long time = boss.level().getGameTime();
        if (old instanceof ServerPlayer p) {
            if (WAITING.removeIf(w -> w.boss == boss && w.player == p)) fight.remove(p.getUUID());          // has not seen it yet
            else fight.put(p.getUUID(), time);
        }
        if (now instanceof ServerPlayer p) {
            Long last = fight.put(p.getUUID(), Long.MAX_VALUE);
            if (last == null || last != Long.MAX_VALUE && time - last > OVER) {
                Waiting w = new Waiting(boss, p);
                WAITING.add(w);
                if (old == null && ConfigManager.STRANGERS_ROAR.get() && ForgeRegistries.ENTITY_TYPES.getKey(boss.getType()).getPath().equals("umvuthi")) w.roars = roars(boss);
            }
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || WAITING.isEmpty()) return;
        for (Waiting w : List.copyOf(WAITING)) {
            if (!w.boss.isAlive() || w.boss.isRemoved() || !w.player.isAlive() || w.player.hasDisconnected() || w.boss.getTarget() != w.player) {
                WAITING.remove(w);
                Map<UUID, Long> fight = FIGHTS.get(w.boss);
                if (fight != null) fight.remove(w.player.getUUID());
            } else if (KINDS.get(ForgeRegistries.ENTITY_TYPES.getKey(w.boss.getType()).toString()).now(w.boss, w)) {
                WAITING.remove(w);
                DiveNetwork.meets(w.player, w.boss);
            } else w.age++;
        }
    }

    @SubscribeEvent
    public static void stops(net.minecraftforge.event.server.ServerStoppedEvent event) {
        WAITING.clear();
        FIGHTS.clear();
    }

    /** Umvuthi leaves off talking and drumming on its belly, and roars, before it can begin with an attack in this same tick. */
    private static boolean roars(Mob boss) {
        try {
            Class<?> ability = Class.forName("com.bobmowzie.mowziesmobs.server.ability.AbilityType"), all = Class.forName("com.bobmowzie.mowziesmobs.server.ability.AbilityHandler");
            Object doing = call(boss, "getActiveAbilityType"), handler = all.getField("INSTANCE").get(null), roar = boss.getClass().getField("ROAR_ABILITY").get(null);
            if (doing != null) all.getMethod("sendInterruptAbilityMessage", LivingEntity.class, ability).invoke(handler, boss, doing);
            all.getMethod("sendAbilityMessage", LivingEntity.class, ability).invoke(handler, boss, roar);
            return call(boss, "getActiveAbilityType") == roar;
        } catch (ReflectiveOperationException e) {
            Quicreate.LOGGER.warn("No roar for {}", boss, e);
            return false;
        }
    }

    // ---- what they say of themselves: neither mod is there when this one is compiled

    private static Object call(Mob boss, String what) {
        try {
            return boss.getClass().getMethod(what).invoke(boss);
        } catch (ReflectiveOperationException e) {
            Quicreate.LOGGER.warn("{} of {} is not there", what, boss, e);
            return null;
        }
    }

    private static boolean is(Mob boss, String what) {
        return Boolean.TRUE.equals(call(boss, what));
    }

    private static int number(Mob boss, String what) {
        return call(boss, what) instanceof Number n ? n.intValue() : 0;
    }

    private static float field(Mob boss, String what) {
        try {
            return ((Number) boss.getClass().getField(what).get(boss)).floatValue();
        } catch (ReflectiveOperationException e) {
            Quicreate.LOGGER.warn("{} of {} is not there", what, boss, e);
            return 0;
        }
    }

    /** How long what it is doing lasts, in ticks; of Mowzie's older ones. */
    private static int lasts(Mob boss) {
        Object doing = call(boss, "getAnimation");
        try {
            return doing == null ? 0 : (int) doing.getClass().getMethod("getDuration").invoke(doing);
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    private static void sound(Mob boss, String name, float loud) {
        var sound = ForgeRegistries.SOUND_EVENTS.getValue(new net.minecraft.resources.ResourceLocation(name));
        if (sound != null) boss.level().playSound(null, boss.getX(), boss.getEyeY(), boss.getZ(), sound, net.minecraft.sounds.SoundSource.HOSTILE, loud, 1);
    }
}
