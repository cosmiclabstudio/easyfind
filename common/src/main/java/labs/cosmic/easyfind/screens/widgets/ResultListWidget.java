package labs.cosmic.easyfind.screens.widgets;

import com.mojang.blaze3d.platform.InputConstants;
import labs.cosmic.easyfind.screens.Spotlight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.navigation.ScreenDirection;
//? if >=1.21.9 {
/*import net.minecraft.client.input.KeyEvent;
*///?}
import net.minecraft.network.chat.Component;
import java.awt.*;
import java.util.Collection;
import java.util.Set;
//? if >=1.21.1 {
/*import com.mojang.blaze3d.systems.RenderSystem;
*///?}

public class ResultListWidget extends ObjectSelectionList<ResultWidget> {
    final private Spotlight spotlight;
    final private int entryWidth;
    final private Font font;
    final private int left;
    final private int top;
    private static final int SELECTION_BORDER = 0xFFFFFFFF;
    private static final int ROW_HEIGHT = 24;


    public ResultListWidget(Spotlight screen,
                            Minecraft client,
                            int left,
                            int width,
                            int height,
                            int top,
                            int bottom) {
        //? if =1.20.1 {
        super(client, width, height, top, bottom, ROW_HEIGHT);
        //?} elif >=1.21.1 {
        /*super(client, width, height, top, ROW_HEIGHT);
        *///?}
        this.spotlight = screen;
        this.entryWidth = width;
        this.left = left;
        this.top = top;
        this.font = client.font;
        //? if =1.20.1 {
        this.setRenderBackground(false);
        this.setRenderTopAndBottom(false);
        //?}
    }

    // children() is read-only on 1.21.9+
    public void setResults(Collection<ResultWidget> results) {
        results.forEach(result -> result.owner = this);
        this.replaceEntries(results);
    }

    public int right() {
        return this.left + this.width;
    }

    // top of the row on screen, MIN_VALUE when scrolled out of view
    public int visibleRowTop(ResultWidget entry) {
        int index = this.children().indexOf(entry);
        if (index < 0) return Integer.MIN_VALUE;
        int rowTop = this.getRowTop(index);
        if (rowTop < this.top || rowTop + ROW_HEIGHT > this.top + this.height + 2) return Integer.MIN_VALUE;
        return rowTop;
    }

    public void selectNextEntryInDirection(final ScreenDirection direction) {
        int idx = this.children().indexOf(this.getSelected());
        int nextIdx = direction == ScreenDirection.DOWN ? idx + 1 : idx - 1;
        if (nextIdx >= 0 && nextIdx < this.children().size()) {
            this.setSelected(this.children().get(nextIdx));
        }
    }

    //? if >=1.21.1 {
    /*@Override
    protected void renderListSeparators(GuiGraphics context) {
        // shit just gone lmao
        //? if <=1.21.5 {
        RenderSystem.enableBlend();
         //?}
        context.renderOutline(this.getX(), this.getY() - 1, this.getWidth(), this.getHeight() + 2, Color.WHITE.getRGB()); // border
        //? if <=1.21.5 {
        RenderSystem.disableBlend();
         //?}
    }
    *///?}

    @Override
    public int getRowWidth() {
        //? if >=1.21.9 {
        /*return this.entryWidth - 4;
        *///?} else {
        return this.entryWidth;
        //?}
    }

    // white highlight like 1.21.1, clear of the scrollbar
    //? if >=1.21.9 {
    /*@Override
    protected void renderSelection(GuiGraphics context, ResultWidget entry, int color) {
        int x0 = this.getX() + 2;
        int x1 = this.getX() + this.width - this.scrollbarInset();
        int y0 = entry.getY();
        int y1 = entry.getY() + entry.getHeight();
        context.fill(x0, y0, x1, y1, SELECTION_BORDER);
        context.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFF000000);
    }
    *///?}

    @Override
        //? if <1.21.5 {
    protected int getScrollbarPosition() {
        //?} elif >=1.21.5 {
    /*protected int scrollBarX() {
        *///?}
        //? if >=1.21.9 {
        /*return this.getX() + this.width - 7;
        *///?} elif >=1.21.1 {
        /*return this.getRowRight() - 9;
        *///?} else {
        return this.getRowRight() - 8;
        //?}
    }

    @Override
        //? if =1.20.1 {
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        //?} elif >=1.21.1 {
    /*public void renderWidget(GuiGraphics context, int mouseX, int mouseY, float delta) {
        *///?}
        int left = this.left;
        int top = this.top;
        int right = this.left + this.width;
        int bottom = this.top + this.height;
        int width = this.width;
        int height = this.height;

        // no history found
        if (spotlight.getSearchboxWidget().getValue().isEmpty() && spotlight.getItemHistory().isEmpty()) return;
        // avoid displaying not found on blank search query
        if (spotlight.getSearchboxWidget().getValue().isEmpty() && this.children().isEmpty()) return;

        context.fill(left, top, right, bottom + 1, Color.BLACK.getRGB()); // background

