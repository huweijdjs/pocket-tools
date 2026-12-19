package com.pocketlab.codecards;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.List;

/** 监听通知并把抽取出的卡片写进本地 SharedPreferences（不联网、不存储原始通知全文）。 */
public class CardListenerService extends NotificationListenerService {
    static final String PREF = "codecards";
    static final String KEY_CARDS = "cards";
    private static final Object LOCK = new Object();

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) return;
        String pkg = sbn.getPackageName();
        if (getPackageName().equals(pkg) || CodeExtractor.isSystemNoise(pkg)) return;
        try {
            Notification n = sbn.getNotification();
            if ((n.flags & Notification.FLAG_ONGOING_EVENT) != 0) return;
            if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
            CharSequence titleCs = n.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence textCs = n.extras.getCharSequence(Notification.EXTRA_TEXT);
            CharSequence bigCs = n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT);
            String title = titleCs == null ? "" : titleCs.toString();
            String text = textCs == null ? "" : textCs.toString();
            if (bigCs != null && bigCs.length() > 0) text = bigCs.toString();
            String label = pkg;
            try {
                CharSequence app = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0));
                if (app != null && app.length() > 0) label = app.toString();
            } catch (Exception ignored) {
            }
            long now = System.currentTimeMillis();
            List<Card> incoming = CodeExtractor.extract(label, title, text, now);
            if (incoming.isEmpty()) return;
            synchronized (LOCK) {
                List<Card> old = Card.split(getSharedPreferences(PREF, MODE_PRIVATE).getString(KEY_CARDS, ""));
                List<Card> merged = CodeExtractor.merge(old, incoming, now, 120);
                getSharedPreferences(PREF, MODE_PRIVATE).edit().putString(KEY_CARDS, Card.join(merged)).apply();
            }
        } catch (Exception ignored) {
        }
    }
}
