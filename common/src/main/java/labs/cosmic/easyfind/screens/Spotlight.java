package labs.cosmic.easyfind.screens;

import labs.cosmic.easyfind.config.EasyConfig;
import labs.cosmic.easyfind.handler.InventoryHandler;
import labs.cosmic.easyfind.handler.SearchHandler;
import labs.cosmic.easyfind.screens.widgets.ResultListWidget;
import labs.cosmic.easyfind.screens.widgets.ResultWidget;
import labs.cosmic.easyfind.screens.widgets.SearchboxWidget;
import labs.cosmic.easyfind.utils.ItemHistory;
//? if >=1.21.11 {
/*import net.minecraft.util.Util;
*///?} else {
import net.minecraft.Util;
//?}
import net.minecraft.client.Minecraft;
//? if >=1.21.9 {
/*import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

public class Spotlight extends Screen {
    final int inputHeight = 16;
    private final ItemHistory itemHistory;
    private final SearchHandler searchManager;
    private SearchboxWidget searchboxWidget;
    private ResultListWidget resultListWidget;
    private String prevQuery;
    private Item lastClickItemEntry;
    private long lastClickTime;
    private static Minecraft client;

    public Spotlight(ItemHistory itemHistory) {
        super(Component.nullToEmpty(I18n.get("efs.title")));
        this.itemHistory = itemHistory;
        this.searchManager = new SearchHandler();
        client = Minecraft.getInstance();
    }

    public static void open(ItemHistory itemHistory) {
        //? if >=26.2 {
        /*Minecraft.getInstance().gui.setScreen(new Spotlight(itemHistory));
        *///?} else {
        Minecraft.getInstance().setScreen(new Spotlight(itemHistory));
        //?}
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();

        Minecraft minecraft = Minecraft.getInstance();

        final int resultBoxWidth = Math.min(super.width / 2, 300);
        final int resultBoxHeight = Math.min(super.height / 2, 300);
        final int searchFieldX = super.width / 2 - resultBoxWidth / 2;
        final int searchFieldY = (super.height / 6) + 6;
        final int resultBoxX = super.width / 2 - resultBoxWidth / 2;
        final int resultBoxY = (super.height / 6) + inputHeight + 6;

        this.searchboxWidget = new SearchboxWidget(
            this,
            minecraft.font,
            searchFieldX,
            searchFieldY,
            resultBoxWidth,
            inputHeight
        );

        this.resultListWidget = new ResultListWidget(
            this,
            minecraft,
            resultBoxX,
            resultBoxWidth,
            resultBoxHeight,
            resultBoxY + 1,
            resultBoxY + resultBoxHeight
        );

        //? if =1.20.1 {
        this.resultListWidget.setLeftPos(resultBoxX);
        //?} elif >=1.21.1 {
        /*this.resultListWidget.setX(resultBoxX);
        *///?}

        super.addRenderableWidget(this.searchboxWidget);
        super.addRenderableWidget(this.resultListWidget);

        // refresh results after resize
        this.prevQuery = null;
        this.setInitialFocus(this.searchboxWidget);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        //? if =1.20.1 {
        if (EasyConfig.darkenBG) this.renderBackground(context);
        //?}
        super.render(context, mouseX, mouseY, delta);
    }

    // vanilla draws the background on 1.21+
    //? if >=1.21.1 {
    /*@Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        if (EasyConfig.darkenBG) super.renderBackground(context, mouseX, mouseY, delta);
    }
    *///?}

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            this.updateResults();
            if (!minecraft.player.getAbilities().instabuild) this.onClose();
        }
    }

    private void search(final String query) {
        if (this.prevQuery != null && this.prevQuery.equals(query)) {
            return;
        }
        this.prevQuery = query;

        List<ResultWidget> results = new ArrayList<>();
        if (query.isEmpty()) {
            if (EasyConfig.saveHistory) this.itemHistory.getItemHistory().forEach(item -> addToResult(results, item));
        } else {
            searchManager.search(query).forEach(item -> addToResult(results, item));
        }

        resultListWidget.setResults(results);
        resultListWidget.setSelected(results.isEmpty() ? null : results.get(0));
        resultListWidget.setScrollAmount(0);
    }

    private void addToResult(List<ResultWidget> results, Item item) {
        assert client.player != null;
        boolean hasFeature = client.player.connection.isFeatureEnabled(item.requiredFeatures());
        if (!hasFeature && !EasyConfig.showDisabledItem) return;
        results.add(new ResultWidget(item, hasFeature));
    }

    private void selectEntry(final ResultWidget entry) {
        this.resultListWidget.setSelected(entry);
        if (!entry.getItem().equals(this.lastClickItemEntry)) {
            this.lastClickItemEntry = null;
        }
    }

    private boolean entryClickHandler(final double mouseX, final double mouseY, final int button) {
        // entry select
        final ResultWidget entry = this.resultListWidget.entryAt(mouseX, mouseY);
        if (entry != null) {
            this.selectEntry(entry);
        }

        // double click exec
        final ResultWidget selectedEntry = this.resultListWidget.getSelected();
        if (selectedEntry != null) {
            final long timeMs = Util.getMillis();
            if (timeMs - this.lastClickTime <= 420
                && this.lastClickItemEntry != null
                && this.lastClickItemEntry.equals(selectedEntry.getItem())) {
                if (button == 0) {
                    this.giveItem(selectedEntry.getItem());
                }
                return true;
            }

            this.lastClickTime = timeMs;
            this.lastClickItemEntry = selectedEntry.getItem();
        }
        return false;
    }

    //? if >=1.21.9 {
    /*@Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.resultListWidget.isMouseOver(event.x(), event.y())
            && this.entryClickHandler(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
    *///?} else {
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.resultListWidget.isMouseOver(mouseX, mouseY)
            && this.entryClickHandler(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
    //?}

    // TODO: Configurable, also refactor this.
    public void giveItem(Item item) {
        InventoryHandler.giveItem(item);
        if (EasyConfig.saveHistory) addToHistory(item);
        boolean keepOpen = EasyConfig.keepScreenOn == EasyConfig.KeepScreen.SHIFT && shiftDown();
        if (!keepOpen) this.onClose();
    }

    private static boolean shiftDown() {
        //? if >=1.21.9 {
        /*return Minecraft.getInstance().hasShiftDown();
        *///?} else {
        return Screen.hasShiftDown();
        //?}
    }

    public void updateResults() {
        this.search(this.searchboxWidget.getValue());
    }

    public ResultListWidget getResultList() {
        return resultListWidget;
    }

    public SearchboxWidget getSearchboxWidget() {
        return searchboxWidget;
    }

    public Queue<Item> getItemHistory() {
        return itemHistory.getItemHistory();
    }

    public void addToHistory(Item item) {
        this.itemHistory.push(item);
    }

}
