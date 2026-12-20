package com.lifelab.write.service;

/** Public so the mapper (another package) can use it in generated code. */
public final class ReadingTime {

    private ReadingTime() {
    }

    public static int minutes(int words) {
        return MarkdownText.readingMinutes(words);
    }
}
