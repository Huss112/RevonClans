package com.revon.clans;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Members menu. The owner double-clicks a head to kick. */
public final class ClanGUI extends Menu {
    private static final int PER_PAGE = 36; // slots 9..44

    private final UUID viewer;
    private final List<UUID> order = new ArrayList<>();
    private int page;
    private UUID lastClicked;
    private long lastClickAt;

    public ClanGUI(RevonClans pl, Clan clan, UUID viewer, int page) {
        super(pl, clan);
        this.viewer = viewer;
        this.page = page;
        this.inv = Bukkit.createInventory(this, 54, Util.comp("&8" + Util.sc("members") + " &7- &6" + clan.name));
        render();
    }

    private int pages() { return Math.max(1, (order.size() + PER_PAGE - 1) / PER_PAGE); }

    private boolean canKick(UUID id) {
        return viewer.equals(clan.owner) && !id.equals(clan.owner);
    }

    @Override
    public void click(Player p, int slot, ClickType type) {
        boolean normal = type == ClickType.LEFT || type == ClickType.RIGHT;
        if (normal && slot == 45 && page > 0) {
            turn(p, -1);
        } else if (normal && slot == 53 && page < pages() - 1) {
            turn(p, 1);
        } else if (slot >= 9 && slot < 9 + PER_PAGE && (normal || type == ClickType.DOUBLE_CLICK)) {
            int index = page * PER_PAGE + slot - 9;
            if (index >= order.size()) return;
            UUID id = order.get(index);
            if (!canKick(id)) return;
            long now = System.currentTimeMillis();
            long window = pl.getConfig().getInt("gui.double-click-ms", 600);
            if (id.equals(lastClicked) && now - lastClickAt <= window) {
                lastClicked = null;
                p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1f);
                later(() -> {
                    if (pl.clans().get(clan.name) == clan && clan.members.containsKey(id)) {
                        ConfirmGUI.kick(pl, clan, id, page).open(p);
                    }
                });
            } else if (normal) {
                lastClicked = id;
                lastClickAt = now;
            }
        }
    }

    private void turn(Player p, int by) {
        page += by;
        lastClicked = null;
        render();
        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1f);
    }

    @Override
    public void refresh(Player p) {
        if (pl.clans().get(clan.name) != clan) p.closeInventory();
        else render();
    }

    private void render() {
        order.clear();
        order.addAll(clan.members.keySet());
        order.sort(Comparator.comparingLong(id -> clan.members.get(id).joined()));
        page = Math.max(0, Math.min(page, pages() - 1));

        inv.clear();
        if (pl.getConfig().getBoolean("gui.filler", true)) {
            ItemStack f = item(Material.GRAY_STAINED_GLASS_PANE, "&r ");
            for (int i = 3; i <= 8; i++) inv.setItem(i, f);
            for (int i = 45; i <= 53; i++) inv.setItem(i, f);
        }

        StatsManager st = pl.stats();
        int max = pl.getConfig().getInt("max-members", 20);
        inv.setItem(0, item(Material.NAME_TAG, "&6" + clan.name + " &8[&e" + clan.tag + "&8]",
                "&7Members: &f" + clan.members.size() + "&7/&f" + max,
                "&7Clan Kills: &a" + st.clanKills(clan),
                "&7Clan KDR: &b" + st.clanKdrText(clan)));
        inv.setItem(1, head(clan.owner, clan.ownerName(), "&eClan Owner", "&7Name: &f" + clan.ownerName()));
        inv.setItem(2, item(Material.CLOCK, "&eClan Creation Date", "&f" + Util.date(clan.created)));

        int start = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && start + i < order.size(); i++) {
            UUID id = order.get(start + i);
            Clan.Member m = clan.members.get(id);
            boolean online = Bukkit.getPlayer(id) != null;
            String role = id.equals(clan.owner) ? " &8(&6Owner&8)" : "";
            List<String> lore = new ArrayList<>(List.of(
                    "&7Name: &f" + m.name(),
                    "&7Joined: &f" + Util.date(m.joined()),
                    "&7Status: " + (online ? "&aOnline" : "&cOffline"),
                    "",
                    "&7Kills: &a" + st.kills(id),
                    "&7Deaths: &c" + st.deaths(id),
                    "&7KDR: &b" + st.kdrText(id)));
            if (canKick(id)) {
                lore.add("");
                lore.add("&cDouble-click to kick");
            }
            inv.setItem(9 + i, head(id, m.name(), "&e" + m.name() + role, lore.toArray(String[]::new)));
        }

        if (page > 0) {
            inv.setItem(45, item(Material.ARROW, "&e" + Util.sc("back"), "&7" + page + "/" + pages()));
        }
        if (page < pages() - 1) {
            inv.setItem(53, item(Material.ARROW, "&e" + Util.sc("next"), "&7" + (page + 2) + "/" + pages()));
        }
    }
}
