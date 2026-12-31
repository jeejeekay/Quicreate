package IGoByJake.quicreate.boss.fossil;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.block.BoneGateBlock;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.core.BeastBoss;
import IGoByJake.quicreate.boss.core.BossMove;
import IGoByJake.quicreate.boss.core.BossPart;
import IGoByJake.quicreate.boss.core.BossPhase;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.core.Quarry;
import IGoByJake.quicreate.boss.entity.Mote;
import IGoByJake.quicreate.boss.world.BoneyardPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The Captive Fossil: the last of a herd of great horned beasts, held together by a string of amber in its gullet.
 * <p>
 * While it has its face arrows glance off it and blows do little. The way in is its open mouth: strike the amber and it chokes,
 * bolts blind and breaks its face on the first wall it meets. Two walls, and the face comes off. Then it is bare bone,
 * quicker and angrier: it gallops round and round the wall while the middle of the hall comes up in spikes, so the only
 * place left is in front of it. The amber hangs out in the open there; hit it as it comes and it goes down.
 * The body is {@link Gait}, the poses {@link FossilPoses}, the moves {@link FossilMoves}.
 */
public class FossilBoss extends BeastBoss {
    private static final EntityDataAccessor<Integer> CRACKS = SynchedEntityData.defineId(FossilBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FACE = SynchedEntityData.defineId(FossilBoss.class, EntityDataSerializers.BOOLEAN);
    public static final double ARENA = 20.6;
    public static final int WALLS = 2;
    /** Share of its health that each wall costs it, and what is left when the face has gone. */
    private static final float WALL_COST = 0.14F, BARE = 0.7F;

    private static final int AMBER = 4;

    /** Whom it has just thrown into the air. */
    @Nullable
    LivingEntity tossed;
    FossilMoves moves;

    public FossilBoss(EntityType<? extends FossilBoss> type, Level level) {
        super(type, level, Gait.Build.TRICERATOPS);
        gait.stride = Gait.Stride.HOOVES;                          // walk, trot and gallop, each growing out of the last
        setMaxUpStep(1.6F);
        xpReward = 500;
        barColour(net.minecraft.world.BossEvent.BossBarColor.YELLOW);
    }

    public static AttributeSupplier.Builder attributes() {
        return PhasedBoss.attributes().add(Attributes.MAX_HEALTH, 460).add(Attributes.ARMOR, 6);
    }

    /** Leaves it here, a heap of bones. */
    public static FossilBoss lay(ServerLevelAccessor level, BlockPos home) {
        FossilBoss boss = Bosses.CAPTIVE_FOSSIL.get().create(level.getLevel());
        boss.home = home.immutable();
        boss.moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0, 0);
        boss.face(0);
        level.addFreshEntity(boss);
        return boss;
    }

    // ------------------------------------------------------------------ what it is made of

    @Override
    protected BossPart[] createParts() {
        return new BossPart[]{new BossPart(this, 1.7F, 1.6F), new BossPart(this, 2.6F, 2.4F), new BossPart(this, 2.6F, 2.6F), new BossPart(this, 2.6F, 2.6F), new BossPart(this, 1.6F, 1.6F)};
    }

    @Override
    protected void placeParts(BossPart[] parts, Gait.Frame f) {
        parts[0].middle(f.head.add(f.headWay.scale(1.1)));
        parts[1].middle(f.head.add(f.headWay.scale(hasFace() ? 0.9 : 0.1)).add(f.headUp.scale(hasFace() ? 1.1 : 0.2)));
        parts[2].middle(f.chest.add(0, -0.7, 0));
        parts[3].middle(f.hips.add(0, -0.8, 0));
        parts[AMBER].middle(gapes() || !hasFace() && !asleep() ? throat() : f.chest.add(0, -0.7, 0));      // a box of its own, bigger than it looks
    }

    @Override
    protected List<BossPhase<?>> createPhases() {
        moves = new FossilMoves(this);
        return List.of(new Act("face", -1), new Act("gallop", 0.35), new Act("forlorn", -1));
    }

    @Override
    @Nullable
    protected BossMove<?> makesRoom() {
        return asleep() ? null : moves.shrug;
    }

    @Override
    protected BossMove<?> punishes() {
        return hasFace() ? moves.bellow : moves.gore;
    }

