package com.lifelab.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

    /** Minimal controllable clock. */
    static class MutableClock extends Clock {
        private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-01-01T00:00:00Z"));

        void advance(Duration d) {
            now.updateAndGet(i -> i.plus(d));
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    }

    private final MutableClock clock = new MutableClock();
    private final RateLimiter limiter = new RateLimiter(clock);
    private final Duration window = Duration.ofMinutes(1);

    @Test
    void allowsUpToTheLimitThenBlocksWithRetryAfter() {
        for (int i = 0; i < 3; i++) {
            assertThat(limiter.tryAcquire("k", 3, window).allowed()).isTrue();
        }
        clock.advance(Duration.ofSeconds(20));
        var blocked = limiter.tryAcquire("k", 3, window);
        assertThat(blocked.allowed()).isFalse();
        assertThat(blocked.retryAfterSeconds()).isEqualTo(40);
    }

    @Test
    void windowSlidesSoCapacityReturns() {
        for (int i = 0; i < 3; i++) {
            limiter.tryAcquire("k", 3, window);
        }
        assertThat(limiter.tryAcquire("k", 3, window).allowed()).isFalse();
        clock.advance(window);
        assertThat(limiter.tryAcquire("k", 3, window).allowed()).isTrue();
    }

    @Test
    void keysAreIndependent() {
        for (int i = 0; i < 3; i++) {
            limiter.tryAcquire("a", 3, window);
        }
        assertThat(limiter.tryAcquire("a", 3, window).allowed()).isFalse();
        assertThat(limiter.tryAcquire("b", 3, window).allowed()).isTrue();
    }

    @Test
    void aPurgeNeverForgetsALongWindowBecauseAShortOneTriggeredIt() {
        // one hit under a one-hour rule...
        assertThat(limiter.tryAcquire("long", 1, Duration.ofHours(1)).allowed()).isTrue();
        clock.advance(Duration.ofMinutes(10));
        // ...then plenty of traffic under a one-minute rule, enough to trigger several purges
        for (int i = 0; i < 1500; i++) {
            limiter.tryAcquire("busy" + i, 5, Duration.ofMinutes(1));
        }
        // the hour-long counter still remembers its hit
        assertThat(limiter.tryAcquire("long", 1, Duration.ofHours(1)).allowed()).isFalse();
    }
}
