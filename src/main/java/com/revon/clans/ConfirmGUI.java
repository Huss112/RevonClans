package com.revon.clans;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

/** Green = confirm, red = cancel. Used for kick and disband. */
public final class ConfirmGUI extends Menu {
    private final UUID target;     // null = disband
    private final int returnPage;  // -1 = opened by command, otherwise go back to the members menu
    private final long openedAt = System.currentTimeMillis();
    private boolean done;

    private ConfirmGUI(RevonClans pl, Clan clan, UUID target, int returnPage, String title) {
        super(pl, clan);
        this.target = target;
        this.returnPage = returnPage;
        this.inv = Bukkit.createInventory(this, 27, Util.comp(title));

        ItemStack yes = item(Material.LIME_STAINED_GLASS_PANE, "&a&l" + Util.sc("confirm"));
        ItemStack no = item(Material.RED_STAINED_GLASS_PANE, "&c&l" + Util.sc("cancel"));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                inv.setItem(row * 9 + col, yes);
                inv.setItem(row * 9 + col + 6, no);
            }
        }
    }

    public static ConfirmGUI kick(RevonClans pl, Clan clan, UUID target, int returnPage) {
        ConfirmGUI g = new ConfirmGUI(pl, clan, target, returnPage, "&8" + Util.sc("kick member?"));
        g.renderInfo();
        return g;
    }

    public static ConfirmGUI disband(RevonClans pl, Clan clan) {
        ConfirmGUI g = new ConfirmGUI(pl, clan, null, -1, "&8" + Util.sc("delete clan?"));
        g.renderInfo();
        return g;
    }

    private void renderInfo() {
        if (target == null) {
            inv.setItem(13, item(Material.TNT, "&cDelete &6" + clan.name,
                    "&7Members: &f" + clan.members.size(),
                    "&cThis cannot be undone!"));
            return;
        }
        String name = clan.members.get(target).name();
        StatsManager st = pl.stats();
        inv.setItem(13, head(target, name, "&eKick " + name + "?",
                "&7Kills: &a" + st.kills(target),
                "&7KDR: &b" + st.kdrText(target)));
    }

    @Override
    public void click(Player p, int slot, ClickType type) {
        // The short delay stops the tail of a double-click from confirming by accident.
        if (done || (type != ClickType.LEFT && type != ClickType.RIGHT)) return;
        if (System.currentTimeMillis() - openedAt < 300) return;
        int col = slot % 9;
        if (col > 2 && col < 6) return;
        done = true;
        boolean confirmed = col <= 2;
        p.playSound(p.getLocation(), confirmed ? Sound.ENTITY_EXPERIENCE_ORB_PICKUP : Sound.UI_BUTTON_CLICK, 0.6f, 1f);
        later(() -> {
            p.closeInventory();
            if (confirmed) {
                // Checked again: things may have changed while the menu was open.
                if (target == null) pl.disband(p, clan);
                else pl.kick(p, clan, target);
            }
            if (returnPage >= 0 && pl.clans().get(clan.name) == clan) {
                new ClanGUI(pl, clan, p.getUniqueId(), returnPage).open(p);
            }
        });
    }

    @Override
    public void refresh(Player p) {
        if (pl.clans().get(clan.name) != clan || (target != null && !clan.members.containsKey(target))) {
            p.closeInventory();
        } else {
            renderInfo();
        }
    }
}
