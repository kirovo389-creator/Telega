package org.telegram.ui;

public final class TelegaTimeToolsTest {
    public static void main(String[] args) {
        equal("2026-12-17 16:30 UTC (Z)", TelegaTimeTools.eventTime("2026-12-17 19:30", "Europe/Moscow", "UTC"));
        equal("2026-12-18 01:30 Asia/Tokyo (+09:00)", TelegaTimeTools.eventTime("2026-12-17 19:30", "Europe/Moscow", "Asia/Tokyo"));
        rejects(() -> TelegaTimeTools.eventTime("2026-03-29 02:30", "Europe/Berlin", "UTC"));
        rejects(() -> TelegaTimeTools.eventTime("2026-10-25 02:30", "Europe/Berlin", "UTC"));
        equal("1:30:05", TelegaTimeTools.mediaPosition("90:05"));
        equal("2:04", TelegaTimeTools.mediaPosition("00:02:04"));
        rejects(() -> TelegaTimeTools.mediaPosition("5:97"));
    }
    private static void equal(String expected, String actual) { if (!expected.equals(actual)) throw new AssertionError(actual); }
    private static void rejects(Runnable r) { try { r.run(); } catch (IllegalArgumentException e) { return; } throw new AssertionError(); }
}
