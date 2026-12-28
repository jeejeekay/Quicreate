package IGoByJake.quicreate.boss.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

import javax.annotation.Nullable;
import java.util.List;

/** Half of the Cratershear's jaws. An axe that goes through any log at once, and a pair of shears as well; it never wears out, and nothing can be put on it. In a deployer it does the same. */
public class ShearEdgeItem extends AxeItem {
    /** Enough for the hardest log there is, also under water and off the ground. */
    private static final float AT_ONCE = 100000;

    private static final Tier EDGE = new Tier() {
        @Override
        public int getUses() {
            return 0;                                                // it does not wear out
        }

        @Override
        public float getSpeed() {
            return 12;
        }

        @Override
        public float getAttackDamageBonus() {
            return 4;
        }

        @Override
        public int getLevel() {
            return 4;
        }

        @Override
        public int getEnchantmentValue() {
            return 0;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }
    };

    public ShearEdgeItem() {
        super(EDGE, 5, -3, new Properties().rarity(Rarity.RARE).fireResistant());
    }

    /** Tools do not stack unless told to; this one is a material too, and the Cratershear drops two. */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return 16;
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction action) {
        return ToolActions.DEFAULT_AXE_ACTIONS.contains(action) || ToolActions.DEFAULT_SHEARS_ACTIONS.contains(action);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.is(BlockTags.LOGS) ? AT_ONCE : Math.max(super.getDestroySpeed(stack, state), Items.SHEARS.getDestroySpeed(stack, state));
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return super.isCorrectToolForDrops(stack, state) || Items.SHEARS.isCorrectToolForDrops(stack, state);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        InteractionResult as = super.useOn(context);
        return as == InteractionResult.PASS ? Items.SHEARS.useOn(context) : as;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity who, InteractionHand hand) {
        return Items.SHEARS.interactLivingEntity(stack, player, who, hand);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos at, LivingEntity who) {
        return true;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, net.minecraft.world.item.enchantment.Enchantment enchantment) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.BLUE));
    }
}
