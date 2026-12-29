package IGoByJake.quicreate.boss.item;

import IGoByJake.quicreate.boss.Bosses;
import IGoByJake.quicreate.boss.entity.GroundSpike;
import IGoByJake.quicreate.boss.entity.Harm;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A bow out of one of the Rat King's teeth. Its arrows fly in rings of echo, and where one strikes the scream comes out of it. That goes off only
 * once the arrow itself has done its harm, whatever was hurt a moment ago is hurt by it all the same, and it neither pushes anybody nor keeps
 * the next arrow from hurting.
 */
@Mod.EventBusSubscriber(modid = Bosses.MODID)
public class EchoBowItem extends BowItem {
    private static final String ECHO = "QuicreateEcho";
    /** How far the scream reaches, and what it does at the full pull. */
    public static final double REACH = 3;
    public static final float HARM = 8;

    /** An arrow under way: where it was drawn last. */
    private static final class Flight {
        final AbstractArrow arrow;
        Vec3 ring;

        Flight(AbstractArrow arrow) {
            this.arrow = arrow;
            ring = arrow.position();
        }
    }

    private record Scream(ServerLevel level, Vec3 at, @Nullable Entity by, float harm) {
    }

    private static final List<Flight> FLYING = new ArrayList<>();
    private static final List<Scream> SCREAMS = new ArrayList<>();

    public EchoBowItem() {
        super(new Item.Properties().stacksTo(1).durability(768).rarity(Rarity.RARE).fireResistant());
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow) {
        arrow.getPersistentData().putBoolean(ECHO, true);
        return arrow;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
        return with.is(Items.ECHO_SHARD);
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.BLUE));
    }

    private static boolean echoes(Entity e) {
        return e instanceof AbstractArrow && e.getPersistentData().getBoolean(ECHO);
    }

    @SubscribeEvent
    public static void joins(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && echoes(event.getEntity())) FLYING.add(new Flight((AbstractArrow) event.getEntity()));
    }

    /** It has not hurt anybody yet when this is called; the scream waits for the end of the tick. */
    @SubscribeEvent
    public static void strikes(ProjectileImpactEvent event) {
        HitResult hit = event.getRayTraceResult();
        if (!(event.getProjectile() instanceof AbstractArrow arrow) || !(arrow.level() instanceof ServerLevel level) || !echoes(arrow) || hit.getType() == HitResult.Type.MISS) return;
        arrow.getPersistentData().remove(ECHO);
        SCREAMS.add(new Scream(level, hit.getLocation(), arrow.getOwner(), HARM * (float) Math.min(1, arrow.getDeltaMovement().length() / 2.6)));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!FLYING.isEmpty()) FLYING.removeIf(EchoBowItem::flies);
        if (SCREAMS.isEmpty()) return;
        List<Scream> all = new ArrayList<>(SCREAMS);
        SCREAMS.clear();
        all.forEach(EchoBowItem::goesOff);
    }

    /** The warden's rings, one after another along the way it has come. True when there is no more to draw. */
    private static boolean flies(Flight f) {
        AbstractArrow a = f.arrow;
        if (a.isRemoved() || !echoes(a)) return true;
        Vec3 d = a.position().subtract(f.ring);
        double far = d.length(), apart = 7.2;
        if (a.tickCount < 2) return false;                         // not in the face of whoever shot it
        for (double at = apart; at <= far; at += apart) {
            f.ring = f.ring.add(d.scale(apart / far));
            Harm.burst(a.level(), ParticleTypes.SONIC_BOOM, f.ring, 1, 0, 0);
        }
        return false;
    }

    private static void goesOff(Scream s) {
        Harm.burst(s.level, ParticleTypes.SONIC_BOOM, s.at, 1, 0, 0);
        for (int i = 0; i < 6; i++) Harm.burst(s.level, ParticleTypes.SONIC_BOOM, s.at.add(new Vec3(1.7, 0, 0).yRot(i * 1.0472F)).add(0, i % 2 == 0 ? 0.7 : -0.2, 0), 1, 0, 0);
        s.level.playSound(null, s.at.x, s.at.y, s.at.z, SoundEvents.WARDEN_SONIC_BOOM, net.minecraft.sounds.SoundSource.PLAYERS, 1.4F, 1.35F);
        AABB box = AABB.ofSize(s.at, REACH * 2, REACH * 2, REACH * 2);
        for (LivingEntity e : s.level.getEntitiesOfClass(LivingEntity.class, box, e -> e != s.by && e.isAlive() && !(s.by instanceof Player p && !GroundSpike.foe(p, e)))) {
            if (e.getBoundingBox().distanceToSqr(s.at) > REACH * REACH) continue;
            int spared = e.invulnerableTime;
            Vec3 going = e.getDeltaMovement();
            boolean marked = e.hurtMarked;
            e.invulnerableTime = 0;
            e.hurt(s.by == null ? s.level.damageSources().magic() : s.level.damageSources().sonicBoom(s.by), s.harm);
            e.invulnerableTime = spared;
            e.setDeltaMovement(going);
            e.hurtMarked = marked;
        }
    }
}
