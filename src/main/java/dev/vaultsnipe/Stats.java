package dev.vaultsnipe;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Statistik sesi ini: berapa kali item yang tampil saat klik ternyata ikut keluar. */
final class Stats {
    private static final Map<Target, int[]> DATA = new EnumMap<>(Target.class);

    private Stats() {}

    static void record(Target target, boolean hit) {
        int[] a = DATA.computeIfAbsent(target, k -> new int[2]);
        a[0]++;
        if (hit) a[1]++;
    }

    static void reset() {
        DATA.clear();
    }

    static List<String> lines() {
        List<String> out = new ArrayList<>();
        for (Map.Entry<Target, int[]> e : DATA.entrySet()) {
            int[] a = e.getValue();
            out.add(e.getKey().label + ": ikut keluar " + a[1] + " dari " + a[0] + " klik (" + (a[0] == 0 ? 0 : Math.round(100.0 * a[1] / a[0])) + "%)");
        }
        return out;
    }
}
