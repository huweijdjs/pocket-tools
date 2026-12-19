import com.pocketlab.examcompass.CountdownCore;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class TestCountdownCore {
    static int pass = 0, fail = 0;
    static void check(boolean ok, String name) { if (ok) pass++; else { fail++; System.out.println("[FAIL] " + name); } }
    public static void main(String[] a) {
        CountdownCore.Item i1 = CountdownCore.parseItem("国考成绩", "2027-01-15", "09:00", "查分");
        check(i1 != null && i1.year == 2027 && i1.month == 1 && i1.day == 15 && i1.hour == 9 && i1.minute == 0, "parse with time");
        CountdownCore.Item i2 = CountdownCore.parseItem("面试", "2027-01-16", "", "");
        check(i2 != null && i2.hour == -1, "parse no time");
        check(CountdownCore.parseItem("", "2027-01-15", "", "") == null, "empty title rejected");
        check(CountdownCore.parseItem("x", "2027-02-30", "", "") == null, "invalid date rejected");
        check(CountdownCore.parseItem("x", "2027/01/15", "", "") == null, "bad date format rejected");
        check(CountdownCore.parseItem("x", "2027-01-15", "25:00", "") == null, "bad time rejected");
        check(CountdownCore.parseItem("x", "2027-01-15", "9:05", "") != null, "H:mm accepted");

        LocalDate today = LocalDate.of(2026, 12, 19);
        check(CountdownCore.daysBetween(today, i1) == 27, "days between");
        check(CountdownCore.label(0).equals("今天"), "label today");
        check(CountdownCore.label(1).equals("明天"), "label tomorrow");
        check(CountdownCore.label(2).equals("后天"), "label after tomorrow");
        check(CountdownCore.label(27).equals("27 天后"), "label future");
        check(CountdownCore.label(-1).equals("昨天"), "label yesterday");
        check(CountdownCore.label(-3).equals("已过 3 天"), "label past");

        CountdownCore.Item pa = CountdownCore.parseItem("A", "2026-12-18", "", "");
        CountdownCore.Item pb = CountdownCore.parseItem("B", "2027-01-01", "10:00", "");
        CountdownCore.Item pc = CountdownCore.parseItem("C", "2027-01-01", "09:00", "");
        List<CountdownCore.Item> list = new ArrayList<>();
        list.add(pb); list.add(pa); list.add(pc);
        CountdownCore.sort(list);
        check(list.get(0).title.equals("A") && list.get(1).title.equals("C") && list.get(2).title.equals("B"), "sort by date+time");
        List<CountdownCore.Item> up = CountdownCore.upcoming(list, today, 3);
        check(up.size() == 2 && up.get(0).title.equals("C") && up.get(1).title.equals("B"), "upcoming filters past and 3 cap");

        CountdownCore.Item weird = CountdownCore.parseItem("带\t制表\n标题", "2027-01-01", "", "备\n注");
        CountdownCore.Item dec = CountdownCore.Item.decode(weird.encode());
        check(dec != null && dec.title.indexOf('\t') < 0 && dec.note.indexOf('\n') < 0, "codec sanitizes");
        check(CountdownCore.split(CountdownCore.join(list)).size() == 3, "join/split");
        check(CountdownCore.Item.decode("bad\tline") == null, "bad decode null");
        System.out.println("TestCountdownCore: " + pass + "/" + (pass + fail) + (fail == 0 ? " PASS" : " FAIL"));
        if (fail > 0) System.exit(1);
    }
}