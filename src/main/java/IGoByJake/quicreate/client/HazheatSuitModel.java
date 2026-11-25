package IGoByJake.quicreate.client;

import IGoByJake.quicreate.caves.HazheatSuit;
import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import earth.terrarium.adastra.client.models.armor.SpaceSuitModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

/**
 * The Hazheat Space Suit as worn: Ad Astra's netherite space suit shape (visor, belt, boots) with
 * Quicreate's netherite-and-hazmat texture. Mirrors how Ad Astra draws its own suits.
 */
public class HazheatSuitModel extends HumanoidModel<LivingEntity> {

    public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
        @Override
        public @NotNull HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            @SuppressWarnings("unchecked")
            HumanoidModel<LivingEntity> parent = (HumanoidModel<LivingEntity>) original;
            return new HazheatSuitModel(Minecraft.getInstance().getEntityModels().bakeLayer(SpaceSuitModel.NETHERITE_SPACE_SUIT_LAYER), slot, parent);
        }
    };

    private final ModelPart visor;
    private final ModelPart belt;
    private final ModelPart rightBoot;
    private final ModelPart leftBoot;
    private final EquipmentSlot slot;
    private final HumanoidModel<LivingEntity> parent;

    public HazheatSuitModel(ModelPart root, EquipmentSlot slot, HumanoidModel<LivingEntity> parent) {
        super(root, RenderType::entityTranslucent);
        this.visor = root.getChild("visor");
        this.belt = root.getChild("belt");
        this.rightBoot = root.getChild("right_boot");
        this.leftBoot = root.getChild("left_boot");
        this.slot = slot;
        this.parent = parent;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer ignored, int light, int overlay, float r, float g, float b, float a) {
        VertexConsumer buffer = Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(RenderType.entityTranslucent(HazheatSuit.TEXTURE));
        visor.copyFrom(parent.head);
        belt.copyFrom(parent.body);
        rightBoot.copyFrom(parent.rightLeg);
        leftBoot.copyFrom(parent.leftLeg);
        parent.copyPropertiesTo(this);
        setAllVisible(false);
        switch (slot) {
            case HEAD -> {
                head.visible = true;
                visor.visible = true;
            }
            case CHEST -> {
                body.visible = true;
                rightArm.visible = true;
                leftArm.visible = true;
            }
            case LEGS -> {
                belt.visible = true;
                rightLeg.visible = true;
                leftLeg.visible = true;
            }
            case FEET -> {
                rightBoot.visible = true;
                leftBoot.visible = true;
            }
            default -> {
            }
        }
        super.renderToBuffer(pose, buffer, light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    public void setAllVisible(boolean visible) {
        super.setAllVisible(visible);
        visor.visible = visible;
        belt.visible = visible;
        rightBoot.visible = visible;
        leftBoot.visible = visible;
    }

    @Override
    protected @NotNull Iterable<ModelPart> headParts() {
        return ImmutableList.of(head, visor);
    }

    @Override
    protected @NotNull Iterable<ModelPart> bodyParts() {
        return ImmutableList.of(body, rightArm, leftArm, rightLeg, leftLeg, hat, belt, rightBoot, leftBoot);
    }
}
