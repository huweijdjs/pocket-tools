package com.pocketlab.mathdrill;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends Activity {
    private static final int BG = Color.parseColor("#0C1512");
    private static final int PANEL = Color.parseColor("#13221D");
    private static final int TEXT = Color.parseColor("#EAF6F0");
    private static final int SUB = Color.parseColor("#8FA69C");
    private static final int ACCENT = Color.parseColor("#4FE0B8");
    private static final int WRONG = Color.parseColor("#FF6B6B");
    private static final int TOTAL_SECONDS = 300;
    private static final int QUESTION_COUNT = 10;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable ticker;

    private TextView headStat;
    private TextView timerView;
    private TextView progressView;
    private TextView promptView;
    private TextView explainView;
    private LinearLayout optionsBox;
    private Button nextBtn;
    private LinearLayout summaryBox;

    private List<DrillEngine.Question> questions;
    private int index = 0;
    private int correctCount = 0;
    private int remaining = TOTAL_SECONDS;
    private boolean answered = false;
    private boolean finished = false;
    private long startAt = 0L;
    private final Map<String, int[]> byType = new HashMap<>(); // [attempt, correct]

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = dp(16);
        root.setPadding(p, p, p, p);
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);
        applyInsets(scroll);

        TextView title = new TextView(this);
        title.setText("资料分析 5 分钟");
        title.setTextColor(TEXT);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("百化分 · 截位直除 · 增长率 · 基期量 · 比重。每组 10 题，限时 5 分钟，全部离线生成。");
        sub.setTextColor(SUB);
        sub.setTextSize(13);
        sub.setPadding(0, dp(4), 0, dp(10));
        root.addView(sub);

        headStat = new TextView(this);
        headStat.setTextColor(SUB);
        headStat.setTextSize(13);
        root.addView(headStat);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(round(PANEL, dp(14)));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = dp(10);
        root.addView(card, clp);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        progressView = new TextView(this);
        progressView.setTextColor(SUB);
        progressView.setTextSize(14);
        top.addView(progressView, new LinearLayout.LayoutParams(0, -2, 1f));
        timerView = new TextView(this);
        timerView.setTextColor(ACCENT);
        timerView.setTextSize(22);
        timerView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        top.addView(timerView);
        card.addView(top);

        promptView = new TextView(this);
        promptView.setTextColor(TEXT);
        promptView.setTextSize(19);
        promptView.setLineSpacing(dp(5), 1f);
        promptView.setPadding(0, dp(16), 0, dp(12));
        card.addView(promptView);

        optionsBox = new LinearLayout(this);
        optionsBox.setOrientation(LinearLayout.VERTICAL);
        card.addView(optionsBox);

        explainView = new TextView(this);
        explainView.setTextColor(SUB);
        explainView.setTextSize(13);
        explainView.setLineSpacing(dp(3), 1f);
        explainView.setPadding(0, dp(10), 0, 0);
        explainView.setVisibility(View.GONE);
        card.addView(explainView);

        nextBtn = new Button(this);
        nextBtn.setText("下一题");
        nextBtn.setTextColor(Color.parseColor("#06251C"));
        nextBtn.setTextSize(16);
        nextBtn.setAllCaps(false);
        nextBtn.setBackground(round(ACCENT, dp(10)));
        nextBtn.setVisibility(View.GONE);
        nextBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                nextOrFinish();
            }
        });
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, dp(46));
        nlp.topMargin = dp(12);
        card.addView(nextBtn, nlp);

        summaryBox = new LinearLayout(this);
        summaryBox.setOrientation(LinearLayout.VERTICAL);
        summaryBox.setVisibility(View.GONE);
        root.addView(summaryBox, new LinearLayout.LayoutParams(-1, -2));

        startSet();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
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
        g.setStroke(dp(2), stroke);
        return g;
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

    private void startSet() {
        handler.removeCallbacksAndMessages(null);
        questions = DrillEngine.generateSet(System.currentTimeMillis(), QUESTION_COUNT);
        index = 0;
        correctCount = 0;
        remaining = TOTAL_SECONDS;
        answered = false;
        finished = false;
        byType.clear();
        startAt = System.currentTimeMillis();
        summaryBox.setVisibility(View.GONE);
        summaryBox.removeAllViews();
        int best = getSharedPreferences("drill", MODE_PRIVATE).getInt("best", 0);
        headStat.setText("历史最佳：" + best + " / " + QUESTION_COUNT + "　·　本组 10 题 / 5 分钟");
        renderQuestion();
        startTimer();
    }

    private void startTimer() {
        if (ticker != null) handler.removeCallbacks(ticker);
        ticker = new Runnable() {
            @Override
            public void run() {
                if (finished) return;
                remaining--;
                timerView.setText(DrillEngine.timeText(remaining));
                if (remaining <= 60) timerView.setTextColor(WRONG);
                else timerView.setTextColor(ACCENT);
                if (remaining <= 0) {
                    finish("时间到");
                    return;
                }
                handler.postDelayed(this, 1000);
            }
        };
        handler.postDelayed(ticker, 1000);
    }

    private void renderQuestion() {
        answered = false;
        DrillEngine.Question q = questions.get(index);
        progressView.setText("第 " + (index + 1) + " / " + QUESTION_COUNT + " 题 · " + q.type);
        promptView.setText(q.prompt);
        explainView.setVisibility(View.GONE);
        nextBtn.setVisibility(View.GONE);
        optionsBox.removeAllViews();
        for (int i = 0; i < q.options.length; i++) {
            final int choice = i;
            Button b = new Button(this);
            b.setText((char) ('A' + i) + "　" + q.options[i]);
            b.setTextColor(TEXT);
            b.setTextSize(17);
            b.setAllCaps(false);
            b.setBackground(roundStroke(Color.parseColor("#1B3029"), dp(10), Color.parseColor("#2D4A40")));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    choose(choice);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(52));
            lp.bottomMargin = dp(8);
            optionsBox.addView(b, lp);
        }
        timerView.setText(DrillEngine.timeText(remaining));
        promptView.setAlpha(1f);
    }

    private void choose(int choice) {
        if (answered || finished) return;
        answered = true;
        DrillEngine.Question q = questions.get(index);
        int[] arr = byType.get(q.type);
        if (arr == null) {
            arr = new int[2];
            byType.put(q.type, arr);
        }
        arr[0]++;
        boolean ok = choice == q.answer;
        if (ok) {
            correctCount++;
            arr[1]++;
        }
        for (int i = 0; i < optionsBox.getChildCount(); i++) {
            Button b = (Button) optionsBox.getChildAt(i);
            b.setEnabled(false);
            b.setClickable(false);
            if (i == q.answer) {
                b.setBackground(roundStroke(Color.parseColor("#1C5A45"), dp(10), ACCENT));
                b.setTextColor(ACCENT);
            } else if (i == choice) {
                b.setBackground(roundStroke(Color.parseColor("#4A2226"), dp(10), WRONG));
                b.setTextColor(WRONG);
            } else {
                b.setAlpha(0.55f);
            }
        }
        explainView.setText((ok ? "✓ 答对了。" : "✗ 正确答案：" + (char) ('A' + q.answer) + " " + q.options[q.answer] + "。") + "\n" + q.explanation);
        explainView.setVisibility(View.VISIBLE);
        nextBtn.setText(index == QUESTION_COUNT - 1 ? "查看本组成绩" : "下一题");
        nextBtn.setVisibility(View.VISIBLE);
    }

    private void nextOrFinish() {
        if (!answered) return;
        if (index >= QUESTION_COUNT - 1) {
            finish("完成");
            return;
        }
        index++;
        renderQuestion();
    }

    private void finish(String reason) {
        if (finished) return;
        finished = true;
        handler.removeCallbacksAndMessages(null);
        int used = Math.min(TOTAL_SECONDS, (int) ((System.currentTimeMillis() - startAt) / 1000));
        int best = getSharedPreferences("drill", MODE_PRIVATE).getInt("best", 0);
        int sets = getSharedPreferences("drill", MODE_PRIVATE).getInt("sets", 0) + 1;
        if (correctCount > best) best = correctCount;
        getSharedPreferences("drill", MODE_PRIVATE).edit().putInt("best", best).putInt("sets", sets).apply();
        headStat.setText("历史最佳：" + best + " / " + QUESTION_COUNT + "　·　已练 " + sets + " 组");

        cardVisibility(false);
        summaryBox.setVisibility(View.VISIBLE);
        summaryBox.removeAllViews();

        TextView t = new TextView(this);
        t.setText(reason + "　得分 " + correctCount + " / " + QUESTION_COUNT);
        t.setTextColor(ACCENT);
        t.setTextSize(22);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        summaryBox.addView(t);

        TextView info = new TextView(this);
        int acc = QUESTION_COUNT == 0 ? 0 : Math.round(correctCount * 100f / QUESTION_COUNT);
        info.setText("正确率 " + acc + "%　·　用时 " + DrillEngine.timeText(used) + "　·　平均每题 "
                + (QUESTION_COUNT == 0 ? 0 : used / QUESTION_COUNT) + " 秒");
        info.setTextColor(SUB);
        info.setTextSize(13);
        info.setPadding(0, dp(4), 0, dp(10));
        summaryBox.addView(info);

        for (String type : DrillEngine.TYPES) {
            int[] a = byType.get(type);
            TextView row = new TextView(this);
            row.setTextSize(14);
            row.setPadding(dp(12), dp(9), dp(12), dp(9));
            row.setBackground(round(PANEL, dp(10)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(6);
            if (a == null) {
                row.setText(type + "　未出题");
                row.setTextColor(SUB);
            } else {
                row.setText(type + "　" + a[1] + " / " + a[0] + " 正确　" + Math.round(a[1] * 100f / a[0]) + "%");
                row.setTextColor(a[1] == a[0] ? ACCENT : TEXT);
            }
            summaryBox.addView(row, lp);
        }

        Button again = new Button(this);
        again.setText("再来一组");
        again.setTextColor(Color.parseColor("#06251C"));
        again.setTextSize(16);
        again.setAllCaps(false);
        again.setBackground(round(ACCENT, dp(10)));
        again.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                cardVisibility(true);
                startSet();
            }
        });
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, dp(48));
        alp.topMargin = dp(10);
        summaryBox.addView(again, alp);
    }

    private LinearLayout card() {
        return (LinearLayout) promptView.getParent();
    }

    private void cardVisibility(boolean visible) {
        card().setVisibility(visible ? View.VISIBLE : View.GONE);
    }
}
