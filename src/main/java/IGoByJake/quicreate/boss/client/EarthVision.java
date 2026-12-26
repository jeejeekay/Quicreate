package IGoByJake.quicreate.boss.client;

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
 * The Star Nose: sneak, and see through the ground the way a mole smells it. Rock turns to a dim blue, every kind of ore glows in
 * a colour of its own (see {@link OreScent}) and gives off a scent that drifts to your nose, and whatever is neither rock nor ore
 * stands in it as a dull, black shape: that is somebody's building.
 * <p>
 * One thread looks through the chunks that are loaded, the nearest first, and makes lists of faces out of them; another keeps
 * looking at the few round the wearer, and at what has only just come into reach, so that whatever is dug up or built there is
 * gone or there a moment later. The game's own thread puts the lists on the graphics card, a few a frame, and leaves alone what
 * has not changed. What is seen spreads outward from the wearer. Nothing here is asked of the server.
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID, value = Dist.CLIENT)
public final class EarthVision {
    /** What is only ground, and so is not shown. */
    private static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, Bosses.id("earth_vision_ground"));
    /** How far it reaches at most, in chunks; otherwise as far as the wearer's render distance. */
    private static final int MOST = 16;
    /** Blocks a tick at which it spreads; ticks after which everything is looked at again; the most faces a chunk may have, of either sort. */
    private static final double SPREAD = 3.2;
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
    private static int since, looked = -1, opened, unused;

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
        return "shown " + shown + ", look " + run + " at " + looked + ": " + columns + " columns looked at, " + missing + " not there; " + SEEN.size() + " held, " + faces + " with ores, " + scents + " scents, " + FOUND.size() + " waiting";
    }

    @SubscribeEvent
    public static void tags(TagsUpdatedEvent event) {
        WHAT.clear();
        OreScent.forget();
    }

    // ------------------------------------------------------------------ when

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
        boolean on = p.isShiftKeyDown() && p.isAlive() && !p.isSpectator() && Trinkets.wears(p, Bosses.STAR_NOSE);
        if (on && ++since < 4) on = false;                         // not at every tap of the key
        else if (!p.isShiftKeyDown()) since = 0;
        shown = Mth.clamp(shown + (on ? 0.09F : -0.16F), 0, 1);
        if (!on) {
            if (looked >= 0) run++;
            looked = -1;
            if (shown <= 0) opened = 0;
            if (shown <= 0 && !SEEN.isEmpty() && ++unused > 400) forget();
            return;
        }
        unused = 0;
        opened++;
        int now = run, reach = Math.min(MOST, mc.options.getEffectiveRenderDistance());
        BlockPos at = BlockPos.containing(p.getEyePosition());
        ClientLevel level = mc.level;
        if (looked < 0 || ++looked >= AGAIN && !far) {
            looked = 0;
            far = true;
            EYE.execute(() -> {
                try {
                    look(now, level, at, reach, null);
                } finally {
                    far = false;
                }
            });
        } else if (looked % OFTEN == 0 && BUSY.compareAndSet(false, true)) {
            java.util.Set<Long> had = new java.util.HashSet<>(SEEN.keySet());
            NOSE.execute(() -> {
                try {
                    look(now, level, at, reach, had);
                } finally {
                    BUSY.set(false);
                }
            });
        }
    }

    /** The great look round is still under way. */
    private static volatile boolean far;

    private static void forget() {
        run++;
        FOUND.clear();
        SEEN.values().forEach(Mesh::close);
        SEEN.clear();
        shown = shownO = 0;
        looked = -1;
        opened = 0;
        unused = 0;
    }

    // ------------------------------------------------------------------ looking, on a thread of its own

    /** @param had null: everything. Otherwise only what is close by, and what is not among these */
    private static void look(int now, ClientLevel level, BlockPos at, int reach, @javax.annotation.Nullable java.util.Set<Long> had) {
        int cx = at.getX() >> 4, cz = at.getZ() >> 4;
        List<int[]> all = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) for (int z = -reach; z <= reach; z++) if (x * x + z * z <= (reach + 0.5) * (reach + 0.5)) all.add(new int[]{cx + x, cz + z, x * x + z * z});
        all.sort(Comparator.comparingInt(a -> a[2]));
        if (had == null) columns = missing = 0;
        int fresh = 0;
        int[] what = new int[256 * (level.getMaxBuildHeight() - level.getMinBuildHeight())];
        for (int[] c : all) {
            if (run != now) return;
            if (had != null && c[2] > CLOSE && (fresh >= NEW || had.contains(net.minecraft.world.level.ChunkPos.asLong(c[0], c[1])))) continue;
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

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || shown <= 0 && shownO <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level != where) return;
        float partial = event.getPartialTick(), f = Mth.lerp(partial, shownO, shown);
        f = f * f * (3 - 2 * f);
        takes(p.tickCount);
        Vec3 eye = event.getCamera().getPosition();
        PoseStack pose = new PoseStack();                          // the one that comes with this event is the lens, not the way the camera is turned
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(event.getCamera().getXRot()));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(event.getCamera().getYRot() + 180));
        // the lens from the event: whoever puts a picture of his own over the world last (a hologram of the Notor in the caves does) leaves a flat one behind
        Matrix4f projection = event.getProjectionMatrix(), was = RenderSystem.getProjectionMatrix();
        VertexSorting sorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        veil(f);
        RenderSystem.depthMask(true);
        RenderSystem.clear(256, Minecraft.ON_OSX);                 // nothing of the real world is in the way from here on; the hand clears it again by itself
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(515);
        RenderSystem.enableCull();
        double spread = (opened + partial) * SPREAD;
        List<Mesh> on = new ArrayList<>();
        for (Mesh m : SEEN.values()) {
            AABB box = new AABB(m.x * 16, mc.level.getMinBuildHeight(), m.z * 16, m.x * 16 + 16, mc.level.getMaxBuildHeight(), m.z * 16 + 16);
            if (event.getFrustum().isVisible(box)) on.add(m);
        }
        for (Mesh m : on) mesh(m, m.dull, eye, pose, projection, f * grown(m, p, partial, spread) * 0.94F);
        RenderSystem.clear(256, Minecraft.ON_OSX);                 // and ores shine through buildings
        for (Mesh m : on) mesh(m, m.ore, eye, pose, projection, f * grown(m, p, partial, spread));
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        float pulse = 0.3F + 0.08F * Mth.sin((p.tickCount + partial) * 0.12F);
        for (Mesh m : on) mesh(m, m.halo, eye, pose, projection, f * grown(m, p, partial, spread) * pulse);
        RenderSystem.disableCull();
        scents(on, p, eye, pose, partial, f, spread);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.setProjectionMatrix(was, sorting);
    }

    /** A column comes up as the wave reaches it, or as soon as it has been looked at. */
    private static float grown(Mesh m, LocalPlayer p, float partial, double spread) {
        double far = Math.hypot(m.x * 16 + 8 - p.getX(), m.z * 16 + 8 - p.getZ());
        return (float) Mth.clamp(Math.min((spread - far) / 20, (p.tickCount + partial - m.born) / 6), 0, 1);
    }

    private static void mesh(Mesh m, VertexBuffer b, Vec3 eye, PoseStack pose, Matrix4f projection, float alpha) {
        if (b == null || alpha <= 0.01F) return;
        pose.pushPose();
        pose.translate(m.x * 16 - eye.x, -eye.y, m.z * 16 - eye.z);
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        b.bind();
        b.drawWithShader(pose.last().pose(), projection, GameRenderer.getPositionColorShader());
        VertexBuffer.unbind();
        pose.popPose();
    }

    /** Blue over all of the world: rock is still there, but far away and cold. */
    private static void veil(float f) {
        Matrix4f was = RenderSystem.getProjectionMatrix();
        VertexSorting sorting = RenderSystem.getVertexSorting();
        RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
        PoseStack view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BUILDER.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int a = (int) (222 * f);
        BUILDER.vertex(-1, -1, 0).color(8, 30, 74, a).endVertex();
        BUILDER.vertex(1, -1, 0).color(8, 30, 74, a).endVertex();
        BUILDER.vertex(1, 1, 0).color(16, 58, 118, a).endVertex();
        BUILDER.vertex(-1, 1, 0).color(16, 58, 118, a).endVertex();
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(BUILDER.end());
        view.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(was, sorting);
        RenderSystem.enableDepthTest();
    }

    // ------------------------------------------------------------------ from lists to the graphics card

    private static void takes(int now) {
        long until = System.nanoTime() + 3_000_000L;
        for (Found f; System.nanoTime() < until && (f = FOUND.poll()) != null; ) {
            if (f.run != run) continue;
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
        LocalPlayer p = Minecraft.getInstance().player;
        int reach = Math.min(MOST, Minecraft.getInstance().options.getEffectiveRenderDistance()) + 2;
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
