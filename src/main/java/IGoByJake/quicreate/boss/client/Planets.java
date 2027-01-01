package IGoByJake.quicreate.boss.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

import com.mojang.math.Axis;
import java.util.Map;

/**
 * How the bosses of Cataclysm and Mowzie's Mobs begin, see {@link Fanfare}: one frame for each planet. From below its own ground breaks up, and
 * out of that a piece of what is built there; above, its fog rolls in. All of it is the blocks themselves, by their names, so that there is no
 * picture of anybody else's in here.
 */
public final class Planets {
    private static final int GO = Fanfare.GO, ROWS = Fanfare.ROWS;
    /** Blocks in a piece of a building: a = wall, b = another stone in it, c = pillar, d = what lies on that, e = light. */
    private static final String[] WALL = {"a...", "aa..", "abaa", "aaaa"}, GATE = {"dbbd", "c..c", "c..c", "c..c"}, BROKEN = {"d...", "c..d", "c..c", "c..c"}, LAMP = {"e", "c", "c", "c"};
    /** Where along the screen they stand; the one that is the planet's own on both sides. */
    private static final float[] AT = {0.03F, 0.18F, 0.345F, 0.45F, 0.57F, 0.695F, 0.85F, 0.98F};

    private static final Look MOON = new Look(new int[]{0xFFFFFF, 0xB8A8F0, 0x7A5CC8, 0x2A2440}, 0xFFF4F0FF, 0xFF9A7CE8, 0xFF120E1E, 0x9488C0, 0x2A2444, 0,
            new String[]{"a.a.a", "aabaa", ".aea.", ".aaa."}, "ad_astra:moon_stone", "ad_astra:moon_cobblestone", "ad_astra:moon_sand",
            "minecraft:end_stone_bricks", "minecraft:purpur_block", "cataclysm:end_stone_pillar", "cataclysm:chiseled_end_stone_bricks", "cataclysm:void_lantern_block");
    private static final Look MARS = new Look(new int[]{0xFFFFFF, 0xFFC890, 0xE07A3C, 0x5A2814}, 0xFFFFF4E4, 0xFFE07A3C, 0xFF24100A, 0xE0935A, 0x8A4424, 0,
            new String[]{"...d...", "..aba..", ".aabaa.", "aaabaaa"}, "ad_astra:mars_stone", "ad_astra:mars_cobblestone", "ad_astra:mars_sand",
            "cataclysm:polished_sandstone", "minecraft:cut_sandstone", "ad_astra:mars_pillar", "minecraft:chiseled_sandstone", "minecraft:chiseled_red_sandstone");
    private static final Look VENUS = new Look(new int[]{0xFFFFFF, 0xFFE890, 0xD8A030, 0x5A4010}, 0xFFFFFBE0, 0xFFE0A830, 0xFF1E1608, 0xE8CC70, 0x94701E, 0,
            new String[]{"d.d..", "c.c..", "abeba", "aaaaa"}, "ad_astra:venus_stone", "ad_astra:venus_cobblestone", "ad_astra:venus_sand",
            "minecraft:deepslate_bricks", "minecraft:polished_deepslate", "cataclysm:stone_pillar", "minecraft:chiseled_deepslate", "minecraft:ochre_froglight");
    private static final Look MERCURY = new Look(new int[]{0xFFFFFF, 0xFFB080, 0xE0502C, 0x4A1420}, 0xFFFFEEE4, 0xFFE0502C, 0xFF1C0A0E, 0x8A4450, 0x2E1018, 0xFF8A3C,
            new String[]{"d...d", "cbbbc", "aeeea", "aaaaa"}, "ad_astra:mercury_stone", "ad_astra:mercury_cobblestone", "minecraft:magma_block",
            "minecraft:polished_blackstone_bricks", "minecraft:nether_bricks", "cataclysm:blackstone_pillar", "minecraft:chiseled_polished_blackstone", "minecraft:shroomlight");
    private static final Look GLACIO = new Look(new int[]{0xFFFFFF, 0xD8F0FF, 0x8CC0E8, 0x5A5A98}, 0xFFFFFFFF, 0xFF7CB4E4, 0xFF101A2C, 0xF4FAFF, 0x9CB4D8, 0,
            new String[]{".aaa.", "ddddd", "c.c.c", "c.c.c"}, "ad_astra:glacio_stone", "ad_astra:permafrost", "minecraft:snow_block",
            "cataclysm:azure_seastone_bricks", "cataclysm:frosted_stone_bricks", "cataclysm:azure_seastone_pillar", "cataclysm:chiseled_azure_seastone", "minecraft:sea_lantern");
    private static final Map<String, Look> BY_NAME = Map.of("moon", MOON, "mars", MARS, "venus", VENUS, "mercury", MERCURY, "glacio", GLACIO);
    /** Where each is at home, for when somebody has called it up elsewhere; all others are from Glacio. */
    private static final Map<String, Look> HOME = Map.of("ender_guardian", MOON, "ancient_remnant", MARS, "sculptor", MARS, "the_harbinger", VENUS, "umvuthi", VENUS, "ignis", MERCURY, "netherite_monstrosity", MERCURY);

