package dev.craftstsinor.thezone.survival;

import net.minecraft.commands.arguments.IntegerArgument;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.craftstsinor.thezone.core.TheZone;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.CommandPermissionLevels;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /zone survival <meter> [value]} for operators: read or set your own meters, mainly for testing
 * the HUD and effects. {@code /zone survival reset} restores everything to full health.
 */
@EventBusSubscriber(modid = TheZone.MODID)
public final class SurvivalCommand {
    enum Meter { STAMINA, FATIGUE, HUNGER, THIRST, RADIATION, BLEEDING }

    private SurvivalCommand() {
    }

    @SubscribeEvent
    static void register(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> survival = Commands.literal("survival")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS));
        for (Meter meter : Meter.values()) {
            String name = meter.name().toLowerCase(Locale.ROOT);
            int max = meter == Meter.BLEEDING ? SurvivalData.MAX_BLEEDING : (int) SurvivalData.MAX;
            survival.then(Commands.literal(name)
                    .executes(c -> show(c, meter))
                    .then(Commands.argument("value", IntegerArgument.integer(0, max))
                            .executes(c -> set(c, meter, IntegerArgument.getInteger(c, "value")))));
        }
        survival.then(Commands.literal("reset").executes(SurvivalCommand::reset));
        event.getDispatcher().register(Commands.literal("zone").then(survival));
    }

    private static float read(SurvivalData d, Meter m) {
        return switch (m) {
            case STAMINA -> d.stamina();
            case FATIGUE -> d.fatigue();
            case HUNGER -> d.hunger();
            case THIRST -> d.thirst();
            case RADIATION -> d.radiation();
            case BLEEDING -> d.bleeding();
        };
    }

    private static int show(CommandContext<CommandSourceStack> c, Meter m) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        float v = read(SurvivalService.get(player), m);
        c.getSource().sendSuccess(() -> Component.translatable("the_zone.command.survival.value", meterName(m), Math.round(v)), false);
        return Math.round(v);
    }

    private static int set(CommandContext<CommandSourceStack> c, Meter m, float v) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        SurvivalData d = SurvivalService.get(player);
        switch (m) {
            case STAMINA -> {
                d.setStamina(v);
                d.setExhausted(v <= 0f);
            }
            case FATIGUE -> d.setFatigue(v);
            case HUNGER -> d.setHunger(v);
            case THIRST -> d.setThirst(v);
            case RADIATION -> d.setRadiation(v);
            case BLEEDING -> d.setBleeding(Math.round(v));
        }
        c.getSource().sendSuccess(() -> Component.translatable("the_zone.command.survival.set", meterName(m), Math.round(v)), true);
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        SurvivalService.get(player).copyFrom(new SurvivalData());
        player.setHealth(player.getMaxHealth());
        c.getSource().sendSuccess(() -> Component.translatable("the_zone.command.survival.reset"), true);
        return 1;
    }

    private static Component meterName(Meter m) {
        return Component.translatable("the_zone.meter." + m.name().toLowerCase(Locale.ROOT));
    }
}
