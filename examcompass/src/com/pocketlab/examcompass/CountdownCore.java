package com.pocketlab.examcompass;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** 倒计时条目的解析、排序、剩余天数计算与序列化。纯 Java（java.time）。 */
public class CountdownCore {
    public static class Item {
        public String title = "";
        public String note = "";
        public int year;
        public int month; // 1-12
        public int day;   // 1-31
        public int hour = -1;   // -1 表示未填时间
        public int minute = 0;

        public LocalDate date() {
            return LocalDate.of(year, month, day);
        }

        public boolean hasTime() {
            return hour >= 0;
        }

        public String dateText() {
            String s = String.format(java.util.Locale.US, "%04d-%02d-%02d", year, month, day);
            if (hasTime()) s += String.format(java.util.Locale.US, " %02d:%02d", hour, minute);
            return s;
        }

        private static String clean(String s) {
            if (s == null) return "";
            return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim();
        }

        public String encode() {
            return clean(title) + "\t" + clean(note) + "\t" + year + "\t" + month + "\t" + day + "\t" + hour + "\t" + minute;
        }

        public static Item decode(String line) {
            if (line == null) return null;
            String[] p = line.split("\t", -1);
            if (p.length < 7) return null;
            try {
                Item it = new Item();
                it.title = p[0];
                it.note = p[1];
                it.year = Integer.parseInt(p[2]);
                it.month = Integer.parseInt(p[3]);
                it.day = Integer.parseInt(p[4]);
                it.hour = Integer.parseInt(p[5]);
                it.minute = Integer.parseInt(p[6]);
                if (it.title.length() == 0) return null;
                LocalDate.of(it.year, it.month, it.day); // 校验合法日期
                if (it.hour < -1 || it.hour > 23 || it.minute < 0 || it.minute > 59) return null;
                return it;
            } catch (Exception e) {
                return null;
            }
        }
    }

    public static Item parseItem(String title, String dateStr, String timeStr, String note) {
        if (title == null || title.trim().length() == 0) return null;
        LocalDate date;
        try {
            date = LocalDate.parse(dateStr.trim(), DateTimeFormatter.ofPattern("uuuu-M-d").withResolverStyle(ResolverStyle.STRICT));
        } catch (Exception e) {
            return null;
        }
        Item it = new Item();
        it.title = title.trim();
        it.note = note == null ? "" : note.trim();
        it.year = date.getYear();
        it.month = date.getMonthValue();
        it.day = date.getDayOfMonth();
        it.hour = -1;
        it.minute = 0;
        if (timeStr != null && timeStr.trim().length() > 0) {
            LocalTime t;
            try {
                t = LocalTime.parse(timeStr.trim(), DateTimeFormatter.ofPattern("H:mm").withResolverStyle(ResolverStyle.STRICT));
            } catch (Exception e) {
                return null;
            }
            it.hour = t.getHour();
            it.minute = t.getMinute();
        }
        return it;
    }

    public static long daysBetween(LocalDate today, Item item) {
        return item.date().toEpochDay() - today.toEpochDay();
    }

    public static String label(long days) {
        if (days == 0) return "今天";
        if (days == 1) return "明天";
        if (days == 2) return "后天";
        if (days > 0) return days + " 天后";
        if (days == -1) return "昨天";
        return "已过 " + (-days) + " 天";
    }

    public static void sort(List<Item> items) {
        Collections.sort(items, new Comparator<Item>() {
            @Override
            public int compare(Item a, Item b) {
                long ea = a.date().toEpochDay() * 1440L + (a.hasTime() ? a.hour * 60L + a.minute : 0);
                long eb = b.date().toEpochDay() * 1440L + (b.hasTime() ? b.hour * 60L + b.minute : 0);
                if (ea == eb) return a.title.compareTo(b.title);
                return ea < eb ? -1 : 1;
            }
        });
    }

    public static List<Item> upcoming(List<Item> items, LocalDate today, int n) {
        List<Item> out = new ArrayList<>();
        for (Item it : items) {
            if (daysBetween(today, it) >= 0) out.add(it);
        }
        sort(out);
        if (out.size() > n) return new ArrayList<>(out.subList(0, n));
        return out;
    }

    public static String join(List<Item> items) {
        StringBuilder sb = new StringBuilder();
        for (Item it : items) {
            if (it == null) continue;
            if (sb.length() > 0) sb.append('\n');
            sb.append(it.encode());
        }
        return sb.toString();
    }

    public static List<Item> split(String text) {
        List<Item> out = new ArrayList<>();
        if (text == null) return out;
        for (String line : text.split("\n")) {
            Item it = Item.decode(line);
            if (it != null) out.add(it);
        }
        sort(out);
        return out;
    }
}
