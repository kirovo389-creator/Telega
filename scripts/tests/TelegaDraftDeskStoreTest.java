package org.telegram.ui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TelegaDraftDeskStoreTest {
    private static void eq(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError(expected + " != " + actual);
    }
    private interface Checked { void run() throws Exception; }
    private static void rejects(Checked task) throws Exception {
        try { task.run(); } catch (IllegalArgumentException | org.json.JSONException expected) { return; }
        throw new AssertionError("Invalid input accepted");
    }
    public static void main(String[] args) throws Exception {
        TelegaDraftDeskStore.Entry reply = new TelegaDraftDeskStore.Entry(" Reply ", " Work ", "Привет, {{имя}} / {{имя}}!", false);
        TelegaDraftDeskStore.Entry pinned = new TelegaDraftDeskStore.Entry("Hello", "", "One", true);
        List<TelegaDraftDeskStore.Entry> source = Arrays.asList(reply, pinned);
        eq("Reply", reply.title);
        eq("Work", reply.category);
        eq(Collections.singleton("имя"), TelegaDraftDeskStore.fields(reply.body));
        Map<String, String> values = new HashMap<>();
        values.put("имя", "$1\\{{имя}}");
        eq("Привет, $1\\{{имя}} / $1\\{{имя}}!", TelegaDraftDeskStore.fill(reply, values));
        rejects(() -> TelegaDraftDeskStore.fill(reply, Collections.emptyMap()));
        eq(Arrays.asList(pinned, reply), TelegaDraftDeskStore.filter(source, null, "", false));
        eq(Collections.singletonList(reply), TelegaDraftDeskStore.filter(source, "Work", "ПРИВЕТ", false));
        eq(Collections.singletonList(pinned), TelegaDraftDeskStore.filter(source, null, "", true));
        eq(true, reply.withPin(true).pinned);
        List<TelegaDraftDeskStore.Entry> restored = TelegaDraftDeskStore.decode(TelegaDraftDeskStore.encode(source));
        eq(true, source.get(0).sameContent(restored.get(0)));
        eq(true, restored.get(1).pinned);
        eq(2, TelegaDraftDeskStore.merge(source, restored).size());
        eq(2, TelegaDraftDeskStore.merge(Collections.singletonList(pinned), restored).size());
        rejects(() -> TelegaDraftDeskStore.decode("{\"telegaDraftDesk\":2,\"items\":[]}"));
        rejects(() -> TelegaDraftDeskStore.decode("{\"telegaDraftDesk\":1,\"items\":[{\"title\":4,\"category\":\"\",\"body\":\"a\",\"pinned\":true}]}"));
        rejects(() -> new TelegaDraftDeskStore.Entry("", "", "a", false));
        rejects(() -> new TelegaDraftDeskStore.Entry("title", "", "", false));
        List<TelegaDraftDeskStore.Entry> full = new ArrayList<>();
        for (int i = 0; i < TelegaDraftDeskStore.MAX_ITEMS; i++) full.add(new TelegaDraftDeskStore.Entry("N" + i, "", "x", false));
        rejects(() -> TelegaDraftDeskStore.merge(full, restored));
        eq(TelegaDraftDeskStore.MAX_ITEMS, full.size());
        System.out.println("Telega Draft Desk model OK");
    }
}
