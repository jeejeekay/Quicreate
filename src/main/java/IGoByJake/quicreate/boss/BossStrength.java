package IGoByJake.quicreate.boss;

import IGoByJake.quicreate.Quicreate;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * How strong every boss of the pack is, ours and the other mods' alike, in one list in the order one meets them:
 * {@code data/quicreate/boss_strength/progression.json}. {@code health} and {@code armor} are what it has, {@code damage} is what every blow of
 * its own is multiplied by, before armour; {@code heals} is the same for what it heals itself by. What a line leaves out stays as the boss's own mod has it; so does a boss that is not in the list.
 * Bosses that are already in the world take on new numbers when they are loaded, and keep the share of health they had.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID)
public final class BossStrength extends SimpleJsonResourceReloadListener {
    private static final UUID OURS = UUID.fromString("6f6c7a0e-3b0f-4a55-9d2b-7f1f0c8e51d4");
    private static final BossStrength INSTANCE = new BossStrength();

    private record Strength(double health, double armor, float damage, float heals) { }

    private volatile Map<EntityType<?>, Strength> all = Map.of();

    private BossStrength() {
        super(new Gson(), "boss_strength");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<EntityType<?>, Strength> out = new HashMap<>();
        files.forEach((id, file) -> {
            try {
                for (JsonElement e : GsonHelper.getAsJsonArray(file.getAsJsonObject(), "bosses")) {
                    JsonObject one = e.getAsJsonObject();
                    ResourceLocation who = new ResourceLocation(GsonHelper.getAsString(one, "entity"));
                    if (ForgeRegistries.ENTITY_TYPES.containsKey(who)) out.put(ForgeRegistries.ENTITY_TYPES.getValue(who),
                            new Strength(GsonHelper.getAsDouble(one, "health", -1), GsonHelper.getAsDouble(one, "armor", -1), GsonHelper.getAsFloat(one, "damage", 1), GsonHelper.getAsFloat(one, "heals", 1)));
                }
            } catch (RuntimeException e) {
                Quicreate.LOGGER.error("[boss_strength] could not read {}: {}", id, e.getMessage());
            }
        });
        all = out;
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(INSTANCE);
    }

    /** As a share of what it has by itself, and not as a number put in its place: some change their own health as they go (the Magnetron when it has built its body). */
    private static void set(LivingEntity who, Attribute what, double to, boolean share) {
        AttributeInstance a = who.getAttribute(what);
        if (a == null) return;
        double by = to < 0 || a.getBaseValue() <= 0 && share ? 0 : share ? to / a.getBaseValue() - 1 : to - a.getBaseValue();
        AttributeModifier was = a.getModifier(OURS);
        if (was == null ? Math.abs(by) < 1.0E-6 : Math.abs(was.getAmount() - by) < 1.0E-6) return;
        if (was != null) a.removeModifier(OURS);
        if (Math.abs(by) >= 1.0E-6) a.addPermanentModifier(new AttributeModifier(OURS, "quicreate boss strength", by, share ? AttributeModifier.Operation.MULTIPLY_BASE : AttributeModifier.Operation.ADDITION));
    }

    private static final Strength ITS_OWN = new Strength(-1, -1, 1, 1);

    /** Null: not in the list. What somebody has tamed is no boss any more and has its own strength back. */
    private static Strength of(LivingEntity who) {
        Strength s = INSTANCE.all.get(who.getType());
        return s != null && who instanceof TamableAnimal pet && pet.isTame() ? ITS_OWN : s;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof LivingEntity who)) return;
        Strength s = of(who);
        if (s == null) return;
        float share = who.getHealth() / who.getMaxHealth();
        set(who, Attributes.MAX_HEALTH, s.health, true);
        set(who, Attributes.ARMOR, s.armor, false);
        who.setHealth(share * who.getMaxHealth());
    }

    /** Whatever it strikes, shoots or throws: all of it says whose it is. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity by)) return;
        Strength s = of(by);
        if (s != null && s.damage != 1) event.setAmount(event.getAmount() * s.damage);
    }

    /** Ignis gets back up to a twelfth of his health with every single hit: whoever is losing to him loses for good. */
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        Strength s = of(event.getEntity());
        if (s != null && s.heals != 1) event.setAmount(event.getAmount() * s.heals);
    }
}
