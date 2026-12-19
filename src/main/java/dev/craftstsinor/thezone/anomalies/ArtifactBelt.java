package dev.craftstsinor.thezone.anomalies;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * The artifact belt: a player attachment ({@code the_zone:artifact_belt}) with up to {@link #MAX_SLOTS} artifacts.
 * How many slots are usable comes from the config ({@code beltSlots}); artifacts only work in usable slots.
 * Saved with the player and synced to them (for the belt screen and the HUD).
 */
public final class ArtifactBelt {
    public static final int MAX_SLOTS = 5;

    public static final MapCodec<ArtifactBelt> CODEC = ItemStack.OPTIONAL_CODEC.listOf().fieldOf("items")
            .xmap(ArtifactBelt::fromList, ArtifactBelt::toList);

    public static final StreamCodec<RegistryFriendlyByteBuf, ArtifactBelt> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_LIST_STREAM_CODEC, ArtifactBelt::toList,
            ByteBufCodecs.VAR_INT, ArtifactBelt::activeSlots,
            (items, active) -> {
                ArtifactBelt belt = fromList(items);
                belt.activeSlots = active;
                return belt;
            });

    private final NonNullList<ItemStack> items = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);
    /** Usable slots, set by the server from the config each second (not saved). */
    int activeSlots = 3;
    /** Bumped on every change, so the server knows when to recompute attribute bonuses. */
    int version;
    int appliedVersion = -1;

    public ArtifactBelt() {
    }

    private static ArtifactBelt fromList(List<ItemStack> list) {
        ArtifactBelt belt = new ArtifactBelt();
        for (int i = 0; i < Math.min(list.size(), MAX_SLOTS); i++) {
            belt.items.set(i, list.get(i));
        }
        return belt;
    }

    private List<ItemStack> toList() {
        return new ArrayList<>(items);
    }

    public int activeSlots() {
        return activeSlots;
    }

    public ItemStack get(int slot) {
        return items.get(slot);
    }

    public void set(int slot, ItemStack stack) {
        items.set(slot, stack);
        version++;
    }

    /** Artifacts in the usable slots. */
    public List<ItemStack> worn() {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < Math.min(activeSlots, MAX_SLOTS); i++) {
            if (!items.get(i).isEmpty()) {
                out.add(items.get(i));
            }
        }
        return out;
    }

    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    void changed() {
        version++;
    }
}
