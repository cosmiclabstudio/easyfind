package labs.cosmic.easyfind.handler;

import labs.cosmic.easyfind.utils.RegistryProvider;
import me.xdrop.fuzzywuzzy.FuzzySearch;
import net.minecraft.locale.Language;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SearchHandler {
    private static final int LIMIT = 50;
    private static final int FUZZY_CUTOFF = 75;
    private static final int MIN_FUZZY_LENGTH = 4;

    private record Result(Item item, int score, String name) {}
    private record Entry(Item item, String name, String lowerName, String[] nameWords, String idText, String[] idWords) {}

    private static List<Entry> cachedEntries;
    private static List<Item> cachedItems;
    private static Language cachedLanguage;

    // same score: blocks first, then shorter names
    private static final Comparator<Result> RANKING = Comparator
        .comparingInt(Result::score).reversed()
        .thenComparing(result -> !(result.item() instanceof BlockItem))
        .thenComparingInt(result -> result.name().length())
        .thenComparing(Result::name);

    public List<Item> search(String query) {
        if (query.isEmpty()) {
            return List.of();
        }

        // best score per item across | separated queries
        Map<Item, Result> best = new HashMap<>();
        for (String subQuery : query.split("\\|")) {
            subQuery = subQuery.trim();
            if (subQuery.isEmpty()) continue;
            for (Result result : searchSingle(subQuery)) {
                best.merge(result.item(), result, (a, b) -> a.score() >= b.score() ? a : b);
            }
        }

        return best.values().stream()
            .sorted(RANKING)
            .limit(LIMIT)
            .map(Result::item)
            .toList();
    }

    private List<Result> searchSingle(String query) {
        List<String> modNames = new ArrayList<>();
        List<String> tagNames = new ArrayList<>();
        List<String> terms = new ArrayList<>();
        for (String word : query.toLowerCase(Locale.ROOT).split("\\s+")) {
            if (word.startsWith("@")) modNames.add(word.substring(1));
            else if (word.startsWith("#")) tagNames.add(word.substring(1));
            else if (!word.isEmpty()) terms.add(word);
        }
        String text = String.join(" ", terms);

        List<Result> results = new ArrayList<>();
        for (Entry entry : entries()) {
            Item item = entry.item();
            if (!modNames.isEmpty() && modNames.stream().noneMatch(mod -> namespace(item).startsWith(mod))) continue;
            if (!tagNames.isEmpty() && tagNames.stream().noneMatch(tag -> hasTag(item, tag))) continue;

            int score = text.isEmpty() ? 1 : score(text, terms, entry); // 1 = only @mod / #tag filters
            if (score > 0) results.add(new Result(item, score, entry.name()));
        }
        return results;
    }

    // higher is better, 0 means no match
    private static int score(String query, List<String> terms, Entry entry) {
        int score = Math.max(
            textScore(query, terms, entry.lowerName(), entry.nameWords()),
            textScore(query, terms, entry.idText(), entry.idWords()));
        if (score > 0 || query.length() < MIN_FUZZY_LENGTH) return score;

        // typos, name only
        int ratio = FuzzySearch.ratio(query, entry.lowerName());
        return ratio >= FUZZY_CUTOFF ? ratio * 5 : 0;
    }

    private static int textScore(String query, List<String> terms, String name, String[] words) {
        if (name.equals(query)) return 1000;
        if (name.startsWith(query)) return 900;
        if (anyStartsWith(words, query)) return 800;
        if (terms.size() > 1 && terms.stream().allMatch(term -> anyStartsWith(words, term))) return 750;
        if (name.contains(query)) return 700;
        if (terms.size() > 1 && terms.stream().allMatch(name::contains)) return 650;
        return 0;
    }

    private static boolean anyStartsWith(String[] words, String prefix) {
        for (String word : words) {
            if (word.startsWith(prefix)) return true;
        }
        return false;
    }

    // rebuilt when the item list or language changes
    private static List<Entry> entries() {
        List<Item> items = RegistryProvider.getItems();
        Language language = Language.getInstance();
        if (cachedEntries == null || cachedItems != items || cachedLanguage != language) {
            List<Entry> entries = new ArrayList<>(items.size());
            for (Item item : items) {
                String name = language.getOrDefault(item.getDescriptionId());
                String lowerName = name.toLowerCase(Locale.ROOT);
                String idText = path(item).replace('_', ' ');
                entries.add(new Entry(item, name, lowerName, lowerName.split("[\\s_\\-]+"), idText, idText.split(" ")));
            }
            cachedEntries = entries;
            cachedItems = items;
            cachedLanguage = language;
        }
        return cachedEntries;
    }

    private static boolean hasTag(Item item, String tag) {
        return item.builtInRegistryHolder().tags().anyMatch(tagKey -> tagKey.location().getPath().startsWith(tag));
    }

    private static String namespace(Item item) {
        //? if >=1.21.11 {
        /*return item.builtInRegistryHolder().key().identifier().getNamespace();
        *///?} else {
        return item.builtInRegistryHolder().key().location().getNamespace();
        //?}
    }

    private static String path(Item item) {
        //? if >=1.21.11 {
        /*return item.builtInRegistryHolder().key().identifier().getPath();
        *///?} else {
        return item.builtInRegistryHolder().key().location().getPath();
        //?}
    }
}
