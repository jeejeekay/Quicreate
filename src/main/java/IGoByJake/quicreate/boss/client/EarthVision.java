package IGoByJake.quicreate.boss.client;

import IGoByJake.quicreate.ConfigManager;
import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.trinket.Trinkets;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The Star Nose: use it, in either hand, or sneak with it on, and see through the ground the way a mole smells it. Rock turns to a dim blue, every kind of ore glows in
 * a colour of its own (see {@link OreScent}) and gives off a scent that drifts to your nose, and whatever is neither rock nor ore
 * stands in it as a dull, black shape: that is somebody's building.
 * <p>
 * One thread looks through the chunks that are loaded, the nearest first, and makes lists of faces out of them; another keeps
 * looking at the few round the wearer, and at what has only just come into reach, so that whatever is dug up or built there is
 * gone or there a moment later. The game's own thread puts the lists on the graphics card, a few a frame, and leaves alone what
 * has not changed. Nothing here is asked of the server.
 * <p>
 * It spreads as a wave: a bright edge that runs outward from the wearer over the ground, the world blue behind it and as it was
 * before it, and whatever it passes lights up. Two shaders of our own do that (shaders/core/earth_veil and earth_shape); the first
 * one asks the picture's own depth how far off everything is.
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT)
public final class EarthVision {
    /** What is only ground, and so is not shown. */
    private static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, Bosses.id("earth_vision_ground"));
    /** How the wave starts out, and how it gathers speed: 16 blocks after 17 ticks, 64 after 42, 256 after 97. */
    private static final double SETS_OUT = 0.5, GATHERS = 0.08;
    /** Ticks after which everything is looked at again; the most faces a chunk may have, of either sort. */
    private static final int AGAIN = 100, FACES = 24000;
    /** Every so many ticks the chunks this near are looked at once more (squared, in chunks); and how many new ones at a time. */
    private static final int OFTEN = 5, CLOSE = 5, NEW = 24;
    /** How far off ores still give off a scent, and how many of them. */
    private static final double SMELLS = 30;
    private static final int SCENTS = 40;

    private static final ExecutorService EYE = eye("Quicreate earth vision"), NOSE = eye("Quicreate earth vision, close by");
    /** The one that looks close by has not come back yet. */
    private static final java.util.concurrent.atomic.AtomicBoolean BUSY = new java.util.concurrent.atomic.AtomicBoolean();

    private static ExecutorService eye(String name) {
        return Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, name);
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY + 1);
            return t;
        });
    }

    /** What each block is: 0 nothing to show, 1 a dull shape, anything else the colour of an ore. */
    private static final Map<BlockState, Integer> WHAT = new ConcurrentHashMap<>();
    private static final Queue<Found> FOUND = new ConcurrentLinkedQueue<>();
    private static final Map<Long, Mesh> SEEN = new HashMap<>();
    private static final BufferBuilder BUILDER = new BufferBuilder(1 << 20);
    private static volatile int run;
    private static ClientLevel where;
    private static float shown, shownO;
    private static int since, looked = -1, unused;
    /** How far the wave has got, now and a tick ago; and how far off the farthest column is that is ready to be shown. */
    private static double front, frontO, ready;
    /** How long a frame may take for putting lists on the graphics card, in nanoseconds. */
    static long spends = 3_000_000L;

    /** What a look at one column of chunks has brought: faces of dull shapes, faces of ores, and where a scent comes from. */
    private record Found(int run, int x, int z, int[] dull, int[] ore, int[] scent, int dullSum, int oreSum) {
    }

    private static final class Mesh {
        final int x, z;
        VertexBuffer dull, ore, halo;
        int[] scent = {};
        /** What the buffers were made of, in short. */
        int dullSum, oreSum;
        final int born;

        Mesh(int x, int z, int born) {
            this.x = x;
            this.z = z;
            this.born = born;
        }

        void close() {
            for (VertexBuffer b : new VertexBuffer[]{dull, ore, halo}) if (b != null) b.close();
            dull = ore = halo = null;
        }
    }

    private static volatile int columns, missing;

    private EarthVision() {
    }

    /** For looking for faults: how the last look went. */
    static String state() {
        int faces = 0, scents = 0;
        for (Mesh m : SEEN.values()) {
            if (m.ore != null) faces++;
            scents += m.scent.length / 2;
        }
        return "shown " + shown + ", wave " + (int) front + " of " + (int) ready + ", look " + run + " at " + looked + ": " + columns + " columns looked at, " + missing + " not there; " + SEEN.size() + " held, " + faces + " with ores, " + scents + " scents, " + FOUND.size() + " waiting";
    }

    @SubscribeEvent
    public static void tags(TagsUpdatedEvent event) {
        WHAT.clear();
        OreScent.forget();
    }

    // ------------------------------------------------------------------ when

    /** Held up it takes a hand; it does not slow one down as other things in use do. */
    @SubscribeEvent
    public static void walks(net.minecraftforge.client.event.MovementInputUpdateEvent event) {
        if (!event.getEntity().isUsingItem() || !event.getEntity().getUseItem().is(Bosses.STAR_NOSE.get()) || event.getEntity().isPassenger()) return;
        event.getInput().leftImpulse *= 5;
        event.getInput().forwardImpulse *= 5;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.level != where) {
            forget();
            where = mc.level;
            if (p == null || where == null) return;
        }
        shownO = shown;
        boolean asks = p.isUsingItem() && p.getUseItem().is(Bosses.STAR_NOSE.get()) || p.isShiftKeyDown() && Trinkets.wears(p, Bosses.STAR_NOSE), on = asks && p.isAlive() && !p.isSpectator();
        if (on && ++since < 4) on = false;                         // not at every tap of the key
        else if (!asks) since = 0;
        shown = Mth.clamp(shown + (on ? 0.09F : -0.16F), 0, 1);
        if (!on) {
            if (looked >= 0) run++;
            looked = -1;
            frontO = front;
            if (shown <= 0) front = frontO = 0;
            if (shown <= 0 && !SEEN.isEmpty() && ++unused > 400) forget();
            return;
        }
        unused = 0;
        int now = run, reach = reach();
        BlockPos at = BlockPos.containing(p.getEyePosition());
        ClientLevel level = mc.level;
        frontO = front;
        if (looked < 0) ready = SEEN.isEmpty() ? 0 : 1.0E9;
        else {                                                     // never ahead of what there is to show
            double to = Math.min(4096, front + Math.sqrt(SETS_OUT + GATHERS * front));
            front = Math.max(front, far || !FOUND.isEmpty() ? Math.min(to, ready) : to);
        }
        if (looked < 0 || ++looked >= AGAIN && !far) {
            looked = 0;
            far = true;
            EYE.execute(() -> {
                try {
                    look(now, level, at, reach, null, 0);
                } finally {
                    far = false;
                }
            });
        } else if (looked % OFTEN == 0 && BUSY.compareAndSet(false, true)) {
            java.util.Set<Long> had = new java.util.HashSet<>(SEEN.keySet());
            int fresh = FOUND.size() > 60 ? 0 : NEW;               // there is enough waiting as it is
            NOSE.execute(() -> {
                try {
                    look(now, level, at, reach, had, fresh);
                } finally {
                    BUSY.set(false);
                }
            });
        }
    }

    /** The great look round is still under way. */
    private static volatile boolean far;

    /** In chunks: as far as the settings say, and no farther than the wearer's render distance. */
    private static int reach() {
        return Math.min(Mth.ceil(ConfigManager.NOSE_RANGE.get() / 16.0), Minecraft.getInstance().options.getEffectiveRenderDistance());
    }

    private static double ends() {
        return Math.min(ConfigManager.NOSE_RANGE.get(), reach() * 16.0);
    }

    // ------------------------------------------------------------------ whoever is about

    /** Does the wearer smell this one through the rock? Only once the wave has got there. The game then draws its outline over everything (mixin/NoseMixin). */
    public static boolean smells(net.minecraft.world.entity.Entity e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (shown <= 0 || p == null || e == p || e.level() != where || !(e instanceof net.minecraft.world.entity.LivingEntity) || e instanceof net.minecraft.world.entity.decoration.ArmorStand || e.isInvisible() || e.isSpectator()) return false;
        double far = ConfigManager.NOSE_MOBS.get(), d = e.distanceToSqr(p);
        return d < far * far && d < front * front;
    }

    /** Is there anybody to be shown here, in rock the game would otherwise not even look into? */
    public static boolean near(BlockPos at) {
        LocalPlayer p = Minecraft.getInstance().player;
        double far = ConfigManager.NOSE_MOBS.get();
        return shown > 0 && p != null && at.distToCenterSqr(p.position()) < far * far;
    }

    /** Red for whatever is out for blood, a warm white for beasts, blue for people, violet for the rest. */
    public static int scentOf(net.minecraft.world.entity.Entity e) {
        return e instanceof net.minecraft.world.entity.monster.Enemy ? 0xFF4A3C : e instanceof net.minecraft.world.entity.player.Player ? 0x7FD4FF
                : e instanceof net.minecraft.world.entity.animal.Animal || e instanceof net.minecraft.world.entity.animal.WaterAnimal ? 0xFFE9C4 : 0xC58CFF;
    }

    private static void forget() {
        run++;
        FOUND.clear();
        SEEN.values().forEach(Mesh::close);
        SEEN.clear();
        shown = shownO = 0;
        looked = -1;
        front = frontO = 0;
        unused = 0;
    }

    // ------------------------------------------------------------------ looking, on a thread of its own

    /** @param had null: everything. Otherwise only what is close by, and so many of what is not among these */
    private static void look(int now, ClientLevel level, BlockPos at, int reach, @javax.annotation.Nullable java.util.Set<Long> had, int most) {
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        List<int[]> all = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) if (x * x + z * z <= (reach + 0.5) * (reach + 0.5)) all.add(new int[]{cx + x, cz + z, x * x + z * z});
        all.sort(Comparator.comparingInt(a -> a[2]));
        if (had == null) columns = missing = 0;
        int fresh = 0;
        int[] what = new int[256 * (level.getMaxBuildHeight() - level.getMinBuildHeight())];
        for (int[] c : all) {
            if (run != now) return;
            if (had != null && c[2] > CLOSE && (fresh >= most || had.contains(net.minecraft.world.level.ChunkPos.asLong(c[0], c[1])))) continue;
            LevelChunk chunk = level.getChunkSource().getChunk(c[0], c[1], ChunkStatus.FULL, false);
            if (chunk == null) {
                if (had == null) missing++;
            } else try {
                if (had == null) columns++;
                else if (c[2] > CLOSE) fresh++;
                FOUND.add(column(now, chunk, what, at, reach * 16.0, c[2] <= 9));
            } catch (RuntimeException e) {                         // it went or changed while it was looked at: the next look finds it
                complains(chunk.getPos(), e);
            }
        }
    }

    private static Found column(int now, LevelChunk chunk, int[] what, BlockPos eye, double far, boolean near) {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ(), y0 = chunk.getMinBuildHeight(), high = what.length / 256;
        LevelChunkSection[] sections = chunk.getSections();
        boolean[] some = new boolean[sections.length];
        boolean any = false;
        for (int s = 0; s < sections.length; s++) {
            LevelChunkSection in = sections[s];
            int from = s * 4096;
            Arrays.fill(what, from, from + 4096, 0);
            if (in.hasOnlyAir() || !in.maybeHas(b -> what(b) != 0)) continue;
            some[s] = any = true;
            for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) what[from + (y << 8 | z << 4 | x)] = what(in.getBlockState(x, y, z));
        }
        if (!any) return new Found(now, chunk.getPos().x, chunk.getPos().z, new int[0], new int[0], new int[0], 1, 1);
        Faces dull = new Faces(), ore = new Faces(), scent = new Faces();
        java.util.Set<Long> cells = near ? new java.util.HashSet<>() : null;
        for (int s = 0; s < sections.length; s++) if (some[s]) for (int i = s * 4096; i < s * 4096 + 4096; i++) {
            int w = what[i];
            if (w == 0) continue;
            int x = i & 15, z = i >> 4 & 15, y = i >> 8, wx = x0 + x, wy = y0 + y, wz = z0 + z;
            double dx = wx + 0.5 - eye.getX(), dy = wy + 0.5 - eye.getY(), dz = wz + 0.5 - eye.getZ(), t = Mth.clamp(Math.sqrt(dx * dx + dy * dy + dz * dz) / far, 0, 1);
            t = Math.floor(t * 24) / 24;                           // in steps, so that a column is not another one after every step of the wearer
            Faces into = w == 1 ? dull : ore;
            for (int s2 = 0; s2 < 6; s2++) side(into, what, high, x, y, z, w, s2, t);          // every side where the same thing does not go on; the graphics card leaves out what is turned away, wherever one goes
            if (near && w != 1 && dx * dx + dy * dy + dz * dz < SMELLS * SMELLS && cells.add(((long) w << 24) ^ (x >> 2 | z >> 2 << 2 | y >> 2 << 4))) scent.add(x | z << 4 | y << 8, w);
        }
        int[] a = dull.done(), b = ore.done();
        return new Found(now, chunk.getPos().x, chunk.getPos().z, a, b, scent.done(), Arrays.hashCode(a), Arrays.hashCode(b));
    }

    private static final int[][] WAYS = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    /** How bright each side is, as in the game itself. */
    private static final float[] LIT = {0.55F, 1, 0.8F, 0.8F, 0.65F, 0.65F};

    private static void side(Faces into, int[] what, int high, int x, int y, int z, int w, int side, double t) {
        int nx = x + WAYS[side][0], ny = y + WAYS[side][1], nz = z + WAYS[side][2];
        if ((nx | nz) >> 4 == 0 && ny >= 0 && ny < high && what[ny << 8 | nz << 4 | nx] == w) return;
        int c;
        if (w == 1) c = mix(shade(0x1C222C, LIT[side]), 0x0A2348, t * 0.72);
        else c = mix(shade(w, 0.45F + 0.55F * LIT[side]), 0x123C78, t * t * 0.62);
        into.add(x | z << 4 | y << 8 | side << 24, c);
    }

    private static final class Faces {
        private int[] all = new int[256];
        private int n;

        void add(int at, int colour) {
            if (n >= FACES * 2) return;
            if (n + 2 > all.length) all = Arrays.copyOf(all, all.length * 2);
            all[n++] = at;
            all[n++] = colour;
        }

        int[] done() {
            return Arrays.copyOf(all, n);
        }
    }

    static int shade(int c, float by) {
        return (int) ((c >> 16 & 255) * by) << 16 | (int) ((c >> 8 & 255) * by) << 8 | (int) ((c & 255) * by);
    }

    static int mix(int a, int b, double t) {
        return (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(t, a & 255, b & 255);
    }

    private static int what(BlockState s) {
        Integer w = WHAT.get(s);
        if (w == null) {
            try {
                w = judge(s);
            } catch (RuntimeException | LinkageError e) {          // some other mod's block that will not say what it is without a world round it
                complains(s, e);
                w = 0;
            }
            WHAT.put(s, w);
        }
        return w;
    }

    private static boolean complained;

    private static void complains(Object about, Throwable e) {
        if (!complained) org.slf4j.LoggerFactory.getLogger("quicreate").warn("Star Nose: left out {}", about, e);
        complained = true;
    }

    private static int judge(BlockState s) {
        if (s.isAir() || s.getRenderShape() == RenderShape.INVISIBLE) return 0;
        int ore = OreScent.of(s);
        if (ore != 0) return ore | 0xFF000000;
        if (s.is(GROUND) || !s.getFluidState().isEmpty() || s.canBeReplaced() || s.getBlock() instanceof LeavesBlock || s.getBlock() instanceof net.minecraft.world.level.block.BushBlock
                || s.getBlock() instanceof net.minecraft.world.level.block.GrowingPlantBlock || s.getBlock() instanceof net.minecraft.world.level.block.MultifaceBlock
                || s.getBlock() instanceof net.minecraft.world.level.block.AmethystClusterBlock || s.getBlock() instanceof net.minecraft.world.level.block.PointedDripstoneBlock) return 0;
        return s.blocksMotion() || s.is(net.minecraft.tags.BlockTags.RAILS) ? 1 : 0;
    }

    // ------------------------------------------------------------------ showing it

    /** The way the camera is turned in this frame, with all that shakes it. */
    private static final Matrix4f TURN = new Matrix4f();
    private static boolean turned;

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        // Without shaders the bobbing of a walk is in the lens, with them it is in the camera's turn (Oculus puts it there), and
        // that one only comes with the events from inside the level.
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES && (shown > 0 || shownO > 0)) {
            TURN.set(event.getPoseStack().last().pose());
            turned = true;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || shown <= 0 && shownO <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level != where || veil == null || shape == null) return;
        float partial = event.getPartialTick(), f = Mth.lerp(partial, shownO, shown);
        f = f * f * (3 - 2 * f);
        takes(p.tickCount);
        Vec3 eye = event.getCamera().getPosition();
        PoseStack pose = new PoseStack();                          // the one that comes with this event is the lens, not the way the camera is turned
        if (turned) pose.mulPoseMatrix(TURN);
        else {
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(event.getCamera().getXRot()));
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(event.getCamera().getYRot() + 180));
        }
        turned = false;
        // the lens from the event: whoever puts a picture of his own over the world last (a hologram of the Notor in the caves does) leaves a flat one behind
        Matrix4f projection = event.getProjectionMatrix(), was = RenderSystem.getProjectionMatrix();
        VertexSorting sorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);

        // where the wave comes from: a block over the wearer's feet, wherever the camera is
        double wave = Mth.lerp(partial, frontO, front), end = ends();
        Vec3 nose = p.getPosition(partial).add(0, 1, 0).subtract(eye);
        Matrix4f whole = new Matrix4f(projection).mul(pose.last().pose());
        far(mc);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        veil.safeGetUniform("Back").set(new Matrix4f(whole).invert());
        veil.safeGetUniform("Nose").set((float) nose.x, (float) nose.y, (float) nose.z);
        veil.safeGetUniform("Place").set((float) Mth.positiveModulo(eye.x, 256), (float) Mth.positiveModulo(eye.y, 256), (float) Mth.positiveModulo(eye.z, 256));
        veil.safeGetUniform("Front").set((float) wave);
        veil.safeGetUniform("Reach").set((float) end);
        float clouds = mc.level.effects().getCloudHeight();
        veil.safeGetUniform("Clouds").set(Float.isNaN(clouds) || mc.options.getCloudsType() == net.minecraft.client.CloudStatus.OFF ? 1.0E6F : (float) (clouds + 0.33 - eye.y));
        veil.safeGetUniform("Strength").set(f);
        veil.safeGetUniform("Lines").set((float) ConfigManager.NOSE_LINES.get());
        veil();
        RenderSystem.depthMask(true);
        RenderSystem.clear(256, Minecraft.ON_OSX);                 // nothing of the real world is in the way from here on; the hand clears it again by itself
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.enableCull();
        org.joml.Vector3f from = pose.last().pose().transformPosition(new org.joml.Vector3f((float) nose.x, (float) nose.y, (float) nose.z));
        shape.safeGetUniform("Nose").set(from.x, from.y, from.z);
        shape.safeGetUniform("Front").set((float) wave);
        shape.safeGetUniform("Reach").set((float) end);
        shape.safeGetUniform("Halo").set(0F);
        List<Mesh> on = new ArrayList<>();
        for (Mesh m : SEEN.values()) {
            if (Math.hypot(Math.max(0, Math.abs(m.x * 16 + 8 - p.getX()) - 8), Math.max(0, Math.abs(m.z * 16 + 8 - p.getZ()) - 8)) > wave + 2) continue;
            AABB box = new AABB(m.x * 16, mc.level.getMinBuildHeight(), m.z * 16, m.x * 16 + 16, mc.level.getMaxBuildHeight(), m.z * 16 + 16);
            if (event.getFrustum().isVisible(box)) on.add(m);
        }
        for (Mesh m : on) mesh(m, m.dull, eye, pose, projection, f * grown(m, p, partial) * 0.94F);
        RenderSystem.clear(256, Minecraft.ON_OSX);                 // and ores shine through buildings
        for (Mesh m : on) mesh(m, m.ore, eye, pose, projection, f * grown(m, p, partial));
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        float pulse = 0.3F + 0.08F * Mth.sin((p.tickCount + partial) * 0.12F);
        shape.safeGetUniform("Halo").set(1.2F);
        for (Mesh m : on) mesh(m, m.halo, eye, pose, projection, f * grown(m, p, partial) * pulse);
        RenderSystem.disableCull();
        scents(on, p, eye, pose, partial, f, wave);
        crosshair(mc, f);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.setProjectionMatrix(was, sorting);
    }

    /** What has been looked at only after the wave had passed there comes up softly. */
    private static float grown(Mesh m, LocalPlayer p, float partial) {
        return Mth.clamp((p.tickCount + partial - m.born) / 6, 0, 1);
    }

    private static void mesh(Mesh m, VertexBuffer b, Vec3 eye, PoseStack pose, Matrix4f projection, float alpha) {
        if (b == null || alpha <= 0.01F) return;
        pose.pushPose();
        pose.translate(m.x * 16 - eye.x, -eye.y, m.z * 16 - eye.z);
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        b.bind();
        b.drawWithShader(pose.last().pose(), projection, shape);
        VertexBuffer.unbind();
        pose.popPose();
    }

    private static net.minecraft.client.renderer.ShaderInstance veil, shape;
    /** A copy of how far off everything in the picture is: what is being drawn on cannot be read as well. */
    private static com.mojang.blaze3d.pipeline.RenderTarget depths;

    private static void far(Minecraft mc) {
        com.mojang.blaze3d.pipeline.RenderTarget main = mc.getMainRenderTarget();
        if (depths == null || depths.width != main.width || depths.height != main.height || depths.isStencilEnabled() != main.isStencilEnabled()) {
            if (depths != null) depths.destroyBuffers();
            depths = new com.mojang.blaze3d.pipeline.TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            if (main.isStencilEnabled()) depths.enableStencil();
        }
        depths.copyDepthFrom(main);
        main.bindWrite(false);
    }

    /** The wave, and blue over all it has passed: rock is still there, but far away and cold. */
    private static void veil() {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, depths.getDepthTextureId());
        RenderSystem.setShader(() -> veil);
        BUILDER.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        BUILDER.vertex(-1, -1, 0).endVertex();
        BUILDER.vertex(1, -1, 0).endVertex();
        BUILDER.vertex(1, 1, 0).endVertex();
        BUILDER.vertex(-1, 1, 0).endVertex();
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(BUILDER.end());
        RenderSystem.enableDepthTest();
    }

    private static final net.minecraft.resources.ResourceLocation ICONS = new net.minecraft.resources.ResourceLocation("textures/gui/icons.png");

    /**
     * The game's crosshair turns the colour of whatever is behind it round, and over ores of a middling colour that is nearly the
     * same colour again: it was gone there. So it gets something dark of its own shape to lie on, a pixel wider, and is light everywhere.
     */
    private static void crosshair(Minecraft mc, float f) {
        if (mc.options.hideGui || mc.options.renderDebug || !mc.options.getCameraType().isFirstPerson()) return;
        com.mojang.blaze3d.platform.Window w = mc.getWindow();
        Matrix4f was = RenderSystem.getProjectionMatrix();
        VertexSorting sorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0, (float) (w.getWidth() / w.getGuiScale()), (float) (w.getHeight() / w.getGuiScale()), 0, -1, 1), VertexSorting.ORTHOGRAPHIC_Z);
        PoseStack view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, ICONS);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        int left = (w.getGuiScaledWidth() - 15) / 2, top = (w.getGuiScaledHeight() - 15) / 2;
        float u = 15 / 256F;
        BUILDER.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
            float x = left + dx, y = top + dy;
            BUILDER.vertex(x, y + 15, 0).uv(0, u).color(0.02F, 0.06F, 0.15F, f).endVertex();
            BUILDER.vertex(x + 15, y + 15, 0).uv(u, u).color(0.02F, 0.06F, 0.15F, f).endVertex();
            BUILDER.vertex(x + 15, y, 0).uv(u, 0).color(0.02F, 0.06F, 0.15F, f).endVertex();
            BUILDER.vertex(x, y, 0).uv(0, 0).color(0.02F, 0.06F, 0.15F, f).endVertex();
        }
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(BUILDER.end());
        view.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(was, sorting);
        RenderSystem.enableDepthTest();
    }

    @Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Shaders {
        private Shaders() {
        }

        @SubscribeEvent
        public static void shaders(net.minecraftforge.client.event.RegisterShadersEvent event) throws java.io.IOException {
            event.registerShader(new net.minecraft.client.renderer.ShaderInstance(event.getResourceProvider(), Bosses.id("earth_veil"), DefaultVertexFormat.POSITION), s -> veil = s);
            event.registerShader(new net.minecraft.client.renderer.ShaderInstance(event.getResourceProvider(), Bosses.id("earth_shape"), DefaultVertexFormat.POSITION_COLOR), s -> shape = s);
        }
    }

    // ------------------------------------------------------------------ from lists to the graphics card

    private static void takes(int now) {
        long until = System.nanoTime() + spends;
        LocalPlayer who = Minecraft.getInstance().player;
        for (Found f; System.nanoTime() < until && (f = FOUND.poll()) != null; ) {
            if (f.run != run) continue;
            ready = Math.max(ready, Math.hypot(f.x * 16 + 8 - who.getX(), f.z * 16 + 8 - who.getZ()) - 14);
            long key = net.minecraft.world.level.ChunkPos.asLong(f.x, f.z);
            Mesh m = SEEN.get(key);
            if (m == null) SEEN.put(key, m = new Mesh(f.x, f.z, now));
            if (m.dullSum != f.dullSum) m.dull = load(m.dull, f.dull, 0, false);
            if (m.oreSum != f.oreSum) {
                m.ore = load(m.ore, f.ore, 0.03F, false);
                m.halo = load(m.halo, f.ore, -0.14F, true);
            }
            m.dullSum = f.dullSum;
            m.oreSum = f.oreSum;
            m.scent = f.scent;
        }
        LocalPlayer p = who;
        int reach = reach() + 2;
        if (now % 40 == 0) for (Iterator<Mesh> i = SEEN.values().iterator(); i.hasNext(); ) {
            Mesh m = i.next();
            if (Math.abs(m.x - p.chunkPosition().x) <= reach && Math.abs(m.z - p.chunkPosition().z) <= reach) continue;
            m.close();
            i.remove();
        }
    }

    /** The four corners of each side. */
    private static final float[][] CORNERS = {
            {0, 0, 0, 1, 0, 0, 1, 0, 1, 0, 0, 1}, {0, 1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 0},
            {0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0, 0}, {0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1, 1},
            {0, 0, 0, 0, 0, 1, 0, 1, 1, 0, 1, 0}, {1, 0, 0, 1, 1, 0, 1, 1, 1, 1, 0, 1}};

    private static VertexBuffer load(VertexBuffer into, int[] faces, float in, boolean soft) {
        if (faces.length == 0) {
            if (into != null) into.close();
            return null;
        }
        int y0 = where.getMinBuildHeight();
        BUILDER.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < faces.length; i += 2) {
            int at = faces[i], c = faces[i + 1], x = at & 15, z = at >> 4 & 15, y = (at >> 8 & 0xFFFF) + y0;
            float[] k = CORNERS[at >> 24];
            for (int v = 0; v < 12; v += 3) BUILDER.vertex(x + in + k[v] * (1 - 2 * in), y + in + k[v + 1] * (1 - 2 * in), z + in + k[v + 2] * (1 - 2 * in)).color(c >> 16 & 255, c >> 8 & 255, c & 255, soft ? 200 : 255).endVertex();
        }
        if (into == null) into = new VertexBuffer(VertexBuffer.Usage.STATIC);
        into.bind();
        into.upload(BUILDER.end());
        VertexBuffer.unbind();
        return into;
    }

    // ------------------------------------------------------------------ scents

    /** Little squares of the ore's own colour that lift off it and drift, waving, to the wearer's nose. */
    private static void scents(List<Mesh> on, LocalPlayer p, Vec3 eye, PoseStack pose, float partial, float f, double spread) {
        List<double[]> all = new ArrayList<>();
        for (Mesh m : on) for (int i = 0; i < m.scent.length; i += 2) {
            int at = m.scent[i];
            double x = m.x * 16 + (at & 15) + 0.5, y = (at >> 8 & 0xFFFF) + where.getMinBuildHeight() + 0.5, z = m.z * 16 + (at >> 4 & 15) + 0.5, d = Math.sqrt(eye.distanceToSqr(x, y, z));
            if (d < SMELLS && d > 2 && d < spread) all.add(new double[]{x, y, z, m.scent[i + 1], d});
        }
        if (all.isEmpty()) return;
        all.sort(Comparator.comparingDouble(a -> a[4]));
        Minecraft mc = Minecraft.getInstance();
        Vec3 look = p.getViewVector(partial), nose = eye.add(look.scale(0.9)).add(0, -0.35, 0);
        org.joml.Vector3f l = mc.gameRenderer.getMainCamera().getLeftVector(), u = mc.gameRenderer.getMainCamera().getUpVector();
        double time = p.tickCount + partial;
        RenderSystem.disableDepthTest();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f at = pose.last().pose();
        BUILDER.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int n = 0; n < Math.min(SCENTS, all.size()); n++) {
            double[] s = all.get(n);
            Vec3 from = new Vec3(s[0], s[1], s[2]), way = nose.subtract(from), side = new Vec3(-way.z, 0, way.x).normalize();
            int c = (int) s[3], hash = (int) (s[0] * 31 + s[1] * 17 + s[2] * 7);
            int motes = 5 + (int) (s[4] / 4);
            for (int i = 0; i < motes; i++) {
                double t = Mth.frac(time * 0.011 + i / (double) motes + (hash & 63) / 64.0), e = t * t * (3 - 2 * t), sway = Math.sin(t * 9 + hash + time * 0.03) * Math.sin(Math.PI * t) * 0.8;
                Vec3 q = from.add(way.scale(e)).add(side.scale(sway)).add(0, Math.sin(Math.PI * t) * 1.1, 0).subtract(eye);
                double close = q.length();
                float big = (float) (0.075 * (1 - 0.5 * t) * Math.min(1, close / 4)) * (i % 3 == 0 ? 1.5F : 1), a = (float) (Math.min(1, t * 6) * Mth.clamp((close - 0.9) / 1.6, 0, 1)) * f;
                int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, al = (int) (255 * a);
                for (int k = 0; k < 4; k++) {
                    float w = k == 0 || k == 3 ? -big : big, h = k < 2 ? -big : big;
                    BUILDER.vertex(at, (float) q.x + l.x * w + u.x * h, (float) q.y + l.y * w + u.y * h, (float) q.z + l.z * w + u.z * h).color(r, g, b, al).endVertex();
                }
            }
        }
        // drawn with the camera's own turn already in the points' matrix: the view behind it has to be none
        PoseStack view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.setIdentity();
        RenderSystem.applyModelViewMatrix();
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(BUILDER.end());
        view.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
    }
}
