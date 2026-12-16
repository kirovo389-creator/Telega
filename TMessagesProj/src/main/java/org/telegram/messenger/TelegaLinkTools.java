package org.telegram.messenger;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Offline link operations. Parsing never connects to a URL. */
public final class TelegaLinkTools {
    private static final String BASE = "https://t.me/";
    private static final Pattern NAME = Pattern.compile("[a-zA-Z][a-zA-Z0-9_]{3,31}");
    private static final Pattern HTTPS_TOKEN = Pattern.compile("(?i)https?://[^\\s<>\\p{Cntrl}\"']+");

    private TelegaLinkTools() {}

    public static String stripTracking(String input) {
        URI uri = telegram(input);
        if (uri.getRawQuery() == null) return uri.toString();
        ArrayList<String> parameters = new ArrayList<>();
        for (String pair : uri.getRawQuery().split("&", -1)) {
            String name = pair.split("=", 2)[0].toLowerCase(Locale.ROOT);
            if (!name.startsWith("utm_") && !name.equals("gclid") && !name.equals("fbclid")) {
                parameters.add(pair);
            }
        }
        String base = uri.toString().split("[?#]", 2)[0];
        return base + (parameters.isEmpty() ? "" : "?" + String.join("&", parameters))
            + (uri.getRawFragment() == null ? "" : "#" + uri.getRawFragment());
    }

    public static String publicMessage(String username, String messageId) {
        return BASE + name(username) + "/" + id(messageId);
    }

    public static String privateMessage(String chatId, String messageId) {
        String chat = chatId.trim();
        if (chat.startsWith("-100")) chat = chat.substring(4);
        return BASE + "c/" + id(chat) + "/" + id(messageId);
    }

    public static String botStart(String username, String payload) {
        String bot = name(username);
        if (!bot.toLowerCase(Locale.ROOT).endsWith("bot")) throw new IllegalArgumentException("bot");
        if (!payload.matches("[a-zA-Z0-9_-]{1,64}")) throw new IllegalArgumentException("payload");
        return BASE + bot + "?start=" + payload;
    }

    public static String profile(String username) {
        return BASE + name(username);
    }

    public static String extract(String text) {
        Matcher matcher = HTTPS_TOKEN.matcher(text);
        LinkedHashSet<String> links = new LinkedHashSet<>();
        while (matcher.find() && links.size() < 100) {
            String link = matcher.group().replaceFirst("[.,;!?)\\]…]+$", "");
            try { links.add(telegram(link).toString()); }
            catch (IllegalArgumentException ignored) { }
        }
        return String.join("\n", links);
    }

    public static String share(String target, String text) {
        URI uri = parse(target);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getRawUserInfo() != null
                || uri.getHost() == null || uri.getPort() != -1) throw new IllegalArgumentException("target");
        return BASE + "share/url?url=" + encode(uri.toASCIIString()) + "&text=" + encode(text);
    }

    public static String inspection(String input) {
        URI uri = parse(input);
        return "Scheme: " + uri.getScheme() + "\nHost: " + (uri.getHost() == null ? "—" : uri.getHost())
                + "\nPort: " + (uri.getPort() < 0 ? "—" : uri.getPort())
                + "\nTelegram HTTPS: " + isTelegram(uri)
                + "\nUser info present: " + (uri.getRawUserInfo() != null);
    }

    private static URI telegram(String input) {
        URI uri = parse(input);
        if (!isTelegram(uri)) throw new IllegalArgumentException("telegram");
        return uri;
    }

    private static boolean isTelegram(URI uri) {
        String host = uri.getHost();
        return "https".equalsIgnoreCase(uri.getScheme()) && uri.getPort() == -1 && uri.getRawUserInfo() == null
                && host != null && (host.equalsIgnoreCase("t.me") || host.equalsIgnoreCase("telegram.me"));
    }

    private static URI parse(String input) {
        if (input.length() > 4096) throw new IllegalArgumentException("length");
        try {
            URI uri = new URI(input.trim());
            if (!uri.isAbsolute()) throw new IllegalArgumentException("scheme");
            return uri;
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("url");
        }
    }

    private static String name(String input) {
        String candidate = input.trim();
        if (candidate.startsWith("@")) candidate = candidate.substring(1);
        if (!NAME.matcher(candidate).matches()) throw new IllegalArgumentException("username");
        return candidate;
    }

    private static String id(String input) {
        String candidate = input.trim();
        if (!candidate.matches("[1-9][0-9]{0,17}")) throw new IllegalArgumentException("id");
        return candidate;
    }

    private static String encode(String input) {
        StringBuilder result = new StringBuilder();
        final String hex = "0123456789ABCDEF";
        for (byte encoded : input.getBytes(StandardCharsets.UTF_8)) {
            int b = encoded & 255;
            if ((b >= 'a' && b <= 'z') || (b >= 'A' && b <= 'Z') || (b >= '0' && b <= '9')
                    || b == '-' || b == '_' || b == '.' || b == '~') result.append((char) b);
            else result.append('%').append(hex.charAt(b >> 4)).append(hex.charAt(b & 15));
        }
        return result.toString();
    }
}
