package com.lifelab.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.lifelab.common.util.UuidV7;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UuidV7Test {

    @Test
    void hasVersion7AndRfcVariant() {
        UUID id = UuidV7.generate();
        assertThat(id.version()).isEqualTo(7);
        assertThat(id.variant()).isEqualTo(2);
    }

    @Test
    void embedsCurrentTimestampAndIsUnique() {
        long before = System.currentTimeMillis();
        UUID id = UuidV7.generate();
        long ts = id.getMostSignificantBits() >>> 16;
        assertThat(ts).isBetween(before, System.currentTimeMillis());

        Set<UUID> ids = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            ids.add(UuidV7.generate());
        }
        assertThat(ids).hasSize(10_000);
    }
}
