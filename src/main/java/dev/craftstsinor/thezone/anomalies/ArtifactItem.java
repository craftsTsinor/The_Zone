package dev.craftstsinor.thezone.anomalies;

import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * An artifact. It does nothing in the inventory: it works only on the belt (open it with the belt key, or use the
 * artifact to put it on). Its tooltip lists what it does, read from the {@code the_zone:artifact} data map.
 */
public class ArtifactItem extends Item {
    public ArtifactItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer sp) {
            ArtifactService.equipFromHand(sp, hand);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
        String key = getDescriptionId() + ".lore";
        out.accept(Component.translatable(key).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        ArtifactEffect effect = ArtifactService.effect(stack);
        if (effect != null) {
            describe(effect, out);
        }
        out.accept(Component.translatable("the_zone.artifact.tooltip.hint", Component.keybind("key.the_zone.open_belt")).withStyle(ChatFormatting.GRAY));
    }

    /** Tooltip lines for an artifact effect: good things in green, bad things in red. */
    public static void describe(ArtifactEffect effect, Consumer<Component> out) {
        for (ArtifactEffect.AttributeChange change : effect.attributes()) {
            double amount = change.amount();
            boolean percent = change.operation() != AttributeModifier.Operation.ADD_VALUE;
            double shown = percent ? amount * 100 : amount;
            String key = "attribute.modifier." + (amount >= 0 ? "plus." : "take.") + (percent ? "1" : "0");
            Component name = Component.translatable(change.attribute().value().getDescriptionId());
            out.accept(Component.translatable(key, number(Math.abs(shown)), name).withStyle(change.attribute().value().getStyle(amount >= 0)));
        }
        for (ArtifactEffect.Meter meter : ArtifactEffect.Meter.values()) {
            float v = effect.perMinute(meter);
            if (v != 0) {
                boolean good = (v > 0) == meter.positiveIsGood();
                out.accept(Component.translatable("the_zone.artifact.tooltip.per_minute", signed(v),
                        Component.translatable("the_zone.artifact.meter." + meter.getSerializedName())).withStyle(good ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
        }
        for (AnomalyKind kind : AnomalyKind.values()) {
            float r = effect.resist(kind);
            if (r != 0) {
                // Resistance 0.4 means 40% less damage.
                out.accept(Component.translatable("the_zone.artifact.tooltip.anomaly_damage", signed(-r * 100f), Component.translatable(kind.nameKey()))
                        .withStyle(r > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
        }
        if (effect.carryKg() != 0) {
            out.accept(Component.translatable("the_zone.artifact.tooltip.carry", signed(effect.carryKg()))
                    .withStyle(effect.carryKg() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
    }

    private static String number(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v);
    }

    private static String signed(double v) {
        return (v > 0 ? "+" : "-") + number(Math.abs(v));
    }
}
