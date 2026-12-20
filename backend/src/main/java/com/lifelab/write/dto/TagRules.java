package com.lifelab.write.dto;

/** Shared tag syntax: 1-30 letters, digits, spaces or hyphens, starting with a letter or digit. */
final class TagRules {

    static final String PATTERN = "^[\\p{L}\\p{N}][\\p{L}\\p{N} \\-]{0,29}$";
    static final String MESSAGE = "Tags use letters, numbers, spaces and hyphens (up to 30 characters)";

    private TagRules() {
    }
}
