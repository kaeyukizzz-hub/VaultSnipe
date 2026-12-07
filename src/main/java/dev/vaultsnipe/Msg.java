package dev.vaultsnipe;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

final class Msg {
    private Msg() {}

    static void send(String text, ChatFormatting color) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            try {
                mc.gui.chatListener().handleSystemMessage(Component.literal("[VaultSnipe] " + text).withStyle(color), false);
            } catch (Exception ignored) {
            }
        });
    }
}
