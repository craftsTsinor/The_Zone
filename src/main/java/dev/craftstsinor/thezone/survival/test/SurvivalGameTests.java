package dev.craftstsinor.thezone.survival.test;

import com.mojang.authlib.GameProfile;
import dev.craftstsinor.thezone.difficulty.DifficultyLevel;
import dev.craftstsinor.thezone.difficulty.DifficultyProfiles;
import dev.craftstsinor.thezone.survival.ConsumableEffect;
import dev.craftstsinor.thezone.survival.Consumables;
import dev.craftstsinor.thezone.survival.SurvivalData;
import dev.craftstsinor.thezone.survival.SurvivalRegistries;
import dev.craftstsinor.thezone.survival.SurvivalRules;
import dev.craftstsinor.thezone.survival.SurvivalService;
import dev.craftstsinor.thezone.survival.SurvivalTuning;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.registries.DeferredItem;

/** GameTests for the survival meters. Registered from ZoneGameTests. */
public final class SurvivalGameTests {
    private SurvivalGameTests() {
    }

    public static void register(BiConsumer<String, Consumer<GameTestHelper>> fn) {
        fn.accept("survival_rates_follow_difficulty", SurvivalGameTests::ratesFollowDifficulty);
        fn.accept("survival_hunger_thirst_drain", SurvivalGameTests::hungerThirstDrain);
        fn.accept("survival_stamina_exhaustion", SurvivalGameTests::staminaExhaustion);
        fn.accept("survival_radiation_damage", SurvivalGameTests::radiationDamage);
        fn.accept("survival_bleeding", SurvivalGameTests::bleeding);
        fn.accept("survival_consumables", SurvivalGameTests::consumables);
        fn.accept("survival_no_free_regen", SurvivalGameTests::noFreeRegen);
        fn.accept("survival_dehydration_hurts", SurvivalGameTests::dehydrationHurts);
        fn.accept("survival_fatigue_effects", SurvivalGameTests::fatigueEffects);
        fn.accept("survival_recipes", SurvivalGameTests::recipes);
    }

    private static SurvivalTuning tuning(DifficultyLevel level) {
        return SurvivalTuning.from(DifficultyProfiles.get(level));
    }

    private static ServerPlayer player(GameTestHelper h, String name) {
        ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        p.getAbilities().invulnerable = false;
        p.setPermanentlyInvulnerable(false);
        // A fake player's client never "loads", and players count as invulnerable until it does.
        p.connection.markClientLoaded();
        p.setHealth(p.getMaxHealth());
        p.setData(SurvivalRegistries.DATA, new SurvivalData());
        return p;
    }

    private static void ratesFollowDifficulty(GameTestHelper h) {
        DifficultyLevel[] levels = DifficultyLevel.values();
        for (DifficultyLevel level : levels) {
            SurvivalTuning t = tuning(level);
            h.assertTrue(t.thirstPerTick() > t.hungerPerTick(), "thirst must drain faster than hunger at " + level.id());
        }
        for (int i = 1; i < levels.length; i++) {
            SurvivalTuning easier = tuning(levels[i - 1]);
            SurvivalTuning harder = tuning(levels[i]);
            h.assertTrue(harder.hungerPerTick() >= easier.hungerPerTick(), "hunger rate drops at " + levels[i].id());
            h.assertTrue(harder.thirstPerTick() >= easier.thirstPerTick(), "thirst rate drops at " + levels[i].id());
            h.assertTrue(harder.fatiguePerTick() >= easier.fatiguePerTick(), "fatigue rate drops at " + levels[i].id());
            h.assertTrue(harder.radiationMult() >= easier.radiationMult(), "radiation rate drops at " + levels[i].id());
        }
        h.succeed();
    }

    private static void hungerThirstDrain(GameTestHelper h) {
        SurvivalTuning t = tuning(DifficultyLevel.DRIFTER);
        SurvivalData walk = new SurvivalData();
        SurvivalData run = new SurvivalData();
        for (int i = 0; i < 6000; i++) {
            SurvivalRules.tick(walk, t, new SurvivalRules.Activity(false, true, false));
            SurvivalRules.tick(run, t, new SurvivalRules.Activity(true, true, false));
        }
        double expectedHunger = SurvivalData.MAX - 6000 * t.hungerPerTick();
        h.assertTrue(Math.abs(walk.hunger() - expectedHunger) < 0.5, "hunger after a quarter day: " + walk.hunger());
        h.assertTrue(walk.thirst() < walk.hunger(), "thirst should be lower than hunger");
        h.assertTrue(run.thirst() < walk.thirst(), "sprinting should cost more thirst");
        h.assertTrue(run.fatigue() > walk.fatigue(), "sprinting should build more fatigue");
        h.succeed();
    }

