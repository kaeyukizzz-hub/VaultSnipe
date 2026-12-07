package dev.vaultsnipe;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Membaca item yang sedang ditampilkan vault dari SNBT update tag block entity-nya.
 * Sengaja berupa Java murni (tanpa API Minecraft) supaya tahan terhadap perubahan versi.
 */
public final class DisplayItems {
    private DisplayItems() {}

    private static final Pattern ID = Pattern.compile("(?:^|[,\\s])[\"']?id[\"']?\\s*:\\s*[\"']([^\"']+)[\"']");

    public record Shown(String id, boolean windBurst) {
        /** Kunci unik untuk perbandingan/statistik. */
        public String key() {
            return (id.equals("minecraft:enchanted_book") && windBurst) ? "enchanted_book:wind_burst" : id;
        }

        public Target target() {
            return Target.match(id, windBurst);
        }
    }

    /** @return item yang tampil, atau null kalau vault tidak menampilkan apa pun. */
    public static Shown parse(String snbt) {
        if (snbt == null) return null;
        int at = snbt.indexOf("display_item");
        if (at < 0) return null;
        int open = snbt.indexOf('{', at);
        if (open < 0) return null;
        int close = matchingBrace(snbt, open);
        if (close < 0) return null;

        String segment = snbt.substring(open, close + 1);
        Matcher m = ID.matcher(topLevelOnly(segment));
        if (!m.find()) return null;

        String id = m.group(1);
        if (id.equals("minecraft:air")) return null;
        return new Shown(id, segment.contains("wind_burst"));
    }

    /** Posisi kurung penutup yang cocok dengan kurung pembuka di index open (abaikan isi string). */
    private static int matchingBrace(String s, int open) {
        int depth = 0;
        char quote = 0;
        for (int i = open; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quote != 0) {
                if (c == '\\') i++;
                else if (c == quote) quote = 0;
                continue;
            }
            if (c == '"' || c == '\'') quote = c;
            else if (c == '{' || c == '[') depth++;
            else if (c == '}' || c == ']') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    /** Sisakan hanya isi level paling luar (buang compound/list bersarang seperti components). */
    private static String topLevelOnly(String seg) {
        StringBuilder out = new StringBuilder();
        int depth = 0;
        char quote = 0;
        for (int i = 0; i < seg.length(); i++) {
            char c = seg.charAt(i);
            if (quote != 0) {
                if (depth == 1) out.append(c);
                if (c == '\\' && i + 1 < seg.length()) {
                    i++;
                    if (depth == 1) out.append(seg.charAt(i));
                } else if (c == quote) {
                    quote = 0;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                quote = c;
                if (depth == 1) out.append(c);
                continue;
            }
            if (c == '{' || c == '[') {
                depth++;
                continue;
            }
            if (c == '}' || c == ']') {
                depth--;
                continue;
            }
            if (depth == 1) out.append(c);
        }
        return out.toString();
    }
}
