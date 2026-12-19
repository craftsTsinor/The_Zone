package dev.craftstsinor.thezone.anomalies;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * State of one anomaly: idle, winding up after something set it off, or spent (cooldown). The server runs the
 * life cycle and the effects ({@link AnomalyEffects}); the client only shows particles and plays the hum
 * ({@link AnomalyEffects#clientTick}). State changes are sent to clients so the windup shows.
 */
public class AnomalyBlockEntity extends BlockEntity {
    /** How often the anomaly checks whether to grow an artifact. */
    static final int ARTIFACT_CHECK_TICKS = 100;

    private AnomalyState state = AnomalyState.IDLE;
    private int timer;
    private boolean seeded;
    private boolean indexed;
    int age;

    public AnomalyBlockEntity(BlockPos pos, BlockState blockState) {
        super(AnomalyRegistries.ANOMALY_BLOCK_ENTITY.get(), pos, blockState);
    }

    public AnomalyState state() {
        return state;
    }

    public int timer() {
        return timer;
    }

    public AnomalyKind kind() {
        return getBlockState().getBlock() instanceof AnomalyBlock b ? b.kind() : AnomalyKind.GRAVITY;
    }

    /** Sets the life-cycle state (also used by GameTests) and tells nearby clients. */
    public void setState(AnomalyState state, int timer) {
        boolean changed = this.state != state;
        this.state = state;
        this.timer = timer;
        setChanged();
        if (changed && level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    boolean seeded() {
        return seeded;
    }

    void markSeeded() {
        seeded = true;
        setChanged();
    }

    void index(Level level) {
        if (!indexed) {
            indexed = true;
            AnomalyIndex.add(level, worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null) {
            AnomalyIndex.remove(level, worldPosition);
        }
        indexed = false;
    }

    static void serverTick(Level level, BlockPos pos, BlockState blockState, AnomalyBlockEntity be) {
        if (level instanceof ServerLevel serverLevel) {
            be.index(level);
            be.age++;
            AnomalyEffects.serverTick(serverLevel, pos, be);
        }
    }

    static void clientTick(Level level, BlockPos pos, BlockState blockState, AnomalyBlockEntity be) {
        be.index(level);
        be.age++;
        AnomalyEffects.clientTick(level, pos, be);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("state", state.ordinal());
        out.putInt("timer", timer);
        out.putBoolean("seeded", seeded);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        state = AnomalyState.byOrdinal(in.getIntOr("state", 0));
        timer = in.getIntOr("timer", 0);
        seeded = in.getBooleanOr("seeded", false);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
