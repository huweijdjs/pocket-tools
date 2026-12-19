import com.pocketlab.onemeter.RepCounter;

public class TestRepCounter {
    static int pass = 0, fail = 0;
    static void check(boolean ok, String name) {
        if (ok) pass++;
        else { fail++; System.out.println("[FAIL] " + name); }
    }

    public static void main(String[] a) {
        RepCounter c = new RepCounter();
        long t = 0;
        // 静置 + 小噪声：不应计数
        for (int i = 0; i < 300; i++) {
            c.addSample(0.1f * (i % 3 - 1), 0.1f, 9.8f + 0.15f * (i % 2 == 0 ? 1 : -1), t);
            t += 20;
        }
        check(c.getCount() == 0, "noise does not count");

        // 一次明显的脉冲：9.8 -> 13.5 -> 9.8
        c.reset(); t = 0;
        for (int i = 0; i < 20; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        for (int i = 0; i < 10; i++) { c.addSample(0, 0, 13.5f, t); t += 20; }
        for (int i = 0; i < 30; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        check(c.getCount() == 1, "one pulse counts once, got " + c.getCount());

        // 5 次间隔足够的脉冲
        c.reset(); t = 0;
        for (int i = 0; i < 20; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        for (int r = 0; r < 5; r++) {
            for (int i = 0; i < 8; i++) { c.addSample(0, 0, 14.0f, t); t += 20; }
            for (int i = 0; i < 40; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        }
        check(c.getCount() == 5, "five spaced pulses, got " + c.getCount());

        // 快速抖动（间隔小于不应期）不重复计数
        c.reset(); t = 0;
        for (int i = 0; i < 10; i++) { c.addSample(0, 0, 9.8f, t); t += 10; }
        for (int r = 0; r < 4; r++) {
            c.addSample(0, 0, 15f, t); t += 30;
            c.addSample(0, 0, 9.8f, t); t += 30;
        }
        check(c.getCount() == 1, "refractory blocks bounce, got " + c.getCount());

        // 未超过阈值不计数
        c.reset(); t = 0;
        for (int i = 0; i < 10; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        for (int i = 0; i < 10; i++) { c.addSample(0, 0, 11.2f, t); t += 20; }
        for (int i = 0; i < 20; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        check(c.getCount() == 0, "below threshold no count");

        // 调高阈值后 11.2 不计数，调低后计数
        c.reset(); c.setThreshold(3.0f); t = 0;
        for (int i = 0; i < 10; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        for (int i = 0; i < 10; i++) { c.addSample(0, 0, 11.2f, t); t += 20; }
        for (int i = 0; i < 20; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        check(c.getCount() == 0, "high threshold rejects 11.2");
        c.reset(); c.setThreshold(1.0f); t = 0;
        for (int i = 0; i < 10; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        for (int i = 0; i < 10; i++) { c.addSample(0, 0, 11.2f, t); t += 20; }
        for (int i = 0; i < 20; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        check(c.getCount() == 1, "low threshold accepts 11.2");
        c.reset(); check(c.getCount() == 0, "reset zero");

        // 仅负向深谷不计数（必须先有正向峰值）
        c.reset(); t = 0;
        for (int i = 0; i < 10; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        for (int i = 0; i < 10; i++) { c.addSample(0, 0, 6.0f, t); t += 20; }
        for (int i = 0; i < 20; i++) { c.addSample(0, 0, 9.8f, t); t += 20; }
        check(c.getCount() == 0, "negative dip alone no count");

        System.out.println("TestRepCounter: " + pass + "/" + (pass + fail) + (fail == 0 ? " PASS" : " FAIL"));
        if (fail > 0) System.exit(1);
    }
}