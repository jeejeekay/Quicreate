package IGoByJake.quicreate.mixin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Guide book: chapters stay in the order they were put in (Recipe Studio's order, the entry's {@code sortnum}).
 *
 * Patchouli sorts a category's list by locked/unlocked, then read state (unread, pending, read, completed), then
 * pinned, then sortnum, so chapters jump around as they are opened and finished. For Quicreate's own entries this
 * keeps only pinned first, then sortnum, then name. Other mods' books are left alone.
 *
 * Client only. Patchouli is not a build dependency: this hooks the {@code compareTo(Object)} bridge that
 * {@code Collections.sort} calls and reads the entry by reflection. If anything is missing (a Patchouli update),
 * Patchouli's own order is used.
 */
@Pseudo
@Mixin(targets = "vazkii.patchouli.client.book.BookEntry", remap = false)
public abstract class GuideEntryOrderMixin {
    @Unique
    private static Method quicreate$getId;
    @Unique
    private static Method quicreate$isPriority;
    @Unique
    private static Field quicreate$sortnum;
    @Unique
    private static boolean quicreate$failed;

    @Inject(method = "compareTo(Ljava/lang/Object;)I", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void quicreate$keepBookOrder(Object other, CallbackInfoReturnable<Integer> cir) {
        if (quicreate$failed || other == null || other.getClass() != this.getClass()) {
            return;
        }
        try {
            if (quicreate$sortnum == null) {
                Class<?> c = this.getClass();
                quicreate$getId = c.getMethod("getId");
                quicreate$isPriority = c.getMethod("isPriority");
                Field f = c.getDeclaredField("sortnum");
                f.setAccessible(true);
                quicreate$sortnum = f;
            }
            Object a = quicreate$getId.invoke(this);
            Object b = quicreate$getId.invoke(other);
            if (!(a instanceof ResourceLocation ra) || !(b instanceof ResourceLocation rb)
                    || !"quicreate".equals(ra.getNamespace()) || !"quicreate".equals(rb.getNamespace())) {
                return;
            }
            boolean pa = (Boolean) quicreate$isPriority.invoke(this);
            boolean pb = (Boolean) quicreate$isPriority.invoke(other);
            int r = pa != pb ? (pa ? -1 : 1)
                    : Integer.compare(quicreate$sortnum.getInt(this), quicreate$sortnum.getInt(other));
            cir.setReturnValue(r != 0 ? r : ra.getPath().compareTo(rb.getPath()));
        } catch (Throwable t) {
            quicreate$failed = true;
        }
    }
}
