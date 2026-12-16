package org.telegram.ui;

/** Pure text operations used by the local reader. */
final class TelegaAccessibilityText {
    private TelegaAccessibilityText() {}

    static int findNext(String source, String needle, int current) {
        if (needle.isEmpty()) return -1;
        int last = source.length() - needle.length();
        int start = Math.min(last + 1, Math.max(0, current + 1));
        for (int i = start; i <= last; i++) {
            if (source.regionMatches(true, i, needle, 0, needle.length())) return i;
        }
        for (int i = 0; i < start; i++) {
            if (source.regionMatches(true, i, needle, 0, needle.length())) return i;
        }
        return -1;
    }

    static int[] count(String source) {
        int words = 0, characters = 0, lines = source.isEmpty() ? 0 : 1;
        boolean inWord = false;
        for (int i = 0; i < source.length();) {
            int cp = source.codePointAt(i);
            i += Character.charCount(cp);
            characters++;
            if (cp == '\n') lines++;
            if (Character.isLetterOrDigit(cp)) {
                if (!inWord) words++;
                inWord = true;
            } else if (Character.getType(cp) != Character.NON_SPACING_MARK) {
                inWord = false;
            }
        }
        return new int[]{words, characters, lines};
    }
}
