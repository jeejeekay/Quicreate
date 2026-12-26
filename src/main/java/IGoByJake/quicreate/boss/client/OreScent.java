package IGoByJake.quicreate.boss.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Every ore has a colour of its own to a nose that can tell, whatever rock it lies in. The common ones are set here; for any
 * other the colour is taken from its own texture, made bright, and turned a little further round the circle until no other ore
 * has it. Always the same one for the same set of mods.
 */
final class OreScent {
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, new ResourceLocation("forge", "ores"));
    private static final Map<String, Integer> SET = new HashMap<>();
    private static volatile Map<Block, Integer> all;

    static {
        String[] names = {"coal", "iron", "copper", "gold", "redstone", "lapis", "diamond", "emerald", "quartz", "zinc", "desh", "ostrum", "calorite", "shard", "ice_shard", "cheese", "uranium", "thorium", "debris", "etrium", "sulfur", "magnetite", "azure", "scarlet"};
        int[] colours = {0xA79BB8, 0xF2C3A0, 0xF07A32, 0xFFD21F, 0xFF1E1E, 0x5C7CFF, 0x45F7F0, 0x25E552, 0xFFF4EA, 0xA9E8C0, 0xFFA24A, 0xC95CA0, 0xE0305A, 0xA8E4FF, 0xA8E4FF, 0xFFEE7A, 0x9CFF2E, 0x6FBF3A, 0xB8644A, 0x7DF0D0, 0xF4F03A, 0x8FA0D8, 0x2F9BFF, 0xFF4A3C};
        for (int i = 0; i < names.length; i++) SET.put(names[i], colours[i]);
    }

    private OreScent() {
    }

    static void forget() {
        all = null;
    }

    /** Its colour, or 0 if it is no ore. */
    static int of(BlockState s) {
        Map<Block, Integer> known = all;
        if (known == null) all = known = make();
        return known.getOrDefault(s.getBlock(), 0);
    }

    private static boolean ore(Block b, ResourceLocation id) {
        return id.getPath().endsWith("_ore") || id.getPath().equals("ancient_debris") || id.getPath().matches("(azure|scarlet)_neodymium_(node|pillar)") || b.defaultBlockState().is(ORES);
    }

    /** What is in it: the last word of its tag forge:ores/..., or of its own name. */
    private static String kind(Block b, ResourceLocation id) {
        String tag = b.builtInRegistryHolder().tags().map(TagKey::location).filter(t -> t.getNamespace().equals("forge") && t.getPath().startsWith("ores/")).map(t -> t.getPath().substring(5)).sorted().findFirst().orElse(null);
        if (tag != null) return tag;
        if (id.getPath().contains("_neodymium_")) return id.getPath().substring(0, id.getPath().indexOf('_'));
        String name = id.getPath().replaceAll("_ore$", "");
        return name.substring(name.lastIndexOf('_') + 1);
    }

    private static Map<Block, Integer> make() {
        Map<String, Block> sorted = new TreeMap<>();
        for (var e : ForgeRegistries.BLOCKS.getEntries()) if (ore(e.getValue(), e.getKey().location())) sorted.put(e.getKey().location().toString(), e.getValue());
        Map<String, Integer> kinds = new HashMap<>();
        Map<Block, Integer> out = new HashMap<>();
        sorted.values().forEach(b -> {
            String k = kind(b, ForgeRegistries.BLOCKS.getKey(b));
            if (SET.containsKey(k)) kinds.put(k, SET.get(k));
        });
        sorted.values().forEach(b -> out.put(b, kinds.computeIfAbsent(kind(b, ForgeRegistries.BLOCKS.getKey(b)), k -> free(look(b), kinds))));
        return out;
    }

    /** The colour that stands out of the rock in its texture. */
    private static int look(Block b) {
        TextureAtlasSprite s = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(b.defaultBlockState());
        double r = 0, g = 0, bl = 0, n = 1.0E-6;
        for (int x = 0; x < s.contents().width(); x++) for (int y = 0; y < s.contents().height(); y++) {
            int c = s.getPixelRGBA(0, x, y), cr = c & 255, cg = c >> 8 & 255, cb = c >> 16 & 255, most = Math.max(cr, Math.max(cg, cb)), least = Math.min(cr, Math.min(cg, cb));
            double w = Math.pow((most - least) / 255.0 * 0.8 + most / 255.0 * 0.2, 4);
            r += cr * w;
            g += cg * w;
            bl += cb * w;
            n += w;
        }
        float[] hsv = java.awt.Color.RGBtoHSB((int) (r / n), (int) (g / n), (int) (bl / n), null);
        return Mth.hsvToRgb(hsv[0], Mth.clamp(hsv[1] * 1.3F, 0.35F, 0.9F), Math.max(0.9F, hsv[2])) & 0xFFFFFF;
    }

    private static int free(int c, Map<String, Integer> taken) {
        float[] hsv = java.awt.Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null);
        for (int i = 0; i < 24; i++) {
            int now = Mth.hsvToRgb((hsv[0] + i * 0.045F) % 1, Mth.clamp(hsv[1] - i % 3 * 0.12F, 0.25F, 1), hsv[2]) & 0xFFFFFF;
            if (taken.values().stream().noneMatch(t -> near(t, now))) return now;
        }
        return c;
    }

    private static boolean near(int a, int b) {
        int r = (a >> 16 & 255) - (b >> 16 & 255), g = (a >> 8 & 255) - (b >> 8 & 255), l = (a & 255) - (b & 255);
        return r * r + g * g + l * l < 46 * 46;
    }
}