    private Planets() {
    }

    /** The server says: this one is after whoever plays here. */
    public static void meets(int id) {
        Minecraft mc = Minecraft.getInstance();
        Entity boss = mc.level == null ? null : mc.level.getEntity(id);
        if (boss == null) return;
        ResourceLocation here = mc.level.dimension().location(), kind = ForgeRegistries.ENTITY_TYPES.getKey(boss.getType());
        Look look = here.getNamespace().equals("ad_astra") ? BY_NAME.get(here.getPath()) : null;
        Fanfare.meets(boss, look != null ? look : HOME.getOrDefault(kind.getPath(), GLACIO), boss::getEyePosition);
    }

    private static final class Look extends Fanfare.Look {
        private final int light, dark, embers;
        private final String[] own;
        private final String[] names;
        /** The ground's three, then a to e. */
        private TextureAtlasSprite[] blocks;

        Look(int[] darts, int ink, int under, int round, int light, int dark, int embers, String[] own, String... names) {
            super(darts, ink, under, round);
            out(6, 4);
            this.light = light;
            this.dark = dark;
            this.embers = embers;
            this.own = own;
            this.names = names;
        }

        // ---- the fog

        private static float smooth(float x, int row, int s) {
            int i = Mth.floor(x);
            return Mth.lerp(Fanfare.ease(x - i), Looks.r(i, s + row), Looks.r(i + 1, s + row));
        }

        private static float puffs(float x, float y, int s) {
            int j = Mth.floor(y);
            return Mth.lerp(Fanfare.ease(y - j), smooth(x, j, s), smooth(x, j + 1, s));
        }

        @Override
        protected float depth(boolean low, int x, float t) {
            return low ? 0 : 13;
        }

        @Override
        protected int hue(boolean low, int x, int y, float deep, float t) {
            float k = Math.max(0, t - GO), up = y + 0.012F * k * k;
            float a = puffs(x * 0.09F + t * 0.035F, up * 0.24F - t * 0.03F, 1100), b = puffs(x * 0.21F - t * 0.06F, up * 0.42F, 1200), n = 0.62F * a + 0.38F * b;
            float thick = (1.12F - up / 11.5F + (n - 0.5F) * 1.25F) * Fanfare.ease(t / 8 - 0.25F * Looks.r(x / 9, 1300)) - 0.045F * k;
            if (thick < 0.12F) return 0;
            int solid = thick > 0.8F ? 0xEE : thick > 0.6F ? 0xCC : thick > 0.42F ? 0x9C : thick > 0.26F ? 0x68 : 0x34;
            if (embers != 0 && k == 0 && Looks.r(x + (int) (t / 3), y - (int) (t / 2) + 1400) > 0.985F) return 0xFF000000 | embers;
            float lit = Mth.clamp((b - 0.25F) * 1.3F + y * 0.035F, 0, 1);
            return solid << 24 | Looks.mix(dark, light, Math.round(lit * 4) / 4F) & 0xFFFFFF;
        }

        // ---- the ground, and what stands on it

        private TextureAtlasSprite[] blocks() {
            if (blocks == null) {
                blocks = new TextureAtlasSprite[names.length];
                for (int i = 0; i < names.length; i++) {
                    Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(names[i]));
                    blocks[i] = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon((b == null || b == Blocks.AIR ? Blocks.STONE : b).defaultBlockState());
                }
            }
            return blocks;
        }

        /** One block with its upper left corner there. */
        private static void block(GuiGraphics g, TextureAtlasSprite s, float x, float y, float size, float light) {
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(size / 16, size / 16, 1);
            g.blit(0, 0, 0, 16, 16, s, light, light, light, 1);
            g.pose().popPose();
        }

