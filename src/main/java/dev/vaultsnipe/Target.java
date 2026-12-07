package dev.vaultsnipe;

/** Item incaran yang bisa di-toggle di GUI. */
public enum Target {
    HEAVY_CORE("Heavy Core"),
    ENCHANTED_GOLDEN_APPLE("Enchanted Golden Apple"),
    GOLDEN_APPLE("Golden Apple"),
    WIND_BURST_BOOK("Enchanted Book Windburst"),
    OMINOUS_BOTTLE("Ominous Bottle"),
    TRIDENT("Trident");

    public final String label;

    Target(String label) {
        this.label = label;
    }

    /** Cocokkan id item ke target. Mengembalikan null kalau bukan item incaran. */
    public static Target match(String itemId, boolean windBurst) {
        if (itemId == null) return null;
        return switch (itemId) {
            case "minecraft:heavy_core" -> HEAVY_CORE;
            case "minecraft:enchanted_golden_apple" -> ENCHANTED_GOLDEN_APPLE;
            case "minecraft:golden_apple" -> GOLDEN_APPLE;
            case "minecraft:ominous_bottle" -> OMINOUS_BOTTLE;
            case "minecraft:trident" -> TRIDENT;
            case "minecraft:enchanted_book" -> windBurst ? WIND_BURST_BOOK : null;
            default -> null;
        };
    }
}
