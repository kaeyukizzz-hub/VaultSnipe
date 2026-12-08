package dev.vaultsnipe;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

public final class VaultConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static VaultConfig instance = new VaultConfig();

    /** Saklar utama. Default mati supaya tidak ada klik otomatis tanpa disengaja. */
    public boolean enabled = false;
    /** MODE UJI: klik vault apa pun yang aktif (tidak peduli item tampil) untuk mengumpulkan data pembanding. Memakai key! */
    public boolean clickAny = false;
    /** Catat tiap klik otomatis + item yang akhirnya keluar. */
    public boolean logStats = true;
    public Set<String> ominous = new LinkedHashSet<>();
    public Set<String> normal = new LinkedHashSet<>();

    public static VaultConfig get() {
        return instance;
    }

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static void load() {
        Path file = configDir().resolve("vaultsnipe.json");
        if (!Files.exists(file)) {
            save();
            return;
        }
        try {
            VaultConfig loaded = GSON.fromJson(Files.readString(file), VaultConfig.class);
            if (loaded != null) {
                if (loaded.ominous == null) loaded.ominous = new LinkedHashSet<>();
                if (loaded.normal == null) loaded.normal = new LinkedHashSet<>();
                instance = loaded;
            }
        } catch (Exception e) {
            VaultSnipe.LOGGER.warn("Gagal membaca vaultsnipe.json, memakai default", e);
        }
    }

    public static void save() {
        try {
            Files.writeString(configDir().resolve("vaultsnipe.json"), GSON.toJson(instance));
        } catch (IOException e) {
            VaultSnipe.LOGGER.warn("Gagal menyimpan vaultsnipe.json", e);
        }
    }

    public boolean isOn(boolean isOminous, Target target) {
        return (isOminous ? ominous : normal).contains(target.name());
    }

    /** @return status baru (true = ON). */
    public boolean toggle(boolean isOminous, Target target) {
        Set<String> set = isOminous ? ominous : normal;
        if (!set.remove(target.name())) {
            set.add(target.name());
            return true;
        }
        return false;
    }
}
