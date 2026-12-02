package labs.cosmic.easyfind.handler;

import labs.cosmic.easyfind.config.EasyConfig;
import labs.cosmic.easyfind.utils.ItemHistory;
import labs.cosmic.easyfind.utils.QueryParser;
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
import java.util.function.Predicate;

public class SearchHandler {
    private static final int LIMIT = 50;
    private static final int FUZZY_CUTOFF = 75;
    private static final int MIN_FUZZY_LENGTH = 4;

    private record Result(Item item, int score, String name, String variant) {
        String entryKey() {
            return variant == null ? RegistryProvider.id(item) : RegistryProvider.id(item) + "\0" + variant;
        }
    }

    // variant != null: a renamed/enchanted stack the player carries
    public record Hit(Item item, String variant) {}

    // searchText: custom name or item name, plus enchantments
    public record Variant(String key, Item item, String name, String searchText) {}
    private record Entry(Item item, String id, String name, String lowerName, String[] nameWords, String idText, String[] idWords, String variant) {}

    private static List<Entry> cachedEntries;
    private static List<Item> cachedItems;
    private static Language cachedLanguage;

    // same score: blocks first, then shorter names
    private static final Comparator<Result> RANKING = Comparator
        .comparingInt(Result::score).reversed()
        .thenComparing(result -> !(result.item() instanceof BlockItem))
        .thenComparingInt(result -> result.name().length())
        .thenComparing(Result::name);

    private final ItemHistory history;

    public SearchHandler(ItemHistory history) {
        this.history = history;
    }

    // allowed limits results, e.g. to carried items in survival
    public List<Hit> search(String query, Predicate<Item> allowed, List<Variant> variants) {
        if (query.isEmpty()) {
            return List.of();
        }
        Map<String, Integer> uses = EasyConfig.saveHistory ? history.uses() : Map.of();
        Map<String, Integer> usesForQuery = EasyConfig.saveHistory ? history.usesFor(query) : Map.of();

        // best score per item across | separated queries
        Map<String, Result> best = new HashMap<>();
        List<Entry> variantEntries = variantEntries(variants);
        for (String subQuery : QueryParser.alternatives(query)) {
            subQuery = subQuery.trim();
            if (subQuery.isEmpty()) continue;
            for (Result result : searchSingle(subQuery, allowed, uses, usesForQuery, variantEntries)) {
                String key = result.entryKey();
                best.merge(key, result, (a, b) -> a.score() >= b.score() ? a : b);
            }
        }

        return best.values().stream()
            .sorted(RANKING)
            .limit(LIMIT)
            .map(result -> new Hit(result.item(), result.variant()))
            .toList();
    }

    private List<Result> searchSingle(String query, Predicate<Item> allowed, Map<String, Integer> uses, Map<String, Integer> usesForQuery, List<Entry> variantEntries) {
        List<String> modNames = new ArrayList<>();
        List<String> tagNames = new ArrayList<>();
        List<String> terms = new ArrayList<>();
        List<String> phrases = new ArrayList<>();
        for (QueryParser.Token token : QueryParser.tokens(query.toLowerCase(Locale.ROOT))) {
            String word = token.text().trim();
            if (word.isEmpty()) continue;
            if (token.quoted()) {
                phrases.add(word);
                terms.add(word);
            } else if (word.startsWith("@")) modNames.add(word.substring(1));
            else if (word.startsWith("#")) tagNames.add(word.substring(1));
            else terms.add(word);
        }
        String text = String.join(" ", terms);

        List<Result> results = new ArrayList<>();
        List<Entry> candidates = new ArrayList<>(entries());
        candidates.addAll(variantEntries);
        for (Entry entry : candidates) {
            Item item = entry.item();
            if (!allowed.test(item)) continue;
            if (!modNames.isEmpty() && modNames.stream().noneMatch(mod -> RegistryProvider.namespace(item).startsWith(mod))) continue;
            if (!tagNames.isEmpty() && tagNames.stream().noneMatch(tag -> hasTag(item, tag))) continue;
            // "quoted" must appear as is, no fuzzy guessing
            if (!phrases.isEmpty() && !phrases.stream().allMatch(phrase -> entry.lowerName().contains(phrase) || entry.idText().contains(phrase))) continue;

            int score = text.isEmpty() ? 1 : score(text, terms, entry, phrases.isEmpty()); // 1 = only @mod / #tag filters
            if (score > 0) results.add(new Result(item, score + historyBonus(entry.id(), uses, usesForQuery), entry.name(), entry.variant()));
        }
        return results;
    }

    // higher is better, 0 means no match
    private static int score(String query, List<String> terms, Entry entry, boolean fuzzy) {
        int score = Math.max(
            textScore(query, terms, entry.lowerName(), entry.nameWords()),
            textScore(query, terms, entry.idText(), entry.idWords()));
        if (score > 0 || !fuzzy || query.length() < MIN_FUZZY_LENGTH) return score;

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

    // picked for this exact search: up to +150, can beat one tier
    // used a lot in this world: up to +30, only reorders within a tier
    private static int historyBonus(String id, Map<String, Integer> uses, Map<String, Integer> usesForQuery) {
        return Math.min(usesForQuery.getOrDefault(id, 0), 5) * 30
            + Math.min(uses.getOrDefault(id, 0), 10) * 3;
    }

    private static List<Entry> variantEntries(List<Variant> variants) {
        List<Entry> entries = new ArrayList<>();
        for (Variant variant : variants) {
            String lower = variant.searchText().toLowerCase(Locale.ROOT);
            entries.add(new Entry(variant.item(), RegistryProvider.id(variant.item()), variant.name(), lower,
                lower.split("[\\s_\\-]+"), "", new String[0], variant.key()));
        }
        return entries;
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
                String idText = RegistryProvider.path(item).replace('_', ' ');
                entries.add(new Entry(item, RegistryProvider.id(item), name, lowerName, lowerName.split("[\\s_\\-]+"), idText, idText.split(" "), null));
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
}
