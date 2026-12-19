package com.pocketlab.mistharbor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** 雾港旧案的离线案件生成器：5 名嫌疑人、3 条现场证据，任意 2 条即可锁定真凶。纯 Java。 */
public class CaseGenerator {
    public static class Suspect {
        public String name;
        public String occupation;
        public String coatColor;
        public String item;
        public String claimedPlace;
        public String statement;
        public boolean culprit;
    }

    public static class Clue {
        public String title;
        public String text;
        public Clue(String title, String text) {
            this.title = title;
            this.text = text;
        }
    }

    public static class CaseFile {
        public int caseNo;
        public String title;
        public String intro;
        public String victim;
        public String place;
        public String crime;
        public Suspect[] suspects = new Suspect[5];
        public Clue[] clues = new Clue[3];
        public int culpritIndex;
        public String motive;

        public String truthText() {
            Suspect s = suspects[culpritIndex];
            return "真凶是【" + s.name + "】（" + s.occupation + "）。\n\n"
                    + "ta 声称整晚都在「" + s.claimedPlace + "」，但巡夜记录写明那里 21:00 后大门上锁、无人进出；"
                    + "窗台的「" + s.coatColor + "」纤维与 ta 的外套同色，后门遗落的「" + s.item + "」也正是 ta 随身携带的物件。\n\n"
                    + "动机：" + motive;
        }
    }

    private static final String[] NAMES = {
            "沈砚秋", "顾南舟", "林晚照", "陆青梧", "白露生",
            "唐望舒", "苏折枝", "温既白", "程听澜", "许观潮"
    };
    private static final String[] JOBS = {
            "钟表匠", "灯塔看守", "报社校对", "码头账房", "花店老板", "夜班护士", "旧书商"
    };
    private static final String[] COLORS = {"墨黑", "灰蓝", "暗红", "米白", "松绿"};
    private static final String[] ITEMS = {"黄铜怀表", "银色口琴", "檀木烟斗", "蓝线手套", "旧铜钥匙", "牛皮笔记本"};
    private static final String[] PLACES = {"旧码头", "钟楼", "雾港酒馆", "灯塔", "花房"};
    private static final String[] SCENES = {"潮汐仓库", "旧海关大厅", "灯塔底层", "钟楼档案室"};
    private static final String[] VICTIMS = {"老海关员 闻鹤年", "船行会计 邵明远", "灯塔技师 祁伯年", "旧书店主 祝衡"};
    private static final String[] CRIMES = {"潮汐怀表失窃案", "半张海图失窃案", "遗嘱被调包案", "码头账簿失窃案", "钟楼密钥失窃案"};
    private static final String[] MOTIVES = {
            "欠下赌债，想用失物抵账。",
            "想掩盖私卖船票的旧记录。",
            "为了夺回被死者扣下的继承凭据。",
            "受雇于人，只要把东西带出雾港。",
            "多年前的一桩旧案被死者抓住了把柄。"
    };

    public static CaseFile generate(long seed) {
        Random rnd = new Random(seed);
        CaseFile cf = new CaseFile();
        cf.caseNo = 1000 + rnd.nextInt(9000);
        cf.place = SCENES[rnd.nextInt(SCENES.length)];
        cf.victim = VICTIMS[rnd.nextInt(VICTIMS.length)];
        cf.crime = CRIMES[rnd.nextInt(CRIMES.length)];
        cf.motive = MOTIVES[rnd.nextInt(MOTIVES.length)];
        cf.title = "第 " + cf.caseNo + " 号案卷 · " + cf.place + "的" + cf.crime;
        cf.intro = "今晚 21:40，" + cf.place + "传出响动。巡夜人推门时，" + cf.victim
                + "已倒在窗边，" + cf.crime.replace("案", "") + "的失物不见踪影。五名来客都声称整晚没有离开自己待的地方。";

        int culprit = rnd.nextInt(5);
        cf.culpritIndex = culprit;
        List<Integer> other = new ArrayList<>();
        for (int i = 0; i < 5; i++) if (i != culprit) other.add(i);
        Collections.shuffle(other, rnd);
        int colorMate = other.get(0);
        int itemMate = other.get(1);

        // 外套颜色：真凶与 colorMate 同色，其余人各用一种不同颜色
        String[] colorPool = COLORS.clone();
        List<String> shuffledColors = new ArrayList<>();
        for (String s : colorPool) shuffledColors.add(s);
        Collections.shuffle(shuffledColors, rnd);
        String culpritColor = shuffledColors.get(0);
        String[] assignedColors = new String[5];
        assignedColors[culprit] = culpritColor;
        assignedColors[colorMate] = culpritColor;
        int ci = 1;
        for (int i = 0; i < 5; i++) {
            if (i == culprit || i == colorMate) continue;
            assignedColors[i] = shuffledColors.get(ci++);
        }

        // 随身物：真凶与 itemMate 相同，其余人各不同
        List<String> shuffledItems = new ArrayList<>();
        for (String s : ITEMS) shuffledItems.add(s);
        Collections.shuffle(shuffledItems, rnd);
        String culpritItem = shuffledItems.get(0);
        String[] assignedItems = new String[5];
        assignedItems[culprit] = culpritItem;
        assignedItems[itemMate] = culpritItem;
        int ii = 1;
        for (int i = 0; i < 5; i++) {
            if (i == culprit || i == itemMate) continue;
            assignedItems[i] = shuffledItems.get(ii++);
        }

        // 五个人各自声称待在不同的地点
        List<String> places = new ArrayList<>();
        for (String s : PLACES) places.add(s);
        Collections.shuffle(places, rnd);
        String[] claimed = places.toArray(new String[0]);

        // 名字 / 职业
        List<String> names = new ArrayList<>();
        for (String s : NAMES) names.add(s);
        Collections.shuffle(names, rnd);
        List<String> jobs = new ArrayList<>();
        for (String s : JOBS) jobs.add(s);
        Collections.shuffle(jobs, rnd);

        for (int i = 0; i < 5; i++) {
            Suspect s = new Suspect();
            s.name = names.get(i);
            s.occupation = jobs.get(i);
            s.coatColor = assignedColors[i];
            s.item = assignedItems[i];
            s.claimedPlace = claimed[i];
            s.culprit = (i == culprit);
            if (s.culprit) {
                s.statement = "「我整晚都在" + s.claimedPlace + "，一步也没离开过。」";
            } else {
                s.statement = "「我在" + s.claimedPlace + "待到散场，相熟的伙计可以作证。」";
            }
            cf.suspects[i] = s;
        }

        cf.clues[0] = new Clue("窗台纤维",
                "窗台上挂着一缕「" + culpritColor + "」色羊毛纤维，像是有人翻窗时勾下来的。");
        cf.clues[1] = new Clue("后门遗落物",
                "后门台阶上掉着一件「" + culpritItem + "」，边缘有新鲜的划痕。");
        cf.clues[2] = new Clue("巡夜记录",
                "巡夜人的登记簿写着：「" + claimed[culprit] + "」当晚 21:00 起大门上锁，钥匙只有巡夜人保管，无人进出。");

        return cf;
    }
}
