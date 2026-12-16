package org.telegram.ui;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.regex.Pattern;

final class TelegaComposerTools {
    static final int LIMIT = 16384;
    static final int MESSAGE_UNITS = 4096;
    private static final Pattern USERNAME = Pattern.compile("(?:@|https://t\\.me/)?([A-Za-z][A-Za-z0-9_]{3,30}[A-Za-z0-9])", Pattern.CASE_INSENSITIVE);

    private TelegaComposerTools() {}

    interface DraftStorage {
        String read();
        void write(String value);
        void delete();
    }

    static final class Draft {
        private final DraftStorage storage;

        Draft(DraftStorage storage) { this.storage = storage; }

        void save(String value) {
            if (value.length() > LIMIT) throw new IllegalArgumentException("Draft exceeds input limit");
            storage.write(value);
        }

        String restore() { return storage.read(); }

        void clear() { storage.delete(); }
    }

    static ArrayList<String> split(String s) {
        ArrayList<String> chunks = new ArrayList<>();
        for (int start = 0; start < s.length();) {
            int end = Math.min(start + MESSAGE_UNITS, s.length());
            if (end < s.length()) {
                if (Character.isHighSurrogate(s.charAt(end - 1)) && Character.isLowSurrogate(s.charAt(end))) end--;
                int line = s.lastIndexOf('\n', end - 1);
                if (line >= start + MESSAGE_UNITS / 2) end = line + 1;
            }
            chunks.add(s.substring(start, end));
            start = end;
        }
        return chunks;
    }

    static String normalizePaste(String s) {
        return s.replace("\r\n", "\n").replace('\r', '\n').codePoints()
                .filter(cp -> cp == '\n' || cp == '\t' || !Character.isISOControl(cp))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
    }

    static String html(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    static String markdown(String s) {
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ("\\_*[]()~`>#+-=|{}.!".indexOf(c) >= 0) out.append('\\');
            out.append(c);
        }
        return out.toString();
    }

    static String mention(String s) {
        java.util.regex.Matcher m = USERNAME.matcher(s.trim());
        return m.matches() ? "@" + m.group(1) : null;
    }

    static String deduplicate(String s) {
        String[] lines = s.split("\\r\\n|\\n|\\r", -1);
        LinkedHashSet<String> unique = new LinkedHashSet<>(java.util.Arrays.asList(lines));
        return String.join("\n", unique);
    }

    static String stripHidden(String s) {
        return s.codePoints().filter(cp -> cp != 0x200B && cp != 0x2060 && cp != 0xFEFF
                && cp != 0x061C && cp != 0x200E && cp != 0x200F
                && !(cp >= 0x202A && cp <= 0x202E) && !(cp >= 0x2066 && cp <= 0x2069))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
    }

    static String inspect(String s) {
        StringBuilder out = new StringBuilder();
        int shown = 0;
        for (int i = 0; i < s.length() && shown < 128; shown++) {
            int cp = s.codePointAt(i);
            if (shown != 0) out.append(' ');
            out.append(String.format(Locale.ROOT, "U+%04X", cp));
            i += Character.charCount(cp);
        }
        if (shown < s.codePointCount(0, s.length())) out.append(" …");
        return out.toString();
    }
}