    @Override
    protected List<BossMove<?>> createScripted() {
        return moves.all();
    }

    private final class Act extends BossPhase<FossilBoss> {
        private final double until;

        Act(String id, double until) {
            super(FossilBoss.this, id);
            this.until = until;
        }

        @Override
        public double until() {
            return until;
        }

        @Override
        public void enter() {
            if (asleep() || id.equals("face")) return;
            if (hasFace()) loseFace();
            if (getHealth() > getMaxHealth() * BARE) setHealth(getMaxHealth() * BARE);
            startMove(id.equals("forlorn") ? moves.dive : moves.gallop);
        }

        @Override
        public BossMove<?> choose() {
            return asleep() ? null : moves.next();
        }

        /** Never stands about: goes round its prey, slow and heavy with its face on, at a trot without it. */
        @Override
        public void idle() {
            LivingEntity e = nearest();
            if (asleep() || dying() || e == null) return;
            prowl(e.position(), hasFace() ? 8 : 9.5, hasFace() ? 0.17 : 0.34, hasFace() ? 3.8 : 5);
        }
    }

    // ------------------------------------------------------------------ what the base asks

    @Override
    protected double arena() {
        return ARENA;
    }

    @Override
    protected double wakesAt() {
        return 9;
    }

    @Override
    protected BossMove<?> waking() {
        return moves.wake;
    }

    @Override
    protected void pose(String move, int stage, double t, double n) {
        FossilPoses.cue(gait, move, stage, t, n, hasFace() ? 0 : 1, asleep(), side(), tickCount);
        if (level().isClientSide && move.equals("wake")) IGoByJake.quicreate.boss.client.Fanfare.wakes(this, IGoByJake.quicreate.boss.client.Looks.SPINE, stage, t, 3, () -> gait.now.head);
    }

    /** What it was goes for the dead. */
    @Override
    public net.minecraft.world.entity.MobType getMobType() {
        return net.minecraft.world.entity.MobType.UNDEAD;
    }

    /** It goes round what stands in its way, unless it cannot see. */
    @Override
    protected double girth() {
        return doing("rampage") || doing("tumble") || doing("dive") ? 0 : 2.4;
    }

    @Override
    protected SoundEvent footfall() {
        return SoundEvents.RAVAGER_STEP;
    }

    @Override
    protected int turnWeight() {
        return hasFace() ? 8 : 6;
    }

    @Override
    protected void roused() {
        gate(false);
    }

