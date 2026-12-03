package labs.cosmic.easyfind.screens.widgets;

import labs.cosmic.easyfind.config.EasyConfig;
import labs.cosmic.easyfind.screens.Spotlight;
import labs.cosmic.easyfind.utils.ContainerMemory;
import labs.cosmic.easyfind.utils.StackInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.jetbrains.annotations.NotNull;

import java.awt.*;

public class ResultWidget extends ObjectSelectionList.Entry<ResultWidget> {
    private final Font font;
    private final Item item;
    private final ItemStack itemStack;
    private final Component text;
    private final Component meta;
    private final boolean showMeta;
    private final boolean settings;
    private final String count;
    private final boolean stored;
    private final ItemStack whereIcon;
    private final Component whereText;
    private final ContainerMemory.Location location; // row in the container list
    ResultListWidget owner;
    private boolean requested; // creative x32 amount
    private String variant; // renamed/enchanted stack, see StackInfo.variantKey

    public static final int AMOUNT_COLOR = 0xFFFFAA00;

    // built once, not every frame; count 0 hides it
    public ResultWidget(final Item item, boolean isEnabled, int count) {
        this(item, isEnabled, count, null, null);
    }

    // whereText != null: item sits in a remembered container, its icon shows on the right, whereText when focused
    public ResultWidget(final Item item, boolean isEnabled, int count, ItemStack whereIcon, Component whereText) {
        this.font = Minecraft.getInstance().font;
        this.item = item;
        this.itemStack = new ItemStack(item);

        // item.x.desc, or the disc's song on 1.21+
        final String descKey = StackInfo.descriptionKey(item);
        if (isEnabled) {
            final Rarity rarity = itemStack.getRarity();
            ChatFormatting color = EasyConfig.coloredRarity ?
                /*? =1.20.1 {*/ rarity.color /*?} >=1.21.1 {*/ /*rarity.color() *//*?}*/
                : ChatFormatting.WHITE;
            this.text = Component.translatable(item.getDescriptionId()).withStyle(color);
            this.meta = descKey == null ? Component.empty() : Component.translatable(descKey).withStyle(ChatFormatting.GRAY);
        } else {
            this.text = Component.translatable(item.getDescriptionId()).withStyle(ChatFormatting.STRIKETHROUGH, ChatFormatting.GRAY);
            this.meta = Component.translatable("item.disabled").withStyle(ChatFormatting.RED);
        }
        this.showMeta = (EasyConfig.showDescription && (!isEnabled || descKey != null));
        this.settings = false;
        this.stored = whereText != null;
        this.whereIcon = whereIcon;
        this.whereText = whereText;
        this.location = null;
        this.count = count > 0 ? String.valueOf(count) : null;
    }

    private ResultWidget(ItemStack icon, Component text, Component meta, Item item, int count, ItemStack whereIcon, Component whereText) {
        this.font = Minecraft.getInstance().font;
        this.item = item;
        this.itemStack = icon;
        this.text = text;
        this.meta = meta;
        this.showMeta = meta != null;
        this.settings = false;
        this.count = count > 0 ? String.valueOf(count) : null;
        this.stored = whereText != null;
        this.whereIcon = whereIcon;
        this.whereText = whereText;
        this.location = null;
    }

    private ResultWidget(ItemStack icon, Component text, Component meta, ContainerMemory.Location location, Component whereText) {
        this.font = Minecraft.getInstance().font;
        this.item = null;
        this.itemStack = icon;
        this.text = text;
        this.meta = meta;
        this.showMeta = true;
        this.settings = location == null;
        this.count = null;
        this.stored = false;
        this.whereIcon = null;
        this.whereText = whereText;
        this.location = location;
    }

    // one container in the list: its name, coordinates and "2m · x40"
    public static ResultWidget container(ContainerMemory.Location location, Component whereText) {
        BlockPos pos = location.pos();
        return new ResultWidget(
            location.icon() != null ? new ItemStack(location.icon()) : ItemStack.EMPTY,
            location.name(),
            Component.literal(pos.getX() + ", " + pos.getY() + ", " + pos.getZ()).withStyle(ChatFormatting.GRAY),
            location,
            whereText.copy().withStyle(ChatFormatting.GRAY));
    }

    // opens the mod settings instead of giving an item
    public static ResultWidget settings() {
        return new ResultWidget(
            ItemStack.EMPTY, // no icon
            Component.translatable("efs.settei"),
            Component.translatable("efs.settings.desc").withStyle(ChatFormatting.GRAY),
            null, null);
    }

