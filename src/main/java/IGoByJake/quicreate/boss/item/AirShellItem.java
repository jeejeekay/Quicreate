package IGoByJake.quicreate.boss.item;

import earth.terrarium.adastra.api.systems.OxygenApi;
import earth.terrarium.adastra.common.items.GasTankItem;
import earth.terrarium.adastra.common.registry.ModFluids;
import earth.terrarium.botarium.common.fluid.base.FluidHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What the Driftback breathes with: a gas tank that fills itself with oxygen wherever there is air and open sky, so nobody needs
 * a loader for the first trip. Used, it fills the suit, as any gas tank does. Only there with Ad Astra (see Bosses).
 */
public class AirShellItem extends GasTankItem {
    /** As much as a gas tank holds, how fast it gives, and how much it takes in a second, all in millibuckets. */
    private static final long HOLDS = 1000, GIVES = 10, TAKES = 20;

    public AirShellItem() {
        super(new Item.Properties().stacksTo(1), HOLDS, GIVES);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity who, int slot, boolean held) {
        if (level.isClientSide || who.tickCount % 20 != 0 || !level.canSeeSky(who.blockPosition().above()) || !OxygenApi.API.hasOxygen(who)) return;
        getFluidContainer(stack).internalInsert(FluidHolder.ofMillibuckets(ModFluids.OXYGEN.get(), TAKES), false);
    }
}
