package dev.craftstsinor.thezone.lang.client;

import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/**
 * Layout helper every custom Zone screen uses, so Hebrew (right-to-left) mirrors correctly.
 * Text shaping itself is done by Minecraft's bidi support; this class mirrors positions and alignment.
 */
public final class RtlLayout {
    private RtlLayout() {
    }

    public static boolean isRtl() {
        return Language.getInstance().isDefaultRightToLeft();
    }

    /** Mirror an element's x inside a container: in RTL, an element at the container's left edge moves to its right edge. */
    public static int x(int containerLeft, int containerWidth, int offsetFromStart, int elementWidth) {
        return isRtl()
                ? containerLeft + containerWidth - offsetFromStart - elementWidth
                : containerLeft + offsetFromStart;
    }

    /** X to draw text so that it is aligned to the reading start of a column (left in LTR, right in RTL). */
    public static int textStartX(Font font, Component text, int containerLeft, int containerWidth, int padding) {
        int w = font.width(text);
        return x(containerLeft, containerWidth, padding, w);
    }

    /** Direction multiplier for things that grow along the reading direction (progress bars, lists of icons). */
    public static int dir() {
        return isRtl() ? -1 : 1;
    }
}
