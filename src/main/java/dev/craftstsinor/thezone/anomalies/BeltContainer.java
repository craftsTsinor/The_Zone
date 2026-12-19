package dev.craftstsinor.thezone.anomalies;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The server-side view of a player's artifact belt as a container, for the belt menu. */
public final class BeltContainer implements Container {
    private final ServerPlayer owner;

    public BeltContainer(ServerPlayer owner) {
        this.owner = owner;
    }

    private ArtifactBelt belt() {
        return owner.getData(AnomalyRegistries.BELT);
    }

    @Override
    public int getContainerSize() {
        return ArtifactBelt.MAX_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return belt().isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return belt().get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack stack = belt().get(slot);
        if (stack.isEmpty() || count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = stack.split(count);
        if (stack.isEmpty()) {
            belt().set(slot, ItemStack.EMPTY);
        }
        setChanged();
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = belt().get(slot);
        belt().set(slot, ItemStack.EMPTY);
        setChanged();
        return stack;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        belt().set(slot, stack);
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        belt().changed();
        ArtifactService.markDirty(owner);
    }

    @Override
    public boolean stillValid(Player player) {
        return player == owner && owner.isAlive();
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < ArtifactBelt.MAX_SLOTS; i++) {
            belt().set(i, ItemStack.EMPTY);
        }
        setChanged();
    }
}
