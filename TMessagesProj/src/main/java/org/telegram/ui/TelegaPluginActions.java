package org.telegram.ui;

import java.util.ArrayList;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Declarative plugins select from closed, local-only text operations. */
final class TelegaPluginActions {
    static final String EXTENSION = ".telega-plugin";
    static final int LIMIT = 32 * 1024;
    static final int MAX_INPUT = 8192;
    static final String[] OPERATIONS = {"trim_lines", "remove_empty_lines", "lowercase", "uppercase", "number_lines"};

    final String id, name, description, author, version;
    final String[] actions;

    TelegaPluginActions(String id, String name, String description, String author, String version, String... actions) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.author = author;
        this.version = version;
        this.actions = actions;
    }

    static String decode(byte[] bytes) {
        try {
            return java.nio.charset.StandardCharsets.UTF_8.newDecoder()
                    .decode(java.nio.ByteBuffer.wrap(bytes)).toString();
        } catch (java.nio.charset.CharacterCodingException invalidUtf8) {
            throw new IllegalArgumentException("Манифест должен быть в UTF-8", invalidUtf8);
        }
    }

    static TelegaPluginActions parse(String source) throws Exception {
        // JSONTokener uses a literal NUL as EOF; never let it hide trailing input.
        if (source.indexOf(0) >= 0) throw new IllegalArgumentException("Недопустимый символ в манифесте");
        org.json.JSONTokener tokener = new org.json.JSONTokener(source);
        Object value = tokener.nextValue();
        if (!(value instanceof JSONObject) || tokener.nextClean() != 0) {
            throw new IllegalArgumentException("Нужен один JSON-объект");
        }
        JSONObject obj = (JSONObject) value;
        java.util.Iterator<?> keys = obj.keys();
        while (keys.hasNext()) {
            switch (String.valueOf(keys.next())) {
                case "schema": case "id": case "name": case "description": case "author":
                case "version": case "actions": break;
                default: throw new IllegalArgumentException("Неизвестное поле манифеста");
            }
        }
        if (!Integer.valueOf(1).equals(obj.opt("schema"))) throw new IllegalArgumentException("Неподдерживаемая версия схемы");
        String id = field(obj, "id", 32, true);
        if (!id.matches("[a-z][a-z0-9_-]{1,31}") || id.startsWith("builtin_")) {
            throw new IllegalArgumentException("Недопустимый ID плагина");
        }
        JSONArray arr = obj.getJSONArray("actions");
        if (arr.length() < 1 || arr.length() > OPERATIONS.length) throw new IllegalArgumentException("Недопустимое число действий");
        ArrayList<String> actions = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            Object action = arr.get(i);
            if (!(action instanceof String) || !java.util.Arrays.asList(OPERATIONS).contains(action) || actions.contains(action)) {
                throw new IllegalArgumentException("Неизвестное или повторяющееся действие");
            }
            actions.add((String) action);
        }
        return new TelegaPluginActions(id, field(obj, "name", 64, true), field(obj, "description", 240, false),
                field(obj, "author", 64, false), field(obj, "version", 24, true), actions.toArray(new String[0]));
    }

    private static String field(JSONObject obj, String key, int limit, boolean required) {
        if (!obj.has(key) && !required) return "";
        Object value = obj.opt(key);
        if (!(value instanceof String)) throw new IllegalArgumentException("Некорректное поле: " + key);
        String s = ((String) value).trim();
        if ((s.isEmpty() && required) || s.length() > limit || s.matches("(?s).*[\\p{Cc}\\p{Cf}].*")) {
            throw new IllegalArgumentException("Некорректное поле: " + key);
        }
        return s;
    }

    static String label(String action) {
        switch (action) {
            case "trim_lines": return "Убрать пробелы по краям строк";
            case "remove_empty_lines": return "Убрать пустые строки";
            case "lowercase": return "Строчные буквы";
            case "uppercase": return "Заглавные буквы";
            case "number_lines": return "Пронумеровать строки";
            default: throw new IllegalArgumentException("Неизвестное действие");
        }
    }

    static String apply(String action, String input) {
        if (input.length() > MAX_INPUT) throw new IllegalArgumentException("Слишком длинный текст");
        if (input.isEmpty()) return input;
        switch (action) {
            case "lowercase": return input.toLowerCase(Locale.ROOT);
            case "uppercase": return input.toUpperCase(Locale.ROOT);
            case "trim_lines":
            case "remove_empty_lines":
            case "number_lines":
                String[] lines = input.split("\\r\\n|\\r|\\n", -1);
                StringBuilder out = new StringBuilder(input.length());
                int count = 0;
                for (int i = 0; i < lines.length; i++) {
                    String line = lines[i];
                    if ("number_lines".equals(action) && i == lines.length - 1 && line.isEmpty()) {
                        out.append('\n');
                        break;
                    }
                    if ("remove_empty_lines".equals(action) && line.trim().isEmpty()) continue;
                    if (++count > 1) out.append('\n');
                    if ("number_lines".equals(action)) out.append(count).append(". ");
                    out.append("trim_lines".equals(action) ? line.trim() : line);
                }
                return out.toString();
            default: throw new IllegalArgumentException("Неизвестное действие");
        }
    }
}
