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
                if (!sender.hasPermission("revonclans.admin")) { pl.msg(sender, "&cلا تملك صلاحية."); return true; }
                pl.reloadConfig();
                pl.msg(sender, "&aتم اعادة تحميل الاعدادات.");
                return true;
            }
            case "help" -> { help(sender); return true; }
            default -> { }
        }
        if (!(sender instanceof Player p)) {
            pl.msg(sender, "&cهذا الامر للاعبين فقط.");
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
                {"/clan create <الاسم> <التاغ>", "انشاء كلان"},
                {"/clan invite <لاعب>", "دعوة لاعب"},
                {"/clan accept | deny", "قبول او رفض الدعوة"},
                {"/clan kick <لاعب>", "طرد عضو"},
                {"/clan leave", "مغادرة الكلان"},
                {"/clan disband", "حذف الكلان"},
                {"/clan info [كلان]", "معلومات الكلان"},
                {"/clan members [كلان]", "قائمة الاعضاء"},
        };
        for (String[] r : l) s.sendMessage(Util.comp("&e" + r[0] + " &8- &7" + r[1]));
        if (s.hasPermission("revonclans.papi")) s.sendMessage(Util.comp("&e/clan papi &8- &7متغيرات PlaceholderAPI"));
    }

    private void broadcast(Clan c, String msg) {
        for (UUID id : c.members.keySet()) {
            Player o = Bukkit.getPlayer(id);
            if (o != null) pl.msg(o, msg);
        }
    }

    private Clan requireOwner(Player p) {
        Clan c = cm.ofPlayer(p.getUniqueId());
        if (c == null) { pl.msg(p, "&cانت لست في كلان."); return null; }
        if (!c.owner.equals(p.getUniqueId())) { pl.msg(p, "&cفقط مالك الكلان يستطيع فعل ذلك."); return null; }
        return c;
    }

    private void create(Player p, String[] a) {
        if (a.length < 3) { pl.msg(p, "&cالاستخدام: /clan create <الاسم> <التاغ>"); return; }
        if (cm.ofPlayer(p.getUniqueId()) != null) { pl.msg(p, "&cانت بالفعل في كلان."); return; }
        if (!NAME.matcher(a[1]).matches()) { pl.msg(p, "&cالاسم: من 3 الى 16 حرف انجليزي او ارقام."); return; }
        if (!TAG.matcher(a[2]).matches()) { pl.msg(p, "&cالتاغ: من 2 الى 5 احرف انجليزية او ارقام."); return; }
        if (cm.get(a[1]) != null || cm.tagTaken(a[2])) { pl.msg(p, "&cالاسم او التاغ مستخدم بالفعل."); return; }
        Clan c = cm.create(a[1], a[2], p);
        pl.msg(p, "&aتم انشاء الكلان &6" + c.name + " &8[&e" + c.tag + "&8]");
    }

    private void invite(Player p, String[] a) {
        Clan c = requireOwner(p);
        if (c == null) return;
        if (a.length < 2) { pl.msg(p, "&cالاستخدام: /clan invite <لاعب>"); return; }
        Player t = Bukkit.getPlayerExact(a[1]);
        if (t == null) { pl.msg(p, "&cاللاعب غير متصل."); return; }
        if (t.equals(p)) { pl.msg(p, "&cلا تستطيع دعوة نفسك."); return; }
        if (cm.ofPlayer(t.getUniqueId()) != null) { pl.msg(p, "&cاللاعب في كلان بالفعل."); return; }
        if (c.members.size() >= pl.getConfig().getInt("max-members", 20)) { pl.msg(p, "&cالكلان ممتلئ."); return; }
        int secs = pl.getConfig().getInt("invite-expire-seconds", 60);
        cm.addInvite(t.getUniqueId(), new ClanManager.Invite(c.name, p.getUniqueId(), System.currentTimeMillis() + secs * 1000L));

        t.sendMessage(Util.comp(RevonClans.PREFIX + "&e" + p.getName() + " &7دعاك للانضمام الى كلان &6" + c.name + " &8[&e" + c.tag + "&8]"));
        Component accept = Component.text("[قبول]", NamedTextColor.GREEN)
                .clickEvent(ClickEvent.runCommand("/clan accept"))
                .hoverEvent(HoverEvent.showText(Component.text("اضغط للقبول", NamedTextColor.GREEN)));
        Component deny = Component.text("[رفض]", NamedTextColor.RED)
                .clickEvent(ClickEvent.runCommand("/clan deny"))
                .hoverEvent(HoverEvent.showText(Component.text("اضغط للرفض", NamedTextColor.RED)));
        t.sendMessage(Component.text("   ").append(accept).append(Component.text("   ")).append(deny));
        t.sendMessage(Util.comp("&7او اكتب &e/clan accept &7- تنتهي الدعوة خلال &e" + secs + " &7ثانية."));
        pl.msg(p, "&aتم ارسال الدعوة الى &e" + t.getName());
    }

    private void accept(Player p) {
        if (cm.ofPlayer(p.getUniqueId()) != null) { pl.msg(p, "&cانت بالفعل في كلان."); return; }
        ClanManager.Invite inv = cm.takeInvite(p.getUniqueId());
        if (inv == null) { pl.msg(p, "&cلا توجد دعوة صالحة."); return; }
        Clan c = cm.get(inv.clan());
        if (c == null) { pl.msg(p, "&cالكلان لم يعد موجودا."); return; }
        if (c.members.size() >= pl.getConfig().getInt("max-members", 20)) { pl.msg(p, "&cالكلان ممتلئ."); return; }
        cm.addMember(c, p);
        broadcast(c, "&e" + p.getName() + " &aانضم الى الكلان!");
    }

    private void deny(Player p) {
        ClanManager.Invite inv = cm.takeInvite(p.getUniqueId());
        if (inv == null) { pl.msg(p, "&cلا توجد دعوة صالحة."); return; }
        pl.msg(p, "&7تم رفض الدعوة.");
        Player inviter = Bukkit.getPlayer(inv.inviter());
        if (inviter != null) pl.msg(inviter, "&e" + p.getName() + " &cرفض دعوة الكلان.");
    }

    private void kick(Player p, String[] a) {
        Clan c = requireOwner(p);
        if (c == null) return;
        if (a.length < 2) { pl.msg(p, "&cالاستخدام: /clan kick <لاعب>"); return; }
        UUID target = null;
        String tname = a[1];
        for (Map.Entry<UUID, Clan.Member> e : c.members.entrySet()) {
            if (e.getValue().name().equalsIgnoreCase(a[1])) { target = e.getKey(); tname = e.getValue().name(); break; }
        }
        if (target == null) { pl.msg(p, "&cهذا اللاعب ليس في كلانك."); return; }
        if (target.equals(c.owner)) { pl.msg(p, "&cلا تستطيع طرد نفسك. استخدم /clan disband"); return; }
        cm.removeMember(c, target);
        Player t = Bukkit.getPlayer(target);
        if (t != null) pl.msg(t, "&cتم طردك من الكلان &6" + c.name);
        broadcast(c, "&e" + tname + " &cتم طرده من الكلان.");
        pl.msg(p, "&aتم طرد &e" + tname);
    }

    private void leave(Player p) {
        Clan c = cm.ofPlayer(p.getUniqueId());
        if (c == null) { pl.msg(p, "&cانت لست في كلان."); return; }
        if (c.owner.equals(p.getUniqueId())) { pl.msg(p, "&cالمالك لا يستطيع المغادرة. استخدم /clan disband"); return; }
        cm.removeMember(c, p.getUniqueId());
        pl.msg(p, "&aغادرت الكلان &6" + c.name);
        broadcast(c, "&e" + p.getName() + " &cغادر الكلان.");
    }

    private void disband(Player p) {
        Clan c = requireOwner(p);
        if (c == null) return;
        broadcast(c, "&cتم حذف الكلان &6" + c.name);
        cm.disband(c);
    }

    private Clan target(Player p, String[] a) {
        Clan c = a.length > 1 ? cm.get(a[1]) : cm.ofPlayer(p.getUniqueId());
        if (c == null) pl.msg(p, a.length > 1 ? "&cالكلان غير موجود." : "&cانت لست في كلان.");
        return c;
    }

    private void info(Player p, String[] a) {
        Clan c = target(p, a);
        if (c == null) return;
        p.sendMessage(Util.comp("&6&m      &r &6" + c.name + " &8[&e" + c.tag + "&8] &6&m      "));
        p.sendMessage(Util.comp("&7المالك: &f" + c.ownerName()));
        p.sendMessage(Util.comp("&7تاريخ الانشاء: &f" + Util.date(c.created)));
        Component line = Util.comp("&7الاعضاء: &e" + c.members.size() + "&7/&e" + pl.getConfig().getInt("max-members", 20) + " ")
                .append(Component.text("[عرض]", NamedTextColor.GREEN)
                        .clickEvent(ClickEvent.runCommand("/clan members " + c.name))
                        .hoverEvent(HoverEvent.showText(Component.text("اضغط لعرض الاعضاء", NamedTextColor.GREEN))));
        p.sendMessage(line);
    }

    private void members(Player p, String[] a) {
        Clan c = target(p, a);
        if (c == null) return;
        new ClanGUI(pl, c, 0).open(p);
    }

    private void papi(CommandSender s) {
        if (!s.hasPermission("revonclans.papi")) { pl.msg(s, "&cهذا الامر للاونرز (OP) فقط."); return; }
        boolean has = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        s.sendMessage(Util.comp("&6&m      &r &6" + Util.sc("PlaceholderAPI") + " &6&m      "));
        s.sendMessage(Util.comp("&7الحالة: " + (has ? "&aمفعلة ومربوطة" : "&cغير مثبتة")));
        s.sendMessage(Util.comp("&e&lالمتغيرات:"));
        String[][] v = {
                {"%revon_kills%", "عدد القتلات"},
                {"%revon_deaths%", "عدد مرات الموت"},
                {"%revon_kdr%", "نسبة القتل (K/D)"},
                {"%revon_streak%", "القتلات المتتالية بدون موت"},
                {"%revon_clan%", "اسم الكلان"},
                {"%revon_tag%", "تاغ الكلان"},
                {"%revon_owner%", "مالك الكلان"},
                {"%revon_members%", "عدد اعضاء الكلان"},
                {"%revon_role%", "رتبة اللاعب (مالك/عضو)"},
                {"%revon_has_clan%", "true / false"},
        };
        for (String[] r : v) s.sendMessage(Util.comp("&6" + r[0] + " &8- &7" + r[1]));
        s.sendMessage(Util.comp("&e&lطريقة التثبيت:"));
        s.sendMessage(Util.comp("&71) &fثبت اضافة PlaceholderAPI وضعها في مجلد plugins."));
        s.sendMessage(Util.comp("&72) &fاعد تشغيل السيرفر - المتغيرات مدمجة وتتسجل تلقائيا (لا تحتاج /papi ecloud download)."));
        s.sendMessage(Util.comp("&73) &fجرب: &e/papi parse me %revon_kills%"));
        s.sendMessage(Util.comp("&74) &fاستخدمها في TAB او DeluxeMenus او اي سكوربورد يدعم PAPI."));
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
