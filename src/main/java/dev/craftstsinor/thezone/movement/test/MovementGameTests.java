package dev.craftstsinor.thezone.movement.test;

import com.mojang.authlib.GameProfile;
import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.difficulty.DifficultyLever;
import dev.craftstsinor.thezone.difficulty.DifficultyService;
import dev.craftstsinor.thezone.movement.CarryWeight;
import dev.craftstsinor.thezone.movement.FootstepSurface;
import dev.craftstsinor.thezone.movement.Footsteps;
import dev.craftstsinor.thezone.movement.MovementData;
import dev.craftstsinor.thezone.movement.MovementRegistries;
import dev.craftstsinor.thezone.movement.MovementRules;
import dev.craftstsinor.thezone.movement.MovementService;
import dev.craftstsinor.thezone.movement.MovementSettings;
import dev.craftstsinor.thezone.survival.SurvivalData;
import dev.craftstsinor.thezone.survival.SurvivalRegistries;
import dev.craftstsinor.thezone.survival.SurvivalService;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** GameTests for realistic movement and carry weight. Registered from ZoneGameTests. */
public final class MovementGameTests {
    private MovementGameTests() {
    }

    public static void register(BiConsumer<String, Consumer<GameTestHelper>> fn) {
        fn.accept("movement_item_weights", MovementGameTests::itemWeights);
        fn.accept("movement_carry_capacity", MovementGameTests::carryCapacity);
        fn.accept("movement_load_curve", MovementGameTests::loadCurve);
        fn.accept("movement_overload", MovementGameTests::overload);
        fn.accept("movement_jump_and_fall", MovementGameTests::jumpAndFall);
        fn.accept("movement_inertia", MovementGameTests::inertia);
        fn.accept("movement_lean", MovementGameTests::lean);
        fn.accept("movement_footstep_surfaces", MovementGameTests::footstepSurfaces);
        fn.accept("movement_heavy_load_thirst", MovementGameTests::heavyLoadThirst);
    }

    private static ServerPlayer player(GameTestHelper h, String name) {
        ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        p.getAbilities().invulnerable = false;
        p.setPermanentlyInvulnerable(false);
        p.connection.markClientLoaded();
        p.setHealth(p.getMaxHealth());
        p.getInventory().clearContent();
        p.setData(MovementRegistries.DATA, new MovementData());
        p.setData(SurvivalRegistries.DATA, new SurvivalData());
        return p;
    }

    private static MovementSettings settings() {
        return MovementSettings.fromConfig();
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-3;
    }

