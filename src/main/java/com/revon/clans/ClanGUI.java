package com.revon.clans;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class ClanGUI implements InventoryHolder {
    private static final int PER_PAGE = 36; // slots 9..44

    private final RevonClans pl;
    private final Clan clan;
    private final Inventory inv;
    private final List<UUID> order = new ArrayList<>();
    private int page;

    public ClanGUI(RevonClans pl, Clan clan, int page) {
        this.pl = pl;
        this.clan = clan;
        this.order.addAll(clan.members.keySet());
        this.order.sort(Comparator.comparingLong(id -> {
            Clan.Member m = clan.members.get(id);
            return m == null ? Long.MAX_VALUE : m.joined();
        }));
        this.inv = Bukkit.createInventory(this, 54, Util.comp("&8" + Util.sc("members") + " &7- &6" + clan.name));
        this.page = Math.max(0, Math.min(page, pages() - 1));
        render();
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    public int page() { return page; }

    public int pages() { return Math.max(1, (order.size() + PER_PAGE - 1) / PER_PAGE); }

    public void setPage(int p) {
        this.page = Math.max(0, Math.min(p, pages() - 1));
        render();
    }

    public void open(Player p) {
        p.openInventory(inv);
    }

    private ItemStack simple(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta meta = it.getItemMeta();
        meta.displayName(Util.item(name));
        if (lore.length > 0) {
            List<net.kyori.adventure.text.Component> l = new ArrayList<>();
            for (String s : lore) l.add(Util.item(s));
            meta.lore(l);
        }
        it.setItemMeta(meta);
        return it;
    }

    private ItemStack head(UUID id, String name, String... lore) {
        ItemStack it = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) it.getItemMeta();
        OfflinePlayer op = Bukkit.getOfflinePlayer(id);
        meta.setOwningPlayer(op);
        meta.displayName(Util.item(name));
        List<net.kyori.adventure.text.Component> l = new ArrayList<>();
        for (String s : lore) l.add(Util.item(s));
        meta.lore(l);
        it.setItemMeta(meta);
        return it;
    }

    private void render() {
        inv.clear();
        if (pl.getConfig().getBoolean("gui.filler", true)) {
            ItemStack f = simple(Material.GRAY_STAINED_GLASS_PANE, "&r ");
            for (int i = 3; i <= 8; i++) inv.setItem(i, f);
            for (int i = 45; i <= 53; i++) inv.setItem(i, f);
        }

        int max = pl.getConfig().getInt("max-members", 20);
        // slot 1 (index 0): clan name + tag
        inv.setItem(0, simple(Material.NAME_TAG, "&6" + clan.name + " &8[&e" + clan.tag + "&8]",
                "&7الاعضاء: &f" + clan.members.size() + "&7/&f" + max));
        // slot 2 (index 1): owner
        inv.setItem(1, head(clan.owner, "&eمالك الكلان", "&7الاسم: &f" + clan.ownerName()));
        // slot 3 (index 2): creation date
        inv.setItem(2, simple(Material.CLOCK, "&eتاريخ انشاء الكلان", "&f" + Util.date(clan.created)));

        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < order.size(); i++) {
            UUID id = order.get(start + i);
            Clan.Member m = clan.members.get(id);
            if (m == null) continue;
            boolean online = Bukkit.getPlayer(id) != null;
            String role = id.equals(clan.owner) ? " &8(&6مالك&8)" : "";
            inv.setItem(9 + i, head(id, "&e" + m.name() + role,
                    "&7الاسم: &f" + m.name(),
                    "&7تاريخ الانضمام: &f" + Util.date(m.joined()),
                    "&7الحالة: " + (online ? "&aمتصل" : "&cغير متصل")));
        }

        if (page > 0) {
            inv.setItem(45, simple(Material.ARROW, "&e" + Util.sc("back"), "&7" + (page) + "/" + pages()));
        }
        if (page < pages() - 1) {
            inv.setItem(53, simple(Material.ARROW, "&e" + Util.sc("next"), "&7" + (page + 2) + "/" + pages()));
        }
    }
}
