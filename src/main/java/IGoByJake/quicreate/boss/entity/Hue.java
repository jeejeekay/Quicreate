package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

/** A dart of light in any colour: it starts nearly white and burns down into this. */
public record Hue(int colour) implements ParticleOptions {
    @SuppressWarnings("deprecation")
    private static final Deserializer<Hue> READER = new Deserializer<>() {
        @Override
        public Hue fromCommand(ParticleType<Hue> type, StringReader reader) throws CommandSyntaxException {
            reader.expect(' ');
            return new Hue(reader.readInt());
        }

        @Override
        public Hue fromNetwork(ParticleType<Hue> type, FriendlyByteBuf buf) {
            return new Hue(buf.readInt());
        }
    };

    public static final class Type extends ParticleType<Hue> {
        public Type() {
            super(true, READER);
        }

        @Override
        public Codec<Hue> codec() {
            return Codec.INT.xmap(Hue::new, Hue::colour);
        }
    }

    @Override
    public ParticleType<?> getType() {
        return Bosses.HUE_STREAK.get();
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeInt(colour);
    }

    @Override
    public String writeToString() {
        return "quicreate:boss_hue " + colour;
    }
}
