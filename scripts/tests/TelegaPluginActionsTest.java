package org.telegram.ui;

public final class TelegaPluginActionsTest {
    public static void main(String[] args) throws Exception {
        check("Привет\nмир", TelegaPluginActions.apply("trim_lines", "  Привет \r\nмир "));
        check("a\nb", TelegaPluginActions.apply("remove_empty_lines", "a\n \nb"));
        check("1. a\n2. b", TelegaPluginActions.apply("number_lines", "a\nb"));
        check("", TelegaPluginActions.apply("number_lines", ""));
        check("1. a\n", TelegaPluginActions.apply("number_lines", "a\r\n"));
        check("ПРИВЕТ", TelegaPluginActions.apply("uppercase", "привет"));
        String valid = "{\"schema\":1,\"id\":\"example\",\"name\":\"Example\",\"version\":\"1.0\",\"actions\":[\"trim_lines\"]}";
        check("example", TelegaPluginActions.parse(valid).id);
        rejects(valid.replace("trim_lines", "network"));
        rejects(valid.replace("example", "../../escape"));
        rejects(valid.replace("example", "builtin_text"));
        rejects(valid.replace("1,\"", "2,\""));
        rejects(valid.replace("]}", ",\"trim_lines\"]}"));
        rejects(valid.substring(0, valid.length() - 1) + ",\"network\":true}");
        rejects(valid + "{}");
        rejects(valid + (char) 0 + "{}");
        try {
            TelegaPluginActions.decode(new byte[]{(byte) 0xc3, 0x28});
            throw new AssertionError("Invalid UTF-8 accepted");
        } catch (IllegalArgumentException expected) { }
    }

    private static void check(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError(actual);
    }

    private static void rejects(String value) throws Exception {
        try {
            TelegaPluginActions.parse(value);
            throw new AssertionError("Manifest unexpectedly accepted");
        } catch (IllegalArgumentException | org.json.JSONException expected) { }
    }
}
