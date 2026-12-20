package com.lifelab.common.stats;

/** One headline number. {@code unit} is an optional noun the client shows after the value ("pages", "/ 5"). */
public record Stat(String key, String label, double value, String unit) {

    public static Stat of(String key, String label, long value) {
        return new Stat(key, label, value, null);
    }

    public static Stat of(String key, String label, long value, String unit) {
        return new Stat(key, label, value, unit);
    }
}
