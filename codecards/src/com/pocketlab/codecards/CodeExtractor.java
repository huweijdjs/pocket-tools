package com.pocketlab.codecards;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 从通知文本中抽取验证码、取件码、快递、行程、时间、金额。纯 Java。 */
public class CodeExtractor {
    public static final String T_OTP = "验证码";
    public static final String T_PICKUP = "取件码";
    public static final String T_TRACK = "快递";
    public static final String T_TRIP = "行程";
    public static final String T_TIME = "时间";
    public static final String T_AMOUNT = "金额";

    private static final long MIN = 60_000L;
    private static final long HOUR = 60 * MIN;
    private static final long DAY = 24 * HOUR;

    private static final Pattern P_OTP_AFTER = Pattern.compile(
            "(?:验证码|校验码|动态码|安全码|确认码|OTP|code)\\s*(?:为|是|:|：)?\\s*([0-9]{4,8}|[A-Za-z0-9]{4,8})",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern P_OTP_BEFORE = Pattern.compile(
            "([0-9]{4,8})\\s*(?:是|为)?\\s*(?:您的|你的)?\\s*(?:验证码|校验码|动态码)");
    private static final Pattern P_PICKUP = Pattern.compile(
            "(?:取件码|取货码|提货码|取餐码|取票码|取书码|驿站码)\\s*(?:为|是|:|：)?\\s*([A-Za-z0-9-]{3,12})");
    private static final Pattern P_PICKUP2 = Pattern.compile(
            "凭\\s*(?:取件码\\s*)?([A-Za-z0-9-]{4,12})\\s*(?:取件|取货|取餐|取票)");
    private static final Pattern P_TRACK = Pattern.compile(
            "(?:快递单号|运单号|物流单号|包裹单号|单号)\\s*(?:为|是|:|：)?\\s*([A-Za-z0-9]{8,24})");
    private static final Pattern P_TRAIN = Pattern.compile(
            "(?:车次|列车|高铁)\\s*(?:为|是|:|：)?\\s*([GDCZTK]?\\d{1,4})\\s*次?");
    private static final Pattern P_TRAIN2 = Pattern.compile("([GDCZTK]\\d{1,4})\\s*次");
    private static final Pattern P_FLIGHT = Pattern.compile(
            "(?:航班号|航班)\\s*(?:为|是|:|：)?\\s*([A-Za-z]{2}\\d{3,4})");
    private static final Pattern P_FLIGHT2 = Pattern.compile("([A-Za-z]{2}\\d{3,4})\\s*航班");
    private static final Pattern P_TIME = Pattern.compile(
            "(今天|明天|后天|今晚|明晚|周[一二三四五六日天]|\\d{1,2}月\\d{1,2}[日号]|\\d{4}[-/年]\\d{1,2}[-/月]\\d{1,2}[日号]?)" +
                    "(?:\\s*(上午|下午|晚上|中午|凌晨)?\\s*(\\d{1,2}[:：]\\d{2}|\\d{1,2}点(?:半|\\d{1,2}分)?))?");
    private static final Pattern P_AMOUNT = Pattern.compile(
            "(?:实付|支付|付款|扣款|消费|金额|付款金额|订单金额)\\s*(?:为|是)?\\s*[:：]?\\s*(?:¥|￥|RMB|人民币)?\\s*(\\d+(?:\\.\\d{1,2})?)");
    private static final Pattern P_AMOUNT2 = Pattern.compile("(?:¥|￥)\\s*(\\d+(?:\\.\\d{1,2})?)");
    private static final Pattern P_TIME_HINT = Pattern.compile(
            "预约|挂号|面试|考试|开考|出发|登机|检票|领取|截止|时间|就诊|复诊|会议|开庭|取件");

    private static final String[] SYSTEM_PKGS = {"android", "com.android.systemui"};

    public static List<Card> extract(String pkg, String title, String text, long now) {
        LinkedHashMap<String, Card> found = new LinkedHashMap<>();
        String whole = ((title == null ? "" : title) + " " + (text == null ? "" : text)).trim();
        if (whole.length() == 0) return new ArrayList<>();
        String detail = collapse(whole);
        if (detail.length() > 90) detail = detail.substring(0, 90) + "…";
        String source = (pkg == null || pkg.length() == 0) ? "系统通知" : pkg;

        // 验证码
        String otp = firstGroup(P_OTP_AFTER, whole);
        if (otp == null) otp = firstGroup(P_OTP_BEFORE, whole);
        if (otp != null && validOtp(otp)) {
            add(found, new Card(T_OTP, otp, source, detail, now, now + 10 * MIN));
        }

        // 取件码
        String pick = firstGroup(P_PICKUP, whole);
        if (pick == null) pick = firstGroup(P_PICKUP2, whole);
        if (pick != null) {
            add(found, new Card(T_PICKUP, trimPunct(pick), source, detail, now, now + 3 * DAY));
        }

        // 快递单号
        String track = firstGroup(P_TRACK, whole);
        if (track != null && track.length() >= 8 && !track.equals(otp)) {
            add(found, new Card(T_TRACK, track, source, detail, now, now + 30 * DAY));
        }

        // 火车 / 航班
        String train = firstGroup(P_TRAIN, whole);
        if (train == null) train = firstGroup(P_TRAIN2, whole);
        if (train != null) {
            add(found, new Card(T_TRIP, "车次 " + train.toUpperCase(), source, detail, now, now + 7 * DAY));
        }
        String flight = firstGroup(P_FLIGHT, whole);
        if (flight == null) flight = firstGroup(P_FLIGHT2, whole);
        if (flight != null) {
            add(found, new Card(T_TRIP, "航班 " + flight.toUpperCase(), source, detail, now, now + 7 * DAY));
        }

        // 时间（只在有预约/考试/出行等语境时才收，避免把普通日期堆进来）
        if (P_TIME_HINT.matcher(whole).find()) {
            Matcher m = P_TIME.matcher(whole);
            if (m.find()) {
                String t = m.group(1);
                if (m.group(2) != null) t += " " + m.group(2);
                if (m.group(3) != null) t += " " + m.group(3).replace('：', ':');
                add(found, new Card(T_TIME, t, source, detail, now, now + 2 * DAY));
            }
        }

        // 金额
        String amount = firstGroup(P_AMOUNT, whole);
        if (amount == null) amount = firstGroup(P_AMOUNT2, whole);
        if (amount != null) {
            try {
                double v = Double.parseDouble(amount);
                if (v > 0 && v < 100000000d) {
                    add(found, new Card(T_AMOUNT, "¥" + trimZero(amount), source, detail, now, now + 7 * DAY));
                }
            } catch (Exception ignored) {
            }
        }

        return new ArrayList<>(found.values());
    }

    private static void add(Map<String, Card> map, Card c) {
        if (!map.containsKey(c.key())) map.put(c.key(), c);
    }

    private static String firstGroup(Pattern p, String s) {
        Matcher m = p.matcher(s);
        if (m.find()) return m.group(1);
        return null;
    }

    private static boolean validOtp(String s) {
        if (s == null) return false;
        if (s.length() < 4 || s.length() > 8) return false;
        boolean digit = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') digit = true;
            else if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'))) return false;
        }
        return digit;
    }

