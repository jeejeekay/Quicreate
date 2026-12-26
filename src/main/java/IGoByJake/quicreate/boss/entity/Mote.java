package IGoByJake.quicreate.boss.entity;

import IGoByJake.quicreate.boss.Bosses;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;

/**
 * A little square of light: any colour, this big, gone after so many ticks. Beams, pools, rings and twisters are made of these.
 * With a look it is a shape of eight by eight pixels in three flat shades of that colour, as detailed as the game's own are.
 */
public record Mote(int colour, float size, int life, int look) implements ParticleOptions {
    /** The looks, in the order of the pictures in particles/mote.json. */
    public static final int PLAIN = 0, EMBER = 1, FLAME = 2, PUFF = 3, DROP = 4, GRAIN = 5, SHARD = 6, STAR = 7, WISP = 8, BOLT = 9;

    public Mote(int colour, float size, int life) {
        this(colour, size, life, PLAIN);
    }

    @SuppressWarnings("deprecation")
    private static final Deserializer<Mote> READER = new Deserializer<>() {
        @Override
        public Mote fromCommand(ParticleType<Mote> type, StringReader reader) throws CommandSyntaxException {
            reader.expect(' ');
            int c = reader.readInt();
            reader.expect(' ');
            float s = reader.readFloat();
            reader.expect(' ');
            int l = reader.readInt();
            reader.expect(' ');
            return new Mote(c, s, l, reader.readInt());
        }

        @Override
        public Mote fromNetwork(ParticleType<Mote> type, FriendlyByteBuf buf) {
            return new Mote(buf.readInt(), buf.readFloat(), buf.readVarInt(), buf.readVarInt());
        }
    };

    public static final class Type extends ParticleType<Mote> {
        private static final Codec<Mote> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("colour").forGetter(Mote::colour), Codec.FLOAT.fieldOf("size").forGetter(Mote::size), Codec.INT.fieldOf("life").forGetter(Mote::life), Codec.INT.fieldOf("look").forGetter(Mote::look)).apply(i, Mote::new));

        public Type() {
            super(true, READER);
        }

        @Override
        public Codec<Mote> codec() {
            return CODEC;
        }
    }

    @Override
    public ParticleType<?> getType() {
        return Bosses.MOTE.get();
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeInt(colour);
        buf.writeFloat(size);
        buf.writeVarInt(life);
        buf.writeVarInt(look);
    }

    @Override
    public String writeToString() {
        return "quicreate:boss_mote " + colour + " " + size + " " + life + " " + look;
    }
}
