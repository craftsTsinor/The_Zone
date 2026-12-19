package dev.craftstsinor.thezone.movement.client;

import com.mojang.math.Axis;
import dev.craftstsinor.thezone.config.ZoneConfig;
import dev.craftstsinor.thezone.lang.client.RtlLayout;
import dev.craftstsinor.thezone.movement.CarryWeight;
import dev.craftstsinor.thezone.movement.MovementData;
import dev.craftstsinor.thezone.movement.MovementRules;
import dev.craftstsinor.thezone.movement.MovementService;
import dev.craftstsinor.thezone.movement.MovementSettings;
import dev.craftstsinor.thezone.net.MovementSettingsPayload;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.joml.Quaternionf;

/**
 * Client side of realistic movement: inertia on the movement keys, head bob, the lean camera and lean pose,
 * no auto-jump, item weight tooltips and the load line in the inventory. Gameplay numbers come from the server
 * ({@link MovementSettings}); only the head bob strength is the player's own choice.
 */
public final class MovementClient {
    /** Movement input after inertia (strafe = x, forward = y). */
    private static Vec2 smoothed = Vec2.ZERO;
    /** The real key input of this tick, put back after the tick so vanilla's double-tap sprint sees the keys. */
    private static Vec2 raw;
    /** Whether each RenderLivingEvent.Pre pushed a pose, so Post pops exactly what Pre pushed. */
    private static final Deque<Boolean> POSE_PUSHED = new ArrayDeque<>();