    private static String trimPunct(String s) {
        String t = s;
        while (t.endsWith("-")) t = t.substring(0, t.length() - 1);
        return t;
    }

    private static String trimZero(String s) {
        if (s.indexOf('.') < 0) return s;
        String t = s;
        while (t.endsWith("0")) t = t.substring(0, t.length() - 1);
        if (t.endsWith(".")) t = t.substring(0, t.length() - 1);
        return t;
    }

    public static String collapse(String s) {
        if (s == null) return "";
        return s.replaceAll("\\s+", " ").trim();
    }

    public static boolean isSystemNoise(String pkg) {
        if (pkg == null) return true;
        for (String p : SYSTEM_PKGS) if (p.equals(pkg)) return true;
        return false;
    }

    /** 合并新旧卡片：同类型同值去重保留较新一条，清掉过期超过 7 天的旧卡，按时间倒序，上限 max。 */
    public static List<Card> merge(List<Card> existing, List<Card> incoming, long now, int max) {
        LinkedHashMap<String, Card> map = new LinkedHashMap<>();
        if (existing != null) {
            for (Card c : existing) {
                if (c == null) continue;
                if (c.expiresAt > 0 && now - c.expiresAt > 7 * DAY && c.createdAt > 0) continue;
                Card old = map.get(c.key());
                if (old == null || c.createdAt > old.createdAt) map.put(c.key(), c);
            }
        }
        if (incoming != null) {
            for (Card c : incoming) {
                if (c == null) continue;
                Card old = map.get(c.key());
                if (old == null || c.createdAt >= old.createdAt) map.put(c.key(), c);
            }
        }
        List<Card> out = new ArrayList<>(map.values());
        Collections.sort(out, new Comparator<Card>() {
            @Override
            public int compare(Card a, Card b) {
                if (a.createdAt == b.createdAt) return 0;
                return a.createdAt > b.createdAt ? -1 : 1;
            }
        });
        if (out.size() > max) out = new ArrayList<>(out.subList(0, max));
        return out;
    }

    public static String leftText(Card c, long now) {
        if (c == null) return "";
        if (c.expired(now)) return "已过期";
        if (c.expiresAt <= 0) return "";
        long left = c.expiresAt - now;
        if (left >= DAY) return (left / DAY) + " 天后过期";
        if (left >= HOUR) return (left / HOUR) + " 小时后过期";
        long m = Math.max(1, left / MIN);
        return m + " 分钟内有效";
    }

    public static String timeText(long ts) {
        if (ts <= 0) return "";
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(ts);
        return String.format(java.util.Locale.CHINA, "%02d-%02d %02d:%02d",
                c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH),
                c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE));
    }
}
