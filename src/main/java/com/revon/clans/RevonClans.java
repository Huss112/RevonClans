package com.revon.clans;

import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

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
        if (clans != null) clans.save(false);
        if (stats != null) stats.save(false);
    }

    public ClanManager clans() { return clans; }
    public StatsManager stats() { return stats; }

    public void msg(CommandSender s, String text) {
        s.sendMessage(Util.comp(PREFIX + text));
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
