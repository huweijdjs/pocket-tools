import com.pocketlab.codecards.Card;
import com.pocketlab.codecards.CodeExtractor;

import java.util.ArrayList;
import java.util.List;

public class TestCodeExtractor {
    static int pass = 0, fail = 0;
    static final long NOW = 1_800_000_000_000L;

    static void check(boolean ok, String name) {
        if (ok) pass++;
        else {
            fail++;
            System.out.println("[FAIL] " + name);
        }
    }

    static String val(List<Card> list, String type) {
        for (Card c : list) if (c.type.equals(type)) return c.value;
        return null;
    }

    public static void main(String[] args) {
        List<Card> a = CodeExtractor.extract("com.tencent.mm", "微信", "【腾讯科技】验证码 482913，5分钟内有效", NOW);
        check("482913".equals(val(a, CodeExtractor.T_OTP)), "otp after keyword");

        List<Card> b = CodeExtractor.extract("x", "短信", "913572 是您的验证码，请勿泄露", NOW);
        check("913572".equals(val(b, CodeExtractor.T_OTP)), "otp before keyword");

        List<Card> c1 = CodeExtractor.extract("com.taobao", "菜鸟驿站", "您的取件码为 8-2-1045，请到驿站领取", NOW);
        check("8-2-1045".equals(val(c1, CodeExtractor.T_PICKUP)), "pickup code with dashes");

        List<Card> c2 = CodeExtractor.extract("x", "通知", "凭 7788 取件，营业时间到 21:00", NOW);
        check("7788".equals(val(c2, CodeExtractor.T_PICKUP)), "pickup 凭...取件");

        List<Card> d = CodeExtractor.extract("x", "快递", "您的快递单号：SF1234567890123 已发出", NOW);
        check("SF1234567890123".equals(val(d, CodeExtractor.T_TRACK)), "tracking number");

        List<Card> e = CodeExtractor.extract("x", "铁路12306", "您购买的 G1234 次列车 明天 08:30 出发", NOW);
        check("车次 G1234".equals(val(e, CodeExtractor.T_TRIP)), "train number");
        check(val(e, CodeExtractor.T_TIME) != null && val(e, CodeExtractor.T_TIME).contains("08:30"), "time extracted");

        List<Card> f = CodeExtractor.extract("x", "航旅", "航班号 MU5137 将于 12月20日 14:20 起飞", NOW);
        check("航班 MU5137".equals(val(f, CodeExtractor.T_TRIP)), "flight number");

        List<Card> g = CodeExtractor.extract("x", "支付宝", "你通过扫码付款 实付￥36.50 元", NOW);
        check("¥36.5".equals(val(g, CodeExtractor.T_AMOUNT)), "amount");

        List<Card> h = CodeExtractor.extract("x", "新闻", "今天天气不错，适合出门散步", NOW);
        check(h.isEmpty(), "no false positive on casual text");

        List<Card> i = CodeExtractor.extract("x", "短信", "您预约的面试时间为 12月22日 10:40，请准时参加", NOW);
        check(val(i, CodeExtractor.T_TIME) != null && val(i, CodeExtractor.T_TIME).contains("12月22日"), "appointment time");

        List<Card> m1 = CodeExtractor.merge(new ArrayList<Card>(), a, NOW, 50);
        check(m1.size() == 1, "merge keeps one");
        List<Card> a2 = CodeExtractor.extract("com.tencent.mm", "微信", "【腾讯科技】验证码 482913，5分钟内有效", NOW + 1000);
        List<Card> m2 = CodeExtractor.merge(m1, a2, NOW + 1000, 50);
        check(m2.size() == 1 && m2.get(0).createdAt == NOW + 1000, "merge dedupe latest");
        Card old = new Card("验证码", "111111", "x", "d", NOW - 30 * 24 * 3600_000L, NOW - 29 * 24 * 3600_000L);
        List<Card> m3 = CodeExtractor.merge(m1, new ArrayList<Card>(), NOW, 50);
        check(m3.size() == 1, "expired within 7d kept");
        List<Card> m4 = CodeExtractor.merge(java.util.Arrays.asList(old), new ArrayList<Card>(), NOW, 50);
        check(m4.isEmpty(), "expired older than 7d dropped");

        Card exp = new Card("验证码", "123456", "x", "d", NOW, NOW + 5 * 60_000L);
        check(!exp.expired(NOW) && exp.expired(NOW + 5 * 60_000L), "expiry boundary");
        check(CodeExtractor.leftText(exp, NOW).contains("分钟"), "left text minutes");
        check(CodeExtractor.leftText(exp, NOW + 6 * 60_000L).equals("已过期"), "left text expired");

        Card enc = new Card("取件码", "8-2-1045", "菜鸟", "有\t换行\n", NOW, NOW + 1000);
        Card dec = Card.decode(enc.encode());
        check(dec != null && dec.value.equals("8-2-1045") && dec.detail.indexOf('\t') < 0, "encode/decode");

        List<Card> big = new ArrayList<>();
        for (int k = 0; k < 10; k++) big.add(new Card("验证码", String.valueOf(100000 + k), "x", "d", NOW + k, NOW + 999999));
        List<Card> capped = CodeExtractor.merge(big, new ArrayList<Card>(), NOW, 5);
        check(capped.size() == 5 && capped.get(0).createdAt == NOW + 9, "merge cap and order");

        System.out.println("TestCodeExtractor: " + pass + "/" + (pass + fail) + (fail == 0 ? " PASS" : " FAIL"));
        if (fail > 0) System.exit(1);
    }
}