    private MovementClient() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ZoneKeys::register);
        modBus.addListener(MovementClient::registerPayloads);
        NeoForge.EVENT_BUS.addListener(MovementClient::onInput);
        NeoForge.EVENT_BUS.addListener(MovementClient::onClientTickPre);
        NeoForge.EVENT_BUS.addListener(MovementClient::onClientTickPost);
        NeoForge.EVENT_BUS.addListener(MovementClient::onCameraAngles);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, MovementClient::onRenderLivingPre);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, MovementClient::onRenderLivingPost);
        NeoForge.EVENT_BUS.addListener(MovementClient::onTooltip);
        NeoForge.EVENT_BUS.addListener(MovementClient::onScreenRender);
        NeoForge.EVENT_BUS.addListener(MovementClient::onLogout);
    }

    private static void registerPayloads(RegisterClientPayloadHandlersEvent event) {
        event.register(MovementSettingsPayload.TYPE, (payload, ctx) -> MovementSettings.acceptFromServer(payload.settings()));
    }

    /** Does Zone movement run for the local player right now (server says so)? */
    private static boolean active(LocalPlayer player) {
        return MovementSettings.get(true).enabled() && MovementService.get(player).has(MovementData.FLAG_ACTIVE);
    }

    private static boolean sprintBlocked(LocalPlayer player) {
        return active(player) && (MovementService.get(player).has(MovementData.FLAG_OVERLOADED) || LeanClient.leaning());
    }

    // ---- Inertia ----

    private static void onInput(MovementInputUpdateEvent event) {
        if (!(event.getEntity() instanceof LocalPlayer player)) {
            return;
        }
        ClientInput input = event.getInput();
        Vec2 wanted = input.getMoveVector();
        MovementSettings s = MovementSettings.get(true);
        boolean inertia = active(player) && !player.isPassenger() && !player.getAbilities().flying && !player.isFallFlying()
                && !player.isInWater() && !player.isInLava() && !player.onClimbable();
        if (inertia) {
            float load = MovementService.get(player).load();
            smoothed = MovementRules.inertiaStep(smoothed, wanted, MovementRules.accelTicks(s.accelTicks(), load, s.inertiaLoadFactor()), s.decelTicks());
            input.moveVector = smoothed;
            raw = wanted;
        } else {
            smoothed = wanted;
        }
        if (sprintBlocked(player) && input.keyPresses.sprint()) {
            Input k = input.keyPresses;
            input.keyPresses = new Input(k.forward(), k.backward(), k.left(), k.right(), k.jump(), k.shift(), false);
        }
    }

    // ---- Ticks: auto-jump, lean, sprint ----

    private static void onClientTickPre(ClientTickEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        // Vanilla re-reads the auto-jump option at the end of every player tick, so switch it off before each one.
        if (player != null && active(player) && MovementSettings.get(true).disableAutoJump()) {
            player.autoJumpEnabled = false;
        }
    }

    private static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return;
        }
        LeanClient.tick(mc);
        if (raw != null) {
            // Vanilla arms double-tap-forward sprint from last tick's input; with inertia that would still read
            // "moving forward" for a few ticks after letting go, so hand it the real keys.
            player.input.moveVector = raw;
            raw = null;
        }
        if (player.isSprinting() && sprintBlocked(player)) {
            player.setSprinting(false);
        }
    }

    // ---- Camera: head bob and lean tilt ----

    private static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(event.getCamera().entity() instanceof LocalPlayer player) || !mc.options.getCameraType().isFirstPerson() || !active(player)) {
            return;
        }
        float pt = (float) event.getPartialTick();
        float lean = LeanClient.progress(pt);
        float roll = event.getRoll() + lean * (float) MovementSettings.get(true).leanAngle();
        float pitch = event.getPitch();
        float yaw = event.getYaw();
        double strength = ZoneConfig.HEAD_BOB.get();
        if (strength > 0 && mc.options.bobView().get()) {
            float walk = player.avatarState().getInterpolatedWalkDistance(pt) * (float) Math.PI;
            float bob = player.avatarState().getInterpolatedBob(pt);
            float heavy = 1f + 0.5f * Math.clamp(MovementService.get(player).load(), 0f, 1.5f);
            // bob fades out by itself in the air. A heavier, slower dip on each footfall and a small side-to-side sway, on top of vanilla bobbing.
            pitch += (float) (Math.abs(net.minecraft.util.Mth.cos(walk)) * bob * 6.0 * strength * heavy);
            yaw += (float) (net.minecraft.util.Mth.sin(walk) * bob * 1.5 * strength);
            roll += (float) (net.minecraft.util.Mth.sin(walk) * bob * 2.0 * strength * heavy);
        }
        event.setRoll(roll);
        event.setPitch(pitch);
        event.setYaw(yaw);
    }

    // ---- Lean pose for players seen from outside ----

    private static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?, ?> event) {
        float lean = 0f;
        if (event.getRenderState() instanceof AvatarRenderState state && Minecraft.getInstance().level != null) {
            Entity entity = Minecraft.getInstance().level.getEntity(state.id);
            if (entity instanceof Player player) {
                lean = LeanClient.progressOf(player, event.getPartialTick());
            }
        }
        if (lean == 0f) {
            POSE_PUSHED.push(Boolean.FALSE);
            return;
        }
        AvatarRenderState state = (AvatarRenderState) event.getRenderState();
        float rad = (float) Math.toRadians(-state.bodyRot);
        float angle = (float) Math.toRadians(lean * MovementSettings.get(true).leanAngle());
        // Tilt the whole body about its forward axis, pivoting at the feet.
        float fx = (float) Math.sin(rad);
        float fz = (float) Math.cos(rad);
        event.getPoseStack().pushPose();
        event.getPoseStack().rotate(new Quaternionf().rotateAxis(angle, fx, 0f, fz));
        POSE_PUSHED.push(Boolean.TRUE);
    }

    private static void onRenderLivingPost(RenderLivingEvent.Post<?, ?, ?> event) {
        Boolean pushed = POSE_PUSHED.poll();
        if (Boolean.TRUE.equals(pushed)) {
            event.getPoseStack().popPose();
        }
    }

    // ---- Weight in tooltips and the inventory ----

    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || !MovementSettings.get(true).enabled()) {
            return;
        }
        MovementSettings s = MovementSettings.get(true);
        float total = CarryWeight.stackWeight(stack, s);
        Component line = stack.getCount() > 1
                ? Component.translatable("the_zone.weight.tooltip_stack", kg(CarryWeight.unitWeight(stack.typeHolder(), s)), kg(total))
                : Component.translatable("the_zone.weight.tooltip", kg(total));
        event.getToolTip().add(line.copy().withStyle(ChatFormatting.GRAY));
    }

    private static String kg(float value) {
        return String.format(Locale.ROOT, value < 10f ? "%.2f" : "%.1f", value);
    }

    private static void onScreenRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !active(player)) {
            return;
        }
        MovementData d = MovementService.get(player);
        Font font = Minecraft.getInstance().font;
        Component text = Component.translatable("the_zone.weight.inventory", kg(d.carried()), kg(d.maxCarry()));
        int color = d.has(MovementData.FLAG_OVERLOADED) ? 0xFFE0645A : d.has(MovementData.FLAG_HEAVY) ? 0xFFE0C060 : 0xFFD8D6C8;
        int x = RtlLayout.textStartX(font, text, screen.leftPos, screen.imageWidth, 2);
        event.getGuiGraphics().text(font, text, x, screen.topPos - 10, color, true);
        if (d.has(MovementData.FLAG_OVERLOADED)) {
            Component warn = Component.translatable("the_zone.weight.overloaded");
            // At the far end of the line from the weight (right in LTR, left in RTL).
            int wx = RtlLayout.x(screen.leftPos, screen.imageWidth, screen.imageWidth - 2 - font.width(warn), font.width(warn));
            event.getGuiGraphics().text(font, warn, wx, screen.topPos - 10, 0xFFE0645A, true);
        }
    }

    private static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        MovementSettings.acceptFromServer(null);
        LeanClient.reset();
        smoothed = Vec2.ZERO;
        POSE_PUSHED.clear();
    }
}
