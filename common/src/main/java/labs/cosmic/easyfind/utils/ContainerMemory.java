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
        Map<String, Integer> items = new HashMap<>(); // every stack, variants included
        Map<String, StoredVariant> variants = new HashMap<>(); // renamed/enchanted stacks, by item id + variant key
        Set<String> deposited = new HashSet<>(); // items the player put in here
    }

    private static class StoredVariant {
        String item;
        String variant; // StackInfo.variantKey
        String name; // custom name, null if not renamed
        String special; // "Potion of Healing" and the like, see StackInfo.specialName
        List<String> enchantments = new ArrayList<>();
        int count;
    }

    // what one container holds, filled from slots or a storage terminal
    static final class Contents {
        final Map<String, Integer> items = new HashMap<>();
        final Map<String, StoredVariant> variants = new HashMap<>();

        void add(ItemStack stack, long amount) {
            int count = (int) Math.min(amount, Integer.MAX_VALUE);
            String id = RegistryProvider.id(stack.getItem());
            items.merge(id, count, ContainerMemory::addCapped);
            String variant = StackInfo.variantKey(stack);
            if (variant == null) return;
            StoredVariant known = variants.computeIfAbsent(id + "\n" + variant, k -> {
                StoredVariant v = new StoredVariant();
                v.item = id;
                v.variant = variant;
                v.name = StackInfo.customName(stack);
                v.special = StackInfo.specialName(stack);
                v.enchantments = StackInfo.enchantments(stack);
                return v;
            });
            known.count = addCapped(known.count, count);
        }
    }

    private static int addCapped(int a, int b) {
        return (int) Math.min((long) a + b, Integer.MAX_VALUE);
    }

    public record Location(String key, BlockPos pos, BlockPos other, Component name, Item icon, int count, double distance, double score) {}

    // a renamed/enchanted stack and every container holding it, best first
    public record VariantLocations(String customName, String specialName, List<String> enchantments, List<Location> locations) {}

    // plain items (variants left out of the counts), and variants per item
    public record Found(Map<Item, List<Location>> items, Map<Item, Map<String, VariantLocations>> variants) {}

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
        Contents contents;
        if (TerminalReader.isTerminal(menu)) {
            // wireless terminals open from the hand, only trust the terminal block we're looking at
            if (!RegistryProvider.blockId(state.getBlock()).startsWith("toms_storage:") || isIgnored(state)) return;
            contents = TerminalReader.read(menu);
            if (contents == null) return;
        } else {
            int slots = 0;
            for (Slot slot : menu.slots) {
                if (slot.container != inventory) slots++;
            }
            if (!shouldRemember(state, slots)) return;
            contents = slotContents(menu, inventory);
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

        Map<String, Integer> items = contents.items;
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
        stored.variants = contents.variants;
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
    public static Found find(Level level, Vec3 from) {
        current();
        String dim = dimension(level);
        long now = System.currentTimeMillis();
        Map<Item, List<Location>> found = new HashMap<>();
        Map<Item, Map<String, List<Location>>> variantLocations = new HashMap<>();
        Map<String, StoredVariant> variantInfo = new HashMap<>();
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
            Component name = Component.translatable(stored.name);
            // plain count = all stacks minus the renamed/enchanted ones
            Map<String, Integer> special = new HashMap<>();
            for (StoredVariant v : stored.variants.values()) special.merge(v.item, v.count, ContainerMemory::addCapped);
            for (Map.Entry<String, Integer> item : stored.items.entrySet()) {
                Item resolved = RegistryProvider.byId(item.getKey());
                int plain = item.getValue() - special.getOrDefault(item.getKey(), 0);
                if (resolved == null || plain <= 0) continue;
                double score = score(stored, item.getKey(), plain, total, heat, distance);
                found.computeIfAbsent(resolved, k -> new ArrayList<>())
                    .add(new Location(entry.getKey(), pos, other, name, icon, plain, distance, score));
            }
            for (StoredVariant v : stored.variants.values()) {
                Item resolved = RegistryProvider.byId(v.item);
                if (resolved == null) continue;
                double score = score(stored, v.item, v.count, total, heat, distance);
                variantLocations.computeIfAbsent(resolved, k -> new HashMap<>()).computeIfAbsent(v.variant, k -> new ArrayList<>())
                    .add(new Location(entry.getKey(), pos, other, name, icon, v.count, distance, score));
                variantInfo.putIfAbsent(v.item + "\n" + v.variant, v);
            }
        }
        if (!gone.isEmpty()) {
            gone.forEach(containers::remove);
            save();
        }
        Comparator<Location> best = Comparator.comparingDouble(Location::score).reversed();
        found.values().forEach(list -> list.sort(best));
        Map<Item, Map<String, VariantLocations>> variants = new HashMap<>();
        variantLocations.forEach((item, byVariant) -> byVariant.forEach((variant, locations) -> {
            locations.sort(best);
            StoredVariant v = variantInfo.get(RegistryProvider.id(item) + "\n" + variant);
            variants.computeIfAbsent(item, k -> new HashMap<>()).put(variant, new VariantLocations(v.name, v.special, v.enchantments, locations));
        }));
        return new Found(found, variants);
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

    private static Contents slotContents(AbstractContainerMenu menu, Inventory inventory) {
        Contents contents = new Contents();
        for (Slot slot : menu.slots) {
            if (slot.container == inventory) continue;
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()) contents.add(stack, stack.getCount());
        }
        return contents;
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
                if (stored.variants == null) stored.variants = new HashMap<>();
                stored.variants.values().removeIf(v -> v == null || v.item == null || v.variant == null);
                stored.variants.values().forEach(v -> { if (v.enchantments == null) v.enchantments = new ArrayList<>(); });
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