        //Draw border manually on 1.20.1
        //? if =1.20.1 {
        context.fill(left - 1, top - 1, right + 1, top, Color.WHITE.getRGB()); // top
        context.fill(left - 1, bottom, right + 1, bottom + 1, Color.WHITE.getRGB()); // bottom
        context.fill(left - 1, top, left, bottom, Color.WHITE.getRGB()); // left
        context.fill(right, top, right + 1, bottom, Color.WHITE.getRGB()); // right
        //?}
        if (this.children().isEmpty()) {
            final Component text = Component.translatable("efs.404");
            int textWidth = this.font.width(text);
            context.drawString(this.font, text, left + (width / 2) - (textWidth / 2), top + (height / 2) - 5, Color.PINK.getRGB(), true);
        }
        //? if =1.20.1 {
        super.render(context, mouseX, mouseY, delta);
        //?} elif >=1.21.1 {
        /*super.renderWidget(context, mouseX, mouseY, delta);
        *///?}
    }

    // 1.21.9+ positions entries on its own
    //? if <1.21.9 {
    @Override
    protected void renderItem(GuiGraphics context, int mouseX, int mouseY, float delta, int index, int x, int y, int entryWidth, int entryHeight) {
        super.renderItem(context, mouseX, mouseY, delta, index, this.left + 4, y, entryWidth, entryHeight);
    }

    @Override
    protected void renderSelection(GuiGraphics context, int y, int entryWidth, int entryHeight, int borderColor, int fillColor) {
        int i = this.left + (this.width - entryWidth) / 2 + 2;
        int j = this.left + (this.width + entryWidth) / 2 - this.scrollbarInset();

        context.fill(i, y - 2, j, y + entryHeight + 2, SELECTION_BORDER);
        context.fill(i + 1, y - 1, j - 1, y + entryHeight + 1, fillColor);
    }

    private ResultWidget entryAtRow(final double scroll, final double mouseY) {
        int entryY = (int) (mouseY - this.top) - this.headerHeight + (int) scroll - 2;
        if (entryY < 0) return null;
        int n = entryY / this.itemHeight;
        return n < this.children().size() ? this.children().get(n) : null;
    }
    //?}

    private int scrollbarInset() {
        //? if >=1.21.5 {
        /*boolean scrollable = this.maxScrollAmount() > 0;
        *///?} else {
        boolean scrollable = this.getMaxScroll() > 0;
        //?}
        //? if =1.20.1 {
        int scrollbarWidth = 8;
        //?} else {
        /*int scrollbarWidth = 9;
        *///?}
        return scrollable ? scrollbarWidth : 2;
    }

    // mouse click helper
    public ResultWidget entryAt(final double mouseX, final double mouseY) {
        //? if >=1.21.9 {
        /*return this.getEntryAtPosition(mouseX, mouseY);
        *///?} elif >=1.21.5 {
        /*return this.entryAtRow(this.scrollAmount(), mouseY);
        *///?} else {
        return this.entryAtRow(this.getScrollAmount(), mouseY);
        //?}
    }

    public boolean isMouseOver(final double mouseX, final double mouseY) {
        int x = this.left;
        int y = this.top;
        int width = this.width;
        int height = this.height;
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    //? if >=1.21.9 {
    /*@Override
    public boolean keyPressed(KeyEvent event) {
        if (this.handleKey(event.key(), () -> spotlight.getSearchboxWidget().keyPressed(event))) return true;
        return super.keyPressed(event);
    }
    *///?} else {
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.handleKey(keyCode, () -> spotlight.getSearchboxWidget().keyPressed(keyCode, 0, 0))) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    //?}

    private boolean handleKey(int keyCode, Runnable typeIntoSearchbox) {
        if (spotlight.inContainers()) {
            if (keyCode == InputConstants.KEY_LEFT || keyCode == InputConstants.KEY_ESCAPE) {
                spotlight.closeContainers();
                return true;
            }
        } else if (keyCode == InputConstants.KEY_RIGHT && spotlight.openContainers()) {
            return true;
        }
        if (keyCode == InputConstants.KEY_RETURN) {
            ResultWidget selected = this.getSelected();
            if (selected != null) {
                selected.activate(spotlight);
                return true;
            }
        }

        // search box stays locked inside the container list
        if (!spotlight.inContainers() && (keyCode == InputConstants.KEY_BACKSPACE || isPrintableSymbol(keyCode))) {
            SearchboxWidget searchbox = spotlight.getSearchboxWidget();
            spotlight.setFocused(searchbox);
            if (keyCode == InputConstants.KEY_BACKSPACE) {
                searchbox.moveCursorToEnd(/*? >1.21 {*//*false*//*?}*/);
                searchbox.setHighlightPos(0);
            } else {
                typeIntoSearchbox.run();
            }
        }
        return false;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(false);
    }

    // no raw ranges, 26.3+ uses sdl key codes where 0 comes after 9
    private static final Set<Integer> SYMBOLS = Set.of(
        InputConstants.KEY_SPACE, InputConstants.KEY_0, InputConstants.KEY_NUMPAD0,
        InputConstants.KEY_COMMA, InputConstants.KEY_MINUS, InputConstants.KEY_PERIOD, InputConstants.KEY_SLASH,
        InputConstants.KEY_SEMICOLON, InputConstants.KEY_EQUALS, InputConstants.KEY_APOSTROPHE, InputConstants.KEY_GRAVE,
        InputConstants.KEY_LBRACKET, InputConstants.KEY_RBRACKET, InputConstants.KEY_BACKSLASH
    );

    private boolean isPrintableSymbol(int keyCode) {
        return SYMBOLS.contains(keyCode)
            || (keyCode >= InputConstants.KEY_A && keyCode <= InputConstants.KEY_Z)
            || (keyCode >= InputConstants.KEY_1 && keyCode <= InputConstants.KEY_9)
            || (keyCode >= InputConstants.KEY_NUMPAD1 && keyCode <= InputConstants.KEY_NUMPAD9);
    }
}
