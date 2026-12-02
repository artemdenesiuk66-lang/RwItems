package ru.rwitems;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CooldownManager {

    private final Map<String, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Long> antiFlyUntil = new HashMap<>();

    public boolean isOnCooldown(UUID uuid, String key) {
        Long until = cooldowns.get(uuid + ":" + key);
        if (until == null) return false;
        if (System.currentTimeMillis() >= until) {
            cooldowns.remove(uuid + ":" + key);
            return false;
        }
        return true;
    }

    public long getRemainingSeconds(UUID uuid, String key) {
        Long until = cooldowns.get(uuid + ":" + key);
        if (until == null) return 0;
        long diff = until - System.currentTimeMillis();
        return diff > 0 ? (long) Math.ceil(diff / 1000.0) : 0;
    }

    public void setCooldown(UUID uuid, String key, int seconds) {
        if (seconds <= 0) return;
        cooldowns.put(uuid + ":" + key, System.currentTimeMillis() + seconds * 1000L);
    }

    public void setAntiFly(UUID uuid, int seconds) {
        antiFlyUntil.put(uuid, System.currentTimeMillis() + seconds * 1000L);
    }

    public boolean isAntiFlyActive(UUID uuid) {
        Long until = antiFlyUntil.get(uuid);
        if (until == null) return false;
        if (System.currentTimeMillis() >= until) {
            antiFlyUntil.remove(uuid);
            return false;
        }
        return true;
    }
}
