package com.pocketlab.codecards;

import java.util.ArrayList;
import java.util.List;

/** 一条从通知里抽取出来的信息卡。纯 Java，可直接在电脑端单测。 */
public class Card {
    public String type = "";
    public String value = "";
    public String source = "";
    public String detail = "";
    public long createdAt = 0L;
    public long expiresAt = 0L;

    public Card() {
    }

    public Card(String type, String value, String source, String detail, long createdAt, long expiresAt) {
        this.type = type;
        this.value = value;
        this.source = source;
        this.detail = detail;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public String key() {
        return type + "\u0001" + value;
    }

    public boolean expired(long now) {
        return expiresAt > 0L && now >= expiresAt;
    }

    private static String clean(String s) {
        if (s == null) return "";
        return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim();
    }

    public String encode() {
        return clean(type) + "\t" + clean(value) + "\t" + clean(source) + "\t" + clean(detail)
                + "\t" + createdAt + "\t" + expiresAt;
    }

    public static Card decode(String line) {
        if (line == null) return null;
        String[] p = line.split("\t", -1);
        if (p.length < 6) return null;
        try {
            Card c = new Card();
            c.type = p[0];
            c.value = p[1];
            c.source = p[2];
            c.detail = p[3];
            c.createdAt = Long.parseLong(p[4]);
            c.expiresAt = Long.parseLong(p[5]);
            if (c.type.length() == 0 || c.value.length() == 0) return null;
            return c;
        } catch (Exception e) {
            return null;
        }
    }

    public static String join(List<Card> cards) {
        StringBuilder sb = new StringBuilder();
        for (Card c : cards) {
            if (c == null) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(c.encode());
        }
        return sb.toString();
    }

    public static List<Card> split(String text) {
        List<Card> out = new ArrayList<>();
        if (text == null || text.trim().length() == 0) return out;
        for (String line : text.split("\n")) {
            Card c = decode(line);
            if (c != null) out.add(c);
        }
        return out;
    }
}
