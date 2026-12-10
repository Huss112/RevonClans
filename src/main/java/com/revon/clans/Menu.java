package com.revon.clans;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import com.destroystokyo.paper.profile.PlayerProfile;
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Base class of every RevonClans menu. */
public abstract class Menu implements InventoryHolder {
    protected final RevonClans pl;
    protected final Clan clan;
    protected Inventory inv;

    protected Menu(RevonClans pl, Clan clan) {
        this.pl = pl;
        this.clan = clan;
    }

    public Clan clan() { return clan; }

    @Override
    public Inventory getInventory() { return inv; }

    public void open(Player p) { p.openInventory(inv); }

    /** A click on a slot of this menu (the event is already cancelled). */
    public abstract void click(Player p, int slot, ClickType type);

    /** Something about the clan changed while the viewer has this menu open. */
    public abstract void refresh(Player viewer);

    /** Runs on the next tick: inventories must not be opened/closed inside a click event. */
    protected void later(Runnable r) {
        Bukkit.getScheduler().runTask(pl, r);
    }

    protected static ItemStack item(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        apply(meta, name, lore);
        it.setItemMeta(meta);
        return it;
    }

    protected static ItemStack head(UUID id, String playerName, String name, String... lore) {
        ItemStack it = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) it.getItemMeta();
        Player online = Bukkit.getPlayer(id);
        // Cache only: never waits for Mojang on the main thread.
        PlayerProfile profile = online != null ? online.getPlayerProfile() : Bukkit.createProfile(id, playerName);
        if (online == null) profile.completeFromCache();
        meta.setPlayerProfile(profile);
        apply(meta, name, lore);
        it.setItemMeta(meta);
        return it;
    }

    private static void apply(ItemMeta meta, String name, String... lore) {
        meta.displayName(Util.item(name));
        if (lore.length > 0) {
            List<Component> l = new ArrayList<>(lore.length);
            for (String s : lore) l.add(Util.item(s));
            meta.lore(l);
        }
    }
}
