package ru.inkvortex.ivreports.util;

import org.bukkit.ChatColor;

public final class Text {

    private Text() {
    }

    public static String color(String input) {
        if (input == null) {
            return "";
        }
        return ChatColor.translateAlternateColorCodes('&', input);
    }

    public static String apply(String template, String... pairs) {
        String result = template == null ? "" : template;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            result = result.replace("%" + pairs[i] + "%", pairs[i + 1] == null ? "" : pairs[i + 1]);
        }
        return color(result);
    }

    public static String join(String[] args, int from) {
        StringBuilder builder = new StringBuilder();
        for (int i = from; i < args.length; i++) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(args[i]);
        }
        return builder.toString();
    }
}
