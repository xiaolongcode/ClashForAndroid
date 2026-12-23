package com.github.kr328.clash.service;

import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Builds a temporary runtime configuration while leaving the subscription untouched. */
public final class CustomDirectRules {
    private static final Pattern RULES = Pattern.compile("(?m)^rules:[ \\t]*(?:#[^\\r\\n]*)?\\r?$");
    private static final Pattern DOMAIN = Pattern.compile("(?i)^(DOMAIN|DOMAIN-SUFFIX),([a-z0-9](?:[a-z0-9.-]*[a-z0-9])?)$");
    private static final Pattern IP = Pattern.compile("^IP-CIDR,([0-9]{1,3})\\.([0-9]{1,3})\\.([0-9]{1,3})\\.([0-9]{1,3})/([0-9]{1,2})$");

    private CustomDirectRules() {}

    /** Parse a complete pasted batch before returning any entries. */
    public static List<String> parseBatch(String text) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        String[] lines = text.split("\\r?\\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("\\-")) line = line.substring(1);
            if (line.startsWith("-")) line = line.substring(1).trim();
            if (line.endsWith("\\")) line = line.substring(0, line.length() - 1).trim();
            String[] parts = line.split(",", -1);
            if (parts.length == 3 && parts[2].trim().equalsIgnoreCase("DIRECT")) {
                line = parts[0].trim() + "," + parts[1].trim();
            } else if (parts.length == 2) {
                line = parts[0].trim() + "," + parts[1].trim();
            } else {
                throw new IllegalArgumentException("Invalid rule at line " + (i + 1));
            }
            int comma = line.indexOf(',');
            line = line.substring(0, comma).toUpperCase(Locale.ROOT) + line.substring(comma);
            try {
                prepend("rules:\n  - MATCH,DIRECT\n", java.util.Collections.singletonList(line));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid rule at line " + (i + 1), e);
            }
            result.add(line);
        }
        return new ArrayList<>(result);
    }

    public static String prepend(String config, List<String> rules) {
        if (rules == null || rules.isEmpty()) return config;
        Matcher match = RULES.matcher(config);
        if (!match.find()) throw new IllegalArgumentException("Unsupported or missing rules section");
        int end = match.end();
        if (match.find()) throw new IllegalArgumentException("Duplicate rules section");
        String remainder = config.substring(end);
        Matcher firstItem = Pattern.compile("^\\r?\\n(?:[ \\t]*(?:#[^\\r\\n]*)?\\r?\\n)*([ ]*)- ").matcher(remainder);
        if (!firstItem.find()) throw new IllegalArgumentException("Unsupported rules format");
        String indent = firstItem.group(1);
        StringBuilder additions = new StringBuilder();
        for (String item : rules) {
            String rule = item.trim();
            Matcher ip = IP.matcher(rule);
            if (!DOMAIN.matcher(rule).matches() && !ip.matches()) throw new IllegalArgumentException("Invalid direct rule: " + rule);
            if (!ip.matches() && rule.contains("..")) throw new IllegalArgumentException("Invalid domain");
            if (ip.matches()) {
                for (int i = 1; i <= 4; i++) if (Integer.parseInt(ip.group(i)) > 255) throw new IllegalArgumentException("Invalid IPv4 address");
                if (Integer.parseInt(ip.group(5)) > 32) throw new IllegalArgumentException("Invalid IPv4 prefix");
            }
            additions.append("\n").append(indent).append("- ").append(rule).append(",DIRECT");
        }
        return config.substring(0, end) + additions + config.substring(end);
    }
}