    private static void itemWeights(GameTestHelper h) {
        MovementSettings s = settings();
        float water = CarryWeight.unitWeight(new ItemStack(dev.craftstsinor.thezone.survival.SurvivalRegistries.BOTTLED_WATER.get()).typeHolder(), s);
        h.assertTrue(near(water, 0.55), "bottled water should weigh 0.55 kg from the data map, got " + water);
        h.assertTrue(near(CarryWeight.unitWeight(Items.IRON_INGOT.builtInRegistryHolder(), s), 0.25), "iron ingot from #c:ingots");
        h.assertTrue(near(CarryWeight.unitWeight(Items.CHEST.builtInRegistryHolder(), s), 6.0), "chest from the data map");
        // An item with no entry falls back to the config defaults (block items are heavier).
        h.assertTrue(near(CarryWeight.unitWeight(Items.DIAMOND_BLOCK.builtInRegistryHolder(), s), 2.5), "diamond block from #c:storage_blocks");
        h.assertTrue(near(CarryWeight.unitWeight(Items.FLOWER_POT.builtInRegistryHolder(), s), s.defaultBlockKg()), "unlisted block item uses the block default");
        h.assertTrue(near(CarryWeight.unitWeight(Items.GLOW_INK_SAC.builtInRegistryHolder(), s), s.defaultItemKg()), "unlisted item uses the item default");
        h.assertTrue(near(CarryWeight.stackWeight(new ItemStack(Items.IRON_INGOT, 10), s), 2.5), "stack weight is count x unit");
        // Containers carry their contents' weight.
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.IRON_INGOT, 36))));
        float boxed = CarryWeight.stackWeight(box, s);
        float empty = CarryWeight.stackWeight(new ItemStack(Items.SHULKER_BOX), s);
        h.assertTrue(near(boxed - empty, 25.0), "shulker box contents count, got " + (boxed - empty));
        h.succeed();
    }

    private static void carryCapacity(GameTestHelper h) {
        h.assertTrue(near(CarryWeight.maxCarry(0, 30, 60), 30), "level 0");
        h.assertTrue(near(CarryWeight.maxCarry(5, 30, 60), 45), "level 5");
        h.assertTrue(near(CarryWeight.maxCarry(10, 30, 60), 60), "level 10");
        h.assertTrue(near(CarryWeight.maxCarry(12, 30, 60), 60), "levels above 10 are capped");
        ServerPlayer p = player(h, "the_zone-carry");
        h.assertTrue(near(MovementService.maxCarry(p), ZoneConfig.CARRY_BASE_KG.get()), "no Strength yet: base carry weight");
        MovementService.setStrengthLevelSource(pl -> 10);
        try {
            h.assertTrue(near(MovementService.maxCarry(p), ZoneConfig.CARRY_MAX_STRENGTH_KG.get()), "Strength 10 carries the max");
        } finally {
            MovementService.setStrengthLevelSource(pl -> 0);
        }
        h.succeed();
    }

    private static void loadCurve(GameTestHelper h) {
        MovementRules.LoadTuning t = new MovementRules.LoadTuning(0.5, 0.15, 0.35, 0.8, 1.5);
        h.assertTrue(MovementRules.loadSlowdown(0f, t) == 0 && MovementRules.loadSlowdown(0.5f, t) == 0, "no penalty up to the comfortable load");
        h.assertTrue(near(MovementRules.loadSlowdown(0.75f, t), 0.075), "halfway to max: half the heavy slowdown");
        h.assertTrue(near(MovementRules.loadSlowdown(1f, t), 0.15), "at max carry weight");
        h.assertTrue(near(MovementRules.loadSlowdown(1.01f, t), 0.35 + 0.45 * 0.02), "overloaded jumps to the overload slowdown");
        h.assertTrue(near(MovementRules.loadSlowdown(3f, t), 0.8), "capped at the overload limit");
        float prev = -1;
        for (float load = 0; load <= 2f; load += 0.05f) {
            float v = (float) MovementRules.loadSlowdown(load, t);
            h.assertTrue(v >= prev, "slowdown never drops as the load grows (at " + load + ")");
            prev = v;
        }
        h.assertFalse(MovementRules.overloaded(1f), "exactly at max is not overloaded");
        h.assertTrue(MovementRules.overloaded(1.001f), "above max is overloaded");
        h.succeed();
    }

    private static void overload(GameTestHelper h) {
        ServerPlayer p = player(h, "the_zone-overload");
        double baseSpeed = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        MovementService.refreshWeight(p);
        MovementService.tick(p);
        MovementData d = MovementService.get(p);
        h.assertTrue(d.has(MovementData.FLAG_ACTIVE), "movement runs for a survival player");
        h.assertFalse(d.has(MovementData.FLAG_HEAVY), "empty pack is not heavy");
        h.assertTrue(near(p.getAttributeValue(Attributes.MOVEMENT_SPEED), baseSpeed), "empty pack: full speed");

        p.getInventory().add(new ItemStack(Items.ANVIL));
        MovementService.refreshWeight(p);
        MovementService.tick(p);
        h.assertTrue(d.carried() >= 60f, "an anvil weighs 60 kg, carried " + d.carried());
        h.assertTrue(d.has(MovementData.FLAG_OVERLOADED) && d.has(MovementData.FLAG_HEAVY), "overloaded flags");
        double slow = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        h.assertTrue(slow < baseSpeed * (1 - ZoneConfig.OVERLOAD_SLOWDOWN.get()) + 1e-6, "overloaded is much slower: " + slow);
        h.assertTrue(MovementService.sprintBlocked(p), "no sprinting while overloaded");
        p.setSprinting(true);
        MovementService.tick(p);
        h.assertFalse(p.isSprinting(), "sprint is stopped");
        SurvivalService.tick(p);
        h.assertValueEqual(p.getFoodData().getFoodLevel(), SurvivalService.EXHAUSTED_FOOD, "client is told it can't sprint");

        p.getInventory().clearContent();
        MovementService.refreshWeight(p);
        MovementService.tick(p);
        h.assertFalse(d.has(MovementData.FLAG_OVERLOADED), "dropping the load ends the overload");
        h.assertTrue(near(p.getAttributeValue(Attributes.MOVEMENT_SPEED), baseSpeed), "speed is back");
        h.assertFalse(MovementService.sprintBlocked(p), "sprint allowed again");

        // Creative players carry anything.
        p.getInventory().add(new ItemStack(Items.ANVIL));
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        MovementService.refreshWeight(p);
        MovementService.tick(p);
        h.assertFalse(d.has(MovementData.FLAG_OVERLOADED), "no overload in creative");
        h.assertTrue(near(p.getAttributeValue(Attributes.MOVEMENT_SPEED), baseSpeed), "no slowdown in creative");
        h.succeed();
    }

    private static void jumpAndFall(GameTestHelper h) {
        ServerPlayer p = player(h, "the_zone-jump");
        double baseJump = p.getAttributeValue(Attributes.JUMP_STRENGTH);
        MovementService.refreshWeight(p);
        MovementService.tick(p);
        h.assertTrue(near(p.getAttributeValue(Attributes.JUMP_STRENGTH), baseJump * ZoneConfig.JUMP_STRENGTH_MULT.get()), "lower jump");
        h.assertTrue(near(p.getAttributeValue(Attributes.SAFE_FALL_DISTANCE), ZoneConfig.SAFE_FALL_DISTANCE.get()), "shorter safe fall");
        double mult = DifficultyService.value(h.getLevel().getServer(), DifficultyLever.FALL_DAMAGE_MULT);
        h.assertTrue(near(p.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER), mult), "fall damage follows the difficulty");

        // A 10-block fall: vanilla deals 7, the mod more.
        p.setPos(h.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(1, 1, 1))));
        float before = p.getHealth();
        p.causeFallDamage(10.0, 1.0f, p.damageSources().fall());
        float lost = before - p.getHealth();
        int expected = (int) Math.floor((10.0 - ZoneConfig.SAFE_FALL_DISTANCE.get()) * mult);
        h.assertTrue(lost >= expected - 0.01f && lost > 7f, "fall damage " + lost + ", expected " + expected);

        // Overloaded: even lower jump.
        p.getInventory().add(new ItemStack(Items.ANVIL));
        MovementService.refreshWeight(p);
        MovementService.tick(p);
        h.assertTrue(near(p.getAttributeValue(Attributes.JUMP_STRENGTH),
                baseJump * ZoneConfig.JUMP_STRENGTH_MULT.get() * ZoneConfig.OVERLOAD_JUMP_MULT.get()), "overloaded jump");
        h.assertTrue(p.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER) > mult, "a heavy load makes falls hurt more");
        h.succeed();
    }

    private static void inertia(GameTestHelper h) {
        Vec2 v = Vec2.ZERO;
        Vec2 forward = new Vec2(0f, 1f);
        v = MovementRules.inertiaStep(v, forward, 6, 4);
        h.assertTrue(near(v.y, 1.0 / 6), "first tick: one sixth of full speed, got " + v.y);
        for (int i = 0; i < 5; i++) {
            v = MovementRules.inertiaStep(v, forward, 6, 4);
        }
        h.assertTrue(near(v.y, 1.0), "full speed after the acceleration time");
        v = MovementRules.inertiaStep(v, Vec2.ZERO, 6, 4);
        h.assertTrue(near(v.y, 0.75), "slowing down takes the deceleration time");
        for (int i = 0; i < 3; i++) {
            v = MovementRules.inertiaStep(v, Vec2.ZERO, 6, 4);
        }
        h.assertTrue(near(v.y, 0.0), "stopped");
        h.assertTrue(MovementRules.inertiaStep(Vec2.ZERO, forward, 0, 0).equals(forward), "0 ticks = no inertia");
        h.assertTrue(near(MovementRules.accelTicks(6, 1f, 1.0), 12), "a full pack doubles the acceleration time");
        h.assertTrue(near(MovementRules.accelTicks(6, 0f, 1.0), 6), "an empty pack does not");
        h.succeed();
    }

    private static void lean(GameTestHelper h) {
        int ticks = ZoneConfig.LEAN_TICKS.get();
        double dist = ZoneConfig.LEAN_DISTANCE.get();
        // Facing south (+Z): the player's right is west (-X). A wall right next to the head on the west.
        Vec3 right = MovementRules.rightOf(0f);
        h.assertTrue(near(right.x, -1) && near(right.z, 0), "right of south is west");
        h.setBlock(new BlockPos(0, 1, 1), Blocks.STONE);
        h.setBlock(new BlockPos(0, 2, 1), Blocks.STONE);
        h.setBlock(new BlockPos(0, 3, 1), Blocks.STONE);

        ServerPlayer p = player(h, "the_zone-lean");
        p.setPos(h.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(1, 1, 1))));
        p.setYRot(0f);
        // Spam: only the first packets of the window count, so the flood of "left" after them is ignored.
        for (int i = 0; i < MovementService.LEAN_PACKETS_PER_WINDOW; i++) {
            MovementService.handleLean(p, 1);
        }
        MovementService.handleLean(p, -1);
        for (int i = 0; i < ticks; i++) {
            MovementService.tick(p);
        }
        MovementData d = MovementService.get(p);
        h.assertValueEqual(d.lean(), 1, "packets past the limit are dropped; leaning right");
        h.assertTrue(near(MovementService.leanProgress(p), 1), "full lean after the lean time");
        double wallGap = 0.5 - MovementRules.LEAN_WALL_MARGIN;
        Vec3 eye = MovementService.eyePosition(p);
        h.assertTrue(near(p.getEyePosition().x - eye.x, Math.min(dist, wallGap)), "the wall stops the lean: moved " + (p.getEyePosition().x - eye.x));
        h.assertTrue(MovementService.sprintBlocked(p), "no sprinting while leaning");

        ServerPlayer q = player(h, "the_zone-lean-open");
        q.setPos(h.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(1, 1, 1))));
        q.setYRot(0f);
        MovementService.handleLean(q, -1);
        for (int i = 0; i < ticks; i++) {
            MovementService.tick(q);
        }
        h.assertTrue(near(MovementService.eyePosition(q).x - q.getEyePosition().x, dist), "open side: full lean to the left (east)");
        MovementService.handleLean(q, 0);
        for (int i = 0; i < ticks; i++) {
            MovementService.tick(q);
        }
        h.assertTrue(near(MovementService.leanProgress(q), 0), "back upright");
        h.assertFalse(MovementService.sprintBlocked(q), "sprint allowed again");
        h.succeed();
    }

    private static void footstepSurfaces(GameTestHelper h) {
        check(h, Blocks.GRAVEL, "the_zone:footstep.gravel");
        check(h, Blocks.OAK_PLANKS, "the_zone:footstep.wood");
        check(h, Blocks.STONE, "the_zone:footstep.stone");
        check(h, Blocks.GRASS_BLOCK, "the_zone:footstep.grass");
        check(h, Blocks.IRON_BLOCK, "the_zone:footstep.metal");
        check(h, Blocks.MUD, "the_zone:footstep.mud");
        h.assertTrue(Footsteps.surface(Blocks.DIAMOND_BLOCK.defaultBlockState()) == null, "unmapped blocks keep vanilla steps");
        for (String surface : MovementRegistries.SURFACES) {
            h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.containsKey(dev.craftstsinor.thezone.core.TheZone.id("footstep." + surface)),
                    "footstep sound registered: " + surface);
        }
        h.succeed();
    }

    private static void check(GameTestHelper h, net.minecraft.world.level.block.Block block, String sound) {
        FootstepSurface s = Footsteps.surface(block.defaultBlockState());
        h.assertTrue(s != null && s.sound().toString().equals(sound), block + " should sound like " + sound + ", got " + s);
    }

    private static void heavyLoadThirst(GameTestHelper h) {
        ServerPlayer p = player(h, "the_zone-thirst");
        MovementService.refreshWeight(p);
        MovementService.tick(p);
        h.assertTrue(near(MovementService.thirstMultiplier(p), 1.0), "light pack: normal thirst");
        // 20 kg of iron: above the comfortable half of 30 kg, below the max.
        p.getInventory().add(new ItemStack(Items.IRON_INGOT, 64));
        p.getInventory().add(new ItemStack(Items.IRON_INGOT, 16));
        MovementService.refreshWeight(p);
        MovementService.tick(p);
        MovementData d = MovementService.get(p);
        h.assertTrue(d.has(MovementData.FLAG_HEAVY) && !d.has(MovementData.FLAG_OVERLOADED), "heavy but not overloaded at " + d.carried() + " kg");
        h.assertTrue(near(MovementService.thirstMultiplier(p), ZoneConfig.HEAVY_THIRST_MULT.get()), "heavy load: thirstier");
        h.assertFalse(MovementService.sprintBlocked(p), "heavy (not overloaded) can still sprint");
        h.succeed();
    }
}
