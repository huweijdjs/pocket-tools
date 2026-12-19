package com.pocketlab.onemeter;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.util.Locale;

public class MainActivity extends Activity implements SensorEventListener {
    private static final int BG = Color.parseColor("#0D1511");
    private static final int PANEL = Color.parseColor("#15211B");
    private static final int PANEL2 = Color.parseColor("#1D2C25");
    private static final int TEXT = Color.parseColor("#EAF2EC");
    private static final int SUB = Color.parseColor("#93A59A");
    private static final int ACCENT = Color.parseColor("#FF8A5B");
    private static final int GREEN = Color.parseColor("#5FD39A");

    private final String[] EXERCISES = {"深蹲", "开合跳", "俯卧撑"};
    private final String[] SENS = {"低", "中", "高"};
    private final float[] BASE = {2.2f, 2.8f, 2.0f};
    private final float[] FACTOR = {1.4f, 1.0f, 0.7f};

    private SensorManager sm;
    private Sensor accel;
    private final RepCounter counter = new RepCounter();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ToneGenerator tone;
    private boolean registered = false;
    private boolean running = false;
    private long startAt = 0L;
    private long elapsedBefore = 0L;

    private int exerciseIdx = 0;
    private int sensIdx = 1;

    private TextView tvCount, tvTime, tvCadence, tvStatus, tvToday, tvBest, tvThreshold;
    private Button btnStart;
    private final Button[] exButtons = new Button[3];
    private final Button[] sensButtons = new Button[3];

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            updateTimer();
            if (running) handler.postDelayed(this, 250);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        sm = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        accel = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        try {
            tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 50);
        } catch (Exception ignored) {
        }
        buildUi();
        applyThreshold();
        refreshStats();
        updateTimer();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (running) pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterSensor();
        handler.removeCallbacksAndMessages(null);
        if (tone != null) {
            try {
                tone.release();
            } catch (Exception ignored) {
            }
        }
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

    private void buildUi() {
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
        title.setText("一平米训练");
        title.setTextColor(TEXT);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("把手机放进口袋或腰侧，用加速度传感器数动作。无需相机、不联网、不申请权限。");
        sub.setTextColor(SUB);
        sub.setTextSize(13);
        sub.setPadding(0, dp(4), 0, dp(12));
        root.addView(sub);

        LinearLayout exRow = new LinearLayout(this);
        exRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button btn = choiceButton();
            btn.setText(EXERCISES[i]);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (running) {
                        toast("先暂停再切换动作");
                        return;
                    }
                    exerciseIdx = idx;
                    refreshChoices();
                    applyThreshold();
                }
            });
            exButtons[i] = btn;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f);
            if (i > 0) lp.leftMargin = dp(8);
            exRow.addView(btn, lp);
        }
        root.addView(exRow);

        LinearLayout sensRow = new LinearLayout(this);
        sensRow.setOrientation(LinearLayout.HORIZONTAL);
        sensRow.setPadding(0, dp(8), 0, 0);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button btn = choiceButton();
            btn.setText("灵敏度 " + SENS[i]);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (running) {
                        toast("先暂停再切换灵敏度");
                        return;
                    }
                    sensIdx = idx;
                    refreshChoices();
                    applyThreshold();
                }
            });
            sensButtons[i] = btn;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
            if (i > 0) lp.leftMargin = dp(8);
            sensRow.addView(btn, lp);
        }
        root.addView(sensRow);
        refreshChoices();

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(14), dp(16), dp(14), dp(14));
        card.setBackground(round(PANEL, dp(16)));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = dp(12);
        root.addView(card, clp);

        tvCount = new TextView(this);
        tvCount.setText("0");
        tvCount.setTextColor(ACCENT);
        tvCount.setTextSize(78);
        tvCount.setTypeface(Typeface.DEFAULT_BOLD);
        tvCount.setGravity(Gravity.CENTER);
        card.addView(tvCount);

        TextView unit = new TextView(this);
        unit.setText("次");
        unit.setTextColor(SUB);
        unit.setTextSize(14);
        card.addView(unit);

        LinearLayout infoRow = new LinearLayout(this);
        infoRow.setOrientation(LinearLayout.HORIZONTAL);
        infoRow.setPadding(0, dp(8), 0, dp(6));
        tvTime = new TextView(this);
        tvTime.setText("00:00");
        tvTime.setTextColor(TEXT);
        tvTime.setTextSize(20);
        tvTime.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        tvTime.setGravity(Gravity.CENTER);
        infoRow.addView(tvTime, new LinearLayout.LayoutParams(0, -2, 1f));
        tvCadence = new TextView(this);
        tvCadence.setText("节奏 -- 次/分");
        tvCadence.setTextColor(SUB);
        tvCadence.setTextSize(14);
        tvCadence.setGravity(Gravity.CENTER);
        infoRow.addView(tvCadence, new LinearLayout.LayoutParams(0, -2, 1f));
        card.addView(infoRow);

        tvStatus = new TextView(this);
        tvStatus.setText(accel == null ? "这台设备没有加速度传感器" : "未开始 · 选好动作后点「开始」");
        tvStatus.setTextColor(SUB);
        tvStatus.setTextSize(13);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setPadding(0, 0, 0, dp(10));
        card.addView(tvStatus);

        tvThreshold = new TextView(this);
        tvThreshold.setTextColor(SUB);
        tvThreshold.setTextSize(11);
        tvThreshold.setGravity(Gravity.CENTER);
        tvThreshold.setPadding(0, 0, 0, dp(8));
        card.addView(tvThreshold);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnStart = new Button(this);
        btnStart.setText("开始");
        btnStart.setTextColor(Color.parseColor("#2A1308"));
        btnStart.setTextSize(16);
        btnStart.setAllCaps(false);
        btnStart.setBackground(round(ACCENT, dp(10)));
        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (running) pause();
                else start();
            }
        });
        btnRow.addView(btnStart, new LinearLayout.LayoutParams(0, dp(46), 1f));

        Button save = new Button(this);
        save.setText("保存本组");
        save.setTextColor(TEXT);
        save.setTextSize(15);
        save.setAllCaps(false);
        save.setBackground(roundStroke(PANEL2, dp(10), Color.parseColor("#33463C")));
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveSession();
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        slp.leftMargin = dp(8);
        btnRow.addView(save, slp);

        Button reset = new Button(this);
        reset.setText("归零");
        reset.setTextColor(TEXT);
        reset.setTextSize(15);
        reset.setAllCaps(false);
        reset.setBackground(roundStroke(PANEL2, dp(10), Color.parseColor("#33463C")));
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetAll(false);
            }
        });
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(dp(70), dp(46));
        rlp.leftMargin = dp(8);
        btnRow.addView(reset, rlp);
        card.addView(btnRow);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(-1, -2);
        stlp.topMargin = dp(12);
        root.addView(stats, stlp);

        tvToday = statCard(stats, "今日累计", "0 次");
        tvBest = statCard(stats, "最佳一组", "0 次");

        LinearLayout tips = new LinearLayout(this);
        tips.setOrientation(LinearLayout.VERTICAL);
        tips.setPadding(dp(14), dp(12), dp(14), dp(12));
        tips.setBackground(round(PANEL, dp(14)));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = dp(12);
        root.addView(tips, tlp);
        TextView tipTitle = new TextView(this);
        tipTitle.setText("怎么用");
        tipTitle.setTextColor(ACCENT);
        tipTitle.setTextSize(15);
        tipTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tips.addView(tipTitle);
        TextView tipBody = new TextView(this);
        tipBody.setText("1. 深蹲：手机放裤袋或衣袋，下蹲起立一次计 1 次。\n"
                + "2. 开合跳：手机拿在手里或放口袋，每次开合计 1 次。\n"
                + "3. 俯卧撑：手机放衣袋贴近胸口，每次撑起计 1 次；幅度小就调高灵敏度。\n"
                + "4. 计数靠动作加速度峰值判定；把手机平放桌上不会计数。开始后请把手机带在身上。");
        tipBody.setTextColor(SUB);
        tipBody.setTextSize(13);
        tipBody.setLineSpacing(dp(3), 1f);
        tipBody.setPadding(0, dp(6), 0, 0);
        tips.addView(tipBody);
    }

    private Button choiceButton() {
        Button b = new Button(this);
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(6), 0, dp(6), 0);
        return b;
    }

    private TextView statCard(LinearLayout parent, String label, String value) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackground(round(PANEL, dp(12)));
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextColor(SUB);
        l.setTextSize(12);
        box.addView(l);
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextColor(TEXT);
        v.setTextSize(19);
        v.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(v);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        if (parent.getChildCount() > 0) lp.leftMargin = dp(8);
        parent.addView(box, lp);
        return v;
    }

    private void refreshChoices() {
        for (int i = 0; i < 3; i++) {
            boolean sel = i == exerciseIdx;
            exButtons[i].setText(EXERCISES[i]);
            exButtons[i].setTextColor(sel ? Color.parseColor("#2A1308") : TEXT);
            exButtons[i].setBackground(sel ? round(ACCENT, dp(10)) : roundStroke(PANEL2, dp(10), Color.parseColor("#33463C")));
            boolean ss = i == sensIdx;
            sensButtons[i].setTextColor(ss ? GREEN : SUB);
            sensButtons[i].setBackground(ss ? roundStroke(PANEL2, dp(10), GREEN) : roundStroke(PANEL2, dp(10), Color.parseColor("#33463C")));
        }
    }

    private void applyThreshold() {
        float th = BASE[exerciseIdx] * FACTOR[sensIdx];
        counter.setThreshold(th);
        tvThreshold.setText("当前：" + EXERCISES[exerciseIdx] + " · 灵敏度 " + SENS[sensIdx] + "（阈值 " + String.format(Locale.US, "%.1f", th) + " m/s²）");
    }

    private void start() {
        if (accel == null) {
            toast("这台设备没有加速度传感器");
            return;
        }
        if (!registered) {
            registered = sm.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME);
        }
        if (!registered) {
            toast("注册加速度传感器失败");
            return;
        }
        running = true;
        startAt = System.currentTimeMillis();
        btnStart.setText("暂停");
        tvStatus.setText("计数中：把手机带在身上做动作");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    private void pause() {
        if (!running) return;
        running = false;
        elapsedBefore += System.currentTimeMillis() - startAt;
        startAt = 0L;
        unregisterSensor();
        btnStart.setText("继续");
        tvStatus.setText("已暂停 · 点「继续」接着计数");
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        handler.removeCallbacks(ticker);
        updateTimer();
    }

    private void unregisterSensor() {
        if (registered && sm != null) {
            try {
                sm.unregisterListener(this);
            } catch (Exception ignored) {
            }
        }
        registered = false;
    }

    private void resetAll(boolean silent) {
        running = false;
        unregisterSensor();
        handler.removeCallbacks(ticker);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        counter.reset();
        elapsedBefore = 0L;
        startAt = 0L;
        tvCount.setText("0");
        tvTime.setText("00:00");
        tvCadence.setText("节奏 -- 次/分");
        btnStart.setText("开始");
        tvStatus.setText("未开始 · 选好动作后点「开始」");
        if (!silent) toast("已归零");
    }

    private long elapsed() {
        return elapsedBefore + (running ? System.currentTimeMillis() - startAt : 0L);
    }

    private void updateTimer() {
        long ms = elapsed();
        int sec = (int) (ms / 1000);
        tvTime.setText(String.format(Locale.US, "%02d:%02d", sec / 60, sec % 60));
        int c = counter.getCount();
        if (ms >= 1500 && c > 0) {
            tvCadence.setText("节奏 " + Math.round(c * 60000f / ms) + " 次/分");
        } else {
            tvCadence.setText("节奏 -- 次/分");
        }
        tvCount.setText(String.valueOf(c));
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!running || event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;
        float x = event.values[0], y = event.values[1], z = event.values[2];
        boolean inc = counter.addSample(x, y, z, SystemClock.elapsedRealtime());
        if (inc) {
            int c = counter.getCount();
            tvCount.setText(String.valueOf(c));
            if (c % 10 == 0 && tone != null) {
                try {
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP, 70);
                } catch (Exception ignored) {
                }
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void refreshStats() {
        String today = LocalDate.now().toString();
        int total = getSharedPreferences("onemeter", MODE_PRIVATE).getString("day", "").equals(today)
                ? getSharedPreferences("onemeter", MODE_PRIVATE).getInt("dayTotal", 0) : 0;
        int best = getSharedPreferences("onemeter", MODE_PRIVATE).getInt("best", 0);
        tvToday.setText(total + " 次");
        tvBest.setText(best + " 次");
    }

    private void saveSession() {
        int c = counter.getCount();
        if (c <= 0) {
            toast("还没有计数");
            return;
        }
        if (running) pause();
        String today = LocalDate.now().toString();
        android.content.SharedPreferences sp = getSharedPreferences("onemeter", MODE_PRIVATE);
        int total = sp.getString("day", "").equals(today) ? sp.getInt("dayTotal", 0) : 0;
        int best = Math.max(sp.getInt("best", 0), c);
        sp.edit().putString("day", today).putInt("dayTotal", total + c).putInt("best", best).apply();
        toast("已记录 " + c + " 次 " + EXERCISES[exerciseIdx]);
        resetAll(true);
        refreshStats();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
