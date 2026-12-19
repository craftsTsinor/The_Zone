package dev.craftstsinor.thezone.core.test;

import dev.craftstsinor.thezone.core.CombatTracker;
import dev.craftstsinor.thezone.core.TheZone;
import dev.craftstsinor.thezone.difficulty.DifficultyLevel;
import dev.craftstsinor.thezone.difficulty.DifficultyLever;
import dev.craftstsinor.thezone.difficulty.DifficultyProfile;
import dev.craftstsinor.thezone.difficulty.DifficultyProfiles;
import dev.craftstsinor.thezone.difficulty.DifficultyRules;
import dev.craftstsinor.thezone.difficulty.DifficultyRules.Result;
import dev.craftstsinor.thezone.difficulty.DifficultyState;
import dev.craftstsinor.thezone.survival.test.SurvivalGameTests;
import dev.craftstsinor.thezone.movement.test.MovementGameTests;
import dev.craftstsinor.thezone.anomalies.test.AnomalyGameTests;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's GameTests. Run with ./gradlew runGameTestServer. */
public final class ZoneGameTests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, TheZone.MODID);

    private ZoneGameTests() {
    }

    public static void register(IEventBus modBus) {
        fn("difficulty_profiles_complete", ZoneGameTests::profilesComplete);
        fn("difficulty_profiles_ordered", ZoneGameTests::profilesOrdered);
        fn("difficulty_rules", ZoneGameTests::rules);
        fn("difficulty_lowest_used", ZoneGameTests::lowestUsed);
        fn("combat_detection", ZoneGameTests::combatDetection);
        SurvivalGameTests.register(ZoneGameTests::fn);
        MovementGameTests.register(ZoneGameTests::fn);
        AnomalyGameTests.register(ZoneGameTests::fn);
        FUNCTIONS.register(modBus);
        modBus.addListener(ZoneGameTests::registerTests);
    }

    private static void fn(String name, Consumer<GameTestHelper> test) {
        FUNCTIONS.register(name, () -> test);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(TheZone.id("default"), new TestEnvironmentDefinition.AllOf());
        for (var entry : FUNCTIONS.getEntries()) {
            ResourceKey<Consumer<GameTestHelper>> key = ResourceKey.create(Registries.TEST_FUNCTION, entry.getId());
            event.registerTest(key.identifier(), new FunctionGameTestInstance(key,
                    new TestData<>(env, Identifier.withDefaultNamespace("empty"), 100, 0, true)));
        }
    }

    private static void profilesComplete(GameTestHelper h) {
        h.assertTrue(DifficultyProfiles.isLoaded(), "Not all five difficulty profiles loaded");
        for (DifficultyLevel level : DifficultyLevel.values()) {
            DifficultyProfile p = DifficultyProfiles.get(level);
            for (DifficultyLever lever : DifficultyLever.values()) {
                double v = p.get(lever);
                h.assertTrue(v >= lever.min() && v <= lever.max(), level.id() + "." + lever.key() + " out of range");
            }
        }
        h.succeed();
    }

    /** Harder levels must never be kinder: checks the direction of the main levers. */
    private static void profilesOrdered(GameTestHelper h) {
        DifficultyLever[] rising = {DifficultyLever.ENEMY_ACCURACY, DifficultyLever.DAMAGE_TO_PLAYER_MULT, DifficultyLever.AI_AGGRESSION,
                DifficultyLever.AI_TACTICS, DifficultyLever.MUTANT_DENSITY_MULT, DifficultyLever.TRADER_PRICE_MULT,
                DifficultyLever.HUNGER_RATE_MULT, DifficultyLever.THIRST_RATE_MULT, DifficultyLever.FATIGUE_RATE_MULT,
                DifficultyLever.RADIATION_RATE_MULT, DifficultyLever.FALL_DAMAGE_MULT, DifficultyLever.JAM_CHANCE_MULT, DifficultyLever.FUEL_PRICE_MULT,
                DifficultyLever.STRENGTH_DECAY_MULT, DifficultyLever.ANOMALY_DAMAGE_MULT};
        DifficultyLever[] falling = {DifficultyLever.ENEMY_REACTION_TICKS, DifficultyLever.DAMAGE_FROM_PLAYER_MULT,
                DifficultyLever.LOOT_QUANTITY_MULT, DifficultyLever.STASH_QUANTITY_MULT, DifficultyLever.FUEL_REFILL_RATE_MULT,
                DifficultyLever.EMISSION_WARNING_SECONDS, DifficultyLever.STRENGTH_GAIN_MULT, DifficultyLever.ARTIFACT_SPAWN_MULT};
        DifficultyLevel[] levels = DifficultyLevel.values();
        for (int i = 1; i < levels.length; i++) {
            DifficultyProfile easier = DifficultyProfiles.get(levels[i - 1]);
            DifficultyProfile harder = DifficultyProfiles.get(levels[i]);
            for (DifficultyLever l : rising) {
                h.assertTrue(harder.get(l) >= easier.get(l), l.key() + " should not drop from " + levels[i - 1].id() + " to " + levels[i].id());
            }
            for (DifficultyLever l : falling) {
                h.assertTrue(harder.get(l) <= easier.get(l), l.key() + " should not rise from " + levels[i - 1].id() + " to " + levels[i].id());
            }
        }
        h.succeed();
    }

    private static void rules(GameTestHelper h) {
        long day = 24000;
        DifficultyLevel d = DifficultyLevel.DRIFTER;
        DifficultyLevel v = DifficultyLevel.VETERAN;
        h.assertValueEqual(DifficultyRules.check(d, v, true, false, DifficultyState.NEVER, 5, day), Result.OK, "first change");
        h.assertValueEqual(DifficultyRules.check(d, v, true, true, DifficultyState.NEVER, 5, day), Result.IN_COMBAT, "in combat");
        h.assertValueEqual(DifficultyRules.check(d, v, true, false, 1000, 1000 + day - 1, day), Result.COOLDOWN, "cooldown");
        h.assertValueEqual(DifficultyRules.check(d, v, true, false, 1000, 1000 + day, day), Result.OK, "cooldown over");
        h.assertValueEqual(DifficultyRules.check(d, d, true, false, DifficultyState.NEVER, 5, day), Result.SAME_LEVEL, "same level");
        h.assertValueEqual(DifficultyRules.check(d, v, false, false, DifficultyState.NEVER, 5, day), Result.NO_PERMISSION, "permission");
        h.assertValueEqual(DifficultyRules.cooldownRemaining(1000, 1500, day), day - 500, "remaining");
        h.succeed();
    }

    private static void lowestUsed(GameTestHelper h) {
        DifficultyState s = new DifficultyState(DifficultyLevel.VETERAN, DifficultyLevel.VETERAN, DifficultyState.NEVER, true);
        s.change(DifficultyLevel.DEAD_MAN, 10);
        h.assertValueEqual(s.lowestUsed(), DifficultyLevel.VETERAN, "lowest after raise");
        s.change(DifficultyLevel.TOURIST, 20);
        h.assertValueEqual(s.lowestUsed(), DifficultyLevel.TOURIST, "lowest after lower");
        s.change(DifficultyLevel.ZONE_WALKER, 30);
        h.assertValueEqual(s.lowestUsed(), DifficultyLevel.TOURIST, "lowest is kept");
        h.assertValueEqual(s.current(), DifficultyLevel.ZONE_WALKER, "current");
        h.assertValueEqual(s.lastChangeTick(), 30L, "last change");

        DifficultyState played = new DifficultyState(DifficultyLevel.DRIFTER, DifficultyLevel.DRIFTER, DifficultyState.NEVER, false);
        played.choose(DifficultyLevel.VETERAN, true);
        h.assertValueEqual(played.lowestUsed(), DifficultyLevel.DRIFTER, "first choice keeps the level already played");
        DifficultyState fresh = new DifficultyState(DifficultyLevel.DRIFTER, DifficultyLevel.DRIFTER, DifficultyState.NEVER, false);
        fresh.choose(DifficultyLevel.VETERAN, false);
        h.assertValueEqual(fresh.lowestUsed(), DifficultyLevel.VETERAN, "first choice on a new world");
        h.succeed();
    }

    private static void combatDetection(GameTestHelper h) {
        ServerPlayer player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "the_zone-combat-test"));
        // Fake players start invulnerable, and mobs ignore invulnerable or creative players as targets.
        player.getAbilities().invulnerable = false;
        player.setPermanentlyInvulnerable(false);
        player.setHealth(player.getMaxHealth());
        h.getLevel().getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        player.setPos(h.absoluteVec(net.minecraft.world.phys.Vec3.atCenterOf(new BlockPos(0, 1, 0))));
        h.assertFalse(CombatTracker.isInCombat(player), "Player alone should not be in combat");
        Zombie zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 2));
        zombie.setTarget(player);
        h.assertTrue(CombatTracker.isInCombat(player), "Zombie targeting the player should count as combat");
        zombie.setTarget(null);
        h.assertFalse(CombatTracker.isInCombat(player), "Zombie without target should not count as combat");
        CombatTracker.markHurt(player);
        h.assertTrue(CombatTracker.isInCombat(player), "Recent hit should count as combat");
        CombatTracker.clear(player);
        h.succeed();
    }
}