        private void piece(GuiGraphics g, String[] rows, int i, float t, int w, int h, float u, float s) {
            int wide = rows[0].length();
            float up = Looks.springs((t - 2 - 5 * Looks.r(i, 1500)) / 5), k = t - GO - 4 * Looks.r(i, 1501), shakes = up < 1 || k > 0 ? 0.2F * Mth.sin(t * 3 + i) * u : 0;
            float x0 = AT[i] * w - wide * s / 2 + shakes, foot = h - (7.5F - (1 - up) * 14 - Looks.gone(true, k)) * u;
            boolean turned = i > AT.length / 2;
            for (int pass = 0; pass < 2; pass++) for (int row = 0; row < rows.length; row++) for (int c = 0; c < wide; c++) {
                char what = rows[row].charAt(turned ? wide - 1 - c : c);
                if (what == '.') continue;
                float x = x0 + c * s, y = foot - (rows.length - row) * s;
                if (pass == 0) {                                          // a dark line round all of it
                    g.pose().pushPose();
                    g.pose().translate(x, y, 0);
                    g.pose().scale(s / 16, s / 16, 1);
                    g.fill(-2, -2, 18, 18, round);
                    g.pose().popPose();
                } else block(g, blocks()[3 + what - 'a'], x, y, s, what == 'e' ? 0.85F + 0.15F * Mth.sin(t * 0.7F + c) : 0.78F - 0.07F * row);
            }
        }

        @Override
        protected void over(GuiGraphics g, float t, int w, int h) {
            float u = h / (float) ROWS, s = 3.2F * u;
            TextureAtlasSprite[] b = blocks();
            for (int i = 0; i < AT.length; i++) piece(g, switch (i) {
                case 1, 6 -> own;
                case 0, 4 -> WALL;
                case 2, 7 -> BROKEN;
                case 5 -> GATE;
                default -> LAMP;
            }, i, t, w, h, u, s);
            for (int i = 0; i < 16; i++) {                                // thrown up as it breaks
                float q = t - 0.5F - 5 * Looks.r(i, 1600), size = s * (0.35F + 0.35F * Looks.r(i, 1601)), high = 7 + (1.5F + 1.1F * Looks.r(i, 1602)) * q - 0.115F * q * q;
                if (q <= 0 || high < 0) continue;
                g.pose().pushPose();
                g.pose().translate((i + 0.2F + 0.6F * Looks.r(i, 1603)) * w / 16 + (Looks.r(i, 1604) - 0.5F) * q * u, h - high * u, 0);
                g.pose().mulPose(Axis.ZP.rotationDegrees(q * 24 * (Looks.r(i, 1605) - 0.5F)));
                g.pose().scale(size / 16, size / 16, 1);
                g.pose().translate(-8, -8, 0);
                g.fill(-2, -2, 18, 18, round);
                g.blit(0, 0, 0, 16, 16, b[i % 2], 0.95F, 0.95F, 0.95F, 1);
                g.pose().popPose();
            }
            int n = (int) (w / s) + 2;
            for (int pass = 0; pass < 2; pass++) for (int c = 0; c < n; c++) {
                float up = Looks.springs((t - 3 * Looks.r(c / 2, 1700)) / 5), high = 3 + (Looks.r(c, 1701) < 0.42F ? 1 : 0) - (Looks.r(c, 1702) < 0.2F ? 1 : 0);
                float top = h - (high * 3.2F * up - Looks.gone(true, t - GO - 3 * Looks.r(c / 2, 1703))) * u, x = (c - 0.4F) * s;
                if (pass == 0) {
                    g.pose().pushPose();
                    g.pose().translate(x, top, 0);
                    g.pose().scale(s / 16, s / 16, 1);
                    g.fill(-2, -2, 18, 16, round);
                    g.pose().popPose();
                } else for (int row = 0; row < high; row++) {
                    float r = Looks.r(c, 1710 + row);
                    if (top + row * s < h) block(g, b[row == 0 && r < 0.6F ? 2 : r < 0.7F ? 0 : 1], x, top + row * s, s, row == 0 ? 1 : 0.85F - 0.12F * row);
                }
            }
            float in = Mth.clamp(t / 5, 0, 1) * (1 - Mth.clamp((t - GO) / 6, 0, 1));                      // darker down there, for the name
            for (int i = 0; i < 10; i++) g.fill(0, Math.round(h - (i + 1) * u), w, Math.round(h - i * u), (int) (in * (i > 8 ? 0x50 : i > 7 ? 0x90 : 0xC0)) << 24 | round & 0xFFFFFF);
            g.flush();
        }
    }
}
