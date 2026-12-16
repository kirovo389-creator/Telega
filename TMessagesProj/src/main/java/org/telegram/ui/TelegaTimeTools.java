package org.telegram.ui;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;

final class TelegaTimeTools {
    private static final DateTimeFormatter INPUT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);

    static String eventTime(String wallTime, String from, String to) {
        LocalDateTime local = LocalDateTime.parse(wallTime.trim(), INPUT);
        ZoneId source = ZoneId.of(from.trim());
        ZoneId target = ZoneId.of(to.trim());
        List<ZoneOffset> offsets = source.getRules().getValidOffsets(local);
        if (offsets.size() != 1) throw new IllegalArgumentException("Local time is ambiguous or nonexistent");
        java.time.ZonedDateTime output = local.atOffset(offsets.get(0)).atZoneSameInstant(target);
        return INPUT.format(output) + " " + target.getId() + " (" + output.getOffset() + ")";
    }

    static String mediaPosition(String value) {
        String[] parts = value.trim().split(":", -1);
        if (parts.length < 2 || parts.length > 3) throw new IllegalArgumentException();
        for (String part : parts) if (!part.matches("[0-9]{1,5}")) throw new IllegalArgumentException();
        int minutes = Integer.parseInt(parts[parts.length - 2]);
        int seconds = Integer.parseInt(parts[parts.length - 1]);
        int hours = parts.length == 3 ? Integer.parseInt(parts[0]) : 0;
        if (seconds >= 60 || parts.length == 3 && minutes >= 60) throw new IllegalArgumentException();
        long total = hours * 3600L + minutes * 60L + seconds;
        return total < 3600
                ? String.format(Locale.ROOT, "%d:%02d", total / 60, total % 60)
                : String.format(Locale.ROOT, "%d:%02d:%02d", total / 3600, (total / 60) % 60, total % 60);
    }

    private TelegaTimeTools() {}
}
