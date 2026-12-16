package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.text.InputFilter;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

public final class TelegaTimeToolsActivity extends BaseFragment {
    @Override public View createView(Context context) {
        actionBar.setTitle(getString(R.string.TelegaTimeTitle));
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(12), dp(16), dp(24));
        scroll.addView(content);
        EditText time = field(content, "2026-12-17 19:30");
        EditText source = field(content, getString(R.string.TelegaTimeSource));
        EditText target = field(content, getString(R.string.TelegaTimeTarget));
        source.setText(java.util.TimeZone.getDefault().getID());
        target.setText("UTC");
        Result event = result(content, R.string.TelegaTimeEvent);
        event.run.setOnClickListener(v -> {
            try {
                event.update(TelegaTimeTools.eventTime(value(time), value(source), value(target)), true);
            } catch (RuntimeException e) {
                event.update(getString(R.string.TelegaTimeEventError), false);
            }
        });
        EditText media = field(content, getString(R.string.TelegaTimePositionHint));
        Result position = result(content, R.string.TelegaTimePosition);
        position.run.setOnClickListener(v -> {
            try {
                position.update(TelegaTimeTools.mediaPosition(value(media)), true);
            } catch (IllegalArgumentException e) {
                position.update(getString(R.string.TelegaTimePositionError), false);
            }
        });
        fragmentView = scroll;
        return scroll;
    }

    private static String value(EditText field) { return field.getText().toString(); }

    private static EditText field(LinearLayout parent, String hint) {
        EditText view = new EditText(parent.getContext());
        view.setSingleLine(true);
        view.setFilters(new InputFilter[] { new InputFilter.LengthFilter(128) });
        view.setHint(hint);
        view.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        view.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        parent.addView(view, new LinearLayout.LayoutParams(-1, -2));
        return view;
    }

    private static Result result(LinearLayout parent, int title) {
        Context context = parent.getContext();
        Button run = new Button(context);
        run.setText(title);
        parent.addView(run);
        TextView text = new TextView(context);
        text.setTextIsSelectable(true);
        text.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        parent.addView(text);
        Button copy = new Button(context);
        copy.setText(R.string.TelegaTimeCopy);
        copy.setVisibility(View.GONE);
        copy.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText("Telega", text.getText()));
        });
        parent.addView(copy);
        return new Result(run, text, copy);
    }

    private static final class Result {
        final Button run, copy;
        final TextView text;
        Result(Button run, TextView text, Button copy) { this.run = run; this.text = text; this.copy = copy; }
        void update(String value, boolean valid) {
            text.setText(value);
            copy.setVisibility(valid ? View.VISIBLE : View.GONE);
        }
    }
}