    /** Looked after once, before anybody wakes it: a sinkhole used to be able to go right through its hall. */
    private boolean mended;

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (mended || !asleep() || tickCount < 40 || tickCount % 20 != 0 || home == null || !(level() instanceof net.minecraft.server.level.ServerLevel l)) return;
        int out = IGoByJake.quicreate.boss.world.Arenas.BONEYARD.out;
        for (int x = home.getX() - out >> 4; x <= home.getX() + out >> 4; x++) for (int z = home.getZ() - out >> 4; z <= home.getZ() + out >> 4; z++) if (l.getChunkSource().getChunkNow(x, z) == null) return;
        mended = true;
        IGoByJake.quicreate.boss.world.Arenas.BONEYARD.mends(l, home);
        if (Math.abs(getY() - home.getY()) > 2) moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, getYRot(), 0);      // it had gone down it
    }

    @Override
    protected void settled() {
        gate(true);
        entityData.set(CRACKS, 0);
        entityData.set(FACE, true);
        tossed = null;
    }

    /** Bones are where they are; the gates have to be found. */
    private void gate(boolean open) {
        BlockPos c = BlockPos.containing(middle());
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-32, -2, -32), c.offset(32, 6, 32))) {
            BlockState s = level().getBlockState(p);
            if (s.is(Bosses.BONE_GATE.get()) && s.getValue(BoneGateBlock.OPEN) != open) level().setBlockAndUpdate(p, s.setValue(BoneGateBlock.OPEN, open));
        }
        say(open ? SoundEvents.CHAIN_BREAK : SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 3F, 0.5F);
    }

    // ------------------------------------------------------------------ state

    public boolean hasFace() {
        return entityData.get(FACE);
    }

    public int cracks() {
        return entityData.get(CRACKS);
    }

    /** How far apart its bones are, for drawing and for what can touch it. */
    public double loose(float partial) {
        BossMove<?> m = move();
        int n = m == null ? 1 : Math.max(1, m.length(stage()));
        return FossilPoses.loose(m == null ? "" : m.id, stage().ordinal(), Mth.clamp((stageTicks() + partial) / n, 0, 1), asleep());
    }

    public Vec3 throat() {
        return FossilBones.throat(gait.now, hasFace(), tickCount);
    }

    /** Its mouth is wide open and the amber shows. */
    public boolean gapes() {
        if (!hasFace() || asleep() || gait.now.jaw < 0.5) return false;
        return doing("bite") && stage() != BossMove.Stage.RECOVER || doing("bellow") || doing("catch") || doing("breath") && stage() == BossMove.Stage.WINDUP;
    }

    /** It is down: blows from any side count. */
    public boolean open() {
        return doing("crash") && stage() != BossMove.Stage.WINDUP || doing("tumble") || doing("dive") && loose(0) > 0.6;
    }

    @Override
    @Nullable
    public Vec3 dizzy() {
        return (doing("crash") || doing("tumble")) && stage() == BossMove.Stage.ACTIVE && gait.ready() ? gait.now.head.add(0, hasFace() ? 2.1 : 1.3, 0) : null;
    }

    // ------------------------------------------------------------------ walls

    /** Something solid right in front of its face, at the height of its shoulders? Where, if so. */
    @Nullable
    Vec3 wallAhead(double reach) {
        for (double d = 1.6; d <= reach; d += 0.5) for (int side = -1; side <= 1; side++) {
            Vec3 p = gait.now.chest.add(forward().scale(1.2 + d)).add(new Vec3(forward().z, 0, -forward().x).scale(side * 0.9));
            p = new Vec3(p.x, getY() + 1.5, p.z);
            BlockPos at = BlockPos.containing(p);
            if (!level().getBlockState(at).getCollisionShape(level(), at).isEmpty()) return p;
        }
        return null;
    }

    /** Goes face first through whatever this is: a hole in a wall, with old bones showing in the back of it; of a pillar nothing is left. */
    public void breach(Vec3 at) {
        int floor = Mth.floor(middle().y);
        BlockPos c = BlockPos.containing(at.add(forward().scale(1.2)));
        Vec3 pillar = null;
        for (int[] p : BoneyardPlan.PILLARS) {
            Vec3 q = middle().add(p[0], 0, p[1]);
            if (q.subtract(at).horizontalDistance() < 4.5) pillar = q;
        }
        ParticleOptions chips = new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(BlockPos.containing(at)).isAir() ? Blocks.BONE_BLOCK.defaultBlockState() : level().getBlockState(BlockPos.containing(at)));
        if (pillar != null) {
            BlockPos q = BlockPos.containing(pillar);
            for (BlockPos p : BlockPos.betweenClosed(q.offset(-3, 0, -3), q.offset(3, 16, 3))) {
                if (p.getY() < floor || Math.hypot(p.getX() - q.getX(), p.getZ() - q.getZ()) > 3.2 || !level().getBlockState(p).is(Bosses.FOSSIL_BREAKS)) continue;
                if (random.nextInt(4) == 0) burst(chips, Vec3.atCenterOf(p), 4, 0.4, 0.1);
                mess.set(level(), p.immutable(), Blocks.AIR.defaultBlockState());
            }
        } else for (BlockPos p : BlockPos.betweenClosed(c.offset(-5, -2, -5), c.offset(5, 5, 5))) {
            BlockState s = level().getBlockState(p);
            if (p.getY() < floor || !s.is(Bosses.FOSSIL_BREAKS)) continue;
            double d = Math.sqrt(p.distSqr(c)), r = 3.3;
            if (d < r) mess.set(level(), p.immutable(), Blocks.AIR.defaultBlockState());
            else if (d < r + 1 && random.nextInt(3) == 0) mess.set(level(), p.immutable(), Blocks.BONE_BLOCK.defaultBlockState());
        }
        burst(chips, at, 220, 1.7, 0.4);
        burst(new Mote(0xB8A07A, 2.6F, 22), at, 30, 1.3, 0.1);
        say(SoundEvents.GENERIC_EXPLODE, 3F, 0.55F);
        say(SoundEvents.DEEPSLATE_BREAK, 4F, 0.5F);
        shake(true);
    }

    /** One more wall. */
    void crack() {
        entityData.set(CRACKS, Math.min(WALLS, cracks() + 1));
        take(Math.max(0, getHealth() - getMaxHealth() * (1 - WALL_COST * cracks())), nearest());
        say(SoundEvents.BONE_BLOCK_BREAK, 4F, 0.4F);
        say(SoundEvents.SHIELD_BREAK, 3F, 0.5F);
        burst(ParticleTypes.CRIT, gait.now.head.add(gait.now.headWay), 60, 1.1, 0.5);
        darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), gait.now.head, 26, 0.9, 0.7);
    }

    /** The face comes off in five pieces. They come down round the room, and break. */
    void loseFace() {
        entityData.set(FACE, false);
        entityData.set(CRACKS, WALLS);
        Vec3 from = gait.ready() ? gait.now.head.add(0, 0.6, 0) : position().add(0, 3, 0);
        double turn = random.nextDouble() * 360;
        for (int i = 0; i < FacePiece.KINDS; i++) {
            Vec3 to = middle().add(Gait.forward(turn + i * 72 + random.nextInt(24)).scale(9 + random.nextInt(4)));
            FacePiece.fly(this, i, from, to);
        }
        burst(bone(), from, 260, 1.6, 0.5);
        darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), from, 60, 1.4, 0.8);
        say(SoundEvents.SHIELD_BREAK, 4F, 0.4F);
        say(SoundEvents.GENERIC_EXPLODE, 2F, 0.9F);
        shake(true);
    }

    List<FacePiece> pieces() {
        return level().getEntitiesOfClass(FacePiece.class, AABB.ofSize(middle(), 70, 30, 70), p -> p.isAlive() && p.isOf(this));
    }

    // ------------------------------------------------------------------ being hurt

    /** Does this blow meet the string of amber? Arrows by the line they fly, a player's weapon by where they look. */
    boolean atThroat(DamageSource source) {
        if (struck() == AMBER) return true;
        Vec3 t = throat(), w = hasFace() ? gait.now.headWay : gait.now.foreWay;
        Entity direct = source.getDirectEntity();
        if (direct instanceof Projectile) {
            Vec3 v = direct.getDeltaMovement();
            if (v.lengthSqr() < 0.01) return direct.position().distanceTo(t) < 1.3;
            return v.normalize().dot(w) < 0.25 && off(direct.position().subtract(v), direct.position().add(v.normalize().scale(4)), t) < 1.35;
        }
        if (!(source.getEntity() instanceof LivingEntity by) || direct != by) return false;
        Vec3 eye = by.getEyePosition();
        double far = eye.distanceTo(t);
        if (far > 6.5 || far > 1.6 && eye.subtract(t).normalize().dot(w) < -0.05) return false;
        return !(by instanceof Player) ? far < 5 : off(eye, eye.add(by.getViewVector(1).scale(far + 1)), t) < 1.6;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (level().isClientSide) return false;
        if (dying()) return super.hurt(source, amount);                               // only its own end gets through
        if (source.getEntity() == this) return false;
        if (asleep()) {
            if (counts(source.getEntity())) rouse();                      // a skeleton's stray arrow is no challenge
            return false;
        }
        if (loose(0) > 0.4 && !doing("dive") || doing("wake") || doing("shatter")) return false;
        boolean struck = atThroat(source);
        if (hasFace()) {
            if (struck && gapes()) {
                choke(source.getEntity() instanceof LivingEntity l ? l : null);
                return true;
            }
            if (doing("crash") && open()) {                                           // down with its face in the wall: this wears it, a little
                chip(amount * 0.45F, source.getEntity() instanceof LivingEntity l ? l : null);
                return true;
            }
            if (source.getEntity() == null) return false;
            if (Quarry.shot(source)) {                                                // arrows glance off the plate; a blade finds the bone behind it
                turnsAside(source, gait.now.head);
                return false;
            }
            chip(amount * 0.45F, source.getEntity() instanceof LivingEntity l ? l : null);
            return true;
        }
        if (!super.hurt(source, amount)) return false;
        pain += amount;
        say(SoundEvents.SKELETON_HORSE_HURT, 1.6F, 0.5F);
        if (!struck) return true;
        say(SoundEvents.AMETHYST_BLOCK_HIT, 2F, 0.7F);
        darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), throat(), 10, 0.5, 0.6);
        if ((doing("gallop") && stage() == BossMove.Stage.ACTIVE || doing("barrel") && stage() == BossMove.Stage.ACTIVE) && !dying()) {           // in full career: its legs go
            startMove(moves.tumble);
        }
        return true;
    }

    private void chip(float amount, @Nullable LivingEntity by) {
        felt(amount);
        float least = getMaxHealth() * (BARE + 0.02F);
        take(Mth.clamp(getHealth() - least, 0, amount), by);
        say(SoundEvents.BONE_BLOCK_HIT, 2F, 0.6F);
        burst(bone(), gait.now.chest, 14, 0.8, 0.1);
    }

    /** Something in its gullet: it lets go of whatever it was doing, and bolts. */
    private void choke(@Nullable LivingEntity by) {
        say(SoundEvents.AMETHYST_BLOCK_BREAK, 4F, 0.6F);
        say(SoundEvents.RAVAGER_STUNNED, 4F, 0.6F);
        darts(IGoByJake.quicreate.boss.entity.Mote.dart(0xFF7A2A), throat(), 40, 1, 0.8);
        burst(ParticleTypes.FLASH, throat(), 1, 0, 0);
        chip(8, by);
        if (tossed != null && !tossed.isRemoved()) {                                  // the one in the air is let down easy
            Vec3 d = tossed.position().subtract(throat()).multiply(1, 0, 1);
            d = d.lengthSqr() < 0.01 ? forward() : d.normalize();
            tossed.fallDistance = 0;
            IGoByJake.quicreate.boss.core.Toss.forget(tossed);
            IGoByJake.quicreate.boss.entity.Harm.shove(tossed, new Vec3(d.x * 0.55, 0.5, d.z * 0.55));
        }
        startMove(moves.flinch);
    }

    @Override
    protected void beaten() {
        stopFlying();
        startMove(moves.death);
    }

    void end() {
        pieces().forEach(FacePiece::crumble);
        mess.restore(level());
        gate(true);
        finish();
    }

    // ------------------------------------------------------------------ effects

    static ParticleOptions bone() {
        return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState());
    }

    void roar(float pitch) {
        say(SoundEvents.RAVAGER_ROAR, 4F, 0.5F * pitch);
        say(SoundEvents.WITHER_SKELETON_AMBIENT, 3F, 0.4F * pitch);
        shake(true);
    }

    /** Sparks fall from the amber whenever a blow would reach it: that is where to look. */
    @Override
    public void tick() {
        super.tick();
        if (loose(0) > (doing("wake") ? 0.3 : 0.6) && !isRemoved()) springs();
        if (doing("breath") && stage() == BossMove.Stage.WINDUP) tugs(e -> {                // and draws them in with it
            Vec3 d = position().subtract(e.position()).multiply(1, 0, 1);
            return d.length() > 14 || d.length() < 3 || d.normalize().dot(forward()) > -0.5 ? null : d.normalize().scale(e.onGround() ? 0.06 : 0.025);
        });
        if (!level().isClientSide || isRemoved() || asleep() || dying()) return;
        if (gapes() || !hasFace() && tickCount % 2 == 0) {
            Vec3 at = throat();
            for (int i = 0; i < (hasFace() ? 3 : 1); i++) level().addParticle(new Mote(0xFFB52E, 1.8F, 12), at.x + (random.nextDouble() - 0.5) * 0.9, at.y + (random.nextDouble() - 0.5) * 0.7, at.z + (random.nextDouble() - 0.5) * 0.9, 0, -0.04, 0);
        }
        if (!doing("breath") || stage() != BossMove.Stage.WINDUP || stageTicks() < 8) return;
        Vec3 mouth = gait.now.head.add(gait.now.headWay);
        for (int i = 0; i < 4; i++) {
            Vec3 from = mouth.add(forward().yRot((random.nextFloat() - 0.5F) * 1.5F).scale(5 + random.nextDouble() * 8)).add(0, random.nextDouble() * 2 - 1.8, 0), v = mouth.subtract(from).scale(0.09);
            level().addParticle(ParticleTypes.CLOUD, from.x, from.y, from.z, v.x, v.y, v.z);
        }
    }

    // ------------------------------------------------------------------ a soft landing

    /** Until when, in its own world's time, somebody it has bounced lands softly. */
    private static final java.util.Map<LivingEntity, Long> SOFT = new java.util.WeakHashMap<>();

    /** As a heap it is a bed of bones: whoever falls on it is not hurt, and is flung up and off it again. A player's own game moves the player, the server everybody else. */
    private void springs() {
        net.minecraft.world.phys.AABB heap = new net.minecraft.world.phys.AABB(getX() - 2.7, getY(), getZ() - 2.7, getX() + 2.7, getY() + 2.1, getZ() + 2.7);
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, heap.inflate(1.2, 0, 1.2).expandTowards(0, 5, 0), e -> e != this && !(e instanceof PhasedBoss) && e.isAlive() && !e.isSpectator())) {
            boolean player = e instanceof Player;
            if (!level().isClientSide) {                                     // near enough: from here on nothing it has fallen counts
                if (e.fallDistance > 1.5F || SOFT.getOrDefault(e, 0L) > level().getGameTime()) {
                    SOFT.put(e, level().getGameTime() + 100);
                    e.resetFallDistance();
                    IGoByJake.quicreate.boss.core.Toss.forget(e);
                }
                if (player) continue;
            } else if (!player || !((Player) e).isLocalPlayer()) continue;
            Vec3 v = e.getDeltaMovement();
            if (v.y > -0.3 || !e.getBoundingBox().expandTowards(v).intersects(heap)) continue;
            Vec3 off = e.position().subtract(position()).multiply(1, 0, 1);
            off = off.lengthSqr() < 0.04 ? forward().scale(0.32) : off.normalize().scale(0.28);
            e.setDeltaMovement(IGoByJake.quicreate.boss.core.Toss.here(e, new Vec3(v.x * 0.5 + off.x, Mth.clamp(-v.y * 0.75, 0.5, 1.15), v.z * 0.5 + off.z)));
            e.resetFallDistance();
            e.hasImpulse = true;
            if (!player) e.hurtMarked = true;
            level().playSound(level().isClientSide ? (Player) e : null, e.getX(), getY() + 1, e.getZ(), net.minecraft.sounds.SoundEvents.BONE_BLOCK_FALL, net.minecraft.sounds.SoundSource.NEUTRAL, 1.6F, 0.7F);
            level().playSound(level().isClientSide ? (Player) e : null, e.getX(), getY() + 1, e.getZ(), net.minecraft.sounds.SoundEvents.SLIME_BLOCK_FALL, net.minecraft.sounds.SoundSource.NEUTRAL, 1, 0.8F);
            if (level().isClientSide) for (int i = 0; i < 14; i++) level().addParticle(new Mote(i % 3 == 0 ? 0xE8DCC0 : 0xB8A07A, 2.4F, 16), e.getX() + random.nextGaussian(), getY() + 1.4, e.getZ() + random.nextGaussian(), random.nextGaussian() * 0.08, 0.1, random.nextGaussian() * 0.08);
            else IGoByJake.quicreate.boss.entity.Harm.burst(level(), new Mote(0xB8A07A, 2.4F, 16), new Vec3(e.getX(), getY() + 1.4, e.getZ()), 14, 0.8, 0.08);
        }
    }

    /** Off the heap and down beside it: that does not hurt either. */
    public static void softens(net.minecraftforge.event.entity.living.LivingFallEvent event) {
        Long until = SOFT.get(event.getEntity());
        if (until == null || event.getEntity().level().isClientSide) return;
        if (until > event.getEntity().level().getGameTime()) event.setCanceled(true);
        else SOFT.remove(event.getEntity());
    }

    // ------------------------------------------------------------------ entity plumbing

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CRACKS, 0);
        entityData.define(FACE, true);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Cracks", cracks());
        tag.putBoolean("Face", hasFace());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(CRACKS, tag.getInt("Cracks"));
        entityData.set(FACE, !tag.contains("Face") || tag.getBoolean("Face"));
    }
}
