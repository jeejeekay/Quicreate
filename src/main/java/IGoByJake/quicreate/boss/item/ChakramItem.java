package IGoByJake.quicreate.boss.item;

import IGoByJake.quicreate.boss.entity.Chakram;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Moon Chakram, made of two edges of the Moonshear's jaws with its little moon between them. Thrown, it is {@link Chakram}.
 * It never leaves the slot it was thrown from: the stack only says that it is out, until it is back or that has taken too long,
 * so it cannot be lost.
 */
public class ChakramItem extends Item {
    /** In the stack while it is out: until when at the latest, and which one it is. */
    private static final String OUT = "Out", WHICH = "Which";
    /** The longest it can be away, in ticks. */
    private static final int AWAY = 400;
    private final Multimap<Attribute, AttributeModifier> inHand = ImmutableMultimap.of(
            Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier", 9, AttributeModifier.Operation.ADDITION),
            Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier", -2.2, AttributeModifier.Operation.ADDITION));

    public ChakramItem() {
        super(new Item.Properties().durability(2400).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(IGoByJake.quicreate.boss.client.ChakramInHand.of());
    }

    public static boolean out(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains(OUT);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (out(stack)) return InteractionResultHolder.fail(stack);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1, 1.25F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.8F);
        if (!level.isClientSide) {
            Chakram thrown = Chakram.fly(player);
            stack.getOrCreateTag().putLong(OUT, level.getGameTime() + AWAY);
            stack.getOrCreateTag().putInt(WHICH, thrown.getId());
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void home(ItemStack stack) {
        stack.removeTagKey(OUT);
        stack.removeTagKey(WHICH);
    }

    /** The one that was thrown is back, or gone. */
    public static void back(Player player, int which) {
        var all = player.getInventory();
        for (int i = 0; i < all.getContainerSize(); i++) {
            ItemStack s = all.getItem(i);
            if (s.getItem() instanceof ChakramItem && out(s) && s.getTag().getInt(WHICH) == which) home(s);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity who, int slot, boolean held) {
        if (!level.isClientSide && out(stack) && (level.getGameTime() > stack.getTag().getLong(OUT) || stack.getTag().getLong(OUT) > level.getGameTime() + AWAY)) home(stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity by) {
        stack.hurtAndBreak(1, by, e -> e.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        return slot == EquipmentSlot.MAINHAND && !out(stack) ? inHand : super.getAttributeModifiers(slot, stack);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack with) {
        return with.is(IGoByJake.quicreate.boss.Bosses.SHEAR_EDGE.get());
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack was, ItemStack now, boolean moved) {
        return moved || !ItemStack.isSameItem(was, now);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.BLUE));
    }
}
