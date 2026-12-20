package com.lifelab.common.journey;

/** Small helpers for turning stored text into timeline titles and details. */
public final class MomentText {

    private MomentText() {
    }

    /** The first {@code max} characters on one line, with an ellipsis when something was cut. Null for blank text. */
    public static String snippet(String text, int max) {
        if (text == null) {
            return null;
        }
        String oneLine = text.strip().replaceAll("\\s+", " ");
        if (oneLine.isEmpty()) {
            return null;
        }
        return oneLine.length() <= max ? oneLine : oneLine.substring(0, max - 1).stripTrailing() + "…";
    }

    public static String orElse(String text, String fallback) {
        return text == null || text.isBlank() ? fallback : text.strip();
    }
}
