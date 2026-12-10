package com.revon.clans;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class StatsManager {
    private static final int[] ZERO = new int[3];

    private final RevonClans plugin;
    private final File file;
    private final Map<UUID, int[]> map = new HashMap<>(); // kills, deaths, streak
    private boolean dirty;

    public StatsManager(RevonClans plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "stats.yml");
    }

    public int kills(UUID id) { return map.getOrDefault(id, ZERO)[0]; }
    public int deaths(UUID id) { return map.getOrDefault(id, ZERO)[1]; }
    public int streak(UUID id) { return map.getOrDefault(id, ZERO)[2]; }

    public double kdr(UUID id) {
        int[] s = map.getOrDefault(id, ZERO);
        return s[1] == 0 ? s[0] : (double) s[0] / s[1];
    }

    public String kdrText(UUID id) {
        return String.format(Locale.US, "%.2f", kdr(id));
    }

    public int clanKills(Clan c) {
        int total = 0;
        for (UUID id : c.members.keySet()) total += kills(id);
        return total;
    }

    public String clanKdrText(Clan c) {
        int k = 0, d = 0;
        for (UUID id : c.members.keySet()) {
            k += kills(id);
            d += deaths(id);
        }
        return String.format(Locale.US, "%.2f", d == 0 ? (double) k : (double) k / d);
    }

    public void kill(UUID id) {
        int[] s = map.computeIfAbsent(id, k -> new int[3]);
        s[0]++;
        s[2]++;
        dirty = true;
    }

    public void death(UUID id) {
        int[] s = map.computeIfAbsent(id, k -> new int[3]);
        s[1]++;
        s[2] = 0;
        dirty = true;
    }

    public void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection s = y.getConfigurationSection("s");
        if (s == null) return;
        for (String key : s.getKeys(false)) {
            try {
                String[] p = s.getString(key, "0,0,0").split(",");
                map.put(UUID.fromString(key), new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])});
            } catch (Exception ignored) {}
        }
    }

    public void save(boolean async) {
        if (!dirty) return;
        dirty = false;
        YamlConfiguration y = new YamlConfiguration();
        for (Map.Entry<UUID, int[]> e : map.entrySet()) {
            int[] v = e.getValue();
            y.set("s." + e.getKey(), v[0] + "," + v[1] + "," + v[2]);
        }
        plugin.writeFile(file, y.saveToString(), async);
    }
}
