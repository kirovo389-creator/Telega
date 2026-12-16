package org.telegram.ui;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputFilter;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;

public final class TelegaComposerToolsActivity extends BaseFragment {
    private static final String DRAFT = "draft";
    private TelegaComposerTools.Draft draft;
    private EditText input;
    private LinearLayout results;

    @Override public View createView(Context context) {
        actionBar.setTitle(LocaleController.getString(R.string.TelegaComposerTitle));
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        SharedPreferences store = context.getSharedPreferences("telega_composer_tools", Context.MODE_PRIVATE);
        draft = new TelegaComposerTools.Draft(new TelegaComposerTools.DraftStorage() {
            @Override public String read() { return store.getString(DRAFT, null); }
            @Override public void write(String value) { store.edit().putString(DRAFT, value).apply(); }
            @Override public void delete() { store.edit().remove(DRAFT).apply(); }
        });
        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        LinearLayout page = column(context);
        int padding = AndroidUtilities.dp(16);
        page.setPadding(padding, padding, padding, padding);
        scroll.addView(page);
        input = new EditText(context);
        input.setHint(LocaleController.getString(R.string.TelegaComposerHint));
        input.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(TelegaComposerTools.LIMIT)});
        input.setMinLines(3);
        input.setMaxLines(7);
        page.addView(input);
        button(page, LocaleController.getString(R.string.TelegaComposerSplit), () -> {
            results.removeAllViews();
            ArrayList<String> chunks = TelegaComposerTools.split(source());
            if (chunks.isEmpty()) notice(LocaleController.getString(R.string.TelegaComposerNothingToSplit));
            for (int i = 0; i < chunks.size(); i++) {
                String chunk = chunks.get(i);
                label(results, LocaleController.formatString(R.string.TelegaComposerPartDetails, i + 1, chunks.size(), chunk.length()) + "\n" + chunk);
                button(results, LocaleController.formatString(R.string.TelegaComposerCopyPart, i + 1), () -> copy(chunk));
            }
        });
        button(page, LocaleController.getString(R.string.TelegaComposerCleanPaste), () -> result(TelegaComposerTools.normalizePaste(source())));
        button(page, LocaleController.getString(R.string.TelegaComposerEscapeHtml), () -> result(TelegaComposerTools.html(source())));
        button(page, LocaleController.getString(R.string.TelegaComposerEscapeMarkdown), () -> result(TelegaComposerTools.markdown(source())));
        button(page, LocaleController.getString(R.string.TelegaComposerUsername), () -> {
            String name = TelegaComposerTools.mention(source());
            if (name == null) notice(LocaleController.getString(R.string.TelegaComposerInvalidUsername));
            else result(name);
        });
        button(page, LocaleController.getString(R.string.TelegaComposerDeduplicate), () -> result(TelegaComposerTools.deduplicate(source())));
        button(page, LocaleController.getString(R.string.TelegaComposerStripInvisible), () -> result(TelegaComposerTools.stripHidden(source())));
        button(page, LocaleController.getString(R.string.TelegaComposerInspectUnicode), () -> {
            String value = source();
            result(LocaleController.formatString(R.string.TelegaComposerUnicodeDetails, value.length(), value.codePointCount(0, value.length()))
                    + "\n" + TelegaComposerTools.inspect(value));
        });
        button(page, LocaleController.getString(R.string.TelegaComposerDraft), () -> {
            Activity activity = getParentActivity();
            if (activity == null) return;
            new android.app.AlertDialog.Builder(activity).setTitle(LocaleController.getString(R.string.TelegaComposerDraft))
                    .setMessage(LocaleController.getString(R.string.TelegaComposerDraftDescription))
                    .setPositiveButton(LocaleController.getString(R.string.TelegaComposerSave), (d, w) -> {
                        draft.save(source());
                        notice(LocaleController.getString(R.string.TelegaComposerSaved));
                    })
                    .setNeutralButton(LocaleController.getString(R.string.TelegaComposerRestore), (d, w) -> {
                        String restored = draft.restore();
                        if (restored != null) result(restored);
                        else notice(LocaleController.getString(R.string.TelegaComposerMissingDraft));
                    })
                    .setNegativeButton(LocaleController.getString(R.string.TelegaComposerDelete), (d, w) -> {
                        draft.clear();
                        notice(LocaleController.getString(R.string.TelegaComposerDeleted));
                    }).show();
        });
        results = column(context);
        page.addView(results);
        fragmentView = scroll;
        return scroll;
    }

    private String source() { return input.getText().toString(); }

    private void notice(String notice) {
        results.removeAllViews();
        label(results, notice);
    }

    private void result(String text) {
        notice(text.isEmpty() ? LocaleController.getString(R.string.TelegaComposerEmptyResult) : text);
        button(results, LocaleController.getString(R.string.TelegaComposerCopy), () -> copy(text));
        if (text.length() <= TelegaComposerTools.LIMIT) {
            button(results, LocaleController.getString(R.string.TelegaComposerReplaceInput), () -> input.setText(text));
        }
    }

    private void copy(String text) {
        Activity activity = getParentActivity();
        if (activity == null) return;
        ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            ClipData clip = ClipData.newPlainText("Telega", text);
            if (android.os.Build.VERSION.SDK_INT >= 24) {
                android.os.PersistableBundle extras = new android.os.PersistableBundle();
                extras.putBoolean("android.content.extra.IS_SENSITIVE", true);
                clip.getDescription().setExtras(extras);
            }
            clipboard.setPrimaryClip(clip);
        }
    }

    private static LinearLayout column(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private static void label(LinearLayout parent, String text) {
        TextView view = new TextView(parent.getContext());
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        view.setTextIsSelectable(true);
        view.setText(text);
        parent.addView(view);
    }

    private static void button(LinearLayout parent, String text, Runnable click) {
        Button view = new Button(parent.getContext());
        view.setText(text);
        view.setAllCaps(false);
        view.setOnClickListener(v -> click.run());
        parent.addView(view);
    }
}
