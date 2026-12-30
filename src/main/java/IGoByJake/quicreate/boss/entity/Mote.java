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
    /** The looks, in the order of the pictures in particles/mote.json. What glows, burns or smokes is made of plain squares: 1 to 4 are not used any more. */
    public static final int PLAIN = 0, GRAIN = 5, SHARD = 6, STAR = 7, WISP = 8, BOLT = 9;
    /** Plain squares too: one of exactly this colour, size and life, for whatever is laid out in a pattern; and one that falls. */
    public static final int EXACT = 10, CRUMB = 11;
    /**
     * Not one square but a whole burst of them, so far across (size, in blocks from the middle): laid evenly over a ball that opens, slows
     * and is gone, all at the same moment. In one colour, or in none (0): then the rainbow goes round it once.
     */
    public static final int BLOOM = 12;
    /** A whole cone of long thin streaks flying out, white and then this colour: life says how many, size how fast, the way it is sent where to, and how long that is, how wide it opens (radians). */
    public static final int RAYS = 13;

    /** One that is flung out of something: what used to be a long dart is a square like all the others. */
    public static Mote dart(int colour) {
        return new Mote(colour, 1.7F, 16);
    }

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
