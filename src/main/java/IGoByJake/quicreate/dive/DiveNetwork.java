package IGoByJake.quicreate.dive;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

/** Quicreate's network channel. Client → server: "I dived" and "I open the Crescent Fin"; server → client: "this boss is after you". */
public final class DiveNetwork {

    private static final String VERSION = "3";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Quicreate.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private DiveNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, DivePacket.class, (msg, buf) -> { }, buf -> new DivePacket(), DiveNetwork::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, GlidePacket.class, (msg, buf) -> { }, buf -> new GlidePacket(), (msg, ctx) -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) ctx.get().enqueueWork(() -> IGoByJake.quicreate.boss.trinket.Glide.start(player));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, MeetsPacket.class, (msg, buf) -> buf.writeVarInt(msg.boss()), buf -> new MeetsPacket(buf.readVarInt()), DiveNetwork::meets,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static void meets(MeetsPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> IGoByJake.quicreate.boss.client.Planets.meets(msg.boss())));
        ctx.get().setPacketHandled(true);
    }

    private static void handle(DivePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            context.enqueueWork(() -> Dive.serverDive(player));
        }
        context.setPacketHandled(true);
    }

    /** Empty: the server works everything out from the player. */
    public static final class DivePacket {
    }

    /** Empty too. */
    public static final class GlidePacket {
    }

    /** A boss of another mod, by its number in the world. */
    public record MeetsPacket(int boss) {
    }

    public static void meets(ServerPlayer player, net.minecraft.world.entity.Entity boss) {
        CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), new MeetsPacket(boss.getId()));
    }

    public static void sendGlide() {
        CHANNEL.sendToServer(new GlidePacket());
    }

    static void sendDive() {
        CHANNEL.sendToServer(new DivePacket());
    }
}
