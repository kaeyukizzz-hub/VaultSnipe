package dev.vaultsnipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Statistik sesi ini: berapa kali item yang tampil saat klik ternyata ikut jatuh dari vault. */
final class Stats {
    private static final Map<String, int[]> DATA = new LinkedHashMap<>();

    private Stats() {}

    static void record(String label, boolean hit) {
        int[] a = DATA.computeIfAbsent(label, k -> new int[2]);
        a[0]++;
        if (hit) a[1]++;
    }

    static void reset() {
        DATA.clear();
    }

    static List<String> lines() {
        List<String> out = new ArrayList<>();
        int total = 0;
        int hits = 0;
        for (Map.Entry<String, int[]> e : DATA.entrySet()) {
            int[] a = e.getValue();
            total += a[0];
            hits += a[1];
            out.add(e.getKey() + ": ikut jatuh " + a[1] + " dari " + a[0] + " klik (" + percent(a[1], a[0]) + "%)");
        }
        if (total > 0) out.add("TOTAL: ikut jatuh " + hits + " dari " + total + " klik (" + percent(hits, total) + "%)");
        return out;
    }

    private static long percent(int part, int whole) {
        return whole == 0 ? 0 : Math.round(100.0 * part / whole);
    }
}
