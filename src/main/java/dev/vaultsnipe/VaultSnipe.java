package dev.vaultsnipe;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import org.slf4j.Logger;

import java.util.List;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class VaultSnipe implements ModInitializer {
    public static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        VaultConfig.load();

        ClientTickEvents.END_CLIENT_TICK.register(VaultWatcher::tick);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                literal("vaultsnipe")
                        .executes(context -> {
                            VaultWatcher.openGuiRequested = true;
                            return 1;
                        })
                        .then(literal("toggle").executes(context -> {
                            VaultConfig config = VaultConfig.get();
                            config.enabled = !config.enabled;
                            VaultConfig.save();
                            Msg.send("Auto-klik " + (config.enabled ? "ON" : "OFF"),
                                    config.enabled ? ChatFormatting.GREEN : ChatFormatting.RED);
                            return 1;
                        }))
                        .then(literal("test").executes(context -> {
                            VaultConfig config = VaultConfig.get();
                            config.clickAny = !config.clickAny;
                            VaultConfig.save();
                            Msg.send("Mode uji " + (config.clickAny ? "ON (klik semua vault aktif, memakai key)" : "OFF"),
                                    config.clickAny ? ChatFormatting.GOLD : ChatFormatting.GRAY);
                            return 1;
                        }))
                        .then(literal("stats").executes(context -> {
                            List<String> lines = Stats.lines();
                            if (lines.isEmpty()) {
                                Msg.send("Belum ada data statistik sesi ini", ChatFormatting.GRAY);
                            } else {
                                lines.forEach(line -> Msg.send(line, ChatFormatting.AQUA));
                            }
                            return 1;
                        }))
                        .then(literal("reset").executes(context -> {
                            Stats.reset();
                            Msg.send("Statistik direset", ChatFormatting.GRAY);
                            return 1;
                        }))
        ));
    }
}
