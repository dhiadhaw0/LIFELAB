package com.lifelab.common.search;

import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * A search query: up to five words, all of which must be found (in any order, anywhere in the item). The database is asked
 * for the longest word, which narrows the candidates cheaply, and {@link #matches} then checks all of them.
 */
public final class SearchTerms {

    public static final int MIN_LENGTH = 2;
    public static final int MAX_LENGTH = 100;
    private static final int MAX_TERMS = 5;
    /** How many candidates a module reads from the database before checking every word. */
    public static final int CANDIDATES = 200;

    private final List<String> terms;

    private SearchTerms(List<String> terms) {
        this.terms = terms;
    }

    /** Null when the query is too short to mean anything once trimmed. */
    public static SearchTerms parse(String query) {
        if (query == null) {
            return null;
        }
        String q = query.strip();
        if (q.length() < MIN_LENGTH || q.length() > MAX_LENGTH) {
            return null;
        }
        List<String> words = new LinkedHashSet<>(Arrays.asList(q.toLowerCase(Locale.ROOT).split("\\s+"))).stream().limit(MAX_TERMS).toList();
        return new SearchTerms(words);
    }

    public List<String> terms() {
        return terms;
    }

    private String longest() {
        return terms.stream().max(Comparator.comparingInt(String::length)).orElse("");
    }

    /** A {@code like ... escape '\'} pattern for the longest word; {@code %}, {@code _} and {@code \} are plain text. */
    public String pattern() {
        return "%" + longest().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    /** True when every word appears in the text of the item (all its fields together). */
    public boolean matches(String... fields) {
        String all = joined(fields);
        return terms.stream().allMatch(all::contains);
    }

    /** True when every word appears in the title alone: such a hit outranks one found only in the body. */
    public boolean matchesTitle(String title) {
        return title != null && matches(title);
    }

    /**
     * About {@code max} characters of the first field holding a word, around that word. Null when no field does: the match
     * is then in the title, which the client shows anyway.
     */
    public String snippet(int max, String... fields) {
        for (String f : fields) {
            if (f == null || f.isBlank()) {
                continue;
            }
            String flat = f.strip().replaceAll("\\s+", " ");
            String lower = flat.toLowerCase(Locale.ROOT);
            int at = terms.stream().mapToInt(lower::indexOf).filter(i -> i >= 0).min().orElse(-1);
            if (at >= 0) {
                return window(flat, at, max);
            }
        }
        return null;
    }

    private static String window(String text, int at, int max) {
        if (text.length() <= max) {
            return text;
        }
        int start = Math.max(0, Math.min(at - max / 4, text.length() - max));
        String cut = text.substring(start, Math.min(text.length(), start + max)).strip();
        return (start > 0 ? "…" : "") + cut + (start + max < text.length() ? "…" : "");
    }

    private static String joined(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (String f : fields) {
            if (f != null) {
                sb.append(f.toLowerCase(Locale.ROOT)).append('\n');
            }
        }
        return sb.toString();
    }
}
