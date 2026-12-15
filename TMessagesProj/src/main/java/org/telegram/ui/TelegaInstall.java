package org.telegram.ui;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.widget.Toast;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.concurrent.atomic.AtomicBoolean;

public final class TelegaInstall extends JobService {
    private static final int ID = 731055;
    private static final String CHANNEL = "telega_install";
    private static final String BASE = "https://github.com/kirovo389-creator/Telega/releases/download/";
    private static final Handler ui = new Handler(Looper.getMainLooper());
    private static Intent confirmation;
    private final AtomicBoolean stopped = new AtomicBoolean();

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(CHANNEL, MODE_PRIVATE);
    }

    private static boolean allowed(Context c) {
        return Build.VERSION.SDK_INT < 26 || c.getPackageManager().canRequestPackageInstalls();
    }

    static void start(Activity a, String tag, int code, long size, String hash) {
        prefs(a).edit().putString("tag", tag).putInt("code", code).putLong("size", size)
                .putString("hash", hash).putBoolean("requested", true).apply();
        if (!allowed(a)) {
            try {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + a.getPackageName())));
                return;
            } catch (ActivityNotFoundException ignored) { }
        }
        resume(a);
    }

    static void resume(Activity a) {
        SharedPreferences p = prefs(a);
        if (confirmation != null) {
            try {
                a.startActivity(confirmation);
                confirmation = null;
                return;
            } catch (RuntimeException ignored) { }
        }
        String error = p.getString("error", null);
        if (error != null) {
            p.edit().remove("error").apply();
            Toast.makeText(a, error, Toast.LENGTH_LONG).show();
        }
        if (!p.getBoolean("requested", false)) return;
        p.edit().remove("requested").apply();
        if (!allowed(a)) {
            fail(a, "Разреши установку приложений из Telega и повтори обновление.");
            return;
        }
        PersistableBundle data = new PersistableBundle();
        data.putString("tag", p.getString("tag",""));
        data.putString("hash", p.getString("hash",""));
        data.putInt("code", p.getInt("code",0));
        data.putLong("size", p.getLong("size",0));
        JobInfo.Builder job = new JobInfo.Builder(ID, new ComponentName(a, TelegaInstall.class))
                .setExtras(data).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
        if (Build.VERSION.SDK_INT >= 31) job.setExpedited(true);
        JobScheduler scheduler = (JobScheduler)a.getSystemService(JOB_SCHEDULER_SERVICE);
        try {
            if (scheduler.schedule(job.build()) == JobScheduler.RESULT_SUCCESS) {
                Toast.makeText(a, "Обновление загрузится в фоне", Toast.LENGTH_SHORT).show();
                return;
            }
        } catch (RuntimeException ignored) { }
        try {
            if (Build.VERSION.SDK_INT >= 31) job.setExpedited(false);
            if (scheduler.schedule(job.build()) == JobScheduler.RESULT_SUCCESS) return;
        } catch (RuntimeException ignored) { }
        fail(a, "Android не смог запустить загрузку. Повтори попытку.");
    }

    @Override public boolean onStartJob(JobParameters params) {
        stopped.set(false);
        new Thread(() -> {
            try {
                download(params.getExtras());
            } catch (Exception e) {
                if (!stopped.get()) fail(this, e instanceof InstallError ? e.getMessage()
                        : "Не удалось загрузить обновление. Проверь сеть и свободное место.");
            } finally {
                ui.post(() -> { if (!stopped.get()) jobFinished(params, false); });
            }
        }, "Telega APK").start();
        return true;
    }

    @Override public boolean onStopJob(JobParameters params) {
        stopped.set(true);
        return true;
    }

    private static class InstallError extends IOException {
        InstallError(String message) { super(message); }
    }

    private void download(PersistableBundle data) throws Exception {
        String tag = data.getString("tag","");
        long size = data.getLong("size");
        int code = data.getInt("code");
        if (!tag.matches("telega-build-[0-9]+") || size <= 0 || size > 512L*1024*1024 ||
                !getPackageName().equals("org.telega.messenger") ||
                code <= getPackageManager().getPackageInfo(getPackageName(), 0).versionCode)
            throw new InstallError("Эта версия уже установлена или данные обновления устарели.");
        if (getFilesDir().getUsableSpace() < size + 128L*1024*1024)
            throw new InstallError("Недостаточно места для обновления. Освободи память и повтори попытку.");
        PackageInstaller installer = getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams options = new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        options.setAppPackageName(getPackageName());
        options.setSize(size);
        if (Build.VERSION.SDK_INT >= 31)
            options.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        int sessionId = installer.createSession(options);
        boolean committed = false;
        try (PackageInstaller.Session session = installer.openSession(sessionId)) {
            HttpURLConnection conn = (HttpURLConnection)new URL(BASE + tag + "/Telega.apk").openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long total = 0;
            int last = -1;
            try {
                if (conn.getResponseCode() != 200) throw new InstallError("GitHub вернул ошибку " + conn.getResponseCode());
                try (InputStream in = conn.getInputStream(); OutputStream out = session.openWrite("base.apk",0,size)) {
                    byte[] buffer = new byte[131072];
                    int n;
                    while ((n = in.read(buffer)) != -1) {
                        if (stopped.get()) return;
                        total += n;
                        if (total > size) throw new InstallError("Неверный размер APK.");
                        digest.update(buffer,0,n);
                        out.write(buffer,0,n);
                        int percent = (int)(100*total/size);
                        if (percent / 5 != last) {
                            last = percent / 5;
                            notifyStatus(this, "Загрузка Telega", percent, null);
                            session.setStagingProgress(percent/100f);
                        }
                    }
                    session.fsync(out);
                }
            } finally { conn.disconnect(); }
            String hex = new java.math.BigInteger(1,digest.digest()).toString(16);
            while (hex.length() < 64) hex = "0" + hex;
            if (total != size || !hex.equals(data.getString("hash")))
                throw new InstallError("APK повреждён. Установка отменена, повтори загрузку.");
            if (stopped.get()) return;
            Intent result = new Intent(this, Result.class).setAction(CHANNEL);
            PendingIntent callback = PendingIntent.getBroadcast(this,sessionId,result,
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
            notifyStatus(this,"Android проверяет обновление", -1, null);
            session.commit(callback.getIntentSender());
            committed = true;
        } finally {
            if (!committed) installer.abandonSession(sessionId);
        }
    }

    private static void notifyStatus(Context c, String text, int progress, Intent intent) {
        try {
            NotificationManager nm = (NotificationManager)c.getSystemService(NOTIFICATION_SERVICE);
            Notification.Builder b = new Notification.Builder(c);
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Установка Telega",NotificationManager.IMPORTANCE_DEFAULT));
                b.setChannelId(CHANNEL);
            }
            b.setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle(text).setOnlyAlertOnce(true);
            if (progress >= 0) b.setProgress(100,progress,false).setContentText(progress + "%");
            if (intent != null) b.setAutoCancel(true).setContentIntent(PendingIntent.getActivity(c,ID,intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            nm.notify(ID,b.build());
        } catch (RuntimeException ignored) { }
    }

    private static void fail(Context c, String error) {
        notifyStatus(c,error,-1,new Intent(c,LaunchActivity.class));
        ui.post(() -> {
            TelegaUpdates.retry();
            if (TelegaUpdates.foreground() != null) Toast.makeText(c,error,Toast.LENGTH_LONG).show();
            else prefs(c).edit().putString("error",error).apply();
        });
    }

    public static final class Result extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            if (!CHANNEL.equals(i.getAction())) return;
            int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent action = i.getParcelableExtra(Intent.EXTRA_INTENT);
                if (action == null) { fail(c,"Android не открыл установщик."); return; }
                confirmation = action;
                notifyStatus(c,"Подтверди установку Telega", -1,action);
                Activity a = TelegaUpdates.foreground();
                if (a != null) resume(a);
            } else if (status == PackageInstaller.STATUS_SUCCESS) {
                confirmation = null;
                ((NotificationManager)c.getSystemService(NOTIFICATION_SERVICE)).cancel(ID);
            } else {
                confirmation = null;
                String reason;
                switch (status) {
                    case PackageInstaller.STATUS_FAILURE_STORAGE: reason = "Недостаточно места"; break;
                    case PackageInstaller.STATUS_FAILURE_CONFLICT: reason = "Конфликт пакета или подписи"; break;
                    case PackageInstaller.STATUS_FAILURE_BLOCKED: reason = "Установка запрещена системой"; break;
                    case PackageInstaller.STATUS_FAILURE_ABORTED: reason = "Установка отменена"; break;
                    case PackageInstaller.STATUS_FAILURE_INVALID: reason = "Android отклонил APK"; break;
                    case PackageInstaller.STATUS_FAILURE_INCOMPATIBLE: reason = "Несовместимо с устройством"; break;
                    default: reason = "Ошибка установки";
                }
                fail(c,reason + " (Android " + status + ")");
            }
        }
    }
}
