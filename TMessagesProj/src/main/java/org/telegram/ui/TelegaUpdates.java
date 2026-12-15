package org.telegram.ui;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.Gravity;
import android.widget.*;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;

import java.io.*;
import java.net.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import static org.telegram.messenger.AndroidUtilities.dp;

public final class TelegaUpdates extends JobService {
    private static final int ID = 731054;
    private static final String CHANNEL = "telega_updates";
    private static final ExecutorService queue = Executors.newSingleThreadExecutor();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static Activity active;
    private static long nextCheck;
    private static int shown;
    private static final Runnable poll = new Runnable() {
        public void run() {
            if (active == null) return;
            Context context = active.getApplicationContext();
            queue.execute(() -> check(context));
            main.postDelayed(this, 300000);
        }
    };

    static Activity foreground() { return active; }
    static void retry() { shown = 0; nextCheck = 0; }

    static void resume(Activity a) {
        if (!"org.telega.messenger".equals(a.getPackageName())) return;
        active = a;
        TelegaInstall.resume(a);
        main.removeCallbacks(poll);
        main.postDelayed(poll, 2500);
        JobScheduler scheduler = (JobScheduler)a.getSystemService(JOB_SCHEDULER_SERVICE);
        try {
            if (scheduler != null && (Build.VERSION.SDK_INT < 24 || scheduler.getPendingJob(ID) == null)) {
                scheduler.schedule(new JobInfo.Builder(ID, new ComponentName(a, TelegaUpdates.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(3600000L).build());
            }
        } catch (RuntimeException ignored) { }
    }

    static void pause(Activity a) {
        if (active == a) {
            active = null;
            main.removeCallbacks(poll);
        }
    }

    @Override public boolean onStartJob(JobParameters params) {
        queue.execute(() -> {
            check(getApplicationContext());
            main.post(() -> jobFinished(params, false));
        });
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) { return false; }

    private static void check(Context c) {
        if (SystemClock.elapsedRealtime() < nextCheck) return;
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection)new URL("https://telega-ota.kanalstartbot.workers.dev/v1/latest").openConnection();
            conn.setConnectTimeout(7000);
            conn.setReadTimeout(7000);
            conn.setInstanceFollowRedirects(false);
            if (conn.getResponseCode() == 204) {
                nextCheck = SystemClock.elapsedRealtime() + 240000;
                return;
            }
            if (conn.getResponseCode() != 200) return;
            StringBuilder data = new StringBuilder();
            try (Reader reader = new InputStreamReader(conn.getInputStream(), "UTF-8")) {
                char[] buf = new char[1024];
                int n;
                while ((n = reader.read(buf)) != -1) {
                    if (data.length() + n > 4096) return;
                    data.append(buf, 0, n);
                }
            }
            JSONObject json = new JSONObject(data.toString());
            int code = json.getInt("code");
            String tag = json.getString("tag");
            if (!tag.matches("telega-build-[0-9]+")) return;
            if (code <= c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode) {
                nextCheck = SystemClock.elapsedRealtime() + 240000;
                return;
            }
            long size = json.getLong("size");
            String hash = json.getString("sha256");
            if (size <= 0 || !hash.matches("[a-f0-9]{64}")) return;
            String notes = json.optString("notes", "");
            main.post(() -> {
                if (active != null) {
                    if (shown != code && !active.isFinishing() && !active.isDestroyed() &&
                            !SharedConfig.appLocked && !SharedConfig.isWaitingForPasscodeEnter && active.hasWindowFocus()) {
                        show(active, tag, notes, code, size, hash);
                        shown = code;
                    }
                } else notifyUpdate(c, code, notes);
            });
        } catch (Exception ignored) {
            nextCheck = SystemClock.elapsedRealtime() + 30000;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static void notifyUpdate(Context c, int code, String notes) {
        SharedPreferences prefs = c.getSharedPreferences(CHANNEL, MODE_PRIVATE);
        if (prefs.getInt("sent", 0) == code) return;
        NotificationManager nm = (NotificationManager)c.getSystemService(NOTIFICATION_SERVICE);
        if (nm == null || (Build.VERSION.SDK_INT >= 24 && !nm.areNotificationsEnabled())) return;
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Обновления Telega", NotificationManager.IMPORTANCE_DEFAULT));
        Intent open = new Intent(c, LaunchActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        Notification.Builder b = new Notification.Builder(c);
        if (Build.VERSION.SDK_INT >= 26) b.setChannelId(CHANNEL);
        b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("Доступно обновление Telega")
            .setContentText(notes).setStyle(new Notification.BigTextStyle().bigText(notes)).setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(c, ID, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        try {
            nm.notify(ID, b.build());
            prefs.edit().putInt("sent", code).apply();
        } catch (SecurityException ignored) { }
    }

    private static void show(Activity a, String tag, String notes, int code, long size, String hash) {
        ScrollView scroll = new ScrollView(a);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(18));
        scroll.addView(box);
        ImageView cat = new ImageView(a);
        cat.setImageResource(R.drawable.telega_update_cat);
        cat.setScaleType(ImageView.ScaleType.FIT_CENTER);
        box.addView(cat, -1, dp(152));
        TextView title = new TextView(a);
        title.setText("Доступно обновление Telega");
        title.setTextSize(20);
        title.setGravity(Gravity.CENTER);
        title.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        title.setPadding(0, dp(15), 0, dp(10));
        box.addView(title);
        TextView body = new TextView(a);
        body.setText(notes.isEmpty() ? "Новая версия готова к загрузке." : notes);
        body.setTextSize(16);
        body.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        body.setPadding(0, 0, 0, dp(18));
        box.addView(body);
        Button button = new Button(a);
        button.setAllCaps(false);
        button.setText("Обновить • " + ((size + 1048575) / 1048576) + " МБ");
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        bg.setCornerRadius(dp(14));
        button.setBackground(bg);
        button.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        box.addView(button, -1, dp(50));
        BottomSheet sheet = new BottomSheet.Builder(a).setCustomView(scroll).create();
        button.setOnClickListener(v -> {
            button.setEnabled(false);
            sheet.dismiss();
            TelegaInstall.start(a, tag, code, size, hash);
        });
        sheet.show();
        cat.setTranslationY(dp(14));
        cat.setAlpha(0f);
        cat.animate().alpha(1f).translationY(0).setDuration(550).setInterpolator(new android.view.animation.OvershootInterpolator()).start();
    }
}
