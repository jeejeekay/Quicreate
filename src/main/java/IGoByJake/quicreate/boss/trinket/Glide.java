package IGoByJake.quicreate.boss.trinket;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.dive.DiveNetwork;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The Crescent Fin: gliding as on an elytra, without one. Jump in the air to open them. The game itself folds up anyone who has
 * no elytra on; mixin/CrescentGlideMixin keeps it from doing that to whoever wears these.
 */
public final class Glide {
    private Glide() {
    }

    /** It is the crescent that carries this one, not an elytra. */
    public static boolean onWings(LivingEntity e) {
        return !e.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(e) && Trinkets.wears(e, Bosses.CRESCENT_FIN);
    }

    /** May the wings open now? */
    public static boolean opens(Player p) {
        return !p.isFallFlying() && !p.onGround() && !p.isInWater() && !p.isPassenger() && !p.onClimbable() && !p.getAbilities().flying && !p.hasEffect(MobEffects.LEVITATION) && onWings(p);
    }

    /** Asked in every tick of a flight: do they stay open? */
    public static boolean holds(LivingEntity e) {
        return e instanceof Player && e.isFallFlying() && !e.onGround() && !e.isPassenger() && !e.hasEffect(MobEffects.LEVITATION) && onWings(e);
    }

    /** On the server, when a player says so. */
    public static void start(Player p) {
        if (opens(p)) p.startFallFlying();
    }

    /** On the player's own side. */
    public static void ask(Player p) {
        p.startFallFlying();
        DiveNetwork.sendGlide();
    }
}
