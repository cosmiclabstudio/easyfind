package labs.cosmic.easyfind.utils;

import labs.cosmic.easyfind.Constants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Lazily built snapshot of the item registry. */
public class RegistryProvider {
    private static final List<Item> BLACKLISTED_ITEMS = List.of(
        Items.AIR
    );

    private static volatile List<Item> items;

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
