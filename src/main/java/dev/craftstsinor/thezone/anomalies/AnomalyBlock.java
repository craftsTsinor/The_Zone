package dev.craftstsinor.thezone.anomalies;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The centre of an anomaly. Invisible and walk-through: you notice it by its particles, haze and sound, or with
 * a detector. Can't be broken in survival. In creative, holding an anomaly item shows its outline so builders can
 * find and remove it. The behaviour is in {@link AnomalyBlockEntity}; its numbers in the {@code the_zone:anomaly} data map.
 */
public class AnomalyBlock extends Block implements EntityBlock {
    private static final VoxelShape MARKER = Block.box(4, 4, 4, 12, 12, 12);
    private final AnomalyKind kind;

    public AnomalyBlock(AnomalyKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public AnomalyKind kind() {
        return kind;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext ec && ec.getEntity() instanceof Player player && player.isCreative()
                && AnomalyRegistries.ANOMALY_ITEMS.values().stream().anyMatch(i -> context.isHoldingItem(i.get()))) {
            return MARKER;
        }
        return Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    /** Not solid, so vanilla would let a bucket of water or lava replace (delete) it. */
    @Override
    protected boolean canBeReplaced(BlockState state, Fluid fluid) {
        return false;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AnomalyBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != AnomalyRegistries.ANOMALY_BLOCK_ENTITY.get()) {
            return null;
        }
        return level.isClientSide()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<AnomalyBlockEntity>) AnomalyBlockEntity::clientTick
                : (BlockEntityTicker<T>) (BlockEntityTicker<AnomalyBlockEntity>) AnomalyBlockEntity::serverTick;
    }
}