    // a renamed/enchanted stack: drawn from the real stack so the glint shows, custom name in italics
    public static ResultWidget variant(ItemStack display, Item item, String customName, String specialName, Component info, int count, String variant) {
        ResultWidget widget = new ResultWidget(display, variantTitle(display, item, customName, specialName), gray(info), item, count, null, null);
        widget.variant = variant;
        return widget;
    }

    // same, but sitting in a container: container icon on the right like other stored rows
    public static ResultWidget storedVariant(ItemStack display, Item item, String customName, String specialName, Component info, ItemStack whereIcon, Component whereText, String variant) {
        ResultWidget widget = new ResultWidget(display, variantTitle(display, item, customName, specialName), gray(info), item, 0, whereIcon, whereText);
        widget.variant = variant;
        return widget;
    }

    // custom name in italics, else "Potion of Healing", else the item name
    private static Component variantTitle(ItemStack display, Item item, String customName, String specialName) {
        ChatFormatting color = EasyConfig.coloredRarity ?
            /*? =1.20.1 {*/ display.getRarity().color /*?} >=1.21.1 {*/ /*display.getRarity().color() *//*?}*/
            : ChatFormatting.WHITE;
        if (customName != null) return Component.literal(customName).withStyle(color, ChatFormatting.ITALIC);
        if (specialName != null) return Component.literal(specialName).withStyle(color);
        return Component.translatable(item.getDescriptionId()).withStyle(color);
    }

    private static Component gray(Component info) {
        return info == null ? null : info.copy().withStyle(ChatFormatting.GRAY);
    }

    public String getVariant() {
        return this.variant;
    }

    // shows the count as the amount being given
    public ResultWidget requestedAmount(boolean requested) {
        this.requested = requested;
        return this;
    }

    public void activate(Spotlight spotlight) {
        if (this.location != null) spotlight.locate(this.location);
        else if (this.settings) spotlight.openSettings();
        else if (this.stored && this.variant != null) spotlight.locate(this.item, this.variant);
        else if (this.stored) spotlight.locate(this.item);
        else spotlight.giveItem(this.item, this.variant);
    }

    @Override
    public @NotNull Component getNarration() {
        return this.text;
    }

    public boolean isStored() {
        return this.stored;
    }

    public Component getWhereText() {
        return this.whereText;
    }

    public Item getItem() {
        return this.item;
    }

    //? if >=1.21.9 {
    /*@Override
    public void renderContent(GuiGraphics context, int mouseX, int mouseY, boolean hovered, float tickDelta) {
        this.draw(context, this.getContentX(), this.getContentY(), this.getContentWidth());
    }
    *///?} else {
    @Override
    public void render(GuiGraphics context, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean hovered, float tickDelta) {
        this.draw(context, x, y, entryWidth);
    }
    //?}

    private void draw(GuiGraphics context, int x, int y, int width) {
        context.renderItem(this.itemStack, x + 2, y + 2);
        int right = x + width - 6;
        if (this.location != null) {
            context.drawString(this.font, this.whereText, right - this.font.width(this.whereText), y + 6, Color.GRAY.getRGB(), false);
        } else if (this.stored) {
            // container icon, distance + count go in the popover when focused
            boolean focused = this.owner != null && this.owner.getSelected() == this;
            if (this.whereIcon != null) {
                context.renderItem(this.whereIcon, right - 16, y + 2);
            } else if (!focused) {
                context.drawString(this.font, this.whereText, right - this.font.width(this.whereText), y + 6, Color.GRAY.getRGB(), false);
            }
        } else if (this.count != null && this.requested) {
            String label = "x" + this.count;
            context.drawString(this.font, label, right - this.font.width(label), y + 6, AMOUNT_COLOR, false);
        } else if (this.count != null && EasyConfig.itemCount == EasyConfig.ItemCount.ICON) {
            context.renderItemDecorations(this.font, this.itemStack, x + 2, y + 2, this.count);
        } else if (this.count != null && EasyConfig.itemCount == EasyConfig.ItemCount.RIGHT) {
            String label = "x" + this.count;
            context.drawString(this.font, label, right - this.font.width(label), y + 6, Color.GRAY.getRGB(), false);
        }
        if (this.showMeta) {
            context.drawString(this.font, this.text, x + 22, y + 1, Color.WHITE.getRGB(), false);
            context.drawString(this.font, this.meta, x + 22, y + 12, Color.GRAY.getRGB(), false);
        } else {
            context.drawString(this.font, this.text, x + 22, y + 6, Color.WHITE.getRGB(), false);
        }
    }
}
