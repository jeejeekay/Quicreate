package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.core.LairBoss;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.function.Supplier;

/**
 * How a fight begins, on the screen of everyone who is there: as the boss roars, darts fly out of where it is on that screen, something of its
 * own closes in from above and below as in a film, and its name stands large on the lower one. Then the lower one goes, and as the upper one
 * clears, its health bar is behind it; until then there is none. Each client does this by itself, from the move it sees the boss make.
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT)
public final class Fanfare {
    /** In ticks from the roar: when the name has been there long enough; when all is over. And how many squares high the screen is. */
    public static final int GO = 34, LASTS = 60, ROWS = 60;
    private static int age = -1, heard = -1, hiddenFor;
    private static String hidden;
    private static Look look;
    private static String name = "";
    private static Supplier<Vec3> where;
    private static BufferBuilder out;
    private static Matrix4f pose;

    private Fanfare() {
    }

    /** What closes in: how far, and what it is made of. */
    public abstract static class Look {
        /** The colours of the darts; of the letters, of what is under them and of what is round them. */
        final int[] darts;
        final int ink, under, round;
        /** By how many squares all of it is pushed out over the edge below and above, so that it does not stand in the way of the fight. */
        private float below, above;

        protected Look(int[] darts, int ink, int under, int round) {
            this.darts = darts;
            this.ink = ink;
            this.under = under;
            this.round = round;
        }

        final Look out(float below, float above) {
            this.below = below;
            this.above = above;
            return this;
        }

        /** How many squares it reaches in from its edge in this column, so many ticks after the roar. */
        protected abstract float depth(boolean low, int x, float t);

        /** The square this far from the edge of the screen, and this deep behind its own front. */
        protected abstract int hue(boolean low, int x, int y, float deep, float t);

        /** Whatever else there is, over that and under the name. */
        protected void over(GuiGraphics g, float t, int w, int h) {
        }

        /** Is some of that above, not only below? */
        protected boolean both() {
            return false;
        }

        /** The colour under a letter; from 0, the first of them, to 1. */
        protected int under(float at) {
            return under;
        }
    }

    /** Told every tick by a boss that is waking, and only for whoever stands in its arena: anyone further off sees just the health bar, as ever. It roars at this tick of its second stage, out of there. */
    public static void wakes(LairBoss boss, Look as, int stage, double t, int roars, Supplier<Vec3> mouth) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && boss.within(mc.player.position())) begins(boss, as, stage, t, roars, mouth);
    }

    /** The same for a boss that has no such arena: whoever calls this has asked where the player stands. */
    public static void begins(PhasedBoss boss, Look as, int stage, double t, int roars, Supplier<Vec3> mouth) {
        if (!IGoByJake.quicreate.ConfigManager.TITLE_FRAMES.get()) return;
        if (stage == 0 || stage == 1 && t < roars) {
            heard = -1;
            hidden = key(boss);
            hiddenFor = 3;
        } else if (stage == 1 && t < roars + 4 && heard != boss.getId()) {
            heard = boss.getId();
            hidden = key(boss);
            look = as;
            where = mouth;
            name = title(boss);
            age = 0;
        }
    }

    /** One that is not ours, at this moment, unless there is a frame already; its health bar is its own affair and comes out as the frame opens. */
    static void meets(net.minecraft.world.entity.Entity boss, Look as, Supplier<Vec3> mouth) {
        if (age >= 0 || !IGoByJake.quicreate.ConfigManager.TITLE_FRAMES.get()) return;
        look = as;
        where = mouth;
        name = title(boss);
        age = 0;
    }

    private static String title(net.minecraft.world.entity.Entity boss) {
        return boss.getDisplayName().getString().toUpperCase(java.util.Locale.ROOT);
    }

    /** Does whoever plays here stand that near to this middle? */
    public static boolean stands(Vec3 middle, double far) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.position().subtract(middle).horizontalDistance() < far + 1 && Math.abs(mc.player.getY() - middle.y) < 16;
    }

    private static String key(PhasedBoss boss) {
        return net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(boss.getType()).getPath();
    }

    /** Is the health bar of this one still to come? */
    static boolean hides(String boss) {
        return boss.equals(hidden) && (hiddenFor > 0 || age >= 0 && age < GO + 1);
    }

    /** Is there something to be seen behind it by now? */
    public static boolean opens() {
        return age >= GO + 1;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.isPaused()) return;
        if (mc.level == null) {
            age = heard = -1;
            hiddenFor = 0;
        }
        if (hiddenFor > 0) hiddenFor--;
        if (age >= 0 && ++age > LASTS) age = -1;
    }

    public static void draw(GuiGraphics g, float partial, int w, int h) {
        if (age < 0) return;
        float t = age + partial;
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        out = Tesselator.getInstance().getBuilder();
        pose = g.pose().last().pose();
        out.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        darts(t, focus(w, h), w, h);
        frame(t, w, h);
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        for (int side = look.both() ? 0 : 1; side < 2; side++) {
            g.enableScissor(0, side == 0 ? 0 : h / 2, w, side == 0 ? h / 2 : h);
            g.pose().pushPose();
            g.pose().translate(0, (side == 0 ? -look.above : look.below) * h / ROWS, 0);
            look.over(g, t, w, h);
            g.pose().popPose();
            g.disableScissor();
        }
        name(g, t, w, h);
    }

    /** Where on the screen it is; just past the edge on its side if it is not on it. */
    private static float[] focus(int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        Camera c = mc.gameRenderer.getMainCamera();
        Vec3 d = where.get().subtract(c.getPosition());
        Vector3f v = new Vector3f((float) d.x, (float) d.y, (float) d.z);
        float z = v.dot(c.getLookVector()), x = -v.dot(c.getLeftVector()), y = -v.dot(c.getUpVector());
        float k = (float) (h / 2.0 / Math.tan(Math.toRadians(mc.options.fov().get()) / 2)) / Math.max(0.05F * v.length() + 0.01F, z);
        x *= k;
        y *= k;
        float over = Math.max(Math.abs(x) / (w * 0.56F), Math.abs(y) / (h * 0.56F));
        return over > 1 ? new float[]{w / 2F + x / over, h / 2F + y / over} : new float[]{w / 2F + x, h / 2F + y};
    }

    /** Out of it and past you, faster and longer the nearer they are. */
    private static void darts(float t, float[] c, int w, int h) {
        RandomSource r = RandomSource.create(77);
        for (int i = 0; i < 130; i++) {
            float born = r.nextFloat() * 20, life = 8 + 6 * r.nextFloat(), q = (t - born) / life, size = 0.6F + r.nextFloat() * 0.8F;
            double a = (i * 0.61803 % 1 + r.nextFloat() * 0.02) * Math.PI * 2;
            int hue = 0xF0000000 | look.darts[r.nextInt(look.darts.length)];
            if (q <= 0 || q >= 1) continue;
            float dx = (float) Math.cos(a), dy = (float) Math.sin(a), go = q * q, at = Mth.lerp(go, 0.16F * h, 1.25F * w), length = h * (0.1F + 0.7F * go), wide = h * size * (0.005F + 0.03F * go);
            float hx = c[0] + dx * (at + length), hy = c[1] + dy * (at + length), mx = c[0] + dx * (at + length * 0.8F), my = c[1] + dy * (at + length * 0.8F), sx = -dy * wide, sy = dx * wide;
            corner(c[0] + dx * at, c[1] + dy * at, hue);
            corner(mx + sx, my + sy, hue);
            corner(mx - sx, my - sy, hue);
            corner(hx, hy, hue);
            corner(mx - sx, my - sy, hue);
            corner(mx + sx, my + sy, hue);
        }
    }

    private static void frame(float t, int w, int h) {
        float u = h / (float) ROWS;
        int n = (int) Math.ceil(w / u);
        for (int side = 0; side < 2; side++) for (int x = 0; x < n; x++) {
            boolean low = side == 1;
            float deep = look.depth(low, x, t), off = low ? look.below : -look.above;
            for (int y = 0; y < ROWS / 2 && y < deep; y++) {
                int hue = look.hue(low, x, y, deep - y, t);
                if (hue >>> 24 > 0) box(x * u, ((low ? ROWS - 1 - y : y) + off) * u, u, u, hue);
            }
        }
    }

    /** Each letter comes up with the lower one and rides on it, and goes down with it. */
    private static void name(GuiGraphics g, float t, int w, int h) {
        float k = Math.max(0, t - GO);
        if (t < 3 || k > 9) return;
        var font = Minecraft.getInstance().font;
        float all = -1;
        for (int i = 0; i < name.length(); i++) all += font.width(name.substring(i, i + 1)) + 1;
        float size = Math.max(1, Math.min(Math.round(h / 60F), (float) Math.floor(w * 0.9F / all * 2) / 2)), x = -all / 2;
        for (int i = 0; i < name.length(); i++) {
            String c = name.substring(i, i + 1);
            float q = Mth.clamp((t - 3 - i * 0.55F) / 6, 0, 1) - 1, pop = q <= -1 ? 0 : 1 + 1.9F * q * q * q + 0.9F * q * q;
            float y = h * 0.93F + (1 - pop) * h * 0.2F + 0.35F * size * Mth.sin(t * 0.3F + i * 0.7F) + k * k * h * 0.004F;
            g.pose().pushPose();
            g.pose().translate(w / 2F + x * size, y, 200);
            g.pose().scale(size, size, 1);
            g.pose().translate(0, -4, 0);
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 2; dy++) if (dx != 0 || dy != 0) g.drawString(font, c, dx, dy, look.round, false);
            g.drawString(font, c, 0, 1, look.under(i / (float) Math.max(1, name.length() - 1)), false);
            g.pose().translate(0, 0, 0.5F);
            g.drawString(font, c, 0, 0, look.ink, false);
            g.pose().popPose();
            x += font.width(c) + 1;
        }
        g.flush();
    }

    /** 0 to 1, slowly off and slowly in. */
    static float ease(float q) {
        q = Mth.clamp(q, 0, 1);
        return q * q * (3 - 2 * q);
    }

    private static void box(float x, float y, float w, float h, int hue) {
        corner(x, y, hue);
        corner(x, y + h, hue);
        corner(x + w, y + h, hue);
        corner(x, y, hue);
        corner(x + w, y + h, hue);
        corner(x + w, y, hue);
    }

    private static void corner(float x, float y, int hue) {
        out.vertex(pose, x, y, 0).color(hue).endVertex();
    }

    @Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Overlay {
        private Overlay() {
        }

        @SubscribeEvent
        public static void register(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("fanfare", (gui, g, partial, w, h) -> draw(g, partial, w, h));
        }
    }
}
