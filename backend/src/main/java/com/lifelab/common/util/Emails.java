package com.lifelab.common.util;

import java.util.Locale;

public final class Emails {

    private Emails() {
    }

    /** The canonical stored form: trimmed and lower-cased (the database enforces lower case). */
    public static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
