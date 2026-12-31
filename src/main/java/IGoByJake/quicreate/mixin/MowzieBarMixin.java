package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.ConfigManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.sensing.Sensing;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Set;

/**
 * Mowzie's Mobs shows a boss's health bar to whoever has once been in its sight, however far off, for as long as the boss is loaded for them:
 * 128 blocks and more, times the game's entity distance. Here one has to come near for it, and it goes again when one leaves. Only how far
 * to the side counts, as one climbs up to the Sculptor.
 */
@Mixin(targets = "com.bobmowzie.mowziesmobs.server.bossinfo.MMBossInfoServer", remap = false)
public abstract class MowzieBarMixin extends ServerBossEvent {
    @Shadow(remap = false)
    @Final
    private Set<ServerPlayer> unseen;
    @Unique
    private PathfinderMob quicreate$boss;

    private MowzieBarMixin(Component name, BossBarColor colour, BossBarOverlay overlay) {
        super(name, colour, overlay);
    }

    @Inject(method = "<init>", at = @At("RETURN"), remap = false, require = 0)
    private void quicreate$whose(@Coerce PathfinderMob boss, CallbackInfo ci) {
        quicreate$boss = boss;
    }

    @Unique
    private boolean quicreate$within(Entity player, double times) {
        int range = ConfigManager.MOWZIE_BARS.get();
        return range == 0 || quicreate$boss == null || player.position().subtract(quicreate$boss.position()).horizontalDistance() <= range * times;
    }

    @Redirect(method = {"update", "m_6543_"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/sensing/Sensing;m_148306_(Lnet/minecraft/world/entity/Entity;)Z", remap = false), remap = false, require = 0)
    private boolean quicreate$near(Sensing eyes, Entity player) {
        return quicreate$within(player, 1) && eyes.hasLineOfSight(player);
    }

    @Inject(method = "update", at = @At("HEAD"), remap = false, require = 0)
    private void quicreate$leaves(CallbackInfo ci) {
        for (ServerPlayer p : List.copyOf(getPlayers())) if (!quicreate$within(p, 1.5)) {
            super.removePlayer(p);
            unseen.add(p);                                       // may come back
        }
    }
}
