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

    private record Result(Item item, int score, String name) {}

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
        for (Item item : RegistryProvider.getItems()) {
            if (!modNames.isEmpty() && modNames.stream().noneMatch(mod -> namespace(item).startsWith(mod))) continue;
            if (!tagNames.isEmpty() && tagNames.stream().noneMatch(tag -> hasTag(item, tag))) continue;

            String name = displayName(item);
            int score = text.isEmpty()
                ? 1 // only @mod / #tag filters
                : Math.max(score(text, terms, name), score(text, terms, path(item).replace('_', ' ')));
            if (score > 0) results.add(new Result(item, score, name));
        }
        return results;
    }

    // higher is better, 0 means no match
    private static int score(String query, List<String> terms, String candidate) {
        String name = candidate.toLowerCase(Locale.ROOT);
        if (name.equals(query)) return 1000;
        if (name.startsWith(query)) return 900;

        String[] words = name.split("[\\s_\\-]+");
        for (String word : words) {
            if (word.startsWith(query)) return 800;
        }
        if (terms.size() > 1 && terms.stream().allMatch(term -> anyStartsWith(words, term))) return 750;
        if (name.contains(query)) return 700;
        if (terms.size() > 1 && terms.stream().allMatch(name::contains)) return 650;

        int ratio = FuzzySearch.weightedRatio(query, name);
        return ratio >= FUZZY_CUTOFF ? ratio * 5 : 0;
    }

    private static boolean anyStartsWith(String[] words, String prefix) {
        for (String word : words) {
            if (word.startsWith(prefix)) return true;
        }
        return false;
    }

    private static String displayName(Item item) {
        return Language.getInstance().getOrDefault(item.getDescriptionId());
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
