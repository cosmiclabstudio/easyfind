package labs.cosmic.easyfind.screens;

import com.mojang.blaze3d.platform.InputConstants;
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
import labs.cosmic.easyfind.utils.RegistryProvider;
import labs.cosmic.easyfind.utils.StackInfo;
//? if >=26.1 {
/*import net.minecraft.util.Util;
*///?} else {
import net.minecraft.Util;
//?}
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
//? if >=1.21.9 {
/*import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
*///?}
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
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
    private static final String STORED = "s\n"; // marks a stored variant in search hits
    private static final int MAX_ROWS = 50;
    private final ItemHistory itemHistory;
    private final SearchHandler searchManager;
    private SearchboxWidget searchboxWidget;
    private ResultListWidget resultListWidget;
    private String prevQuery;
    private ResultWidget lastClickEntry;
    private Map<Item, Integer> carried;
    // renamed/enchanted stacks carried: item -> variant key -> stack
    private record StackVariant(ItemStack display, String customName, String specialName, List<String> enchantments, int count) {}
    private Map<Item, Map<String, StackVariant>> variants = Map.of();
    private Map<Item, Map<String, Integer>> variantCounts = Map.of(); // ItemStack has no equals, compare this instead
    private List<String> queryTerms = List.of();
    private Map<Item, List<ContainerMemory.Location>> stored = Map.of();
    private Map<Item, Map<String, ContainerMemory.VariantLocations>> storedVariants = Map.of(); // renamed/enchanted stacks in containers
    private int amount; // creative: "stone x32" gives 32, 0 means one
    private Item drillItem; // showing every container that holds this item
    private int[] hintBounds; // "+2 →" click area, null when hidden
    private int focusFrames; // keep grabbing focus for a few frames after opening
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
        this.focusFrames = 5;
        // focus the search box with a fake Tab, setInitialFocus gets lost in some modpacks
        //? if >=1.21.9 {
        /*this.keyPressed(new KeyEvent(InputConstants.KEY_TAB, 0, 0));
        *///?} else {
        this.keyPressed(InputConstants.KEY_TAB, 0, 0);
        //?}
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        //? if =1.20.1 {
        if (EasyConfig.darkenBG) this.renderBackground(context);
        //?}
        // other mods may grab focus right after we open, take it back
        if (this.focusFrames > 0) {
            this.focusFrames--;
            if (this.getFocused() != this.searchboxWidget) this.setFocused(this.searchboxWidget);
        }
        super.render(context, mouseX, mouseY, delta);
        this.renderMoreContainers(context, mouseX, mouseY);
    }

    // 1.21+ runs its own Tab step after init when opened by key, which skipped past the search box
    //? if >=1.21.1 {
    /*@Override
    protected void setInitialFocus() {
        this.setFocused(this.searchboxWidget);
    }
    *///?}

    // popover beside the focused stored row: "9m · x23", then "+3 others →" to open the list
    private void renderMoreContainers(GuiGraphics context, int mouseX, int mouseY) {
        this.hintBounds = null;
        if (this.drillItem != null) return;
        ResultWidget selected = this.resultListWidget.getSelected();
        if (selected == null || !selected.isStored()) return;
        int rowTop = this.resultListWidget.visibleRowTop(selected);
        if (rowTop == Integer.MIN_VALUE) return;

        Component where = selected.getWhereText();
        List<ContainerMemory.Location> locations = selected.getVariant() == null ? this.stored.get(selected.getItem()) : null;
        int more = locations == null ? 0 : locations.size() - 1;
        Component others = more <= 0 ? null : Component.translatable(more == 1 ? "efs.containers.other" : "efs.containers.others", more)
            .append(" \u2192");

        int pad = 5;
        int left = this.resultListWidget.right() + 8;
        int top = rowTop + 3;
        int width = Math.max(this.font.width(where), others == null ? 0 : this.font.width(others)) + pad * 2;
        int line = 8 + pad * 2;
        int bottom = top + line * (others == null ? 1 : 2);
        int right = left + width;
        int border = 0xFF505050;
        int bg = 0xF0101010;

        context.fill(left, top, right, bottom, border);
        context.fill(left + 1, top + 1, right - 1, bottom - 1, bg);
        // notch on the first line, pointing back at the container icon
        int cy = top + line / 2;
        context.fill(left, cy - 3, left + 1, cy + 4, bg);
        for (int i = 0; i < 5; i++) {
            int x = left - 1 - i, half = 4 - i;
            context.fill(x, cy - half, x + 1, cy + half + 1, border);
            if (half > 0) context.fill(x, cy - half + 1, x + 1, cy + half, bg);
        }

        context.drawString(this.font, where, left + pad, top + pad, 0xFFFFFFFF, true);
        if (others != null) {
            context.fill(left + 1, top + line, right - 1, top + line + 1, border);
            this.hintBounds = new int[]{left, top + line, right, bottom};
            int color = this.isOverHint(mouseX, mouseY) ? 0xFFFFFF55 : 0xFFAAAAAA;
            context.drawString(this.font, others, left + pad, top + line + pad, color, true);
        }
    }

    private boolean isOverHint(double mouseX, double mouseY) {
        int[] b = this.hintBounds;
        return b != null && mouseX >= b[0] && mouseX < b[2] && mouseY >= b[1] && mouseY < b[3];
    }

    // "+2 →" opens the container list, "←" in the header goes back
    private boolean arrowClicked(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        if (this.searchboxWidget.isOverBackArrow(mouseX, mouseY)) {
            this.closeContainers();
            return true;
        }
        return this.isOverHint(mouseX, mouseY) && this.openContainers(true);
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
        Map<Item, Map<String, StackVariant>> variants = carried == null ? Map.of() : carriedVariants();
        Map<Item, Map<String, Integer>> variantCounts = new HashMap<>();
        variants.forEach((item, byKey) -> byKey.forEach((key, v) -> variantCounts.computeIfAbsent(item, k -> new HashMap<>()).put(key, v.count())));
        if (!Objects.equals(carried, this.carried) || !variantCounts.equals(this.variantCounts)) {
            this.carried = carried;
            this.variants = variants;
            this.variantCounts = variantCounts;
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

    // renamed or enchanted stacks get their own results
    private static Map<Item, Map<String, StackVariant>> carriedVariants() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return Map.of();
        Map<Item, Map<String, StackVariant>> items = new LinkedHashMap<>();
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            String key = stack.isEmpty() ? null : StackInfo.variantKey(stack);
            if (key == null) continue;
            Map<String, StackVariant> byKey = items.computeIfAbsent(stack.getItem(), k -> new LinkedHashMap<>());
            StackVariant known = byKey.get(key);
            if (known != null) {
                byKey.put(key, new StackVariant(known.display(), known.customName(), known.specialName(), known.enchantments(), known.count() + stack.getCount()));
            } else {
                ItemStack display = stack.copy();
                display.setCount(1);
                byKey.put(key, new StackVariant(display, StackInfo.customName(stack), StackInfo.specialName(stack), StackInfo.enchantments(stack), stack.getCount()));
            }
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
        this.queryTerms = List.of();

        Predicate<Item> isCarried = this.carried == null ? item -> true : this.carried::containsKey;
        List<ResultWidget> results = new ArrayList<>();
        LocalPlayer player = Minecraft.getInstance().player;
        // survival also finds items in remembered containers
        this.findStored(player);
        if (query.isEmpty()) {
            // survival: history (carried or stored) first, then everything else carried
            Set<Item> items = new LinkedHashSet<>();
            if (EasyConfig.saveHistory) this.itemHistory.getItemHistory().stream().filter(isCarried.or(this.stored::containsKey).or(this.storedVariants::containsKey)).forEach(items::add);
            if (this.carried != null) items.addAll(this.carried.keySet());
            items.forEach(item -> addItemRows(results, item, new HashSet<>()));
        } else {
            if (matchesSettings(query)) results.add(ResultWidget.settings());
            this.amount = this.carried == null ? QueryParser.amount(query) : 0;
            String text = this.amount > 0 ? QueryParser.withoutAmount(query) : query;
            Predicate<Item> allowed = isCarried.or(this.stored::containsKey).or(this.storedVariants::containsKey);
            this.queryTerms = QueryParser.tokens(text.toLowerCase(Locale.ROOT)).stream().map(QueryParser.Token::text).filter(word -> word.length() >= 3).toList();
            List<SearchHandler.Variant> searchable = new ArrayList<>();
            this.variants.forEach((item, byKey) -> byKey.forEach((key, v) -> {
                String itemName = Language.getInstance().getOrDefault(item.getDescriptionId());
                String name = v.customName() != null ? v.customName() : v.specialName() != null ? v.specialName() : itemName;
                searchable.add(new SearchHandler.Variant(key, item, name, name + " " + String.join(" ", v.enchantments())));
            }));
            // stored ones the player doesn't also carry
            this.storedVariants.forEach((item, byKey) -> byKey.forEach((key, v) -> {
                if (this.variants.getOrDefault(item, Map.of()).containsKey(key)) return;
                String itemName = Language.getInstance().getOrDefault(item.getDescriptionId());
                String name = v.customName() != null ? v.customName() : v.specialName() != null ? v.specialName() : itemName;
                searchable.add(new SearchHandler.Variant(STORED + key, item, name, name + " " + itemName + " " + String.join(" ", v.enchantments())));
            }));
            Set<String> added = new HashSet<>();
            for (SearchHandler.Hit hit : searchManager.search(text, allowed, searchable)) {
                if (hit.variant() != null && hit.variant().startsWith(STORED)) addStoredVariant(results, hit.item(), hit.variant().substring(STORED.length()), added);
                else if (hit.variant() != null) addVariant(results, hit.item(), hit.variant(), added);
                else addItemRows(results, hit.item(), added);
            }
        }

        // variants can expand one hit into many rows
        List<ResultWidget> shown = results.size() > MAX_ROWS ? new ArrayList<>(results.subList(0, MAX_ROWS)) : results;
        resultListWidget.setResults(shown);
        resultListWidget.setSelected(shown.isEmpty() ? null : shown.get(0));
        resultListWidget.setScrollAmount(0);
    }

    // plain row, plus a row per renamed/enchanted stack; no plain row if every stack is special
    private void addItemRows(List<ResultWidget> results, Item item, Set<String> added) {
        Map<String, StackVariant> byKey = this.variants.getOrDefault(item, Map.of());
        int special = byKey.values().stream().mapToInt(StackVariant::count).sum();
        boolean plain = this.carried == null || !this.carried.containsKey(item) || this.carried.get(item) > special;
        if (plain && added.add(RegistryProvider.id(item))) addToResult(results, item);
        for (String key : byKey.keySet()) addVariant(results, item, key, added);
        if (this.carried == null) return;
        for (String key : this.storedVariants.getOrDefault(item, Map.of()).keySet()) {
            if (!byKey.containsKey(key)) addStoredVariant(results, item, key, added);
        }
    }

    // a renamed/enchanted stack sitting in a container: its own row, pointing at the best one
    private void addStoredVariant(List<ResultWidget> results, Item item, String key, Set<String> added) {
        ContainerMemory.VariantLocations v = this.storedVariants.getOrDefault(item, Map.of()).get(key);
        if (v == null || v.locations().isEmpty() || !added.add(RegistryProvider.id(item) + "\0s" + key)) return;
        ContainerMemory.Location best = v.locations().get(0);
        ItemStack display = new ItemStack(item);
        if (!v.enchantments().isEmpty()) StackInfo.withGlint(display);
        ItemStack icon = best.icon() != null ? new ItemStack(best.icon()) : null;
        results.add(ResultWidget.storedVariant(display, item, v.customName(), v.specialName(), variantInfo(item, v.customName(), v.enchantments()),
            icon, whereText(best), key));
    }

    private void findStored(LocalPlayer player) {
        if (this.carried == null || player == null) {
            this.stored = Map.of();
            this.storedVariants = Map.of();
            return;
        }
        ContainerMemory.Found found = ContainerMemory.find(player.level(), player.position());
        this.stored = found.items();
        this.storedVariants = found.variants();
    }

    private void addVariant(List<ResultWidget> results, Item item, String key, Set<String> added) {
        StackVariant v = this.variants.getOrDefault(item, Map.of()).get(key);
        if (v == null || !added.add(RegistryProvider.id(item) + "\0" + key)) return;
        results.add(ResultWidget.variant(v.display(), item, v.customName(), v.specialName(), variantInfo(item, v.customName(), v.enchantments()), v.count(), key));
    }

    // second line: "Has Unbreaking III" only when that's what was searched,
    // else the real name of a renamed item or the usual extra info; null for none
    // "Has Mending", or "Has Mending +2" when there are more
    private static Component hasEnchantment(String enchantment, int total) {
        return total > 1
            ? Component.translatable("efs.hasEnchantment.more", enchantment, total - 1)
            : Component.translatable("efs.hasEnchantment", enchantment);
    }

    private Component variantInfo(Item item, String customName, List<String> enchantments) {
        for (String enchantment : enchantments) {
            String lower = enchantment.toLowerCase(Locale.ROOT);
            if (this.queryTerms.stream().anyMatch(lower::contains)) return hasEnchantment(enchantment, enchantments.size());
        }
        // a book is nothing but its enchantments, always say which
        if (item == Items.ENCHANTED_BOOK && !enchantments.isEmpty()) {
            return hasEnchantment(enchantments.get(0), enchantments.size());
        }
        if (customName != null) return Component.translatable(item.getDescriptionId());
        String descKey = StackInfo.descriptionKey(item);
        return descKey != null && EasyConfig.showDescription ? Component.translatable(descKey) : null;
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
                if (button == InputConstants.MOUSE_BUTTON_LEFT) {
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
        if (this.arrowClicked(event.x(), event.y(), event.button())) return true;
        if (this.resultListWidget.isMouseOver(event.x(), event.y())
            && this.entryClickHandler(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
    *///?} else {
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.arrowClicked(mouseX, mouseY, button)) return true;
        if (this.resultListWidget.isMouseOver(mouseX, mouseY)
            && this.entryClickHandler(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
    //?}

    // TODO: Configurable, also refactor this.
    public void giveItem(Item item) {
        this.giveItem(item, null);
    }

    public void giveItem(Item item, String variant) {
        InventoryHandler.giveItem(item, this.amount, variant);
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
        return this.openContainers(false);
    }

    // only typing in the search box needs the cursor at the end, the mouse and the list don't
    public boolean openContainers(boolean fromMouse) {
        if (this.drillItem != null) return false;
        if (!fromMouse && this.getFocused() == this.searchboxWidget && !this.cursorAtEnd()) return false;
        ResultWidget selected = this.resultListWidget.getSelected();
        if (selected == null || !selected.isStored() || selected.getVariant() != null) return false;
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
            if (row.isStored() && row.getVariant() == null && row.getItem() == item) {
                this.resultListWidget.setSelected(row);
                break;
            }
        }
    }

    // inventory changed while the list is open
    private void refreshContainers() {
        LocalPlayer player = Minecraft.getInstance().player;
        this.findStored(player);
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

    // a renamed/enchanted stack in a container
    public void locate(Item item, String variant) {
        ContainerMemory.VariantLocations v = this.storedVariants.getOrDefault(item, Map.of()).get(variant);
        if (v != null && !v.locations().isEmpty()) this.locate(item, v.locations().get(0));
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
