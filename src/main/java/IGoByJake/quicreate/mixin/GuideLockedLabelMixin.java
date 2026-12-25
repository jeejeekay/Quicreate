package IGoByJake.quicreate.mixin;

import java.lang.reflect.Method;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Guide book: a locked chapter in Patchouli's list reads "Requires Zinc" instead of the fixed "(Locked)".
 *
 * Patchouli draws one lang key for every locked entry. This swaps that key, per entry, for
 * {@code book.<namespace>.locked.<entry path with dots>} when the lang file has it (Recipe Studio's Book tab
 * writes those keys from the names of the steps that unlock the chapter). No key, no Patchouli, or a Patchouli
 * update that moves things: the list falls back to "(Locked)".
 *
 * Client only. Patchouli is not a build dependency, so its classes are reached by name: the button's draw method
 * is listed under both its development and its production name, and the entry is read by reflection.
 */
@Pseudo
@Mixin(targets = "vazkii.patchouli.client.book.gui.button.GuiButtonEntry", remap = false)
public abstract class GuideLockedLabelMixin {
    @Unique
    private static Method quicreate$getEntry;
    @Unique
    private static Method quicreate$getId;
    @Unique
    private static boolean quicreate$failed;

    @ModifyConstant(method = {"renderWidget", "m_87963_"},
            constant = @Constant(stringValue = "patchouli.gui.lexicon.locked"), remap = false, require = 0)
    private String quicreate$lockedLabel(String key) {
        if (quicreate$failed) {
            return key;
        }
        try {
            if (quicreate$getEntry == null) {
                quicreate$getEntry = this.getClass().getMethod("getEntry");
                quicreate$getId = quicreate$getEntry.getReturnType().getMethod("getId");
            }
            Object id = quicreate$getId.invoke(quicreate$getEntry.invoke(this));
            if (id instanceof ResourceLocation rl) {
                String mine = "book." + rl.getNamespace() + ".locked." + rl.getPath().replace('/', '.');
                if (I18n.exists(mine)) {
                    return mine;
                }
            }
        } catch (Throwable t) {
            quicreate$failed = true;
        }
        return key;
    }
}
