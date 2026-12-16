package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.util.AtomicFile;
import android.net.Uri;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public final class TelegaQuickAccessActivity extends BaseFragment {
    private final ArrayList<TelegaQuickAccessModel.Entry> entries = new ArrayList<>();
    private AtomicFile store;
    private LinearLayout list;
    private Button tagButton;
    private String query = "", tag;

    @Override public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.TelegaQuickTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });

        LinearLayout root = column(context);
        root.setPadding(dp(16), dp(12), dp(16), dp(12));
        root.setBackgroundColor(color(Theme.key_windowBackgroundGray));
        fragmentView = root;
        long userId = getUserConfig().getClientUserId();
        if (userId == 0) {
            root.addView(label(context, getString(R.string.TelegaQuickSignIn), false));
            return root;
        }
        store = new AtomicFile(new File(context.getNoBackupFilesDir(), "telega_quick_access_" + userId + ".json"));
        load();

        EditText search = edit(context, R.string.TelegaQuickSearch, query, 100);
        root.setFocusableInTouchMode(true);
        root.addView(search);
        root.requestFocus();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                render();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        LinearLayout buttons = new LinearLayout(context);
        root.addView(buttons);
        addButton(buttons, R.string.TelegaQuickAdd, () -> editor(null));
        tagButton = addButton(buttons, R.string.TelegaQuickTags, this::chooseTag);
        addButton(buttons, R.string.TelegaQuickExport, this::share);
        ScrollView scroll = new ScrollView(context);
        list = column(context);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        render();
        return root;
    }

    private void load() {
        entries.clear();
        try {
            JSONArray array = new JSONArray(new String(store.readFully(), StandardCharsets.UTF_8));
            for (int i = 0; i < array.length() && entries.size() < TelegaQuickAccessModel.LIMIT; i++) {
                JSONObject o = array.optJSONObject(i);
                if (o == null) continue;
                String url = TelegaQuickAccessModel.address(o.optString("url"));
                if (url == null || TelegaQuickAccessModel.exists(entries, url, null)) continue;
                entries.add(new TelegaQuickAccessModel.Entry(url, o.optString("label", url),
                        o.optString("tag"), o.optBoolean("pinned")));
            }
        } catch (FileNotFoundException empty) {
            // No saved links yet.
        } catch (IOException | JSONException failure) {
            message(R.string.TelegaQuickStorageError);
        }
    }

    private void persist() {
        try {
            JSONArray array = new JSONArray();
            for (TelegaQuickAccessModel.Entry e : entries) array.put(new JSONObject()
                    .put("url", e.url).put("label", e.label).put("tag", e.tag).put("pinned", e.pinned));
            FileOutputStream output = null;
            try {
                output = store.startWrite();
                output.write(array.toString().getBytes(StandardCharsets.UTF_8));
                store.finishWrite(output);
            } catch (IOException failure) {
                if (output != null) store.failWrite(output);
                load();
                message(R.string.TelegaQuickStorageError);
            }
        } catch (JSONException impossible) { throw new IllegalStateException(impossible); }
        render();
    }

    private void render() {
        if (list == null || tagButton == null) return;
        Context context = list.getContext();
        list.removeAllViews();
        if (tag != null) {
            boolean found = false;
            for (TelegaQuickAccessModel.Entry entry : entries) if (tag.equalsIgnoreCase(entry.tag)) {
                found = true; break;
            }
            if (!found) tag = null;
        }
        tagButton.setText(tag == null ? getString(R.string.TelegaQuickTags) : tag);
        List<TelegaQuickAccessModel.Entry> shown = TelegaQuickAccessModel.visible(entries, query, tag);
        if (shown.isEmpty()) {
            list.addView(label(context, getString(entries.isEmpty() ? R.string.TelegaQuickEmpty
                    : R.string.TelegaQuickNoMatch), false));
            return;
        }
        for (TelegaQuickAccessModel.Entry e : shown) {
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12), dp(4), dp(4), dp(4));
            row.setBackground(Theme.createRoundRectDrawable(dp(12), color(Theme.key_windowBackgroundWhite)));
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
            rowLp.topMargin = dp(8);
            list.addView(row, rowLp);
            LinearLayout text = column(context);
            TextView title = label(context, (e.pinned ? "• " : "") + e.label, true);
            text.addView(title);
            text.addView(label(context, e.url + (e.tag.isEmpty() ? "" : "\n#" + e.tag), false));
            text.setMinimumHeight(dp(52));
            text.setGravity(Gravity.CENTER_VERTICAL);
            text.setFocusable(true);
            text.setOnClickListener(v -> open(e));
            row.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
            Button manage = new Button(context);
            manage.setText("⋮");
            manage.setContentDescription(getString(R.string.TelegaQuickManage));
            manage.setMinimumWidth(dp(48));
            manage.setOnClickListener(v -> manage(e));
            row.addView(manage, new LinearLayout.LayoutParams(-2, -2));
        }
    }

    private void editor(TelegaQuickAccessModel.Entry previous) {
        Context context = getParentActivity();
        if (context == null) return;
        if (previous == null && entries.size() >= TelegaQuickAccessModel.LIMIT) {
            message(R.string.TelegaQuickLimit); return;
        }
        LinearLayout fieldBox = column(context);
        fieldBox.setPadding(dp(20), 0, dp(20), dp(4));
        EditText url = edit(context, R.string.TelegaQuickUrl, previous == null ? "" : previous.url, 200);
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        EditText name = edit(context, R.string.TelegaQuickLabel, previous == null ? "" : previous.label, 80);
        EditText category = edit(context, R.string.TelegaQuickTag, previous == null ? "" : previous.tag, 24);
        fieldBox.addView(url);
        Button paste = new Button(context);
        paste.setText(getString(R.string.TelegaQuickPaste));
        paste.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = clipboard == null ? null : clipboard.getPrimaryClip();
            CharSequence selected = clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).getText();
            String address = selected == null || selected.length() > 200 ? null : TelegaQuickAccessModel.address(selected.toString());
            if (address == null) message(R.string.TelegaQuickInvalid);
            else { url.setText(address); url.setSelection(address.length()); }
        });
        fieldBox.addView(paste);
        fieldBox.addView(name);
        fieldBox.addView(category);
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(getString(previous == null ? R.string.TelegaQuickAdd : R.string.TelegaQuickEdit))
                .setView(fieldBox).setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(getString(R.string.TelegaQuickSave), null).create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String address = TelegaQuickAccessModel.address(url.getText().toString());
            if (address == null) { url.setError(getString(R.string.TelegaQuickInvalid)); return; }
            if (TelegaQuickAccessModel.exists(entries, address, previous)) {
                url.setError(getString(R.string.TelegaQuickDuplicate)); return;
            }
            String label = TelegaQuickAccessModel.clean(name.getText().toString());
            TelegaQuickAccessModel.Entry e = new TelegaQuickAccessModel.Entry(address,
                    label.isEmpty() ? address : label, TelegaQuickAccessModel.clean(category.getText().toString()),
                    previous != null && previous.pinned);
            if (previous == null) entries.add(e);
            else entries.set(entries.indexOf(previous), e);
            persist();
            dialog.dismiss();
        });
    }

    private void chooseTag() {
        Context context = getParentActivity();
        if (context == null) return;
        TreeSet<String> unique = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (TelegaQuickAccessModel.Entry e : entries) if (!e.tag.isEmpty()) unique.add(e.tag);
        ArrayList<String> tags = new ArrayList<>(unique);
        tags.add(0, getString(R.string.TelegaQuickAll));
        new AlertDialog.Builder(context).setTitle(getString(R.string.TelegaQuickTags))
                .setItems(tags.toArray(new String[0]), (d, which) -> {
                    tag = which == 0 ? null : tags.get(which);
                    render();
                }).show();
    }

    private void manage(TelegaQuickAccessModel.Entry entry) {
        Context context = getParentActivity();
        if (context == null) return;
        String[] actions = {getString(R.string.TelegaQuickEdit), getString(entry.pinned
                ? R.string.TelegaQuickUnpin : R.string.TelegaQuickPin), getString(R.string.TelegaQuickDelete)};
        new AlertDialog.Builder(context).setTitle(entry.label).setItems(actions, (d, which) -> {
            if (which == 0) editor(entry);
            else if (which == 1) {
                entries.set(entries.indexOf(entry), new TelegaQuickAccessModel.Entry(entry.url,
                        entry.label, entry.tag, !entry.pinned));
                persist();
            } else {
                new AlertDialog.Builder(context).setTitle(getString(R.string.TelegaQuickDelete))
                        .setMessage(entry.label).setNegativeButton(android.R.string.cancel, null)
                        .setPositiveButton(getString(R.string.TelegaQuickDelete), (confirm, id) -> {
                            entries.remove(entry);
                            persist();
                        }).show();
            }
        }).show();
    }

    private void open(TelegaQuickAccessModel.Entry entry) {
        Context context = getParentActivity();
        if (context == null) return;
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(entry.url)));
        } catch (android.content.ActivityNotFoundException e) { message(R.string.TelegaQuickNoHandler); }
    }

    private void share() {
        Context context = getParentActivity();
        if (context == null) return;
        List<TelegaQuickAccessModel.Entry> shown = TelegaQuickAccessModel.visible(entries, query, tag);
        if (shown.isEmpty()) { message(R.string.TelegaQuickNoMatch); return; }
        Intent intent = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, TelegaQuickAccessModel.export(shown));
        context.startActivity(Intent.createChooser(intent, getString(R.string.TelegaQuickExport)));
    }

    private void message(int id) {
        Context context = getParentActivity();
        if (context != null) Toast.makeText(context, getString(id), Toast.LENGTH_SHORT).show();
    }

    private static EditText edit(Context context, int label, String value, int limit) {
        EditText edit = new EditText(context);
        edit.setTextColor(color(Theme.key_windowBackgroundWhiteBlackText));
        edit.setHintTextColor(color(Theme.key_windowBackgroundWhiteGrayText));
        edit.setSingleLine(true);
        edit.setFilters(new InputFilter[] { new InputFilter.LengthFilter(limit) });
        edit.setHint(getString(label));
        edit.setText(value);
        return edit;
    }

    private static TextView label(Context context, String value, boolean title) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(title ? 16 : 13);
        text.setTextColor(color(title ? Theme.key_windowBackgroundWhiteBlackText : Theme.key_windowBackgroundWhiteGrayText));
        if (title) text.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return text;
    }

    private static Button addButton(LinearLayout row, int label, Runnable action) {
        Button button = new Button(row.getContext());
        button.setText(getString(label));
        button.setOnClickListener(v -> action.run());
        row.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
        return button;
    }

    private static LinearLayout column(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private static int color(int key) { return Theme.getColor(key); }
}
