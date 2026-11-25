package IGoByJake.quicreate.caves;

import IGoByJake.quicreate.Quicreate;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Lets Alex's Caves biomes generate in the dimensions its biome-generation config names (the planets).
 * <p>
 * Alex's Caves already picks its biomes in any multi-noise dimension listed in
 * config/alexscaves_biome_generation, but it only adds them to the overworld's list of possible biomes.
 * A dimension decorates (features, cave plants, ores) and /locate only for biomes in that list, so on the
 * planets the caves came out bare and could not be found. This adds each configured biome to its
 * dimensions' lists, after Alex's Caves sets up its own (low priority), with Alex's Caves' own method.
 * The caves' stone comes from surface rules in Quicreate's planet noise settings.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID)
public final class PlanetCaveBiomes {

    private PlanetCaveBiomes() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        if (!ModList.get().isLoaded("alexscaves")) return;
        Map<ResourceLocation, Set<ResourceKey<Biome>>> byDimension = readConfig();
        if (byDimension.isEmpty()) return;
        Method expand;
        Class<?> accessor;
        try {
            accessor = Class.forName("com.github.alexmodguy.alexscaves.server.level.biome.BiomeSourceAccessor");
            expand = accessor.getMethod("expandBiomesWith", Set.class);
        } catch (ReflectiveOperationException e) {
            Quicreate.LOGGER.warn("Quicreate: Alex's Caves biome hook not found, planet caves stay off: {}", e.toString());
            return;
        }
        var access = event.getServer().registryAccess();
        Registry<Biome> biomes = access.registryOrThrow(Registries.BIOME);
        Registry<LevelStem> stems = access.registryOrThrow(Registries.LEVEL_STEM);
        byDimension.forEach((dim, keys) -> {
            LevelStem stem = stems.get(dim);
            if (stem == null) return;
            BiomeSource source = stem.generator().getBiomeSource();
            if (!accessor.isInstance(source)) return;
            Set<Holder<Biome>> add = new HashSet<>();
            for (ResourceKey<Biome> k : keys) biomes.getHolder(k).ifPresent(add::add);
            if (add.isEmpty()) return;
            try {
                expand.invoke(source, add);
                Quicreate.LOGGER.info("Quicreate: Alex's Caves biomes {} can generate in {}", keys.stream().map(ResourceKey::location).toList(), dim);
            } catch (ReflectiveOperationException e) {
                Quicreate.LOGGER.warn("Quicreate: could not add Alex's Caves biomes to {}: {}", dim, e.toString());
            }
        });
    }

    /** dimension -> Alex's Caves biomes the config places there (the overworld is left to Alex's Caves). */
    private static Map<ResourceLocation, Set<ResourceKey<Biome>>> readConfig() {
        Map<ResourceLocation, Set<ResourceKey<Biome>>> out = new HashMap<>();
        Path dir = FMLPaths.CONFIGDIR.get().resolve("alexscaves_biome_generation");
        if (!Files.isDirectory(dir)) return out;
        try (Stream<Path> files = Files.list(dir)) {
            for (Path f : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                String name = f.getFileName().toString().replace(".json", "");
                try (Reader r = Files.newBufferedReader(f)) {
                    JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                    if (o.has("disabled_completely") && o.get("disabled_completely").getAsBoolean()) continue;
                    if (!o.has("dimensions")) continue;
                    ResourceKey<Biome> biome = ResourceKey.create(Registries.BIOME, new ResourceLocation("alexscaves", name));
                    for (JsonElement d : o.getAsJsonArray("dimensions")) {
                        ResourceLocation dim = new ResourceLocation(d.getAsString());
                        if (dim.equals(LevelStem.OVERWORLD.location())) continue;
                        out.computeIfAbsent(dim, k -> new HashSet<>()).add(biome);
                    }
                } catch (Exception e) {
                    Quicreate.LOGGER.warn("Quicreate: could not read {}: {}", f, e.toString());
                }
            }
        } catch (Exception e) {
            Quicreate.LOGGER.warn("Quicreate: could not read Alex's Caves biome config: {}", e.toString());
        }
        return out;
    }
}
