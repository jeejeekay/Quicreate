package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.caves.CaveEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Hazheat Space Suit, full set: Gravity Stride. In any liquid (water, lava, acid, fuel) the wearer sinks
 * like on land and walks the bottom at full walking speed, with no liquid drag; holding jump rises.
 * Player movement is decided on the client, so this runs there for the local player only.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID, value = Dist.CLIENT)
public final class HazheatStride {

    /** Steady walking speed on land, in blocks per tick, for a movement speed attribute of 0.1. */
    private static final double LAND_PER_ATTRIBUTE = 2.15;
    private static final double SINK = 0.06;
    private static final double MAX_SINK = -0.5;
    private static final double RISE = 0.14;

    private HazheatStride() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isServer()) return;
        if (!(event.player instanceof LocalPlayer p) || p != Minecraft.getInstance().player) return;
        if (!p.isInFluidType() || p.getAbilities().flying || p.isPassenger() || !CaveEvents.wearsHazheat(p)) return;

        Vec3 v = p.getDeltaMovement();
        // walking: the input direction at land speed (sprinting counts), replacing the liquid's drag
        double fwd = p.zza, side = p.xxa;
        double len = Math.sqrt(fwd * fwd + side * side);
        double x = 0, z = 0;
        if (len > 0.01) {
            double speed = p.getAttributeValue(Attributes.MOVEMENT_SPEED) * LAND_PER_ATTRIBUTE;
            fwd /= len;
            side /= len;
            double yaw = Math.toRadians(p.getYRot());
            double sin = Math.sin(yaw), cos = Math.cos(yaw);
            x = (side * cos - fwd * sin) * speed;
            z = (fwd * cos + side * sin) * speed;
        }
        double y = p.input.jumping ? Math.max(v.y, RISE) : Math.max(v.y - SINK, MAX_SINK);
        p.setDeltaMovement(x, y, z);
        p.setSwimming(false);
    }
}
