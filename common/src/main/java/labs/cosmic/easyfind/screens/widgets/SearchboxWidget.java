package labs.cosmic.easyfind.screens.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import labs.cosmic.easyfind.screens.Spotlight;
import labs.cosmic.easyfind.utils.QueryParser;
import labs.cosmic.easyfind.utils.SearchResult;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.navigation.ScreenDirection;
//? if >=1.21.9 {
/*import net.minecraft.client.input.KeyEvent;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.FormattedCharSequence;

import java.awt.*;
import java.util.Arrays;

public class SearchboxWidget extends EditBox {
    private final Spotlight spotlight;
    private final Font font;
    private final Component placeholder;
    private static final int HEADER_HEIGHT = 26;

    public SearchboxWidget(Spotlight screen, Font font, int x, int y, int width, int height) {
        super(font, x, y, width, height, Component.translatable("efs.title"));
        this.spotlight = screen;
        this.font = font;
        this.placeholder = Component.translatable("efs.placeholder").withStyle(ChatFormatting.GRAY);

        this.setMaxLength(256);
        this.setEditable(true);
        this.setCanLoseFocus(true);
        this.setTextColor(-1);
        this.setTextColorUneditable(-1);
        //? if >=1.21.9 {
        /*this.addFormatter(SearchboxWidget::highlight);
        *///?} else {
        this.setFormatter(SearchboxWidget::highlight);
        //?}
    }

    private static final int MOD_COLOR = 0xFF69B4;
    private static final int TAG_COLOR = 0x90EE90;
    private static final int PIPE_COLOR = 0xADD8E6;
    private static final int PHRASE_COLOR = 0xF5DEB3;

    // colors @mod, #tag, |, "phrases" and the x32 amount
    private static FormattedCharSequence highlight(String text, int cursorPos) {
        int[] colors = new int[text.length()];
        Arrays.fill(colors, -1);
        for (QueryParser.Token token : QueryParser.tokens(text)) {
            if (token.quoted()) {
                Arrays.fill(colors, token.start(), token.end(), PHRASE_COLOR);
                continue;
            }
            if (token.text().startsWith("@")) Arrays.fill(colors, token.start(), token.end(), MOD_COLOR);
            else if (token.text().startsWith("#")) Arrays.fill(colors, token.start(), token.end(), TAG_COLOR);
            for (int i = token.start(); i < token.end(); i++) {
                if (text.charAt(i) == '|') colors[i] = PIPE_COLOR;
            }
        }
        QueryParser.Token amount = QueryParser.amountToken(text);
        if (amount != null) Arrays.fill(colors, amount.start(), amount.end(), ResultWidget.AMOUNT_COLOR & 0xFFFFFF);

        // one component per run of the same color
        MutableComponent result = Component.literal("");
        int start = 0;
        for (int i = 1; i <= text.length(); i++) {
            if (i < text.length() && colors[i] == colors[start]) continue;
            final int color = colors[start];
            Component part = Component.literal(text.substring(start, i));
            result.append(color == -1 ? part : part.copy().withStyle(style -> style.withColor(color)));
            start = i;
        }
        return result.getVisualOrderText();
    }

    // container list: "← [icon] Diamond / 2 containers x129" over the input box, grown upwards
    private void drawContainersHeader(GuiGraphics context, int mouseX, int mouseY) {
        int left = this.getX();
        int right = left + this.getWidth();
        int bottom = this.getY() + this.getHeight();
        int top = bottom - HEADER_HEIGHT;
        context.fill(left, top, right, bottom, 0xFFA0A0A0);
        context.fill(left + 1, top + 1, right - 1, bottom - 1, 0xFF000000);

        int middle = top + HEADER_HEIGHT / 2;
        String back = "\u2190"; // same style as the "+2 →" hint
        int arrowColor = this.isOverBackArrow(mouseX, mouseY) ? 0xFFFFFFFF : 0xFFA0A0A0;
        context.drawString(this.font, back, left + 5, middle - 4, arrowColor, true);
        int iconX = left + 5 + this.font.width(back) + 4;
        Item item = this.spotlight.containersItem();
        context.renderItem(new ItemStack(item), iconX, middle - 8);
        context.drawString(this.font, Component.translatable(item.getDescriptionId()), iconX + 20, middle - 9, -1, true);
        context.drawString(this.font, this.spotlight.containersDetail(), iconX + 20, middle + 2, -1, true);
    }

    // the "←" plus some padding, full header height so it's easy to hit
    public boolean isOverBackArrow(double mouseX, double mouseY) {
        if (!this.spotlight.inContainers()) return false;
        int left = this.getX();
        int bottom = this.getY() + this.getHeight();
        return mouseX >= left && mouseX < left + 5 + this.font.width("\u2190") + 3
            && mouseY >= bottom - HEADER_HEIGHT && mouseY < bottom;
    }

    //? if >=1.21.9 {
    /*@Override
    public boolean keyPressed(KeyEvent event) {
        return this.handleKey(event.key()) || super.keyPressed(event);
    }
    *///?} else {
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return this.handleKey(keyCode) || super.keyPressed(keyCode, scanCode, modifiers);
    }
    //?}

    private boolean handleKey(int keyCode) {
        if (this.spotlight.inContainers()) {
            if (keyCode == InputConstants.KEY_LEFT || keyCode == InputConstants.KEY_ESCAPE) {
                this.spotlight.closeContainers();
                return true;
            }
        } else if (keyCode == InputConstants.KEY_RIGHT && this.spotlight.openContainers()) {
            return true;
        }
        // Move selection down on key down
        if (keyCode == InputConstants.KEY_DOWN) {
            this.spotlight.getResultList().selectNextEntryInDirection(ScreenDirection.DOWN);
        }
        final SearchResult result = SearchResult.fromKeyCode(keyCode);
        if (result != null) {
            final ResultWidget resultWidgetEntry = this.spotlight.getResultList().getSelected();
            if (resultWidgetEntry != null) {
                resultWidgetEntry.activate(spotlight);
            }
            return true;
        }
        return false;
    }

    @Override
        //? if =1.20.1 {
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        //?} elif >=1.21.1 {
    /*public void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.renderWidget(context, mouseX, mouseY, delta);
        *///?}
        if (this.spotlight.inContainers()) {
            this.drawContainersHeader(context, mouseX, mouseY);
            return;
        }
        if (this.placeholder != null && this.getValue().isEmpty()) {
            context.drawString(
                this.font,
                this.placeholder,
                this.getX() + 4,
                this.getY() + (this.getHeight() - 8) / 2,
                Color.GRAY.getRGB()
            );
        }
    }
}
