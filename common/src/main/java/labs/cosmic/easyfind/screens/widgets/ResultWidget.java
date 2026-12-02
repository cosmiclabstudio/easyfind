package labs.cosmic.easyfind.screens.widgets;

import labs.cosmic.easyfind.config.EasyConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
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

    // built once, not every frame
    public ResultWidget(final Item item, boolean isEnabled) {
        this.font = Minecraft.getInstance().font;
        this.item = item;
        this.itemStack = new ItemStack(item);

        final String descKey = item.getDescriptionId() + ".desc";
        if (isEnabled) {
            final Rarity rarity = itemStack.getRarity();
            ChatFormatting color = EasyConfig.coloredRarity ?
                /*? =1.20.1 {*/ rarity.color /*?} >=1.21.1 {*/ /*rarity.color() *//*?}*/
                : ChatFormatting.WHITE;
            this.text = Component.translatable(item.getDescriptionId()).withStyle(color);
            this.meta = Component.translatable(descKey).withStyle(ChatFormatting.GRAY);
        } else {
            this.text = Component.translatable(item.getDescriptionId()).withStyle(ChatFormatting.STRIKETHROUGH, ChatFormatting.GRAY);
            this.meta = Component.translatable("item.disabled").withStyle(ChatFormatting.RED);
        }
        this.showMeta = EasyConfig.showDescription && (!isEnabled || Language.getInstance().has(descKey));
    }

    @Override
    public @NotNull Component getNarration() {
        return Component.translatable(this.item.getDescriptionId());
    }

    public Item getItem() {
        return this.item;
    }

    //? if >=1.21.9 {
    /*@Override
    public void renderContent(GuiGraphics context, int mouseX, int mouseY, boolean hovered, float tickDelta) {
        this.draw(context, this.getContentX(), this.getContentY());
    }
    *///?} else {
    @Override
    public void render(GuiGraphics context, int index, int y, int x, int entryWidth, int entryHeight, int mouseX, int mouseY, boolean hovered, float tickDelta) {
        this.draw(context, x, y);
    }
    //?}

    private void draw(GuiGraphics context, int x, int y) {
        context.renderItem(this.itemStack, x + 2, y + 2);
        if (this.showMeta) {
            context.drawString(this.font, this.text, x + 22, y + 1, Color.WHITE.getRGB(), false);
            context.drawString(this.font, this.meta, x + 22, y + 12, Color.GRAY.getRGB(), false);
        } else {
            context.drawString(this.font, this.text, x + 22, y + 6, Color.WHITE.getRGB(), false);
        }
    }
}
