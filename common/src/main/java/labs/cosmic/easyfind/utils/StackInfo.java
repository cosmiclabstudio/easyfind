package labs.cosmic.easyfind.utils;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
//? if >=1.21.1 {
/*import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
*///?} else {
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
//?}

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** What makes a stack different from a plain one: custom name, enchantments, extra info. */
public final class StackInfo {
    private StackInfo() {}

    // name given in an anvil, null if not renamed
    public static String customName(ItemStack stack) {
        //? if >=1.21.1 {
        /*Component name = stack.get(DataComponents.CUSTOM_NAME);
        return name == null ? null : name.getString();
        *///?} else {
        return stack.hasCustomHoverName() ? stack.getHoverName().getString() : null;
        //?}
    }

    // "Unbreaking III", books included
    public static List<String> enchantments(ItemStack stack) {
        List<String> names = new ArrayList<>();
        //? if >=1.21.1 {
        /*ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            names.add(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString());
        }
        *///?} else {
        for (Map.Entry<Enchantment, Integer> entry : EnchantmentHelper.getEnchantments(stack).entrySet()) {
            names.add(entry.getKey().getFullname(entry.getValue()).getString());
        }
        //?}
        return names;
    }

    // "Potion of Healing", "Arrow of Slowness", "Steve's Head": a name that comes from the stack's contents, null if plain
    public static String specialName(ItemStack stack) {
        if (customName(stack) != null) return null;
        String name = stack.getHoverName().getString();
        String plain = Language.getInstance().getOrDefault(stack.getItem().getDescriptionId());
        return name.equals(plain) ? null : name;
    }

    // tells stacks of the same item apart, null for a plain stack
    public static String variantKey(ItemStack stack) {
        String name = customName(stack);
        String special = specialName(stack);
        List<String> enchantments = enchantments(stack);
        if (name == null && special == null && enchantments.isEmpty()) return null;
        return (name == null ? "" : name) + "|" + (special == null ? "" : special) + "|" + String.join(",", enchantments);
    }

    // a plain display stack drawn with the enchantment glint
    public static ItemStack withGlint(ItemStack stack) {
        //? if >=1.21.1 {
        /*stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        *///?} else {
        stack.enchant(Enchantments.UNBREAKING, 1); // display copy only, never given
        //?}
        return stack;
    }

    // lang key for the second line: item.x.desc, or the jukebox song for discs since 1.21
    public static String descriptionKey(Item item) {
        String key = item.getDescriptionId() + ".desc";
        if (Language.getInstance().has(key)) return key;
        String path = RegistryProvider.path(item);
        if (path.startsWith("music_disc_")) {
            String song = "jukebox_song." + RegistryProvider.namespace(item) + "." + path.substring("music_disc_".length());
            if (Language.getInstance().has(song)) return song;
        }
        return null;
    }
}
