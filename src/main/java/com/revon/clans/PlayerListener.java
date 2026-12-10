package com.revon.clans;

import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerListener implements Listener {
    private final RevonClans pl;

    public PlayerListener(RevonClans pl) {
        this.pl = pl;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent e) {
        Player victim = e.getEntity();
        Player killer = victim.getKiller();
        pl.stats().death(victim.getUniqueId());
        pl.refreshMenus(pl.clans().ofPlayer(victim.getUniqueId()));
        if (killer != null && !killer.equals(victim)) {
            pl.stats().kill(killer.getUniqueId());
            pl.refreshMenus(pl.clans().ofPlayer(killer.getUniqueId()));
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        pl.clans().refreshName(e.getPlayer().getUniqueId(), e.getPlayer().getName());
        pl.refreshMenus(pl.clans().ofPlayer(e.getPlayer().getUniqueId()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        pl.clans().clearInvite(e.getPlayer().getUniqueId());
        pl.refreshMenus(pl.clans().ofPlayer(e.getPlayer().getUniqueId()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (pl.getConfig().getBoolean("friendly-fire", false)) return;
        if (!(e.getEntity() instanceof Player victim)) return;
        Player attacker = null;
        if (e.getDamager() instanceof Player p) attacker = p;
        else if (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player sp) attacker = sp;
        if (attacker == null || attacker.equals(victim)) return;
        Clan a = pl.clans().ofPlayer(attacker.getUniqueId());
        if (a != null && a == pl.clans().ofPlayer(victim.getUniqueId())) e.setCancelled(true);
    }
}
