package dev.craftstsinor.thezone.movement.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.craftstsinor.thezone.core.TheZone;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/**
 * The mod's key bindings (Options > Controls > The_Zone). Lean defaults to Z and C, not the Q and E of the spec,
 * because Q (drop) and E (inventory) are vanilla keys; players can rebind them.
 */
public final class ZoneKeys {
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(TheZone.id("the_zone"));
    public static final KeyMapping LEAN_LEFT = new KeyMapping("key.the_zone.lean_left", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD, InputConstants.KEY_Z, CATEGORY);
    public static final KeyMapping LEAN_RIGHT = new KeyMapping("key.the_zone.lean_right", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD, InputConstants.KEY_C, CATEGORY);

    /** Opens the artifact belt. B, which vanilla leaves free. */
    public static final KeyMapping OPEN_BELT = new KeyMapping("key.the_zone.open_belt", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYBOARD, InputConstants.KEY_B, CATEGORY);

    private ZoneKeys() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(LEAN_LEFT);
        event.register(LEAN_RIGHT);
        event.register(OPEN_BELT);
    }
}
