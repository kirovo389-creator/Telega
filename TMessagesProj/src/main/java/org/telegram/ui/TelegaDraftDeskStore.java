package org.telegram.ui;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class TelegaDraftDeskStore {
    static final int MAX_ITEMS = 40, MAX_TITLE = 80, MAX_CATEGORY = 40, MAX_BODY = 4096, MAX_BUNDLE = 1_100_000;
    private static final Pattern FIELD = Pattern.compile("\\{\\{([\\p{L}\\p{N}_-]{1,32})}}");
    static final class Entry {
        final String title, category, body;
        final boolean pinned;
        Entry(String title, String category, String body, boolean pinned) {
            this.title = title.trim();
            this.category = category.trim();
            this.body = body;
            this.pinned = pinned;
            if (this.title.isEmpty() || this.title.length() > MAX_TITLE || this.category.length() > MAX_CATEGORY
                    || body.trim().isEmpty() || body.length() > MAX_BODY || fields(body).size() > 8) {
                throw new IllegalArgumentException();
            }
        }
        Entry withPin(boolean pin) { return new Entry(title, category, body, pin); }
        boolean sameContent(Entry o) { return title.equals(o.title) && category.equals(o.category) && body.equals(o.body); }
    }

    static Set<String> fields(String body) {
        Set<String> names = new LinkedHashSet<>();
        Matcher matcher = FIELD.matcher(body);
        while (matcher.find()) names.add(matcher.group(1));
        return names;
    }

    static String fill(Entry entry, Map<String, String> values) {
        Matcher matcher = FIELD.matcher(entry.body);
        StringBuffer out = new StringBuffer();
        while (matcher.find()) {
            String value = values.get(matcher.group(1));
            if (value == null || value.trim().isEmpty() || value.length() > 512) throw new IllegalArgumentException();
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        if (out.length() > MAX_BODY) throw new IllegalArgumentException();
        return out.toString();
    }

    static List<Entry> filter(List<Entry> source, String category, String query, boolean pinned) {
        List<Entry> result = new ArrayList<>();
        String q = query.trim().toLowerCase(Locale.ROOT);
        for (Entry entry : source) {
            if ((!pinned || entry.pinned) && (category == null || category.equals(entry.category))
                    && (entry.title.toLowerCase(Locale.ROOT).contains(q)
                    || entry.category.toLowerCase(Locale.ROOT).contains(q)
                    || entry.body.toLowerCase(Locale.ROOT).contains(q))) result.add(entry);
        }
        Collections.sort(result, (a, b) -> a.pinned == b.pinned ? 0 : a.pinned ? -1 : 1);
        return result;
    }

    static String encode(List<Entry> source) throws JSONException {
        if (source.size() > MAX_ITEMS) throw new IllegalArgumentException();
        JSONArray items = new JSONArray();
        for (Entry entry : source) {
            items.put(new JSONObject().put("title", entry.title).put("category", entry.category)
                    .put("body", entry.body).put("pinned", entry.pinned));
        }
        return new JSONObject().put("telegaDraftDesk", 1).put("items", items).toString();
    }

    static List<Entry> decode(String data) throws JSONException {
        if (data.length() > MAX_BUNDLE) throw new IllegalArgumentException();
        JSONObject root = new JSONObject(data);
        Object version = root.get("telegaDraftDesk");
        if (!(version instanceof Integer) || ((Integer) version) != 1) throw new IllegalArgumentException();
        JSONArray items = root.getJSONArray("items");
        if (items.length() > MAX_ITEMS) throw new IllegalArgumentException();
        List<Entry> result = new ArrayList<>();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            Object pin = item.get("pinned");
            if (!(pin instanceof Boolean)) throw new IllegalArgumentException();
            result.add(new Entry(string(item, "title"), string(item, "category"), string(item, "body"), (Boolean) pin));
        }
        return result;
    }

    private static String string(JSONObject item, String key) throws JSONException {
        Object value = item.get(key);
        if (!(value instanceof String)) throw new IllegalArgumentException();
        return (String) value;
    }

    static List<Entry> merge(List<Entry> saved, List<Entry> imported) {
        List<Entry> result = new ArrayList<>(saved);
        for (Entry incoming : imported) {
            boolean duplicate = false;
            for (Entry existing : result) if (existing.sameContent(incoming)) { duplicate = true; break; }
            if (!duplicate) result.add(incoming);
            if (result.size() > MAX_ITEMS) throw new IllegalArgumentException();
        }
        return result;
    }
}
