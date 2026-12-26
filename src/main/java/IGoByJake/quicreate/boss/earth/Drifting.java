package IGoByJake.quicreate.boss.earth;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;

/** Now and then, far out, a green hump goes by. Only over deep sea, only within sight of someone who is out there, and never two. */
public final class Drifting {
    /** Looked at once a minute; one time in so many something comes. */
    private static final int EVERY = 1200, ONE_IN = 14;

    private Drifting() {
    }

    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel l) || l.getGameTime() % EVERY != 0 || !l.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        for (ServerPlayer p : l.players()) if (!p.isSpectator() && l.random.nextInt(ONE_IN) == 0) come(l, p);
    }

    /** Sends one past this player. Null if there is no room for it, or one about already. */
    @javax.annotation.Nullable
    public static Driftback come(ServerLevel l, ServerPlayer p) {
        if (!l.getEntitiesOfClass(Driftback.class, p.getBoundingBox().inflate(220)).isEmpty()) return null;
        for (int i = 0; i < 12; i++) {
            float a = l.random.nextFloat() * 6.283F;
            Vec3 at = p.position().add(new Vec3(56 + l.random.nextInt(20), 0, 0).yRot(a));
            BlockPos top = BlockPos.containing(at.x, l.getSeaLevel() - 1, at.z);
            if (!l.isLoaded(top) || !l.getBiome(top).is(BiomeTags.IS_OCEAN)) continue;
            boolean deep = true;
            for (int y = 0; y < 9 && deep; y++) deep = !l.getFluidState(top.below(y)).isEmpty();
            if (!deep || !l.getBlockState(top.above()).isAir()) continue;
            Vec3 to = p.position().subtract(at).multiply(1, 0, 1).normalize().yRot(l.random.nextBoolean() ? 0.42F : -0.42F);                // past, not into
            return Driftback.pass(l, new Vec3(at.x, l.getSeaLevel() - 0.1, at.z), (float) IGoByJake.quicreate.boss.body.Gait.yawOf(to));
        }
        return null;
    }
}
