package org.telegram.ui;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class TelegaQuickAccessModel {
    static final int LIMIT = 80;

    static final class Entry {
        final String url, label, tag;
        final boolean pinned;

        Entry(String url, String label, String tag, boolean pinned) {
            this.url = url;
            this.label = label;
            this.tag = tag;
            this.pinned = pinned;
        }
    }

    private TelegaQuickAccessModel() {}

    // Restrict saved destinations to Telegram chat, channel, post, username and invite links.
    static String address(String text) {
        String value = text.trim();
        if (value.length() > 200) return null;
        if (value.regionMatches(true, 0, "t.me/", 0, 5)) value = "https://" + value;
        try {
            URI uri = new URI(value);
            String host = uri.getHost(), path = uri.getRawPath();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || !"t.me".equalsIgnoreCase(host)
                    || uri.getRawUserInfo() != null || uri.getPort() != -1
                    || uri.getRawQuery() != null || uri.getRawFragment() != null || path == null) return null;
            if (path.endsWith("/")) path = path.substring(0, path.length() - 1);
            if (path.matches("/c/[0-9]+/[0-9]+(/[0-9]+)?") ||
                    path.matches("/(?:joinchat/|\\+)[A-Za-z0-9_-]+")) return "https://t.me" + path;
            if (!path.matches("/[A-Za-z][A-Za-z0-9_]{3,31}(/[0-9]+(/[0-9]+)?)?")) return null;
            String[] parts = path.split("/");
            String username = parts[1].toLowerCase(Locale.ROOT);
            if (username.matches("login|proxy|socks|share|addstickers|addemoji|addtheme|setlanguage|confirmphone|invoice|giftcode|boost|nft|contact|addlist|joinchat|background")) return null;
            return "https://t.me/" + username + path.substring(username.length() + 1);
        } catch (URISyntaxException ignored) {
            return null;
        }
    }

    static String clean(String text) {
        return text.trim().replaceAll("[\\p{Cntrl}]+", " ");
    }

    static boolean exists(List<Entry> entries, String url, Entry except) {
        for (Entry entry : entries) if (entry != except && entry.url.equals(url)) return true;
        return false;
    }

    static ArrayList<Entry> visible(List<Entry> entries, String query, String tag) {
        String[] words = query.trim().toLowerCase(Locale.ROOT).split("\\s+");
        ArrayList<Entry> result = new ArrayList<>();
        for (Entry entry : entries) {
            if (tag != null && !tag.equalsIgnoreCase(entry.tag)) continue;
            String searchable = (entry.label + " " + entry.url + " " + entry.tag).toLowerCase(Locale.ROOT);
            boolean match = true;
            for (String word : words) if (!searchable.contains(word)) { match = false; break; }
            if (match) result.add(entry);
        }
        // List.sort is stable: same-group entries keep insertion order.
        Collections.sort(result, (a, b) -> Boolean.compare(b.pinned, a.pinned));
        return result;
    }

    static String export(List<Entry> entries) {
        StringBuilder text = new StringBuilder();
        for (Entry entry : entries) {
            if (text.length() > 0) text.append('\n');
            text.append(entry.label);
            if (!entry.tag.isEmpty()) text.append(" [").append(entry.tag).append(']');
            text.append(" — ").append(entry.url);
        }
        return text.toString();
    }
}
