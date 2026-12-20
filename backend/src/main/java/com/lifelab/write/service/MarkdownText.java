package com.lifelab.write.service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Derives plain text, word counts and excerpts from Markdown. Pure functions, no I/O. */
final class MarkdownText {

    private static final Pattern IMAGE = Pattern.compile("!\\[([^\\]]*)]\\([^)]*\\)");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]*)]\\([^)]*\\)");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>\\n]+>");
    private static final Pattern FENCE = Pattern.compile("(?m)^\\s*(```|~~~).*$");
    private static final Pattern LINE_PREFIX = Pattern.compile("(?m)^\\s*(#{1,6}\\s+|>+\\s?|[-*+]\\s+|\\d+[.)]\\s+|---+\\s*$|\\*\\*\\*+\\s*$)");
    private static final Pattern EMPHASIS = Pattern.compile("[*_~`]+");
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N}'\u2019-]*");
    private static final int EXCERPT_CHARS = 200;

    private MarkdownText() {
    }

    static String plain(String markdown) {
        if (markdown == null || markdown.isBlank()) {
            return "";
        }
        String s = FENCE.matcher(markdown).replaceAll("");
        s = IMAGE.matcher(s).replaceAll("$1");
        s = LINK.matcher(s).replaceAll("$1");
        s = HTML_TAG.matcher(s).replaceAll("");
        s = LINE_PREFIX.matcher(s).replaceAll("");
        s = EMPHASIS.matcher(s).replaceAll("");
        return s.replaceAll("\\s+", " ").trim();
    }

    static int wordCount(String plain) {
        Matcher m = WORD.matcher(plain);
        int n = 0;
        while (m.find()) {
            n++;
        }
        return n;
    }

    /** First ~200 characters of plain text, cut at a word boundary. */
    static String excerpt(String plain) {
        if (plain.length() <= EXCERPT_CHARS) {
            return plain;
        }
        int cut = plain.lastIndexOf(' ', EXCERPT_CHARS);
        if (cut < EXCERPT_CHARS / 2) {
            cut = EXCERPT_CHARS;
        }
        return plain.substring(0, cut).stripTrailing() + "\u2026";
    }

    /** Whole minutes at an average adult reading speed; 0 for empty content. */
    static int readingMinutes(int words) {
        return words == 0 ? 0 : Math.max(1, (int) Math.ceil(words / 200.0));
    }
}
