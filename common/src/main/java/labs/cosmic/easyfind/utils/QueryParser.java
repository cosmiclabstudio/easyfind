package labs.cosmic.easyfind.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Splits a search query into words, "quoted phrases" and an x32 amount. */
public final class QueryParser {
    private static final Pattern AMOUNT = Pattern.compile("[xX*]\\d{1,4}");

    // text has no quotes; start/end cover the quotes
    public record Token(String text, int start, int end, boolean quoted) {}

    private QueryParser() {}

    public static List<Token> tokens(String query) {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        int length = query.length();
        while (i < length) {
            char c = query.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            int start = i;
            if (c == '"') {
                // unclosed quote runs to the end
                int close = query.indexOf('"', i + 1);
                int end = close == -1 ? length : close + 1;
                tokens.add(new Token(query.substring(i + 1, close == -1 ? length : close), start, end, true));
                i = end;
            } else {
                while (i < length && !Character.isWhitespace(query.charAt(i)) && query.charAt(i) != '"') i++;
                tokens.add(new Token(query.substring(start, i), start, i, false));
            }
        }
        return tokens;
    }

    // splits on | outside quotes
    public static List<String> alternatives(String query) {
        List<String> parts = new ArrayList<>();
        boolean quoted = false;
        int start = 0;
        for (int i = 0; i < query.length(); i++) {
            char c = query.charAt(i);
            if (c == '"') quoted = !quoted;
            else if (c == '|' && !quoted) {
                parts.add(query.substring(start, i));
                start = i + 1;
            }
        }
        parts.add(query.substring(start));
        return parts;
    }

    // "stone x32" or "x32 stone", needs other words and never counts inside quotes
    public static Token amountToken(String query) {
        List<Token> tokens = tokens(query);
        if (tokens.size() < 2) return null;
        Token last = tokens.get(tokens.size() - 1);
        if (isAmount(last)) return last;
        Token first = tokens.get(0);
        return isAmount(first) ? first : null;
    }

    public static int amount(String query) {
        Token token = amountToken(query);
        return token == null ? 0 : Integer.parseInt(token.text().substring(1));
    }

    public static String withoutAmount(String query) {
        Token token = amountToken(query);
        if (token == null) return query;
        return (query.substring(0, token.start()) + query.substring(token.end())).trim();
    }

    private static boolean isAmount(Token token) {
        return !token.quoted() && AMOUNT.matcher(token.text()).matches();
    }
}
