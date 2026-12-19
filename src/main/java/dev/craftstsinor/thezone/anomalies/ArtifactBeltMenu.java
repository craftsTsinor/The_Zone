package dev.craftstsinor.thezone.anomalies;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The artifact belt screen's menu: a row of belt slots (artifacts only, one per slot) above the player's inventory.
 * Only the usable slots ({@code beltSlots} in the config) are shown.
 */
public class ArtifactBeltMenu extends AbstractContainerMenu {
    public static final int IMAGE_WIDTH = 176;
    public static final int IMAGE_HEIGHT = 133;
    public static final int BELT_Y = 20;
    public static final int INVENTORY_Y = 51;

    /** Set by the client: mirror the belt row in right-to-left languages (positions only matter on the client). */
    private static java.util.function.BooleanSupplier mirror = () -> false;

    private final int beltSlots;

    /** Server side: slot positions don't matter here, so never mirrored. */
    public ArtifactBeltMenu(int id, Inventory inventory, Container belt, int beltSlots) {
        this(id, inventory, belt, beltSlots, false);
    }

    private ArtifactBeltMenu(int id, Inventory inventory, Container belt, int beltSlots, boolean rtl) {
        super(AnomalyRegistries.BELT_MENU.get(), id);
        this.beltSlots = Math.clamp(beltSlots, 1, ArtifactBelt.MAX_SLOTS);
        int startX = beltStartX(this.beltSlots);
        for (int i = 0; i < this.beltSlots; i++) {
            int col = rtl ? this.beltSlots - 1 - i : i;
            addSlot(new BeltSlot(belt, i, startX + col * 18, BELT_Y));
        }
        addStandardInventorySlots(inventory, 8, INVENTORY_Y);
    }

    public static void setMirror(java.util.function.BooleanSupplier supplier) {
        mirror = supplier;
    }

    /** Client side: the slot count comes from the belt the server synced to us. */
    static ArtifactBeltMenu client(int id, Inventory inventory) {
        int slots = inventory.player.getData(AnomalyRegistries.BELT).activeSlots();
        ArtifactBeltMenu menu = new ArtifactBeltMenu(id, inventory, new SimpleContainer(ArtifactBelt.MAX_SLOTS), slots, mirror.getAsBoolean());
        return menu;
    }

    /** Left edge of the first belt slot (the row is centred). */
    public static int beltStartX(int slots) {
        return (IMAGE_WIDTH - slots * 18) / 2 + 1;
    }

    public int beltSlots() {
        return beltSlots;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < beltSlots) {
            if (!moveItemStackTo(stack, beltSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!ArtifactService.isArtifact(stack) || !moveItemStackTo(stack, 0, beltSlots, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }

    /** A belt slot: artifacts only, one each. */
    static final class BeltSlot extends Slot {
        BeltSlot(Container container, int index, int x, int y) {
            super(container, index, x, y, Slot.Section.CONTAINER);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return ArtifactService.isArtifact(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
