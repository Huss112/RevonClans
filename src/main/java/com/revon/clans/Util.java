package com.revon.clans;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class Util {
    private static final String SRC = "abcdefghijklmnopqrstuvwxyz";
    private static final String DST = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm").withZone(ZoneId.systemDefault());

    private Util() {}

    /** Small caps font: only use on plain text (no & codes). */
    public static String sc(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            int idx = SRC.indexOf(Character.toLowerCase(ch));
            sb.append(idx >= 0 ? DST.charAt(idx) : ch);
        }
        return sb.toString();
    }

    public static Component comp(String legacy) {
        return LEGACY.deserialize(legacy);
    }

    public static Component item(String legacy) {
        return LEGACY.deserialize(legacy).decoration(TextDecoration.ITALIC, false);
    }

    public static String date(long millis) {
        return DATE.format(Instant.ofEpochMilli(millis));
    }
}
