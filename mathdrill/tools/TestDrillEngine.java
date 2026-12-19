import com.pocketlab.mathdrill.DrillEngine;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class TestDrillEngine {
    static int pass = 0, fail = 0;

    static void check(boolean ok, String name) {
        if (ok) pass++;
        else {
            fail++;
            System.out.println("[FAIL] " + name);
        }
    }

    public static void main(String[] args) {
        List<DrillEngine.Question> set = DrillEngine.generateSet(20261219L, 10);
        check(set.size() == 10, "count 10");
        Set<String> types = new HashSet<>();
        for (DrillEngine.Question q : set) {
            types.add(q.type);
            check(q.options != null && q.options.length == 4, "4 options");
            Set<String> uniq = new HashSet<>();
            for (String o : q.options) uniq.add(o);
            check(uniq.size() == 4, "options unique: " + q.prompt);
            check(q.answer >= 0 && q.answer < 4, "answer index");
            check(q.explanation != null && q.explanation.length() > 4, "explanation");
            check(q.prompt != null && q.prompt.length() > 4, "prompt");
            // 再独立验证一次答案确实在选项里
            check(q.options[q.answer].length() > 0, "answer nonempty");
        }
        check(types.size() == 5, "all 5 types appear");

        List<DrillEngine.Question> same1 = DrillEngine.generateSet(42L, 8);
        List<DrillEngine.Question> same2 = DrillEngine.generateSet(42L, 8);
        boolean identical = true;
        for (int i = 0; i < 8; i++) {
            if (!same1.get(i).prompt.equals(same2.get(i).prompt) || same1.get(i).answer != same2.get(i).answer) identical = false;
        }
        check(identical, "deterministic seed");

        List<DrillEngine.Question> diff = DrillEngine.generateSet(43L, 8);
        boolean changed = false;
        for (int i = 0; i < 8; i++) if (!diff.get(i).prompt.equals(same1.get(i).prompt)) changed = true;
        check(changed, "different seed changes questions");

        for (int s = 0; s < 200; s++) {
            DrillEngine.Question q = DrillEngine.make(DrillEngine.TYPES[s % 5], new Random(s * 7919L + 13));
            Set<String> uniq = new HashSet<>();
            for (String o : q.options) uniq.add(o);
            if (uniq.size() != 4 || q.answer < 0 || q.answer > 3) {
                fail++;
                System.out.println("[FAIL] stress " + s + " " + q.prompt + " " + uniq.size());
                break;
            }
            pass++;
        }
        check("01:05".equals(DrillEngine.timeText(65)) && "00:00".equals(DrillEngine.timeText(-3)), "time text");
        check(DrillEngine.fmt(12.345, 2).equals("12.35"), "fmt");

        System.out.println("TestDrillEngine: " + pass + "/" + (pass + fail) + (fail == 0 ? " PASS" : " FAIL"));
        if (fail > 0) System.exit(1);
    }
}