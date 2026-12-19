package dev.craftstsinor.thezone.survival;

import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.core.ZoneRegistries;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.bus.api.IEventBus;

/**
 * Survival items, the player attachment and damage types. What each item does lives in
 * data/the_zone/zone_consumable/*.json; the use time and animation are item definition and live here.
 */
public final class SurvivalRegistries {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, TheZone.MODID);

    public static final Supplier<AttachmentType<SurvivalData>> DATA = ATTACHMENTS.register("survival", () -> AttachmentType.builder(SurvivalData::new)
            .serialize(SurvivalData.CODEC)
            // Synced to the owning player only (other players don't need your thirst).
            .sync((holder, to) -> holder == to && !(to instanceof FakePlayer), SurvivalData.STREAM_CODEC)
            .build());

    // Drinks
    public static final DeferredItem<Item> BOTTLED_WATER = drink("bottled_water", 1.6f, 16);
    public static final DeferredItem<Item> CANNED_LEMONADE = drink("canned_lemonade", 1.4f, 16);
    public static final DeferredItem<Item> ENERGY_DRINK = drink("energy_drink", 1.4f, 16);
    public static final DeferredItem<Item> BIRCH_SPIRIT = drink("birch_spirit", 2.0f, 8);
    // Food
    public static final DeferredItem<Item> CANNED_STEW = consumable("canned_stew", Consumables.defaultFood().consumeSeconds(2.4f).build(), 16);
    public static final DeferredItem<Item> ARMY_CRACKERS = consumable("army_crackers", Consumables.defaultFood().consumeSeconds(1.2f).build(), 16);
    // Meds (use time = the medkit "use time" from the spec; using an item already slows you down)
    public static final DeferredItem<Item> BANDAGE = consumable("bandage", med(2.0f), 16);
    public static final DeferredItem<Item> FIELD_MEDKIT = consumable("field_medkit", med(4.0f), 4);
    public static final DeferredItem<Item> RAD_PURGE = consumable("rad_purge", med(1.5f), 8);

    public static final ResourceKey<DamageType> DEHYDRATION = damage("dehydration");
    public static final ResourceKey<DamageType> BLEEDING = damage("bleeding");
    public static final ResourceKey<DamageType> RADIATION = damage("radiation");

    private SurvivalRegistries() {
    }

    private static DeferredItem<Item> drink(String name, float seconds, int stack) {
        return consumable(name, Consumables.defaultDrink().consumeSeconds(seconds).build(), stack);
    }

    private static Consumable med(float seconds) {
        return Consumable.builder().consumeSeconds(seconds).animation(ItemUseAnimation.BOW)
                .noSound().soundAfterConsume(SoundEvents.ARMOR_EQUIP_LEATHER).hasConsumeParticles(false).build();
    }

    private static DeferredItem<Item> consumable(String name, Consumable consumable, int stack) {
        return ZoneRegistries.ITEMS.registerItem(name, Item::new, p -> p.stacksTo(stack).component(DataComponents.CONSUMABLE, consumable));
    }

    private static ResourceKey<DamageType> damage(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, TheZone.id(name));
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}
