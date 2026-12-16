package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PluginManagerActivity extends BaseFragment {
    private static final int PICK_PLUGIN = 7401;
    private static final int LEGACY_LIMIT = 1024 * 1024;
    private static final int MAX_FILES = 32;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final TelegaPluginActions BUILTIN = new TelegaPluginActions(
            "builtin_text", "Редактор текста", "Очистка, регистр и нумерация строк.", "Telega", "1.0",
            TelegaPluginActions.OPERATIONS);

    private LinearLayout list;
    private File directory;
    private SharedPreferences preferences;
    private boolean destroyed, importing;
    private int generation;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Плагины Telega");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        Context app = context.getApplicationContext();
        directory = new File(app.getFilesDir(), "telega_plugins");
        preferences = app.getSharedPreferences("telega_plugins_ui", Context.MODE_PRIVATE);
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        list = column(context);
        list.setPadding(dp(16), dp(12), dp(16), dp(16));
        scroll.addView(list);
        fragmentView = scroll;
        refresh();
        return fragmentView;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!destroyed && list != null) refresh();
    }

    @Override
    public void clearViews() {
        ++generation;
        list = null;
        super.clearViews();
    }

    @Override
    public void onFragmentDestroy() {
        destroyed = true;
        super.onFragmentDestroy();
    }

    private void refresh() {
        if (destroyed || list == null) return;
        final int request = ++generation;
        list.removeAllViews();
        LinearLayout intro = card();
        text(intro, "Локальные инструменты", 22, true);
        text(intro, "Ничего не отправляется из приложения. Python-файлы можно хранить, но они никогда не запускаются.", 14, false);
        button(intro, importing ? "Импорт…" : "Импортировать файл", () -> {
            if (importing) return;
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            try { startActivityForResult(intent, PICK_PLUGIN); }
            catch (RuntimeException e) { toast("Не удалось открыть выбор файла"); }
        });
        text(list, "Встроенные", 15, true);
        addPlugin(BUILTIN, null);
        text(list, "Установленные", 15, true);
        WORKER.execute(() -> {
            ArrayList<Entry> entries = new ArrayList<>();
            File[] files = directory.listFiles((dir, name) -> name.endsWith(".plugin") || name.endsWith(TelegaPluginActions.EXTENSION));
            if (files != null) {
                Arrays.sort(files, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
                for (int i = 0; i < Math.min(files.length, MAX_FILES); i++) {
                    File file = files[i];
                    try (InputStream input = new FileInputStream(file)) {
                        boolean legacy = file.getName().endsWith(".plugin");
                        byte[] bytes = read(input, legacy ? LEGACY_LIMIT : TelegaPluginActions.LIMIT);
                        String source = legacy ? new String(bytes, StandardCharsets.UTF_8) : TelegaPluginActions.decode(bytes);
                        entries.add(new Entry(file, legacy ? legacy(source) : TelegaPluginActions.parse(source), legacy));
                    } catch (Exception e) {
                        entries.add(new Entry(file, null, false));
                    }
                }
            }
            AndroidUtilities.runOnUIThread(() -> {
                if (destroyed || generation != request) return;
                if (entries.isEmpty()) text(list, "Импортированных файлов пока нет.", 14, false);
                for (Entry entry : entries) {
                    if (entry.plugin != null && !entry.legacy) addPlugin(entry.plugin, entry.file);
                    else {
                        LinearLayout card = card();
                        text(card, entry.plugin == null ? entry.file.getName() : entry.plugin.name, 17, true);
                        text(card, entry.legacy ? "Локальный Python-файл · хранится без запуска" : "Некорректный манифест · не активирован", 13, false);
                        if (entry.plugin != null) details(card, entry.plugin);
                        removeButton(card, entry.file, null);
                    }
                }
            });
        });
    }

    private void addPlugin(TelegaPluginActions plugin, File file) {
        LinearLayout card = card();
        text(card, plugin.name, 18, true);
        text(card, (file == null ? "Встроенный" : "Импортирован с устройства · не проверен Telega")
                + "\nРазрешения: только текст, введённый вручную", 13, false);
        details(card, plugin);
        Switch enabled = new Switch(card.getContext());
        enabled.setText("Включён");
        enabled.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        enabled.setMinHeight(dp(48));
        enabled.setChecked(preferences.getBoolean(plugin.id, file == null));
        card.addView(enabled);
        LinearLayout actions = column(card.getContext());
        for (String action : plugin.actions) button(actions, TelegaPluginActions.label(action), () -> openAction(action));
        card.addView(actions);
        actions.setVisibility(enabled.isChecked() ? View.VISIBLE : View.GONE);
        enabled.setOnCheckedChangeListener((view, checked) -> {
            preferences.edit().putBoolean(plugin.id, checked).apply();
            actions.setVisibility(checked ? View.VISIBLE : View.GONE);
        });
        if (file != null) removeButton(card, file, plugin.id);
    }

    private void openAction(String action) {
        Activity activity = getParentActivity();
        if (activity == null) return;
        LinearLayout box = column(activity);
        box.setPadding(dp(20), 0, dp(20), 0);
        EditText input = new EditText(activity);
        input.setHint("Введите или вставьте текст");
        input.setFilters(new android.text.InputFilter[]{ new android.text.InputFilter.LengthFilter(TelegaPluginActions.MAX_INPUT) });
        input.setMaxLines(5);
        box.addView(input);
        new android.app.AlertDialog.Builder(activity).setTitle(TelegaPluginActions.label(action))
                .setView(box).setNegativeButton("Отмена", null)
                .setPositiveButton("Результат", (dialog, which) -> {
                    String result = TelegaPluginActions.apply(action, input.getText().toString());
                    new android.app.AlertDialog.Builder(activity).setTitle("Результат")
                            .setMessage(result).setNegativeButton("Закрыть", null)
                            .setPositiveButton("Копировать", (d, w) -> {
                                ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                                if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText("Telega", result));
                            }).show();
                }).show();
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (requestCode != PICK_PLUGIN || resultCode != Activity.RESULT_OK || data == null || data.getData() == null || importing) return;
        Activity activity = getParentActivity();
        if (activity == null) return;
        final Context app = activity.getApplicationContext();
        final Uri uri = data.getData();
        importing = true;
        refresh();
        WORKER.execute(() -> {
            String result;
            try {
                String filename = displayName(app, uri).toLowerCase(Locale.ROOT);
                final boolean legacy = filename.endsWith(".plugin");
                if (!legacy && !filename.endsWith(TelegaPluginActions.EXTENSION)) {
                    throw new IllegalArgumentException("Выберите .telega-plugin или .plugin");
                }
                final byte[] bytes;
                try (InputStream input = app.getContentResolver().openInputStream(uri)) {
                    bytes = read(input, legacy ? LEGACY_LIMIT : TelegaPluginActions.LIMIT);
                }
                final String source = legacy ? new String(bytes, StandardCharsets.UTF_8) : TelegaPluginActions.decode(bytes);
                final TelegaPluginActions plugin = legacy ? legacy(source) : TelegaPluginActions.parse(source);
                if (!directory.isDirectory() && !directory.mkdirs()) throw new IllegalStateException("Нет локального хранилища");
                File[] files = directory.listFiles((d, n) -> n.endsWith(".plugin") || n.endsWith(TelegaPluginActions.EXTENSION));
                if (files == null || files.length >= MAX_FILES) throw new IllegalStateException("Достигнут лимит установок");
                File target = new File(directory, plugin.id + (legacy ? ".plugin" : TelegaPluginActions.EXTENSION));
                if (target.exists()) throw new IllegalArgumentException("ID уже установлен. Сначала удалите старый файл.");
                if (!legacy) preferences.edit().remove(plugin.id).apply();
                File pending = File.createTempFile("import-", ".tmp", directory);
                try {
                    try (java.io.FileOutputStream out = new java.io.FileOutputStream(pending)) { out.write(bytes); }
                    if (!pending.renameTo(target)) throw new IllegalStateException("Не удалось сохранить файл");
                } finally { pending.delete(); }
                result = legacy ? "Файл сохранён без запуска" : "Плагин установлен. Включите его вручную.";
            } catch (Exception e) {
                result = e instanceof IllegalArgumentException ? e.getMessage() : "Не удалось импортировать файл";
            }
            final String message = result;
            AndroidUtilities.runOnUIThread(() -> {
                importing = false;
                if (!destroyed) { toast(message); refresh(); }
            });
        });
    }

    private void removeButton(LinearLayout card, File file, String id) {
        button(card, "Удалить", () -> {
            Activity activity = getParentActivity();
            if (activity == null) return;
            new android.app.AlertDialog.Builder(activity).setTitle("Удалить локальный файл?")
                    .setNegativeButton("Отмена", null).setPositiveButton("Удалить", (d, w) -> WORKER.execute(() -> {
                        boolean removed = file.delete();
                        if (removed && id != null) preferences.edit().remove(id).apply();
                        AndroidUtilities.runOnUIThread(() -> {
                            if (!destroyed) { toast(removed ? "Файл удалён" : "Не удалось удалить файл"); refresh(); }
                        });
                    })).show();
        });
    }

    private static byte[] read(InputStream input, int limit) throws Exception {
        if (input == null) throw new IllegalArgumentException("Файл недоступен");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int n;
        while ((n = input.read(buffer)) != -1) {
            if (output.size() + n > limit) throw new IllegalArgumentException("Файл слишком большой");
            output.write(buffer, 0, n);
        }
        return output.toByteArray();
    }

    private static String displayName(Context context, Uri uri) {
        try (android.database.Cursor cursor = context.getContentResolver().query(uri,
                new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && cursor.getString(0) != null) return cursor.getString(0);
        } catch (RuntimeException ignored) { }
        String fallback = uri.getLastPathSegment();
        return fallback == null ? "" : fallback;
    }

    private static TelegaPluginActions legacy(String source) {
        String id = metadata(source, "__id__"), name = metadata(source, "__name__");
        if (!id.matches("[A-Za-z][A-Za-z0-9_-]{1,31}") || name.isEmpty()) {
            throw new IllegalArgumentException("Нет корректных __id__ и __name__");
        }
        return new TelegaPluginActions(id, name, metadata(source, "__description__"), metadata(source, "__author__"), metadata(source, "__version__"));
    }

    private static String metadata(String source, String key) {
        Matcher match = Pattern.compile("(?m)^[ \\t]*" + key + "[ \\t]*=[ \\t]*(['\"])([^\\r\\n]{0,240}?)\\1").matcher(source);
        return match.find() ? match.group(2).replaceAll("[\\p{Cc}\\p{Cf}]", "").trim() : "";
    }

    private LinearLayout card() {
        LinearLayout card = column(list.getContext());
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.setBackground(Theme.createRoundRectDrawable(dp(16), Theme.getColor(Theme.key_windowBackgroundWhite)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(10);
        list.addView(card, params);
        return card;
    }

    private void details(LinearLayout card, TelegaPluginActions plugin) {
        String info = plugin.id + (plugin.version.isEmpty() ? "" : " · " + plugin.version);
        if (!plugin.author.isEmpty()) info += "\nАвтор: " + plugin.author;
        if (!plugin.description.isEmpty()) info += "\n" + plugin.description;
        text(card, info, 13, false);
    }

    private static LinearLayout column(Context context) {
        LinearLayout parent = new LinearLayout(context);
        parent.setOrientation(LinearLayout.VERTICAL);
        return parent;
    }

    private static void text(LinearLayout parent, String value, int size, boolean heading) {
        TextView view = new TextView(parent.getContext());
        view.setText(value);
        view.setTextSize(size);
        view.setPadding(0, dp(4), 0, dp(4));
        view.setTextColor(Theme.getColor(heading ? Theme.key_windowBackgroundWhiteBlackText : Theme.key_windowBackgroundWhiteGrayText));
        if (heading) view.setTypeface(Typeface.DEFAULT_BOLD);
        parent.addView(view);
    }

    private static void button(LinearLayout parent, String value, Runnable action) {
        Button view = new Button(parent.getContext());
        view.setText(value);
        view.setAllCaps(false);
        view.setMinHeight(dp(48));
        view.setOnClickListener(v -> action.run());
        parent.addView(view);
    }

    private void toast(String message) {
        Activity activity = getParentActivity();
        if (activity != null) Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }

    private static final class Entry {
        final File file;
        final TelegaPluginActions plugin;
        final boolean legacy;
        Entry(File file, TelegaPluginActions plugin, boolean legacy) {
            this.file = file; this.plugin = plugin; this.legacy = legacy;
        }
    }
}
