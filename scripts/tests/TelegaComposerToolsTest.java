package org.telegram.ui;

import java.util.ArrayList;

public final class TelegaComposerToolsTest {
    public static void main(String[] args) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 4095; i++) text.append('x');
        text.append("😀tail");
        ArrayList<String> chunks = TelegaComposerTools.split(text.toString());
        check(2, chunks.size());
        check(4095, chunks.get(0).length());
        check("😀tail", chunks.get(1));
        check(text.toString(), chunks.get(0) + chunks.get(1));
        check(0, TelegaComposerTools.split("").size());
        check("1\n2\n3\n\t4😀", TelegaComposerTools.normalizePaste("1\r\n2\r3\n\t4\000😀"));
        check("&lt;a x=&quot;B&amp;C&quot;&gt;", TelegaComposerTools.html("<a x=\"B&C\">"));
        check("\\_\\*\\[x\\]\\.\\\\😀", TelegaComposerTools.markdown("_*[x].\\😀"));
        check("@Telega_user", TelegaComposerTools.mention(" https://t.me/Telega_user "));
        check(null, TelegaComposerTools.mention("https://t.me/Telega_user/5"));
        check(null, TelegaComposerTools.mention("https://t.me.evil.invalid/Telega_user"));
        check(null, TelegaComposerTools.mention("@123456"));
        check("one\n  two\n\nONE", TelegaComposerTools.deduplicate("one\r\n  two\none\n\nONE"));
        check("ab👩‍💻", TelegaComposerTools.stripHidden("a\u200B\u202Eb👩‍💻\uFEFF"));
        TelegaComposerTools.DraftStorage storage = new TelegaComposerTools.DraftStorage() {
            String saved;
            public String read() { return saved; }
            public void write(String value) { saved = value; }
            public void delete() { saved = null; }
        };
        TelegaComposerTools.Draft draft = new TelegaComposerTools.Draft(storage);
        check(null, draft.restore());
        draft.save("First 😀");
        check("First 😀", new TelegaComposerTools.Draft(storage).restore());
        draft.save("");
        check("", draft.restore());
        draft.clear();
        check(null, draft.restore());
        check("U+0041 U+1F600", TelegaComposerTools.inspect("A😀"));
    }

    private static void check(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) throw new AssertionError(expected + " != " + actual);
    }
}
