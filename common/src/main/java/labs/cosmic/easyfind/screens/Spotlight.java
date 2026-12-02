package labs.cosmic.easyfind.screens;

import labs.cosmic.easyfind.config.EasyConfig;
import labs.cosmic.easyfind.config.EasyConfigBuilder;
import labs.cosmic.easyfind.handler.InventoryHandler;
import labs.cosmic.easyfind.handler.SearchHandler;
import labs.cosmic.easyfind.screens.widgets.ResultListWidget;
import labs.cosmic.easyfind.screens.widgets.ResultWidget;
import labs.cosmic.easyfind.screens.widgets.SearchboxWidget;
import labs.cosmic.easyfind.utils.ContainerHighlight;
import labs.cosmic.easyfind.utils.ContainerMemory;
import labs.cosmic.easyfind.utils.ItemHistory;
import labs.cosmic.easyfind.utils.QueryParser;
//? if >=1.21.11 {
/*import net.minecraft.util.Util;
*///?} else {
import net.minecraft.Util;
//?}
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
//? if >=1.21.9 {
/*import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.List;
import java.util.Locale;

public class Spotlight extends Screen {
    final int inputHeight = 16;
    private final ItemHistory itemHistory;
    private final SearchHandler searchManager;
    private SearchboxWidget searchboxWidget;
    private ResultListWidget resultListWidget;
    private String prevQuery;
    private ResultWidget lastClickEntry;
    private Map<Item, Integer> carried;
    private Map<Item, List<ContainerMemory.Location>> stored = Map.of();
    private int amount; // creative: "stone x32" gives 32, 0 means one
    private Item drillItem; // showing every container that holds this item
    private long lastClickTime;
    private static Minecraft client;

    public Spotlight(ItemHistory itemHistory) {
        super(Component.nullToEmpty(I18n.get("efs.title")));
        this.itemHistory = itemHistory;
        this.searchManager = new SearchHandler(itemHistory);
        client = Minecraft.getInstance();
    }

    public static void open(ItemHistory itemHistory) {
        show(new Spotlight(itemHistory));
    }

    private static void show(Screen screen) {
        //? if >=26.2 {
        /*Minecraft.getInstance().gui.setScreen(screen);
        *///?} else {
        Minecraft.getInstance().setScreen(screen);
        //?}
    }

    public void openSettings() {
        show(EasyConfigBuilder.init(this));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();

        Minecraft minecraft = Minecraft.getInstance();
        // keep the query when coming back from settings or resizing
        final String previousQuery = this.searchboxWidget == null ? "" : this.searchboxWidget.getValue();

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
        this.searchboxWidget.setValue(previousQuery);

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
        this.renderMoreContainers(context);
    }

    // "+2 →" beside the focused row, outside the list so it isn't clipped
    private void renderMoreContainers(GuiGraphics context) {
        if (this.drillItem != null) return;
        ResultWidget selected = this.resultListWidget.getSelected();
        if (selected == null || !selected.isStored()) return;
        List<ContainerMemory.Location> locations = this.stored.get(selected.getItem());
        if (locations == null || locations.size() < 2) return;
        int rowTop = this.resultListWidget.visibleRowTop(selected);
        if (rowTop == Integer.MIN_VALUE) return;
        String hint = "+" + (locations.size() - 1) + (this.cursorAtEnd() ? " \u2192" : "");
        int x = this.resultListWidget.right() + 6;
        context.drawString(this.font, hint, x, rowTop + 6, 0xFFFFFFFF, true);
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
        if (minecraft.player == null) return;
        if (minecraft.player.isSpectator()) {
            this.onClose();
            return;
        }
        // refresh when the inventory or game mode changes
        Map<Item, Integer> carried = carriedItems();
        if (!Objects.equals(carried, this.carried)) {
            this.carried = carried;
            this.prevQuery = null;
        }
        this.updateResults();
    }

    // item -> count carried outside creative, hotbar first; null means everything is allowed
    private static Map<Item, Integer> carriedItems() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.getAbilities().instabuild) return null;
        Map<Item, Integer> items = new LinkedHashMap<>();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty()) items.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        return items;
    }

    private void search(final String query) {
        if (this.prevQuery != null && this.prevQuery.equals(query)) {
            return;
        }
        this.prevQuery = query;
        if (this.drillItem != null) {
            this.refreshContainers();
            return;
        }
        this.amount = 0;

        Predicate<Item> isCarried = this.carried == null ? item -> true : this.carried::containsKey;
        List<ResultWidget> results = new ArrayList<>();
        LocalPlayer player = Minecraft.getInstance().player;
        // survival also finds items in remembered containers (#3)
        this.stored = this.carried == null || player == null ? Map.of() : ContainerMemory.find(player.level(), player.position());
        if (query.isEmpty()) {
            // survival: history (carried or stored) first, then everything else carried
            Set<Item> items = new LinkedHashSet<>();
            if (EasyConfig.saveHistory) this.itemHistory.getItemHistory().stream().filter(isCarried.or(this.stored::containsKey)).forEach(items::add);
            if (this.carried != null) items.addAll(this.carried.keySet());
            items.forEach(item -> addToResult(results, item));
        } else {
            if (matchesSettings(query)) results.add(ResultWidget.settings());
            this.amount = this.carried == null ? QueryParser.amount(query) : 0;
            String text = this.amount > 0 ? QueryParser.withoutAmount(query) : query;
            Predicate<Item> allowed = isCarried.or(this.stored::containsKey);
            searchManager.search(text, allowed).forEach(item -> addToResult(results, item));
        }

        resultListWidget.setResults(results);
        resultListWidget.setSelected(results.isEmpty() ? null : results.get(0));
        resultListWidget.setScrollAmount(0);
    }

    private void addToResult(List<ResultWidget> results, Item item) {
        assert client.player != null;
        boolean hasFeature = client.player.connection.isFeatureEnabled(item.requiredFeatures());
        if (!hasFeature && !EasyConfig.showDisabledItem) return;
        if (this.carried != null && !this.carried.containsKey(item)) {
            ContainerMemory.Location location = bestLocation(item);
            if (location == null) return;
            ItemStack icon = location.icon() != null ? new ItemStack(location.icon()) : null;
            results.add(new ResultWidget(item, hasFeature, 0, icon, whereText(location)));
            return;
        }
        // creative: what you'll get, nothing for unstackables
        int maxStack = new ItemStack(item).getMaxStackSize();
        if (this.carried == null) {
            int count = maxStack > 1 ? Math.min(this.amount, maxStack) : 0;
            results.add(new ResultWidget(item, hasFeature, count).requestedAmount(count > 0));
            return;
        }
        results.add(new ResultWidget(item, hasFeature, this.carried.getOrDefault(item, 0)));
    }

    // "sett", "settings", "config" etc.
    private static boolean matchesSettings(String query) {
        String text = query.trim().toLowerCase(Locale.ROOT);
        return (text.length() >= 4 && "settings".startsWith(text)) || text.equals("config") || text.equals("configs");
    }

    private void selectEntry(final ResultWidget entry) {
        this.resultListWidget.setSelected(entry);
        if (entry != this.lastClickEntry) {
            this.lastClickEntry = null;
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
                && this.lastClickEntry == selectedEntry) {
                if (button == 0) {
                    selectedEntry.activate(this);
                }
                return true;
            }

            this.lastClickTime = timeMs;
            this.lastClickEntry = selectedEntry;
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
        InventoryHandler.giveItem(item, this.amount);
        if (EasyConfig.saveHistory) addToHistory(item);
        boolean keepOpen = EasyConfig.keepScreenOn == EasyConfig.KeepScreen.SHIFT && shiftDown();
        if (!keepOpen) this.onClose();
    }

    private ContainerMemory.Location bestLocation(Item item) {
        List<ContainerMemory.Location> locations = this.stored.get(item);
        return locations == null || locations.isEmpty() ? null : locations.get(0);
    }

    // "2m · x40"
    private static Component whereText(ContainerMemory.Location location) {
        int distance = (int) Math.round(location.distance());
        return EasyConfig.itemCount == EasyConfig.ItemCount.OFF
            ? Component.translatable("efs.distance", distance)
            : Component.translatable("efs.distanceCount", distance, location.count());
    }

    private boolean cursorAtEnd() {
        return this.searchboxWidget.getCursorPosition() >= this.searchboxWidget.getValue().length();
    }

    public boolean inContainers() {
        return this.drillItem != null;
    }

    public Item containersItem() {
        return this.drillItem;
    }

    // "2 containers x129", under the item name in the header
    public Component containersDetail() {
        List<ContainerMemory.Location> locations = this.stored.getOrDefault(this.drillItem, List.of());
        int total = locations.stream().mapToInt(ContainerMemory.Location::count).sum();
        return Component.translatable(locations.size() == 1 ? "efs.container" : "efs.containers.count", locations.size())
            .append(" x" + total)
            .withStyle(ChatFormatting.GRAY);
    }

    // Right: list every container holding the focused item, search box locked until Left/Esc
    public boolean openContainers() {
        if (this.drillItem != null || !this.cursorAtEnd()) return false;
        ResultWidget selected = this.resultListWidget.getSelected();
        if (selected == null || !selected.isStored()) return false;
        this.drillItem = selected.getItem();
        this.searchboxWidget.setEditable(false);
        this.showContainers();
        return true;
    }

    public void closeContainers() {
        Item item = this.drillItem;
        this.drillItem = null;
        this.searchboxWidget.setEditable(true);
        this.prevQuery = null;
        this.updateResults();
        for (ResultWidget row : this.resultListWidget.children()) {
            if (row.isStored() && row.getItem() == item) {
                this.resultListWidget.setSelected(row);
                break;
            }
        }
    }

    // inventory changed while the list is open
    private void refreshContainers() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) this.stored = ContainerMemory.find(player.level(), player.position());
        if (bestLocation(this.drillItem) == null) {
            this.closeContainers();
            return;
        }
        this.showContainers();
    }

    private void showContainers() {
        List<ResultWidget> rows = new ArrayList<>();
        for (ContainerMemory.Location location : this.stored.getOrDefault(this.drillItem, List.of())) {
            rows.add(ResultWidget.container(location, whereText(location)));
        }
        this.resultListWidget.setResults(rows);
        this.resultListWidget.setSelected(rows.isEmpty() ? null : rows.get(0));
        this.resultListWidget.setScrollAmount(0);
    }

    // Esc steps back out of the container list first
    @Override
    public boolean shouldCloseOnEsc() {
        return this.drillItem == null;
    }

    // outline the best container holding the item
    public void locate(Item item) {
        ContainerMemory.Location location = bestLocation(item);
        if (location != null) this.locate(item, location);
    }

    // a row in the container list
    public void locate(ContainerMemory.Location location) {
        this.locate(this.drillItem, location);
    }

    // counts as using the item, so it shows up in history like a given one
    private void locate(Item item, ContainerMemory.Location location) {
        this.drillItem = null;
        if (item != null && EasyConfig.saveHistory) this.addToHistory(item);
        ContainerHighlight.show(location.pos(), location.other());
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            BlockPos pos = location.pos();
            Component message = Component.translatable("efs.located", location.name(), pos.getX(), pos.getY(), pos.getZ());
            //? if >=26.1 {
            /*player.sendOverlayMessage(message);
            *///?} else {
            player.displayClientMessage(message, true);
            //?}
        }
        this.onClose();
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

    public List<Item> getItemHistory() {
        return itemHistory.getItemHistory();
    }

    public void addToHistory(Item item) {
        String query = this.searchboxWidget.getValue();
        this.itemHistory.push(item, this.amount > 0 ? QueryParser.withoutAmount(query) : query);
    }

}
