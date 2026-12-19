package dev.craftstsinor.rift.survival;

import dev.craftstsinor.rift.core.Rift;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;

/** Loads data/&lt;namespace&gt;/rift_consumable/*.json (server side), keyed by item. */
public final class Consumables extends SimpleJsonResourceReloadListener<ConsumableEffect> {
    public static final Identifier ID = Rift.id("consumables");
    private static volatile Map<Item, ConsumableEffect> byItem = Map.of();

    public Consumables() {
        super(ConsumableEffect.CODEC, FileToIdConverter.json("rift_consumable"));
    }

    @Override
    protected void apply(Map<Identifier, ConsumableEffect> loaded, ResourceManager manager, ProfilerFiller profiler) {
        Map<Item, ConsumableEffect> next = new HashMap<>();
        loaded.forEach((file, effect) -> {
            var item = BuiltInRegistries.ITEM.getOptional(effect.item());
            if (item.isEmpty()) {
                Rift.LOGGER.error("Consumable file {} names unknown item {}", file, effect.item());
                return;
            }
            if (next.put(item.get(), effect) != null) {
                Rift.LOGGER.error("Consumable file {}: item {} is already defined by another file", file, effect.item());
            }
        });
        byItem = Map.copyOf(next);
        Rift.LOGGER.info("Loaded {} Rift consumables", next.size());
    }

    public static ConsumableEffect get(Item item) {
        return byItem.get(item);
    }

    public static int size() {
        return byItem.size();
    }
}
