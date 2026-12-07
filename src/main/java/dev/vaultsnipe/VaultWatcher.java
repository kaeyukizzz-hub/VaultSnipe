package dev.vaultsnipe;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

/** Dipanggil tiap client tick: deteksi vault yang ditatap dan klik otomatis kalau item incaran tampil. */
public final class VaultWatcher {
    private static final int CLICK_COOLDOWN_TICKS = 40;
    private static final int PENDING_TIMEOUT_TICKS = 200;

    /** Diset oleh command; screen dibuka di tick berikutnya (chat baru saja menutup dirinya). */
    static volatile boolean openGuiRequested = false;

    private static int cooldown = 0;
    private static Pending pending = null;

    private VaultWatcher() {}

    private static final class Pending {
        final BlockPos pos;
        final boolean ominous;
        final Target target;
        final String shownKey;
        final Set<String> ejected = new LinkedHashSet<>();
        boolean sawEject = false;
        int age = 0;

        Pending(BlockPos pos, boolean ominous, Target target, String shownKey) {
            this.pos = pos;
            this.ominous = ominous;
            this.target = target;
            this.shownKey = shownKey;
        }
    }

    public static void tick(Minecraft mc) {
        if (openGuiRequested && mc.gui.screen() == null) {
            openGuiRequested = false;
            mc.gui.setScreen(new VaultScreen());
        }

        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) {
            pending = null;
            cooldown = 0;
            return;
        }

        trackPending(level);

        if (cooldown > 0) {
            cooldown--;
            return;
        }

        VaultConfig config = VaultConfig.get();
        if (!config.enabled || mc.gameMode == null) return;

        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        BlockState blockState = level.getBlockState(pos);
        if (!blockState.is(Blocks.VAULT)) return;

        VaultReader.Snapshot snap = VaultReader.read(level, pos, blockState);
        if (!snap.state().isEmpty() && !snap.state().equals("active")) return;
        if (snap.shown() == null) return;

        Target target = snap.shown().target();
        if (target == null || !config.isOn(snap.ominous(), target)) return;

        var held = player.getMainHandItem();
        boolean rightKey = snap.ominous() ? held.is(Items.OMINOUS_TRIAL_KEY) : held.is(Items.TRIAL_KEY);
        if (!rightKey) return;

        // Klik kanan pada vault, sama seperti pemain menekan tombol use
        mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        cooldown = CLICK_COOLDOWN_TICKS;

        if (config.logStats) {
            pending = new Pending(pos, snap.ominous(), target, snap.shown().key());
        }
        Msg.send((snap.ominous() ? "Ominous Vault" : "Vault") + ": " + target.label + " tampil -> key dipakai", ChatFormatting.AQUA);
    }

    /** Pantau vault yang baru diklik: kumpulkan item yang ditampilkan selama fase unlocking/ejecting. */
    private static void trackPending(ClientLevel level) {
        Pending p = pending;
        if (p == null) return;
        p.age++;

        BlockState blockState = level.getBlockState(p.pos);
        if (!blockState.is(Blocks.VAULT)) {
            pending = null;
            return;
        }

        VaultReader.Snapshot snap = VaultReader.read(level, p.pos, blockState);
        boolean ejecting = snap.state().equals("ejecting") || snap.state().equals("unlocking");
        if (ejecting) {
            p.sawEject = true;
            if (snap.shown() != null) p.ejected.add(snap.shown().key());
        }

        if ((p.sawEject && !ejecting) || p.age > PENDING_TIMEOUT_TICKS) {
            finish(p);
        }
    }

    private static void finish(Pending p) {
        pending = null;
        String vault = p.ominous ? "Ominous Vault" : "Vault";

        if (!p.sawEject) {
            Msg.send("Klik di " + vault + " tidak membuka vault (sudah pernah dibuka / key salah?)", ChatFormatting.GRAY);
            return;
        }

        boolean hit = p.ejected.contains(p.shownKey);
        Stats.record(p.target, hit);
        String result = p.ejected.isEmpty() ? "?" : String.join(", ", p.ejected);
        Msg.send(vault + ": tampil " + p.target.label + ", keluar [" + result + "] -> " + (hit ? "COCOK" : "tidak cocok"),
                hit ? ChatFormatting.GREEN : ChatFormatting.YELLOW);
        appendLog(vault, p.shownKey, result, hit);
    }

    private static void appendLog(String vault, String shown, String ejected, boolean hit) {
        Path file = VaultConfig.configDir().resolve("vaultsnipe-log.csv");
        try {
            StringBuilder sb = new StringBuilder();
            if (!Files.exists(file)) sb.append("waktu,vault,tampil,keluar,cocok\n");
            sb.append(LocalDateTime.now()).append(',').append(vault).append(',').append(shown).append(",\"")
                    .append(ejected).append("\",").append(hit).append('\n');
            Files.writeString(file, sb.toString(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            VaultSnipe.LOGGER.warn("Gagal menulis log statistik", e);
        }
    }
}
