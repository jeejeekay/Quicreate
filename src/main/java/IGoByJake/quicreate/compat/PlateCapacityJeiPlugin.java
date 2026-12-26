package IGoByJake.quicreate.compat;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.boss.item.OxsorptionPlateItem;
import IGoByJake.quicreate.boss.item.PlateCapacityRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.recipe.category.extensions.vanilla.smithing.ISmithingCategoryExtension;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** The oxsorption plate's larger sizes, in JEI's own Smithing tab. */
@JeiPlugin
public class PlateCapacityJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(Quicreate.MODID, "plate_capacity");
    }

    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registration) {
        registration.getSmithingCategory().addExtension(PlateCapacityRecipe.class, new ISmithingCategoryExtension<>() {
            private ItemStack plate() {
                return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(Quicreate.MODID, "oxsorption_plate")));
            }

            /** The one before the last that this kind of tank can still make larger. */
            private ItemStack base(PlateCapacityRecipe r) {
                long small = OxsorptionPlateItem.holds(plate());
                return r.most() - r.amount() <= small ? plate() : OxsorptionPlateItem.holding(plate(), r.most() - r.amount());
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setTemplate(PlateCapacityRecipe r, T in) {
                in.addIngredients(r.template());
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setBase(PlateCapacityRecipe r, T in) {
                in.addItemStack(base(r));
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setAddition(PlateCapacityRecipe r, T in) {
                in.addIngredients(r.addition());
            }

            @Override
            public <T extends IIngredientAcceptor<T>> void setOutput(PlateCapacityRecipe r, T in) {
                in.addItemStack(r.larger(base(r)));
            }
        });
    }
}
