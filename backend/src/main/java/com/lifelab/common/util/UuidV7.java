package com.lifelab.common.util;

import java.security.SecureRandom;
import java.util.UUID;

/**
 * Time-ordered UUID (RFC 9562 version 7). Keeps B-tree primary-key indexes append-mostly,
 * unlike random v4 UUIDs, while remaining generatable in the application.
 */
public final class UuidV7 {

    private static final SecureRandom RANDOM = new SecureRandom();

    private UuidV7() {
    }

    public static UUID generate() {
        long millis = System.currentTimeMillis();
        byte[] rand = new byte[10];
        RANDOM.nextBytes(rand);

        long msb = (millis & 0xFFFFFFFFFFFFL) << 16;           // 48-bit unix ms timestamp
        msb |= 0x7000L;                                          // version 7
        msb |= ((rand[0] & 0x0FL) << 8) | (rand[1] & 0xFFL);    // 12 random bits

        long lsb = 0;
        for (int i = 2; i < 10; i++) {
            lsb = (lsb << 8) | (rand[i] & 0xFFL);
        }
        lsb = (lsb & 0x3FFFFFFFFFFFFFFFL) | 0x8000000000000000L; // variant 10

        return new UUID(msb, lsb);
    }
}
