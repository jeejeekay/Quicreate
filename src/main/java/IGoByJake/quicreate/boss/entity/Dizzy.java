package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

/** One of the stars that go round the head of a boss while it is helpless: which boss, and which star. */
public record Dizzy(int boss, int index) implements ParticleOptions {
    @SuppressWarnings("deprecation")
    private static final Deserializer<Dizzy> READER = new Deserializer<>() {
        @Override
        public Dizzy fromCommand(ParticleType<Dizzy> type, StringReader reader) throws CommandSyntaxException {
            reader.expect(' ');
            int b = reader.readInt();
            reader.expect(' ');
            return new Dizzy(b, reader.readInt());
        }

        @Override
        public Dizzy fromNetwork(ParticleType<Dizzy> type, FriendlyByteBuf buf) {
            return new Dizzy(buf.readVarInt(), buf.readVarInt());
        }
    };

    public static final class Type extends ParticleType<Dizzy> {
        private static final Codec<Dizzy> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("boss").forGetter(Dizzy::boss), Codec.INT.fieldOf("index").forGetter(Dizzy::index)).apply(i, Dizzy::new));

        public Type() {
            super(true, READER);
        }

        @Override
        public Codec<Dizzy> codec() {
            return CODEC;
        }
    }

    @Override
    public ParticleType<?> getType() {
        return Bosses.DIZZY.get();
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeVarInt(boss);
        buf.writeVarInt(index);
    }

    @Override
    public String writeToString() {
        return "quicreate:boss_dizzy " + boss + " " + index;
    }
}
