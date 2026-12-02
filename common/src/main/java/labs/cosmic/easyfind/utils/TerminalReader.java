package labs.cosmic.easyfind.utils;

import labs.cosmic.easyfind.Constants;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads storage terminals whose item list isn't made of slots, by reflection so there's no hard dependency. */
final class TerminalReader {
    private TerminalReader() {}

    // Tom's Simple Storage: StorageTerminalMenu.itemList holds StoredItemStack(getStack, getQuantity) on every version
    static boolean isTerminal(AbstractContainerMenu menu) {
        return menu.getClass().getName().startsWith("com.tom.storagemod.") && field(menu.getClass(), "itemList") != null;
    }

    // item id -> amount, null when it can't be read (or the list hasn't arrived yet)
    static Map<String, Integer> read(AbstractContainerMenu menu) {
        Field field = field(menu.getClass(), "itemList");
        if (field == null) return null;
        try {
            Object value = field.get(menu);
            if (!(value instanceof List<?> list) || list.isEmpty()) return null;
            Map<String, Integer> items = new HashMap<>();
            for (Object entry : list) {
                Method getStack = entry.getClass().getMethod("getStack");
                Method getQuantity = entry.getClass().getMethod("getQuantity");
                ItemStack stack = (ItemStack) getStack.invoke(entry);
                long quantity = ((Number) getQuantity.invoke(entry)).longValue();
                if (stack == null || stack.isEmpty() || quantity <= 0) continue;
                int amount = (int) Math.min(quantity, Integer.MAX_VALUE);
                items.merge(RegistryProvider.id(stack.getItem()), amount, (a, b) -> (int) Math.min((long) a + b, Integer.MAX_VALUE));
            }
            return items;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Constants.LOG.debug("Couldn't read storage terminal {}", menu.getClass().getName(), e);
            return null;
        }
    }

    private static Field field(Class<?> type, String name) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field field = c.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
            } catch (RuntimeException e) {
                return null;
            }
        }
        return null;
    }
}
