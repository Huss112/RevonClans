package com.revon.clans;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.regex.Pattern;

public final class ClanCommand implements TabExecutor {
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final Pattern TAG = Pattern.compile("[A-Za-z0-9]{2,5}");
    private static final List<String> SUBS = List.of("create", "invite", "accept", "deny", "kick", "leave", "disband", "info", "members", "help");

    private final RevonClans pl;
    private final ClanManager cm;

    public ClanCommand(RevonClans pl) {
        this.pl = pl;
        this.cm = pl.clans();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "papi" -> { papi(sender); return true; }
            case "reload" -> {
                if (!sender.hasPermission("revonclans.admin")) { pl.msg(sender, "&cYou do not have permission."); return true; }
                pl.reloadConfig();
                pl.msg(sender, "&aConfig reloaded.");
                return true;
            }
            case "help" -> { help(sender); return true; }
            default -> { }
        }
        if (!(sender instanceof Player p)) {
            pl.msg(sender, "&cThis command is for players only.");
            return true;
        }
        switch (sub) {
            case "create" -> create(p, args);
            case "invite" -> invite(p, args);
            case "accept" -> accept(p);
            case "deny" -> deny(p);
            case "kick" -> kick(p, args);
            case "leave" -> leave(p);
            case "disband" -> disband(p);
            case "info" -> info(p, args);
            case "members" -> members(p, args);
            default -> help(sender);
        }
        return true;
    }

    private void help(CommandSender s) {
        s.sendMessage(Util.comp("&6&m      &r &6" + Util.sc("RevonClans") + " &6&m      "));
        String[][] l = {
                {"/clan create <name> <tag>", "Create a clan"},
                {"/clan invite <player>", "Invite a player"},
                {"/clan accept | deny", "Accept or deny an invite"},
                {"/clan kick <player>", "Kick a member"},
                {"/clan leave", "Leave your clan"},
                {"/clan disband", "Delete your clan"},
                {"/clan info [clan]", "Clan information"},
                {"/clan members [clan]", "Open the members menu"},
        };
        for (String[] r : l) s.sendMessage(Util.comp("&e" + r[0] + " &8- &7" + r[1]));
        if (s.hasPermission("revonclans.papi")) s.sendMessage(Util.comp("&e/clan papi &8- &7PlaceholderAPI variables"));
    }

    private void broadcast(Clan c, String msg) {
        for (UUID id : c.members.keySet()) {
            Player o = Bukkit.getPlayer(id);
            if (o != null) pl.msg(o, msg);
        }
    }

    private Clan requireOwner(Player p) {
        Clan c = cm.ofPlayer(p.getUniqueId());
        if (c == null) { pl.msg(p, "&cYou are not in a clan."); return null; }
        if (!c.owner.equals(p.getUniqueId())) { pl.msg(p, "&cOnly the clan owner can do that."); return null; }
        return c;
    }

    private void create(Player p, String[] a) {
        if (a.length < 3) { pl.msg(p, "&cUsage: /clan create <name> <tag>"); return; }
        if (cm.ofPlayer(p.getUniqueId()) != null) { pl.msg(p, "&cYou are already in a clan."); return; }
        if (!NAME.matcher(a[1]).matches()) { pl.msg(p, "&cName must be 3-16 letters, numbers or underscores."); return; }
        if (!TAG.matcher(a[2]).matches()) { pl.msg(p, "&cTag must be 2-5 letters or numbers."); return; }
        if (cm.get(a[1]) != null || cm.tagTaken(a[2])) { pl.msg(p, "&cThat name or tag is already taken."); return; }
        Clan c = cm.create(a[1], a[2], p);
        pl.msg(p, "&aClan created: &6" + c.name + " &8[&e" + c.tag + "&8]");
    }

    private void invite(Player p, String[] a) {
        Clan c = requireOwner(p);
        if (c == null) return;
        if (a.length < 2) { pl.msg(p, "&cUsage: /clan invite <player>"); return; }
        Player t = Bukkit.getPlayerExact(a[1]);
        if (t == null) { pl.msg(p, "&cThat player is not online."); return; }
        if (t.equals(p)) { pl.msg(p, "&cYou cannot invite yourself."); return; }
        if (cm.ofPlayer(t.getUniqueId()) != null) { pl.msg(p, "&cThat player is already in a clan."); return; }
        if (c.members.size() >= pl.getConfig().getInt("max-members", 20)) { pl.msg(p, "&cYour clan is full."); return; }
        int secs = pl.getConfig().getInt("invite-expire-seconds", 60);
        cm.addInvite(t.getUniqueId(), new ClanManager.Invite(c.name, p.getUniqueId(), System.currentTimeMillis() + secs * 1000L));

        t.sendMessage(Util.comp(RevonClans.PREFIX + "&e" + p.getName() + " &7invited you to join the clan &6" + c.name + " &8[&e" + c.tag + "&8]"));
        Component accept = Component.text("[Accept]", NamedTextColor.GREEN)
                .clickEvent(ClickEvent.runCommand("/clan accept"))
                .hoverEvent(HoverEvent.showText(Component.text("Click to accept", NamedTextColor.GREEN)));
        Component deny = Component.text("[Deny]", NamedTextColor.RED)
                .clickEvent(ClickEvent.runCommand("/clan deny"))
                .hoverEvent(HoverEvent.showText(Component.text("Click to deny", NamedTextColor.RED)));
        t.sendMessage(Component.text("   ").append(accept).append(Component.text("   ")).append(deny));
        t.sendMessage(Util.comp("&7Or type &e/clan accept &7- the invite expires in &e" + secs + " &7seconds."));
        pl.msg(p, "&aInvite sent to &e" + t.getName());
    }

    private void accept(Player p) {
        if (cm.ofPlayer(p.getUniqueId()) != null) { pl.msg(p, "&cYou are already in a clan."); return; }
        ClanManager.Invite inv = cm.takeInvite(p.getUniqueId());
        if (inv == null) { pl.msg(p, "&cYou have no valid invite."); return; }
        Clan c = cm.get(inv.clan());
        if (c == null) { pl.msg(p, "&cThat clan no longer exists."); return; }
        if (c.members.size() >= pl.getConfig().getInt("max-members", 20)) { pl.msg(p, "&cYour clan is full."); return; }
        cm.addMember(c, p);
        broadcast(c, "&e" + p.getName() + " &ajoined the clan!");
    }

    private void deny(Player p) {
        ClanManager.Invite inv = cm.takeInvite(p.getUniqueId());
        if (inv == null) { pl.msg(p, "&cYou have no valid invite."); return; }
        pl.msg(p, "&7Invite denied.");
        Player inviter = Bukkit.getPlayer(inv.inviter());
        if (inviter != null) pl.msg(inviter, "&e" + p.getName() + " &cdenied your clan invite.");
    }

    private void kick(Player p, String[] a) {
        Clan c = requireOwner(p);
        if (c == null) return;
        if (a.length < 2) { pl.msg(p, "&cUsage: /clan kick <player>"); return; }
        UUID target = null;
        String tname = a[1];
        for (Map.Entry<UUID, Clan.Member> e : c.members.entrySet()) {
            if (e.getValue().name().equalsIgnoreCase(a[1])) { target = e.getKey(); tname = e.getValue().name(); break; }
        }
        if (target == null) { pl.msg(p, "&cThat player is not in your clan."); return; }
        if (target.equals(c.owner)) { pl.msg(p, "&cYou cannot kick yourself. Use /clan disband"); return; }
        cm.removeMember(c, target);
        Player t = Bukkit.getPlayer(target);
        if (t != null) pl.msg(t, "&cYou were kicked from the clan &6" + c.name);
        broadcast(c, "&e" + tname + " &cwas kicked from the clan.");
        pl.msg(p, "&aKicked &e" + tname);
    }

    private void leave(Player p) {
        Clan c = cm.ofPlayer(p.getUniqueId());
        if (c == null) { pl.msg(p, "&cYou are not in a clan."); return; }
        if (c.owner.equals(p.getUniqueId())) { pl.msg(p, "&cThe owner cannot leave. Use /clan disband"); return; }
        cm.removeMember(c, p.getUniqueId());
        pl.msg(p, "&aYou left the clan &6" + c.name);
        broadcast(c, "&e" + p.getName() + " &cleft the clan.");
    }

    private void disband(Player p) {
        Clan c = requireOwner(p);
        if (c == null) return;
        broadcast(c, "&cThe clan was disbanded: &6" + c.name);
        cm.disband(c);
    }

    private Clan target(Player p, String[] a) {
        Clan c = a.length > 1 ? cm.get(a[1]) : cm.ofPlayer(p.getUniqueId());
        if (c == null) pl.msg(p, a.length > 1 ? "&cClan not found." : "&cYou are not in a clan.");
        return c;
    }

    private void info(Player p, String[] a) {
        Clan c = target(p, a);
        if (c == null) return;
        p.sendMessage(Util.comp("&6&m      &r &6" + c.name + " &8[&e" + c.tag + "&8] &6&m      "));
        p.sendMessage(Util.comp("&7Owner: &f" + c.ownerName()));
        p.sendMessage(Util.comp("&7Created: &f" + Util.date(c.created)));
        Component line = Util.comp("&7Members: &e" + c.members.size() + "&7/&e" + pl.getConfig().getInt("max-members", 20) + " ")
                .append(Component.text("[View]", NamedTextColor.GREEN)
                        .clickEvent(ClickEvent.runCommand("/clan members " + c.name))
                        .hoverEvent(HoverEvent.showText(Component.text("Click to view members", NamedTextColor.GREEN))));
        p.sendMessage(line);
    }

    private void members(Player p, String[] a) {
        Clan c = target(p, a);
        if (c == null) return;
        new ClanGUI(pl, c, 0).open(p);
    }

    private void papi(CommandSender s) {
        if (!s.hasPermission("revonclans.papi")) { pl.msg(s, "&cThis command is for server operators only."); return; }
        String[][] v = {
                {"%revon_kills%", "Kills"},
                {"%revon_deaths%", "Deaths"},
                {"%revon_kdr%", "Kill/Death ratio"},
                {"%revon_streak%", "Kill streak"},
                {"%revon_clan%", "Clan name"},
                {"%revon_tag%", "Clan tag"},
                {"%revon_owner%", "Clan owner"},
                {"%revon_members%", "Clan member count"},
                {"%revon_role%", "Clan role"},
                {"%revon_has_clan%", "In a clan (true/false)"},
        };
        for (String[] r : v) {
            s.sendMessage(Util.comp("&6" + r[0]));
            s.sendMessage(Util.comp("&7" + r[1]));
        }
        s.sendMessage(Util.comp("&eTest command:"));
        s.sendMessage(Util.comp("&f/papi parse me %revon_kills%"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : SUBS) out.add(s);
            if (sender.hasPermission("revonclans.papi")) { out.add("papi"); out.add("reload"); }
        } else if (args.length == 2 && sender instanceof Player p) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "invite" -> { for (Player o : Bukkit.getOnlinePlayers()) out.add(o.getName()); }
                case "kick" -> {
                    Clan c = cm.ofPlayer(p.getUniqueId());
                    if (c != null) for (Clan.Member m : c.members.values()) out.add(m.name());
                }
                case "info", "members" -> { for (Clan c : cm.all()) out.add(c.name); }
                default -> { }
            }
        }
        String pre = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(pre));
        return out;
    }
}
