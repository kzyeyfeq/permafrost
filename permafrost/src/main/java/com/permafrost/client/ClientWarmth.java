package com.permafrost.client;

/** Client-side copy of the player's warmth. Kept free of client-only imports on purpose. */
public final class ClientWarmth {
    private static float warmth = 100.0F;
    private static float rate = 0.0F;
    private static long lastUpdate = 0L;

    private ClientWarmth() {}

    public static void set(float value) {
        long now = System.currentTimeMillis();
        if (lastUpdate > 0L) {
            float dt = (now - lastUpdate) / 1000.0F;
            if (dt > 0.2F && dt < 5.0F) {
                float instant = (value - warmth) / dt;
                rate = rate * 0.5F + instant * 0.5F;
            }
        }
        warmth = value;
        lastUpdate = now;
    }

    public static float warmth() {
        return warmth;
    }

    public static float rate() {
        return rate;
    }
}
