package IGoByJake.quicreate.boss.item;

import earth.terrarium.adastra.api.systems.OxygenApi;
import earth.terrarium.adastra.common.items.GasTankItem;
import earth.terrarium.adastra.common.registry.ModFluids;
import earth.terrarium.botarium.common.fluid.FluidConstants;
import earth.terrarium.botarium.common.fluid.base.FluidContainer;
import earth.terrarium.botarium.common.fluid.base.FluidHolder;
import earth.terrarium.botarium.common.fluid.impl.SimpleFluidContainer;
import earth.terrarium.botarium.common.fluid.impl.WrappedItemFluidContainer;
import earth.terrarium.botarium.common.item.ItemStackHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A plate off the Driftback that takes oxygen out of the air by itself wherever there is air to breathe, and keeps it. Used, it fills
 * the suit, as any gas tank does. It can be made to hold more ({@link PlateCapacityRecipe}). Only there with Ad Astra (see Bosses).
 */
public class OxsorptionPlateItem extends GasTankItem {
    /** What it holds to begin with, and how much it gives a tick, in millibuckets. */
    private static final long HOLDS = 1000, GIVES = 10;
    /** It takes in a millibucket a tick, so many at a time: every change is a message to the wearer. */
    private static final int EVERY = 5;
    private static final String MORE = "MoreOxygen";

    public OxsorptionPlateItem() {
        super(new Item.Properties().stacksTo(1), HOLDS, GIVES);
    }

    /** How much goes into this one, in millibuckets. */
    public static long holds(ItemStack stack) {
        return HOLDS + (stack.getTag() == null ? 0 : Math.max(0, stack.getTag().getLong(MORE)));
    }

    /** The same one, with room for so much; what is in it stays in it. */
    public static ItemStack holding(ItemStack stack, long much) {
        ItemStack more = stack.copyWithCount(1);
        more.getOrCreateTag().putLong(MORE, Math.max(0, much - HOLDS));
        return more;
    }

    @Override
    public WrappedItemFluidContainer getFluidContainer(ItemStack stack) {
        return new WrappedItemFluidContainer(stack, new SimpleFluidContainer(FluidConstants.fromMillibuckets(holds(stack)), 1, (tank, fluid) -> fluid.is(ModFluids.OXYGEN.get())));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity who, int slot, boolean held) {
        if (level.isClientSide || who.tickCount % EVERY != 0 || who.isUnderWater() || !OxygenApi.API.hasOxygen(who)) return;
        // through the one tank this stack keeps, the one its use drains and its bar shows: a second one beside it would be forgotten
        var tank = FluidContainer.of(new ItemStackHolder(stack));
        if (tank != null) tank.insertFluid(FluidHolder.ofMillibuckets(ModFluids.OXYGEN.get(), EVERY), false);
    }

    /** Not at every breath. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack was, ItemStack now, boolean moved) {
        return moved || !ItemStack.isSameItem(was, now);
    }
}
