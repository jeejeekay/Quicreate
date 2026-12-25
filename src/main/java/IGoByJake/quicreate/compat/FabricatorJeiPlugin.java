package IGoByJake.quicreate.compat;

import IGoByJake.quicreate.Quicreate;
import IGoByJake.quicreate.fabricator.FabricatorContent;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Shows the Circuit Fabricator as a machine on Create's sequenced assembly pages in JEI. */
@JeiPlugin
public class FabricatorJeiPlugin implements IModPlugin {

    private static final ResourceLocation SEQUENCED_ASSEMBLY = new ResourceLocation("create", "sequenced_assembly");

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(Quicreate.MODID, "circuit_fabricator");
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.getJeiHelpers().getRecipeType(SEQUENCED_ASSEMBLY)
                .ifPresent(type -> registration.addRecipeCatalyst(new ItemStack(FabricatorContent.FABRICATOR_ITEM.get()), type));
    }
}
