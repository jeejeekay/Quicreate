package IGoByJake.quicreate.boss.rat;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.block.HoardBlock;
import IGoByJake.quicreate.boss.body.Gait;
import IGoByJake.quicreate.boss.core.BeastBoss;
import IGoByJake.quicreate.boss.core.BossMove;
import IGoByJake.quicreate.boss.core.BossPart;
import IGoByJake.quicreate.boss.core.BossPhase;
import IGoByJake.quicreate.boss.core.PhasedBoss;
import IGoByJake.quicreate.boss.entity.Mote;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Sculk Rat King: a rat the size of a horse, crowned by the sculk that has grown through him, with twelve of his
 * people riding on his back.
 * <p>
 * His people are his armour. A blow lands on whoever is nearest on that side: while a rat sits there it takes most of it,
 * and is knocked off, a real {@link SculkRat}; where the hide is bare it glows, and a blow there hurts him in full. He is
 * stunned only by a shield in the way of the last jump of his zigzag. Each part of the hide is also what lets him do
 * something ({@link Hide}). He hears rather than sees: whoever sneaks is where he last heard them.
 * And he can be bought: a block of cheese ends the fight at once, and he keeps shop from then on.
 */
public class RatKing extends BeastBoss implements Merchant {
    private static final EntityDataAccessor<Integer> BOUND = SynchedEntityData.defineId(RatKing.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FRIEND = SynchedEntityData.defineId(RatKing.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(RatKing.class, EntityDataSerializers.VECTOR3);
    public static final double ARENA = 19.5;
    /** What one rat can take before it lets go. */
    public static final float GRIP = 8;

    private final float[] grip = new float[Hide.SEATS];
    /** What has gone into his back since one of them last lost its hold. */
    private float jolted;
    private final List<BlockPos> hoards = new ArrayList<>();
    private int pryWait;
    /** Where he last heard someone. */
    @Nullable
    private Vec3 heard;
    /** The cheese he is on his way to. */
    @Nullable
    BlockPos cheese;
    private Vec3 stroll = Vec3.ZERO;
    private int strollFor;
    @Nullable
    private Player customer;
    @Nullable
    private MerchantOffers offers;
    RatMoves moves;

    public RatKing(EntityType<? extends RatKing> type, Level level) {
        super(type, level, Gait.Build.RAT);
        setMaxUpStep(1.6F);
        xpReward = 400;
        barColour(net.minecraft.world.BossEvent.BossBarColor.BLUE);
        Arrays.fill(grip, GRIP);
    }

    public static AttributeSupplier.Builder attributes() {
        return PhasedBoss.attributes().add(Attributes.MAX_HEALTH, 340).add(Attributes.ARMOR, 4);
    }

    /** Puts him to sleep here, in a heap with the others. */
    public static RatKing lay(ServerLevelAccessor level, BlockPos home) {
        RatKing boss = Bosses.RAT_KING.get().create(level.getLevel());
        boss.home = home.immutable();
        boss.moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0, 0);
        boss.face(0);
        level.addFreshEntity(boss);
        return boss;
    }

    // ------------------------------------------------------------------ what he is made of

    @Override
    protected BossPart[] createParts() {
        return new BossPart[]{new BossPart(this, 1.2F, 1.1F), new BossPart(this, 1.8F, 1.8F), new BossPart(this, 1.9F, 1.9F)};
    }

    @Override
    protected void placeParts(BossPart[] parts, Gait.Frame f) {
        parts[0].middle(f.head.add(f.headWay.scale(0.5)));
        parts[1].middle(f.chest.add(0, -0.2, 0));
        parts[2].middle(f.hips.add(0, -0.2, 0));
    }

    @Override
    protected List<BossPhase<?>> createPhases() {
        moves = new RatMoves(this);
        breakers("chomp");
        leads("cuff", "leap", "furrow");
        leads("leap", "chomp", "rake", "lash");
        leads("rake", "chomp", "furrow");
        leads("furrow", "zigzag", "rake");
        leads("zigzag", "rake", "chomp", "scream");
        return List.of(new Stretch("hide", 0.8), new Stretch("pack", 0.4), new Stretch("bare", -1));
    }

    @Override
    protected List<BossMove<?>> createScripted() {
        return moves.all();
    }

    private final class Stretch extends BossPhase<RatKing> {
        private final double until;

        Stretch(String id, double until) {
            super(RatKing.this, id);
            this.until = until;
        }

        @Override
        public double until() {
            return until;
        }

        @Override
        public void enter() {
            if (!asleep() && !friend() && !id.equals("hide")) startMove(moves.shed);
        }

        @Override
        public BossMove<?> choose() {
            return asleep() || friend() ? null : moves.next();
        }

        /** Never still in a fight: round his prey, body along the circle, ears on them. */
        @Override
        public void idle() {
            if (asleep() || dying()) return;
            if (friend()) {
                potter();
                return;
            }
            LivingEntity e = nearest();
            if (e != null) prowl(prey(), 8, 0.21 + 0.045 * phaseIndex(), 7);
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
        return cheese != null ? moves.sniff : moves.wake;
    }

    @Override
    protected void pose(String move, int stage, double t, double n) {
        RatPoses.cue(gait, move, stage, t, n, asleep(), friend(), side(), tickCount);
    }

    @Override
    protected SoundEvent footfall() {
        return SoundEvents.WARDEN_STEP;
    }

    @Override
    protected int turnWeight() {
        return 11;                                                 // that belly takes some turning
    }

    @Override
    protected boolean trotsHome() {
        return true;
    }

    @Override
    protected boolean peaceful() {
        return friend();
    }

    @Override
    protected void roused() {
        findHoards();
        if (friend()) showBar(false);
    }

    private void findHoards() {
        hoards.clear();
        BlockPos c = BlockPos.containing(middle());
        int r = (int) ARENA + 3;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -1, -r), c.offset(r, 4, r))) if (level().getBlockState(p).is(Bosses.RAT_HOARD.get())) hoards.add(p.immutable());
    }

    @Override
    protected void settle() {
        kin().forEach(Entity::discard);
        super.settle();
    }

    @Override
    protected void settled() {
        entityData.set(BOUND, Hide.ALL);
        Arrays.fill(grip, GRIP);
        heard = null;
    }

    @Override
    protected void customServerAiStep() {
        if (pryWait > 0) pryWait--;
        LivingEntity e = asleep() ? null : nearest();
        if (e != null && (heard == null || !quiet(e))) heard = e.position();
        if (friend()) showBar(false);
        keepsWatch();
        super.customServerAiStep();
    }

    /** The hole his lookout came down by; it goes up again when nobody is about. */
    @javax.annotation.Nullable
    private BlockPos hole;

    void posts(BlockPos hole) {
        this.hole = hole;
    }

    private void keepsWatch() {
        if (hole == null || !asleep() || tickCount % 100 != 0) return;
        int sky = level().getHeight(Heightmap.Types.MOTION_BLOCKING, hole.getX() + 16, hole.getZ() + 2);
        BlockPos post = SculkRat.post(hole, sky);
        if (!level().isLoaded(post) || level().hasNearbyAlivePlayer(post.getX(), post.getY(), post.getZ(), 56) || level().hasNearbyAlivePlayer(getX(), getY(), getZ(), 40)) return;
        SculkRat.lookout((net.minecraft.server.level.ServerLevel) level(), post, hole);
        hole = null;
    }

    /** Sneaking, and not right under his nose. */
    private boolean quiet(LivingEntity e) {
        return e.isDiscrete() && e.distanceTo(this) > 4 && e.hurtTime == 0 && !e.swinging;
    }

    /** Where he thinks his prey is. */
    Vec3 prey() {
        LivingEntity e = nearest();
        return heard != null ? heard : e == null ? position().add(forward().scale(5)) : e.position();
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved() || asleep()) return;
        Gait.Frame f = gait.now;
        if (!level().isClientSide) {
            if (friend() || dying()) return;
            return;
        }
        if (!friend() && !dying()) {
            if (tickCount % 2 == 0) {                              // where nobody covers him
                Vec3 at = f.hips.add(f.hindWay.scale(-0.75));
                level().addParticle(new Mote(0x29DFEB, 3, 14, Mote.WISP), at.x + (random.nextDouble() - 0.5) * 0.9, at.y + (random.nextDouble() - 0.3) * 0.9, at.z + (random.nextDouble() - 0.5) * 0.9, -f.hindWay.x * 0.04, 0.04, -f.hindWay.z * 0.04);
            }
            for (int i = 0; i < Hide.SEATS; i++) if ((bound() >> i & 1) == 0 && (tickCount + i * 5) % 6 == 0) {                     // bare: here is where it hurts
                Hide.Seat seat = Hide.seat(f, i);
                Vec3 at = seat.at().add(seat.out().scale(0.35));
                level().addParticle(new Mote(0x29DFEB, 2, 12), at.x + (random.nextDouble() - 0.5) * 0.4, at.y + (random.nextDouble() - 0.5) * 0.4, at.z + (random.nextDouble() - 0.5) * 0.4, seat.out().x * 0.05, 0.02 + seat.out().y * 0.05, seat.out().z * 0.05);
            }
        }
        if (random.nextInt(5) == 0) level().addParticle(ParticleTypes.SCULK_CHARGE_POP, f.back.x + (random.nextDouble() - 0.5), f.back.y + 0.4, f.back.z + (random.nextDouble() - 0.5), 0, 0.03, 0);
        if (friend() && move() == null && tickCount % 60 == 0) level().addParticle(ParticleTypes.HEART, f.head.x, f.head.y + 1.2, f.head.z, 0, 0.05, 0);
    }

    // ------------------------------------------------------------------ state

    /** A bit for every rat still holding on. */
    public int bound() {
        return entityData.get(BOUND);
    }

    public int worn() {
        return Integer.bitCount(bound());
    }

    public boolean has(int part) {
        return (bound() & part) != 0;
    }

    public Vec3 aim() {
        return new Vec3(entityData.get(AIM));
    }

    void aim(Vec3 at) {
        entityData.set(AIM, at.toVector3f());
    }

    /** He has had his cheese. */
    public boolean friend() {
        return entityData.get(FRIEND);
    }

    @Override
    @Nullable
    protected BossMove<?> makesRoom() {
        return asleep() || friend() ? null : moves.cuff;
    }

    @Override
    @Nullable
    public Vec3 dizzy() {
        return gait.ready() && doing("dazed") && stage() == BossMove.Stage.ACTIVE ? gait.now.head.add(0, 1.6, 0) : null;
    }

    @Override
    protected BossMove<?> punishes() {
        return friend() ? null : moves.rake;
    }

    /** Where whoever he is after will be, as far as he can hear: if they sneak, where he last heard them. */
    Vec3 preyAhead(double ticks) {
        LivingEntity e = nearest();
        return e == null || quiet(e) ? prey() : inside(ahead(e, ticks), 0.5);
    }

    // ------------------------------------------------------------------ cheese

    /** Someone has put cheese down here. Whatever was going on, it is over. */
    public void offer(BlockPos at) {
        if (dying() || friend() || Vec3.atCenterOf(at).subtract(middle()).horizontalDistance() > ARENA + 6) return;
        phase();
        cheese = at.immutable();
        entityData.set(FRIEND, true);
        setHealth(getMaxHealth());
        setTarget(null);
        if (asleep()) rouse();
        else {
            if (hoards.isEmpty()) findHoards();
            startMove(moves.sniff);
        }
        showBar(false);
        kin().forEach(SculkRat::atPeace);
    }

    /** Is the cheese still there? If not, is there more? */
    boolean cheeseWaits() {
        if (cheese != null && level().getBlockState(cheese).is(Bosses.RAT_KING_CHEESE)) return true;
        cheese = null;
        BlockPos c = blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-10, -2, -10), c.offset(10, 3, 10))) if (level().getBlockState(p).is(Bosses.RAT_KING_CHEESE)) {
            cheese = p.immutable();
            return true;
        }
        return false;
    }

    /** The last bite. The hide comes home and the room is put right. */
    void eaten() {
        if (cheese != null && level().getBlockState(cheese).is(Bosses.RAT_KING_CHEESE)) level().destroyBlock(cheese, false);
        cheese = null;
        mess.restore(level());
        kin().forEach(Entity::discard);
        entityData.set(BOUND, Hide.ALL);
        Arrays.fill(grip, GRIP);
        setPhase(0);
        if (!(level() instanceof ServerLevel l)) return;
        l.sendParticles(ParticleTypes.HEART, getX(), getY() + 2.4, getZ(), 14, 1.2, 0.5, 1.2, 0);
        for (LivingEntity e : challengers()) if (e instanceof net.minecraft.server.level.ServerPlayer p) Bosses.award(p, "cheese");
    }

    /** At home and at peace: a few steps, a sit down, a look at whoever is there. */
    private void potter() {
        if (tickCount % 40 == 0 && cheeseWaits()) {                                  // there is always room for more
            startMove(moves.sniff);
            return;
        }
        Player near = level().getNearestPlayer(this, 9);
        if (near != null) lookAt = near.getEyePosition();
        if (customer != null) return;
        if (--strollFor < -120 - random.nextInt(160)) {
            stroll = inside(middle().add((random.nextDouble() - 0.5) * 14, 0, (random.nextDouble() - 0.5) * 14), 4);
            strollFor = 140;
        }
        if (strollFor > 0 && run(stroll, 0.11, 4) < 1.6) strollFor = 0;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!friend() || asleep() || move() != null || hand != InteractionHand.MAIN_HAND) return super.mobInteract(player, hand);
        if (!level().isClientSide && customer == null && !getOffers().isEmpty()) {
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
            say(SoundEvents.WARDEN_LISTENING, 2F, 1.5F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        customer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return customer;
    }

    @Override
    public MerchantOffers getOffers() {
        if (offers == null) offers = RatTrades.offers();
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers to) {
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        say(SoundEvents.WARDEN_LISTENING, 2F, 1.7F);
        if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.HAPPY_VILLAGER, gait.now.head.x, gait.now.head.y + 0.6, gait.now.head.z, 6, 0.4, 0.3, 0.4, 0);
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.SCULK_CLICKING;
    }

    @Override
    public boolean isClientSide() {
        return level().isClientSide;
    }

    // ------------------------------------------------------------------ the hide

    Vec3 seatAt(int seat) {
        return gait.ready() && seat >= 0 ? Hide.seat(gait.now, seat).at() : position();
    }

    List<SculkRat> kin() {
        return level().getEntitiesOfClass(SculkRat.class, AABB.ofSize(middle(), 90, 40, 90), k -> k.isAlive() && k.isOf(this));
    }

    /** Sitting there with his head going round. */
    boolean stunned() {
        return doing("dazed") && stage() != BossMove.Stage.RECOVER;
    }

    /** Whether a loose rat may climb back on now. */
    boolean takesBack() {
        return friend() || !asleep() && !dying()  && !stunned();
    }

    void take(SculkRat k) {
        if ((bound() >> k.seat() & 1) == 1) {
            k.discard();
            return;
        }
        entityData.set(BOUND, bound() | 1 << k.seat());
        grip[k.seat()] = GRIP * Mth.clamp(k.getHealth() / k.getMaxHealth(), 0.4F, 1);
        echo(k.position().add(0, 0.5, 0), 8, 0.3, 0.6);
        say(SoundEvents.SCULK_CLICKING_STOP, 2F, 0.8F);
        k.discard();
    }

    /** Shakes one off, flying outward. */
    void loosen(int seat, double force) {
        if ((bound() >> seat & 1) == 0 || !(level() instanceof ServerLevel server)) return;
        entityData.set(BOUND, bound() & ~(1 << seat));
        grip[seat] = GRIP;
        Hide.Seat s = Hide.seat(gait.now, seat);
        SculkRat k = Bosses.SCULK_RAT.get().create(server);
        k.belongs(this, seat);
        Vec3 at = s.at().add(s.out().scale(0.5));
        k.moveTo(at.x, Math.max(at.y - 0.4, getY() + 0.1), at.z, (float) Gait.yawOf(s.way()), 0);
        k.setDeltaMovement(IGoByJake.quicreate.boss.core.Toss.here(k, new Vec3(s.out().x * force, 0.3 + 0.35 * force, s.out().z * force)));
        server.addFreshEntity(k);
        burst(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SCULK.defaultBlockState()), at, 16, 0.3, 0.1);
        echo(at, 6, 0.4, 0.5);
        say(SoundEvents.SCULK_SHRIEKER_BREAK, 2F, 0.7F);
    }

    /** The place on his body a blow from here would land. */
    public int seatFacing(Vec3 from) {
        int best = 0;
        for (int i = 1; i < Hide.SEATS; i++) if (seatAt(i).distanceToSqr(from) < seatAt(best).distanceToSqr(from)) best = i;
        return best;
    }

    /** All of them come off at once, and lose their heads. */
    void throwsOff(double force) {
        for (int i = 0; i < Hide.SEATS; i++) loosen(i, force);
        kin().forEach(SculkRat::panics);
    }

    /** The standing hoard he would run into, if any. */
    @Nullable
    BlockPos hoardAhead(double reach) {
        Vec3 nose = gait.now.head.add(forward().scale(0.6));
        for (BlockPos p : hoards) if (level().getBlockState(p).is(Bosses.RAT_HOARD.get()) && Vec3.atCenterOf(p).subtract(nose).horizontalDistance() < reach && Math.abs(gap(Vec3.atCenterOf(p))) < 60) return p;
        return null;
    }

    /** Comes down on whatever hoard is under him. */
    void crush() {
        for (BlockPos p : new ArrayList<>(hoards)) if (level().getBlockState(p).is(Bosses.RAT_HOARD.get()) && Vec3.atCenterOf(p).subtract(position()).horizontalDistance() < 2.7) smash(p);
    }

    /** Runs a hoard down: rubbish everywhere, and whatever echoed in it is gone. */
    void smash(BlockPos hoard) {
        for (BlockPos p : BlockPos.betweenClosed(hoard.offset(-2, -2, -2), hoard.offset(2, 2, 2))) {
            if (p.getY() >= middle().y && level().getBlockState(p).is(Bosses.RAT_KING_BREAKS)) mess.set(level(), p.immutable(), Blocks.AIR.defaultBlockState());
        }
        burst(new BlockParticleOption(ParticleTypes.BLOCK, Bosses.RAT_HOARD.get().defaultBlockState()), Vec3.atCenterOf(hoard), 140, 1.1, 0.35);
        say(SoundEvents.SCULK_CATALYST_BREAK, 4F, 0.5F);
        say(SoundEvents.SCULK_BLOCK_BREAK, 3F, 0.5F);
        shake(true);
    }

    // ------------------------------------------------------------------ being hurt

    /** Coming at you teeth first, there is nothing but teeth to hit from in front. */
    boolean parries(Vec3 from) {
        return (doing("rake") || doing("zigzag")) && stage() == BossMove.Stage.ACTIVE && Math.abs(Mth.wrapDegrees(gap(from) - glance())) < 40;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (level().isClientSide) return false;
        if (dying()) return super.hurt(source, amount);                               // only his own end gets through
        if (friend() || source.getEntity() instanceof SculkRat || source.getEntity() == this) return false;
        if (asleep()) {
            if (counts(source.getEntity())) rouse();                      // a skeleton's stray arrow is no challenge
            return false;
        }
        if (doing("shed")) return false;                                              // nobody skips a third of it
        Entity by = source.getDirectEntity();
        Vec3 from = by instanceof Projectile ? by.position() : source.getSourcePosition();
        if (source.getEntity() instanceof LivingEntity l) heard = l.position();       // that was plain enough
        if (from == null) return wounded(source, amount);
        if (!(by instanceof Projectile)) from = from.add(0, 1.2, 0);
        if (parries(from)) {
            turnsAside(source, gait.now.head.add(gait.now.headWay.scale(1.2)));
            return false;
        }
        if (doing("dazed")) return wounded(source, amount * 1.5F);
        if (behind(from) ) return fromBehind(source, amount);
        int seat = seatFacing(from);
        if ((bound() >> seat & 1) == 0) return wounded(source, amount);
        turnsAside(source, seatAt(seat).add(Hide.seat(gait.now, seat).out().scale(0.4)));      // whoever sits there has teeth
        if (pryWait <= 0) {
            pryWait = 6;
            say(SoundEvents.WARDEN_TENDRIL_CLICKS, 2F, 1.5F);
            burst(new Mote(0x1F8F9A, 2.4F, 10, Mote.WISP), seatAt(seat), 5, 0.3, 0.08);
        }
        return false;
    }

    private int whipped = -99;

    /** Is that where nobody of his can reach? */
    public boolean behind(Vec3 from) {
        return Math.abs(Mth.wrapDegrees((float) (Mth.atan2(from.z - getZ(), from.x - getX()) * Mth.RAD_TO_DEG) - 90F - getYRot())) > 118;
    }

    /** Where the tails begin he has nobody to cover him. It goes in; and sooner or later his tail comes round. */
    private boolean fromBehind(DamageSource source, float amount) {
        if (!wounded(source, amount * 2)) return false;
        jolted += amount;
        if (jolted >= 9 && !dying() && worn() > 0) {               // and every so often that shakes somebody off, anybody
            jolted = 0;
            int skip = random.nextInt(worn());
            for (int i = 0; i < Hide.SEATS; i++) if ((bound() >> i & 1) != 0 && skip-- == 0) loosen(i, 0.55);
        }
        boolean busy = doing("shed") || doing("wake") || doing("lash") || doing("dazed") || stage() == BossMove.Stage.ACTIVE && (doing("leap") || doing("zigzag"));
        if (!dying() && !isRemoved() && !busy && tickCount > whipped + 50) {      // he cannot turn fast, but he has a tail
            whipped = tickCount;
            startMove(moves.lash);
        }
        return true;
    }

    private boolean wounded(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        pain += amount;
        say(SoundEvents.WARDEN_HURT, 1.8F, 1.1F);
        burst(new Mote(0x29DFEB, 2.6F, 16), source.getSourcePosition() == null ? gait.now.back : source.getSourcePosition().add(0, 1, 0).lerp(gait.now.back, 0.7), 26, 0.35, 0.25);
        return true;
    }

    @Override
    protected void beaten() {
        stopFlying();
        startMove(moves.death);
    }

    void end() {
        for (SculkRat k : kin()) k.kill();
        mess.restore(level());
        finish();
    }

    // ------------------------------------------------------------------ effects

    /** Darts of echo light in a ring; lift is how much of it goes up. */
    void echo(Vec3 at, int count, double speed, double lift) {
        darts(Bosses.SOUL_STREAK.get(), at, count, speed, lift);
    }

    void shriek(float pitch) {
        say(SoundEvents.SCULK_SHRIEKER_SHRIEK, 4F, 0.7F * pitch);
        say(SoundEvents.WARDEN_ROAR, 1.6F, 1.6F * pitch);
        shake(true);
    }

    // ------------------------------------------------------------------ entity plumbing

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(BOUND, Hide.ALL);
        entityData.define(FRIEND, false);
        entityData.define(AIM, new Vector3f());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Bound", bound());
        tag.putBoolean("Friend", friend());
        if (hole != null) tag.put("Hole", NbtUtils.writeBlockPos(hole));
        ListTag all = new ListTag();
        hoards.forEach(p -> all.add(NbtUtils.writeBlockPos(p)));
        tag.put("Hoards", all);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Bound")) entityData.set(BOUND, tag.getInt("Bound"));
        entityData.set(FRIEND, tag.getBoolean("Friend"));
        hole = tag.contains("Hole") ? NbtUtils.readBlockPos(tag.getCompound("Hole")) : null;
        hoards.clear();
        for (Tag t : tag.getList("Hoards", Tag.TAG_COMPOUND)) hoards.add(NbtUtils.readBlockPos((CompoundTag) t));
    }
}
