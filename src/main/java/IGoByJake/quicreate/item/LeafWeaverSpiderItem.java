package IGoByJake.quicreate.item;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;


/**
 * Leaf Weaver Spider: 1% drop from any leaves (loot modifier quicreate:leaf_weaver_spider). Used on leaves, it is
 * let go and quickly weaves up to {@link LeafWeaving#MAX_BLOCKS} connected leaf blocks into cobweb, spreading out
 * from the one clicked. Cobweb broken with a sword drops string (vanilla), so this is the island's string source.
 * Used up on use. Works from a Create deployer too (it uses items like a player).
 */
public class LeafWeaverSpiderItem extends Item {

    public LeafWeaverSpiderItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (!level.getBlockState(pos).is(BlockTags.LEAVES)) return InteractionResult.PASS;
        if (level instanceof ServerLevel sl) {
            if (!LeafWeaving.start(sl, pos)) return InteractionResult.FAIL;
            sl.playSound(null, pos, SoundEvents.SPIDER_AMBIENT, SoundSource.NEUTRAL, 0.7F, 1.6F);
            Player player = ctx.getPlayer();
            if (player == null || !player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
