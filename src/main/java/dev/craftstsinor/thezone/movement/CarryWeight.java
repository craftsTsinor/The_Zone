package dev.craftstsinor.thezone.movement;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Item and inventory weights in kilograms. Works on both sides (the item weight data map is synced),
 * so tooltips on the client show the same numbers the server uses.
 */
public final class CarryWeight {
    /** Containers inside containers (a bundle in a shulker box) are counted this deep. */
    private static final int MAX_DEPTH = 3;

    private CarryWeight() {
    }

    /** Weight of a single item of this kind, without anything it contains. */
    public static float unitWeight(Holder<Item> item, MovementSettings s) {
        ItemWeight w = item.getData(MovementRegistries.WEIGHT);
        if (w != null) {
            return w.kg();
        }
        return (float) (item.value() instanceof BlockItem ? s.defaultBlockKg() : s.defaultItemKg());
    }

    /** Weight of a whole stack, including what it carries (shulker boxes, bundles). */
    public static float stackWeight(ItemStack stack, MovementSettings s) {
        return stackWeight(stack, s, 0);
    }

    private static float stackWeight(ItemStack stack, MovementSettings s, int depth) {
        if (stack.isEmpty()) {
            return 0f;
        }
        float total = unitWeight(stack.typeHolder(), s) * stack.getCount();
        if (depth < MAX_DEPTH) {
            float inside = 0f;
            ItemContainerContents container = stack.get(DataComponents.CONTAINER);
            if (container != null) {
                for (ItemStackTemplate t : container.nonEmptyItems()) {
                    inside += stackWeight(t.create(), s, depth + 1);
                }
            }
            BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
            if (bundle != null) {
                for (ItemStackTemplate t : bundle.items()) {
                    inside += stackWeight(t.create(), s, depth + 1);
                }
            }
            // Contents travel with every item of the stack (stacked containers are rare, but count them honestly).
            total += inside * stack.getCount();
        }
        return total;
    }

    /** Everything the player carries: main inventory, hotbar, armor and offhand. */
    public static float inventoryWeight(Inventory inventory, MovementSettings s) {
        float total = 0f;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            total += stackWeight(inventory.getItem(i), s);
        }
        return total;
    }

    /** Max carry weight for a Strength level (0-10): linear from the base to the level-10 value. */
    public static float maxCarry(int strengthLevel, double baseKg, double maxStrengthKg) {
        int level = Math.clamp(strengthLevel, 0, 10);
        return (float) (baseKg + (maxStrengthKg - baseKg) * level / 10.0);
    }
}
