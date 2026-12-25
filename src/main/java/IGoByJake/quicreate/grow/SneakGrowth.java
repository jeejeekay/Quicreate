package IGoByJake.quicreate.grow;

import IGoByJake.quicreate.Quicreate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Sneak to grow (replaces Sneaky Tree Growing). A time saver, not a balance mechanic: no cooldown, no cost.
 * <p>
 * Starting to crouch, and every {@link #REPEAT} ticks while crouch is held, pulses every block in a box round the
 * player:
 * <ul>
 *   <li>{@code #quicreate:sneak_grow/no_bonemeal} (grass, moss, nylium): skipped for bone meal, so no flowers.</li>
 *   <li>{@code #quicreate:sneak_grow/ticked} (sugar cane, cactus, nether wart, chorus flowers, budding amethyst,
 *       grass and mycelium for spreading, ...): 3-8 random ticks, the game's own growth step. Stops early once a
 *       plant with an age is fully grown and a tick changes nothing, so short plants take fewer.</li>
 *   <li>Any other {@link BonemealableBlock} (saplings, crops, stems, kelp, vines, berries, modded crops): one bone
 *       meal use, through vanilla's {@link BoneMealItem#applyBonemeal} (Forge's bone meal event, the block's own
 *       success roll), free.</li>
 * </ul>
 * All lists are block tags, so modded plants are added with data only.
 */
@Mod.EventBusSubscriber(modid = Quicreate.MODID)
public final class SneakGrowth {

    /** Ticks between pulses while crouch is held. */
    static final int REPEAT = 10;
    /** Blocks out from the player, sideways. */
    static final int RADIUS = 4;
    /** Blocks below and above the player's feet. */
    static final int DOWN = 2, UP = 2;
    static final int MIN_TICKS = 3, MAX_TICKS = 8;

    static final TagKey<Block> TICKED = tag("sneak_grow/ticked");
    static final TagKey<Block> NO_BONEMEAL = tag("sneak_grow/no_bonemeal");

    /** Ticks each player has held crouch (absent = not crouching). */
    private static final Map<UUID, Integer> HELD = new HashMap<>();

    private SneakGrowth() {
    }

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, new ResourceLocation(Quicreate.MODID, path));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (!(player.level() instanceof ServerLevel level) || player instanceof FakePlayer) return;
        if (!player.isShiftKeyDown() || player.isSpectator()) {
            HELD.remove(player.getUUID());
            return;
        }
        int held = HELD.merge(player.getUUID(), 1, Integer::sum) - 1;
        if (held % REPEAT == 0) pulse(level, player);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        HELD.remove(event.getEntity().getUUID());
    }

    static void pulse(ServerLevel level, Player player) {
        BlockPos feet = player.blockPosition();
        RandomSource random = level.getRandom();
        ItemStack meal = new ItemStack(Items.BONE_MEAL, 64);
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-RADIUS, -DOWN, -RADIUS), feet.offset(RADIUS, UP, RADIUS))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            if (state.is(TICKED)) {
                tickGrow(level, pos.immutable(), random);
            } else if (state.getBlock() instanceof BonemealableBlock && !state.is(NO_BONEMEAL)) {
                meal.setCount(64);
                BlockPos at = pos.immutable();
                if (BoneMealItem.applyBonemeal(meal, level, at, player)) {
                    level.levelEvent(1505, at, 0); // bone meal particles
                }
            }
        }
    }

    /** 3-8 random ticks; stops when a fully grown plant (max age) doesn't change on a tick. */
    static void tickGrow(ServerLevel level, BlockPos pos, RandomSource random) {
        int ticks = MIN_TICKS + random.nextInt(MAX_TICKS - MIN_TICKS + 1);
        boolean changed = false;
        for (int i = 0; i < ticks; i++) {
            BlockState before = level.getBlockState(pos);
            if (!before.is(TICKED) || !before.isRandomlyTicking()) break;
            before.randomTick(level, pos, random);
            BlockState after = level.getBlockState(pos);
            if (after != before) changed = true;
            else if (atMaxAge(before)) break;
        }
        if (changed) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                    3, 0.3, 0.3, 0.3, 0.0);
        }
    }

    private static boolean atMaxAge(BlockState state) {
        for (Property<?> p : state.getProperties()) {
            if (p instanceof IntegerProperty ip && p.getName().equals("age")) {
                int max = ip.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
                return state.getValue(ip) >= max;
            }
        }
        return false;
    }
}
