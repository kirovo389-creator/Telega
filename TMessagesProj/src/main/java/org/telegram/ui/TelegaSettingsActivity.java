package org.telegram.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.animation.PathInterpolator;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.core.graphics.ColorUtils;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Locale;

/** Telega-specific settings. Search filters only the settings on this screen. */
public class TelegaSettingsActivity extends BaseFragment {
    private final ArrayList<Section> sections = new ArrayList<>();
    private TextView noResults;
    private LinearLayout content;
    private String query = "";
    private boolean introPlayed;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.AppName));
        actionBar.setCastShadows(false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });

        FrameLayout root = new FrameLayout(context);
        root.setBackgroundColor(color(Theme.key_windowBackgroundGray));
        ScrollView scroll = new ScrollView(context);
        scroll.setFillViewport(true);
        root.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPaddingRelative(dp(16), dp(12), dp(16), dp(28));
        content.setFocusableInTouchMode(true);
        scroll.addView(content, new ScrollView.LayoutParams(-1, -2));

        int accent = color(Theme.key_featuredStickers_addButton);
        LinearLayout banner = column(context);
        banner.setPaddingRelative(dp(18), dp(16), dp(18), dp(16));
        banner.setBackground(Theme.createRoundRectDrawable(dp(18),
                ColorUtils.blendARGB(color(Theme.key_windowBackgroundWhite), accent, .10f)));
        LinearLayout bannerLine = new LinearLayout(context);
        bannerLine.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = new ImageView(context);
        mark.setImageResource(R.mipmap.telega_launcher_round);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(dp(54), dp(54));
        markParams.setMarginEnd(dp(12));
        bannerLine.addView(mark, markParams);
        LinearLayout summary = column(context);
        summary.addView(label(context, getString(R.string.AppName), 24, Theme.key_windowBackgroundWhiteBlackText, true));
        summary.addView(label(context, getString(R.string.TelegaHubIntro), 14, Theme.key_windowBackgroundWhiteGrayText, false));
        bannerLine.addView(summary, new LinearLayout.LayoutParams(0, -2, 1));
        banner.addView(bannerLine, LayoutHelper.createLinear(-1, -2));
        content.addView(banner, LayoutHelper.createLinear(-1, -2));

        EditText search = new EditText(context);
        search.setSingleLine(true);
        search.setTextSize(15);
        search.setTextColor(color(Theme.key_windowBackgroundWhiteBlackText));
        search.setHintTextColor(color(Theme.key_windowBackgroundWhiteGrayText));
        search.setHint(getString(R.string.TelegaHubSearch));
        search.setPaddingRelative(dp(14), dp(6), dp(14), dp(6));
        search.setMinimumHeight(dp(48));
        search.setBackground(Theme.createRoundRectDrawable(dp(14), color(Theme.key_windowBackgroundWhite)));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, -2);
        searchParams.topMargin = dp(12);
        content.addView(search, searchParams);
        search.setText(query);
        content.requestFocus();

        sections.clear();
        Section look = section(context, R.string.TelegaHubAppearance);
        row(look, R.drawable.telega_ic_user, R.string.TelegaHubProfile, R.string.TelegaHubProfileHint, TelegaProfileSettingsActivity::new);
        row(look, R.drawable.telega_ic_snow, R.string.TelegaHubEffects, R.string.TelegaHubEffectsHint, TelegaCustomizationActivity::new);

        Section chats = section(context, R.string.TelegaHubChats);
        row(chats, R.drawable.telega_ic_chat, R.string.TelegaHubMessages, R.string.TelegaHubMessagesHint, TelegaMessagesSettingsActivity::new);
        row(chats, R.drawable.msg_translate, R.string.TelegaHubTranslate, R.string.TelegaHubTranslateHint, TelegaTranslatorSettingsActivity::new);
        row(chats, R.drawable.telega_ic_chat, R.string.TelegaHubArchive, R.string.TelegaHubArchiveHint, TelegaArchiveSettingsActivity::new);
        row(chats, R.drawable.telega_ic_robot, R.string.TelegaHubAntiBot, R.string.TelegaHubAntiBotHint, TelegaAntiBotSettingsActivity::new);

        Section tools = section(context, R.string.TelegaHubTools);
        row(tools, R.drawable.telega_ic_robot, R.string.TelegaHubPlugins, R.string.TelegaHubPluginsHint, PluginManagerActivity::new);
        row(tools, R.drawable.telega_ic_robot, R.string.TelegaHubAgent, R.string.TelegaHubAgentHint, TelegaOtherSettingsActivity::new);

        Section workbench = section(context, R.string.TelegaHubWorkbench);
        row(workbench, R.drawable.telega_ic_chat, R.string.TelegaHubComposer, R.string.TelegaHubComposerHint, TelegaComposerToolsActivity::new);
        row(workbench, R.drawable.telega_ic_chat, R.string.TelegaHubDraftDesk, R.string.TelegaHubDraftDeskHint, TelegaDraftDeskActivity::new);
        row(workbench, R.drawable.telega_ic_wind, R.string.TelegaHubLinkStudio, R.string.TelegaHubLinkStudioHint, TelegaLinkStudioActivity::new);
        row(workbench, R.drawable.telega_ic_wind, R.string.TelegaHubBookmarks, R.string.TelegaHubBookmarksHint, TelegaQuickAccessActivity::new);
        row(workbench, R.drawable.telega_ic_user, R.string.TelegaHubReader, R.string.TelegaHubReaderHint, TelegaAccessibilityToolsActivity::new);
        row(workbench, R.drawable.telega_ic_robot, R.string.TelegaHubNotifications, R.string.TelegaHubNotificationsHint, TelegaNotificationToolsActivity::new);

        row(workbench, R.drawable.telega_ic_chat, R.string.TelegaTimeTitle, R.string.TelegaTimeHint, TelegaTimeToolsActivity::new);

        Section advanced = section(context, R.string.TelegaHubAdvanced);
        row(advanced, R.drawable.telega_ic_wind, R.string.TelegaHubNetwork, R.string.TelegaHubNetworkHint, TelegaLocalBypassSettingsActivity::new);
        row(advanced, R.drawable.telega_ic_chat, R.string.TelegaHubMax, R.string.TelegaHubMaxHint, TelegaMaxActivity::new);

        noResults = label(context, getString(R.string.TelegaHubNoResults), 15,
                Theme.key_windowBackgroundWhiteGrayText, false);
        noResults.setGravity(Gravity.CENTER);
        noResults.setPadding(dp(16), dp(24), dp(16), dp(24));
        content.addView(noResults, LayoutHelper.createLinear(-1, -2));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                query = s.toString();
                filter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        filter();

        fragmentView = root;
        if (!introPlayed && (android.os.Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled())) {
            introPlayed = true;
            banner.setAlpha(0f);
            banner.setTranslationY(dp(8));
            banner.animate().alpha(1f).translationY(0f).setDuration(240)
                    .setInterpolator(new PathInterpolator(.22f, .8f, .24f, 1f)).start();
        }
        return root;
    }

    private Section section(Context context, int labelId) {
        Section section = new Section();
        section.title = getString(labelId);
        section.root = column(context);
        TextView header = label(context, section.title, 13, Theme.key_windowBackgroundWhiteGrayText, true);
        header.setPaddingRelative(dp(6), dp(18), dp(6), dp(7));
        if (android.os.Build.VERSION.SDK_INT >= 28) header.setAccessibilityHeading(true);
        section.root.addView(header, LayoutHelper.createLinear(-1, -2));
        section.rows = column(context);
        section.rows.setBackground(Theme.createRoundRectDrawable(dp(16), color(Theme.key_windowBackgroundWhite)));
        section.rows.setClipToOutline(true);
        section.root.addView(section.rows, LayoutHelper.createLinear(-1, -2));
        content.addView(section.root, LayoutHelper.createLinear(-1, -2));
        sections.add(section);
        return section;
    }

    private void row(Section section, int icon, int titleId, int subtitleId, Destination action) {
        Context context = section.root.getContext();
        String title = getString(titleId), subtitle = getString(subtitleId);
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPaddingRelative(dp(12), dp(9), dp(12), dp(9));
        row.setMinimumHeight(dp(58));
        int accent = color(Theme.key_featuredStickers_addButton);
        row.setBackground(new RippleDrawable(
                ColorStateList.valueOf(ColorUtils.setAlphaComponent(accent, 36)), null,
                Theme.createRoundRectDrawable(dp(0), Color.WHITE)));

        ImageView image = new ImageView(context);
        image.setImageResource(icon);
        image.setColorFilter(accent);
        image.setPadding(dp(7), dp(7), dp(7), dp(7));
        image.setBackground(Theme.createRoundRectDrawable(dp(10),
                ColorUtils.blendARGB(color(Theme.key_windowBackgroundWhite), accent, .13f)));
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(36), dp(36));
        iconParams.setMarginEnd(dp(12));
        row.addView(image, iconParams);

        LinearLayout text = column(context);
        text.addView(label(context, title, 16, Theme.key_windowBackgroundWhiteBlackText, true));
        text.addView(label(context, subtitle, 13, Theme.key_windowBackgroundWhiteGrayText, false));
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = label(context, "›", 24, Theme.key_windowBackgroundWhiteGrayText, false);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if (LocaleController.isRTL) arrow.setScaleX(-1);
        LinearLayout.LayoutParams arrowParams = new LinearLayout.LayoutParams(-2, -2);
        arrowParams.setMarginStart(dp(8));
        row.addView(arrow, arrowParams);

        row.setFocusable(true);
        row.setOnClickListener(v -> {
            BaseFragment destination = action.create();
            destination.setCurrentAccount(currentAccount);
            presentFragment(destination);
        });
        section.rows.addView(row, LayoutHelper.createLinear(-1, -2));
        section.entries.add(new Entry(row, normalize(section.title + " " + title + " " + subtitle)));
    }

    private void filter() {
        String normalized = normalize(query).trim();
        String[] tokens = normalized.isEmpty() ? new String[0] : normalized.split("\\s+");
        boolean found = false;
        for (Section section : sections) {
            boolean show = false;
            for (Entry entry : section.entries) {
                boolean match = true;
                for (String token : tokens) {
                    if (!entry.search.contains(token)) {
                        match = false;
                        break;
                    }
                }
                entry.view.setVisibility(match ? View.VISIBLE : View.GONE);
                show |= match;
            }
            section.root.setVisibility(show ? View.VISIBLE : View.GONE);
            found |= show;
        }
        noResults.setVisibility(found ? View.GONE : View.VISIBLE);
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFC)
                .toLowerCase(Locale.ROOT).replace('ё', 'е');
    }

    private static TextView label(Context context, String text, int sp, int themeKey, boolean bold) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(sp);
        view.setTextColor(color(themeKey));
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private static LinearLayout column(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private static int color(int key) {
        return Theme.getColor(key);
    }

    private interface Destination {
        BaseFragment create();
    }

    private static final class Section {
        final ArrayList<Entry> entries = new ArrayList<>();
        String title;
        LinearLayout root, rows;
    }

    private static final class Entry {
        final View view;
        final String search;

        Entry(View view, String search) {
            this.view = view;
            this.search = search;
        }
    }
}
