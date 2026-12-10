package com.revon.clans;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.UUID;

public final class RevonExpansion extends PlaceholderExpansion {
    private final RevonClans pl;

    public RevonExpansion(RevonClans pl) {
        this.pl = pl;
    }

    @Override public @NotNull String getIdentifier() { return "revon"; }
    @Override public @NotNull String getAuthor() { return "Revon"; }
    @Override public @NotNull String getVersion() { return pl.getPluginMeta().getVersion(); }
    @Override public boolean persist() { return true; }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";
        UUID id = player.getUniqueId();
        StatsManager st = pl.stats();
        String none = pl.getConfig().getString("placeholders.no-clan", "-");
        switch (params.toLowerCase(Locale.ROOT)) {
            case "kills": return String.valueOf(st.kills(id));
            case "deaths": return String.valueOf(st.deaths(id));
            case "kdr": return st.kdrText(id);
            case "streak": return String.valueOf(st.streak(id));
            default: break;
        }
        Clan c = pl.clans().ofPlayer(id);
        switch (params.toLowerCase(Locale.ROOT)) {
            case "clan": return c == null ? none : c.name;
            case "tag": return c == null ? none : c.tag;
            case "owner": return c == null ? none : c.ownerName();
            case "members": return c == null ? "0" : String.valueOf(c.members.size());
            case "role": return c == null ? none : (c.owner.equals(id) ? "Owner" : "Member");
            case "clan_kills": return c == null ? "0" : String.valueOf(st.clanKills(c));
            case "clan_kdr": return c == null ? "0.00" : st.clanKdrText(c);
            case "has_clan": return String.valueOf(c != null);
            default: return null;
        }
    }
}
