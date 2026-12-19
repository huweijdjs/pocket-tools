package com.pocketlab.examcompass;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int BG = Color.parseColor("#120D1C");
    private static final int PANEL = Color.parseColor("#1D1530");
    private static final int TEXT = Color.parseColor("#F2ECFF");
    private static final int SUB = Color.parseColor("#A99BC4");
    private static final int ACCENT = Color.parseColor("#B58CFF");
    private static final int SOON = Color.parseColor("#FFB86B");
    private static final int PAST = Color.parseColor("#6E6385");

    private EditText etTitle, etDate, etTime, etNote;
    private LinearLayout listBox;
    private TextView emptyView;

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
        title.setText("考场罗盘");
        title.setTextColor(TEXT);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("把考试、报名、查分、复审、体检复检等节点放在一起倒计时；支持桌面小组件。数据只存本机。");
        sub.setTextColor(SUB);
        sub.setTextSize(13);
        sub.setPadding(0, dp(4), 0, dp(12));
        root.addView(sub);

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(14), dp(12), dp(14), dp(12));
        form.setBackground(round(PANEL, dp(14)));
        root.addView(form);

        etTitle = edit(form, "事项名称（如：国考成绩查询）", InputType.TYPE_CLASS_TEXT);
        etDate = edit(form, "日期 YYYY-MM-DD（如 2027-01-15）", InputType.TYPE_CLASS_DATETIME);
        etTime = edit(form, "时间 HH:MM（可留空）", InputType.TYPE_CLASS_DATETIME);
        etNote = edit(form, "备注（可留空）", InputType.TYPE_CLASS_TEXT);

        Button add = new Button(this);
        add.setText("添加倒计时");
        add.setTextColor(Color.parseColor("#1B1030"));
        add.setTextSize(16);
        add.setAllCaps(false);
        add.setBackground(round(ACCENT, dp(10)));
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, dp(46));
        alp.topMargin = dp(6);
        form.addView(add, alp);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addItem();
            }
        });

        TextView tip = new TextView(this);
        tip.setText("长按桌面空白处 → 小组件 → 找到「考场罗盘」，可把最近 3 个节点放到桌面。");
        tip.setTextColor(SUB);
        tip.setTextSize(12);
        tip.setPadding(0, dp(10), 0, dp(6));
        root.addView(tip);

        emptyView = new TextView(this);
        emptyView.setText("还没有条目。先加一个吧。");
        emptyView.setTextColor(SUB);
        emptyView.setTextSize(14);
        emptyView.setPadding(dp(4), dp(16), dp(4), dp(8));
        root.addView(emptyView);

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(listBox, new LinearLayout.LayoutParams(-1, -2));
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private EditText edit(LinearLayout parent, String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(Color.parseColor("#7E7097"));
        e.setTextColor(TEXT);
        e.setTextSize(15);
        e.setInputType(type);
        e.setSingleLine(true);
        e.setBackground(roundStroke(Color.parseColor("#261B3D"), dp(10), Color.parseColor("#3B2D5C")));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(8);
        parent.addView(e, lp);
        return e;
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

    private List<CountdownCore.Item> load() {
        List<CountdownCore.Item> list = CountdownCore.split(
                getSharedPreferences(CompassWidget.PREF, MODE_PRIVATE).getString(CompassWidget.KEY, ""));
        CountdownCore.sort(list);
        return list;
    }

    private void save(List<CountdownCore.Item> list) {
        getSharedPreferences(CompassWidget.PREF, MODE_PRIVATE).edit()
                .putString(CompassWidget.KEY, CountdownCore.join(list)).apply();
        CompassWidget.refreshAll(this);
    }

    private void addItem() {
        String title = etTitle.getText().toString().trim();
        String date = etDate.getText().toString().trim();
        String time = etTime.getText().toString().trim();
        String note = etNote.getText().toString().trim();
        if (title.length() == 0) {
            toast("请填写事项名称");
            return;
        }
        CountdownCore.Item it = CountdownCore.parseItem(title, date, time, note);
        if (it == null) {
            toast("日期或时间格式不对：日期例 2027-01-15，时间例 09:00 或留空");
            return;
        }
        List<CountdownCore.Item> list = load();
        list.add(it);
        CountdownCore.sort(list);
        save(list);
        etTitle.setText("");
        etDate.setText("");
        etTime.setText("");
        etNote.setText("");
        render();
        toast("已添加");
    }

    private void render() {
        listBox.removeAllViews();
        List<CountdownCore.Item> list = load();
        emptyView.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
        LocalDate today = LocalDate.now();
        for (int i = 0; i < list.size(); i++) {
            final int idx = i;
            final CountdownCore.Item it = list.get(i);
            long days = CountdownCore.daysBetween(today, it);
            boolean past = days < 0;

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.HORIZONTAL);
            box.setGravity(Gravity.CENTER_VERTICAL);
            box.setPadding(dp(14), dp(12), dp(12), dp(12));
            box.setBackground(round(PANEL, dp(14)));
            if (past) box.setAlpha(0.55f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(8);
            box.setLayoutParams(lp);

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            TextView t = new TextView(this);
            t.setText(it.title);
            t.setTextColor(TEXT);
            t.setTextSize(17);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            left.addView(t);
            TextView meta = new TextView(this);
            meta.setText(it.dateText() + (it.note.length() > 0 ? " · " + it.note : ""));
            meta.setTextColor(SUB);
            meta.setTextSize(12);
            meta.setPadding(0, dp(3), 0, 0);
            left.addView(meta);
            box.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));

            TextView badge = new TextView(this);
            badge.setText(CountdownCore.label(days));
            badge.setTextColor(past ? PAST : (days <= 7 ? SOON : ACCENT));
            badge.setTextSize(days > 0 && days < 1000 ? 20 : 16);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            badge.setGravity(Gravity.CENTER);
            badge.setPadding(dp(10), 0, dp(4), 0);
            box.addView(badge);

            box.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    confirmDelete(idx, it);
                    return true;
                }
            });
            box.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    toast("长按可删除该条");
                }
            });
            listBox.addView(box);
        }
        if (!list.isEmpty()) {
            TextView hint = new TextView(this);
            hint.setText("提示：点一下条目看提示，长按删除。小组件显示最近 3 个未过期节点。");
            hint.setTextColor(SUB);
            hint.setTextSize(11);
            hint.setPadding(0, dp(4), 0, dp(12));
            listBox.addView(hint);
        }
    }

    private void confirmDelete(final int idx, final CountdownCore.Item it) {
        new AlertDialog.Builder(this)
                .setTitle("删除这个倒计时？")
                .setMessage(it.title + "\n" + it.dateText())
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        List<CountdownCore.Item> list = load();
                        if (idx >= 0 && idx < list.size()) {
                            list.remove(idx);
                            save(list);
                            render();
                            toast("已删除");
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
