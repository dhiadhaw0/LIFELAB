package com.lifelab.security;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-memory sliding-window limiter. Correct for a single application instance; running several
 * instances needs a shared store (e.g. Redis), which is a documented follow-up for scale-out.
 */
public class RateLimiter {

    public record Decision(boolean allowed, long retryAfterSeconds) {
    }

    private static final int PURGE_EVERY = 500;

    private final Clock clock;
    /** The recent hits of one key and the window they count in, so a purge never judges them by another rule's window. */
    private record Hits(Deque<Long> times, long windowMs) {
    }

    private final ConcurrentHashMap<String, Hits> hits = new ConcurrentHashMap<>();
    private final AtomicInteger calls = new AtomicInteger();

    public RateLimiter(Clock clock) {
        this.clock = clock;
    }

    public Decision tryAcquire(String key, int limit, Duration window) {
        long now = clock.millis();
        long windowMs = window.toMillis();
        Deque<Long> deque = hits.computeIfAbsent(key, k -> new Hits(new ArrayDeque<>(), windowMs)).times();
        Decision decision;
        synchronized (deque) {
            while (!deque.isEmpty() && now - deque.peekFirst() >= windowMs) {
                deque.pollFirst();
            }
            if (deque.size() >= limit) {
                long retryMs = windowMs - (now - deque.peekFirst());
                decision = new Decision(false, Math.max(1, (retryMs + 999) / 1000));
            } else {
                deque.addLast(now);
                decision = new Decision(true, 0);
            }
        }
        if (calls.incrementAndGet() % PURGE_EVERY == 0) {
            purge(now);
        }
        return decision;
    }

    private void purge(long now) {
        hits.entrySet().removeIf(e -> {
            synchronized (e.getValue().times()) {
                Long newest = e.getValue().times().peekLast();
                return newest == null || now - newest >= e.getValue().windowMs();
            }
        });
    }
}
