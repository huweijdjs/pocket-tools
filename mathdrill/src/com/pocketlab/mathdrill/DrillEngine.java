package com.pocketlab.mathdrill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** 行测资料分析速算题生成器。纯 Java，随机种子固定时题目固定。 */
public class DrillEngine {
    public static final String T_FRACTION = "百化分";
    public static final String T_DIVIDE = "截位直除";
    public static final String T_GROWTH = "增长率";
    public static final String T_BASE = "基期量";
    public static final String T_SHARE = "比重";
    public static final String[] TYPES = {T_FRACTION, T_DIVIDE, T_GROWTH, T_BASE, T_SHARE};

    public static class Question {
        public String type;
        public String prompt;
        public String[] options;
        public int answer;
        public String explanation;
    }

    public static List<Question> generateSet(long seed, int count) {
        Random rnd = new Random(seed);
        List<Question> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String type = TYPES[(i + rnd.nextInt(TYPES.length)) % TYPES.length];
            if (i < TYPES.length) type = TYPES[i];
            out.add(make(type, rnd));
        }
        return out;
    }

    public static Question make(String type, Random rnd) {
        if (T_FRACTION.equals(type)) return fraction(rnd);
        if (T_DIVIDE.equals(type)) return divide(rnd);
        if (T_GROWTH.equals(type)) return growth(rnd);
        if (T_BASE.equals(type)) return base(rnd);
        return share(rnd);
    }

    private static Question fraction(Random rnd) {
        int[] ns = {2, 3, 4, 5, 6, 7, 8, 9, 11, 12, 13, 14, 15, 16, 20, 25};
        int n = ns[rnd.nextInt(ns.length)];
        double val = 100.0 / n;
        String suffix = "%";
        String correct = fmt(val, 2) + suffix;
        List<String> opts = options(correct, val, 2, suffix, rnd);
        Question q = new Question();
        q.type = T_FRACTION;
        q.prompt = "1/" + n + " 约等于多少？";
        q.options = opts.toArray(new String[0]);
        q.answer = opts.indexOf(correct);
        q.explanation = "1/" + n + " = " + fmt(100.0 / n, 3) + "%，记住常用分数与百分数互换可提速。";
        return q;
    }

    private static Question divide(Random rnd) {
        int a = 1200 + rnd.nextInt(8600);
        int b = 21 + rnd.nextInt(78);
        double val = (double) a / b;
        String correct = fmt(val, 2);
        List<String> opts = options(correct, val, 2, "", rnd);
        Question q = new Question();
        q.type = T_DIVIDE;
        q.prompt = "下列哪个最接近 " + a + " ÷ " + b + " 的结果？";
        q.options = opts.toArray(new String[0]);
        q.answer = opts.indexOf(correct);
        q.explanation = a + " ÷ " + b + " ≈ " + fmt(val, 3) + "，选项差距小时可分母截三位直除。";
        return q;
    }

    private static Question growth(Random rnd) {
        int base = 200 + rnd.nextInt(700);
        double rate = 3 + rnd.nextInt(33);
        int current = (int) Math.round(base * (1 + rate / 100.0));
        double actual = (current - base) * 100.0 / base;
        String suffix = "%";
        String correct = fmt(actual, 1) + suffix;
        List<String> opts = options(correct, actual, 1, suffix, rnd);
        Question q = new Question();
        q.type = T_GROWTH;
        q.prompt = "基期量为 " + base + "，现期量为 " + current + "，增长率约为多少？";
        q.options = opts.toArray(new String[0]);
        q.answer = opts.indexOf(correct);
        q.explanation = "增长率 =（现期 - 基期）÷ 基期 =（" + current + " - " + base + "）÷ " + base + " ≈ " + fmt(actual, 2) + "%。";
        return q;
    }

    private static Question base(Random rnd) {
        int current = 400 + rnd.nextInt(1700);
        double rate = 4 + rnd.nextInt(27);
        double baseVal = current / (1 + rate / 100.0);
        String correct = fmt(baseVal, 1);
        List<String> opts = options(correct, baseVal, 1, "", rnd);
        Question q = new Question();
        q.type = T_BASE;
        q.prompt = "现期量为 " + current + "，同比增长 " + fmt(rate, 0) + "%，基期量约为多少？";
        q.options = opts.toArray(new String[0]);
        q.answer = opts.indexOf(correct);
        q.explanation = "基期量 = 现期量 ÷（1 + 增长率）= " + current + " ÷ " + fmt(1 + rate / 100.0, 2) + " ≈ " + fmt(baseVal, 2) + "。";
        return q;
    }

    private static Question share(Random rnd) {
        int whole = 800 + rnd.nextInt(2400);
        int part = 120 + rnd.nextInt(Math.max(100, whole - 200));
        double val = part * 100.0 / whole;
        String suffix = "%";
        String correct = fmt(val, 1) + suffix;
        List<String> opts = options(correct, val, 1, suffix, rnd);
        Question q = new Question();
        q.type = T_SHARE;
        q.prompt = "部分量为 " + part + "，整体量为 " + whole + "，比重约为多少？";
        q.options = opts.toArray(new String[0]);
        q.answer = opts.indexOf(correct);
        q.explanation = "比重 = 部分 ÷ 整体 = " + part + " ÷ " + whole + " ≈ " + fmt(val, 2) + "%。";
        return q;
    }

    /** 生成 4 个互不相同的选项（含正确答案），并打乱顺序。 */
    static List<String> options(String correct, double value, int decimals, String suffix, Random rnd) {
        List<String> opts = new ArrayList<>();
        opts.add(correct);
        double[] factors = {0.78, 0.88, 0.93, 1.07, 1.15, 1.28};
        int tries = 0;
        while (opts.size() < 4 && tries < 40) {
            tries++;
            double f = factors[rnd.nextInt(factors.length)];
            double alt = value * f;
            if (alt <= 0) alt = value + 1 + rnd.nextInt(5);
            String s = fmt(alt, decimals) + suffix;
            if (!opts.contains(s)) opts.add(s);
        }
        int bump = 1;
        while (opts.size() < 4) {
            String s = fmt(value + bump, decimals) + suffix;
            if (!opts.contains(s)) opts.add(s);
            bump++;
        }
        Collections.shuffle(opts, rnd);
        return opts;
    }

    public static String fmt(double v, int decimals) {
        return String.format(Locale.US, "%." + decimals + "f", v);
    }

    public static String timeText(int seconds) {
        if (seconds < 0) seconds = 0;
        return String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60);
    }
}
