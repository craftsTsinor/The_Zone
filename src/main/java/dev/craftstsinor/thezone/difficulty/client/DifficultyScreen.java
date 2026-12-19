package dev.craftstsinor.thezone.difficulty.client;

import dev.craftstsinor.thezone.difficulty.DifficultyLevel;
import dev.craftstsinor.thezone.lang.client.RtlLayout;
import dev.craftstsinor.thezone.net.RequestDifficultyPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

/**
 * Pick a difficulty: the first choice for a new world, or a later raise/lower from the PDA or pause menu.
 * Left column: the five levels. Right column: name and description of the selected level.
 * Both columns swap sides in right-to-left languages.
 */
public class DifficultyScreen extends Screen {
    private static final int LIST_W = 120;
    private static final int GAP = 12;
    private static final int BUTTON_H = 20;

    private final @Nullable Screen parent;
    private final boolean initialChoice;
    private DifficultyLevel selected;
    private final List<Button> levelButtons = new ArrayList<>();
    private Button confirm;
    private int panelLeft;
    private int panelWidth;
    private int top;

    public DifficultyScreen(@Nullable Screen parent, boolean initialChoice) {
        super(Component.translatable(initialChoice ? "the_zone.screen.difficulty.choose_title" : "the_zone.screen.difficulty.change_title"));
        this.parent = parent;
        this.initialChoice = initialChoice;
        this.selected = ClientDifficulty.current();
    }

    @Override
    protected void init() {
        levelButtons.clear();
        panelWidth = Math.min(420, this.width - 40);
        panelLeft = (this.width - panelWidth) / 2;
        top = Math.max(40, this.height / 2 - 80);
        for (DifficultyLevel level : DifficultyLevel.values()) {
            int i = level.ordinal();
            int x = RtlLayout.x(panelLeft, panelWidth, 0, LIST_W);
            Button b = Button.builder(level.displayName(), btn -> select(level))
                    .bounds(x, top + i * (BUTTON_H + 4), LIST_W, BUTTON_H).build();
            levelButtons.add(addRenderableWidget(b));
        }
        int bottom = top + 5 * (BUTTON_H + 4) + 16;
        Component confirmText = Component.translatable(initialChoice ? "the_zone.screen.difficulty.start" : "the_zone.screen.difficulty.apply");
        confirm = addRenderableWidget(Button.builder(confirmText, btn -> confirm())
                .bounds(RtlLayout.x(panelLeft, panelWidth, panelWidth - 150, 150), bottom, 150, BUTTON_H).build());
        {
            Component backText = Component.translatable(initialChoice ? "the_zone.screen.difficulty.later" : "gui.back");
            addRenderableWidget(Button.builder(backText, btn -> onClose())
                    .bounds(RtlLayout.x(panelLeft, panelWidth, 0, 100), bottom, 100, BUTTON_H).build());
        }
        refresh();
    }

    private void select(DifficultyLevel level) {
        selected = level;
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < levelButtons.size(); i++) {
            levelButtons.get(i).active = DifficultyLevel.values()[i] != selected;
        }
        confirm.active = initialChoice
                || (ClientDifficulty.mayChange() && selected != ClientDifficulty.current() && ClientDifficulty.cooldownRemaining() == 0);
    }

    private void confirm() {
        ClientPacketDistributor.sendToServer(new RequestDifficultyPayload(selected, initialChoice));
        if (initialChoice) {
            this.minecraft.gui.setScreen(null);
        } else {
            onClose();
        }
    }

    @Override
    public void tick() {
        refresh();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        g.centeredText(this.font, this.title, this.width / 2, top - 24, 0xFFE0D8C0);

        int textW = panelWidth - LIST_W - GAP;
        int textLeft = RtlLayout.x(panelLeft, panelWidth, LIST_W + GAP, textW);
        int y = top + 2;
        Component name = selected.displayName();
        g.text(this.font, name, RtlLayout.textStartX(this.font, name, textLeft, textW, 0), y, 0xFFFFD27A);
        y += 14;
        for (FormattedCharSequence line : this.font.split(selected.description(), textW)) {
            int lw = this.font.width(line);
            int lx = RtlLayout.isRtl() ? textLeft + textW - lw : textLeft;
            g.text(this.font, line, lx, y, 0xFFCFCFC4);
            y += 10;
        }

        if (!initialChoice) {
            int statusY = top + 5 * (BUTTON_H + 4) + 2;
            Component status = statusLine();
            g.text(this.font, status, RtlLayout.textStartX(this.font, status, panelLeft, panelWidth, 0), statusY, 0xFFA8A89C);
        }
    }

    private Component statusLine() {
        Component lowest = Component.translatable("the_zone.screen.difficulty.lowest", ClientDifficulty.lowestUsed().displayName());
        if (!ClientDifficulty.mayChange()) {
            return Component.translatable("the_zone.difficulty.error.permission");
        }
        long cd = ClientDifficulty.cooldownRemaining();
        if (cd > 0) {
            return Component.translatable("the_zone.screen.difficulty.cooldown_and_lowest",
                    Math.max(1, (cd + 1199) / 1200), ClientDifficulty.lowestUsed().displayName());
        }
        return lowest;
    }

    /** Closing the first-choice screen keeps the default level; the server asks again on the next join. */
    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
