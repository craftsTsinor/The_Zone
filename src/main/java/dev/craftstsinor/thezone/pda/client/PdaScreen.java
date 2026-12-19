package dev.craftstsinor.thezone.pda.client;

import dev.craftstsinor.thezone.difficulty.client.ClientDifficulty;
import dev.craftstsinor.thezone.difficulty.client.DifficultyScreen;
import dev.craftstsinor.thezone.lang.client.RtlLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * PDA, phase 1 stub: shows the current and lowest-used difficulty and opens the change screen.
 * Map, quests, messages, reputation, Strength and the encyclopedia arrive in phase 8.
 */
public class PdaScreen extends Screen {
    private static final int W = 300;
    private static final int H = 180;
    private int left;
    private int top;

    public PdaScreen() {
        super(Component.translatable("the_zone.pda.title"));
    }

    @Override
    protected void init() {
        left = (this.width - W) / 2;
        top = (this.height - H) / 2;
        Button change = Button.builder(Component.translatable("the_zone.pda.difficulty.change"),
                        b -> this.minecraft.gui.setScreen(new DifficultyScreen(this, false)))
                .bounds(RtlLayout.x(left, W, 12, 140), top + 92, 140, 20).build();
        change.active = ClientDifficulty.mayChange();
        addRenderableWidget(change);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        // Panel first: in 26.4, anything drawn later that overlaps a widget is layered above it.
        g.fill(left, top, left + W, top + H, 0xE0141612);
        g.outline(left, top, W, H, 0xFF5A5E4C);
        super.extractRenderState(g);
        line(g, this.title, top + 10, 0xFFB8D08A);
        line(g, Component.translatable("the_zone.pda.section.difficulty"), top + 36, 0xFFE0D8C0);
        line(g, Component.translatable("the_zone.pda.difficulty.current", ClientDifficulty.current().displayName()), top + 52, 0xFFCFCFC4);
        line(g, Component.translatable("the_zone.pda.difficulty.lowest", ClientDifficulty.lowestUsed().displayName()), top + 66, 0xFFCFCFC4);
        line(g, Component.translatable("the_zone.pda.coming_soon"), top + H - 20, 0xFF7C8070);
    }

    private void line(GuiGraphicsExtractor g, Component text, int y, int color) {
        g.text(this.font, text, RtlLayout.textStartX(this.font, text, left, W, 12), y, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
