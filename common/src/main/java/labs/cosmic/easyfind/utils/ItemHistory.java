package labs.cosmic.easyfind.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import dev.isxander.yacl3.platform.YACLPlatform;
import labs.cosmic.easyfind.Constants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Given items per world/server, saved in config/easyfind/history. */
public class ItemHistory {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAX_QUERIES = 300;

    private final int maxRecent;
    private String loadedKey;
    private Data data = new Data();

    private static class Data {
        List<String> recent = new ArrayList<>();
        Map<String, Integer> uses = new HashMap<>();
        Map<String, Map<String, Integer>> queries = new HashMap<>();
    }

    public ItemHistory(int maxRecent) {
        this.maxRecent = maxRecent;
    }

    // most recent first
    public List<Item> getItemHistory() {
        List<Item> items = new ArrayList<>();
        for (String id : current().recent) {
            Item item = RegistryProvider.byId(id);
            if (item != null) items.add(item);
        }
        return items;
    }

    public void push(Item item, String query) {
        Data data = current();
        String id = RegistryProvider.id(item);

        data.recent.remove(id);
        data.recent.add(0, id);
        while (data.recent.size() > maxRecent) data.recent.remove(data.recent.size() - 1);

        data.uses.merge(id, 1, Integer::sum);

        String key = normalize(query);
        if (!key.isEmpty()) {
            data.queries.computeIfAbsent(key, k -> new HashMap<>()).merge(id, 1, Integer::sum);
            if (data.queries.size() > MAX_QUERIES) dropLeastUsedQuery(data);
        }
        save();
    }

    // item id -> times given in this world
    public Map<String, Integer> uses() {
        return Collections.unmodifiableMap(current().uses);
    }

    // item id -> times given for this exact search
    public Map<String, Integer> usesFor(String query) {
        Map<String, Integer> forQuery = current().queries.get(normalize(query));
        return forQuery == null ? Map.of() : Collections.unmodifiableMap(forQuery);
    }

    private Data current() {
        String key = historyKey();
        if (!key.equals(loadedKey)) {
            loadedKey = key;
            data = load(key);
        }
        return data;
    }

    private static String normalize(String query) {
        return query.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static void dropLeastUsedQuery(Data data) {
        String least = null;
        int leastTotal = Integer.MAX_VALUE;
        for (Map.Entry<String, Map<String, Integer>> entry : data.queries.entrySet()) {
            int total = entry.getValue().values().stream().mapToInt(Integer::intValue).sum();
            if (total < leastTotal) {
                least = entry.getKey();
                leastTotal = total;
            }
        }
        data.queries.remove(least);
    }

    // survival keeps its own history, creative uses the plain world key (history was creative only before)
    private static String historyKey() {
        LocalPlayer player = Minecraft.getInstance().player;
        boolean survival = player != null && !player.getAbilities().instabuild;
        return survival ? worldKey() + "-survival" : worldKey();
    }

    // world folder in singleplayer, address in multiplayer
    public static String worldKey() {
        Minecraft minecraft = Minecraft.getInstance();
        IntegratedServer singleplayer = minecraft.getSingleplayerServer();
        if (singleplayer != null) {
            Path folder = singleplayer.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
            return "sp-" + (folder == null ? "world" : folder.toString());
        }
        ServerData server = minecraft.getCurrentServer();
        if (server != null) return "mp-" + server.ip;
        return "unknown";
    }

    private static Path file(String key) {
        return dataFile("history", key);
    }

    // config/easyfind/<folder>/<world key>.json
    public static Path dataFile(String folder, String key) {
        String safe = key.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (safe.length() > 80) safe = safe.substring(0, 80);
        return YACLPlatform.getConfigDir().resolve("easyfind").resolve(folder).resolve(safe + ".json");
    }

    private static Data load(String key) {
        Path file = file(key);
        if (!Files.exists(file)) return new Data();
        try (Reader reader = Files.newBufferedReader(file)) {
            Data data = GSON.fromJson(reader, Data.class);
            if (data == null) return new Data();
            if (data.recent == null) data.recent = new ArrayList<>();
            if (data.uses == null) data.uses = new HashMap<>();
            if (data.queries == null) data.queries = new HashMap<>();
            return data;
        } catch (IOException | JsonParseException e) {
            Constants.LOG.warn("Couldn't read item history {}, starting fresh", file, e);
            return new Data();
        }
    }

    private void save() {
        if (loadedKey == null) return;
        Path file = file(loadedKey);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(data));
        } catch (IOException e) {
            Constants.LOG.warn("Couldn't save item history {}", file, e);
        }
    }
}
