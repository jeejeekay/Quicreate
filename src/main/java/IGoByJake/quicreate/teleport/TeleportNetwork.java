package IGoByJake.quicreate.teleport;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Teleporter Node messages: the server sends the menu's contents when a node is used (Open); the client asks to
 * go somewhere (Go) or renames the node (Rename). The server re-checks everything when it gets a request.
 */
public final class TeleportNetwork {

    private static final String VERSION = "1";
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Quicreate.MODID, "teleport"), () -> VERSION, VERSION::equals, VERSION::equals);
    /** How far from the node a player may be when the request arrives. */
    private static final double REACH = 8;

    private TeleportNetwork() {
    }

    static void register() {
        CHANNEL.registerMessage(0, Open.class, Open::write, Open::read, TeleportNetwork::onOpen, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(1, Go.class, Go::write, Go::read, TeleportNetwork::onGo, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, Rename.class, Rename::write, Rename::read, TeleportNetwork::onRename, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    /** One destination in the menu. */
    public record Dest(ResourceKey<Level> dimension, BlockPos pos, String name) {
    }

    public record Open(BlockPos pos, String name, String defaultName, int energy, List<Dest> destinations) {
        void write(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeUtf(name, 64);
            buf.writeUtf(defaultName, 64);
            buf.writeVarInt(energy);
            buf.writeVarInt(destinations.size());
            for (Dest d : destinations) {
                buf.writeResourceLocation(d.dimension().location());
                buf.writeBlockPos(d.pos());
                buf.writeUtf(d.name(), 64);
            }
        }

        static Open read(FriendlyByteBuf buf) {
            BlockPos pos = buf.readBlockPos();
            String name = buf.readUtf(64);
            String def = buf.readUtf(64);
            int energy = buf.readVarInt();
            int n = buf.readVarInt();
            List<Dest> list = new ArrayList<>();
            for (int i = 0; i < n; i++)
                list.add(new Dest(ResourceKey.create(Registries.DIMENSION, buf.readResourceLocation()), buf.readBlockPos(), buf.readUtf(64)));
            return new Open(pos, name, def, energy, list);
        }
    }

    public record Go(BlockPos from, ResourceKey<Level> dimension, BlockPos to) {
        void write(FriendlyByteBuf buf) {
            buf.writeBlockPos(from);
            buf.writeResourceLocation(dimension.location());
            buf.writeBlockPos(to);
        }

        static Go read(FriendlyByteBuf buf) {
            return new Go(buf.readBlockPos(), ResourceKey.create(Registries.DIMENSION, buf.readResourceLocation()), buf.readBlockPos());
        }
    }

    public record Rename(BlockPos pos, String name) {
        void write(FriendlyByteBuf buf) {
            buf.writeBlockPos(pos);
            buf.writeUtf(name, 32);
        }

        static Rename read(FriendlyByteBuf buf) {
            return new Rename(buf.readBlockPos(), buf.readUtf(32));
        }
    }

    static void open(ServerPlayer player, TeleporterNodeBlockEntity be) {
        TeleportRegistry reg = TeleportRegistry.get(player.level());
        reg.update(be);
        List<Dest> dests = new ArrayList<>();
        for (TeleportRegistry.Node n : reg.destinations(player.level().dimension(), be.getBlockPos(), be.networkKey()))
            dests.add(new Dest(n.dimension(), n.pos(), n.name()));
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new Open(be.getBlockPos(), be.name(), be.defaultName(), be.energy(), dests));
    }

    private static void onOpen(Open msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TeleporterScreen.open(msg)));
        ctx.get().setPacketHandled(true);
    }

    /** The node the player is using, if they are still next to it and allowed to use it. */
    private static TeleporterNodeBlockEntity using(ServerPlayer player, BlockPos pos) {
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > REACH * REACH) return null;
        if (!player.level().isLoaded(pos)) return null;
        if (!(player.level().getBlockEntity(pos) instanceof TeleporterNodeBlockEntity be) || !be.canUse(player)) return null;
        return be;
    }

    private static void onGo(Go msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        ctx.get().enqueueWork(() -> {
            if (player != null) go(player, msg);
        });
        ctx.get().setPacketHandled(true);
    }

    private static void go(ServerPlayer player, Go msg) {
        TeleporterNodeBlockEntity from = using(player, msg.from());
        if (from == null) return;
        TeleportRegistry reg = TeleportRegistry.get(player.level());
        TeleportRegistry.Node target = reg.find(msg.dimension(), msg.to());
        if (target == null || !target.key().equals(from.networkKey())) {
            player.displayClientMessage(Component.translatable("message.quicreate.teleporter.gone").withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel dest = player.server.getLevel(msg.dimension());
        if (dest == null) return;
        // Load the target chunk to make sure the node is still there and still on this network.
        dest.getChunk(msg.to());
        if (!(dest.getBlockEntity(msg.to()) instanceof TeleporterNodeBlockEntity there) || !there.networkKey().equals(from.networkKey())) {
            if (!(dest.getBlockEntity(msg.to()) instanceof TeleporterNodeBlockEntity)) reg.remove(target);
            else reg.update((TeleporterNodeBlockEntity) dest.getBlockEntity(msg.to()));
            player.displayClientMessage(Component.translatable("message.quicreate.teleporter.gone").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!from.pay()) {
            player.displayClientMessage(Component.translatable("message.quicreate.teleporter.no_power", fe(TeleporterNodeBlockEntity.COST))
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        ServerLevel origin = player.serverLevel();
        effects(origin, player.getX(), player.getY(), player.getZ());
        player.stopRiding();
        double x = msg.to().getX() + 0.5, y = msg.to().getY() + 1.0, z = msg.to().getZ() + 0.5;
        player.teleportTo(dest, x, y, z, player.getYRot(), player.getXRot());
        player.resetFallDistance();
        effects(dest, x, y, z);
    }

    private static void effects(ServerLevel level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.7F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, y + 1, z, 40, 0.3, 0.8, 0.3, 0.05);
    }

    private static void onRename(Rename msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        ctx.get().enqueueWork(() -> {
            if (player == null) return;
            TeleporterNodeBlockEntity be = using(player, msg.pos());
            if (be != null) be.rename(msg.name());
        });
        ctx.get().setPacketHandled(true);
    }

    /** 2500000 -> "2.5M", 500000 -> "500K". */
    public static String fe(int amount) {
        if (amount >= 1_000_000) return trim(amount / 1_000_000D) + "M";
        if (amount >= 1_000) return trim(amount / 1_000D) + "K";
        return Integer.toString(amount);
    }

    private static String trim(double v) {
        String s = String.format(java.util.Locale.ROOT, "%.1f", v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    static void sendGo(BlockPos from, Dest dest) {
        CHANNEL.sendToServer(new Go(from, dest.dimension(), dest.pos()));
    }

    static void sendRename(BlockPos pos, String name) {
        CHANNEL.sendToServer(new Rename(pos, name));
    }
}