    private static void staminaExhaustion(GameTestHelper h) {
        SurvivalTuning t = tuning(DifficultyLevel.DRIFTER);
        SurvivalData d = new SurvivalData();
        int ticks = 0;
        while (!d.exhausted() && ticks < 10000) {
            SurvivalRules.tick(d, t, new SurvivalRules.Activity(true, true, false));
            ticks++;
        }
        h.assertTrue(d.exhausted(), "sprinting should run stamina out");
        h.assertValueEqual(d.stamina(), 0f, "stamina at exhaustion");
        SurvivalRules.tick(d, t, SurvivalRules.Activity.IDLE);
        h.assertTrue(d.exhausted(), "still exhausted right after resting starts");
        int rest = 0;
        while (d.exhausted() && rest < 10000) {
            SurvivalRules.tick(d, t, SurvivalRules.Activity.IDLE);
            rest++;
        }
        h.assertFalse(d.exhausted(), "rest should end exhaustion");
        h.assertTrue(d.stamina() >= t.recoverAt(), "sprint allowed only after recovering to the mark");

        // Fatigue and dehydration slow stamina regeneration.
        SurvivalData tired = new SurvivalData();
        tired.setFatigue(100f);
        tired.setThirst(0f);
        h.assertTrue(SurvivalRules.staminaRegenMult(tired, t) < SurvivalRules.staminaRegenMult(new SurvivalData(), t),
                "tired and thirsty players recover slower");
        h.succeed();
    }

    private static void radiationDamage(GameTestHelper h) {
        SurvivalTuning t = tuning(DifficultyLevel.DRIFTER);
        h.assertValueEqual(SurvivalRules.radiationInterval(0f, t), 0, "no radiation, no damage");
        h.assertValueEqual(SurvivalRules.radiationInterval((float) t.radiationStart() - 1f, t), 0, "below the start level");
        int low = SurvivalRules.radiationInterval((float) t.radiationStart(), t);
        int high = SurvivalRules.radiationInterval(SurvivalData.MAX, t);
        h.assertTrue(low > 0 && high > 0 && high < low, "damage gets faster with more radiation");
        SurvivalData d = new SurvivalData();
        d.setRadiation(SurvivalData.MAX);
        float total = 0;
        for (int i = 0; i < high * 3; i++) {
            total += SurvivalRules.tick(d, t, SurvivalRules.Activity.IDLE).radiation();
        }
        h.assertValueEqual(total, 3f, "radiation hits at full dose");
        h.assertTrue(d.has(SurvivalData.FLAG_RADIATION_HURTS), "HUD flag set");
        h.succeed();
    }

    private static void bleeding(GameTestHelper h) {
        SurvivalTuning t = tuning(DifficultyLevel.DRIFTER);
        SurvivalData d = new SurvivalData();
        d.setBleeding(3);
        float total = 0;
        for (int i = 0; i < t.bleedInterval(); i++) {
            total += SurvivalRules.tick(d, t, SurvivalRules.Activity.IDLE).bleeding();
        }
        h.assertValueEqual(total, (float) (3 * t.bleedDamage()), "level 3 bleeds three times per interval");
        if (t.bleedClotTicks() > 0) {
            SurvivalData light = new SurvivalData();
            light.setBleeding(1);
            for (int i = 0; i < t.bleedClotTicks() + 1; i++) {
                SurvivalRules.tick(light, t, SurvivalRules.Activity.IDLE);
            }
            h.assertValueEqual(light.bleeding(), 0, "light bleeding clots");
            h.assertValueEqual(d.bleeding(), 3, "heavy bleeding does not clot");
        }
        ServerPlayer p = player(h, "the_zone-bleed-test");
        SurvivalService.addBleeding(p, 2);
        h.assertValueEqual(SurvivalService.get(p).bleeding(), 2, "bleeding level");
        SurvivalService.consume(p, new ItemStack(SurvivalRegistries.BANDAGE.get()));
        h.assertValueEqual(SurvivalService.get(p).bleeding(), 0, "bandage stops bleeding");
        h.succeed();
    }

