package dev.craftstsinor.thezone.core;

import dev.craftstsinor.thezone.pda.PdaItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registries shared by all systems. Systems add their own entries here as phases land. */
public final class ZoneRegistries {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(TheZone.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, TheZone.MODID);

    public static final DeferredItem<PdaItem> PDA = ITEMS.registerItem("pda", PdaItem::new, p -> p.stacksTo(1));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.the_zone"))
            .icon(() -> PDA.get().getDefaultInstance())
            .displayItems((params, output) -> ITEMS.getEntries().forEach(e -> output.accept(e.get())))
            .build());

    private ZoneRegistries() {
    }

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
    }
}
