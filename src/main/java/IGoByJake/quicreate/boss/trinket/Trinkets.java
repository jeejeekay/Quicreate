package IGoByJake.quicreate.boss.trinket;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.caves.SandstormTrinkets;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

/**
 * What the bosses' trinkets do while they are worn. No potion effects: they simply work.
 * <ul>
 *   <li>Crescent Fin (the Crescent Ray): {@link Glide}.</li>
 *   <li>Star Nose (the Dire Mole): drawn on the wearer's own side only, see client/EarthVision.</li>
 *   <li>Streamer Gill (the Toxolotl): a heart back every {@link #MENDS} ticks, hungry or not.</li>
 *   <li>Pole Ring (Ferrox and Azur): loose items come to you, unless you sneak.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID)
public final class Trinkets {
    /** Ticks for one heart. */
    public static final int MENDS = 200;
    /** How far the ring reaches, in blocks. */
    public static final double PULLS = 8;
    /** The mark other mods put on items that are to stay where they are. */
    private static final String LEAVE = "PreventRemoteMovement";

    private Trinkets() {
    }

    public static boolean wears(LivingEntity e, RegistryObject<Item> what) {
        return SandstormTrinkets.wears(e, s -> s.is(what.get()));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        Player p = event.player;
        if (event.phase != TickEvent.Phase.END || p.level().isClientSide || !p.isAlive() || p.isSpectator()) return;
        if (p.tickCount % MENDS == 0 && p.getHealth() < p.getMaxHealth() && wears(p, Bosses.STREAMER_GILL)) p.heal(2);
        if (!p.isShiftKeyDown()) pulls(p);
    }

    private static void pulls(Player p) {
        AABB round = p.getBoundingBox().inflate(PULLS);
        var loose = p.level().getEntitiesOfClass(ItemEntity.class, round, i -> i.isAlive() && !i.hasPickUpDelay() && !i.getPersistentData().getBoolean(LEAVE) && i.distanceTo(p) < PULLS);
        if (loose.isEmpty() || !wears(p, Bosses.POLE_RING)) return;
        Vec3 to = p.position().add(0, p.getBbHeight() * 0.4, 0);
        for (ItemEntity i : loose) {
            Vec3 d = to.subtract(i.position());
            double far = d.length();
            if (far < 0.6) continue;
            i.setDeltaMovement(i.getDeltaMovement().scale(0.4).add(d.scale((0.22 + 0.3 * (1 - far / PULLS)) / far)));      // the nearer, the faster
            i.hasImpulse = true;
        }
    }

    /** The wings glide; no rocket carries them up. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void rocket(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getItemStack().getItem() instanceof FireworkRocketItem) || !event.getEntity().isFallFlying() || !Glide.onWings(event.getEntity())) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
    }
}
