package labs.cosmic.easyfind.utils;

import labs.cosmic.easyfind.Constants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lazily built snapshot of the item registry. */
public class RegistryProvider {
    private static final List<Item> BLACKLISTED_ITEMS = List.of(
        Items.AIR
    );

    private static volatile List<Item> items;
    private static volatile Map<String, Item> byId;

    public static List<Item> getItems() {
        List<Item> cached = items;
        if (cached == null) {
            cached = build();
            items = cached;
        }
        return cached;
    }

    public static void invalidate() {
        items = null;
        byId = null;
    }

    // null if the item doesn't exist (anymore)
    public static Item byId(String id) {
        Map<String, Item> cached = byId;
        if (cached == null) {
            cached = new HashMap<>();
            for (Item item : getItems()) cached.put(id(item), item);
            byId = cached;
        }
        return cached.get(id);
    }

    public static String id(Item item) {
        return namespace(item) + ":" + path(item);
    }

    public static String namespace(Item item) {
        //? if >=1.21.11 {
        /*return item.builtInRegistryHolder().key().identifier().getNamespace();
        *///?} else {
        return item.builtInRegistryHolder().key().location().getNamespace();
        //?}
    }

    public static String path(Item item) {
        //? if >=1.21.11 {
        /*return item.builtInRegistryHolder().key().identifier().getPath();
        *///?} else {
        return item.builtInRegistryHolder().key().location().getPath();
        //?}
    }

    public static String blockId(Block block) {
        //? if >=1.21.11 {
        /*return block.builtInRegistryHolder().key().identifier().toString();
        *///?} else {
        return block.builtInRegistryHolder().key().location().toString();
        //?}
    }

    private static List<Item> build() {
        List<Item> list = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (BLACKLISTED_ITEMS.contains(item)) continue;
            list.add(item);
        }
        Constants.LOG.debug("Rebuilt item registry cache ({} items)", list.size());
        return Collections.unmodifiableList(list);
    }
}
