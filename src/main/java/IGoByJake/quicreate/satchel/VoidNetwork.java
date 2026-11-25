package IGoByJake.quicreate.satchel;

import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler;
import me.duquee.createutilities.CreateUtilities;
import me.duquee.createutilities.blocks.voidtypes.motor.VoidMotorNetworkHandler;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.jetbrains.annotations.Nullable;

/**
 * The only class that touches Create Utilities: finds the shared inventory of a Void Chest network.
 * A Void Chest's network is its two frequency items plus its owner (none = public).
 */
final class VoidNetwork {

    private VoidNetwork() {
    }

    @Nullable
    static IItemHandlerModifiable inventory(@Nullable GameProfile owner, ItemStack first, ItemStack last) {
        if (CreateUtilities.VOID_CHEST_INVENTORIES_DATA == null) return null;
        return CreateUtilities.VOID_CHEST_INVENTORIES_DATA.computeStorageIfAbsent(new VoidMotorNetworkHandler.NetworkKey(owner,
                RedstoneLinkNetworkHandler.Frequency.of(first), RedstoneLinkNetworkHandler.Frequency.of(last)));
    }
}
