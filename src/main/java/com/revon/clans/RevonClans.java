package com.revon.clans;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

public final class RevonClans extends JavaPlugin {
    public static final String PREFIX = "&6" + Util.sc("RevonClans") + " &8» &7";

    private ClanManager clans;
    private StatsManager stats;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        clans = new ClanManager(this);
        stats = new StatsManager(this);
        clans.load();
        stats.load();

        ClanCommand cmd = new ClanCommand(this);
        PluginCommand pc = getCommand("clan");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new GuiListener(), this);

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new RevonExpansion(this).register();
            getLogger().info("PlaceholderAPI hooked: %revon_*% placeholders registered.");
        }

        // Save only when something changed, every 5 minutes, file write is async.
        long period = 20L * 60 * 5;
        getServer().getScheduler().runTaskTimer(this, () -> {
            clans.save(true);
            stats.save(true);
        }, period, period);
    }

    @Override
    public void onDisable() {
        // An open menu must not survive the plugin, or its items could be taken.
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu) p.closeInventory();
        }
        if (clans != null) clans.save(false);
        if (stats != null) stats.save(false);
    }

    public ClanManager clans() { return clans; }
    public StatsManager stats() { return stats; }

    public void msg(CommandSender s, String text) {
        s.sendMessage(Util.comp(PREFIX + text));
    }

    public void broadcast(Clan c, String text) {
        for (UUID id : c.members.keySet()) {
            Player o = Bukkit.getPlayer(id);
            if (o != null) msg(o, text);
        }
    }

    public void kick(Player by, Clan c, UUID target) {
        Clan.Member m = c.members.get(target);
        if (clans.get(c.name) != c || !c.owner.equals(by.getUniqueId()) || m == null || target.equals(c.owner)) {
            msg(by, "&cThat player can no longer be kicked.");
            return;
        }
        clans.removeMember(c, target);
        Player t = Bukkit.getPlayer(target);
        if (t != null) msg(t, "&cYou were kicked from the clan &6" + c.name);
        broadcast(c, "&e" + m.name() + " &cwas kicked from the clan.");
        refreshMenus(c);
    }

    public void disband(Player by, Clan c) {
        if (clans.get(c.name) != c || !c.owner.equals(by.getUniqueId())) {
            msg(by, "&cThat clan can no longer be deleted.");
            return;
        }
        broadcast(c, "&cThe clan was disbanded: &6" + c.name);
        clans.disband(c);
        refreshMenus(c);
    }

    /** Updates open menus of this clan on the next tick. No repeating task, so no idle cost. */
    public void refreshMenus(Clan c) {
        if (c == null) return;
        getServer().getScheduler().runTask(this, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getOpenInventory().getTopInventory().getHolder() instanceof Menu menu && menu.clan() == c) {
                    menu.refresh(p);
                }
            }
        });
    }

    public void writeFile(File f, String content, boolean async) {
        Runnable r = () -> {
            try {
                f.getParentFile().mkdirs();
                Path tmp = f.toPath().resolveSibling(f.getName() + ".tmp");
                Files.writeString(tmp, content, StandardCharsets.UTF_8);
                Files.move(tmp, f.toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                getLogger().warning("Could not save " + f.getName() + ": " + e.getMessage());
            }
        };
        if (async && isEnabled()) getServer().getScheduler().runTaskAsynchronously(this, r);
        else r.run();
    }
}
