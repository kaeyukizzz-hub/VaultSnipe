package dev.vaultsnipe;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** GUI toggle. Tidak meng-override render, supaya tidak bergantung pada perubahan API render antar versi. */
public final class VaultScreen extends Screen {
    private static final int COL_W = 150;
    private static final int ROW_H = 20;
    private static final int STEP = 24;

    private static final Target[] OMINOUS = {
            Target.HEAVY_CORE, Target.ENCHANTED_GOLDEN_APPLE, Target.GOLDEN_APPLE,
            Target.WIND_BURST_BOOK, Target.OMINOUS_BOTTLE
    };
    private static final Target[] NORMAL = {
            Target.OMINOUS_BOTTLE, Target.TRIDENT, Target.GOLDEN_APPLE
    };

    public VaultScreen() {
        super(Component.literal("VaultSnipe"));
    }

    @Override
    protected void init() {
        VaultConfig config = VaultConfig.get();
        int cx = this.width / 2;
        int top = Math.max(10, this.height / 2 - 110);
        int leftX = cx - COL_W - 5;
        int rightX = cx + 5;
        int fullW = COL_W * 2 + 10;

        addRenderableWidget(label("VaultSnipe", leftX, top, fullW));

        Button master = Button.builder(masterText(config.enabled), button -> {
            config.enabled = !config.enabled;
            button.setMessage(masterText(config.enabled));
        }).bounds(leftX, top + STEP, fullW, ROW_H).build();
        addRenderableWidget(master);

        Button testMode = Button.builder(testText(config.clickAny), button -> {
            config.clickAny = !config.clickAny;
            button.setMessage(testText(config.clickAny));
        }).bounds(leftX, top + STEP * 2, fullW, ROW_H).build();
        addRenderableWidget(testMode);

        addRenderableWidget(label("[Ominous Vault]", leftX, top + STEP * 3 + 4, COL_W));
        addRenderableWidget(label("[Vault]", rightX, top + STEP * 3 + 4, COL_W));

        int rowsTop = top + STEP * 4 + 4;
        for (int i = 0; i < OMINOUS.length; i++) {
            addRenderableWidget(toggle(OMINOUS[i], true, leftX, rowsTop + i * STEP));
        }
        for (int i = 0; i < NORMAL.length; i++) {
            addRenderableWidget(toggle(NORMAL[i], false, rightX, rowsTop + i * STEP));
        }

        int doneY = rowsTop + OMINOUS.length * STEP + 4;
        addRenderableWidget(Button.builder(Component.literal("Selesai"), button -> this.onClose())
                .bounds(leftX, doneY, fullW, ROW_H).build());
    }

    private Button label(String text, int x, int y, int width) {
        Button button = Button.builder(Component.literal(text), b -> {
        }).bounds(x, y, width, ROW_H).build();
        button.active = false;
        return button;
    }

    private Button toggle(Target target, boolean ominous, int x, int y) {
        VaultConfig config = VaultConfig.get();
        return Button.builder(toggleText(target, config.isOn(ominous, target)), button -> {
            boolean on = config.toggle(ominous, target);
            button.setMessage(toggleText(target, on));
        }).bounds(x, y, COL_W, ROW_H).build();
    }

    private static Component toggleText(Target target, boolean on) {
        return Component.literal(target.label + " : " + (on ? "ON" : "OFF"))
                .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    private static Component testText(boolean on) {
        return Component.literal("Mode uji (klik apa saja, pakai key!): " + (on ? "ON" : "OFF"))
                .withStyle(on ? ChatFormatting.GOLD : ChatFormatting.GRAY);
    }

    private static Component masterText(boolean on) {
        return Component.literal("Auto-klik: " + (on ? "ON" : "OFF"))
                .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    @Override
    public void onClose() {
        VaultConfig.save();
        super.onClose();
    }
}
