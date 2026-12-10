package com.revon.clans;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.*;

public final class ClanManager {
    public record Invite(String clan, UUID inviter, long expires) {}

    private final RevonClans plugin;
    private final File file;
    private final Map<String, Clan> clans = new LinkedHashMap<>();
    private final Map<UUID, Clan> byPlayer = new HashMap<>();
    private final Map<UUID, Invite> invites = new HashMap<>();
    private boolean dirty;

    public ClanManager(RevonClans plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "clans.yml");
    }

    public Clan get(String name) {
        return name == null ? null : clans.get(name.toLowerCase(Locale.ROOT));
    }

    public Clan ofPlayer(UUID id) {
        return byPlayer.get(id);
    }

    public Collection<Clan> all() {
        return clans.values();
    }

    public boolean tagTaken(String tag) {
        for (Clan c : clans.values()) if (c.tag.equalsIgnoreCase(tag)) return true;
        return false;
    }

    public Clan create(String name, String tag, Player owner) {
        Clan c = new Clan(name, tag.toUpperCase(Locale.ROOT), owner.getUniqueId(), System.currentTimeMillis());
        c.members.put(owner.getUniqueId(), new Clan.Member(owner.getName(), c.created));
        clans.put(name.toLowerCase(Locale.ROOT), c);
        byPlayer.put(owner.getUniqueId(), c);
        dirty = true;
        return c;
    }

    public void addMember(Clan c, Player p) {
        c.members.put(p.getUniqueId(), new Clan.Member(p.getName(), System.currentTimeMillis()));
        byPlayer.put(p.getUniqueId(), c);
        dirty = true;
    }

    public void removeMember(Clan c, UUID id) {
        c.members.remove(id);
        byPlayer.remove(id);
        dirty = true;
    }

    public void disband(Clan c) {
        for (UUID id : c.members.keySet()) byPlayer.remove(id);
        clans.remove(c.name.toLowerCase(Locale.ROOT));
        invites.values().removeIf(i -> i.clan().equalsIgnoreCase(c.name));
        dirty = true;
    }

    public void refreshName(UUID id, String name) {
        Clan c = byPlayer.get(id);
        if (c == null) return;
        Clan.Member m = c.members.get(id);
        if (m != null && !m.name().equals(name)) {
            c.members.put(id, new Clan.Member(name, m.joined()));
            dirty = true;
        }
    }

    public void addInvite(UUID target, Invite invite) {
        invites.put(target, invite);
    }

    public void clearInvite(UUID target) {
        invites.remove(target);
    }

    /** Removes and returns the invite if it is still valid. */
    public Invite takeInvite(UUID target) {
        Invite i = invites.remove(target);
        return (i == null || i.expires() < System.currentTimeMillis()) ? null : i;
    }

    public void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = y.getConfigurationSection("clans");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            try {
                ConfigurationSection s = root.getConfigurationSection(key);
                if (s == null) continue;
                Clan c = new Clan(s.getString("name", key), s.getString("tag", "?"),
                        UUID.fromString(Objects.requireNonNull(s.getString("owner"))), s.getLong("created"));
                ConfigurationSection ms = s.getConfigurationSection("members");
                if (ms != null) {
                    for (String u : ms.getKeys(false)) {
                        UUID id = UUID.fromString(u);
                        c.members.put(id, new Clan.Member(ms.getString(u + ".name", "?"), ms.getLong(u + ".joined")));
                        byPlayer.put(id, c);
                    }
                }
                clans.put(c.name.toLowerCase(Locale.ROOT), c);
            } catch (Exception ex) {
                plugin.getLogger().warning("Failed to load clan '" + key + "': " + ex.getMessage());
            }
        }
    }

    public void save(boolean async) {
        if (!dirty) return;
        dirty = false;
        YamlConfiguration y = new YamlConfiguration();
        for (Clan c : clans.values()) {
            String p = "clans." + c.name.toLowerCase(Locale.ROOT);
            y.set(p + ".name", c.name);
            y.set(p + ".tag", c.tag);
            y.set(p + ".owner", c.owner.toString());
            y.set(p + ".created", c.created);
            for (Map.Entry<UUID, Clan.Member> e : c.members.entrySet()) {
                y.set(p + ".members." + e.getKey() + ".name", e.getValue().name());
                y.set(p + ".members." + e.getKey() + ".joined", e.getValue().joined());
            }
        }
        plugin.writeFile(file, y.saveToString(), async);
    }
}
