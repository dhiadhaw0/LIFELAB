package com.lifelab.write.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MarkdownTextTest {

    @Test
    void stripsMarkdownSyntaxButKeepsTheWords() {
        String md = "# Title\n\nSome **bold** and _italic_ text with a [link](https://example.com/x?a=1) and `code`.\n\n> quote\n\n- one\n- two\n1. three";
        assertThat(MarkdownText.plain(md)).isEqualTo("Title Some bold and italic text with a link and code. quote one two three");
    }

    @Test
    void keepsImageAltTextAndDropsUrlsAndHtml() {
        assertThat(MarkdownText.plain("![a cat](http://x/y.png) <script>alert(1)</script>hi")).isEqualTo("a cat alert(1)hi");
    }

    @Test
    void codeFenceMarkersAreRemovedButCodeIsCounted() {
        assertThat(MarkdownText.plain("```java\nint x = 1;\n```")).isEqualTo("int x = 1;");
    }

    @Test
    void countsWordsAcrossLanguages() {
        assertThat(MarkdownText.wordCount("")).isZero();
        assertThat(MarkdownText.wordCount("Hello, world!")).isEqualTo(2);
        assertThat(MarkdownText.wordCount("l\u2019\u00e9t\u00e9 est chaud \u2014 tr\u00e8s chaud")).isEqualTo(5);
        assertThat(MarkdownText.wordCount("well-known 42 times")).isEqualTo(3);
    }

    @Test
    void excerptsCutAtWordBoundaries() {
        String text = "word ".repeat(100).trim();
        String e = MarkdownText.excerpt(text);
        assertThat(e).endsWith("\u2026").hasSizeLessThanOrEqualTo(201);
        assertThat(e.substring(0, e.length() - 1)).doesNotEndWith(" ").matches("(word ?)+");
        assertThat(MarkdownText.excerpt("short")).isEqualTo("short");
    }

    @Test
    void readingTimeRoundsUpAndIsZeroForNothing() {
        assertThat(MarkdownText.readingMinutes(0)).isZero();
        assertThat(MarkdownText.readingMinutes(1)).isEqualTo(1);
        assertThat(MarkdownText.readingMinutes(200)).isEqualTo(1);
        assertThat(MarkdownText.readingMinutes(201)).isEqualTo(2);
    }
}
