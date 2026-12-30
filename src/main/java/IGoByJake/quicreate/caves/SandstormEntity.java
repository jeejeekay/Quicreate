package IGoByJake.quicreate.caves;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A roaming sand cloud in a hoodoo field. It drives along the maze's corridors from cell to cell, taking a random
 * open way at each junction (never straight back unless it is a dead end), and pays no attention to players. A
 * player who gets within {@code catch_radius} of its middle is blinded and, after {@code blackout_ticks}, thrown
 * out to the ground just past the field's rim. Never saved: storms are made while a player is in a field and
 * vanish when nobody is (see {@link #manage}). Drawn by the client's SandstormRenderer.
 */
public class SandstormEntity extends Entity {

    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(SandstormEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(SandstormEntity.class, EntityDataSerializers.FLOAT);
    /** How strong the storm is: 1 = full, 0 = faded away (see calm). */
    private static final EntityDataAccessor<Float> FADE = SynchedEntityData.defineId(SandstormEntity.class, EntityDataSerializers.FLOAT);
    private static final ResourceLocation MARS = new ResourceLocation("ad_astra", "mars");

    // Server state
    private HoodooSettings set;
    private int cx, cz, salt;
    private double floorY;
    private int ring, cell, prevRing = -1, prevCell = -1;
    private double pr, pa;                                   // where it is, in ideal maze polar coordinates
    private final List<double[]> path = new ArrayList<>();   // polar waypoints {r, angle} still to reach
    private final Map<UUID, Integer> caught = new HashMap<>();
    private boolean calm;                                    // a player is near the pyramid: fade out (set by manage)

    // Client smoothing
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;

    public SandstormEntity(EntityType<? extends SandstormEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Sideways radius of the cloud. */
    public float radius() {
        return entityData.get(RADIUS);
    }

    /** Up-and-down radius of the cloud. */
    public float height() {
        return entityData.get(HEIGHT);
    }

    /** How strong the storm is now: 1 = full, 0 = gone. Particles, fog and catching scale with it. */
    public float fade() {
        return entityData.get(FADE);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(RADIUS, 11F);
        entityData.define(HEIGHT, 11F);
        entityData.define(FADE, 0F);   // new storms fade in
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(radius() + 2, height() + 2, radius() + 2);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 256 * 256;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpSteps = Math.max(1, steps);
    }

    private void start(HoodooField.Center c, HoodooSettings set, int ring, int cell, double floorY) {
        this.set = set;
        this.cx = c.x();
        this.cz = c.z();
        this.salt = c.seedSalt();
        this.floorY = floorY;
        this.ring = ring;
        this.cell = cell;
        double[] p = HoodooField.cellCentre(set, salt, ring, cell);
        pr = p[0];
        pa = p[1];
        double[] w = HoodooField.toWorld(set, salt, pr, pa);
        baseX = cx + w[0];
        baseZ = cz + w[1];
        entityData.set(RADIUS, set.storms().radius());
        entityData.set(HEIGHT, set.storms().height());
        place();
    }

    private double baseX, baseZ;   // where it is (before the side-to-side sway)
    private double velX, velZ;     // how it is moving, eased toward the next waypoint so turns are gradual

    private void place() {
        // Drift from side to side across the way it is heading.
        double sp = Math.sqrt(velX * velX + velZ * velZ);
        double hx = sp > 1e-4 ? velX / sp : 1, hz = sp > 1e-4 ? velZ / sp : 0;
        double sway = set.storms().sway() * Math.sin(tickCount * 0.02 + getId() * 1.3);
        setPos(baseX - hz * sway, floorY + 1.5, baseZ + hx * sway);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0) {
                setPos(getX() + (lerpX - getX()) / lerpSteps, getY() + (lerpY - getY()) / lerpSteps, getZ() + (lerpZ - getZ()) / lerpSteps);
                lerpSteps--;
            }
            particles();
            return;
        }
        if (set == null) {
            discard();
            return;
        }
        // Fade toward 0 while calm (then go), toward 1 otherwise.
        float f = fade(), step = 1F / set.storms().fadeTicks();
        if (calm) {
            f = Math.max(0, f - step);
            if (f <= 0) {
                discard();
                return;
            }
        } else {
            f = Math.min(1, f + step);
        }
        if (f != fade()) entityData.set(FADE, f);
        if (tickCount % 20 == 0) checkLeash((ServerLevel) level());
        move(set.storms().speed());
        if (f >= 0.5F) catchPlayers((ServerLevel) level());   // a fading storm can't carry anyone off
        if (tickCount % 40 == 0 && !anyoneInField((ServerLevel) level())) discard();
    }

    // ---- moving through the maze ---------------------------------------------------------------------------

    /**
     * A steady migration: head for the next waypoint (in world space) at a constant speed, easing the velocity
     * round so it turns gradually instead of snapping, and never dashes or stops.
     */
    private void move(double speed) {
        if (path.isEmpty()) chooseNext();
        if (!path.isEmpty()) {
            double[] t = path.get(0);
            double dx = cx + t[2] - baseX, dz = cz + t[3] - baseZ;
            if (dx * dx + dz * dz < 4) {
                path.remove(0);
                if (path.isEmpty()) chooseNext();
                if (!path.isEmpty()) {
                    t = path.get(0);
                    dx = cx + t[2] - baseX;
                    dz = cz + t[3] - baseZ;
                }
            }
            double d = Math.sqrt(dx * dx + dz * dz) + 1e-6;
            velX += (dx / d * speed - velX) * 0.05;
            velZ += (dz / d * speed - velZ) * 0.05;
        }
        baseX += velX;
        baseZ += velZ;
        double[] m = HoodooField.toMaze(set, salt, baseX - cx, baseZ - cz);
        pr = m[0];
        pa = m[1];
        place();
    }

    /** A waypoint: maze polar position {r, angle} plus its world offset {x, z} from the field centre. */
    private double[] waypoint(double r, double a) {
        double[] w = HoodooField.toWorld(set, salt, r, a);
        return new double[]{r, a, w[0], w[1]};
    }

    /** Add waypoints from the last one in the leg to (r, a), following the ring's curve in steps of ~10 blocks. */
    private void legTo(double r, double a) {
        double[] from = leg.get(leg.size() - 1);
        double da = Mth.wrapDegrees(Math.toDegrees(a - from[1])) * Mth.DEG_TO_RAD, dr = r - from[0];
        double len = Math.sqrt(dr * dr + Math.pow(da * Math.max(r, from[0]), 2));
        int steps = Math.max(1, (int) Math.ceil(len / 10));
        for (int k = 1; k <= steps; k++) leg.add(waypoint(from[0] + dr * k / steps, from[1] + da * k / steps));
    }

    private final List<double[]> leg = new ArrayList<>();   // the waypoints of the move under way, from its start
    private int[] homeTo;                                    // the cell of the player it is heading back to, or null

    private void chooseNext() {
        List<double[]> moves = HoodooField.moves(set, salt, ring, cell);
        if (moves.isEmpty()) return;
        double[] m = null;
        if (homeTo != null) {
            int[] step = firstStepToward(homeTo[0], homeTo[1]);
            if (step != null) {
                for (double[] c : moves) if ((int) c[0] == step[0] && (int) c[1] == step[1]) m = c;
            }
        }
        if (m == null) {
            if (moves.size() > 1) moves.removeIf(c -> (int) c[0] == prevRing && (int) c[1] == prevCell);
            m = pickWandering(moves);
        }
        prevRing = ring;
        prevCell = cell;
        ring = (int) m[0];
        cell = (int) m[1];
        leg.clear();
        leg.add(new double[]{pr, pa, baseX - cx, baseZ - cz});
        double[] centre = HoodooField.cellCentre(set, salt, ring, cell);
        if (!Double.isNaN(m[2])) {
            // Along the corridor to the opening's angle, out through the opening, then on to the next cell.
            legTo(leg.get(0)[0], m[3]);
            legTo(m[2], m[3]);
        }
        legTo(centre[0], centre[1]);
        path.addAll(leg.subList(1, leg.size()));
    }

    private double headX = 1, headZ;   // the direction it has been drifting, turned only a little at each junction

    /**
     * Wandering: at each junction prefer the way that keeps closest to the current heading (so it drifts in long,
     * readable sweeps), lean toward the nearest player (more the farther away they are), with a little chance.
     */
    private double[] pickWandering(List<double[]> moves) {
        ServerPlayer near = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer p : ((ServerLevel) level()).players()) {
            double d = p.distanceToSqr(getX(), p.getY(), getZ());
            if (!p.isSpectator() && d < best) {
                best = d;
                near = p;
            }
        }
        double tx = 0, tz = 0, pull = 0;
        if (near != null) {
            double dx = near.getX() - getX(), dz = near.getZ() - getZ(), d = Math.sqrt(dx * dx + dz * dz) + 1e-3;
            tx = dx / d;
            tz = dz / d;
            pull = Mth.clamp(d / set.storms().leash(), 0.15, 1.2);
        }
        List<SandstormEntity> others = level().getEntitiesOfClass(SandstormEntity.class, getBoundingBox().inflate(radius() * 3), e -> e != this);
        // Only the storm nearest a player is drawn toward them; the others wander, so they don't travel as a pack.
        if (near != null) {
            for (SandstormEntity o : others) if (o.distanceToSqr(near) < distanceToSqr(near)) pull *= 0.2;
        }
        double[] here = {baseX - cx, baseZ - cz}, pick = moves.get(0);
        double top = -Double.MAX_VALUE, px = headX, pz = headZ;
        for (double[] mv : moves) {
            double[] c = HoodooField.cellCentre(set, salt, (int) mv[0], (int) mv[1]);
            double[] w = HoodooField.toWorld(set, salt, c[0], c[1]);
            double dx = w[0] - here[0], dz = w[1] - here[1], d = Math.sqrt(dx * dx + dz * dz) + 1e-3;
            dx /= d;
            dz /= d;
            double score = (dx * headX + dz * headZ) + pull * (dx * tx + dz * tz) + random.nextDouble() * 0.35;
            // Keep away from the other storms, more strongly the closer they are.
            for (SandstormEntity o : others) {
                double ox = o.getX() - getX(), oz = o.getZ() - getZ(), od = Math.sqrt(ox * ox + oz * oz) + 1e-3;
                double push = Mth.clamp(1.5 - od / (radius() * 1.5), 0, 1.5);
                score -= push * (dx * ox / od + dz * oz / od);
            }
            if (score > top) {
                top = score;
                pick = mv;
                px = dx;
                pz = dz;
            }
        }
        // Turn the heading only part of the way toward the way taken.
        headX = headX * 0.5 + px * 0.5;
        headZ = headZ * 0.5 + pz * 0.5;
        double hl = Math.sqrt(headX * headX + headZ * headZ) + 1e-6;
        headX /= hl;
        headZ /= hl;
        return pick;
    }

    /** The first cell to move to on the shortest way through the maze to (toRing, toCell), or null if already there. */
    private int[] firstStepToward(int toRing, int toCell) {
        if (toRing == ring && toCell == cell) return null;
        java.util.Map<Long, Long> from = new HashMap<>();
        java.util.ArrayDeque<int[]> queue = new java.util.ArrayDeque<>();
        long start = key(ring, cell), goal = key(toRing, toCell);
        from.put(start, start);
        queue.add(new int[]{ring, cell});
        while (!queue.isEmpty()) {
            int[] c = queue.poll();
            long k = key(c[0], c[1]);
            if (k == goal) break;
            for (double[] mv : HoodooField.moves(set, salt, c[0], c[1])) {
                long nk = key((int) mv[0], (int) mv[1]);
                if (from.putIfAbsent(nk, k) == null) queue.add(new int[]{(int) mv[0], (int) mv[1]});
            }
        }
        if (!from.containsKey(goal)) return null;
        long k = goal;
        while (from.get(k) != start) k = from.get(k);
        return new int[]{(int) (k >> 20), (int) (k & 0xFFFFF)};
    }

    private static long key(int ring, int cell) {
        return ((long) ring << 20) | cell;
    }

    /**
     * Every second: if no player is within the leash distance, head back toward the nearest player in the field
     * along the maze (turning round at once if they're behind); once one is close again, go back to wandering.
     */
    private void checkLeash(ServerLevel level) {
        ServerPlayer near = null;
        double best = Double.MAX_VALUE, rim = set.layout().radius();
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            double fx = p.getX() - cx, fz = p.getZ() - cz;
            if (fx * fx + fz * fz > rim * rim) continue;
            double d = p.distanceToSqr(getX(), p.getY(), getZ());
            if (d < best) {
                best = d;
                near = p;
            }
        }
        double leash = set.storms().leash();
        if (near != null) {
            final ServerPlayer target = near;
            boolean closer = !level.getEntitiesOfClass(SandstormEntity.class, getBoundingBox().inflate(rim * 2),
                    e -> e != this && e.distanceToSqr(target) < distanceToSqr(target)).isEmpty();
            if (closer) leash *= 2.5;   // another storm is nearer this player: hang back further, on a longer leash
        }
        if (near == null || best < leash * leash * 0.5) {
            homeTo = null;
            return;
        }
        if (best < leash * leash && homeTo == null) return;
        // The player's cell, found by looking their position up in the maze's own (unwarped) layout.
        double fx = near.getX() - cx, fz = near.getZ() - cz;
        double[] w = HoodooField.toMaze(set, salt, fx, fz);
        int rings = HoodooField.mazeRings(set, salt);
        int pRing = Mth.clamp((int) Math.floor((w[0] - set.mazeStart()) / ((set.mazeEnd() - set.mazeStart()) / (double) rings)), 0, rings - 1);
        double ang = w[1] / (Math.PI * 2);
        ang -= Math.floor(ang);
        int pCell = Mth.clamp((int) (ang * HoodooField.mazeCells(set, salt, pRing)), 0, HoodooField.mazeCells(set, salt, pRing) - 1);
        homeTo = new int[]{pRing, pCell};
        int[] step = firstStepToward(pRing, pCell);
        if (step != null && step[0] == prevRing && step[1] == prevCell && !leg.isEmpty() && !path.isEmpty()) {
            // The player is back the way it came: retrace the move under way.
            int done = leg.size() - path.size();
            List<double[]> back = new ArrayList<>(leg.subList(0, Math.max(1, done)));
            java.util.Collections.reverse(back);
            path.clear();
            path.addAll(back);
            leg.clear();
            leg.add(new double[]{pr, pa, baseX - cx, baseZ - cz});
            leg.addAll(back);
            prevRing = ring;
            prevCell = cell;
            ring = step[0];
            cell = step[1];
        }
    }

    // ---- catching players ----------------------------------------------------------------------------------

    private void catchPlayers(ServerLevel level) {
        var st = set.storms();
        double catchSq = st.catchRadius() * st.catchRadius(), rad = radius();
        if (tickCount % 5 == 0) {
            // Mobs that wander into the cloud are swept away (named, tamed or otherwise kept mobs are spared).
            for (var mob : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, getBoundingBox().inflate(st.catchRadius(), height(), st.catchRadius()))) {
                if (mob.isPersistenceRequired() || mob.hasCustomName()) continue;
                double dx = mob.getX() - getX(), dz = mob.getZ() - getZ();
                if (dx * dx + dz * dz < catchSq && Math.abs(mob.getY() - getY()) < height()) mob.discard();
            }
        }
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator() || p.isCreative() || SandstormTrinkets.warded(p)) continue;   // a worn ward: never thrown out
            double dx = p.getX() - getX(), dz = p.getZ() - getZ(), flat = dx * dx + dz * dz;
            double dy = (p.getEyeY() - getY()) / height();
            boolean inCloud = flat / (rad * rad) + dy * dy < 1;
            Integer since = caught.get(p.getUUID());
            if (since == null) {
                if (!inCloud || flat > catchSq) continue;
                caught.put(p.getUUID(), tickCount);
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, st.blackoutTicks() + 40, 0, false, false));
                level.playSound(null, p.blockPosition(), SoundEvents.SAND_BREAK, SoundSource.AMBIENT, 1.0F, 0.5F);
            } else if (tickCount - since >= st.blackoutTicks()) {
                caught.remove(p.getUUID());
                throwOut(level, p);
            }
        }
        caught.keySet().removeIf(id -> level.getPlayerByUUID(id) == null);
    }

    private void throwOut(ServerLevel level, ServerPlayer p) {
        double ang = Math.atan2(p.getZ() - cz, p.getX() - cx);
        double r = set.layout().radius() + 6;
        int x = Mth.floor(cx + Math.cos(ang) * r), z = Mth.floor(cz + Math.sin(ang) * r);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        p.teleportTo(level, x + 0.5, y, z + 0.5, p.getYRot(), p.getXRot());
        p.resetFallDistance();
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
        level.playSound(null, new BlockPos(x, y, z), SoundEvents.SAND_BREAK, SoundSource.AMBIENT, 1.0F, 0.7F);
    }

    private boolean anyoneInField(ServerLevel level) {
        double reach = set.layout().radius() + 48;
        for (ServerPlayer p : level.players()) {
            double dx = p.getX() - cx, dz = p.getZ() - cz;
            if (dx * dx + dz * dz < reach * reach) return true;
        }
        return false;
    }

    // ---- client particles ----------------------------------------------------------------------------------

    private static BlockState marsSand;
    /** How high the dark column in the middle stands, in heights of the cloud. */
    private static final double TALL = 1.55;
    /** Set by the client: how far one sees in the sand just now. */
    public static float sight = 1000;

    private static boolean near(double x, double y, double z, double by) {
        return x * x + y * y + z * z < by * by;
    }

    /** A random point on (shell 1) or inside the cloud's egg shape, as {x, y, z, unit dx, unit dz}. */
    private double[] pointIn(double shell, double minUp) {
        double th = random.nextDouble() * Math.PI * 2, up = minUp + random.nextDouble() * (1 - minUp);
        double side = Math.sqrt(Math.max(0, 1 - up * up)), ux = side * Math.cos(th), uz = side * Math.sin(th);
        return new double[]{getX() + ux * radius() * shell, getY() + up * height() * shell, getZ() + uz * radius() * shell, Math.cos(th), Math.sin(th)};
    }

    /**
     * Particles only, vanilla style. Big slow puffs make the body (they're "forced" particles, so they show from
     * far off like campfire smoke); extra puffs, wind streaks and drifting grains are spawned around the player
     * when they're near or inside, where the detail is seen. Everything circles the storm's middle.
     */
    private void particles() {
        var player = level().getNearestPlayer(this, radius() + 160);
        if (player == null) return;
        if (marsSand == null) {
            var b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("ad_astra", "mars_sand"));
            marsSand = (b == null ? Blocks.RED_SAND : b).defaultBlockState();
        }
        float fade = fade();
        if (fade <= 0) return;
        if (seesCore.getAsBoolean() && random.nextFloat() < fade) coreFlames();   // only for whoever wears the enchanted necklace
        double ground = getY() - 2;
        // The body: puffs packed toward the middle so its shape reads clearly, thinning out to the edge,
        // plus small flecks of grit through all of it.
        // Its middle is a dark column that stands higher than the walls and widens upward: that is what one sees coming.
        // Whatever lies behind what one can see from inside a storm is not made at all, and the small grit only where it can be told apart.
        double ox = player.getX(), oy = player.getEyeY(), oz = player.getZ(), sees = sight + 10;
        for (int i = 0; i < 12; i++) {
            if (random.nextFloat() > fade) continue;
            double up = Math.pow(random.nextDouble(), 1.3), a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * (10 + 16 * up);
            double x = getX() + Math.cos(a) * r, y = ground + 1 + up * height() * TALL, z = getZ() + Math.sin(a) * r;
            if (near(x - ox, y - oy, z - oz, sees)) whirl(CaveContent.SAND_BILLOW.get(), x, y, z, 0.5);
        }
        for (int i = 0; i < 16; i++) {
            if (random.nextFloat() > fade) continue;
            double[] p = pointIn(0.6 * Math.pow(random.nextDouble(), 1.5), -0.05);  // puffs stay in the core
            if (p[1] < ground || !near(p[0] - ox, p[1] - oy, p[2] - oz, sees)) continue;
            puff(p[0], p[1], p[2], 0.35);
        }
        for (int i = 0; i < 40; i++) {
            if (random.nextFloat() > fade) continue;
            double[] p = pointIn(Math.pow(random.nextDouble(), 1.1), -0.05);         // grit fills the whole cloud
            if (p[1] < ground || !near(p[0] - ox, p[1] - oy, p[2] - oz, Math.min(sees, 90))) continue;
            double dx = p[0] - getX(), dz = p[2] - getZ(), d = Math.sqrt(dx * dx + dz * dz) + 1e-3;
            level().addParticle(CaveContent.SAND_GRIT.get(), p[0], p[1], p[2], -dz / d * 0.7, 0.01, dx / d * 0.7);
        }
        // Near or inside: more puffs, wind streaks and grains around the player.
        double px = player.getX(), py = player.getEyeY(), pz = player.getZ();
        double nx = (px - getX()) / radius(), ny = (py - getY()) / height(), nz = (pz - getZ()) / radius();
        double inside = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (inside > 1.3) return;
        // The closer to the middle, the more of them, the closer round one, and the more of them large.
        double core = Mth.clamp(1 - inside / 0.42, 0, 1), wide = Mth.lerp(Math.min(1, core * 1.4), 48, 15);
        for (int i = 0, n = (int) (16 + 44 * core); i < n; i++) {
            if (random.nextFloat() > fade) continue;
            double x = px + (random.nextDouble() - 0.5) * wide, y = py + (random.nextDouble() - 0.3) * wide / 3, z = pz + (random.nextDouble() - 0.5) * wide;
            double ex = (x - getX()) / radius(), ey = (y - getY()) / height(), ez = (z - getZ()) / radius();
            if (ex * ex + ey * ey + ez * ez > 1 || y < ground) continue;
            int kind = i % 6;
            if (kind == 0 || kind < 5 && random.nextFloat() < core * 0.6) {
                puff(x, y, z, 0.4);
            } else if (kind == 5) {
                level().addParticle(CaveContent.SAND_GRIT.get(), x, y, z, -(z - getZ()) * 0.01, 0.01, (x - getX()) * 0.01);
            } else {
                double dx = x - getX(), dz = z - getZ(), d = Math.sqrt(dx * dx + dz * dz) + 1e-3;
                level().addParticle(CaveContent.SAND_GUST.get(), x, y, z, -dz / d * 1.4, 0.02, dx / d * 1.4);
            }
        }
        // Sand kicked up along the floor near the player.
        for (int i = 0; i < 4; i++) {
            if (random.nextFloat() > fade) continue;
            double x = px + (random.nextDouble() - 0.5) * 24, z = pz + (random.nextDouble() - 0.5) * 24;
            level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, marsSand), x, ground + 0.5, z, 0, 0.2, 0);
        }
    }

    /** Set by the client: whether the local player wears the enchanted necklace (and so sees the burning core). */
    public static java.util.function.BooleanSupplier seesCore = () -> false;

    /** The burning core: three arms of blue flame spiralling round the middle, carried along with the storm. */
    private void coreFlames() {
        double mx = getX() - xo, mz = getZ() - zo;
        for (int i = 0; i < 15; i++) {
            int arm = i % 3;
            double t = random.nextDouble();
            double a = tickCount * 0.3 + arm * Math.PI * 2 / 3 + t * 2.5;
            double rad = 1.2 + t * 5;
            double x = getX() + Math.cos(a) * rad, z = getZ() + Math.sin(a) * rad, y = getY() - 1 + t * 5;
            double spin = 0.35;
            level().addParticle(CaveContent.SAND_CORE_FLAME.get(), x, y, z,
                    -Math.sin(a) * spin + mx, 0.03, Math.cos(a) * spin + mz);
        }
    }

    private void puff(double x, double y, double z, double speed) {
        whirl(CaveContent.SAND_PUFF.get(), x, y, z, speed);
    }

    private void whirl(net.minecraft.core.particles.SimpleParticleType kind, double x, double y, double z, double speed) {
        double dx = x - getX(), dz = z - getZ(), d = Math.sqrt(dx * dx + dz * dz) + 1e-3;
        // Mostly sideways round the middle, with a little outward push so the edge billows.
        double s = speed * (0.6 + 0.8 * random.nextDouble());
        level().addParticle(kind, x, y, z, (-dz / d + dx / d * 0.25) * s, 0.005, (dx / d + dz / d * 0.25) * s);
    }

    // ---- making and clearing storms ------------------------------------------------------------------------

    private static final Map<Long, List<SandstormEntity>> LIVE = new HashMap<>();

    private static long fieldKey(int x, int z) {
        return ((long) x << 32) ^ (z & 0xFFFFFFFFL);
    }

    /**
     * Bottled: the storm bursts into a cloud of sand and is gone, and its field is a storm short for
     * respawn_ticks (saved with the world).
     */
    public void bottle() {
        if (!(level() instanceof ServerLevel level) || set == null) return;
        SandstormData.get(level).bottled(fieldKey(cx, cz), level.getGameTime() + set.storms().respawnTicks());
        dissipate(level);
    }

    /** The storm bursts into a cloud of sand and is gone (no respawn delay of its own). */
    private void dissipate(ServerLevel level) {
        level.sendParticles(CaveContent.SAND_PUFF.get(), getX(), getY() + 3, getZ(), 80, 6, 4, 6, 0.4);
        level.sendParticles(CaveContent.SAND_GRIT.get(), getX(), getY() + 3, getZ(), 160, 10, 5, 10, 0.6);
        level.playSound(null, blockPosition(), SoundEvents.SAND_BREAK, SoundSource.AMBIENT, 2.0F, 0.4F);
        discard();
    }

    public static void clearAll() {
        LIVE.clear();
    }

    /**
     * Every 2 seconds on Mars: make sure each field with a player in it has its storms. While anyone is within
     * storms.calm_radius of a field's centre (around the Cursed Pyramid) its storms fade away and none come; once
     * everyone has left, new storms fade in, spawning at least 48 blocks from any player.
     */
    public static void manage(ServerLevel level) {
        if (level.getGameTime() % 40 != 0 || !level.dimension().location().equals(MARS) || level.players().isEmpty()) return;
        HoodooSettings set = HoodooField.settings(level.registryAccess());
        if (set.storms().count() <= 0) return;
        double rim = set.layout().radius(), plaza = set.storms().calmRadius();
        java.util.Set<Long> calm = new java.util.HashSet<>();
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            for (HoodooField.Center c : HoodooField.near(level, level, p.chunkPosition(), 0)) {
                double dx = p.getX() - c.x(), dz = p.getZ() - c.z();
                if (dx * dx + dz * dz <= plaza * plaza) calm.add(fieldKey(c.x(), c.z()));
            }
        }
        for (var en : LIVE.entrySet()) {
            boolean still = calm.contains(en.getKey());
            for (SandstormEntity e : en.getValue()) e.calm = still;
        }
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            for (HoodooField.Center c : HoodooField.near(level, level, p.chunkPosition(), 0)) {
                double dx = p.getX() - c.x(), dz = p.getZ() - c.z();
                if (dx * dx + dz * dz > rim * rim) continue;
                long key = fieldKey(c.x(), c.z());
                if (calm.contains(key)) continue;
                List<SandstormEntity> list = LIVE.computeIfAbsent(key, k -> new ArrayList<>());
                list.removeIf(e -> e.isRemoved() || e.level() != level);
                // Storms that were bottled stay away until their respawn time (kept in the world's save data).
                int want = set.storms().count() - SandstormData.get(level).away(key, level.getGameTime());
                for (int tries = 0; list.size() < want && tries < 3; tries++) {
                    SandstormEntity e = spawn(level, c, set);
                    if (e != null) list.add(e);
                }
            }
        }
    }

    private static SandstormEntity spawn(ServerLevel level, HoodooField.Center c, HoodooSettings set) {
        var rnd = level.getRandom();
        int rings = HoodooField.mazeRings(set, c.seedSalt());
        for (int tries = 0; tries < 12; tries++) {
            int ring = rnd.nextInt(rings), cell = rnd.nextInt(HoodooField.mazeCells(set, c.seedSalt(), ring));
            double[] p = HoodooField.cellCentre(set, c.seedSalt(), ring, cell);
            double[] off = HoodooField.toWorld(set, c.seedSalt(), p[0], p[1]);
            double x = c.x() + off[0], z = c.z() + off[1];
            BlockPos at = BlockPos.containing(x, level.getSeaLevel(), z);
            if (!level.hasChunkAt(at)) continue;
            boolean clear = true;
            for (ServerPlayer pl : level.players()) {
                double dx = pl.getX() - x, dz = pl.getZ() - z;
                if (dx * dx + dz * dz < 48 * 48) {
                    clear = false;
                    break;
                }
            }
            if (!clear) continue;
            int floor = HoodooField.plazaHeight(level.getChunkSource().getGenerator(), level, level.getChunkSource().randomState(), c.x(), c.z())
                    - set.layout().floorDrop() + 1;
            SandstormEntity e = CaveContent.SANDSTORM.get().create(level);
            if (e == null) return null;
            e.start(c, set, ring, cell, floor);
            level.addFreshEntity(e);
            return e;
        }
        return null;
    }
}
