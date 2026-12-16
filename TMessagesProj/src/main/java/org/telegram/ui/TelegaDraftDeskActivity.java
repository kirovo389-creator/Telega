package org.telegram.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PersistableBundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public final class TelegaDraftDeskActivity extends BaseFragment {
    private List<TelegaDraftDeskStore.Entry> items = new ArrayList<>();
    private SharedPreferences prefs;
    private LinearLayout results;
    private Button categories;
    private String category;
    private String query = "";
    private boolean pinned;

    @Override public View createView(Context context) {
        actionBar.setTitle(t(R.string.telega_desk_title));
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        prefs = context.getSharedPreferences("telega_draft_desk", Context.MODE_PRIVATE);
        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        LinearLayout page = column(context);
        scroll.addView(page);
        fragmentView = scroll;
        label(page, t(R.string.telega_desk_intro));
        try {
            String saved = prefs.getString("templates", null);
            if (saved != null) items = TelegaDraftDeskStore.decode(saved);
        } catch (Exception ex) {
            label(page, t(R.string.telega_desk_store_error));
            return scroll;
        }
        EditText search = field(page, R.string.telega_desk_search, "", 128, false);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                if (results != null) refresh();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        categories = button(page, t(R.string.telega_desk_all), this::chooseCategory);
        CheckBox favorites = new CheckBox(context);
        favorites.setText(t(R.string.telega_desk_favorites));
        favorites.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        favorites.setOnCheckedChangeListener((view, checked) -> { pinned = checked; refresh(); });
        page.addView(favorites);
        button(page, t(R.string.telega_desk_add), () -> edit(null, false));
        button(page, t(R.string.telega_desk_import), this::importBundle);
        button(page, t(R.string.telega_desk_export), () -> {
            try { copy(TelegaDraftDeskStore.encode(items)); }
            catch (Exception ex) { notice(R.string.telega_desk_store_error); }
        });
        results = new LinearLayout(context);
        results.setOrientation(LinearLayout.VERTICAL);
        page.addView(results);
        refresh();
        return scroll;
    }

    private void refresh() {
        categories.setText(category == null ? t(R.string.telega_desk_all) : groupName(category));
        results.removeAllViews();
        List<TelegaDraftDeskStore.Entry> displayed = TelegaDraftDeskStore.filter(items, category, query, pinned);
        if (displayed.isEmpty()) label(results, t(R.string.telega_desk_empty));
        for (TelegaDraftDeskStore.Entry entry : displayed) {
            button(results, entry.title + "\n" + groupName(entry.category) + (entry.pinned ? " ★" : ""), () -> detail(entry));
        }
    }

    private String groupName(String group) {
        return group.isEmpty() ? t(R.string.telega_desk_uncategorized) : group;
    }

    private void chooseCategory() {
        if (getParentActivity() == null) return;
        TreeSet<String> distinct = new TreeSet<>();
        for (TelegaDraftDeskStore.Entry entry : items) distinct.add(entry.category);
        List<String> groups = new ArrayList<>(distinct);
        CharSequence[] names = new CharSequence[groups.size() + 1];
        names[0] = t(R.string.telega_desk_all);
        for (int i = 0; i < groups.size(); i++) names[i + 1] = groupName(groups.get(i));
        new AlertDialog.Builder(getParentActivity()).setTitle(t(R.string.telega_desk_category))
                .setItems(names, (d, index) -> { category = index == 0 ? null : groups.get(index - 1); refresh(); }).show();
    }

    private void detail(TelegaDraftDeskStore.Entry entry) {
        if (getParentActivity() == null) return;
        CharSequence[] actions = {t(R.string.telega_desk_action), t(R.string.telega_desk_edit), t(R.string.telega_desk_clone),
                t(entry.pinned ? R.string.telega_desk_unpin : R.string.telega_desk_pin), t(R.string.telega_desk_remove)};
        new AlertDialog.Builder(getParentActivity()).setTitle(entry.title).setItems(actions, (d, index) -> {
            if (index == 0) fill(entry);
            else if (index == 1) edit(entry, false);
            else if (index == 2) edit(entry, true);
            else if (index == 3) {
                List<TelegaDraftDeskStore.Entry> changed = new ArrayList<>(items);
                changed.set(items.indexOf(entry), entry.withPin(!entry.pinned));
                persist(changed);
            } else if (index == 4) {
                new AlertDialog.Builder(getParentActivity()).setTitle(t(R.string.telega_desk_remove))
                        .setMessage(t(R.string.telega_desk_remove_confirm))
                        .setNegativeButton(t(R.string.telega_desk_cancel), null)
                        .setPositiveButton(t(R.string.telega_desk_remove), (confirm, which) -> {
                            List<TelegaDraftDeskStore.Entry> changed = new ArrayList<>(items);
                            changed.remove(entry);
                            persist(changed);
                        }).show();
            }
        }).show();
    }

    private void edit(TelegaDraftDeskStore.Entry entry, boolean clone) {
        Context context = getParentActivity();
        if (context == null) return;
        if ((entry == null || clone) && items.size() >= TelegaDraftDeskStore.MAX_ITEMS) {
            notice(R.string.telega_desk_full); return;
        }
        LinearLayout form = column(context);
        String title = entry == null ? "" : entry.title;
        if (clone) title = title + " (" + t(R.string.telega_desk_copy_suffix) + ")";
        EditText name = field(form, R.string.telega_desk_label, title, TelegaDraftDeskStore.MAX_TITLE, false);
        EditText group = field(form, R.string.telega_desk_category, entry == null ? "" : entry.category,
                TelegaDraftDeskStore.MAX_CATEGORY, false);
        EditText body = field(form, R.string.telega_desk_body, entry == null ? "" : entry.body,
                TelegaDraftDeskStore.MAX_BODY, true);
        button(form, t(R.string.telega_desk_save), () -> {
            try {
                TelegaDraftDeskStore.Entry updated = new TelegaDraftDeskStore.Entry(value(name), value(group),
                        value(body), entry != null && !clone && entry.pinned);
                List<TelegaDraftDeskStore.Entry> changed = new ArrayList<>(items);
                if (entry == null || clone) changed.add(updated);
                else changed.set(items.indexOf(entry), updated);
                if (persist(changed)) editDialogDismiss(form);
            } catch (IllegalArgumentException ex) { notice(R.string.telega_desk_invalid); }
        });
        showForm(form, entry == null ? R.string.telega_desk_add : clone ? R.string.telega_desk_clone : R.string.telega_desk_edit);
    }

    private void fill(TelegaDraftDeskStore.Entry entry) {
        Context context = getParentActivity();
        if (context == null) return;
        LinearLayout form = column(context);
        Map<String, EditText> fields = new LinkedHashMap<>();
        for (String token : TelegaDraftDeskStore.fields(entry.body)) {
            label(form, token);
            EditText input = field(form, 0, "", 512, false);
            input.setHint(token);
            fields.put(token, input);
        }
        LinearLayout result = column(context);
        Runnable preview = () -> {
            result.removeAllViews();
            Map<String, String> values = new LinkedHashMap<>();
            for (Map.Entry<String, EditText> field : fields.entrySet()) values.put(field.getKey(), value(field.getValue()));
            try {
                String output = TelegaDraftDeskStore.fill(entry, values);
                label(result, output).setTextIsSelectable(true);
                button(result, t(R.string.telega_desk_editable), () -> copy(output));
            } catch (IllegalArgumentException ex) { notice(R.string.telega_desk_fill_error); }
        };
        button(form, t(R.string.telega_desk_preview), preview);
        form.addView(result);
        if (fields.isEmpty()) preview.run();
        showForm(form, R.string.telega_desk_action);
    }

    private void importBundle() {
        Context context = getParentActivity();
        if (context == null) return;
        LinearLayout form = column(context);
        EditText data = field(form, R.string.telega_desk_imp_hint, "", TelegaDraftDeskStore.MAX_BUNDLE + 1, true);
        button(form, t(R.string.telega_desk_import), () -> {
            try {
                if (persist(TelegaDraftDeskStore.merge(items, TelegaDraftDeskStore.decode(value(data))))) {
                    editDialogDismiss(form);
                    notice(R.string.telega_desk_imp_done);
                }
            } catch (Exception ex) { notice(R.string.telega_desk_imp_error); }
        });
        showForm(form, R.string.telega_desk_import);
    }

    private boolean persist(List<TelegaDraftDeskStore.Entry> changed) {
        try {
            String data = TelegaDraftDeskStore.encode(changed);
            prefs.edit().putString("templates", data).apply();
            items = changed;
            if (category != null) {
                boolean exists = false;
                for (TelegaDraftDeskStore.Entry item : items) if (category.equals(item.category)) { exists = true; break; }
                if (!exists) category = null;
            }
            refresh();
            return true;
        } catch (Exception ex) {
            notice(R.string.telega_desk_store_error);
            return false;
        }
    }

    private void showForm(LinearLayout form, int title) {
        ScrollView scroll = new ScrollView(form.getContext());
        scroll.addView(form);
        AlertDialog dialog = new AlertDialog.Builder(getParentActivity()).setTitle(t(title)).setView(scroll)
                .setNegativeButton(t(R.string.telega_desk_cancel), null).create();
        form.setTag(dialog);
        dialog.show();
    }

    private static void editDialogDismiss(LinearLayout form) {
        if (form.getTag() instanceof AlertDialog) ((AlertDialog) form.getTag()).dismiss();
    }

    private void copy(String text) {
        if (getParentActivity() == null) return;
        ClipboardManager clipboard = (ClipboardManager) getParentActivity().getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) { notice(R.string.telega_desk_clipboard_error); return; }
        ClipData clip = ClipData.newPlainText(t(R.string.telega_desk_title), text);
        if (Build.VERSION.SDK_INT >= 24) {
            PersistableBundle extras = new PersistableBundle();
            extras.putBoolean("android.content.extra.IS_SENSITIVE", true);
            clip.getDescription().setExtras(extras);
        }
        try { clipboard.setPrimaryClip(clip); notice(R.string.telega_desk_copied); }
        catch (RuntimeException ex) { notice(R.string.telega_desk_clipboard_error); }
    }

    private static String value(EditText input) { return input.getText().toString(); }
    private static String t(int id) { return org.telegram.messenger.LocaleController.getString(id); }
    private void notice(int id) {
        if (getParentActivity() != null) Toast.makeText(getParentActivity(), t(id), Toast.LENGTH_SHORT).show();
    }

    private static LinearLayout column(Context context) {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        int p = AndroidUtilities.dp(16);
        view.setPadding(p, p, p, p);
        return view;
    }

    private static EditText field(LinearLayout parent, int hint, String text, int limit, boolean multiline) {
        EditText input = new EditText(parent.getContext());
        input.setSingleLine(!multiline);
        if (multiline) { input.setMinLines(3); input.setMaxLines(6); }
        input.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        input.setFilters(new InputFilter[] { new InputFilter.LengthFilter(limit) });
        if (hint != 0) input.setHint(t(hint));
        input.setText(text);
        parent.addView(input);
        return input;
    }

    private static TextView label(LinearLayout parent, String text) {
        TextView view = new TextView(parent.getContext());
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        view.setText(text);
        parent.addView(view);
        return view;
    }

    private static Button button(LinearLayout parent, String text, Runnable click) {
        Button view = new Button(parent.getContext());
        view.setText(text);
        view.setAllCaps(false);
        view.setOnClickListener(v -> click.run());
        parent.addView(view);
        return view;
    }
}
