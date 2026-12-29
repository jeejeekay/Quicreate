package IGoByJake.quicreate.mixin;

import IGoByJake.quicreate.advancement.QuietAdvancements;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/** See {@link QuietAdvancements}. Targets the production (SRG) name of apply, so it only applies in the built game. */
@Mixin(ServerAdvancementManager.class)
public abstract class QuietAdvancementsMixin {

    @Inject(method = "m_5787_(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("HEAD"), remap = false, require = 0)
    private void quicreate$quiet(Map<ResourceLocation, JsonElement> all, ResourceManager files, ProfilerFiller profiler, CallbackInfo ci) {
        QuietAdvancements.quiet(all, files);
    }
}
