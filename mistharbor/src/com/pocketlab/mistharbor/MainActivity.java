package com.pocketlab.mistharbor;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;

public class MainActivity extends Activity {
    private static final int BG = Color.parseColor("#0B1014");
    private static final int PANEL = Color.parseColor("#151C22");
    private static final int PANEL2 = Color.parseColor("#1E2730");
    private static final int TEXT = Color.parseColor("#E9E2D2");
    private static final int SUB = Color.parseColor("#8D948F");
    private static final int GOLD = Color.parseColor("#D7B36A");
    private static final int RED = Color.parseColor("#E06C5C");
    private static final int GREEN = Color.parseColor("#6FCF97");

    private ScrollView scroll;
    private LinearLayout content;
    private TextView caseMeta;
    private CaseGenerator.CaseFile cf;
    private final boolean[] revealed = new boolean[3];
    private int points = 3;
    private int accused = -1;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        root.setPadding(p, p, p, p);
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);
        applyInsets(scroll);

        TextView title = new TextView(this);
        title.setText("雾港旧案");
        title.setTextColor(GOLD);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("每天一宗小案子：5 名嫌疑人、3 条现场证据，任意 2 条即可锁定真凶。纯离线推理，不联网。");
        sub.setTextColor(SUB);
        sub.setTextSize(13);
        sub.setPadding(0, dp(4), 0, dp(10));
        root.addView(sub);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        Button daily = smallButton("今日案件", PANEL2, TEXT);
        daily.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                newCase(LocalDate.now().toString().hashCode());
                toast("已回到今日案件");
            }
        });
        top.addView(daily, new LinearLayout.LayoutParams(0, dp(42), 1f));
        View gap = new View(this);
        top.addView(gap, new LinearLayout.LayoutParams(dp(8), 1));
        Button random = smallButton("随机新案", GOLD, Color.parseColor("#1A1405"));
        random.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                newCase(System.currentTimeMillis());
            }
        });
        top.addView(random, new LinearLayout.LayoutParams(0, dp(42), 1f));
        root.addView(top);

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = dp(12);
        root.addView(content, clp);

        newCase(LocalDate.now().toString().hashCode());
    }

    private void newCase(long seed) {
        cf = CaseGenerator.generate(seed);
        revealed[0] = revealed[1] = revealed[2] = false;
        points = 3;
        accused = -1;
        render();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable round(int fill, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        return g;
    }

    private GradientDrawable roundStroke(int fill, int radius, int stroke) {
        GradientDrawable g = round(fill, radius);
        g.setStroke(dp(1), stroke);
        return g;
    }

    private Button smallButton(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(fg);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setBackground(round(bg, dp(10)));
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(8), 0, dp(8), 0);
        return b;
    }

    private void applyInsets(final View root) {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    v.setPadding(0, bars.top, 0, bars.bottom);
                    return insets;
                }
            });
        } else {
            getWindow().setStatusBarColor(BG);
            getWindow().setNavigationBarColor(BG);
        }
    }

    private LinearLayout card(int fill) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(13), dp(14), dp(13));
        box.setBackground(roundStroke(fill, dp(14), Color.parseColor("#2A343E")));
        return box;
    }

    private TextView tv(String text, int color, float size) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setLineSpacing(dp(3), 1f);
        return t;
    }

    private void render() {
        content.removeAllViews();

        // 案卷
        LinearLayout c0 = card(PANEL);
        TextView no = tv("案卷 #" + cf.caseNo, GOLD, 12);
        c0.addView(no);
        TextView tt = tv(cf.title, TEXT, 20);
        tt.setTypeface(Typeface.DEFAULT_BOLD);
        tt.setPadding(0, dp(4), 0, dp(6));
        c0.addView(tt);
        c0.addView(tv(cf.intro, SUB, 14));

        // 证据
        LinearLayout c1 = card(PANEL);
        LinearLayout evHead = new LinearLayout(this);
        evHead.setOrientation(LinearLayout.HORIZONTAL);
        evHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView evTitle = tv("现场调查", GOLD, 17);
        evTitle.setTypeface(Typeface.DEFAULT_BOLD);
        evHead.addView(evTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        evHead.addView(tv("调查点 " + points + " / 3", points > 0 ? GOLD : SUB, 13));
        c1.addView(evHead);
        TextView evHint = tv("至少查看 2 条证据后才能指认；任意 2 条都能锁定真凶。", SUB, 12);
        evHint.setPadding(0, dp(4), 0, dp(8));
        c1.addView(evHint);

        for (int i = 0; i < 3; i++) {
            final int idx = i;
            if (revealed[i]) {
                LinearLayout ev = new LinearLayout(this);
                ev.setOrientation(LinearLayout.VERTICAL);
                ev.setPadding(dp(10), dp(8), dp(10), dp(8));
                ev.setBackground(round(PANEL2, dp(10)));
                TextView t = tv("✓ " + cf.clues[i].title, GREEN, 14);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                ev.addView(t);
                ev.addView(tv(cf.clues[i].text, TEXT, 14));
                LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
                elp.bottomMargin = dp(8);
                c1.addView(ev, elp);
            } else {
                Button b = smallButton(points > 0 ? "调查：" + cf.clues[i].title + "（消耗 1 点）"
                        : "调查点已用完：" + cf.clues[i].title, PANEL2, points > 0 ? GOLD : SUB);
                b.setBackground(roundStroke(PANEL2, dp(10), Color.parseColor("#3A4652")));
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (points <= 0 || revealed[idx]) return;
                        points--;
                        revealed[idx] = true;
                        render();
                    }
                });
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, dp(44));
                blp.bottomMargin = dp(8);
                c1.addView(b, blp);
            }
        }
        content.addView(c0, lpBottom(10));
        content.addView(c1, lpBottom(10));

        // 嫌疑人
        LinearLayout c2 = card(PANEL);
        TextView sTitle = tv("五名来客", GOLD, 17);
        sTitle.setTypeface(Typeface.DEFAULT_BOLD);
        sTitle.setPadding(0, 0, 0, dp(4));
        c2.addView(sTitle);
        for (int i = 0; i < cf.suspects.length; i++) {
            final int si = i;
            CaseGenerator.Suspect s = cf.suspects[i];
            LinearLayout sb = new LinearLayout(this);
            sb.setOrientation(LinearLayout.VERTICAL);
            sb.setPadding(dp(11), dp(10), dp(11), dp(10));
            sb.setBackground(round(PANEL2, dp(10)));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
            slp.bottomMargin = dp(8);
            sb.setLayoutParams(slp);

            LinearLayout nameRow = new LinearLayout(this);
            nameRow.setOrientation(LinearLayout.HORIZONTAL);
            nameRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView nm = tv(s.name + "　" + s.occupation, TEXT, 17);
            nm.setTypeface(Typeface.DEFAULT_BOLD);
            nameRow.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
            if (accused < 0) {
                Button acc = smallButton("指认", GOLD, Color.parseColor("#1A1405"));
                acc.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        tryAccuse(si);
                    }
                });
                nameRow.addView(acc, new LinearLayout.LayoutParams(dp(64), dp(36)));
            } else if (accused == i) {
                TextView tag = tv(accused == cf.culpritIndex ? "真凶" : "被指认", accused == cf.culpritIndex ? GREEN : RED, 15);
                tag.setTypeface(Typeface.DEFAULT_BOLD);
                nameRow.addView(tag);
            }
            sb.addView(nameRow);

            TextView attr = tv("外套：" + s.coatColor + "　·　随身：" + s.item + "\n声称整晚在：" + s.claimedPlace, SUB, 13);
            attr.setPadding(0, dp(4), 0, dp(2));
            sb.addView(attr);
            sb.addView(tv(s.statement, TEXT, 14));
            c2.addView(sb);
        }
        content.addView(c2, lpBottom(10));

        // 结果
        if (accused >= 0) {
            boolean win = accused == cf.culpritIndex;
            LinearLayout c3 = card(PANEL);
            c3.setBackground(roundStroke(PANEL, dp(14), win ? GREEN : RED));
            TextView rt = tv(win ? "破案成功" : "抓错了人", win ? GREEN : RED, 21);
            rt.setTypeface(Typeface.DEFAULT_BOLD);
            c3.addView(rt);
            TextView truth = tv(cf.truthText(), TEXT, 14);
            truth.setPadding(0, dp(8), 0, dp(10));
            c3.addView(truth);
            Button share = smallButton("分享本局结果", GOLD, Color.parseColor("#1A1405"));
            share.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    shareResult();
                }
            });
            c3.addView(share, new LinearLayout.LayoutParams(-1, dp(44)));
            content.addView(c3, lpBottom(10));
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    scroll.fullScroll(View.FOCUS_DOWN);
                }
            });
        }

        TextView foot = tv("提示：「今日案件」按日期生成，同一天所有人看到同一案；「随机新案」随时换一宗。", SUB, 11);
        foot.setPadding(0, dp(4), 0, dp(16));
        content.addView(foot);
    }

    private LinearLayout.LayoutParams lpBottom(int margin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(margin);
        return lp;
    }

    private void tryAccuse(final int idx) {
        int count = 0;
        for (boolean b : revealed) if (b) count++;
        if (count < 2) {
            toast("至少查看 2 条现场证据后再指认");
            return;
        }
        final CaseGenerator.Suspect s = cf.suspects[idx];
        new AlertDialog.Builder(this)
                .setTitle("指认 " + s.name + "？")
                .setMessage("指认后本局结束，会公布真凶与推理依据。")
                .setPositiveButton("指认", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        accused = idx;
                        render();
                    }
                })
                .setNegativeButton("再想想", null)
                .show();
    }

    private void shareResult() {
        boolean win = accused == cf.culpritIndex;
        String text = "我在《雾港旧案》第 " + cf.caseNo + " 号案卷中"
                + (win ? "破案成功" : "抓错了人") + "！真凶是 " + cf.suspects[cf.culpritIndex].name
                + "。今日案件：" + cf.title;
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, text);
            startActivity(Intent.createChooser(i, "分享本局结果"));
        } catch (Exception e) {
            toast("没有可用的分享应用");
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
