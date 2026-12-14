package org.telegram.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.TelegaLocalBypassProxy;
import org.telegram.messenger.TelegaSettings;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;

/** Settings for Telega's in-process local Telegram unblock proxy. */
public class TelegaLocalBypassSettingsActivity extends BaseFragment {
    private static final int MATCH = LinearLayout.LayoutParams.MATCH_PARENT;
    private static final int WRAP = LinearLayout.LayoutParams.WRAP_CONTENT;

    private TextCheckCell toggle, cloud;
    private int revision;
    private TextView connectButton;
    private TextView status;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("BETA • Подключение");
        actionBar.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        actionBar.setTitleColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        actionBar.setItemsColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), false);
        actionBar.setCastShadows(false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        fragmentView = root;

        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(false);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, AndroidUtilities.dp(8), 0, AndroidUtilities.dp(32));
        scroll.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        LinearLayout banner = new LinearLayout(context);
        banner.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF174379, 0xFF14647E});
        gradient.setCornerRadius(AndroidUtilities.dp(22));
        banner.setBackground(gradient);
        content.addView(banner, lp(MATCH, WRAP, 16, 8, 16, 8));
        TextView label = text("TELEGA   /   BETA", 12, 1f);
        label.setTextColor(0xFFA8EEFF);
        label.setTypeface(Typeface.DEFAULT_BOLD);
        banner.addView(label, lp(MATCH, WRAP, 20, 20, 20, 6));
        TextView title = text("Без VPN", 26, 1f);
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        banner.addView(title, lp(MATCH, WRAP, 20, 0, 20, 6));
        TextView lead = text("Выбери маршрут для сообщений и медиа. Остальные приложения продолжат работать как обычно.", 15, 1f);
        lead.setTextColor(0xFFE0F5FF);
        banner.addView(lead, lp(MATCH, WRAP, 20, 0, 20, 20));

        content.addView(sectionTitle("МАРШРУТ TELEGRAM"));
        LinearLayout card = newCard(context);
        content.addView(card, lp(MATCH, WRAP, 16, 0, 16, 0));
        cloud = new TextCheckCell(context);
        cloud.setTextAndCheck("Собственный сервер", false, true);
        cloud.setColorfullIcon(0xFFFF8126, R.drawable.telega_ic_wind);
        cloud.setOnClickListener(v -> selectRoute(true));
        card.addView(cloud, lp(MATCH, WRAP, 0, 0, 0, 0));
        toggle = new TextCheckCell(context);
        toggle.setTextAndCheck("Автовыбор", false, false);
        toggle.setColorfullIcon(0xFF3688F5, R.drawable.telega_ic_robot);
        toggle.setOnClickListener(v -> selectRoute(false));
        card.addView(toggle, lp(MATCH, WRAP, 0, 0, 0, 0));

        connectButton = new TextView(context);
        connectButton.setText("Проверить подключение");
        connectButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        connectButton.setTypeface(Typeface.DEFAULT_BOLD);
        connectButton.setGravity(Gravity.CENTER);
        connectButton.setTextColor(Color.WHITE);
        connectButton.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(13),
                AndroidUtilities.dp(16), AndroidUtilities.dp(13));
        GradientDrawable connectBackground = new GradientDrawable();
        connectBackground.setColor(0xFF3688F5);
        connectBackground.setCornerRadius(AndroidUtilities.dp(18));
        connectButton.setBackground(connectBackground);
        connectButton.setVisibility(TelegaSettings.isLocalBypassEnabled() ? View.VISIBLE : View.GONE);
        connectButton.setOnClickListener(v -> verify());
        card.addView(connectButton, lp(MATCH, WRAP, 12, 10, 12, 0));

        status = text(TelegaLocalBypassProxy.getStatusText(), 14, 0.66f);
        status.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(10),
                AndroidUtilities.dp(16), AndroidUtilities.dp(14));
        status.setLineSpacing(AndroidUtilities.dp(2), 1f);
        card.addView(status, lp(MATCH, WRAP, 0, 0, 0, 0));

        content.addView(sectionTitle("КАК ЭТО РАБОТАЕТ"));
        LinearLayout details = newCard(context);
        details.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(14),
                AndroidUtilities.dp(16), AndroidUtilities.dp(14));
        content.addView(details, lp(MATCH, WRAP, 16, 0, 16, 0));
        TextView description = text(
                "Собственный сервер передаёт зашифрованные сообщения и медиа через Cloudflare. Cloudflare видит IP-адрес и время подключения.\n\n" +
                "Автовыбор использует другие маршруты, включая сторонние серверы. Одновременно работает только один режим.\n\n" +
                "Выключи оба режима, чтобы вернуться к обычному подключению и прежним настройкам прокси.",
                14, 0.82f);
        description.setLineSpacing(AndroidUtilities.dp(3), 1f);
        details.addView(description, lp(MATCH, WRAP, 0, 0, 0, 0));

        TextView note = text(
                "Звонки, внешние сайты и некоторые файлы могут идти другим маршрутом или быть недоступны. Работоспособность зависит от сети.",
                13, 0.55f);
        note.setPadding(AndroidUtilities.dp(32), AndroidUtilities.dp(12),
                AndroidUtilities.dp(32), AndroidUtilities.dp(8));
        note.setLineSpacing(AndroidUtilities.dp(2), 1f);
        content.addView(note, lp(MATCH, WRAP, 0, 0, 0, 0));
        refresh();
        return fragmentView;
    }

    private void refresh() {
        boolean enabled = TelegaSettings.isLocalBypassEnabled();
        boolean own = TelegaSettings.useCloudflareRelay();
        cloud.setChecked(enabled && own);
        toggle.setChecked(enabled && !own);
        connectButton.setVisibility(enabled ? View.VISIBLE : View.GONE);
        connectButton.setEnabled(true);
        connectButton.setText("Проверить подключение");
        status.setText(enabled ? (own ? "Cloudflare • " : "Автовыбор • ") + TelegaLocalBypassProxy.getStatusText()
                : "Обычное подключение");
    }

    private void selectRoute(boolean own) {
        revision++;
        boolean enabled = TelegaSettings.isLocalBypassEnabled();
        boolean disable = enabled && own == TelegaSettings.useCloudflareRelay();
        if (disable) TelegaLocalBypassProxy.setEnabled(false);
        else if (enabled) TelegaLocalBypassProxy.stop();
        TelegaSettings.setCloudflareRelay(!disable && own);
        boolean ok = disable || TelegaLocalBypassProxy.setEnabled(true);
        refresh();
        if (!ok) status.setText("Не удалось запустить прокси. Прежние настройки восстановлены.");
        else if (!disable) verify();
    }

    private void verify() {
        final int request = ++revision;
        final int port = TelegaLocalBypassProxy.ensureRunning();
        if (port <= 0) {
            status.setText("Не удалось запустить прокси. Выключи режим и попробуй снова.");
            return;
        }
        connectButton.setEnabled(false);
        connectButton.setText("Проверяем…");
        status.setText("Проверяем соединение с Telegram");
        TelegaLocalBypassProxy.checkLocalEndpoint(port, elapsed -> {
            if (request != revision || status == null) return;
            refresh();
            if (elapsed <= 0) {
                status.setText("Сервер не ответил. Выбери другой маршрут или выключи режим.");
                return;
            }
            int state = org.telegram.tgnet.ConnectionsManager.getInstance(currentAccount).getConnectionState();
            boolean online = state == org.telegram.tgnet.ConnectionsManager.ConnectionStateConnected
                    || state == org.telegram.tgnet.ConnectionsManager.ConnectionStateUpdating;
            status.setText((TelegaSettings.useCloudflareRelay() ? "Cloudflare" : "Автовыбор")
                    + " • Сервер ответил за " + elapsed + " мс" +
                    (online ? "\nTelegram подключён" : "\nОжидаем подключения Telegram"));
        });
        AndroidUtilities.runOnUIThread(() -> {
            if (request == revision && status != null && !connectButton.isEnabled()) {
                revision++;
                refresh();
                status.setText("Время проверки истекло. Попробуй снова.");
            }
        }, 20000);
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        revision++;
        cloud = null;
        toggle = null;
        connectButton = null;
        status = null;
    }

    private static LinearLayout newCard(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        background.setCornerRadius(AndroidUtilities.dp(18));
        card.setBackground(background);
        return card;
    }

    private static LinearLayout.LayoutParams lp(int width, int height,
                                                 int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.setMargins(AndroidUtilities.dp(left), AndroidUtilities.dp(top),
                AndroidUtilities.dp(right), AndroidUtilities.dp(bottom));
        return params;
    }

    private static TextView sectionTitle(String value) {
        TextView view = new TextView(org.telegram.messenger.ApplicationLoader.applicationContext);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText3));
        view.setPadding(AndroidUtilities.dp(32), AndroidUtilities.dp(10),
                AndroidUtilities.dp(32), AndroidUtilities.dp(8));
        return view;
    }

    private static TextView text(String value, int sizeDp, float alpha) {
        TextView view = new TextView(org.telegram.messenger.ApplicationLoader.applicationContext);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeDp);
        view.setTextColor(Theme.multAlpha(
                Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), alpha));
        return view;
    }

}
