package labs.cosmic.easyfind.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import labs.cosmic.easyfind.Constants;
import labs.cosmic.easyfind.config.EasyConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Contents of containers the player opened, saved per world/server (#3). */
public class ContainerMemory {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int AUTO_DETECT_SLOTS = 9; // fewer is probably a machine
    private static final double HALF_LIFE_MS = 3 * 24 * 60 * 60 * 1000.0;

    private static String loadedKey;
    private static Map<String, Stored> containers = new HashMap<>();
    private static Screen lastScreen;
    private static BlockPos openedAt;

    private static class Stored {
        String dim;
        String block; // block id
        String name;
        String icon; // block item id
        int x, y, z;
        int[] other; // second half of a double chest
        int opens;
        double heat; // opens, halved every 3 days
        long lastOpened;
        Map<String, Integer> items = new HashMap<>();
        Set<String> deposited = new HashSet<>(); // items the player put in here
    }

    public record Location(String key, BlockPos pos, BlockPos other, Component name, Item icon, int count, double distance, double score) {}

    // watches container screens opening and closing
    public static void tick(Minecraft minecraft) {
        //? if >=26.2 {
        /*Screen screen = minecraft.gui.screen();
        *///?} else {
        Screen screen = minecraft.screen;
        //?}
        if (screen != lastScreen) {
            if (lastScreen instanceof AbstractContainerScreen<?> old && openedAt != null && minecraft.level != null && minecraft.player != null) {
                remember(minecraft.level, openedAt, old.getMenu(), minecraft.player.getInventory());
            }
            openedAt = screen instanceof AbstractContainerScreen<?>
                && minecraft.hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
            lastScreen = screen;
        }
        ContainerHighlight.tick();
    }

    private static void remember(Level level, BlockPos pos, AbstractContainerMenu menu, Inventory inventory) {
        // no block entity: crafting table, anvil and the like
        if (level.getBlockEntity(pos) == null) return;
        BlockState state = level.getBlockState(pos);

        // storage terminals list the whole network without slots
        Map<String, Integer> items;
        if (TerminalReader.isTerminal(menu)) {
            // wireless terminals open from the hand, only trust the terminal block we're looking at
            if (!RegistryProvider.blockId(state.getBlock()).startsWith("toms_storage:") || isIgnored(state)) return;
            items = TerminalReader.read(menu);
            if (items == null) return;
        } else {
            int slots = 0;
            for (Slot slot : menu.slots) {
                if (slot.container != inventory) slots++;
            }
            if (!shouldRemember(state, slots)) return;
            items = slotContents(menu, inventory);
        }

        // key double chests by one half so both sides share an entry
        BlockPos main = pos;
        BlockPos other = null;
        if (state.hasProperty(ChestBlock.TYPE) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            other = pos.relative(ChestBlock.getConnectedDirection(state));
            if (other.asLong() < pos.asLong()) {
                main = other;
                other = pos;
            }
        }

        current();
        String dim = dimension(level);
        String key = key(dim, main);
        if (items.isEmpty()) {
            if (containers.remove(key) != null) save();
            return;
        }
        Stored stored = new Stored();
        stored.dim = dim;
        stored.block = RegistryProvider.blockId(state.getBlock());
        stored.name = state.getBlock().getDescriptionId();
        stored.icon = RegistryProvider.id(state.getBlock().asItem());
        stored.x = main.getX();
        stored.y = main.getY();
        stored.z = main.getZ();
        if (other != null) stored.other = new int[]{other.getX(), other.getY(), other.getZ()};
        stored.items = items;
        Stored previous = containers.get(key);
        long now = System.currentTimeMillis();
        stored.opens = (previous == null ? 0 : previous.opens) + 1;
        stored.heat = (previous == null ? 0 : heat(previous, now)) + 1;
        stored.lastOpened = now;
        // more than last time means the player put it here
        for (Map.Entry<String, Integer> item : items.entrySet()) {
            Integer before = previous == null ? null : previous.items.get(item.getKey());
            boolean kept = previous != null && previous.deposited.contains(item.getKey());
            if (kept || (previous != null && (before == null || item.getValue() > before))) stored.deposited.add(item.getKey());
        }
        containers.put(key, stored);
        save();
    }

    // remembered containers per item in this dimension, best first; forgets broken ones
    public static Map<Item, List<Location>> find(Level level, Vec3 from) {
        current();
        String dim = dimension(level);
        long now = System.currentTimeMillis();
        Map<Item, List<Location>> found = new HashMap<>();
        List<String> gone = new ArrayList<>();
        for (Map.Entry<String, Stored> entry : containers.entrySet()) {
            Stored stored = entry.getValue();
            if (!dim.equals(stored.dim)) continue;
            BlockPos pos = new BlockPos(stored.x, stored.y, stored.z);
            if (level.isLoaded(pos)) {
                if (level.getBlockEntity(pos) == null) {
                    gone.add(entry.getKey());
                    continue;
                }
                if (isIgnored(level.getBlockState(pos))) continue;
            }
            double dx = pos.getX() + 0.5 - from.x, dy = pos.getY() + 0.5 - from.y, dz = pos.getZ() + 0.5 - from.z;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            Item icon = stored.icon == null ? null : RegistryProvider.byId(stored.icon);
            BlockPos other = stored.other == null ? null : new BlockPos(stored.other[0], stored.other[1], stored.other[2]);
            double heat = heat(stored, now);
            int total = stored.items.values().stream().mapToInt(Integer::intValue).sum();
            for (Map.Entry<String, Integer> item : stored.items.entrySet()) {
                Item resolved = RegistryProvider.byId(item.getKey());
                if (resolved == null) continue;
                double score = score(stored, item.getKey(), item.getValue(), total, heat, distance);
                found.computeIfAbsent(resolved, k -> new ArrayList<>())
                    .add(new Location(entry.getKey(), pos, other, Component.translatable(stored.name), icon, item.getValue(), distance, score));
            }
        }
        if (!gone.isEmpty()) {
            gone.forEach(containers::remove);
            save();
        }
        Comparator<Location> best = Comparator.comparingDouble(Location::score).reversed();
        found.values().forEach(list -> list.sort(best));
        return found;
    }

    // used a lot lately, holds a lot of it, mostly holds it, put there by the player; closer is better
    // so a one-off dungeon chest loses to the storage room
    private static double score(Stored stored, String id, int count, int total, double heat, double distance) {
        double score = (1 + heat)
            * (1 + Math.log(count + 1) / Math.log(2))
            * (0.5 + (double) count / Math.max(total, 1));
        if (stored.deposited.contains(id)) score *= 3;
        return score / (distance + 16);
    }

    private static double heat(Stored stored, long now) {
        double heat = stored.heat > 0 ? stored.heat : stored.opens; // older saves only had opens
        if (stored.lastOpened <= 0) return heat;
        return heat * Math.pow(0.5, (now - stored.lastOpened) / HALF_LIFE_MS);
    }

    private static Map<String, Integer> slotContents(AbstractContainerMenu menu, Inventory inventory) {
        Map<String, Integer> items = new HashMap<>();
        for (Slot slot : menu.slots) {
            if (slot.container == inventory) continue;
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()) items.merge(RegistryProvider.id(stack.getItem()), stack.getCount(), Integer::sum);
        }
        return items;
    }

    // listed, tagged easyfind:containers, or auto-detected; the ignore list always wins
    private static boolean shouldRemember(BlockState state, int slots) {
        if (slots == 0 || isIgnored(state)) return false;
        if (matchesAny(state, EasyConfig.containerBlocks) || hasTag(state, "easyfind:containers")) return true;
        return EasyConfig.autoDetectContainers && slots >= AUTO_DETECT_SLOTS;
    }

    private static boolean isIgnored(BlockState state) {
        return matchesAny(state, EasyConfig.ignoredBlocks) || hasTag(state, "easyfind:ignored");
    }

    // entries: block id, #tag or namespace:*
    private static boolean matchesAny(BlockState state, List<String> entries) {
        String id = RegistryProvider.blockId(state.getBlock());
        for (String raw : entries) {
            String entry = raw.trim().toLowerCase(Locale.ROOT);
            if (entry.isEmpty()) continue;
            if (entry.startsWith("#")) {
                if (hasTag(state, withNamespace(entry.substring(1)))) return true;
            } else if (entry.endsWith(":*")) {
                if (id.startsWith(entry.substring(0, entry.length() - 1))) return true;
            } else if (withNamespace(entry).equals(id)) {
                return true;
            }
        }
        return false;
    }

    private static String withNamespace(String id) {
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static boolean hasTag(BlockState state, String tag) {
        return state.getBlock().builtInRegistryHolder().tags().anyMatch(key -> key.location().toString().equals(tag));
    }

    private static String dimension(Level level) {
        //? if >=1.21.11 {
        /*return level.dimension().identifier().toString();
        *///?} else {
        return level.dimension().location().toString();
        //?}
    }

    private static String key(String dim, BlockPos pos) {
        return dim + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    private static void current() {
        String key = ItemHistory.worldKey();
        if (!key.equals(loadedKey)) {
            loadedKey = key;
            containers = load(key);
        }
    }

    private static Map<String, Stored> load(String key) {
        Path file = ItemHistory.dataFile("containers", key);
        if (!Files.exists(file)) return new HashMap<>();
        try (Reader reader = Files.newBufferedReader(file)) {
            Map<String, Stored> data = GSON.fromJson(reader, new TypeToken<Map<String, Stored>>() {}.getType());
            if (data == null) return new HashMap<>();
            data.values().removeIf(stored -> stored == null || stored.dim == null || stored.block == null || stored.items == null);
            for (Stored stored : data.values()) {
                if (stored.deposited == null) stored.deposited = new HashSet<>();
            }
            return data;
        } catch (IOException | JsonParseException e) {
            Constants.LOG.warn("Couldn't read container memory {}, starting fresh", file, e);
            return new HashMap<>();
        }
    }

    private static void save() {
        if (loadedKey == null) return;
        Path file = ItemHistory.dataFile("containers", loadedKey);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(containers));
        } catch (IOException e) {
            Constants.LOG.warn("Couldn't save container memory {}", file, e);
        }
    }
}
