package dev.crystalforge.core;

import java.util.concurrent.ThreadLocalRandom;

/** Token-Bucket: begrenzt die Gesamtzahl der Aktionen pro Sekunde (mit optionaler Zufallsschwankung). */
public final class Cps {
    private double tokens = 1.0;
    private long lastNs = System.nanoTime();

    public void update(double cps, double jitterPercent) {
        long now = System.nanoTime();
        double dt = Math.min((now - lastNs) / 1.0e9, 0.25);
        lastNs = now;
        double jitter = (ThreadLocalRandom.current().nextDouble() * 2.0 - 1.0) * jitterPercent / 100.0;
        double rate = Math.max(0.1, cps * (1.0 + jitter));
        double capacity = Math.max(1.0, Math.ceil(cps / 20.0)); // maximal ein Tick Burst
        tokens = Math.min(capacity, tokens + dt * rate);
    }

    public boolean take() {
        if (tokens >= 1.0) {
            tokens -= 1.0;
            return true;
        }
        return false;
    }
}
