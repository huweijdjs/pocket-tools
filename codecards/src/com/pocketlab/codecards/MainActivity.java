package com.pocketlab.codecards;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int BG = Color.parseColor("#11151C");
    private static final int PANEL = Color.parseColor("#1A202B");
    private static final int TEXT = Color.parseColor("#EEF2F7");
    private static final int SUB = Color.parseColor("#98A3B3");
    private static final int ACCENT = Color.parseColor("#F7C948");
    private static final int GREEN = Color.parseColor("#4FE0B8");

    private ScrollView scroll;
    private LinearLayout listBox;
    private TextView statusView;
    private TextView countView;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);
        applyInsets(scroll);

        TextView title = new TextView(this);
        title.setText("码卡包");
        title.setTextColor(TEXT);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("从通知里自动收起验证码、取件码、快递单号、车次航班、预约时间和金额。全部只存本机。");
        sub.setTextColor(SUB);
        sub.setTextSize(13);
        sub.setPadding(0, dp(4), 0, dp(12));
        root.addView(sub);

        statusView = new TextView(this);
        statusView.setTextSize(14);
        statusView.setPadding(dp(12), dp(10), dp(12), dp(10));
        statusView.setBackground(round(PANEL, dp(10), 0));
        root.addView(statusView);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setPadding(0, dp(10), 0, 0);
        Button open = button("开启通知使用权", ACCENT, Color.parseColor("#1A1400"));
        open.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                } catch (Exception e) {
                    try {
                        startActivity(new Intent(Settings.ACTION_SETTINGS));
                    } catch (Exception ignored) {
                    }
                }
            }
        });
        row1.addView(open, weight());
        root.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, dp(8), 0, 0);
        Button refresh = button("刷新", PANEL, TEXT);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                render();
            }
        });
        row2.addView(refresh, weight());
        View gap = new View(this);
        row2.addView(gap, new LinearLayout.LayoutParams(dp(8), 1));
        Button clearExpired = button("清理过期", PANEL, TEXT);
        clearExpired.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                clearExpired();
            }
        });
        row2.addView(clearExpired, weight());
        View gap2 = new View(this);
        row2.addView(gap2, new LinearLayout.LayoutParams(dp(8), 1));
        Button clearAll = button("全部清空", PANEL, TEXT);
        clearAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmClearAll();
            }
        });
        row2.addView(clearAll, weight());
        root.addView(row2);

        countView = new TextView(this);
        countView.setTextColor(SUB);
        countView.setTextSize(12);
        countView.setPadding(0, dp(12), 0, dp(6));
        root.addView(countView);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(listBox, new LinearLayout.LayoutParams(-1, -2));
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private LinearLayout.LayoutParams weight() {
        return new LinearLayout.LayoutParams(0, dp(42), 1f);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable round(int fill, int radius, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(radius);
        if (strokeColor != 0) g.setStroke(dp(1), strokeColor);
        return g;
    }

    private Button button(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(fg);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setBackground(round(bg, dp(10), 0));
        b.setPadding(dp(8), 0, dp(8), 0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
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

    private boolean connected() {
        try {
            String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
            return flat != null && flat.contains(getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    private List<Card> load() {
        return Card.split(getSharedPreferences(CardListenerService.PREF, MODE_PRIVATE)
                .getString(CardListenerService.KEY_CARDS, ""));
    }

    private void save(List<Card> cards) {
        getSharedPreferences(CardListenerService.PREF, MODE_PRIVATE).edit()
                .putString(CardListenerService.KEY_CARDS, Card.join(cards)).apply();
    }

    private void render() {
        boolean on = connected();
        statusView.setText(on ? "通知使用权：已开启。新通知会自动抽取成卡片。" : "通知使用权：未开启。点下面按钮去系统设置里授权。");
        statusView.setTextColor(on ? GREEN : ACCENT);
        List<Card> cards = load();
        long now = System.currentTimeMillis();
        int active = 0;
        for (Card c : cards) if (!c.expired(now)) active++;
        countView.setText("共 " + cards.size() + " 张卡片，其中有效 " + active + " 张（点击复制，长按删除）");
        listBox.removeAllViews();
        if (cards.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("还没有卡片。\n\n开启通知使用权后，收到含验证码、取件码、快递单号、车次/航班、预约时间或金额的通知，会自动出现在这里。");
            empty.setTextColor(SUB);
            empty.setTextSize(14);
            empty.setLineSpacing(dp(4), 1f);
            empty.setPadding(dp(4), dp(20), dp(4), dp(20));
            listBox.addView(empty);
            return;
        }
        for (final Card c : cards) {
            listBox.addView(cardView(c, now));
        }
    }

    private View cardView(final Card c, long now) {
        boolean exp = c.expired(now);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackground(round(PANEL, dp(10), exp ? 0 : Color.parseColor("#2B3545")));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(8);
        box.setLayoutParams(lp);
        if (exp) box.setAlpha(0.55f);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView tag = new TextView(this);
        tag.setText(c.type);
        tag.setTextSize(11);
        tag.setTextColor(Color.parseColor("#1A1400"));
        tag.setBackground(round(ACCENT, dp(4), 0));
        tag.setPadding(dp(6), dp(2), dp(6), dp(2));
        top.addView(tag);
        TextView when = new TextView(this);
        when.setText("  " + c.source + " · " + CodeExtractor.timeText(c.createdAt));
        when.setTextColor(SUB);
        when.setTextSize(11);
        when.setSingleLine(true);
        top.addView(when, new LinearLayout.LayoutParams(0, -2, 1f));
        box.addView(top);

        TextView value = new TextView(this);
        value.setText(c.value);
        value.setTextColor(exp ? SUB : TEXT);
        value.setTextSize(c.value.length() > 12 ? 20 : 28);
        value.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        value.setPadding(0, dp(4), 0, dp(2));
        value.setTextIsSelectable(true);
        box.addView(value);

        String left = CodeExtractor.leftText(c, now);
        TextView detail = new TextView(this);
        detail.setText((left.length() > 0 ? left + " · " : "") + c.detail);
        detail.setTextColor(SUB);
        detail.setTextSize(12);
        detail.setMaxLines(2);
        box.addView(detail);

        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy(c.value, c.type + " 已复制");
            }
        });
        box.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                confirmDelete(c);
                return true;
            }
        });
        return box;
    }

    private void copy(String text, String toast) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("码卡包", text));
            Toast.makeText(this, toast, Toast.LENGTH_SHORT).show();
        } catch (Exception ignored) {
        }
    }

    private void confirmDelete(final Card c) {
        new AlertDialog.Builder(this)
                .setTitle("删除这张卡片？")
                .setMessage(c.type + "：" + c.value)
                .setPositiveButton("删除", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        List<Card> cards = load();
                        List<Card> kept = new ArrayList<>();
                        for (Card x : cards) if (!x.key().equals(c.key())) kept.add(x);
                        save(kept);
                        render();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void clearExpired() {
        long now = System.currentTimeMillis();
        List<Card> cards = load();
        List<Card> kept = new ArrayList<>();
        for (Card c : cards) if (!c.expired(now)) kept.add(c);
        int removed = cards.size() - kept.size();
        save(kept);
        render();
        Toast.makeText(this, "已清理 " + removed + " 张过期卡片", Toast.LENGTH_SHORT).show();
    }

    private void confirmClearAll() {
        new AlertDialog.Builder(this)
                .setTitle("全部清空？")
                .setMessage("会删除本机保存的全部卡片，无法恢复。")
                .setPositiveButton("清空", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        save(new ArrayList<Card>());
                        render();
                        Toast.makeText(MainActivity.this, "已清空", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
