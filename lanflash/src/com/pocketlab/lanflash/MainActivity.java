package com.pocketlab.lanflash;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG = Color.parseColor("#0E1B2A");
    private static final int PANEL = Color.parseColor("#14263A");
    private static final int PANEL2 = Color.parseColor("#1B3148");
    private static final int TEXT = Color.parseColor("#E8F1FA");
    private static final int SUB = Color.parseColor("#8FA6BC");
    private static final int ACCENT = Color.parseColor("#5BC0FF");
    private static final int GREEN = Color.parseColor("#6FCF97");
    private static final int LINE = Color.parseColor("#223B55");

    private final Handler main = new Handler(Looper.getMainLooper());
    private LanFlashServer server;
    private File saveDir;
    private TextView tvStatus, tvUrls, tvEvents, tvFilesEmpty;
    private LinearLayout filesBox;
    private Button btnToggle;
    private boolean running = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        saveDir = FileShareProvider.receivedDir(this);
        buildUi();
        startServer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopServer();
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

    private TextView label(String text, int color, float size) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setLineSpacing(dp(3), 1f);
        return t;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(14), dp(13), dp(14), dp(13));
        c.setBackground(roundStroke(PANEL, dp(14), LINE));
        return c;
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

        TextView title = label("局域网闪传", TEXT, 26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);
        TextView sub = label("同一 Wi-Fi 下，用电脑浏览器打开下面的地址，就能把文件、文字传到手机；文件只保存在本机。", SUB, 13);
        sub.setPadding(0, dp(4), 0, dp(12));
        root.addView(sub);

        // 状态卡
        LinearLayout c1 = card();
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        tvStatus = label("正在启动…", ACCENT, 16);
        tvStatus.setTypeface(Typeface.DEFAULT_BOLD);
        head.addView(tvStatus, new LinearLayout.LayoutParams(0, -2, 1f));
        btnToggle = new Button(this);
        btnToggle.setText("停止服务");
        btnToggle.setAllCaps(false);
        btnToggle.setTextSize(13);
        btnToggle.setTextColor(Color.parseColor("#06131F"));
        btnToggle.setBackground(round(ACCENT, dp(10)));
        btnToggle.setMinHeight(0);
        btnToggle.setMinimumHeight(0);
        btnToggle.setPadding(dp(10), 0, dp(10), 0);
        btnToggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (running) stopServer();
                else startServer();
            }
        });
        head.addView(btnToggle, new LinearLayout.LayoutParams(dp(86), dp(36)));
        c1.addView(head);

        tvUrls = label("", TEXT, 14);
        tvUrls.setPadding(0, dp(8), 0, 0);
        tvUrls.setTextIsSelectable(true);
        c1.addView(tvUrls);
        TextView hint = label("在电脑浏览器地址栏输入上面任意一条（网址里的随机串是访问口令，请勿外传）。", SUB, 12);
        hint.setPadding(0, dp(6), 0, 0);
        c1.addView(hint);
        root.addView(c1, lpTop(12));

        // 动态
        LinearLayout c2 = card();
        TextView c2t = label("最近动态", ACCENT, 15);
        c2t.setTypeface(Typeface.DEFAULT_BOLD);
        c2.addView(c2t);
        tvEvents = label("还没有收到内容。", SUB, 13);
        tvEvents.setPadding(0, dp(6), 0, 0);
        c2.addView(tvEvents);
        root.addView(c2, lpTop(12));

        // 文件
        LinearLayout c3 = card();
        TextView c3t = label("手机里收到的文件", ACCENT, 15);
        c3t.setTypeface(Typeface.DEFAULT_BOLD);
        c3.addView(c3t);
        TextView c3hint = label("保存在应用专属目录，卸载前可随时点按转发到微信、文件管理等其他应用。", SUB, 12);
        c3hint.setPadding(0, dp(4), 0, dp(8));
        c3.addView(c3hint);
        filesBox = new LinearLayout(this);
        filesBox.setOrientation(LinearLayout.VERTICAL);
        c3.addView(filesBox);
        root.addView(c3, lpTop(12));

        TextView foot = label("只监听本机随机端口并校验访问口令；不联网、不上传云端。退出本页后服务自动停止。", SUB, 11);
        foot.setPadding(0, dp(12), 0, dp(16));
        root.addView(foot);

        refreshFiles();
    }

    private LinearLayout.LayoutParams lpTop(int margin) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(margin);
        return lp;
    }

    private static String randomToken() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format(Locale.US, "%02x", x & 0xff));
        return sb.toString();
    }

    private void startServer() {
        stopServer();
        String token = randomToken();
        server = new LanFlashServer(saveDir, token, new LanFlashServer.Listener() {
            @Override
            public void onEvent(final String message) {
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        appendEvent(message);
                        refreshFiles();
                    }
                });
            }
        });
        try {
            server.start();
            running = true;
            tvStatus.setText("服务运行中 · 端口 " + server.getPort());
            tvStatus.setTextColor(GREEN);
            btnToggle.setText("停止服务");
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            showUrls();
            refreshFiles();
        } catch (Exception e) {
            running = false;
            tvStatus.setText("启动失败：" + e.getMessage());
            tvStatus.setTextColor(Color.parseColor("#E06C5C"));
            btnToggle.setText("启动服务");
            tvUrls.setText("服务没有启动成功，请点右上角重试。");
        }
    }

    private void stopServer() {
        if (server != null) {
            server.stop();
            server = null;
        }
        boolean wasRunning = running;
        running = false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (wasRunning && tvStatus != null) {
            tvStatus.setText("服务已停止");
            tvStatus.setTextColor(SUB);
            btnToggle.setText("启动服务");
            tvUrls.setText("—");
        }
    }

    private List<String> localIps() {
        List<String> out = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> nis = NetworkInterface.getNetworkInterfaces();
            if (nis == null) return out;
            while (nis.hasMoreElements()) {
                NetworkInterface ni = nis.nextElement();
                if (!ni.isUp() || ni.isLoopback()) continue;
                Enumeration<InetAddress> addrs = ni.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress a = addrs.nextElement();
                    if (!(a instanceof Inet4Address) || a.isLoopbackAddress() || a.isLinkLocalAddress()) continue;
                    String ip = a.getHostAddress();
                    if (ip != null && !out.contains(ip)) out.add(ip);
                }
            }
        } catch (Exception ignored) {
        }
        // 常见局域网网段排前
        Collections.sort(out, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return Integer.compare(score(b), score(a));
            }
            private int score(String ip) {
                if (ip.startsWith("192.168.")) return 3;
                if (ip.startsWith("10.")) return 2;
                if (ip.startsWith("172.")) return 1;
                return 0;
            }
        });
        return out;
    }

    private void showUrls() {
        if (server == null || !running) {
            tvUrls.setText("—");
            return;
        }
        List<String> ips = localIps();
        if (ips.isEmpty()) {
            tvUrls.setText("未检测到局域网地址：请先把手机连接到 Wi-Fi 或电脑热点。");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ips.size(); i++) {
            if (i > 0) sb.append('\n');
            sb.append(server.urlFor(ips.get(i)));
        }
        tvUrls.setText(sb.toString());
    }

    private void appendEvent(String msg) {
        CharSequence old = tvEvents.getText();
        String base = old == null || old.toString().equals("还没有收到内容。") ? "" : old.toString();
        String[] lines = (base.isEmpty() ? msg : base + "\n" + msg).split("\n");
        int start = Math.max(0, lines.length - 8);
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < lines.length; i++) {
            if (i > start) sb.append('\n');
            sb.append(lines[i]);
        }
        tvEvents.setText(sb.toString());
        toast(msg);
    }

    private void refreshFiles() {
        if (filesBox == null) return;
        filesBox.removeAllViews();
        File[] arr = saveDir == null ? null : saveDir.listFiles();
        List<File> files = new ArrayList<>();
        if (arr != null) {
            for (File f : arr) {
                if (f.isFile() && !f.getName().endsWith(".part")) files.add(f);
            }
        }
        Collections.sort(files, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                return Long.compare(b.lastModified(), a.lastModified());
            }
        });
        if (files.isEmpty()) {
            TextView empty = label("还没有收到文件。在电脑网页里拖入文件或发送文字后，这里会出现。", SUB, 13);
            empty.setPadding(0, dp(2), 0, dp(2));
            filesBox.addView(empty);
            return;
        }
        for (final File f : files) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(10), dp(9), dp(10), dp(9));
            row.setBackground(round(PANEL2, dp(10)));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            rlp.bottomMargin = dp(7);
            row.setLayoutParams(rlp);
            TextView name = label(f.getName(), TEXT, 14);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            row.addView(name);
            TextView meta = label(LanProtocol.formatSize(f.length()) + " · 点按转发 / 分享到其他应用", SUB, 12);
            meta.setPadding(0, dp(2), 0, 0);
            row.addView(meta);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    shareFile(f);
                }
            });
            filesBox.addView(row);
        }
    }

    private void shareFile(File f) {
        try {
            Uri uri = Uri.parse("content://" + FileShareProvider.AUTHORITY + "/" + Uri.encode(f.getName()));
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType(LanProtocol.mime(f.getName()));
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (f.getName().endsWith(".txt") && f.length() < 200 * 1024) {
                try {
                    byte[] b = java.nio.file.Files.readAllBytes(f.toPath());
                    send.putExtra(Intent.EXTRA_TEXT, new String(b, java.nio.charset.StandardCharsets.UTF_8));
                } catch (Exception ignored) {
                }
            }
            startActivity(Intent.createChooser(send, "转发 " + f.getName()));
        } catch (Exception e) {
            toast("没有可用的接收应用");
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }
}
