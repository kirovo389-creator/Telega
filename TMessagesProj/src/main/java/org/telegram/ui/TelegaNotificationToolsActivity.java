package org.telegram.ui;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

public final class TelegaNotificationToolsActivity extends BaseFragment {
    private static final String PREVIEW_CHANNEL = "telega_local_notification_preview";
    private static final String PREVIEW_TAG = "telega_notification_tools";
    private NotificationManager manager;
    private LinearLayout rows;

    @Override public android.view.View createView(Context context) {
        manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(context.getString(R.string.TelegaNotifyTools));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        rows = new LinearLayout(context);
        rows.setOrientation(LinearLayout.VERTICAL);
        int inset = AndroidUtilities.dp(16);
        rows.setPaddingRelative(inset, inset, inset, inset);
        scroll.addView(rows);
        fragmentView = scroll;
        refresh();
        return scroll;
    }

    @Override public void onResume() {
        super.onResume();
        if (rows != null) refresh();
    }

    private void refresh() {
        Context c = rows.getContext();
        rows.removeAllViews();
        label(c.getString(R.string.TelegaNotifyIntro));
        label(c.getString(R.string.TelegaNotifyPermission) + ": " + state(enabled()));
        button(R.string.TelegaNotifyPermission, () -> {
            if (Build.VERSION.SDK_INT >= 26) {
                open(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName()));
            } else {
                open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", c.getPackageName(), null)));
            }
        });
        if (Build.VERSION.SDK_INT >= 26 && manager != null) {
            for (NotificationChannel channel : manager.getNotificationChannels()) {
                final String id = channel.getId();
                // Channel labels may contain chat titles. Never export them in diagnostics.
                addButton(c.getString(R.string.TelegaNotifyChannel, channel.getName(),
                        state(channel.getImportance() != NotificationManager.IMPORTANCE_NONE)),
                        () -> open(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName())
                                .putExtra(Settings.EXTRA_CHANNEL_ID, id)));
            }
        }
        button(R.string.TelegaNotifyTest, this::preview);
        button(R.string.TelegaNotifyCopy, this::copyDiagnostics);
        label(c.getString(R.string.TelegaNotifyBattery) + ": " + batterySummary());
        button(R.string.TelegaNotifyBatterySettings, () -> open(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
        button(R.string.TelegaNotifyHistory, () -> {
            if (Build.VERSION.SDK_INT >= 30) open(new Intent("android.settings.NOTIFICATION_HISTORY"));
            else message(R.string.TelegaNotifyUnavailable);
        });
        label(c.getString(R.string.TelegaNotifyDnd) + ": " + dnd());
        button(R.string.TelegaNotifyDnd, () -> open(new Intent("android.settings.ZEN_MODE_SETTINGS")));
        button(R.string.TelegaNotifyAccount, () -> {
            if (UserConfig.getInstance(currentAccount).isClientActivated()) {
                NotificationsSettingsActivity page = new NotificationsSettingsActivity();
                page.setCurrentAccount(currentAccount);
                presentFragment(page);
            } else message(R.string.TelegaNotifySignIn);
        });
    }

    private void preview() {
        Activity a = getParentActivity();
        if (a == null || manager == null) return;
        if (!enabled()) { message(R.string.TelegaNotifyPermission); return; }
        try {
            Notification.Builder note;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel channel = new NotificationChannel(PREVIEW_CHANNEL,
                        a.getString(R.string.TelegaNotifyTest), NotificationManager.IMPORTANCE_LOW);
                channel.setShowBadge(false);
                manager.createNotificationChannel(channel);
                NotificationChannel configured = manager.getNotificationChannel(PREVIEW_CHANNEL);
                if (configured == null || configured.getImportance() == NotificationManager.IMPORTANCE_NONE) {
                    message(R.string.TelegaNotifyTestBlocked);
                    return;
                }
                note = new Notification.Builder(a, PREVIEW_CHANNEL).setTimeoutAfter(20000);
            } else {
                note = new Notification.Builder(a).setPriority(Notification.PRIORITY_LOW);
            }
            manager.notify(PREVIEW_TAG, 817, note.setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle(a.getString(R.string.TelegaNotifyTest))
                    .setContentText(a.getString(R.string.TelegaNotifyTestBody))
                    .setOnlyAlertOnce(true).setColor(Color.GRAY).setAutoCancel(true).build());
            refresh();
        } catch (SecurityException e) {
            message(R.string.TelegaNotifyPermission);
        }
    }

    private void copyDiagnostics() {
        Context c = rows.getContext();
        ClipboardManager clipboard = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) return;
        int count = 0, blocked = 0;
        if (Build.VERSION.SDK_INT >= 26 && manager != null) {
            for (NotificationChannel ch : manager.getNotificationChannels()) {
                count++;
                if (ch.getImportance() == NotificationManager.IMPORTANCE_NONE) blocked++;
            }
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("Telega diagnostics",
                "Telega notification diagnostics\nAndroid API: " + Build.VERSION.SDK_INT +
                "\nNotification permission: " + enabled() + "\nChannels: " + count +
                " (disabled: " + blocked + ")\nBattery: " + batterySummary() +
                "\nDo Not Disturb: " + dnd() + "\nServer delivery: not tested"));
        message(R.string.TelegaNotifyCopied);
    }

    private boolean enabled() {
        return manager != null && (Build.VERSION.SDK_INT < 24 || manager.areNotificationsEnabled());
    }

    private String state(boolean enabled) {
        return rows.getContext().getString(enabled ? R.string.TelegaNotifyOn : R.string.TelegaNotifyOff);
    }

    private String batterySummary() {
        Context c = rows.getContext();
        PowerManager power = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        ActivityManager activity = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        boolean exempt = power != null && power.isIgnoringBatteryOptimizations(c.getPackageName());
        String restricted = Build.VERSION.SDK_INT >= 28 && activity != null
                ? state(activity.isBackgroundRestricted()) : c.getString(R.string.TelegaNotifyUnknown);
        return c.getString(R.string.TelegaNotifyBatteryStatus, state(exempt), restricted);
    }

    private String dnd() {
        int value = manager == null ? NotificationManager.INTERRUPTION_FILTER_UNKNOWN : manager.getCurrentInterruptionFilter();
        if (value == NotificationManager.INTERRUPTION_FILTER_UNKNOWN) return rows.getContext().getString(R.string.TelegaNotifyUnknown);
        return state(value != NotificationManager.INTERRUPTION_FILTER_ALL);
    }

    private void open(Intent intent) {
        Activity a = getParentActivity();
        if (a == null) return;
        try { a.startActivity(intent); }
        catch (android.content.ActivityNotFoundException | SecurityException e) { message(R.string.TelegaNotifyUnavailable); }
    }

    private void message(int id) {
        if (getParentActivity() != null) Toast.makeText(getParentActivity(), id, Toast.LENGTH_SHORT).show();
    }

    private void label(String text) {
        TextView view = new TextView(rows.getContext());
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        view.setTextSize(15);
        view.setText(text);
        view.setPadding(0, AndroidUtilities.dp(12), 0, AndroidUtilities.dp(8));
        rows.addView(view);
    }

    private void button(int id, Runnable action) {
        addButton(rows.getContext().getString(id), action);
    }

    private void addButton(String text, Runnable action) {
        Button button = new Button(rows.getContext());
        button.setAllCaps(false);
        button.setText(text);
        button.setOnClickListener(v -> action.run());
        rows.addView(button, new LinearLayout.LayoutParams(-1, -2));
    }
}