    private static void consumables(GameTestHelper h) {
        List<DeferredItem<?>> items = List.of(SurvivalRegistries.BOTTLED_WATER, SurvivalRegistries.CANNED_LEMONADE, SurvivalRegistries.ENERGY_DRINK,
                SurvivalRegistries.BIRCH_SPIRIT, SurvivalRegistries.CANNED_STEW, SurvivalRegistries.ARMY_CRACKERS,
                SurvivalRegistries.BANDAGE, SurvivalRegistries.FIELD_MEDKIT, SurvivalRegistries.RAD_PURGE);
        for (DeferredItem<?> item : items) {
            h.assertTrue(Consumables.get(item.get()) != null, "no consumable data for " + item.getId());
            h.assertTrue(item.get().components().has(DataComponents.CONSUMABLE), item.getId() + " can't be used");
        }
        ServerPlayer p = player(h, "the_zone-consume-test");
        SurvivalData d = SurvivalService.get(p);
        d.setThirst(10f);
        SurvivalService.consume(p, new ItemStack(SurvivalRegistries.BOTTLED_WATER.get()));
        h.assertTrue(d.thirst() > 10f, "water quenches thirst");

        d.setFatigue(80f);
        SurvivalService.consume(p, new ItemStack(SurvivalRegistries.ENERGY_DRINK.get()));
        h.assertTrue(d.fatigue() < 80f, "energy drink lowers fatigue");

        d.setRadiation(50f);
        SurvivalService.consume(p, new ItemStack(SurvivalRegistries.RAD_PURGE.get()));
        h.assertTrue(d.radiation() < 50f, "anti-rad lowers radiation");
        float rad = d.radiation();
        SurvivalService.consume(p, new ItemStack(SurvivalRegistries.BIRCH_SPIRIT.get()));
        h.assertTrue(d.radiation() < rad, "spirits lower radiation a little");
        h.assertTrue(d.blurTicks() > 0, "spirits blur vision");

        d.setRadiation(0f);
        float thirst = d.thirst();
        SurvivalService.consume(p, PotionContents.createItemStack(Items.POTION, Potions.WATER));
        h.assertTrue(d.radiation() > 0f, "raw water is contaminated");
        h.assertTrue(d.thirst() > thirst, "raw water still quenches thirst");
        float r2 = d.radiation();
        SurvivalService.consume(p, PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
        h.assertValueEqual(d.radiation(), r2, "other potions are not water");

        d.setHunger(20f);
        SurvivalService.consume(p, new ItemStack(Items.BREAD));
        h.assertTrue(d.hunger() > 20f, "vanilla food feeds through the hunger meter");

        p.setHealth(5f);
        SurvivalService.consume(p, new ItemStack(SurvivalRegistries.FIELD_MEDKIT.get()));
        h.assertTrue(p.getHealth() > 5f, "medkit heals");
        ConsumableEffect medkit = Consumables.get(SurvivalRegistries.FIELD_MEDKIT.get());
        h.assertTrue(medkit.stopBleeding() > 0, "medkit also stops bleeding");
        h.succeed();
    }

    private static void noFreeRegen(GameTestHelper h) {
        ServerPlayer p = player(h, "the_zone-regen-test");
        p.setHealth(10f);
        for (int i = 0; i < 400; i++) {
            SurvivalService.pinVanillaFood(p, SurvivalService.get(p));
            p.getFoodData().tick(p);
        }
        h.assertValueEqual(p.getHealth(), 10f, "no health regeneration from food");
        h.assertValueEqual(p.getFoodData().getFoodLevel(), SurvivalService.PINNED_FOOD, "vanilla food is pinned");
        SurvivalData d = SurvivalService.get(p);
        d.setExhausted(true);
        SurvivalService.pinVanillaFood(p, d);
        h.assertTrue(p.getFoodData().getFoodLevel() <= 6, "out of stamina: vanilla sprint threshold blocks sprinting");
        h.succeed();
    }

    private static void dehydrationHurts(GameTestHelper h) {
        h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
        ServerPlayer p = player(h, "the_zone-thirst-test");
        SurvivalData d = SurvivalService.get(p);
        d.setThirst(0f);
        SurvivalTuning t = SurvivalService.tuning(p);
        for (int i = 0; i < t.dehydrationInterval() * 2 + 1; i++) {
            SurvivalService.tick(p);
        }
        h.assertTrue(p.getHealth() < p.getMaxHealth(), "zero thirst should hurt");
        h.assertTrue(d.has(SurvivalData.FLAG_SEVERELY_DEHYDRATED), "dehydration flag for the HUD");
        h.succeed();
    }

    /** Until traders and loot arrive (phases 8 and 9), water and meds must be craftable. */
    private static void recipes(GameTestHelper h) {
        for (String name : List.of("bottled_water", "bandage", "field_medkit", "rad_purge")) {
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, dev.craftstsinor.thezone.core.TheZone.id(name));
            h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(key).isPresent(), "missing recipe " + name);
        }
        h.succeed();
    }

    private static void fatigueEffects(GameTestHelper h) {
        SurvivalTuning t = tuning(DifficultyLevel.DRIFTER);
        h.assertValueEqual(SurvivalRules.fatigueSlowdown(0f, t), 0.0, "rested: no slowdown");
        double atMark = SurvivalRules.fatigueSlowdown((float) t.fatigueHigh(), t);
        double full = SurvivalRules.fatigueSlowdown(SurvivalData.MAX, t);
        h.assertTrue(atMark > 0 && full > atMark, "slowdown starts at the mark and grows");
        h.assertTrue(Math.abs(full - t.fatigueSlowdown()) < 1e-6, "full fatigue gives the configured slowdown");
        h.succeed();
    }
}
