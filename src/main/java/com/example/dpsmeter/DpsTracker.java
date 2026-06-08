package com.example.dpsmeter;

import java.util.ArrayDeque;
import java.util.Deque;

public class DpsTracker {

    private record DamageEvent(long timeMs, float damage) {}

    private final Deque<DamageEvent> events = new ArrayDeque<>();
    private float currentDps = 0.0f;

    public void addDamage(float damage) {
        events.addLast(new DamageEvent(System.currentTimeMillis(), damage));
    }

    public void tick() {
        long now = System.currentTimeMillis();
        long windowMs = (long) DpsMeter.config.windowSeconds * 1000L;

        while (!events.isEmpty() && (now - events.peekFirst().timeMs()) > windowMs) {
            events.pollFirst();
        }

        if (events.isEmpty()) {
            currentDps = 0.0f;
            return;
        }

        float total = 0.0f;
        for (DamageEvent e : events) {
            total += e.damage();
        }
        currentDps = total / DpsMeter.config.windowSeconds;
    }

    public float getDps() {
        return currentDps;
    }
}
