package IGoByJake.quicreate.boss.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.ForgeRegistries;

/** Things that belong to the other mods of the pack, looked up by name, with something of the game's own where that mod is missing. */
public final class Pack {
    private Pack() {
    }

    public static ParticleOptions particle(String id, ParticleOptions or) {
        ParticleType<?> t = ForgeRegistries.PARTICLE_TYPES.getValue(new ResourceLocation(id));
        return ForgeRegistries.PARTICLE_TYPES.containsKey(new ResourceLocation(id)) && t instanceof ParticleOptions p ? p : or;
    }

    public static net.minecraft.sounds.SoundEvent sound(String id, net.minecraft.sounds.SoundEvent or) {
        ResourceLocation key = new ResourceLocation(id);
        return ForgeRegistries.SOUND_EVENTS.containsKey(key) ? ForgeRegistries.SOUND_EVENTS.getValue(key) : or;
    }

    /** A creature of another mod, not yet in the world; null without that mod. */
    @javax.annotation.Nullable
    public static net.minecraft.world.entity.Mob creature(String id, net.minecraft.world.level.Level level) {
        ResourceLocation key = new ResourceLocation(id);
        return ForgeRegistries.ENTITY_TYPES.containsKey(key) && ForgeRegistries.ENTITY_TYPES.getValue(key).create(level) instanceof net.minecraft.world.entity.Mob m ? m : null;
    }

    /** Tells it to do something only its own mod has a word for. Nothing happens if it has no such word. */
    public static void tell(Object who, String word, Class<?> kind, Object what) {
        try {
            who.getClass().getMethod(word, kind).invoke(who, what);
        } catch (ReflectiveOperationException e) {
            // another version of it: it does without
        }
    }

    public static MobEffect effect(String id, MobEffect or) {
        ResourceLocation key = new ResourceLocation(id);
        return ForgeRegistries.MOB_EFFECTS.containsKey(key) ? ForgeRegistries.MOB_EFFECTS.getValue(key) : or;
    }

    private static java.lang.reflect.Method pulls;
    private static Object by;
    private static boolean asked;

    /** How hard it pulls here, against the Overworld's 1. */
    public static double gravity(net.minecraft.world.entity.Entity e) {
        if (!asked) {
            asked = true;
            try {
                Class<?> api = Class.forName("earth.terrarium.adastra.api.systems.GravityApi");
                by = api.getField("API").get(null);
                pulls = api.getMethod("getGravity", net.minecraft.world.entity.Entity.class);
            } catch (ReflectiveOperationException | LinkageError none) {
                pulls = null;
            }
        }
        if (pulls == null) return 1;
        try {
            return net.minecraft.util.Mth.clamp(((Number) pulls.invoke(by, e)).doubleValue(), 0.12, 2);
        } catch (ReflectiveOperationException none) {
            return 1;
        }
    }
}
