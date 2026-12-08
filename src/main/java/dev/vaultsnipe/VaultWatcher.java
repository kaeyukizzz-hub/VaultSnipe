package dev.vaultsnipe;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/** Dipanggil tiap client tick: deteksi vault yang ditatap dan klik otomatis kalau item incaran tampil. */
public final class VaultWatcher {
    private static final int CLICK_COOLDOWN_TICKS = 40;
    private static final int PENDING_TIMEOUT_TICKS = 300;
    private static final int DROP_GRACE_TICKS = 40;
    private static final double DROP_RADIUS = 4.0;

    /** Diset oleh command; screen dibuka di tick berikutnya (chat baru saja menutup dirinya). */
    static volatile boolean openGuiRequested = false;

    private static int cooldown = 0;
    private static Pending pending = null;

    private VaultWatcher() {}

    private static final class Pending {
        final BlockPos pos;
        final boolean ominous;
        final String label;
        final boolean testMode;
        final String shownKey;
        /** id item entity yang sudah ada sebelum klik (diabaikan). */
        final Set<Integer> before;
        final Set<Integer> seen = new HashSet<>();
        /** Item yang benar-benar jatuh dari vault (ground truth). */
        final Set<String> dropped = new LinkedHashSet<>();
        /** Item yang tampil di vault selama fase ejecting (hanya untuk log). */
        final Set<String> displayed = new LinkedHashSet<>();
        boolean sawEject = false;
        int age = 0;
        int finishedAge = -1;

        Pending(BlockPos pos, boolean ominous, String label, boolean testMode, String shownKey, Set<Integer> before) {
            this.pos = pos;
            this.ominous = ominous;
            this.label = label;
            this.testMode = testMode;
            this.shownKey = shownKey;
            this.before = before;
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
        boolean wanted = config.clickAny || (target != null && config.isOn(snap.ominous(), target));
        if (!wanted) return;
        String label = target != null ? target.label : snap.shown().id();

        var held = player.getMainHandItem();
        boolean rightKey = snap.ominous() ? held.is(Items.OMINOUS_TRIAL_KEY) : held.is(Items.TRIAL_KEY);
        if (!rightKey) return;

        // Klik kanan pada vault, sama seperti pemain menekan tombol use
        mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        cooldown = CLICK_COOLDOWN_TICKS;

        if (config.logStats) {
            pending = new Pending(pos, snap.ominous(), label, config.clickAny, snap.shown().key(), currentDropIds(level, pos));
        }
        Msg.send((snap.ominous() ? "Ominous Vault" : "Vault") + (config.clickAny ? " [uji]" : "") + ": " + label + " tampil -> key dipakai", ChatFormatting.AQUA);
    }

    /** Pantau vault yang baru diklik: catat item yang BENAR-BENAR jatuh sebagai hasil. */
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
        boolean ejecting = snap.state().equals("ejecting");
        boolean busy = ejecting || snap.state().equals("unlocking");
        if (busy) p.sawEject = true;
        if (ejecting && snap.shown() != null) p.displayed.add(snap.shown().key());

        collectDrops(level, p);

        if (p.sawEject && !busy && p.finishedAge < 0) p.finishedAge = p.age;
        boolean settled = p.finishedAge >= 0 && p.age - p.finishedAge >= DROP_GRACE_TICKS;
        if (settled || p.age > PENDING_TIMEOUT_TICKS) {
            finish(p);
        }
    }

    private static AABB dropArea(BlockPos pos) {
        return new AABB(pos).inflate(DROP_RADIUS);
    }

    private static Set<Integer> currentDropIds(ClientLevel level, BlockPos pos) {
        Set<Integer> ids = new HashSet<>();
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, dropArea(pos))) {
            ids.add(entity.getId());
        }
        return ids;
    }

    private static void collectDrops(ClientLevel level, Pending p) {
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, dropArea(p.pos))) {
            int id = entity.getId();
            if (p.before.contains(id) || !p.seen.add(id)) continue;
            p.dropped.add(keyOf(entity.getItem()));
        }
    }

    /** Kunci item yang sama formatnya dengan DisplayItems.Shown#key(). */
    private static String keyOf(ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        boolean windBurst = id.equals("minecraft:enchanted_book") && stack.getComponents().toString().contains("wind_burst");
        return new DisplayItems.Shown(id, windBurst).key();
    }

    private static void finish(Pending p) {
        pending = null;
        String vault = (p.ominous ? "Ominous Vault" : "Vault") + (p.testMode ? " (uji)" : "");

        if (!p.sawEject) {
            Msg.send("Klik di " + vault + " tidak membuka vault (sudah pernah dibuka / key salah?)", ChatFormatting.GRAY);
            return;
        }
        if (p.dropped.isEmpty()) {
            Msg.send(vault + ": tidak ada item jatuh yang terdeteksi, tidak dihitung", ChatFormatting.GRAY);
            return;
        }

        boolean hit = p.dropped.contains(p.shownKey);
        Stats.record(p.label, hit);
        String result = String.join(", ", p.dropped);
        Msg.send(vault + ": tampil " + p.label + ", jatuh [" + result + "] -> " + (hit ? "COCOK" : "tidak cocok"),
                hit ? ChatFormatting.GREEN : ChatFormatting.YELLOW);
        appendLog(vault, p.shownKey, result, String.join(", ", p.displayed), hit);
    }

    private static void appendLog(String vault, String shown, String dropped, String displayedWhileEjecting, boolean hit) {
        Path file = VaultConfig.configDir().resolve("vaultsnipe-log.csv");
        try {
            StringBuilder sb = new StringBuilder();
            if (!Files.exists(file)) sb.append("waktu,vault,tampil_saat_klik,item_jatuh,tampil_saat_ejecting,cocok\n");
            sb.append(LocalDateTime.now()).append(',').append(vault).append(',').append(shown)
                    .append(",\"").append(dropped).append("\",\"").append(displayedWhileEjecting).append("\",")
                    .append(hit).append('\n');
            Files.writeString(file, sb.toString(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            VaultSnipe.LOGGER.warn("Gagal menulis log statistik", e);
        }
    }
}
