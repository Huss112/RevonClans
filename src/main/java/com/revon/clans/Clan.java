package com.revon.clans;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class Clan {
    public record Member(String name, long joined) {}

    public final String name;
    public final String tag;
    public final UUID owner;
    public final long created;
    public final Map<UUID, Member> members = new LinkedHashMap<>();

    public Clan(String name, String tag, UUID owner, long created) {
        this.name = name;
        this.tag = tag;
        this.owner = owner;
        this.created = created;
    }

    public String ownerName() {
        Member m = members.get(owner);
        return m == null ? "?" : m.name();
    }
}
