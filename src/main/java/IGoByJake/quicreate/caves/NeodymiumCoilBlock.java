package IGoByJake.quicreate.caves;

import net.minecraft.world.level.block.entity.BlockEntityType;
import org.antarcticgardens.cna.content.electricity.generation.coil.GeneratorCoilBlock;
import org.antarcticgardens.cna.content.electricity.generation.coil.GeneratorCoilBlockEntity;

/** New Age's generator coil, wired to the self-spinning {@link NeodymiumCoilBlockEntity}. */
public class NeodymiumCoilBlock extends GeneratorCoilBlock {

    public NeodymiumCoilBlock(Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Class<GeneratorCoilBlockEntity> getBlockEntityClass() {
        return (Class) NeodymiumCoilBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends GeneratorCoilBlockEntity> getBlockEntityType() {
        return NeodymiumContent.COIL_BE.get();
    }
}
