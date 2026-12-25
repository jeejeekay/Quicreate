package IGoByJake.quicreate.client;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

/**
 * Prowlers on Venus keep up a steady machine whir (their idle sound, looped) that follows them and carries about
 * 40 blocks, so a guard working through the volcano halls can be heard coming. Checked twice a second.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID, value = Dist.CLIENT)
public final class ProwlerHum {

    private static final ResourceLocation VENUS = new ResourceLocation("ad_astra", "venus");
    private static final ResourceLocation PROWLER = new ResourceLocation("cataclysm", "the_prowler");
    private static final ResourceLocation IDLE = new ResourceLocation("cataclysm", "prowler_idle");
    private static final float VOLUME = 2.5F;   // linear fall-off to 16 × this many blocks
    private static final double RANGE = 16 * VOLUME + 8;
    private static final Map<Integer, Hum> PLAYING = new HashMap<>();

    private ProwlerHum() {
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            PLAYING.clear();
            return;
        }
        if (mc.level.getGameTime() % 10 != 0) return;
        PLAYING.values().removeIf(Hum::isStopped);
        if (!mc.level.dimension().location().equals(VENUS)) return;
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(IDLE);
        var type = ForgeRegistries.ENTITY_TYPES.getValue(PROWLER);
        if (sound == null || type == null) return;
        for (Entity e : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(RANGE - 8), e -> e.getType() == type)) {
            if (!(e instanceof LivingEntity mob) || PLAYING.containsKey(e.getId())) continue;
            Hum hum = new Hum(sound, mob);
            PLAYING.put(e.getId(), hum);
            mc.getSoundManager().play(hum);
        }
    }

    static final class Hum extends AbstractTickableSoundInstance {
        private final LivingEntity mob;

        Hum(SoundEvent sound, LivingEntity mob) {
            super(sound, mob.getSoundSource(), SoundInstance.createUnseededRandom());
            this.mob = mob;
            this.looping = true;
            this.delay = 0;
            this.volume = VOLUME;
            this.attenuation = Attenuation.LINEAR;
            this.x = mob.getX();
            this.y = mob.getY();
            this.z = mob.getZ();
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (mob.isRemoved() || mob.isDeadOrDying() || mc.player == null || mob.distanceToSqr(mc.player) > RANGE * RANGE) {
                stop();
                return;
            }
            x = mob.getX();
            y = mob.getY();
            z = mob.getZ();
        }
    }
}
