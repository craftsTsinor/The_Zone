package dev.craftstsinor.thezone.survival;

import dev.craftstsinor.thezone.core.TheZone;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;

/** Loads data/&lt;namespace&gt;/zone_consumable/*.json (server side), keyed by item. */
public final class Consumables extends SimpleJsonResourceReloadListener<ConsumableEffect> {
    public static final Identifier ID = TheZone.id("consumables");
    private static volatile Map<Item, ConsumableEffect> byItem = Map.of();

    public Consumables() {
        super(ConsumableEffect.CODEC, FileToIdConverter.json("zone_consumable"));
    }

    @Override
    protected void apply(Map<Identifier, ConsumableEffect> loaded, ResourceManager manager, ProfilerFiller profiler) {
        Map<Item, ConsumableEffect> next = new HashMap<>();
        loaded.forEach((file, effect) -> {
            var item = BuiltInRegistries.ITEM.getOptional(effect.item());
            if (item.isEmpty()) {
                TheZone.LOGGER.error("Consumable file {} names unknown item {}", file, effect.item());
                return;
            }
            if (next.put(item.get(), effect) != null) {
                TheZone.LOGGER.error("Consumable file {}: item {} is already defined by another file", file, effect.item());
            }
        });
        byItem = Map.copyOf(next);
        TheZone.LOGGER.info("Loaded {} consumables", next.size());
    }

    public static ConsumableEffect get(Item item) {
        return byItem.get(item);
    }

    public static int size() {
        return byItem.size();
    }
}
