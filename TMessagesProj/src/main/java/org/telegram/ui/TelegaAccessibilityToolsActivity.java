package org.telegram.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputFilter;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;

/** Local-only reader. No clipboard access, persisted content or network requests. */
public class TelegaAccessibilityToolsActivity extends BaseFragment {
    private static final int LIMIT = 32_768;
    private static final int[] SIZES = {16, 20, 24, 28, 32};
    private static final float[] SPACING = {1f, 1.3f, 1.6f, 2f};
    private EditText input, query;
    private TextView reading, status;
    private ScrollView scroll;
    private Button sizeButton, spacingButton, monoButton, contrastButton, focusButton;
    private final ArrayList<Integer> starts = new ArrayList<>();
    private int sizeIndex, spacingIndex, focusLine, match = -1, bookmark = -1;
    private boolean mono, contrast, focus;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle(getString(R.string.TelegaReaderTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(6), dp(12), dp(10));
        root.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

        input = edit(context, getString(R.string.TelegaReaderInput), LIMIT, 3);
        root.addView(input, new LinearLayout.LayoutParams(-1, dp(88)));
        query = edit(context, getString(R.string.TelegaReaderSearch), 128, 1);
        query.setSingleLine(true);
        root.addView(query);
        status = new TextView(context);
        status.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        status.setPadding(dp(4), dp(3), dp(4), dp(3));
        root.addView(status);

        LinearLayout row = strip(root, context);
        sizeButton = button(row, "", () -> {
            sizeIndex = (sizeIndex + 1) % SIZES.length;
            redraw();
        });
        spacingButton = button(row, "", () -> {
            spacingIndex = (spacingIndex + 1) % SPACING.length;
            redraw();
        });
        monoButton = button(row, "", () -> { mono = !mono; redraw(); });
        contrastButton = button(row, "", () -> { contrast = !contrast; redraw(); });

        row = strip(root, context);
        focusButton = button(row, "", () -> {
            if (!focus) focusLine = visibleLine();
            focus = !focus;
            redraw();
        });
        button(row, getString(R.string.TelegaReaderPreviousLine), () -> moveLine(-1));
        button(row, getString(R.string.TelegaReaderNextLine), () -> moveLine(1));
        button(row, getString(R.string.TelegaReaderFindNext), this::findNext);

        row = strip(root, context);
        button(row, getString(R.string.TelegaReaderBookmark), () -> {
            if (input.length() == 0) return;
            bookmark = visibleLine();
            status.setText(formatString(R.string.TelegaReaderBookmarkSaved, bookmark + 1));
        });
        button(row, getString(R.string.TelegaReaderBookmarkGo), () -> {
            if (bookmark < 0) {
                status.setText(getString(R.string.TelegaReaderBookmarkNone));
                return;
            }
            showLine(bookmark);
        });
        button(row, getString(R.string.TelegaReaderStatistics), this::stats);

        scroll = new ScrollView(context);
        reading = new TextView(context);
        reading.setPadding(dp(12), dp(10), dp(12), dp(20));
        scroll.addView(reading, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        input.addTextChangedListener(watch(() -> {
            bookmark = -1;
            focusLine = 0;
            match = -1;
            reindex();
            redraw();
            scroll.scrollTo(0, 0);
        }));
        query.addTextChangedListener(watch(() -> {
            match = -1;
            redraw();
        }));
        reindex();
        redraw();
        fragmentView = root;
        return root;
    }

    private static String toggleLabel(boolean enabled) {
        return getString(enabled ? R.string.TelegaReaderOn : R.string.TelegaReaderOff);
    }

    private static int dp(float d) { return AndroidUtilities.dp(d); }

    private static EditText edit(Context context, String hint, int limit, int lines) {
        EditText v = new EditText(context);
        v.setHint(hint);
        v.setMaxLines(lines);
        v.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        v.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        v.setFilters(new InputFilter[]{new InputFilter.LengthFilter(limit)});
        return v;
    }

    private static LinearLayout strip(LinearLayout root, Context context) {
        HorizontalScrollView strip = new HorizontalScrollView(context);
        LinearLayout row = new LinearLayout(context);
        strip.addView(row);
        root.addView(strip);
        return row;
    }

    private static Button button(LinearLayout row, String title, Runnable click) {
        Button b = new Button(row.getContext());
        b.setAllCaps(false);
        b.setText(title);
        b.setOnClickListener(v -> click.run());
        row.addView(b);
        return b;
    }

    private static TextWatcher watch(Runnable action) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { action.run(); }
        };
    }

    private void reindex() {
        starts.clear();
        starts.add(0);
        for (int i = 0; i < input.length(); i++) {
            if (input.getText().charAt(i) == '\n') starts.add(i + 1);
        }
    }

    private void redraw() {
        String source = input.getText().toString();
        int background = contrast ? Color.BLACK : Theme.getColor(Theme.key_windowBackgroundWhite);
        int foreground = contrast ? Color.YELLOW : Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        reading.setBackgroundColor(background);
        reading.setTextColor(foreground);
        reading.setTextSize(SIZES[sizeIndex]);
        reading.setLineSpacing(0, SPACING[spacingIndex]);
        reading.setTypeface(mono ? Typeface.MONOSPACE : Typeface.DEFAULT);
        sizeButton.setText(formatString(R.string.TelegaReaderSize, SIZES[sizeIndex]));
        spacingButton.setText(formatString(R.string.TelegaReaderSpacing, Float.toString(SPACING[spacingIndex])));
        monoButton.setText(formatString(R.string.TelegaReaderMono, toggleLabel(mono)));
        contrastButton.setText(formatString(R.string.TelegaReaderContrast, toggleLabel(contrast)));
        focusButton.setText(formatString(R.string.TelegaReaderFocus, toggleLabel(focus)));

        SpannableString rendered = new SpannableString(source);
        int low = focus ? starts.get(focusLine) : 0;
        int high = focus && focusLine + 1 < starts.size() ? starts.get(focusLine + 1) : source.length();
        if (low > 0) rendered.setSpan(new ForegroundColorSpan(Color.TRANSPARENT), 0, low, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (high < source.length()) rendered.setSpan(new ForegroundColorSpan(Color.TRANSPARENT), high, source.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        int stop = Math.min(high, match + query.length());
        if (match >= low && match < stop) {
            rendered.setSpan(new BackgroundColorSpan(contrast ? 0xFF705800 : 0xFFFFC447), match, stop,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (!contrast) rendered.setSpan(new ForegroundColorSpan(Color.BLACK), match, stop,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        reading.setText(rendered);
        reportLine();
    }

    private int lineAt(int offset) {
        int found = java.util.Collections.binarySearch(starts, offset);
        return found >= 0 ? found : -found - 2;
    }

    private int visibleLine() {
        if (focus) return focusLine;
        android.text.Layout layout = reading.getLayout();
        if (layout == null) return 0;
        int y = Math.max(0, scroll.getScrollY() - reading.getTotalPaddingTop());
        return lineAt(layout.getLineStart(layout.getLineForVertical(y)));
    }

    private void moveLine(int direction) {
        int line = visibleLine();
        showLine(Math.max(0, Math.min(starts.size() - 1, line + direction)));
    }

    private void showLine(int line) {
        focusLine = line;
        redraw();
        scrollTo(starts.get(line));
    }

    private void scrollTo(int character) {
        scroll.post(() -> {
            android.text.Layout layout = reading.getLayout();
            if (layout != null && character <= reading.length()) {
                int visual = layout.getLineForOffset(character);
                int y = reading.getTotalPaddingTop() + layout.getLineTop(visual);
                scroll.scrollTo(0, Math.max(0, y - dp(8)));
            }
        });
    }

    private void reportLine() {
        status.setText(input.length() == 0 ? getString(R.string.TelegaReaderPrivacy)
                : focus ? formatString(R.string.TelegaReaderFocusLine, focusLine + 1, starts.size())
                : formatString(R.string.TelegaReaderLineCount, starts.size()));
    }

    private void findNext() {
        String needle = query.getText().toString();
        if (needle.isEmpty()) {
            status.setText(getString(R.string.TelegaReaderNeedQuery));
            return;
        }
        String source = input.getText().toString();
        int current = match;
        match = TelegaAccessibilityText.findNext(source, needle, current);
        if (match < 0) {
            redraw();
            status.setText(getString(R.string.TelegaReaderNoMatches));
            return;
        }
        focusLine = lineAt(match);
        redraw();
        scrollTo(match);
        status.setText(formatString(R.string.TelegaReaderMatch, focusLine + 1, starts.size()));
    }

    private void stats() {
        String source = input.getText().toString();
        int[] counts = TelegaAccessibilityText.count(source);
        status.setText(formatString(R.string.TelegaReaderCounts, counts[0], counts[1], counts[2]));
    }
}
