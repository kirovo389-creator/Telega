import org.telegram.messenger.TelegaLinkTools;

public final class TelegaLinkToolsTest {
    private static void eq(String actual, String expected) {
        if (!actual.equals(expected)) throw new AssertionError(actual + " != " + expected);
    }
    private static void rejects(Runnable action) {
        try { action.run(); throw new AssertionError("invalid input accepted"); }
        catch (IllegalArgumentException expected) { }
    }
    public static void main(String[] args) {
        eq(TelegaLinkTools.stripTracking("https://t.me/NewsBot?start=token&utm_source=source&thread=2#top"),
                "https://t.me/NewsBot?start=token&thread=2#top");
        eq(TelegaLinkTools.publicMessage("@PublicNews", "42"), "https://t.me/PublicNews/42");
        rejects(() -> TelegaLinkTools.publicMessage("PublicNews", "-1"));
        eq(TelegaLinkTools.privateMessage("-10012345", "42"), "https://t.me/c/12345/42");
        eq(TelegaLinkTools.botStart("@NewsBot", "ABC_-12"), "https://t.me/NewsBot?start=ABC_-12");
        rejects(() -> TelegaLinkTools.botStart("NewsBot", "x&y"));
        eq(TelegaLinkTools.profile("PublicNews"), "https://t.me/PublicNews");
        if (!TelegaLinkTools.inspection("https://t.me@evil.example:443/path").contains("Telegram HTTPS: false"))
            throw new AssertionError("untrusted host");
        eq(TelegaLinkTools.extract("good (https://t.me/NewsBot). bad https://t.me.evil.org/no repeated https://t.me/NewsBot https://telegram.me/Other"),
                "https://t.me/NewsBot\nhttps://telegram.me/Other");
        eq(TelegaLinkTools.share("https://example.org/a?x=1", "т &?"),
                "https://t.me/share/url?url=https%3A%2F%2Fexample.org%2Fa%3Fx%3D1&text=%D1%82%20%26%3F");
        rejects(() -> TelegaLinkTools.share("javascript:alert(1)", ""));
        System.out.println("8 Telegram link workflows passed; malformed and deceptive inputs checked");
    }
}
