package com.campus.framework.aop;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Atomic, bounded, monotonic sliding windows for explicit single-process local development. */
@Component
@Profile("dev & single-node")
public class SingleNodeRateLimiter {
    private static final int MAX_KEYS = 20_000;
    private record Window(ArrayDeque<Long> entries, long durationNanos) {}
    private final Map<String, Window> windows = new HashMap<>();

    public synchronized boolean allow(List<String> keys, long windowMillis, int permits) {
        if (windowMillis < 1 || permits < 1 || keys.isEmpty()) throw new IllegalArgumentException("Invalid rate limit");
        long duration = TimeUnit.MILLISECONDS.toNanos(windowMillis);
        long now = System.nanoTime();
        Set<String> unique = new LinkedHashSet<>(keys);
        long missing = unique.stream().filter(k -> !windows.containsKey(k)).count();
        if (windows.size() + missing > MAX_KEYS) {
            windows.entrySet().removeIf(e -> {
                prune(e.getValue(), now);
                return e.getValue().entries().isEmpty();
            });
            missing = unique.stream().filter(k -> !windows.containsKey(k)).count();
            if (windows.size() + missing > MAX_KEYS) return false;
        }
        for (String key : unique) {
            Window w = windows.get(key);
            if (w == null) continue;
            if (w.durationNanos() != duration) throw new IllegalStateException("Rate rule duration changed");
            prune(w, now);
            if (w.entries().size() >= permits) return false;
        }
        for (String key : unique) {
            Window w = windows.computeIfAbsent(key, k -> new Window(new ArrayDeque<>(), duration));
            w.entries().addLast(now);
        }
        return true;
    }

    private static void prune(Window w, long now) {
        while (!w.entries().isEmpty() && now - w.entries().getFirst() >= w.durationNanos()) w.entries().removeFirst();
    }
}
