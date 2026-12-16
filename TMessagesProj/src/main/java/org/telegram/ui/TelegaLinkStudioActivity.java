package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.TelegaLinkTools;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

public final class TelegaLinkStudioActivity extends BaseFragment {
    private static final int[] TITLES = {
        R.string.TelegaLinkClean, R.string.TelegaLinkPublic, R.string.TelegaLinkPrivate,
        R.string.TelegaLinkBot, R.string.TelegaLinkProfile, R.string.TelegaLinkInspect,
        R.string.TelegaLinkExtract, R.string.TelegaLinkShare
    };

    @Override public View createView(Context context) {
        actionBar.setTitle(getString(R.string.TelegaLinkStudio));
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        LinearLayout page = page(context);
        TextView info = text(context, getString(R.string.TelegaLinkStudioInfo));
        page.addView(info);
        for (int i = 0; i < TITLES.length; i++) {
            final int mode = i;
            page.addView(button(context, TITLES[i], () -> presentFragment(new Editor(mode))));
        }
        fragmentView = wrap(context, page);
        return fragmentView;
    }

    private static final class Editor extends BaseFragment {
        private final int mode;
        Editor(int mode) { this.mode = mode; }

        @Override public View createView(Context context) {
            actionBar.setTitle(getString(TITLES[mode]));
            actionBar.setBackButtonImage(R.drawable.ic_ab_back);
            actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
                @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
            });
            LinearLayout page = page(context);
            int primary = mode == 2 ? R.string.TelegaLinkChatId
                    : mode == 1 || mode == 3 || mode == 4 ? R.string.TelegaLinkUsername
                    : mode == 6 ? R.string.TelegaLinkPastedText : R.string.TelegaLinkUrl;
            EditText input = field(context, primary, mode == 6);
            page.addView(input);
            int secondary = mode == 1 || mode == 2 ? R.string.TelegaLinkMessageId
                    : mode == 3 ? R.string.TelegaLinkPayload : mode == 7 ? R.string.TelegaLinkShareText : 0;
            EditText second = secondary == 0 ? null : field(context, secondary, mode == 7);
            if (second != null) page.addView(second);
            TextView output = text(context, "");
            output.setTextIsSelectable(true);
            page.addView(button(context, R.string.TelegaLinkRun, () -> {
                output.setText("");
                try {
                    String result = run(mode, input.getText().toString(), second == null ? "" : second.getText().toString());
                    output.setText(result.isEmpty() ? getString(R.string.TelegaLinkNone) : result);
                    output.setTag(result);
                } catch (IllegalArgumentException ex) {
                    output.setTag(null);
                    output.setText(getString(R.string.TelegaLinkInvalid));
                }
            }));
            page.addView(output);
            page.addView(button(context, R.string.TelegaLinkCopy, () -> {
                String value = (String) output.getTag();
                if (value != null && !value.isEmpty()) AndroidUtilities.addToClipboard(value);
            }));
            page.addView(button(context, R.string.TelegaLinkSystemShare, () -> {
                String value = (String) output.getTag();
                if (value == null || value.isEmpty() || getParentActivity() == null) return;
                Intent message = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, value);
                try { getParentActivity().startActivity(Intent.createChooser(message, null)); }
                catch (RuntimeException e) {
                    Toast.makeText(context, getString(R.string.TelegaLinkShareUnavailable), Toast.LENGTH_SHORT).show();
                }
            }));
            fragmentView = wrap(context, page);
            return fragmentView;
        }
    }

    private static String run(int mode, String input, String second) {
        switch (mode) {
            case 0: return TelegaLinkTools.stripTracking(input);
            case 1: return TelegaLinkTools.publicMessage(input, second);
            case 2: return TelegaLinkTools.privateMessage(input, second);
            case 3: return TelegaLinkTools.botStart(input, second);
            case 4: return TelegaLinkTools.profile(input);
            case 5: return TelegaLinkTools.inspection(input);
            case 6: return TelegaLinkTools.extract(input);
            case 7: return TelegaLinkTools.share(input, second);
            default: throw new IllegalArgumentException("mode");
        }
    }

    private static TextView text(Context context, String label) {
        TextView view = new TextView(context);
        view.setText(label);
        view.setTextSize(15);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        view.setPadding(dp(6), dp(12), dp(6), dp(12));
        return view;
    }

    private static Button button(Context context, int label, Runnable action) {
        Button view = new Button(context);
        view.setText(getString(label));
        view.setAllCaps(false);
        view.setOnClickListener(v -> action.run());
        return view;
    }

    private static EditText field(Context context, int hint, boolean multi) {
        EditText view = new EditText(context);
        view.setSingleLine(!multi);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        view.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        view.setHint(getString(hint));
        view.setFilters(new android.text.InputFilter[] { new android.text.InputFilter.LengthFilter(multi ? 16384 : 4096) });
        return view;
    }

    private static ScrollView wrap(Context context, LinearLayout page) {
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        scroll.addView(page);
        return scroll;
    }

    private static LinearLayout page(Context context) {
        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(12), dp(16), dp(24));
        page.setFocusableInTouchMode(true);
        return page;
    }
}
