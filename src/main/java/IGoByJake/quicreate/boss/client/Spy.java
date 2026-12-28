package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.mars.DireMole;
import IGoByJake.quicreate.boss.mars.SunkenShrine;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * While the Dire Mole hunts somebody from under the floor, they see themselves as the eye in the middle of the roof does. They still walk and jump as always.
 * When it has them, storm or not, that eye comes down in front of them, wherever in the room that is: from the roof there might be nothing to see but the mole's back.
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT)
public final class Spy {
    @Nullable
    private static CameraType before;
    @Nullable
    private static Vec3 eye;
    private static Vec3 eyeO = Vec3.ZERO;
    private static Vec3 at = Vec3.ZERO, atO = Vec3.ZERO;
    private static float in, inO;
    /** Puts a camera somewhere. The game keeps that to itself, so it is looked up by what it takes. */
    @Nullable
    private static final Method PUT = put();

    private Spy() {
    }

    @Nullable
    private static Method put() {
        for (Method m : Camera.class.getDeclaredMethods()) if (m.getReturnType() == void.class && m.getParameterCount() == 1 && m.getParameterTypes()[0] == Vec3.class && !Modifier.isStatic(m.getModifiers())) {
            m.setAccessible(true);
            return m;
        }
        return null;
    }

    /** Is it looking just now? */
    public static boolean looks() {
        return eye != null;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        DireMole mole = null;
        if (p != null && mc.level != null && PUT != null && p.isAlive()) for (DireMole m : mc.level.getEntitiesOfClass(DireMole.class, p.getBoundingBox().inflate(48))) if (m.spied() == p.getId() || m.caught() == p.getId()) mole = m;
        inO = in;
        atO = at;
        if (eye != null) eyeO = eye;
        if (mole == null) {
            if (eye == null) return;
            eye = null;
            in = inO = 0;
            if (before != null) mc.options.setCameraType(before);
            before = null;
            return;
        }
        Vec3 mid = p.position().add(0, 0.6, 0);
        if (eye == null) {
            before = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);        // so that you are there to be seen
            at = atO = mid;
            eye = eyeO = mole.caught() == p.getId() ? before(p, mole) : mole.eyeInRoof();
        }
        eye = mole.caught() == p.getId() ? eye.lerp(before(p, mole), 0.2) : eye.lerp(mole.eyeInRoof(), 0.35);
        in = Math.min(1, in + 0.14F);
        at = at.lerp(mid.lerp(mole.position(), 0.18), 0.3);                 // it follows you a little late, as such things do, and keeps an eye on what is after you
    }

    /** In front of whoever it is eating, a little over them and to one side, so that its hands are not in the way; nearer if there is a wall. */
    private static Vec3 before(LocalPlayer p, DireMole mole) {
        Vec3 held = p.position().add(0, 1.2, 0), way = held.subtract(mole.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? mole.getLookAngle().multiply(1, 0, 1).normalize() : way.normalize();
        Vec3 to = held.add(way.scale(5.2)).add(way.z * 2, 2.3, -way.x * 2);
        HitResult wall = p.level().clip(new ClipContext(held, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
        return wall.getType() == HitResult.Type.MISS ? to : held.lerp(wall.getLocation(), 0.88);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (eye == null || p == null || PUT == null) return;
        float part = (float) event.getPartialTick();
        double k = Mth.smoothstep(Mth.lerp(part, inO, in));
        Vec3 from = p.getEyePosition(part).lerp(eyeO.lerp(eye, part), k), to = atO.lerp(at, part), d = to.subtract(from);
        try {
            PUT.invoke(event.getCamera(), from);
        } catch (ReflectiveOperationException e) {
            return;
        }
        double flat = d.horizontalDistance();
        event.setYaw(flat < 0.4 ? p.getYRot() : (float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        event.setPitch((float) Math.toDegrees(Math.atan2(-d.y, flat)));
        event.setRoll(0);
    }
}
