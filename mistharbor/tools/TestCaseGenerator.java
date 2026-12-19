import com.pocketlab.mistharbor.CaseGenerator;

import java.util.HashSet;
import java.util.Set;

public class TestCaseGenerator {
    static int pass = 0, fail = 0;
    static void check(boolean ok, String name) {
        if (ok) pass++;
        else { fail++; System.out.println("[FAIL] " + name); }
    }

    public static void main(String[] a) {
        for (int seed = 0; seed < 300; seed++) {
            CaseGenerator.CaseFile cf = CaseGenerator.generate(seed * 104729L + 7);
            if (cf.suspects.length != 5 || cf.clues.length != 3) { fail++; System.out.println("bad shape"); break; }
            if (cf.culpritIndex < 0 || cf.culpritIndex >= 5) { fail++; break; }
            CaseGenerator.Suspect culprit = cf.suspects[cf.culpritIndex];
            int colorMatches = 0, itemMatches = 0;
            Set<String> names = new HashSet<>();
            Set<String> places = new HashSet<>();
            for (CaseGenerator.Suspect s : cf.suspects) {
                names.add(s.name);
                places.add(s.claimedPlace);
                if (s.coatColor.equals(culprit.coatColor)) colorMatches++;
                if (s.item.equals(culprit.item)) itemMatches++;
                check(s.statement != null && s.statement.length() > 5, "statement");
                check(s.occupation != null && s.occupation.length() > 0, "occupation");
            }
            if (names.size() != 5 || places.size() != 5) { fail++; System.out.println("not unique names/places"); break; }
            if (colorMatches != 2) { fail++; System.out.println("color matches " + colorMatches); break; }
            if (itemMatches != 2) { fail++; System.out.println("item matches " + itemMatches); break; }
            // 颜色∩随身物 只能剩下真凶一人
            int both = 0;
            for (CaseGenerator.Suspect s : cf.suspects) {
                if (s.coatColor.equals(culprit.coatColor) && s.item.equals(culprit.item)) both++;
            }
            if (both != 1) { fail++; System.out.println("intersection " + both); break; }
            // 每条证据都能在嫌疑人属性里验证
            if (!cf.clues[0].text.contains(culprit.coatColor)) { fail++; System.out.println("clue0"); break; }
            if (!cf.clues[1].text.contains(culprit.item)) { fail++; System.out.println("clue1"); break; }
            if (!cf.clues[2].text.contains(culprit.claimedPlace)) { fail++; System.out.println("clue2"); break; }
            if (!culprit.statement.contains(culprit.claimedPlace)) { fail++; System.out.println("culprit statement"); break; }
            // 巡夜记录否定的地点只对应真凶声称的位置
            for (CaseGenerator.Suspect s : cf.suspects) {
                if (!s.culprit && cf.clues[2].text.contains("「" + s.claimedPlace + "」")) {
                    fail++; System.out.println("innocent alibi denied " + s.name); break;
                }
            }
            if (cf.truthText().indexOf(culprit.name) < 0) { fail++; System.out.println("truth no culprit"); break; }
            if (cf.truthText().indexOf(culprit.item) < 0 || cf.truthText().indexOf(culprit.coatColor) < 0) { fail++; System.out.println("truth missing clue"); break; }
            pass += 8;
        }
        CaseGenerator.CaseFile d1 = CaseGenerator.generate(20261219L);
        CaseGenerator.CaseFile d2 = CaseGenerator.generate(20261219L);
        check(d1.caseNo == d2.caseNo && d1.culpritIndex == d2.culpritIndex
                && d1.suspects[0].name.equals(d2.suspects[0].name), "deterministic seed");
        CaseGenerator.CaseFile d3 = CaseGenerator.generate(20261220L);
        check(d1.caseNo != d3.caseNo || d1.culpritIndex != d3.culpritIndex || !d1.title.equals(d3.title), "seed changes case");
        System.out.println("TestCaseGenerator: " + pass + "/" + (pass + fail) + (fail == 0 ? " PASS" : " FAIL"));
        if (fail > 0) System.exit(1);
    }
}